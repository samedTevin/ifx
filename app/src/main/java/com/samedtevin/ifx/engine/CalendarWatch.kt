package com.samedtevin.ifx.engine

import android.Manifest
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.local.IfxLocalRepository
import com.samedtevin.ifx.home.ui.IfxText
import com.samedtevin.ifx.home.ui.SparkParamType
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import com.samedtevin.ifx.home.ui.localizePresetParamValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import kotlin.math.roundToInt

/** One event of the user's calendar. */
data class CalendarEvent(
    val title: String,
    val startMillis: Long,
    val calendar: String = "",
    val location: String = ""
) {
    /** The same event in two calendars is one event. An event that was moved is a new one. */
    val key: String get() = "$startMillis|$title"
}

/** Sparks that run before the events in the user's calendar, such as "Meeting Heads-Up". */
object CalendarWatch {
    private const val DEFAULT_LEAD_MINUTES = 15
    private const val LOOK_AHEAD_MS = 7 * 24 * 60 * 60_000L
    private const val RIGHT_AWAY_MS = 5_000L
    private const val EARLY_MS = 30_000L
    private const val PREFS_NAME = "ifx_calendar_watch"

    /**
     * Whether [spark] waits for calendar events. One with a clock time runs then, and one that adds events
     * to the calendar would answer every event with another one.
     */
    fun follows(spark: SparkRoutineItem): Boolean =
        IfxWorkflowEngine.classifyTrigger(spark) == SparkTriggerKind.CALENDAR_UPCOMING &&
            spark.params.none { it.type == SparkParamType.TIME } &&
            IfxWorkflowEngine.parseActions(spark).none { it.kind == SparkActionKind.ADD_CALENDAR_EVENT }

    fun leadMillis(spark: SparkRoutineItem): Long {
        val written = spark.params.firstOrNull { it.type == SparkParamType.DURATION }?.value.orEmpty()
        return IfxWorkflowEngine.parseMinutesFromLabel(written, DEFAULT_LEAD_MINUTES) * 60_000L
    }

    /** The events in [events] that [spark] still has to announce, the next one first. */
    fun waitingFor(
        spark: SparkRoutineItem,
        events: List<CalendarEvent>,
        announced: Set<String>,
        nowMillis: Long
    ): List<CalendarEvent> {
        val dayRule = spark.params.firstOrNull { it.type == SparkParamType.DAY }?.value?.trim()
        return inChosenCalendar(spark, events)
            .filter { it.startMillis > nowMillis && it.key !in announced && isOnDay(it.startMillis, dayRule) }
            .distinctBy { it.key }
            .sortedBy { it.startMillis }
    }

    /** When [spark] has to run next. An event that was added late is announced right away. */
    fun nextRunMillis(spark: SparkRoutineItem, waiting: List<CalendarEvent>, nowMillis: Long): Long? =
        waiting.firstOrNull()?.let { maxOf(it.startMillis - leadMillis(spark), nowMillis + RIGHT_AWAY_MS) }

    /** Those of [waiting] that are close enough to be announced now. */
    fun due(spark: SparkRoutineItem, waiting: List<CalendarEvent>, nowMillis: Long): List<CalendarEvent> =
        waiting.filter { it.startMillis - leadMillis(spark) <= nowMillis + EARLY_MS }

    /** "Work" means the calendar with that name. If there is none, all are better than silence. */
    private fun inChosenCalendar(spark: SparkRoutineItem, events: List<CalendarEvent>): List<CalendarEvent> {
        val chosen = spark.params.firstOrNull { it.type == SparkParamType.DESTINATION }?.value?.trim().orEmpty()
        if (chosen.isEmpty() || chosen.equals("Primary", ignoreCase = true)) return events
        val names = AppLanguage.entries.map { localizePresetParamValue(chosen, it).lowercase() }.toSet()
        return events.filter { event ->
            val name = event.calendar.lowercase()
            name in names || name.split(Regex("""[^\p{L}\p{N}]+""")).any { it in names }
        }.ifEmpty { events }
    }

    private fun isOnDay(millis: Long, dayRule: String?): Boolean {
        if (parseRuleDate(dayRule) != null) return formatRuleDate(millis).equals(dayRule, ignoreCase = true)
        return IfxSparkScheduler.matchesDayRule(Calendar.getInstance().apply { timeInMillis = millis }, dayRule)
    }

    /** What [event] says in the notification and the note of a Spark that runs now. */
    fun contextFor(event: CalendarEvent, language: AppLanguage, nowMillis: Long = System.currentTimeMillis()) =
        SparkExecutionContext(
            sampleIncomingText = listOf(startText(event.startMillis, language), event.location).filter { it.isNotBlank() }.joinToString("\n"),
            eventTitleOverride = event.title,
            eventStartMillisOverride = event.startMillis,
            referenceTimeMillis = nowMillis,
            language = language
        )

