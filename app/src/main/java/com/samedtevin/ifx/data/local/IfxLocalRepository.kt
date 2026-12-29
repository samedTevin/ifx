package com.samedtevin.ifx.data.local

import android.content.Context
import com.samedtevin.ifx.ai.SparkAssistantStore
import com.samedtevin.ifx.engine.DryRunNoOpDispatcher
import com.samedtevin.ifx.engine.IfxActionDispatcher
import com.samedtevin.ifx.engine.IfxSparkScheduler
import com.samedtevin.ifx.engine.IfxWorkflowEngine
import com.samedtevin.ifx.engine.SparkExecutionContext
import com.samedtevin.ifx.engine.WorkflowExecutionOutcome
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Offline-first repository backed by [IfxDatabaseHelper] (SQLite).
 * Optimized to update in-memory [StateFlow] snapshots directly on mutations (`O(1)` / tiny list copy,
 * zero redundant full-table SQLite scans or JSON re-decoding per click) while committing atomically to disk.
 */
class IfxLocalRepository private constructor(private val appContext: Context) {

    /** Which file belongs to which account, see [fileNameFor], and which one is in use, also for runs in the background. */
    private val accountFiles = appContext.getSharedPreferences("ifx_account_files", Context.MODE_PRIVATE)
    private var openFile = accountFiles.getString(KEY_OPEN_FILE, null) ?: IfxDatabaseHelper.DATABASE_NAME

    @Volatile
    private var dbHelper = IfxDatabaseHelper(appContext, openFile)
    private val ioMutex = Mutex()

    private val _sparks = MutableStateFlow<List<SparkRoutineItem>>(emptyList())
    val sparks: StateFlow<List<SparkRoutineItem>> = _sparks.asStateFlow()

    private val _notes = MutableStateFlow<List<NotebookEntry>>(emptyList())
    val notes: StateFlow<List<NotebookEntry>> = _notes.asStateFlow()

    private val _runHistory = MutableStateFlow<List<RunHistoryEntry>>(emptyList())
    val runHistory: StateFlow<List<RunHistoryEntry>> = _runHistory.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    /** Whether nobody is signed in, so that no Spark may run. */
    val isSignedOut: Boolean get() = accountFiles.getBoolean(KEY_SIGNED_OUT, false)

    /** The account whose Sparks are in the flows. Null until [openFor]. */
    @Volatile
    var openOwner: String? = null
        private set

    /** Whether the account in use has the Sparks from before every account had its own. */
    val hasFirstFile: Boolean get() = openFile == IfxDatabaseHelper.DATABASE_NAME

