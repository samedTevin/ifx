package com.samedtevin.ifx.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.samedtevin.ifx.data.local.IfxLocalRepository
import com.samedtevin.ifx.data.local.RunExecutionMode
import com.samedtevin.ifx.data.local.RunExecutionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Non-exported internal [BroadcastReceiver] invoked by [IfxSparkScheduler] via explicit immutable [PendingIntent].
 * Runs the target Spark in the background (even if the UI is closed or device is offline), posts a status-bar
 * completion notification if the Spark didn't already send one, and queues the next recurring occurrence.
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
                repo.ensureInitialized { emptyList() }

                val sparkBeforeRun = repo.sparks.value.firstOrNull { it.id == sparkId } ?: return@launch
                val alreadyHasNotifAction = IfxWorkflowEngine.parseActions(sparkBeforeRun)
                    .any { it.kind == SparkActionKind.SEND_NOTIFICATION }

                val dispatcher = IfxPlatformActionDispatcher(context = appContext)
                val outcome = repo.executeSpark(
                    sparkId = sparkId,
                    mode = RunExecutionMode.LIVE,
                    executionContext = SparkExecutionContext(
                        enforceStrictTriggerMatch = action == IfxSparkScheduler.ACTION_EXECUTE_SCHEDULED_SPARK
                    ),
                    dispatcher = dispatcher
                )

                // Always confirm background execution in the status bar for Calendar/Notebook-only Sparks too
                if (outcome != null &&
                    outcome.status == RunExecutionStatus.PASSED &&
                    !alreadyHasNotifAction &&
                    IfxPlatformActionDispatcher.hasNotificationPermission(appContext)
                ) {
                    dispatcher.sendNotification(
                        sparkId = "${sparkId}_done",
                        sparkTitle = sparkBeforeRun.title,
                        title = "${sparkBeforeRun.title} executed",
                        message = outcome.summary
                    )
                }

                // Queue the next recurring cycle (strictly past the current minute so it never double-fires)
                if (action == IfxSparkScheduler.ACTION_EXECUTE_SCHEDULED_SPARK) {
                    val refreshed = repo.sparks.value.firstOrNull { it.id == sparkId }
                    if (refreshed != null && refreshed.enabled) {
                        IfxSparkScheduler.syncSparkSchedule(
                            context = appContext,
                            spark = refreshed,
                            allowSameMinuteGrace = false
                        )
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
                repo.ensureInitialized { emptyList() }
                IfxSparkScheduler.rescheduleAllEnabled(appContext, repo.sparks.value)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
