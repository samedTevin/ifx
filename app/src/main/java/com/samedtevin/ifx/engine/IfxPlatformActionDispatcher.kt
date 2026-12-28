package com.samedtevin.ifx.engine

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.CalendarContract
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.samedtevin.ifx.MainActivity
import com.samedtevin.ifx.R
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.local.IfxLocalRepository
import com.samedtevin.ifx.data.local.NotebookEntry
import com.samedtevin.ifx.home.ui.IfxText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Real Android platform implementation of [IfxActionDispatcher], optimized for instant first-run speed:
 * - Pre-warms `com.android.providers.calendar` and caches the resolved target calendar ID on `Dispatchers.IO`.
 * - Batches `CalendarContract.Events` + `CalendarContract.Reminders` into a single atomic `applyBatch` IPC call.
 * - Tracks [lastCalendarEventStartMillis] so "Open Google Calendar ↗" jumps directly to the newly added event.
 */
class IfxPlatformActionDispatcher(
    context: Context,
    private val onInAppAlertDispatched: ((sparkTitle: String, message: String) -> Unit)? = null
) : IfxActionDispatcher {

    private val appContext = context.applicationContext
    private val localRepository = IfxLocalRepository.getInstance(appContext)
    private val warmUpScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cachedCalendar: ResolvedCalendar? = null

    @Volatile
    var lastCalendarEventStartMillis: Long? = null
        private set

    init {
        ensureNotificationChannel()
    }

    /**
     * Pre-warms the Android Calendar ContentProvider process and caches the primary writable calendar
     * in the background so the very first Calendar Spark run executes with zero cold-IPC delay.
     */
    fun warmUpAsync() {
        if (!hasCalendarPermissions(appContext) || cachedCalendar != null) return
        warmUpScope.launch {
            try {
                cachedCalendar = findWritableCalendar()
            } catch (_: Exception) {
            }
        }
    }

    override suspend fun sendNotification(
        sparkId: String,
        sparkTitle: String,
        title: String,
        message: String
    ): ActionDispatchResult {
        if (!hasNotificationPermission(appContext)) {
            return ActionDispatchResult(
                succeeded = false,
                detail = "Notification permission is not granted. Allow notifications to receive Spark alerts."
            )
        }

        val manager = NotificationManagerCompat.from(appContext)
        if (!manager.areNotificationsEnabled()) {
            return ActionDispatchResult(
                succeeded = false,
                detail = "System notifications are turned off for ifx in Android Settings."
            )
        }

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            sparkId.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID_SPARK_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_ifx)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val notificationId = (sparkId.hashCode() and 0x7FFFFFFF) + (System.currentTimeMillis() % 1000).toInt()
        return try {
            manager.notify(notificationId, notification)
            withContext(Dispatchers.Main) {
                onInAppAlertDispatched?.invoke(sparkTitle, message)
            }
            ActionDispatchResult(
                succeeded = true,
                detail = "Sent Android notification \"$title\""
            )
        } catch (_: SecurityException) {
            ActionDispatchResult(
                succeeded = false,
                detail = "Notification blocked by Android permission check."
            )
        }
    }

    override suspend fun saveNotebookNote(
        sparkId: String,
        sparkTitle: String,
        title: String,
        content: String,
        tags: List<String>,
        sourceKey: String?
    ): ActionDispatchResult {
        val now = System.currentTimeMillis()
        val id = sourceKey?.let { "note_mail_$it" } ?: "note_auto_${sparkId}_$now"
        if (localRepository.notes.value.any { it.id == id }) {
            return ActionDispatchResult(succeeded = true, detail = IfxText.NOTE_ALREADY_SAVED.of(AppLanguage.ENGLISH, title))
        }
        val entry = NotebookEntry(
            id = id,
            title = title,
            content = content,
            sourceSparkId = sparkId,
            sourceSparkTitle = sparkTitle,
            tags = tags,
            isPinned = false,
            isAutoGenerated = true,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        localRepository.saveNote(entry)
        withContext(Dispatchers.Main) {
            onInAppAlertDispatched?.invoke(sparkTitle, "Auto-saved \"$title\" to Offline Notebook.")
        }
        return ActionDispatchResult(
            succeeded = true,
            detail = "Saved offline note \"$title\" to Notebook"
        )
    }

    private data class ResolvedCalendar(
        val id: Long,
        val displayName: String
    )

    override suspend fun addCalendarEvent(
        title: String,
        description: String,
        startMillis: Long,
        durationMinutes: Int,
        reminderMinutes: Int,
        sourceKey: String?
    ): ActionDispatchResult {
        if (!hasCalendarPermissions(appContext)) {
            return ActionDispatchResult(
                succeeded = false,
                detail = "Calendar permission is not granted. Allow Calendar access to add events automatically."
            )
        }

        return withContext(Dispatchers.IO) {
            try {
                sourceKey?.let { findAddedEvent(it) }?.let { existingStart ->
                    lastCalendarEventStartMillis = existingStart
                    return@withContext ActionDispatchResult(
                        succeeded = true,
                        detail = IfxText.EVENT_ALREADY_ADDED.of(AppLanguage.ENGLISH, title)
                    )
                }
                val targetCalendar = cachedCalendar
                    ?: findWritableCalendar()?.also { cachedCalendar = it }
                    ?: ensureLocalOfflineCalendar()?.also { cachedCalendar = it }
                    ?: return@withContext ActionDispatchResult(
                        succeeded = false,
                        detail = "No writable Calendar found on this device."
                    )

                val safeDurationMs = durationMinutes.coerceAtLeast(15) * 60_000L
                val endMillis = startMillis + safeDurationMs
                val tzId = TimeZone.getDefault().id

                // Single atomic cross-process batch IPC for both Event + Reminder!
                val ops = ArrayList<ContentProviderOperation>(2)
                ops.add(
                    ContentProviderOperation.newInsert(CalendarContract.Events.CONTENT_URI)
                        .withValue(CalendarContract.Events.CALENDAR_ID, targetCalendar.id)
                        .withValue(CalendarContract.Events.TITLE, title)
                        .withValue(CalendarContract.Events.DESCRIPTION, description)
                        .withValue(CalendarContract.Events.DTSTART, startMillis)
                        .withValue(CalendarContract.Events.DTEND, endMillis)
                        .withValue(CalendarContract.Events.EVENT_TIMEZONE, tzId)
                        .withValue(CalendarContract.Events.HAS_ALARM, if (reminderMinutes > 0) 1 else 0)
                        .withValue(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_BUSY)
                        .build()
                )
                if (reminderMinutes > 0) {
                    ops.add(
                        ContentProviderOperation.newInsert(CalendarContract.Reminders.CONTENT_URI)
                            .withValueBackReference(CalendarContract.Reminders.EVENT_ID, 0)
                            .withValue(CalendarContract.Reminders.MINUTES, reminderMinutes)
                            .withValue(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
                            .build()
                    )
                }

                val results = appContext.contentResolver.applyBatch(CalendarContract.AUTHORITY, ops)
                if (results.isEmpty() || results[0].uri == null) {
                    cachedCalendar = null
                    return@withContext ActionDispatchResult(
                        succeeded = false,
                        detail = "Calendar provider rejected event insertion."
                    )
                }

                if (sourceKey != null) {
                    results[0].uri?.let { addedEvents().edit().putLong(sourceKey, ContentUris.parseId(it)).apply() }
                }
                lastCalendarEventStartMillis = startMillis
                val whenFormatted = SimpleDateFormat("EEE, d MMM · HH:mm", Locale.ENGLISH)
                    .format(Date(startMillis))

                withContext(Dispatchers.Main) {
                    onInAppAlertDispatched?.invoke(
                        title,
                        "Added \"$title\" to ${targetCalendar.displayName} ($whenFormatted)."
                    )
                }

                ActionDispatchResult(
                    succeeded = true,
                    detail = "Added \"$title\" to ${targetCalendar.displayName} ($whenFormatted, alert ${reminderMinutes}m before)"
                )
            } catch (_: SecurityException) {
                ActionDispatchResult(
                    succeeded = false,
                    detail = "Calendar access was denied by Android."
                )
            } catch (e: Exception) {
                cachedCalendar = null
                ActionDispatchResult(
                    succeeded = false,
                    detail = "Calendar insert error: ${e.localizedMessage ?: "unknown"}"
                )
            }
        }
    }

    /** Which calendar event was made from which email. */
    private fun addedEvents() = appContext.getSharedPreferences("ifx_added_events", Context.MODE_PRIVATE)

    /** When the event that was made from [sourceKey] starts, or null if there is none or the user has deleted it. */
    private fun findAddedEvent(sourceKey: String): Long? {
        val id = addedEvents().getLong(sourceKey, -1L).takeIf { it >= 0 } ?: return null
        return appContext.contentResolver.query(
            ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id),
            arrayOf(CalendarContract.Events.DTSTART, CalendarContract.Events.DELETED),
            null, null, null
        )?.use { row -> if (row.moveToFirst() && row.getInt(1) == 0) row.getLong(0) else null }
    }

    private fun findWritableCalendar(): ResolvedCalendar? {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.IS_PRIMARY,
            CalendarContract.Calendars.VISIBLE
        )
        val selection = "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?"
        val selectionArgs = arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString())

        var bestId = -1L
        var bestLabel = ""
        var bestScore = Int.MIN_VALUE

        appContext.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val accountName = cursor.getString(1).orEmpty()
                val accountType = cursor.getString(2).orEmpty()
                val displayName = cursor.getString(3).orEmpty()
                val isPrimary = cursor.getInt(4) == 1
                val isVisible = cursor.getInt(5) == 1

                var score = 0
                if (!accountType.equals(CalendarContract.ACCOUNT_TYPE_LOCAL, ignoreCase = true)) score += 100
                if (accountType.equals("com.google", ignoreCase = true)) score += 50
                if (accountName.equals(displayName, ignoreCase = true)) score += 30
                if (isPrimary) score += 20
                if (isVisible) score += 10

                if (score > bestScore) {
                    bestScore = score
                    bestId = id
                    bestLabel = displayName.ifBlank { accountName.ifBlank { "Calendar" } }
                }
            }
        }

        return if (bestId > 0L) ResolvedCalendar(bestId, bestLabel) else null
    }

    private fun ensureLocalOfflineCalendar(): ResolvedCalendar? {
        val accountName = "IFX Local"
        val accountType = CalendarContract.ACCOUNT_TYPE_LOCAL
        val syncUri = CalendarContract.Calendars.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, accountName)
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, accountType)
            .build()

        val values = ContentValues().apply {
            put(CalendarContract.Calendars.ACCOUNT_NAME, accountName)
            put(CalendarContract.Calendars.ACCOUNT_TYPE, accountType)
            put(CalendarContract.Calendars.NAME, "ifx_local_calendar")
            put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, "ifx Automations")
            put(CalendarContract.Calendars.CALENDAR_COLOR, 0xFF0B0C0E.toInt())
            put(
                CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
                CalendarContract.Calendars.CAL_ACCESS_OWNER
            )
            put(CalendarContract.Calendars.OWNER_ACCOUNT, accountName)
            put(CalendarContract.Calendars.VISIBLE, 1)
            put(CalendarContract.Calendars.SYNC_EVENTS, 1)
            put(CalendarContract.Calendars.CALENDAR_TIME_ZONE, TimeZone.getDefault().id)
        }

        val uri = appContext.contentResolver.insert(syncUri, values) ?: return null
        val id = ContentUris.parseId(uri).takeIf { it > 0 } ?: return null
        return ResolvedCalendar(id = id, displayName = "ifx Automations")
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID_SPARK_ALERTS,
                "ifx Spark Executions",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time notifications triggered by your active ifx Sparks"
            }
            val sysManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            sysManager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID_SPARK_ALERTS = "ifx_spark_alerts"

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun hasCalendarPermissions(context: Context): Boolean {
            val hasRead = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CALENDAR
            ) == PackageManager.PERMISSION_GRANTED
            val hasWrite = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_CALENDAR
            ) == PackageManager.PERMISSION_GRANTED
            return hasRead && hasWrite
        }
    }
}