    /**
     * Every account has its own Sparks, notes and history on this phone. Opens those of [ownerKey].
     * Returns true if its Sparks have no alarms yet: another account was in use, or none.
     */
    suspend fun openFor(ownerKey: String): Boolean = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val wasSignedOut = isSignedOut
            val known = accountFiles.all.filterKeys { it.startsWith(KEY_OWNER) }.mapNotNull { (key, file) ->
                (file as? String)?.let { key.removePrefix(KEY_OWNER) to it }
            }.toMap()
            val file = fileNameFor(ownerKey, known)
            val isOther = file != openFile
            if (isOther) {
                cancelAlarmsLocked()
                _isLoaded.value = false
                _sparks.value = emptyList()
                _notes.value = emptyList()
                _runHistory.value = emptyList()
                dbHelper.close()
                dbHelper = IfxDatabaseHelper(appContext, file)
                openFile = file
            }
            accountFiles.edit()
                .putString(KEY_OWNER + ownerKey, file)
                .putString(KEY_OPEN_FILE, file)
                .putBoolean(KEY_SIGNED_OUT, false)
                .commit()
            openOwner = ownerKey
            isOther || wasSignedOut
        }
    }

    /** The Sparks of an account that is not signed in do not run. */
    suspend fun signOut() = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            cancelAlarmsLocked()
            accountFiles.edit().putBoolean(KEY_SIGNED_OUT, true).commit()
        }
    }

    private fun cancelAlarmsLocked() {
        (if (_isLoaded.value) _sparks.value else dbHelper.getAllSparks()).forEach { IfxSparkScheduler.cancelSparkAlarm(appContext, it.id) }
    }

    /**
     * Loads persisted rows from SQLite once on initial startup (idempotent fast-return if already loaded).
     */
    suspend fun ensureInitialized(defaultSparksProvider: () -> List<SparkRoutineItem>) {
        if (_isLoaded.value) return
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                if (_isLoaded.value) return@withLock
                val existingSparks = dbHelper.getAllSparks()
                val defaults = defaultSparksProvider()
                if (!dbHelper.getMetaFlag(IfxDatabaseHelper.META_INITIAL_SEEDED)) {
                    if (existingSparks.isEmpty() && defaults.isNotEmpty()) {
                        dbHelper.replaceAllSparks(defaults)
                    }
                    if (existingSparks.isNotEmpty() || defaults.isNotEmpty()) {
                        dbHelper.setMetaFlag(IfxDatabaseHelper.META_INITIAL_SEEDED, true)
                    }
                }
                // One-time backfill of official built-in Sparks so user-deleted Sparks stay deleted across restarts
                if (!dbHelper.getMetaFlag(IfxDatabaseHelper.META_OFFICIAL_SPARKS_MIGRATED_V3) && defaults.isNotEmpty()) {
                    val currentIds = dbHelper.getAllSparks().map { it.id }.toSet()
                    defaults.forEachIndexed { idx, official ->
                        if (official.id !in currentIds) {
                            dbHelper.upsertSpark(official, sortOrder = 100 + idx)
                        }
                    }
                    dbHelper.setMetaFlag(IfxDatabaseHelper.META_OFFICIAL_SPARKS_MIGRATED_V3, true)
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
                val current = _sparks.value
                val idx = current.indexOfFirst { it.id == spark.id }
                _sparks.value = if (idx >= 0) {
                    current.toMutableList().apply { set(idx, spark) }
                } else {
                    listOf(spark) + current
                }
            }
        }
    }

    suspend fun deleteSpark(sparkId: String) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.deleteSpark(sparkId)
                _sparks.value = _sparks.value.filterNot { it.id == sparkId }
            }
        }
    }

    suspend fun restoreDefaultSparks(defaults: List<SparkRoutineItem>) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.replaceAllSparks(defaults)
                _sparks.value = defaults
            }
        }
    }

    // endregion

    // region Offline Notebook Operations

    suspend fun saveNote(entry: NotebookEntry) {
        val stamped = entry.copy(updatedAtMillis = System.currentTimeMillis())
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.upsertNote(stamped)
                val withoutTarget = _notes.value.filterNot { it.id == stamped.id }
                _notes.value = sortNotes(listOf(stamped) + withoutTarget)
            }
        }
    }

    suspend fun togglePinNote(noteId: String) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                val target = _notes.value.firstOrNull { it.id == noteId } ?: return@withLock
                val toggled = target.copy(
                    isPinned = !target.isPinned,
                    updatedAtMillis = System.currentTimeMillis()
                )
                dbHelper.upsertNote(toggled)
                _notes.value = sortNotes(
                    _notes.value.map { if (it.id == noteId) toggled else it }
                )
            }
        }
    }

    suspend fun deleteNote(noteId: String) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.deleteNote(noteId)
                _notes.value = _notes.value.filterNot { it.id == noteId }
            }
        }
    }

    private fun sortNotes(list: List<NotebookEntry>): List<NotebookEntry> =
        list.sortedWith(compareByDescending<NotebookEntry> { it.isPinned }.thenByDescending { it.updatedAtMillis })

    // endregion

    // region Run History Operations

    suspend fun recordRun(entry: RunHistoryEntry) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.insertRunHistory(entry)
                _runHistory.value = (listOf(entry) + _runHistory.value).take(MAX_HISTORY_ITEMS)
            }
        }
    }

    suspend fun deleteRun(runId: String) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.deleteRunHistory(runId)
                _runHistory.value = _runHistory.value.filterNot { it.id == runId }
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

    suspend fun wipeAllUserData(defaultSparks: List<SparkRoutineItem>) {
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.wipeAllUserData(defaultSparks)
                _sparks.value = defaultSparks
                _notes.value = emptyList()
                _runHistory.value = emptyList()
            }
        }
    }

    /**
     * Executes a Spark through [IfxWorkflowEngine], commits its [RunHistoryEntry] + Spark counter update
     * in a single atomic SQLite transaction, and updates in-memory [StateFlow]s immediately without
     * re-scanning or re-parsing JSON across all tables.
     */
    suspend fun executeSpark(
        sparkId: String,
        mode: RunExecutionMode,
        executionContext: SparkExecutionContext = SparkExecutionContext(),
        dispatcher: IfxActionDispatcher = DryRunNoOpDispatcher
    ): WorkflowExecutionOutcome? {
        val currentSpark = _sparks.value.firstOrNull { it.id == sparkId }
            ?: withContext(Dispatchers.IO) {
                ioMutex.withLock {
                    dbHelper.getAllSparks().firstOrNull { it.id == sparkId }
                }
            }
            ?: return null

        val outcome = IfxWorkflowEngine.execute(
            spark = currentSpark,
            mode = mode,
            context = executionContext,
            dispatcher = dispatcher
        )

        val updatedSpark = if (mode != RunExecutionMode.DRY_RUN && outcome.status == RunExecutionStatus.PASSED) {
            currentSpark.copy(
                runsToday = currentSpark.runsToday + 1,
                totalRunsCount = currentSpark.totalRunsCount + 1
            )
        } else {
            null
        }

        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                dbHelper.recordExecutionAtomically(outcome.historyEntry, updatedSpark)
                if (updatedSpark != null) {
                    _sparks.value = _sparks.value.map { if (it.id == updatedSpark.id) updatedSpark else it }
                }
                _runHistory.value = (listOf(outcome.historyEntry) + _runHistory.value).take(MAX_HISTORY_ITEMS)
            }
        }
        return outcome
    }

    // endregion

    private fun refreshAllLocked() {
        _sparks.value = dbHelper.getAllSparks()
        _notes.value = dbHelper.getAllNotes()
        _runHistory.value = dbHelper.getAllRunHistory(MAX_HISTORY_ITEMS)
    }

    companion object {
        private const val MAX_HISTORY_ITEMS = 100
        private const val KEY_OPEN_FILE = "open_file"
        private const val KEY_SIGNED_OUT = "signed_out"
        private const val KEY_OWNER = "owner:"

        /** The first account keeps what was on the phone before every account had a file of its own. */
        internal fun fileNameFor(ownerKey: String, known: Map<String, String>): String = known[ownerKey]
            ?: if (known.isEmpty()) IfxDatabaseHelper.DATABASE_NAME else "ifx_local_${UUID.nameUUIDFromBytes(ownerKey.toByteArray())}.db"

        /** All guests are one: what a guest makes stays on the phone. */
        fun ownerKey(isGuest: Boolean, accountEmail: String?): String =
            if (isGuest) "guest" else SparkAssistantStore.resolveOwnerKey(false, accountEmail)

        @Volatile
        private var INSTANCE: IfxLocalRepository? = null

        fun getInstance(context: Context): IfxLocalRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: IfxLocalRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
