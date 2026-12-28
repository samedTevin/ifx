package com.samedtevin.ifx.engine

import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.local.RunExecutionMode
import com.samedtevin.ifx.data.local.RunExecutionStatus
import com.samedtevin.ifx.data.local.RunHistoryEntry

/**
 * Pure domain trigger categories evaluated by [IfxWorkflowEngine].
 */
enum class SparkTriggerKind {
    SCHEDULE_TIME,
    EMAIL_KEYWORD,
    CALENDAR_UPCOMING,
    CUSTOM_EVENT
}

/**
 * Pure domain action categories dispatched by [IfxWorkflowEngine].
 */
enum class SparkActionKind {
    SEND_NOTIFICATION,
    ADD_CALENDAR_EVENT,
    SAVE_NOTEBOOK_ENTRY
}

/**
 * Runtime or mock input payload passed into [IfxWorkflowEngine.execute].
 * - In LIVE / MANUAL runs, defaults represent an immediate match unless overridden by a real event.
 * - In DRY_RUN sandbox runs, callers can pass mock email text, mock day of week, or mock event times
 *   to verify whether the Spark matches or skips safely without side effects.
 */
data class SparkExecutionContext(
    val sampleIncomingText: String? = null,
    val sampleDayOfWeek: String? = null,
    val eventTitleOverride: String? = null,
    val eventStartMillisOverride: Long? = null,
    /** The email that the Spark runs for. What it has added for this email before is not added again. */
    val emailId: String? = null,
    /** The email was read, and there is no date in it. If this is false and there is no date, AI could not read it. */
    val emailNamesNoDate: Boolean = false,
    val referenceTimeMillis: Long = System.currentTimeMillis(),
    val enforceStrictTriggerMatch: Boolean = false,
    /** Of the notifications, events and notes that the user gets to see. */
    val language: AppLanguage = AppLanguage.ENGLISH
)

/**
 * Concrete executable action derived from a Spark's resolved action step.
 */
data class ParsedSparkAction(
    val stepNumber: Int,
    val kind: SparkActionKind,
    val rawLabel: String,
    val title: String,
    val body: String,
    val targetTagOrCalendar: String = "Primary",
    val reminderMinutes: Int = 30,
    val durationMinutes: Int = 45
)

data class ActionDispatchResult(
    val succeeded: Boolean,
    val detail: String
)

/**
 * Port interface decoupling the pure Kotlin [IfxWorkflowEngine] from Android framework APIs
 * (`NotificationManager`, `CalendarContract`, SQLite). Allows 100% deterministic JVM unit tests
 * while powering real Android execution in Steps 2.2–2.4.
 */
interface IfxActionDispatcher {
    // A [sourceKey] stands for what an event or a note is made from: with the same key, it is made only once.

    suspend fun sendNotification(
        sparkId: String,
        sparkTitle: String,
        title: String,
        message: String
    ): ActionDispatchResult

    suspend fun addCalendarEvent(
        title: String,
        description: String,
        startMillis: Long,
        durationMinutes: Int,
        reminderMinutes: Int,
        sourceKey: String? = null
    ): ActionDispatchResult

    suspend fun saveNotebookNote(
        sparkId: String,
        sparkTitle: String,
        title: String,
        content: String,
        tags: List<String>,
        sourceKey: String? = null
    ): ActionDispatchResult
}

/**
 * No-op dispatcher used during DRY_RUN simulations or before platform dispatchers are attached.
 */
object DryRunNoOpDispatcher : IfxActionDispatcher {
    override suspend fun sendNotification(
        sparkId: String,
        sparkTitle: String,
        title: String,
        message: String
    ): ActionDispatchResult = ActionDispatchResult(
        succeeded = true,
        detail = "Simulated notification \"$title\""
    )

    override suspend fun addCalendarEvent(
        title: String,
        description: String,
        startMillis: Long,
        durationMinutes: Int,
        reminderMinutes: Int,
        sourceKey: String?
    ): ActionDispatchResult = ActionDispatchResult(
        succeeded = true,
        detail = "Simulated Calendar event \"$title\" (${durationMinutes}m, reminder ${reminderMinutes}m before)"
    )

    override suspend fun saveNotebookNote(
        sparkId: String,
        sparkTitle: String,
        title: String,
        content: String,
        tags: List<String>,
        sourceKey: String?
    ): ActionDispatchResult = ActionDispatchResult(
        succeeded = true,
        detail = "Simulated offline Notebook entry \"$title\""
    )
}

/**
 * Complete result of running a Spark through [IfxWorkflowEngine].
 */
data class WorkflowExecutionOutcome(
    val status: RunExecutionStatus,
    val mode: RunExecutionMode,
    val triggerKind: SparkTriggerKind,
    val durationMs: Long,
    val summary: String,
    val stepTrace: List<String>,
    val actionsExecutedCount: Int,
    val historyEntry: RunHistoryEntry
)
