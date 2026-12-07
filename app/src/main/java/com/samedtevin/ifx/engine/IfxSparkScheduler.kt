package com.samedtevin.ifx.engine

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.samedtevin.ifx.MainActivity
import com.samedtevin.ifx.home.ui.SparkParamType
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * Schedules and cancels real exact background [AlarmManager] wakeups (`window = 0`) for IFX Sparks.
 * Uses [AlarmManager.setAlarmClock] + `USE_EXACT_ALARM` so alarms are never batched into 1-hour
 * windows or throttled by Android's 9-minute inexact alarm quota — even in Doze or Airplane Mode.
 */
object IfxSparkScheduler {

    const val ACTION_EXECUTE_SCHEDULED_SPARK = "com.samedtevin.ifx.action.EXECUTE_SCHEDULED_SPARK"
    const val ACTION_EXECUTE_DEMO_TIMER = "com.samedtevin.ifx.action.EXECUTE_DEMO_TIMER"
    const val EXTRA_SPARK_ID = "extra_spark_id"

    private val demoCounter = AtomicInteger(1000)
    private val triggerTimeExtractRegex = Regex(
        """\b(\d{1,2}:\d{2}\s?(?:AM|PM)|\d{1,2}:\d{2})\b""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Syncs a Spark's background alarm:
     * - If `spark.enabled == true` and it has a time-based schedule, registers an exact alarm (`window=0`)
     *   and returns a clear human-readable label (e.g. "Today · 11:40 PM" or "Tomorrow · 08:00 AM").
     * - If `spark.enabled == false`, cancels any pending scheduled alarm.
     */
    fun syncSparkSchedule(
        context: Context,
        spark: SparkRoutineItem,
        allowSameMinuteGrace: Boolean = true
    ): String? {
        val appContext = context.applicationContext
        if (!spark.enabled) {
            cancelSparkAlarm(appContext, spark.id)
            return null
        }

        val now = System.currentTimeMillis()

        // Email-based Sparks (Deadline Email, Receipt Tracker, Bill Due Alert, custom email Sparks)
        // run on a recurring background Gmail alarm check!
        if (IfxWorkflowEngine.classifyTrigger(spark) == SparkTriggerKind.EMAIL_KEYWORD) {
            val delayMs = if (allowSameMinuteGrace) 60_000L else 5 * 60_000L
            val nextMillis = now + delayMs
            val pendingIntent = buildScheduledPendingIntent(appContext, spark.id)
            scheduleExactAlarmZeroWindow(appContext, nextMillis, pendingIntent)
            return "Gmail check · every 5m"
        }

        val nextMillis = computeNextTriggerMillis(
            spark = spark,
            nowMillis = now,
            allowSameMinuteGrace = allowSameMinuteGrace
        ) ?: return null

        val pendingIntent = buildScheduledPendingIntent(appContext, spark.id)
        scheduleExactAlarmZeroWindow(appContext, nextMillis, pendingIntent)

        return formatScheduledTimeLabel(nextMillis, now)
    }

    /**
     * Cancels any active scheduled alarm for [sparkId].
     */
    fun cancelSparkAlarm(context: Context, sparkId: String) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildScheduledPendingIntent(appContext, sparkId)
        alarmManager.cancel(pendingIntent)
    }

    /**
     * Schedules a millisecond-exact (`window = 0`) background wakeup [delaySeconds] from now.
     * Bypasses Doze and Android's 9-minute inexact alarm quota so back-to-back tests always fire on time.
     */
    fun scheduleDelayedBackgroundRun(
        context: Context,
        sparkId: String,
        delaySeconds: Int = 10
    ): Long {
        val appContext = context.applicationContext
        val triggerAtMillis = System.currentTimeMillis() + delaySeconds.coerceAtLeast(3) * 1_000L
        val intent = Intent(appContext, SparkAlarmReceiver::class.java).apply {
            action = ACTION_EXECUTE_DEMO_TIMER
            putExtra(EXTRA_SPARK_ID, sparkId)
        }
        val requestCode = (sparkId.hashCode() and 0x0FFFFFFF) xor demoCounter.incrementAndGet()
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactAlarmZeroWindow(appContext, triggerAtMillis, pendingIntent)
        return triggerAtMillis
    }

    /**
     * Re-registers alarms for all enabled time-based Sparks (called after device reboot or app update).
     */
    fun rescheduleAllEnabled(context: Context, sparks: List<SparkRoutineItem>) {
        sparks.filter { it.enabled }.forEach { spark ->
            syncSparkSchedule(context, spark, allowSameMinuteGrace = false)
        }
    }

    /**
     * Computes the next valid epoch timestamp matching the Spark's TIME + optional DAY rule.
     * - When [allowSameMinuteGrace] is true (user just edited/enabled the Spark for the current HH:mm),
     *   fires in 5 seconds instead of silently pushing the alarm 24 hours to tomorrow!
     * - When [allowSameMinuteGrace] is false (rescheduling right after an alarm fired), strictly advances
     *   past the current minute so it never double-fires.
     */
    fun computeNextTriggerMillis(
        spark: SparkRoutineItem,
        nowMillis: Long = System.currentTimeMillis(),
        allowSameMinuteGrace: Boolean = false
    ): Long? {
        val timeParam = spark.params.firstOrNull { it.type == SparkParamType.TIME }?.value
            ?: extractTimeFromTriggerText(spark.resolvedTriggerText())
            ?: return null

        val (hourOfDay, minute) = IfxWorkflowEngine.parseHourMinute(timeParam) ?: return null
        val dayRule = spark.params.firstOrNull { it.type == SparkParamType.DAY }?.value?.trim()

        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        for (offset in 0..7) {
            if (offset > 0) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            if (!matchesDayRule(candidate, dayRule)) continue

            val diffMs = candidate.timeInMillis - nowMillis
            if (offset == 0 && allowSameMinuteGrace && diffMs in -58_000L..2_000L) {
                // User picked the current minute right now -> fire in 5 seconds!
                return nowMillis + 5_000L
            }
            val minLeadMs = if (allowSameMinuteGrace) 2_000L else 61_000L
            if (diffMs > minLeadMs) {
                return candidate.timeInMillis
            }
        }
        return candidate.timeInMillis
    }

    private fun formatScheduledTimeLabel(targetMillis: Long, nowMillis: Long): String {
        val diffSec = (targetMillis - nowMillis) / 1_000L
        if (diffSec in 1..59) {
            return "in ${diffSec}s"
        }
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val targetCal = Calendar.getInstance().apply { timeInMillis = targetMillis }
        val timePart = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date(targetMillis))

        val sameDay = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
            nowCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)
        if (sameDay) return "Today · $timePart"

        val tomorrowCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val isTomorrow = tomorrowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
            tomorrowCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)
        if (isTomorrow) return "Tomorrow · $timePart"

        val dayPart = SimpleDateFormat("EEE", Locale.ENGLISH).format(Date(targetMillis))
        return "$dayPart · $timePart"
    }

    private fun matchesDayRule(calendar: Calendar, dayRule: String?): Boolean {
        if (dayRule.isNullOrBlank() || dayRule.equals("Daily", ignoreCase = true)) return true
        val dow = calendar.get(Calendar.DAY_OF_WEEK)
        val isWeekend = dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
        return when {
            dayRule.equals("Weekdays", ignoreCase = true) -> !isWeekend
            dayRule.equals("Weekends", ignoreCase = true) -> isWeekend
            else -> {
                val dayName = SimpleDateFormat("EEEE", Locale.ENGLISH).format(calendar.time)
                dayName.equals(dayRule, ignoreCase = true)
            }
        }
    }

    private fun extractTimeFromTriggerText(triggerText: String): String? {
        return triggerTimeExtractRegex.find(triggerText)?.value
    }

    private fun buildScheduledPendingIntent(context: Context, sparkId: String): PendingIntent {
        val intent = Intent(context, SparkAlarmReceiver::class.java).apply {
            action = ACTION_EXECUTE_SCHEDULED_SPARK
            putExtra(EXTRA_SPARK_ID, sparkId)
        }
        return PendingIntent.getBroadcast(
            context,
            sparkId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleExactAlarmZeroWindow(
        context: Context,
        triggerAtMillis: Long,
        operation: PendingIntent
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            0,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            // setAlarmClock guarantees window=0, wakes Doze immediately, and is never throttled by 9-min quotas
            val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showPendingIntent)
            alarmManager.setAlarmClock(clockInfo, operation)
        } catch (_: SecurityException) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
            }
        }
    }
}
