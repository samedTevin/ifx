package com.samedtevin.ifx.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.samedtevin.ifx.home.ui.SparkIconKind
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import com.samedtevin.ifx.home.ui.SparkTopic

/**
 * Relational offline SQLite database for IFX (`ifx_local.db`, and one such file for every further account):
 * - `sparks`: Persisted user & official Spark workflows, parameters, toggle state, and counters.
 * - `notebook_entries`: Offline smart notes (both auto-saved by Sparks and user-authored).
 * - `run_history`: Persisted Live, Manual, and Dry-Run execution traces with timing metrics.
 */
class IfxDatabaseHelper(context: Context, fileName: String = DATABASE_NAME) : SQLiteOpenHelper(
    context.applicationContext,
    fileName,
    null,
    DATABASE_VERSION
) {

    init {
        setWriteAheadLoggingEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_SPARKS (
                id TEXT PRIMARY KEY NOT NULL,
                sort_order INTEGER NOT NULL DEFAULT 0,
                title TEXT NOT NULL,
                subtitle TEXT NOT NULL,
                enabled INTEGER NOT NULL DEFAULT 1,
                runs_today INTEGER NOT NULL DEFAULT 0,
                icon_res INTEGER NOT NULL,
                secondary_icon_res INTEGER NOT NULL,
                topic TEXT NOT NULL,
                primary_icon TEXT NOT NULL,
                action_icon TEXT NOT NULL,
                is_official INTEGER NOT NULL DEFAULT 0,
                active_users_count INTEGER NOT NULL DEFAULT 1,
                total_runs_count INTEGER NOT NULL DEFAULT 0,
                about TEXT NOT NULL,
                trigger_title TEXT NOT NULL,
                trigger_template TEXT NOT NULL,
                actions_json TEXT NOT NULL,
                action_templates_json TEXT NOT NULL,
                spark_code TEXT NOT NULL,
                params_json TEXT NOT NULL,
                custom_color_hex TEXT,
                is_favorite INTEGER NOT NULL DEFAULT 0,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_NOTEBOOK (
                id TEXT PRIMARY KEY NOT NULL,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                source_spark_id TEXT,
                source_spark_title TEXT,
                tags_json TEXT NOT NULL,
                is_pinned INTEGER NOT NULL DEFAULT 0,
                is_auto_generated INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_RUN_HISTORY (
                id TEXT PRIMARY KEY NOT NULL,
                spark_id TEXT NOT NULL,
                spark_title TEXT NOT NULL,
                icon_kind TEXT NOT NULL,
                mode TEXT NOT NULL,
                status TEXT NOT NULL,
                duration_ms INTEGER NOT NULL DEFAULT 0,
                summary TEXT NOT NULL,
                step_trace_json TEXT NOT NULL,
                timestamp_millis INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_META (
                meta_key TEXT PRIMARY KEY NOT NULL,
                meta_value TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_ASSISTANT_CONVERSATIONS (
                owner_key TEXT NOT NULL,
                id TEXT NOT NULL,
                title TEXT NOT NULL,
                updated_at INTEGER NOT NULL,
                messages_json TEXT NOT NULL,
                is_active INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY (owner_key, id)
            )
            """.trimIndent()
        )

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_sparks_order ON $TABLE_SPARKS(sort_order ASC, updated_at DESC)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notebook_pin_time ON $TABLE_NOTEBOOK(is_pinned DESC, updated_at DESC)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_history_time ON $TABLE_RUN_HISTORY(timestamp_millis DESC)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_assistant_owner_updated ON $TABLE_ASSISTANT_CONVERSATIONS(owner_key, updated_at DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            runCatching {
                db.execSQL("ALTER TABLE $TABLE_SPARKS ADD COLUMN custom_color_hex TEXT")
            }
        }
        if (oldVersion < 3) {
            runCatching {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS $TABLE_ASSISTANT_CONVERSATIONS (
                        owner_key TEXT NOT NULL,
                        id TEXT NOT NULL,
                        title TEXT NOT NULL,
                        updated_at INTEGER NOT NULL,
                        messages_json TEXT NOT NULL,
                        is_active INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY (owner_key, id)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_assistant_owner_updated ON $TABLE_ASSISTANT_CONVERSATIONS(owner_key, updated_at DESC)")
            }
        }
        if (oldVersion < 4) {
            runCatching {
                db.execSQL("ALTER TABLE $TABLE_SPARKS ADD COLUMN is_favorite INTEGER NOT NULL DEFAULT 0")
            }
        }
    }

    fun getMetaFlag(key: String): Boolean {
        val db = readableDatabase
        db.query(
            TABLE_META,
            arrayOf("meta_value"),
            "meta_key = ?",
            arrayOf(key),
            null,
            null,
            null
        ).use { cursor ->
            return cursor.moveToFirst() && cursor.getString(0) == "true"
        }
    }

    fun setMetaFlag(key: String, value: Boolean) {
        val cv = ContentValues().apply {
            put("meta_key", key)
            put("meta_value", if (value) "true" else "false")
        }
        writableDatabase.insertWithOnConflict(TABLE_META, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // region Sparks DAO

    fun getAllSparks(): List<SparkRoutineItem> {
        val result = mutableListOf<SparkRoutineItem>()
        readableDatabase.query(
            TABLE_SPARKS,
            null,
            null,
            null,
            null,
            null,
            "sort_order ASC, updated_at DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursor.toSparkItem())
            }
        }
        return result
    }

    fun upsertSpark(spark: SparkRoutineItem, sortOrder: Int? = null) {
        val resolvedOrder = sortOrder ?: findSparkOrder(spark.id) ?: (minSparkOrder() - 1)
        val cv = spark.toContentValues(resolvedOrder)
        writableDatabase.insertWithOnConflict(TABLE_SPARKS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun replaceAllSparks(sparks: List<SparkRoutineItem>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_SPARKS, null, null)
            sparks.forEachIndexed { index, spark ->
                db.insertWithOnConflict(
                    TABLE_SPARKS,
                    null,
                    spark.toContentValues(index),
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteSpark(sparkId: String) {
        writableDatabase.delete(TABLE_SPARKS, "id = ?", arrayOf(sparkId))
    }

    private fun findSparkOrder(sparkId: String): Int? {
        readableDatabase.query(
            TABLE_SPARKS,
            arrayOf("sort_order"),
            "id = ?",
            arrayOf(sparkId),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else null
        }
    }

    private fun minSparkOrder(): Int {
        readableDatabase.rawQuery("SELECT MIN(sort_order) FROM $TABLE_SPARKS", null).use { cursor ->
            return if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getInt(0) else 0
        }
    }

    private fun SparkRoutineItem.toContentValues(sortOrder: Int): ContentValues = ContentValues().apply {
        put("id", id)
        put("sort_order", sortOrder)
        put("title", title)
        put("subtitle", subtitle)
        put("enabled", if (enabled) 1 else 0)
        put("runs_today", runsToday)
        put("icon_res", iconRes)
        put("secondary_icon_res", secondaryIconRes)
        put("topic", topic.name)
        put("primary_icon", primaryIcon.name)
        put("action_icon", actionIcon.name)
        put("is_official", if (isOfficial) 1 else 0)
        put("active_users_count", activeUsersCount)
        put("total_runs_count", totalRunsCount)
        put("about", about)
        put("trigger_title", triggerTitle)
        put("trigger_template", triggerTemplate)
        put("actions_json", LocalJsonCodec.encodeStringList(actions))
        put("action_templates_json", LocalJsonCodec.encodeStringList(actionTemplates))
        put("spark_code", sparkCode)
        put("params_json", LocalJsonCodec.encodeParams(params))
        put("custom_color_hex", customColorHex)
        put("is_favorite", if (isFavorite) 1 else 0)
        put("updated_at", System.currentTimeMillis())
    }

    private fun Cursor.toSparkItem(): SparkRoutineItem {
        val topicName = getString(getColumnIndexOrThrow("topic"))
        val primaryName = getString(getColumnIndexOrThrow("primary_icon"))
        val actionName = getString(getColumnIndexOrThrow("action_icon"))

        return SparkRoutineItem(
            id = getString(getColumnIndexOrThrow("id")),
            title = getString(getColumnIndexOrThrow("title")),
            subtitle = getString(getColumnIndexOrThrow("subtitle")),
            enabled = getInt(getColumnIndexOrThrow("enabled")) == 1,
            runsToday = getInt(getColumnIndexOrThrow("runs_today")),
            iconRes = getInt(getColumnIndexOrThrow("icon_res")),
            secondaryIconRes = getInt(getColumnIndexOrThrow("secondary_icon_res")),
            topic = SparkTopic.entries.firstOrNull { it.name == topicName } ?: SparkTopic.CUSTOM,
            primaryIcon = SparkIconKind.entries.firstOrNull { it.name == primaryName } ?: SparkIconKind.GEMINI_AGENT,
            actionIcon = SparkIconKind.entries.firstOrNull { it.name == actionName } ?: SparkIconKind.NOTEBOOK_PAGE,
            isOfficial = getInt(getColumnIndexOrThrow("is_official")) == 1,
            activeUsersCount = getInt(getColumnIndexOrThrow("active_users_count")),
            totalRunsCount = getInt(getColumnIndexOrThrow("total_runs_count")),
            about = getString(getColumnIndexOrThrow("about")),
            triggerTitle = getString(getColumnIndexOrThrow("trigger_title")),
            triggerTemplate = getString(getColumnIndexOrThrow("trigger_template")),
            actions = LocalJsonCodec.decodeStringList(getString(getColumnIndexOrThrow("actions_json"))),
            actionTemplates = LocalJsonCodec.decodeStringList(getString(getColumnIndexOrThrow("action_templates_json"))),
            sparkCode = getString(getColumnIndexOrThrow("spark_code")),
            params = LocalJsonCodec.decodeParams(getString(getColumnIndexOrThrow("params_json"))),
            customColorHex = getColumnIndex("custom_color_hex").takeIf { it >= 0 && !isNull(it) }?.let { getString(it) },
            isFavorite = getColumnIndex("is_favorite").takeIf { it >= 0 && !isNull(it) }?.let { getInt(it) == 1 } ?: false
        )
    }

    // endregion

    // region Notebook DAO

    fun getAllNotes(): List<NotebookEntry> {
        val result = mutableListOf<NotebookEntry>()
        readableDatabase.query(
            TABLE_NOTEBOOK,
            null,
            null,
            null,
            null,
            null,
            "is_pinned DESC, updated_at DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursor.toNotebookEntry())
            }
        }
        return result
    }

    fun upsertNote(entry: NotebookEntry) {
        val cv = ContentValues().apply {
            put("id", entry.id)
            put("title", entry.title)
            put("content", entry.content)
            put("source_spark_id", entry.sourceSparkId)
            put("source_spark_title", entry.sourceSparkTitle)
            put("tags_json", LocalJsonCodec.encodeStringList(entry.tags))
            put("is_pinned", if (entry.isPinned) 1 else 0)
            put("is_auto_generated", if (entry.isAutoGenerated) 1 else 0)
            put("created_at", entry.createdAtMillis)
            put("updated_at", entry.updatedAtMillis)
        }
        writableDatabase.insertWithOnConflict(TABLE_NOTEBOOK, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteNote(noteId: String) {
        writableDatabase.delete(TABLE_NOTEBOOK, "id = ?", arrayOf(noteId))
    }

    private fun Cursor.toNotebookEntry(): NotebookEntry = NotebookEntry(
        id = getString(getColumnIndexOrThrow("id")),
        title = getString(getColumnIndexOrThrow("title")),
        content = getString(getColumnIndexOrThrow("content")),
        sourceSparkId = getString(getColumnIndexOrThrow("source_spark_id")),
        sourceSparkTitle = getString(getColumnIndexOrThrow("source_spark_title")),
        tags = LocalJsonCodec.decodeStringList(getString(getColumnIndexOrThrow("tags_json"))),
        isPinned = getInt(getColumnIndexOrThrow("is_pinned")) == 1,
        isAutoGenerated = getInt(getColumnIndexOrThrow("is_auto_generated")) == 1,
        createdAtMillis = getLong(getColumnIndexOrThrow("created_at")),
        updatedAtMillis = getLong(getColumnIndexOrThrow("updated_at"))
    )

    // endregion

    // region Run History DAO

    fun getAllRunHistory(limit: Int = 100): List<RunHistoryEntry> {
        val result = mutableListOf<RunHistoryEntry>()
        readableDatabase.query(
            TABLE_RUN_HISTORY,
            null,
            null,
            null,
            null,
            null,
            "timestamp_millis DESC",
            limit.toString()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursor.toRunHistoryEntry())
            }
        }
        return result
    }

    fun insertRunHistory(entry: RunHistoryEntry) {
        val cv = ContentValues().apply {
            put("id", entry.id)
            put("spark_id", entry.sparkId)
            put("spark_title", entry.sparkTitle)
            put("icon_kind", entry.iconKind.name)
            put("mode", entry.mode.name)
            put("status", entry.status.name)
            put("duration_ms", entry.durationMs)
            put("summary", entry.summary)
            put("step_trace_json", LocalJsonCodec.encodeStringList(entry.stepTrace))
            put("timestamp_millis", entry.timestampMillis)
        }
        writableDatabase.insertWithOnConflict(TABLE_RUN_HISTORY, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteRunHistory(runId: String) {
        writableDatabase.delete(TABLE_RUN_HISTORY, "id = ?", arrayOf(runId))
    }

    fun clearRunHistory() {
        writableDatabase.delete(TABLE_RUN_HISTORY, null, null)
    }

    /**
     * Atomically writes the run history trace and optional Spark run-count increment in one SQLite transaction.
     */
    fun recordExecutionAtomically(entry: RunHistoryEntry, updatedSpark: SparkRoutineItem?) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val historyCv = ContentValues().apply {
                put("id", entry.id)
                put("spark_id", entry.sparkId)
                put("spark_title", entry.sparkTitle)
                put("icon_kind", entry.iconKind.name)
                put("mode", entry.mode.name)
                put("status", entry.status.name)
                put("duration_ms", entry.durationMs)
                put("summary", entry.summary)
                put("step_trace_json", LocalJsonCodec.encodeStringList(entry.stepTrace))
                put("timestamp_millis", entry.timestampMillis)
            }
            db.insertWithOnConflict(TABLE_RUN_HISTORY, null, historyCv, SQLiteDatabase.CONFLICT_REPLACE)

            if (updatedSpark != null) {
                val resolvedOrder = findSparkOrder(updatedSpark.id) ?: (minSparkOrder() - 1)
                db.insertWithOnConflict(
                    TABLE_SPARKS,
                    null,
                    updatedSpark.toContentValues(resolvedOrder),
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /**
     * Purges any legacy seeded dummy notes, dummy run history, and resets fake initial counters.
     */
    fun purgeLegacyDummyData() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_NOTEBOOK, "id LIKE ?", arrayOf("note_seed_%"))
            db.delete(TABLE_RUN_HISTORY, "id LIKE ?", arrayOf("run_seed_%"))
            val cv = ContentValues().apply {
                put("active_users_count", 0)
                put("runs_today", 0)
            }
            db.update(TABLE_SPARKS, cv, "is_official = 1 AND total_runs_count = 0", null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /**
     * Wipes all user notes, run history, and resets Sparks back to clean defaults in one transaction.
     */
    fun wipeAllUserData(defaultSparks: List<SparkRoutineItem>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_NOTEBOOK, null, null)
            db.delete(TABLE_RUN_HISTORY, null, null)
            db.delete(TABLE_SPARKS, null, null)
            defaultSparks.forEachIndexed { index, spark ->
                db.insertWithOnConflict(
                    TABLE_SPARKS,
                    null,
                    spark.toContentValues(index),
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun Cursor.toRunHistoryEntry(): RunHistoryEntry {
        val iconName = getString(getColumnIndexOrThrow("icon_kind"))
        return RunHistoryEntry(
            id = getString(getColumnIndexOrThrow("id")),
            sparkId = getString(getColumnIndexOrThrow("spark_id")),
            sparkTitle = getString(getColumnIndexOrThrow("spark_title")),
            iconKind = SparkIconKind.entries.firstOrNull { it.name == iconName } ?: SparkIconKind.GEMINI_AGENT,
            mode = RunExecutionMode.fromString(getString(getColumnIndexOrThrow("mode"))),
            status = RunExecutionStatus.fromString(getString(getColumnIndexOrThrow("status"))),
            durationMs = getLong(getColumnIndexOrThrow("duration_ms")),
            summary = getString(getColumnIndexOrThrow("summary")),
            stepTrace = LocalJsonCodec.decodeStringList(getString(getColumnIndexOrThrow("step_trace_json"))),
            timestampMillis = getLong(getColumnIndexOrThrow("timestamp_millis"))
        )
    }

    // endregion

    // region Assistant Conversations DAO (Strictly isolated per user owner_key)

    data class AssistantConversationRow(
        val id: String,
        val title: String,
        val updatedAtMillis: Long,
        val messagesJson: String,
        val isActive: Boolean
    )

    fun getAssistantConversations(ownerKey: String): List<AssistantConversationRow> {
        val result = mutableListOf<AssistantConversationRow>()
        readableDatabase.query(
            TABLE_ASSISTANT_CONVERSATIONS,
            null,
            "owner_key = ?",
            arrayOf(ownerKey),
            null,
            null,
            "updated_at DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    AssistantConversationRow(
                        id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                        title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                        updatedAtMillis = cursor.getLong(cursor.getColumnIndexOrThrow("updated_at")),
                        messagesJson = cursor.getString(cursor.getColumnIndexOrThrow("messages_json")),
                        isActive = cursor.getInt(cursor.getColumnIndexOrThrow("is_active")) == 1
                    )
                )
            }
        }
        return result
    }

    fun replaceAssistantConversations(
        ownerKey: String,
        rows: List<AssistantConversationRow>
    ) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_ASSISTANT_CONVERSATIONS, "owner_key = ?", arrayOf(ownerKey))
            rows.forEach { row ->
                val cv = ContentValues().apply {
                    put("owner_key", ownerKey)
                    put("id", row.id)
                    put("title", row.title)
                    put("updated_at", row.updatedAtMillis)
                    put("messages_json", row.messagesJson)
                    put("is_active", if (row.isActive) 1 else 0)
                }
                db.insertWithOnConflict(
                    TABLE_ASSISTANT_CONVERSATIONS,
                    null,
                    cv,
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun clearAssistantConversations(ownerKey: String) {
        writableDatabase.delete(TABLE_ASSISTANT_CONVERSATIONS, "owner_key = ?", arrayOf(ownerKey))
    }

    // endregion

    companion object {
        const val DATABASE_NAME = "ifx_local.db"
        private const val DATABASE_VERSION = 4

        private const val TABLE_SPARKS = "sparks"
        private const val TABLE_NOTEBOOK = "notebook_entries"
        private const val TABLE_RUN_HISTORY = "run_history"
        private const val TABLE_META = "ifx_meta"
        private const val TABLE_ASSISTANT_CONVERSATIONS = "assistant_conversations"

        const val META_INITIAL_SEEDED = "initial_seed_v1"
        const val META_PURGED_DUMMY_V2 = "purged_dummy_v2"
        const val META_OFFICIAL_SPARKS_MIGRATED_V3 = "official_sparks_v3"
    }
}
