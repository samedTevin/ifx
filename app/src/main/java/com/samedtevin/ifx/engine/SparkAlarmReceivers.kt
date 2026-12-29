package com.samedtevin.ifx.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.samedtevin.ifx.auth.FirebaseAuthService
import com.samedtevin.ifx.data.UserPreferencesDataStore
import com.samedtevin.ifx.data.local.IfxLocalRepository
import com.samedtevin.ifx.data.local.RunExecutionMode
import com.samedtevin.ifx.data.local.RunExecutionStatus
import com.samedtevin.ifx.gmail.GmailAuthManager
import com.samedtevin.ifx.gmail.GmailAuthOutcome
import com.samedtevin.ifx.gmail.GmailInboxService
import com.samedtevin.ifx.gmail.GmailScanResult
import com.samedtevin.ifx.gmail.runContext
import com.samedtevin.ifx.home.ui.IfxText
import com.samedtevin.ifx.home.ui.SparkParamType
import com.samedtevin.ifx.home.ui.localizeRunText
import com.samedtevin.ifx.home.ui.localizedTitle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Non-exported internal [BroadcastReceiver] invoked by [IfxSparkScheduler] via explicit immutable [PendingIntent].
 * Runs the target Spark in the background (even if the UI is closed or device is offline), scans Gmail live
 * for email-triggered Sparks (deduplicated by message ID), posts a status-bar completion notification, and queues
 * the next recurring occurrence.
 */
class SparkAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != IfxSparkScheduler.ACTION_EXECUTE_SCHEDULED_SPARK &&
            action != IfxSparkScheduler.ACTION_EXECUTE_DEMO_TIMER
        ) {
            return
        }

        val sparkId = intent.getStringExtra(IfxSparkScheduler.EXTRA_SPARK_ID)
            ?.takeIf { it.isNotBlank() }
            ?: return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repo = IfxLocalRepository.getInstance(appContext)
                if (repo.isSignedOut) return@launch
                repo.ensureInitialized { emptyList() }

                val sparkBeforeRun = repo.sparks.value.firstOrNull { it.id == sparkId } ?: return@launch
                val alreadyHasNotifAction = IfxWorkflowEngine.parseActions(sparkBeforeRun)
                    .any { it.kind == SparkActionKind.SEND_NOTIFICATION }
                val triggerKind = IfxWorkflowEngine.classifyTrigger(sparkBeforeRun)

                val dispatcher = IfxPlatformActionDispatcher(context = appContext)
                val language = UserPreferencesDataStore.observePreferences(appContext).first().language
                var executionContext = SparkExecutionContext(
                    language = language,
                    enforceStrictTriggerMatch = action == IfxSparkScheduler.ACTION_EXECUTE_SCHEDULED_SPARK
                )
                var shouldExecute = true
                var matchedEmailId: String? = null
                var isMailUnread = false

                suspend fun run(runContext: SparkExecutionContext): WorkflowExecutionOutcome? {
                    val outcome = repo.executeSpark(
                        sparkId = sparkId,
                        mode = RunExecutionMode.LIVE,
                        executionContext = runContext,
                        dispatcher = dispatcher
                    )
                    // Always confirm background execution in the status bar for Calendar/Notebook-only Sparks too
                    if (outcome != null &&
                        outcome.status == RunExecutionStatus.PASSED &&
                        !alreadyHasNotifAction &&
                        IfxPlatformActionDispatcher.hasNotificationPermission(appContext)
                    ) {
                        val (title, message) = IfxWorkflowEngine.doneNotification(sparkBeforeRun, runContext, outcome.summary)
                        dispatcher.sendNotification(
                            sparkId = "${sparkId}_done",
                            sparkTitle = sparkBeforeRun.title,
                            title = title,
                            message = message
                        )
                    }
                    return outcome
                }

                // The calendar may have changed since the alarm was set: it says what is about to start.
                if (CalendarWatch.follows(sparkBeforeRun)) {
                    val now = System.currentTimeMillis()
                    val waiting = CalendarWatch.waitingFor(appContext, sparkBeforeRun, now)
                    if (action == IfxSparkScheduler.ACTION_EXECUTE_SCHEDULED_SPARK) {
                        shouldExecute = false
                        val due = CalendarWatch.due(sparkBeforeRun, waiting, now)
                        CalendarWatch.markAnnounced(appContext, sparkId, due, now)
                        due.forEach { run(CalendarWatch.contextFor(it, language, now)) }
                    } else {
                        waiting.firstOrNull()?.let { executionContext = CalendarWatch.contextFor(it, language, now) }
                    }
                }

                // Background Gmail scan for Email-triggered Sparks
                if (triggerKind == SparkTriggerKind.EMAIL_KEYWORD) {
                    val emailHint = FirebaseAuthService.currentUser?.email
                    when (val auth = GmailAuthManager.authorize(appContext, emailHint)) {
                        is GmailAuthOutcome.Authorized -> {
                            val keyword = sparkBeforeRun.params
                                .firstOrNull { it.type == SparkParamType.KEYWORD }
                                ?.value?.takeIf { it.isNotBlank() }
                                ?: when (sparkBeforeRun.id) {
                                    "receipt_tracker" -> "receipt"
                                    "bill_due_alert" -> "bill"
                                    "deadline_email" -> "deadline"
                                    else -> ""
                                }
                            val isCheck = action == IfxSparkScheduler.ACTION_EXECUTE_SCHEDULED_SPARK
                            when (val scan = GmailInboxService.searchLatestMatchingEmail(auth.accessToken, keyword, onlyRecent = isCheck)) {
                                is GmailScanResult.Matched -> {
                                    val email = scan.message
                                    if (isCheck && GmailAuthManager.isProcessed(appContext, sparkId, email.id)) {
                                        // Already processed this exact email — skip silently until a new one arrives
                                        shouldExecute = false
                                    } else {
                                        val aiSchedule = GmailInboxService.analyzeFullEmailWithAi(email)
                                        matchedEmailId = email.id
                                        executionContext = email.runContext(aiSchedule, language)
                                        // Not read, for example without a connection: the next check tries again.
                                        shouldExecute = aiSchedule != null || !IfxWorkflowEngine.usesCalendar(sparkBeforeRun)
                                        isMailUnread = !shouldExecute
                                    }
                                }
                                else -> {
                                    shouldExecute = false
                                }
                            }
                        }
                        else -> {
                            shouldExecute = false
                        }
                    }
                }

                if (shouldExecute) {
                    val outcome = run(executionContext)

                    if (matchedEmailId != null && outcome != null && outcome.status != RunExecutionStatus.FAILED) {
                        GmailAuthManager.markProcessed(appContext, sparkId, matchedEmailId)
                    }
                }

                // Queue the next recurring cycle (strictly past the current minute so it never double-fires)
                if (action == IfxSparkScheduler.ACTION_EXECUTE_SCHEDULED_SPARK) {
                    val refreshed = repo.sparks.value.firstOrNull { it.id == sparkId }
                    if (refreshed != null && refreshed.enabled) {
                        // It was for this one time only.
                        if (IfxSparkScheduler.isOver(refreshed)) repo.upsertSpark(refreshed.copy(enabled = false))
                        if (isMailUnread) {
                            IfxSparkScheduler.syncSparkSchedule(appContext, refreshed, mailCheckInMs = IfxSparkScheduler.MAIL_RETRY_MS)
                        } else {
                            IfxSparkScheduler.syncSparkSchedule(appContext, refreshed, allowSameMinuteGrace = false)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/**
 * System broadcast receiver listening strictly to protected `BOOT_COMPLETED` and `MY_PACKAGE_REPLACED`
 * broadcasts so active scheduled Sparks automatically resume after a phone restart or app update.
 */
class SparkBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repo = IfxLocalRepository.getInstance(appContext)
                if (repo.isSignedOut) return@launch
                repo.ensureInitialized { emptyList() }
                IfxSparkScheduler.rescheduleAllEnabled(appContext, repo.sparks.value)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
