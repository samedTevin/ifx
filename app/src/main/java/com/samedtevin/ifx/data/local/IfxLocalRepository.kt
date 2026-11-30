package com.samedtevin.ifx.data.local

import android.content.Context
import com.samedtevin.ifx.engine.DryRunNoOpDispatcher
import com.samedtevin.ifx.engine.IfxActionDispatcher
import com.samedtevin.ifx.engine.IfxWorkflowEngine
import com.samedtevin.ifx.engine.SparkExecutionContext
import com.samedtevin.ifx.engine.WorkflowExecutionOutcome
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Offline-first repository backed by [IfxDatabaseHelper] (SQLite).
 * Exposes reactive [StateFlow] streams for Sparks, Offline Notebook notes, and Run History so every
 * create/edit/toggle/delete/dry-run persists seamlessly across app restarts without network access.
 */
class IfxLocalRepository private constructor(context: Context) {

    private val dbHelper = IfxDatabaseHelper(context.applicationContext)
    private val ioMutex = Mutex()

    private val _sparks = MutableStateFlow<List<SparkRoutineItem>>(emptyList())
    val sparks: StateFlow<List<SparkRoutineItem>> = _sparks.asStateFlow()

    private val _notes = MutableStateFlow<List<NotebookEntry>>(emptyList())
    val notes: StateFlow<List<NotebookEntry>> = _notes.asStateFlow()

    private val _runHistory = MutableStateFlow<List<RunHistoryEntry>>(emptyList())
    val runHistory: StateFlow<List<RunHistoryEntry>> = _runHistory.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    /**
     * Loads persisted rows from SQLite (zero dummy notes or fake run history seeded).
     */
    suspend fun ensureInitialized(defaultSparksProvider: () -> List<SparkRoutineItem>) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                if (!dbHelper.getMetaFlag(IfxDatabaseHelper.META_INITIAL_SEEDED)) {
                    val existingSparks = dbHelper.getAllSparks()
                    if (existingSparks.isEmpty()) {
                        dbHelper.replaceAllSparks(defaultSparksProvider())
                    }
                    dbHelper.setMetaFlag(IfxDatabaseHelper.META_INITIAL_SEEDED, true)
                }
                if (!dbHelper.getMetaFlag(IfxDatabaseHelper.META_PURGED_DUMMY_V2)) {
                    dbHelper.purgeLegacyDummyData()
                    dbHelper.setMetaFlag(IfxDatabaseHelper.META_PURGED_DUMMY_V2, true)
                }
                refreshAllLocked()
                _isLoaded.value = true
            }
        }
    }

    // region Sparks Operations

    suspend fun upsertSpark(spark: SparkRoutineItem) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.upsertSpark(spark)
                _sparks.value = dbHelper.getAllSparks()
            }
        }
    }

    suspend fun deleteSpark(sparkId: String) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.deleteSpark(sparkId)
                _sparks.value = dbHelper.getAllSparks()
            }
        }
    }

    suspend fun restoreDefaultSparks(defaults: List<SparkRoutineItem>) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.replaceAllSparks(defaults)
                _sparks.value = dbHelper.getAllSparks()
            }
        }
    }

    // endregion

    // region Offline Notebook Operations

    suspend fun saveNote(entry: NotebookEntry) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.upsertNote(entry.copy(updatedAtMillis = System.currentTimeMillis()))
                _notes.value = dbHelper.getAllNotes()
            }
        }
    }

    suspend fun togglePinNote(noteId: String) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                val target = _notes.value.firstOrNull { it.id == noteId } ?: return@withLock
                dbHelper.upsertNote(
                    target.copy(
                        isPinned = !target.isPinned,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
                _notes.value = dbHelper.getAllNotes()
            }
        }
    }

    suspend fun deleteNote(noteId: String) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.deleteNote(noteId)
                _notes.value = dbHelper.getAllNotes()
            }
        }
    }

    // endregion

    // region Run History Operations

    suspend fun recordRun(entry: RunHistoryEntry) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.insertRunHistory(entry)
                _runHistory.value = dbHelper.getAllRunHistory()
            }
        }
    }

    suspend fun deleteRun(runId: String) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.deleteRunHistory(runId)
                _runHistory.value = dbHelper.getAllRunHistory()
            }
        }
    }

    suspend fun clearRunHistory() {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.clearRunHistory()
                _runHistory.value = emptyList()
            }
        }
    }

    /**
     * Executes a Spark through [IfxWorkflowEngine], persists its [RunHistoryEntry] to SQLite,
     * and increments `totalRunsCount` / `runsToday` when a real (non-dry-run) run succeeds.
     */
    suspend fun executeSpark(
        sparkId: String,
        mode: RunExecutionMode,
        executionContext: SparkExecutionContext = SparkExecutionContext(),
        dispatcher: IfxActionDispatcher = DryRunNoOpDispatcher
    ): WorkflowExecutionOutcome? {
        val currentSpark = withContext(Dispatchers.IO) {
            ioMutex.withLock {
                _sparks.value.firstOrNull { it.id == sparkId }
                    ?: dbHelper.getAllSparks().firstOrNull { it.id == sparkId }
            }
        } ?: return null

        val outcome = IfxWorkflowEngine.execute(
            spark = currentSpark,
            mode = mode,
            context = executionContext,
            dispatcher = dispatcher
        )

        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.insertRunHistory(outcome.historyEntry)
                if (mode != RunExecutionMode.DRY_RUN && outcome.status == RunExecutionStatus.PASSED) {
                    val incremented = currentSpark.copy(
                        runsToday = currentSpark.runsToday + 1,
                        totalRunsCount = currentSpark.totalRunsCount + 1
                    )
                    dbHelper.upsertSpark(incremented)
                    _sparks.value = dbHelper.getAllSparks()
                }
                _runHistory.value = dbHelper.getAllRunHistory()
                _notes.value = dbHelper.getAllNotes()
            }
        }
        return outcome
    }

    // endregion

    private fun refreshAllLocked() {
        _sparks.value = dbHelper.getAllSparks()
        _notes.value = dbHelper.getAllNotes()
        _runHistory.value = dbHelper.getAllRunHistory()
    }

    companion object {
        @Volatile
        private var INSTANCE: IfxLocalRepository? = null

        fun getInstance(context: Context): IfxLocalRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: IfxLocalRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