    /** "Project meeting starts in 15 min (2:00 PM)" */
    fun announcement(title: String, startMillis: Long, nowMillis: Long, language: AppLanguage): String {
        val minutes = ((startMillis - nowMillis) / 60_000.0).roundToInt().coerceAtLeast(1)
        if (minutes > 90) return "$title · ${startText(startMillis, language)}"
        val time = DateFormat.getTimeInstance(DateFormat.SHORT, language.toJavaLocale()).format(Date(startMillis))
        return IfxText.EVENT_STARTS_IN.of(language, title, minutes.toString(), time)
    }

    private fun startText(startMillis: Long, language: AppLanguage): String = IfxText.EVENT_STARTS_AT.of(
        language,
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, language.toJavaLocale()).format(Date(startMillis))
    )

    fun canReadCalendar(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** [waitingFor] with the real calendar. */
    fun waitingFor(context: Context, spark: SparkRoutineItem, nowMillis: Long): List<CalendarEvent> =
        waitingFor(spark, readEvents(context, nowMillis, nowMillis + leadMillis(spark) + LOOK_AHEAD_MS), announced(context, spark.id), nowMillis)

    /** The user's own events with a time. Holidays, calendars of others and declined invitations are left out. */
    private fun readEvents(context: Context, fromMillis: Long, toMillis: Long): List<CalendarEvent> {
        if (!canReadCalendar(context)) return emptyList()
        val columns = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.STATUS,
            CalendarContract.Instances.SELF_ATTENDEE_STATUS,
            CalendarContract.Instances.CALENDAR_ACCESS_LEVEL
        )
        return try {
            CalendarContract.Instances.query(context.contentResolver, columns, fromMillis, toMillis)?.use { rows ->
                buildList {
                    while (rows.moveToNext()) {
                        val isMine = rows.getInt(7) >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR
                        val isCancelled = !rows.isNull(5) && rows.getInt(5) == CalendarContract.Events.STATUS_CANCELED
                        val isDeclined = rows.getInt(6) == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED
                        if (!isMine || isCancelled || isDeclined || rows.getInt(4) != 0) continue
                        val calendar = rows.getString(2).orEmpty()
                        add(
                            CalendarEvent(
                                title = rows.getString(0)?.trim().orEmpty().ifEmpty { calendar },
                                startMillis = rows.getLong(1),
                                calendar = calendar,
                                location = rows.getString(3)?.trim().orEmpty()
                            )
                        )
                    }
                }
            }.orEmpty()
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun announced(context: Context, sparkId: String): Set<String> =
        prefs(context).getStringSet(sparkId, null).orEmpty()

    /** Notes that [events] are announced, before it is done: a run that fails must not start again and again. */
    fun markAnnounced(context: Context, sparkId: String, events: List<CalendarEvent>, nowMillis: Long) {
        val stillToCome = announced(context, sparkId).filter { (it.substringBefore('|').toLongOrNull() ?: 0L) > nowMillis }
        prefs(context).edit().putStringSet(sparkId, (stillToCome + events.map { it.key }).toSet()).apply()
    }

    fun forgetAnnounced(context: Context, sparkId: String) {
        if (prefs(context).contains(sparkId)) prefs(context).edit().remove(sparkId).apply()
    }
}

/**
 * Woken by Android when the user's calendar changes, even if the app is closed: sets the alarms again for events that
 * are new, moved or gone. Looks a few times a day as well, for events that have come within reach.
 */
class CalendarWatchJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters): Boolean {
        scope.launch {
            val repo = IfxLocalRepository.getInstance(applicationContext)
            repo.ensureInitialized { emptyList() }
            val sparks = IfxSparkScheduler.rescheduleCalendarSparks(applicationContext, repo.sparks.value)
            // Asked for again before this one ends, so that no change in between is missed.
            if (sparks.isNotEmpty()) request(applicationContext)
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = true

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val JOB_ID = 71_015
        private const val LONGEST_WAIT_MS = 6 * 60 * 60_000L

        fun start(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            if (scheduler.getPendingJob(JOB_ID) == null) request(context)
        }

        private fun request(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            val calendar = JobInfo.TriggerContentUri(
                CalendarContract.CONTENT_URI,
                JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS
            )
            scheduler.schedule(
                JobInfo.Builder(JOB_ID, ComponentName(context, CalendarWatchJob::class.java))
                    .addTriggerContentUri(calendar)
                    .setTriggerContentUpdateDelay(1_000L)
                    .setTriggerContentMaxDelay(10_000L)
                    .setOverrideDeadline(LONGEST_WAIT_MS)
                    .build()
            )
        }
    }
}
