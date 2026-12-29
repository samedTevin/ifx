package com.samedtevin.ifx.home.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.R
import com.samedtevin.ifx.auth.AccountDeletion
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.samedtevin.ifx.auth.FirebaseAuthService
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.AppThemeMode
import com.samedtevin.ifx.data.UserPreferencesDataStore
import com.samedtevin.ifx.data.isOnline
import com.samedtevin.ifx.data.local.IfxLocalRepository
import com.samedtevin.ifx.data.local.RunExecutionMode
import com.samedtevin.ifx.data.local.RunExecutionStatus
import com.samedtevin.ifx.engine.CalendarWatch
import com.samedtevin.ifx.engine.IfxPlatformActionDispatcher
import com.samedtevin.ifx.engine.IfxSparkScheduler
import com.samedtevin.ifx.engine.IfxWorkflowEngine
import com.samedtevin.ifx.engine.SparkActionKind
import com.samedtevin.ifx.engine.SparkExecutionContext
import com.samedtevin.ifx.engine.SparkTriggerKind
import com.samedtevin.ifx.gmail.GmailAuthManager
import com.samedtevin.ifx.gmail.GmailAuthOutcome
import com.samedtevin.ifx.gmail.GmailInboxService
import com.samedtevin.ifx.gmail.GmailScanResult
import com.samedtevin.ifx.gmail.runContext
import com.samedtevin.ifx.register.ui.ImageStorageUtils
import com.samedtevin.ifx.ui.components.rememberProfilePhoto
import com.samedtevin.ifx.ui.navigation.BackStack
import com.samedtevin.ifx.ui.theme.IFXTheme
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter
import com.samedtevin.ifx.welcome.SavedAccountInfo
import java.io.Serializable
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SparkParamType {
    TIME,
    DAY,
    KEYWORD,
    ACTIVITY,
    DURATION,
    DESTINATION
}

/**
 * Editable parameter for an IFX Official Spark so users can customize inputs (e.g., time 10:00 AM -> 2:00 PM,
 * routine "Go to school" -> "Go to gym") while keeping the core automation flow reliable & engine-ready.
 */
data class SparkEditableParam(
    val key: String,
    val label: String,
    val value: String,
    val type: SparkParamType,
    val appliesToTrigger: Boolean = true,
    val presets: List<String> = emptyList()
) : Serializable

/**
 * Data model representing a customizable Spark automation card + its flowchart & live countable state.
 */
data class SparkRoutineItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val enabled: Boolean = true,
    val runsToday: Int = 1,
    val iconRes: Int = R.drawable.ic_tile_mail,
    val secondaryIconRes: Int = R.drawable.ic_tile_cal,
    val topic: SparkTopic = SparkTopic.CUSTOM,
    val primaryIcon: SparkIconKind = SparkIconKind.GEMINI_AGENT,
    val actionIcon: SparkIconKind = SparkIconKind.NOTEBOOK_PAGE,
    val isOfficial: Boolean = false,
    val activeUsersCount: Int = 1,
    val totalRunsCount: Int = 0,
    val about: String = "Runs automatically when your trigger matches.",
    val triggerTitle: String = "New event arrives",
    val triggerTemplate: String = "",
    val actions: List<String> = listOf("Run automated action"),
    val actionTemplates: List<String> = emptyList(),
    val sparkCode: String = "IFX-1042",
    val params: List<SparkEditableParam> = emptyList(),
    val customColorHex: String? = null,
    val isFavorite: Boolean = false
) : Serializable {

    private fun interpolate(template: String): String {
        var result = template
        params.forEach { param ->
            val displayVal = param.value.ifBlank { "…" }
            result = result.replace("{${param.key}}", displayVal)
        }
        return result
    }

    fun resolvedTriggerText(): String {
        return if (triggerTemplate.isNotBlank()) interpolate(triggerTemplate) else triggerTitle
    }

    fun resolvedActions(): List<String> {
        return if (actionTemplates.isNotEmpty()) {
            actionTemplates.map { interpolate(it) }
        } else {
            actions
        }
    }

    fun withSyncedSubtitle(): SparkRoutineItem {
        if (!isOfficial || params.isEmpty()) return this
        val summary = params.joinToString(" · ") { it.value }
        return copy(subtitle = summary)
    }
}

/**
 * Data model representing an interactive notification item in the Notification Center.
 */
data class SparkNotificationItem(
    val id: String,
    val sparkTitle: String,
    val message: String,
    val timestamp: String,
    val isRead: Boolean = false,
    val iconRes: Int = R.drawable.ic_tile_mail,
    val iconKind: SparkIconKind = SparkIconKind.BELL_ALERT
) : Serializable

enum class HomeNavTab(val label: String) {
    HOME("Home"),
    BUILDER("Builder"),
    NOTEBOOK("Notebook"),
    PROFILE("Profile")
}

enum class SparkCategory(
    val label: String,
    val recommendation: String,
    val iconKind: SparkIconKind
) {
    ALL("All", "Browse all official and custom Sparks", SparkIconKind.BELL_ALERT),
    FAVORITES("Favorites", "Your starred Sparks for quick access", SparkIconKind.GEMINI_AGENT),
    RECOMMENDED("Recommended", "Picked to automate your daily essentials", SparkIconKind.GEMINI_AGENT),
    MOST_POPULAR("Most Popular", "Most connected Sparks across ifx", SparkIconKind.WEEKLY_CHART),
    HEALTHY("Healthy", "Suggested for better rest, habits, and focus", SparkIconKind.HABIT_ROUTINE),
    PRODUCTIVITY("Productivity", "Keep deadlines, briefings, and meetings on track", SparkIconKind.CALENDAR_EVENT),
    FINANCE("Finance", "Track receipts and bill due dates automatically", SparkIconKind.RECEIPT_DOC),
    MY_SPARKS("My Sparks", "Custom workflows created by you or AI", SparkIconKind.CLOCK_TRIGGER)
}

private fun filterSparksByCategory(
    sparks: List<SparkRoutineItem>,
    category: SparkCategory
): List<SparkRoutineItem> = when (category) {
    SparkCategory.RECOMMENDED -> {
        val featuredIds = setOf("deadline_email", "morning_briefing", "routine_reminder", "focus_session")
        sparks.filter { !it.isOfficial || it.id in featuredIds }
    }
    SparkCategory.MOST_POPULAR -> sparks.sortedWith(
        compareByDescending<SparkRoutineItem> { it.totalRunsCount }.thenByDescending { it.enabled }
    )
    SparkCategory.HEALTHY -> sparks.filter {
        it.topic == SparkTopic.ROUTINE || it.topic == SparkTopic.NIGHT || it.topic == SparkTopic.FOCUS
    }
    SparkCategory.PRODUCTIVITY -> sparks.filter {
        it.topic == SparkTopic.EMAIL || it.topic == SparkTopic.SCHEDULE || it.topic == SparkTopic.REVIEW
    }
    SparkCategory.FINANCE -> sparks.filter { it.topic == SparkTopic.FINANCE }
    SparkCategory.MY_SPARKS -> sparks.filter { !it.isOfficial }
    SparkCategory.FAVORITES -> sparks.filter { it.isFavorite }
    SparkCategory.ALL -> sparks
}

/**
 * 8 foundational Sparks created by IFX. Each carries structured [SparkEditableParam] keys
 * ready to bind directly to background workers/schedulers later. Users can customize inputs
 * (time, routine, keyword, etc.), while fully editing only Sparks they create themselves.
 */
internal fun defaultPreferenceSparks(): List<SparkRoutineItem> = listOf(
    SparkRoutineItem(
        id = "deadline_email",
        title = "Deadline Email",
        subtitle = "deadline · 1 day before",
        enabled = false,
        runsToday = 0,
        iconRes = R.drawable.ic_tile_mail,
        secondaryIconRes = R.drawable.ic_tile_cal,
        topic = SparkTopic.EMAIL,
        primaryIcon = SparkIconKind.MAIL_DEADLINE,
        actionIcon = SparkIconKind.CALENDAR_EVENT,
        isOfficial = true,
        activeUsersCount = 0,
        totalRunsCount = 0,
        about = "Watches your inbox for deadline emails and saves them to Calendar and Notebook automatically.",
        triggerTitle = "Email arrives containing deadline",
        triggerTemplate = "Email arrives containing \"{keyword}\"",
        actions = listOf("Add to Calendar & save a note"),
        actionTemplates = listOf(
            "Add Calendar reminder ({lead_time})",
            "Save summary to Notebook"
        ),
        sparkCode = "IFX-DL01",
        params = listOf(
            SparkEditableParam(
                key = "keyword",
                label = "Keyword",
                value = "deadline",
                type = SparkParamType.KEYWORD,
                appliesToTrigger = true,
                presets = listOf("deadline", "due date", "exam", "submission")
            ),
            SparkEditableParam(
                key = "lead_time",
                label = "Reminder",
                value = "1 day before",
                type = SparkParamType.DURATION,
                appliesToTrigger = false,
                presets = listOf("1 hour before", "1 day before", "3 days before")
            )
        )
    ),
    SparkRoutineItem(
        id = "morning_briefing",
        title = "Morning Briefing",
        subtitle = "08:00 AM · Weekdays",
        enabled = false,
        runsToday = 0,
        iconRes = R.drawable.ic_tile_bell,
        secondaryIconRes = R.drawable.ic_tile_cal,
        topic = SparkTopic.SCHEDULE,
        primaryIcon = SparkIconKind.SUN_BRIEFING,
        actionIcon = SparkIconKind.LIST_BRIEF,
        isOfficial = true,
        activeUsersCount = 0,
        totalRunsCount = 0,
        about = "Sends one short briefing notification with your upcoming events and priorities.",
        triggerTitle = "Clock hits 08:00 AM",
        triggerTemplate = "Clock hits {time} ({repeat})",
        actions = listOf("Send daily briefing notification"),
        actionTemplates = listOf("Send daily briefing notification"),
        sparkCode = "IFX-MB02",
        params = listOf(
            SparkEditableParam(
                key = "time",
                label = "Time",
                value = "08:00 AM",
                type = SparkParamType.TIME,
                appliesToTrigger = true,
                presets = listOf("07:00 AM", "08:00 AM", "09:00 AM", "10:00 AM")
            ),
            SparkEditableParam(
                key = "repeat",
                label = "Repeat",
                value = "Weekdays",
                type = SparkParamType.DAY,
                appliesToTrigger = true,
                presets = listOf("Daily", "Weekdays", "Weekends")
            )
        )
    ),
    SparkRoutineItem(
        id = "routine_reminder",
        title = "Routine Reminder",
        subtitle = "10:00 AM · Go to school",
        enabled = false,
        runsToday = 0,
        iconRes = R.drawable.ic_tile_bell,
        secondaryIconRes = R.drawable.ic_tile_notebook,
        topic = SparkTopic.ROUTINE,
        primaryIcon = SparkIconKind.CLOCK_TRIGGER,
        actionIcon = SparkIconKind.HABIT_ROUTINE,
        isOfficial = true,
        activeUsersCount = 0,
        totalRunsCount = 0,
        about = "Nudges you on schedule for any daily habit — switch the time or activity anytime.",
        triggerTitle = "Clock hits 10:00 AM",
        triggerTemplate = "Clock hits {time}",
        actions = listOf("Remind: Go to school"),
        actionTemplates = listOf("Send reminder: \"{activity}\""),
        sparkCode = "IFX-RR03",
        params = listOf(
            SparkEditableParam(
                key = "time",
                label = "Time",
                value = "10:00 AM",
                type = SparkParamType.TIME,
                appliesToTrigger = true,
                presets = listOf("08:00 AM", "10:00 AM", "02:00 PM", "06:00 PM", "08:00 PM")
            ),
            SparkEditableParam(
                key = "activity",
                label = "Activity",
                value = "Go to school",
                type = SparkParamType.ACTIVITY,
                appliesToTrigger = false,
                presets = listOf("Go to school", "Go to gym", "Drink water", "Walk outside", "Read 20 pages")
            )
        )
    ),
    SparkRoutineItem(
        id = "focus_session",
        title = "Focus Session",
        subtitle = "02:00 PM · 45 min · Deep Work",
        enabled = false,
        runsToday = 0,
        iconRes = R.drawable.ic_tile_cal,
        secondaryIconRes = R.drawable.ic_tile_bell,
        topic = SparkTopic.FOCUS,
        primaryIcon = SparkIconKind.FOCUS_TIMER,
        actionIcon = SparkIconKind.SILENT_DND,
        isOfficial = true,
        activeUsersCount = 0,
        totalRunsCount = 0,
        about = "Starts a distraction-free block at your preferred time and notifies you when it ends.",
        triggerTitle = "Clock hits 02:00 PM",
        triggerTemplate = "Clock hits {time}",
        actions = listOf("Start 45 min Deep Work session"),
        actionTemplates = listOf("Start {duration} \"{label}\" session"),
        sparkCode = "IFX-FS04",
        params = listOf(
            SparkEditableParam(
                key = "time",
                label = "Start time",
                value = "02:00 PM",
                type = SparkParamType.TIME,
                appliesToTrigger = true,
                presets = listOf("09:00 AM", "02:00 PM", "04:00 PM", "08:00 PM")
            ),
            SparkEditableParam(
                key = "duration",
                label = "Duration",
                value = "45 min",
                type = SparkParamType.DURATION,
                appliesToTrigger = false,
                presets = listOf("25 min", "45 min", "60 min", "90 min")
            ),
            SparkEditableParam(
                key = "label",
                label = "Session",
                value = "Deep Work",
                type = SparkParamType.ACTIVITY,
                appliesToTrigger = false,
                presets = listOf("Deep Work", "Study", "Coding", "Reading")
            )
        )
    ),
    SparkRoutineItem(
        id = "meeting_headsup",
        title = "Meeting Heads-Up",
        subtitle = "15 min before · Primary",
        enabled = false,
        runsToday = 0,
        iconRes = R.drawable.ic_tile_cal,
        secondaryIconRes = R.drawable.ic_tile_notebook,
        topic = SparkTopic.SCHEDULE,
        primaryIcon = SparkIconKind.CALENDAR_EVENT,
        actionIcon = SparkIconKind.VIDEO_MEET,
        isOfficial = true,
        activeUsersCount = 0,
        totalRunsCount = 0,
        about = "Alerts you before Calendar events start and opens a quick note to capture takeaways.",
        triggerTitle = "Calendar event starts in 15 min",
        triggerTemplate = "{calendar} event starts {lead_time}",
        actions = listOf("Send heads-up & open prep note"),
        actionTemplates = listOf("Send heads-up & open prep note"),
        sparkCode = "IFX-MH05",
        params = listOf(
            SparkEditableParam(
                key = "lead_time",
                label = "Alert before",
                value = "15 min before",
                type = SparkParamType.DURATION,
                appliesToTrigger = true,
                presets = listOf("5 min before", "15 min before", "30 min before")
            ),
            SparkEditableParam(
                key = "calendar",
                label = "Calendar",
                value = "Primary",
                type = SparkParamType.DESTINATION,
                appliesToTrigger = true,
                presets = listOf("Primary", "Work", "University")
            )
        )
    ),
    SparkRoutineItem(
        id = "weekly_review",
        title = "Weekly Review",
        subtitle = "Sunday · 07:00 PM",
        enabled = false,
        runsToday = 0,
        iconRes = R.drawable.ic_tile_notebook,
        secondaryIconRes = R.drawable.ic_tile_bell,
        topic = SparkTopic.REVIEW,
        primaryIcon = SparkIconKind.WEEKLY_CHART,
        actionIcon = SparkIconKind.TROPHY_STAR,
        isOfficial = true,
        activeUsersCount = 0,
        totalRunsCount = 0,
        about = "Compiles your completed tasks and saves a clean weekly summary in your Notebook.",
        triggerTitle = "Every Sunday at 07:00 PM",
        triggerTemplate = "Every {day} at {time}",
        actions = listOf("Save weekly summary to Notebook"),
        actionTemplates = listOf("Save weekly summary to Notebook"),
        sparkCode = "IFX-WR06",
        params = listOf(
            SparkEditableParam(
                key = "day",
                label = "Day",
                value = "Sunday",
                type = SparkParamType.DAY,
                appliesToTrigger = true,
                presets = listOf("Friday", "Saturday", "Sunday")
            ),
            SparkEditableParam(
                key = "time",
                label = "Time",
                value = "07:00 PM",
                type = SparkParamType.TIME,
                appliesToTrigger = true,
                presets = listOf("05:00 PM", "07:00 PM", "09:00 PM")
            )
        )
    ),
    SparkRoutineItem(
        id = "night_winddown",
        title = "Night Wind-Down",
        subtitle = "11:00 PM · Prepare for sleep",
        enabled = false,
        runsToday = 0,
        iconRes = R.drawable.ic_tile_bell,
        secondaryIconRes = R.drawable.ic_tile_notebook,
        topic = SparkTopic.NIGHT,
        primaryIcon = SparkIconKind.MOON_SLEEP,
        actionIcon = SparkIconKind.BED_REST,
        isOfficial = true,
        activeUsersCount = 0,
        totalRunsCount = 0,
        about = "Reminds you to wind down on time so tomorrow starts rested and organized.",
        triggerTitle = "Clock hits 11:00 PM",
        triggerTemplate = "Clock hits {time}",
        actions = listOf("Remind: Prepare for sleep"),
        actionTemplates = listOf("Remind: \"{activity}\""),
        sparkCode = "IFX-NW07",
        params = listOf(
            SparkEditableParam(
                key = "time",
                label = "Bedtime",
                value = "11:00 PM",
                type = SparkParamType.TIME,
                appliesToTrigger = true,
                presets = listOf("10:00 PM", "10:30 PM", "11:00 PM", "11:30 PM")
            ),
            SparkEditableParam(
                key = "activity",
                label = "Reminder",
                value = "Prepare for sleep",
                type = SparkParamType.ACTIVITY,
                appliesToTrigger = false,
                presets = listOf("Prepare for sleep", "Plan tomorrow", "Charge phone", "Read in bed")
            )
        )
    ),
    SparkRoutineItem(
        id = "receipt_tracker",
        title = "Receipt Tracker",
        subtitle = "receipt · Expenses",
        enabled = false,
        runsToday = 0,
        iconRes = R.drawable.ic_tile_mail,
        secondaryIconRes = R.drawable.ic_tile_notebook,
        topic = SparkTopic.FINANCE,
        primaryIcon = SparkIconKind.RECEIPT_DOC,
        actionIcon = SparkIconKind.WALLET_VAULT,
        isOfficial = true,
        activeUsersCount = 0,
        totalRunsCount = 0,
        about = "Catches purchase confirmations in your inbox and logs them neatly in your Notebook.",
        triggerTitle = "Email arrives containing receipt",
        triggerTemplate = "Email arrives containing \"{keyword}\"",
        actions = listOf("Save entry to Expenses Notebook"),
        actionTemplates = listOf("Log entry in \"{folder}\" Notebook"),
        sparkCode = "IFX-RT08",
        params = listOf(
            SparkEditableParam(
                key = "keyword",
                label = "Keyword",
                value = "receipt",
                type = SparkParamType.KEYWORD,
                appliesToTrigger = true,
                presets = listOf("receipt", "invoice", "order", "payment")
            ),
            SparkEditableParam(
                key = "folder",
                label = "Notebook",
                value = "Expenses",
                type = SparkParamType.DESTINATION,
                appliesToTrigger = false,
                presets = listOf("Expenses", "Subscriptions", "Personal")
            )
        )
    ),
    SparkRoutineItem(
        id = "bill_due_alert",
        title = "Bill Due Alert",
        subtitle = "bill due · 2 days before",
        enabled = false,
        runsToday = 0,
        iconRes = R.drawable.ic_tile_cal,
        secondaryIconRes = R.drawable.ic_tile_bell,
        topic = SparkTopic.FINANCE,
        primaryIcon = SparkIconKind.WALLET_VAULT,
        actionIcon = SparkIconKind.BELL_ALERT,
        isOfficial = true,
        activeUsersCount = 0,
        totalRunsCount = 0,
        about = "Spots upcoming bills in your inbox and reminds you before the due date.",
        triggerTitle = "Email arrives containing bill due",
        triggerTemplate = "Email arrives containing \"{keyword}\"",
        actions = listOf("Remind 2 days before due date"),
        actionTemplates = listOf("Send reminder ({lead_time})"),
        sparkCode = "IFX-BD09",
        params = listOf(
            SparkEditableParam(
                key = "keyword",
                label = "Keyword",
                value = "bill due",
                type = SparkParamType.KEYWORD,
                appliesToTrigger = true
            ),
            SparkEditableParam(
                key = "lead_time",
                label = "Reminder",
                value = "2 days before",
                type = SparkParamType.DURATION,
                appliesToTrigger = false
            )
        )
    )
)

private fun defaultNotifications(): List<SparkNotificationItem> = emptyList()

@Composable
private fun PasswordDialog(title: String, text: String, error: String?, isBusy: Boolean, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var password by remember { mutableStateOf("") }
    val fg = if (LocalIfxIsDark.current) Color.White else IfxBlack
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (LocalIfxIsDark.current) Color(0xFF161A18) else Color.White,
        shape = RoundedCornerShape(26.dp),
        title = { Text(title, fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = fg) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text, fontFamily = Inter, fontSize = 14.sp, color = fg)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(LocalIfxStrings.current.passwordLabel) },
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = fg, unfocusedTextColor = fg, errorTextColor = fg, cursorColor = fg,
                        focusedBorderColor = fg, focusedLabelColor = fg, unfocusedLabelColor = fg
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(password) }, enabled = password.isNotEmpty() && !isBusy) {
                Text(title, fontFamily = Inter, fontWeight = FontWeight.ExtraBold, color = Color(0xFFE5484D))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text(LocalIfxStrings.current.cancel, fontFamily = Inter, color = fg) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    account: SavedAccountInfo? = null,
    initialEmptyState: Boolean = true,
    onAccountUpdated: (SavedAccountInfo) -> Unit = {},
    onLogoutClick: () -> Unit = {},
    onSwitchAccountClick: () -> Unit = {},
    onSignInClick: () -> Unit = {},
    onGoogleSignInClick: () -> Unit = {},
    onDeleteAccount: suspend (password: String?) -> AccountDeletion = { AccountDeletion.DELETED },
    onAccountDeleted: () -> Unit = {},
    ownerKey: String = "guest"
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val isGuest = account == null || account.provider.equals("Guest", ignoreCase = true)

    // Offline-first SQLite repository (persists Sparks, Notebook notes, and Run History locally)
    val localRepo = remember(context) { IfxLocalRepository.getInstance(context) }
    val persistedSparks by localRepo.sparks.collectAsState()
    val persistedNotes by localRepo.notes.collectAsState()
    val persistedRunHistory by localRepo.runHistory.collectAsState()
    val isLocalDbLoaded by localRepo.isLoaded.collectAsState()

    // Fallback to starter Sparks while SQLite initializes on first frame (~2ms)
    var isOwnData by remember { mutableStateOf(localRepo.openOwner == ownerKey) }
    val sparks = if (isLocalDbLoaded && isOwnData) persistedSparks else remember { defaultPreferenceSparks() }

    // Two-state home flow: State 1 = Empty State, State 2 = Specialized Sparks State (persisted in DataStore)
    var isEmptyState by rememberSaveable { mutableStateOf(initialEmptyState) }
    var selectedSparkId by rememberSaveable { mutableStateOf<String?>("deadline_email") }
    var detailSparkId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingSparkId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedCategory by rememberSaveable { mutableStateOf(SparkCategory.ALL) }
    var geminiSuggestionAdded by rememberSaveable { mutableStateOf(false) }

    // Interactive Notifications state
    var notifications by rememberSaveable { mutableStateOf(defaultNotifications()) }
    var showNotificationsSheet by rememberSaveable { mutableStateOf(false) }

    var selectedTab by rememberSaveable { mutableStateOf(HomeNavTab.HOME) }

    // Modal sheets for Profile/Photo customization and AI Spark Creator
    var showProfileSheet by rememberSaveable { mutableStateOf(false) }
    var showSparkBuilderSheet by rememberSaveable { mutableStateOf(false) }
    var showAiCreatorSheet by rememberSaveable { mutableStateOf(false) }
    var showAssistantScreen by rememberSaveable { mutableStateOf(false) }
    // The voice assistant welcomes the user in the first conversation after the app was opened.
    var isVoiceWelcomeDue by rememberSaveable { mutableStateOf(true) }
    var showConnectedAppsScreen by rememberSaveable { mutableStateOf(false) }
    var isFloatingAiHidden by rememberSaveable { mutableStateOf(false) }
    var guestUpgradeFeature by remember { mutableStateOf<GuestLockedFeature?>(null) }
    var inAppNotice by remember { mutableStateOf<Pair<String, String>?>(null) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    // Null: the password is not needed. Otherwise whether the one before was wrong.
    var wasPasswordWrong by remember { mutableStateOf<Boolean?>(null) }
    var undoBanner by remember { mutableStateOf<IfxUndoBannerState?>(null) }

    LaunchedEffect(inAppNotice) {
        if (inAppNotice != null) {
            delay(3200L)
            inAppNotice = null
        }
    }

    fun openAiCreatorOrPromptGuest() {
        if (isGuest) {
            guestUpgradeFeature = GuestLockedFeature.CREATE_AI_SPARK
        } else {
            showAiCreatorSheet = true
        }
    }

    // Guided App Tour state (shown once to newcomers; skipped/completed persisted in DataStore)
    var showTourInviteDialog by rememberSaveable { mutableStateOf(false) }
    var isTourActive by rememberSaveable { mutableStateOf(false) }
    var tourStepIndex by rememberSaveable { mutableIntStateOf(0) }
    var wasEmptyBeforeTour by rememberSaveable { mutableStateOf(initialEmptyState) }

    // Persisted Profile preferences (Theme & Language provided app-wide by MainActivity)
    val themeMode = LocalIfxThemeMode.current
    val appLanguage = LocalIfxLanguage.current
    fun showGmailProblem(message: String) {
        val known = if (isOnline(context)) listOf(IfxText.NEEDS_INTERNET, IfxText.GMAIL_NOT_REACHED, IfxText.GMAIL_NOT_ON_PHONE).firstOrNull { it.en == message } else IfxText.NEEDS_INTERNET
        inAppNotice = "Gmail" to (known?.of(appLanguage) ?: message)
    }
    val strings = LocalIfxStrings.current
    val setAppLanguage = LocalIfxSetLanguage.current
    val setThemeMode = LocalIfxSetThemeMode.current
    val isDarkTheme = LocalIfxIsDark.current

    fun updateEmptyState(targetEmpty: Boolean) {
        isEmptyState = targetEmpty
        coroutineScope.launch {
            UserPreferencesDataStore.setHomeEmptyState(context, targetEmpty, ownerKey)
        }
    }

    LaunchedEffect(Unit) {
        val isNewHere = localRepo.openFor(ownerKey)
        localRepo.ensureInitialized { defaultPreferenceSparks() }
        isOwnData = true
        val prefs = UserPreferencesDataStore.readPreferences(context)
        UserPreferencesDataStore.isHomeEmpty(context, ownerKey, localRepo.hasFirstFile)?.let { isEmptyState = it }
        withContext(Dispatchers.IO) {
            if (isNewHere) IfxSparkScheduler.rescheduleAllEnabled(context, localRepo.sparks.value)
            else IfxSparkScheduler.rescheduleCalendarSparks(context, localRepo.sparks.value)
        }
        if (!prefs.hasSeenAppTour) {
            showTourInviteDialog = true
        }
    }

    // Automatically direct user to each tab & state as they step through the Guided App Tour
    LaunchedEffect(isTourActive, tourStepIndex) {
        if (isTourActive) {
            val step = AppTourCatalog.steps.getOrNull(tourStepIndex) ?: return@LaunchedEffect
            selectedTab = step.targetTab
            if (step.targetTab == HomeNavTab.HOME) {
                isEmptyState = !step.showSampleSparksOnHome && wasEmptyBeforeTour
            }
        }
    }

    // Dynamic profile photo state: uses account.photoUri or studio avatar preset, falling back to initials placeholder
    var customPhotoUri by rememberSaveable(account?.photoUri) { mutableStateOf(account?.photoUri) }
    var studioAvatarIndex by rememberSaveable { mutableIntStateOf(0) }
    var customDisplayName by rememberSaveable(account?.fullName) {
        mutableStateOf(
            when {
                isGuest -> "Alex"
                account.firstName.isNotBlank() -> account.firstName
                else -> "Alex"
            }
        )
    }

    val currentInitials = remember(customDisplayName, account?.initials) {
        if (account != null && account.initials.isNotBlank() && customDisplayName == account.firstName) {
            account.initials
        } else {
            SavedAccountInfo.computeInitials(customDisplayName)
        }
    }

    fun deleteAccount(password: String?) {
        if (isDeletingAccount) return
        coroutineScope.launch {
            isDeletingAccount = true
            val result = try { onDeleteAccount(password) } finally { isDeletingAccount = false }
            wasPasswordWrong = when (result) {
                AccountDeletion.NEEDS_PASSWORD -> false
                AccountDeletion.WRONG_PASSWORD -> true
                else -> null
            }
            if (wasPasswordWrong != null) return@launch
            // What is on the phone goes only together with the account on the server.
            val problem = when (result) {
                AccountDeletion.DELETED -> null
                AccountDeletion.NO_INTERNET -> IfxText.ACCOUNT_KEPT_OFFLINE
                AccountDeletion.SIGN_IN_AGAIN -> IfxText.ACCOUNT_KEPT_SIGN_IN
                else -> IfxText.ACCOUNT_KEPT
            }
            if (problem != null) {
                inAppNotice = strings.deleteAccount to problem.of(appLanguage)
                return@launch
            }
            sparks.forEach { IfxSparkScheduler.cancelSparkAlarm(context, it.id) }
            localRepo.wipeAllUserData(defaultPreferenceSparks())
            UserPreferencesDataStore.setHomeEmptyState(context, true, ownerKey)
            customDisplayName = "Alex"
            customPhotoUri = null
            studioAvatarIndex = 0
            isEmptyState = true
            setThemeMode(AppThemeMode.LIGHT)
            onAccountDeleted()
        }
    }

    wasPasswordWrong?.let { wasWrong ->
        PasswordDialog(
            title = strings.deleteAccount,
            text = IfxText.CONFIRM_WITH_PASSWORD.of(appLanguage),
            error = if (wasWrong) IfxText.WRONG_PASSWORD.of(appLanguage) else null,
            isBusy = isDeletingAccount,
            onConfirm = { deleteAccount(it) },
            onDismiss = { if (!isDeletingAccount) wasPasswordWrong = null }
        )
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                // The gallery only lends the photo until the app is closed, so ifx keeps its own copy
                val savedPhoto = withContext(Dispatchers.IO) { ImageStorageUtils.copyUri(context, uri) } ?: return@launch
                customPhotoUri = savedPhoto
                studioAvatarIndex = 0
                UserPreferencesDataStore.updateProfilePhoto(context, savedPhoto)
                if (account != null) {
                    onAccountUpdated(account.copy(photoUri = savedPhoto))
                }
                inAppNotice = strings.navProfile to IfxText.PHOTO_UPDATED.of(appLanguage)
            }
        }
    }

    val formattedDate = remember(appLanguage) {
        SimpleDateFormat("EEEE, d MMM", appLanguage.toJavaLocale()).format(Date())
    }

    val activeSparksCount = sparks.count { it.enabled }
    val totalRunsToday = sparks.filter { it.enabled }.sumOf { it.runsToday }
    val unreadNotificationsCount = notifications.count { !it.isRead }

    val platformDispatcher = remember(context) {
        IfxPlatformActionDispatcher(
            context = context,
            onInAppAlertDispatched = { sparkTitle, msg ->
                val matchedIcon = sparks.firstOrNull { it.title == sparkTitle }?.primaryIcon
                    ?: SparkIconKind.BELL_ALERT
                notifications = listOf(
                    SparkNotificationItem(
                        id = "notif_live_${System.currentTimeMillis()}",
                        sparkTitle = sparkTitle,
                        message = msg,
                        timestamp = "Just now",
                        isRead = false,
                        iconKind = matchedIcon
                    )
                ) + notifications
            }
        )
    }

    LaunchedEffect(platformDispatcher) {
        platformDispatcher.warmUpAsync()
    }

    var pendingRunSparkId by remember { mutableStateOf<String?>(null) }
    var pendingScheduleSparkId by remember { mutableStateOf<String?>(null) }
    var runningSparkId by remember { mutableStateOf<String?>(null) }
    var lastCalendarEventTimeMillis by remember { mutableStateOf<Long?>(null) }
    var isGmailConnected by remember { mutableStateOf(GmailAuthManager.isConnected(context)) }
    var pendingGmailSparkId by remember { mutableStateOf<String?>(null) }

    fun executeEmailSparkWithToken(spark: SparkRoutineItem, accessToken: String) {
        if (runningSparkId == spark.id) return
        runningSparkId = spark.id
        coroutineScope.launch {
            try {
                val keyword = spark.params.firstOrNull { it.type == SparkParamType.KEYWORD }?.value
                    ?.takeIf { it.isNotBlank() }
                    ?: when (spark.id) {
                        "receipt_tracker" -> "receipt"
                        "bill_due_alert" -> "bill"
                        "deadline_email" -> "deadline"
                        else -> ""
                    }
                when (val scan = GmailInboxService.searchLatestMatchingEmail(accessToken, keyword)) {
                    is GmailScanResult.Matched -> {
                        val email = scan.message
                        val aiSchedule = GmailInboxService.analyzeFullEmailWithAi(email)
                        val outcome = localRepo.executeSpark(
                            sparkId = spark.id,
                            mode = RunExecutionMode.MANUAL,
                            executionContext = email.runContext(aiSchedule, appLanguage),
                            dispatcher = platformDispatcher
                        )
                        // The check in the background does not have to look at this one again.
                        if (aiSchedule != null && outcome != null && outcome.status != RunExecutionStatus.FAILED) {
                            GmailAuthManager.markProcessed(context, spark.id, email.id)
                        }
                        platformDispatcher.lastCalendarEventStartMillis?.let { ts ->
                            lastCalendarEventTimeMillis = ts
                        }
                        inAppNotice = "${spark.localizedTitle(appLanguage)} · Gmail" to
                            listOfNotNull(
                                IfxText.EMAIL_MATCHED.of(appLanguage, email.subject),
                                outcome?.let { localizeRunText(it.summary, appLanguage) }
                            ).joinToString("\n")
                    }
                    is GmailScanResult.NoMatch -> {
                        localRepo.executeSpark(
                            sparkId = spark.id,
                            mode = RunExecutionMode.MANUAL,
                            executionContext = SparkExecutionContext(
                                language = appLanguage,
                                sampleIncomingText = "",
                                enforceStrictTriggerMatch = true
                            ),
                            dispatcher = platformDispatcher
                        )
                        inAppNotice = "${spark.localizedTitle(appLanguage)} · Gmail" to
                            IfxText.NO_EMAIL_MATCHED.of(appLanguage, keyword)
                    }
                    is GmailScanResult.Error -> {
                        if (scan.unauthorized) {
                            GmailAuthManager.setConnected(context, false)
                            isGmailConnected = false
                        }
                        showGmailProblem(scan.message)
                    }
                }
            } finally {
                if (runningSparkId == spark.id) {
                    runningSparkId = null
                }
            }
        }
    }

    val gmailConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { res ->
        val targetId = pendingGmailSparkId
        pendingGmailSparkId = null
        when (val outcome = GmailAuthManager.handleConsentResult(context, res.data)) {
            is GmailAuthOutcome.Authorized -> {
                isGmailConnected = true
                val targetSpark = targetId?.let { id -> sparks.firstOrNull { it.id == id } }
                if (targetSpark != null) {
                    executeEmailSparkWithToken(targetSpark, outcome.accessToken)
                } else {
                    inAppNotice = "Gmail" to IfxText.INBOX_CONNECTED.of(appLanguage)
                }
            }
            is GmailAuthOutcome.Error -> {
                showGmailProblem(outcome.message)
            }
            is GmailAuthOutcome.NeedsConsent -> Unit
        }
    }

    fun connectGmailAndOptionallyRun(spark: SparkRoutineItem?) {
        if (isGuest) {
            guestUpgradeFeature = GuestLockedFeature.EMAIL_SPARK
            return
        }
        if (!isOnline(context)) {
            showGmailProblem(IfxText.NEEDS_INTERNET.en)
            return
        }
        coroutineScope.launch {
            when (val authOutcome = GmailAuthManager.authorize(context, account?.email)) {
                is GmailAuthOutcome.Authorized -> {
                    isGmailConnected = true
                    if (spark != null) {
                        executeEmailSparkWithToken(spark, authOutcome.accessToken)
                    } else {
                        inAppNotice = "Gmail" to IfxText.INBOX_CONNECTED.of(appLanguage)
                    }
                }
                is GmailAuthOutcome.NeedsConsent -> {
                    pendingGmailSparkId = spark?.id
                    gmailConsentLauncher.launch(
                        IntentSenderRequest.Builder(authOutcome.intentSender).build()
                    )
                }
                is GmailAuthOutcome.Error -> {
                    showGmailProblem(authOutcome.message)
                }
            }
        }
    }

    fun executeSparkLive(spark: SparkRoutineItem) {
        if (IfxWorkflowEngine.classifyTrigger(spark) == SparkTriggerKind.EMAIL_KEYWORD) {
            connectGmailAndOptionallyRun(spark)
            return
        }
        if (runningSparkId == spark.id) return
        runningSparkId = spark.id
        coroutineScope.launch {
            try {
                val nextEvent = if (CalendarWatch.follows(spark)) {
                    withContext(Dispatchers.IO) { CalendarWatch.waitingFor(context, spark, System.currentTimeMillis()) }.firstOrNull()
                } else {
                    null
                }
                val outcome = localRepo.executeSpark(
                    sparkId = spark.id,
                    mode = RunExecutionMode.MANUAL,
                    executionContext = nextEvent?.let { CalendarWatch.contextFor(it, appLanguage) }
                        ?: SparkExecutionContext(language = appLanguage),
                    dispatcher = platformDispatcher
                )
                platformDispatcher.lastCalendarEventStartMillis?.let { ts ->
                    lastCalendarEventTimeMillis = ts
                }
                if (outcome != null) {
                    inAppNotice = spark.localizedTitle(appLanguage) to localizeRunText(outcome.summary, appLanguage)
                }
            } finally {
                if (runningSparkId == spark.id) {
                    runningSparkId = null
                }
            }
        }
    }

    val runtimePermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val pendingId = pendingRunSparkId
        pendingRunSparkId = null
        val target = pendingId?.let { id -> sparks.firstOrNull { it.id == id } }
        val scheduledId = pendingScheduleSparkId
        pendingScheduleSparkId = null
        if (grants[Manifest.permission.READ_CALENDAR] == true) {
            // Only now can the calendar say when they run.
            IfxSparkScheduler.rescheduleCalendarSparks(context, sparks).firstOrNull { it.id == scheduledId }?.let { spark ->
                val next = IfxSparkScheduler.syncSparkSchedule(context, spark) ?: return@let
                inAppNotice = spark.localizedTitle(appLanguage) to IfxText.SCHEDULED.of(appLanguage, localizeSchedule(next, appLanguage))
            }
        }
        val allGranted = grants.values.all { it }
        if (allGranted) {
            platformDispatcher.warmUpAsync()
        }
        if (allGranted && target != null) {
            executeSparkLive(target)
        } else if (!allGranted) {
            Toast.makeText(
                context,
                IfxText.GRANT_PERMISSIONS.of(appLanguage),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun missingPermissions(spark: SparkRoutineItem): List<String> {
        val actions = IfxWorkflowEngine.parseActions(spark)
        return buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !IfxPlatformActionDispatcher.hasNotificationPermission(context) &&
                actions.any { it.kind == SparkActionKind.SEND_NOTIFICATION }
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (!IfxPlatformActionDispatcher.hasCalendarPermissions(context) &&
                actions.any { it.kind == SparkActionKind.ADD_CALENDAR_EVENT }
            ) {
                add(Manifest.permission.READ_CALENDAR)
                add(Manifest.permission.WRITE_CALENDAR)
            } else if (CalendarWatch.follows(spark) && !CalendarWatch.canReadCalendar(context)) {
                add(Manifest.permission.READ_CALENDAR)
            }
        }
    }

    fun requestAndExecuteSpark(spark: SparkRoutineItem) {
        val requiredPermissions = missingPermissions(spark)
        if (requiredPermissions.isNotEmpty()) {
            pendingRunSparkId = spark.id
            runtimePermissionsLauncher.launch(requiredPermissions.toTypedArray())
        } else {
            executeSparkLive(spark)
        }
    }

    /** A Spark cannot ask for them when it runs in the background. */
    fun askForPermissions(spark: SparkRoutineItem) {
        val missing = missingPermissions(spark)
        if (missing.isEmpty()) return
        pendingScheduleSparkId = spark.id
        runtimePermissionsLauncher.launch(missing.toTypedArray())
    }

    fun toggleSparkEnabled(sparkId: String, targetEnabled: Boolean) {
        val current = sparks.firstOrNull { it.id == sparkId } ?: return
        if (current.enabled == targetEnabled) return
        if (isGuest && targetEnabled) {
            val isEmailSpark = sparkId in setOf("deadline_email", "receipt_tracker", "bill_due_alert") ||
                current.topic == SparkTopic.EMAIL
            if (isEmailSpark) {
                guestUpgradeFeature = GuestLockedFeature.EMAIL_SPARK
                return
            }
            if (sparks.count { it.enabled } >= 2) {
                guestUpgradeFeature = GuestLockedFeature.ACTIVE_SPARK_LIMIT
                return
            }
        }
        val updated = current.copy(enabled = targetEnabled).let { if (targetEnabled) IfxSparkScheduler.withUpcomingDate(it) else it }
        coroutineScope.launch {
            localRepo.upsertSpark(updated)
        }
        val nextSchedule = IfxSparkScheduler.syncSparkSchedule(context, updated)
        if (targetEnabled) askForPermissions(updated)
        if (targetEnabled && nextSchedule != null) {
            inAppNotice = updated.localizedTitle(appLanguage) to
                IfxText.SCHEDULED.of(appLanguage, localizeSchedule(nextSchedule, appLanguage))
        }
    }

    /** Saves a Spark that AI has made or changed, and sets its alarm. Returns when it runs, in words. */
    fun saveAndSchedule(spark: SparkRoutineItem): String {
        coroutineScope.launch {
            localRepo.upsertSpark(spark)
        }
        val next = IfxSparkScheduler.syncSparkSchedule(context, spark)
            ?: return IfxText.NO_TIME_SET.of(appLanguage)
        askForPermissions(spark)
        return IfxText.SCHEDULED.of(appLanguage, localizeSchedule(next, appLanguage))
    }

    fun deleteSpark(target: SparkRoutineItem) {
        val remaining = sparks.filterNot { it.id == target.id }
        IfxSparkScheduler.cancelSparkAlarm(context, target.id)
        coroutineScope.launch {
            localRepo.deleteSpark(target.id)
        }
        if (selectedSparkId == target.id) {
            selectedSparkId = remaining.firstOrNull()?.id
        }
        if (detailSparkId == target.id) detailSparkId = null
        if (editingSparkId == target.id) editingSparkId = null
        if (remaining.isEmpty()) {
            updateEmptyState(true)
        }
    }

    fun restoreSpark(target: SparkRoutineItem) {
        coroutineScope.launch {
            localRepo.upsertSpark(target)
        }
        IfxSparkScheduler.syncSparkSchedule(context, target)
        if (isEmptyState) {
            updateEmptyState(false)
        }
    }

    fun activateSpecializedState(preferredSparkId: String? = null, customPromptText: String? = null) {
        if (!customPromptText.isNullOrBlank()) {
            val cleanPrompt = customPromptText.trim()
            val newId = "custom_${System.currentTimeMillis()}"
            val iconForPrompt = when {
                cleanPrompt.contains("mail", ignoreCase = true) || cleanPrompt.contains("email", ignoreCase = true) ->
                    R.drawable.ic_tile_mail
                cleanPrompt.contains("note", ignoreCase = true) || cleanPrompt.contains("review", ignoreCase = true) ->
                    R.drawable.ic_tile_notebook
                cleanPrompt.contains("cal", ignoreCase = true) || cleanPrompt.contains("meet", ignoreCase = true) ->
                    R.drawable.ic_tile_cal
                else -> R.drawable.ic_tile_bell
            }
            val newSpark = SparkRoutineItem(
                id = newId,
                title = cleanPrompt.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() },
                subtitle = "Custom Spark · by You",
                enabled = true,
                runsToday = 0,
                iconRes = iconForPrompt,
                secondaryIconRes = R.drawable.ic_tile_notebook,
                isOfficial = false,
                totalRunsCount = 0,
                about = "Created by you: \"$cleanPrompt\". Open in Builder anytime to edit every step.",
                triggerTitle = "When \"$cleanPrompt\" triggers",
                actions = listOf(
                    "Run your routine action",
                    "Save log to History"
                ),
                sparkCode = "USR-${(1000..9999).random()}"
            )
            coroutineScope.launch {
                localRepo.upsertSpark(newSpark)
            }
            selectedSparkId = newId
            notifications = listOf(
                SparkNotificationItem(
                    id = "notif_${System.currentTimeMillis()}",
                    sparkTitle = newSpark.title,
                    message = IfxText.SPARK_IS_ACTIVE.of(appLanguage, newSpark.title),
                    timestamp = "Just now",
                    isRead = false,
                    iconRes = iconForPrompt
                )
            ) + notifications
        } else if (preferredSparkId != null) {
            toggleSparkEnabled(preferredSparkId, true)
            selectedSparkId = preferredSparkId
        }
        updateEmptyState(false)
    }

    val activeDetailSpark = detailSparkId?.let { id -> sparks.firstOrNull { it.id == id } }
    val activeBuilderSpark = if (selectedTab == HomeNavTab.BUILDER && !isTourActive) {
        editingSparkId?.let { id -> sparks.firstOrNull { it.id == id } }
            ?: selectedSparkId?.let { id -> sparks.firstOrNull { it.id == id } }
            ?: sparks.firstOrNull()
    } else {
        null
    }
    val useDarkGridCanvas = isDarkTheme

    // The pages that the back button returns to
    val currentPage = HomePage(
        tab = selectedTab,
        detailSparkId = detailSparkId,
        editingSparkId = editingSparkId,
        overlay = when {
            showConnectedAppsScreen -> HomeOverlay.CONNECTED_APPS
            showAssistantScreen -> HomeOverlay.ASSISTANT
            else -> HomeOverlay.NONE
        }
    )
    var backPages by rememberSaveable { mutableStateOf(emptyList<HomePage>()) }
    var shownPage by rememberSaveable { mutableStateOf(currentPage) }
    LaunchedEffect(currentPage, isTourActive) {
        backPages = when {
            // The tour opens the tabs by itself, so it leaves no pages to return to
            isTourActive -> emptyList()
            currentPage.isSamePageAs(shownPage) -> backPages
            else -> BackStack.afterMove(backPages, from = shownPage, to = currentPage, toRoot = currentPage.isRoot)
        }
        shownPage = currentPage
    }

    fun goBack() {
        val sparkIds = sparks.map { it.id }.toSet()
        val pages = backPages.dropLastWhile { !it.canBeShown(sparkIds) }
        val previous = pages.lastOrNull() ?: HomePage()
        backPages = pages.dropLast(1)
        shownPage = previous
        selectedTab = previous.tab
        detailSparkId = previous.detailSparkId
        editingSparkId = previous.editingSparkId
        showAssistantScreen = previous.overlay == HomeOverlay.ASSISTANT
        showConnectedAppsScreen = previous.overlay == HomeOverlay.CONNECTED_APPS
    }

    fun endTour(completed: Boolean) {
        isTourActive = false
        selectedTab = HomeNavTab.HOME
        isEmptyState = wasEmptyBeforeTour
        coroutineScope.launch {
            if (completed) {
                UserPreferencesDataStore.setAppTourCompleted(context, true)
            } else {
                UserPreferencesDataStore.setAppTourSkipped(context, true)
            }
        }
    }

    BackHandler(enabled = isTourActive || !currentPage.isRoot) {
        when {
            !isTourActive -> goBack()
            tourStepIndex > 0 -> tourStepIndex--
            else -> endTour(completed = false)
        }
    }

    if (showConnectedAppsScreen) {
        ConnectedAppsScreen(
            isGmailConnected = isGmailConnected,
            connectedEmail = account?.email,
            onBack = { goBack() },
            onConnectOrManageGmail = { connectGmailAndOptionallyRun(null) },
            onDisconnectGmail = {
                GmailAuthManager.setConnected(context, false)
                isGmailConnected = false
                inAppNotice = "Gmail" to IfxText.DISCONNECTED.of(appLanguage)
            },
            modifier = modifier
        )
        return
    }

    if (showAssistantScreen) {
        val assistantOwnerKey = remember(isGuest, account?.email, com.samedtevin.ifx.auth.FirebaseAuthService.currentUser?.uid) {
            com.samedtevin.ifx.ai.SparkAssistantStore.resolveOwnerKey(isGuest, account?.email)
        }
        SparkAssistantScreen(
            ownerKey = assistantOwnerKey,
            userName = customDisplayName,
            sparks = sparks,
            runHistory = persistedRunHistory,
            isGuest = isGuest,
            isVoiceWelcomeDue = isVoiceWelcomeDue,
            onVoiceWelcomed = { isVoiceWelcomeDue = false },
            onGuestLimitReached = {
                goBack()
                guestUpgradeFeature = GuestLockedFeature.AI_ASSISTANT_LIMIT
            },
            onBack = { goBack() },
            onNavigateTab = { targetTab ->
                showAssistantScreen = false
                detailSparkId = null
                editingSparkId = null
                selectedTab = targetTab
            },
            onSetThemeMode = { chosenMode ->
                setThemeMode(chosenMode)
            },
            onSetLanguage = { chosenLang ->
                setAppLanguage(chosenLang)
            },
            onOpenNewSparkCreator = {
                goBack()
                if (isGuest) {
                    guestUpgradeFeature = GuestLockedFeature.CREATE_AI_SPARK
                } else {
                    showAiCreatorSheet = true
                }
            },
            onToggleSparkEnabled = { sparkId, enabled ->
                toggleSparkEnabled(sparkId, enabled)
            },
            onOpenSpark = { spark ->
                showAssistantScreen = false
                editingSparkId = null
                selectedTab = HomeNavTab.HOME
                detailSparkId = spark.id
            },
            onDeleteSpark = { spark -> deleteSpark(spark) },
            onRestoreSpark = { spark -> restoreSpark(spark) },
            onRunSpark = { spark -> requestAndExecuteSpark(spark) },
            onOpenSparkInBuilder = { spark ->
                showAssistantScreen = false
                detailSparkId = null
                selectedSparkId = spark.id
                editingSparkId = spark.id
                selectedTab = HomeNavTab.BUILDER
            },
            onSaveGeneratedSpark = { generated ->
                updateEmptyState(false)
                saveAndSchedule(generated)
            },
            onAddGeneratedSpark = { generated ->
                inAppNotice = generated.title to saveAndSchedule(generated)
                updateEmptyState(false)
                selectedSparkId = generated.id
                editingSparkId = generated.id
                showAssistantScreen = false
                selectedTab = HomeNavTab.BUILDER
            },
            modifier = modifier
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (useDarkGridCanvas) Color(0xFF0C0E0D) else Color(0xFFFCFDF9))
            .ifxSquareGridBackground(isDark = useDarkGridCanvas)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (activeDetailSpark != null) {
                    // Solid-background editorial Spark Detail page (NO grid background)
                    SparkDetailScreen(
                        spark = activeDetailSpark,
                        onBackClick = { goBack() },
                        onToggleEnabled = { isEnabled ->
                            toggleSparkEnabled(activeDetailSpark.id, isEnabled)
                        },
                        onRunNowClick = {
                            requestAndExecuteSpark(activeDetailSpark)
                        },
                        onEditInBuilderClick = {
                            editingSparkId = activeDetailSpark.id
                            detailSparkId = null
                            selectedTab = HomeNavTab.BUILDER
                        },
                        isRunningNow = runningSparkId == activeDetailSpark.id,
                        calendarTargetTimeMillis = lastCalendarEventTimeMillis
                    )
                } else if (activeBuilderSpark != null) {
                    // Interactive Drag-and-Drop Workflow Canvas directly on IFX's existing grid background
                    SparkBuilderEditor(
                        spark = activeBuilderSpark,
                        allSparks = sparks,
                        onSelectSpark = { chosen ->
                            editingSparkId = chosen.id
                            selectedSparkId = chosen.id
                        },
                        onCreateWithAiClick = { openAiCreatorOrPromptGuest() },
                        onSaveSpark = { updated ->
                            val hasTimeSchedule = updated.params.any { it.type == SparkParamType.TIME } || CalendarWatch.follows(updated)
                            val toSave = if (hasTimeSchedule && !updated.enabled && !IfxSparkScheduler.isOver(updated)) {
                                updated.copy(enabled = true)
                            } else {
                                updated
                            }
                            coroutineScope.launch {
                                localRepo.upsertSpark(toSave)
                            }
                            val nextLabel = IfxSparkScheduler.syncSparkSchedule(context, toSave)
                            if (toSave.enabled) askForPermissions(toSave)
                            if (nextLabel != null) {
                                Toast.makeText(context, IfxText.NEXT_RUN.of(appLanguage, localizeSchedule(nextLabel, appLanguage)), Toast.LENGTH_SHORT).show()
                            }
                            selectedSparkId = toSave.id
                            editingSparkId = toSave.id
                        },
                        onDeleteSpark = { target ->
                            val remaining = sparks.filterNot { it.id == target.id }
                            IfxSparkScheduler.cancelSparkAlarm(context, target.id)
                            coroutineScope.launch {
                                localRepo.deleteSpark(target.id)
                            }
                            editingSparkId = remaining.firstOrNull()?.id
                            if (selectedSparkId == target.id) {
                                selectedSparkId = remaining.firstOrNull()?.id
                            }
                            if (remaining.isEmpty()) {
                                updateEmptyState(true)
                                selectedTab = HomeNavTab.HOME
                            }
                        },
                        onBackClick = { goBack() },
                        onRecordDryRun = { entry ->
                            coroutineScope.launch {
                                localRepo.recordRun(entry)
                            }
                        }
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 22.dp)
                            .padding(
                                top = 10.dp,
                                bottom = if (isTourActive) 220.dp else 84.dp
                            )
                    ) {
                    // 1. Shared Top Bar: Profile Avatar (hidden on Profile tab to avoid duplicate avatar) + Notification Bell
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedTab != HomeNavTab.PROFILE) {
                            ProfileAvatarButton(
                                photoUri = customPhotoUri,
                                studioAvatarIndex = studioAvatarIndex,
                                initialsPlaceholder = currentInitials.ifBlank { "AL" },
                                onClick = { selectedTab = HomeNavTab.PROFILE }
                            )
                        } else {
                            Spacer(modifier = Modifier.size(46.dp))
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Show compact header `ifx AI` button only when the floating bubble is hidden
                            if (isFloatingAiHidden) {
                                Box(
                                    modifier = Modifier
                                        .clickable {
                                            isFloatingAiHidden = false
                                            showAssistantScreen = true
                                        }
                                        .padding(end = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    IfxAiLogoBadge(
                                        size = 42.dp,
                                        state = IfxAiLogoState.IDLE,
                                        compactBadge = true,
                                        isDark = isDarkTheme
                                    )
                                }
                            }

                            NotificationBellButton(
                                unreadCount = unreadNotificationsCount,
                                isDarkTheme = isDarkTheme,
                                onClick = { showNotificationsSheet = true }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Switch smoothly between the 4 main tab pages (also driven live by the Guided App Tour)
                    Crossfade(
                        targetState = selectedTab,
                        animationSpec = tween(durationMillis = 220),
                        label = "mainTabCrossfade"
                    ) { activeTab ->
                        when (activeTab) {
                            HomeNavTab.HOME -> {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // 2. Date & Greeting Header with Electric Lime Name Highlight
                                    Text(
                                        text = formattedDate,
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.5.sp,
                                        color = if (isDarkTheme) Color(0xFF9CA3AF) else Color(0xFF525866)
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.hiGreeting,
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 36.sp,
                                            lineHeight = 40.sp,
                                            letterSpacing = (-1.2).sp,
                                            color = if (isDarkTheme) Color.White else IfxBlack
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(IfxLime)
                                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = customDisplayName,
                                                fontFamily = Inter,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 36.sp,
                                                lineHeight = 40.sp,
                                                letterSpacing = (-1.2).sp,
                                                color = IfxBlack,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    var sparkSearchQuery by rememberSaveable { mutableStateOf("") }

                                    // 3. Spark Search Bar + Swappable Category Box Strip
                                    if (!isEmptyState) {
                                        OutlinedTextField(
                                            value = sparkSearchQuery,
                                            onValueChange = { sparkSearchQuery = it },
                                            placeholder = {
                                                Text(
                                                    text = searchSparksPlaceholderFor(appLanguage),
                                                    fontFamily = Inter,
                                                    fontSize = 14.sp,
                                                    color = Color(0xFF8C929D)
                                                )
                                            },
                                            trailingIcon = {
                                                if (sparkSearchQuery.isNotEmpty()) {
                                                    Text(
                                                        text = "✕",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = if (isDarkTheme) Color(0xFF9CA3AF) else Color(0xFF525866),
                                                        modifier = Modifier
                                                            .clip(CircleShape)
                                                            .clickable { sparkSearchQuery = "" }
                                                            .padding(8.dp)
                                                    )
                                                }
                                            },
                                            singleLine = true,
                                            shape = RoundedCornerShape(16.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = if (isDarkTheme) IfxLime else IfxBlack,
                                                unfocusedBorderColor = if (isDarkTheme) Color(0xFF2B312D) else Color(0xFFE0E4EA),
                                                focusedTextColor = if (isDarkTheme) Color.White else IfxBlack,
                                                unfocusedTextColor = if (isDarkTheme) Color.White else IfxBlack,
                                                cursorColor = if (isDarkTheme) IfxLime else IfxBlack,
                                                focusedContainerColor = if (isDarkTheme) Color(0xFF151917) else Color.White,
                                                unfocusedContainerColor = if (isDarkTheme) Color(0xFF151917) else Color.White
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))

                                        SparkCategoryMenuBar(
                                            sparks = sparks,
                                            selectedCategory = selectedCategory,
                                            strings = strings,
                                            onCategorySelected = { selectedCategory = it }
                                        )
                                        Spacer(modifier = Modifier.height(20.dp))
                                    }

                                    // 4. Crossfade between State 1 (Empty State) and State 2 (Specialized User Sparks State)
                                    Crossfade(
                                        targetState = isEmptyState,
                                        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                                        label = "homeEmptyVsSpecializedState"
                                    ) { empty ->
                                        if (empty) {
                                            HomeEmptyStateSection(
                                                strings = strings,
                                                appLanguage = appLanguage,
                                                onHeroCreateClick = { openAiCreatorOrPromptGuest() },
                                                onPresetChipClick = { presetId, presetTitle ->
                                                    activateSpecializedState(preferredSparkId = presetId)
                                                    Toast.makeText(
                                                        context,
                                                        "$presetTitle ✓",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            )
                                        } else {
                                            val cleanQuery = sparkSearchQuery.trim()
                                            val categorySparks = remember(sparks, selectedCategory, cleanQuery, appLanguage) {
                                                val base = filterSparksByCategory(sparks, selectedCategory)
                                                if (cleanQuery.isBlank()) {
                                                    base
                                                } else {
                                                    base.filter { item ->
                                                        item.title.contains(cleanQuery, ignoreCase = true) ||
                                                            item.localizedTitle(appLanguage).contains(cleanQuery, ignoreCase = true) ||
                                                            item.about.contains(cleanQuery, ignoreCase = true) ||
                                                            item.localizedAbout(appLanguage).contains(cleanQuery, ignoreCase = true) ||
                                                            item.triggerTitle.contains(cleanQuery, ignoreCase = true) ||
                                                            item.actions.any { it.contains(cleanQuery, ignoreCase = true) }
                                                    }
                                                }
                                            }
                                            HomeSpecializedSparksSection(
                                                categoryTitle = if (selectedCategory == SparkCategory.RECOMMENDED) {
                                                    strings.pickedForYourDay
                                                } else {
                                                    selectedCategory.localizedLabel(strings)
                                                },
                                                categoryRecommendation = if (selectedCategory == SparkCategory.RECOMMENDED) {
                                                    strings.tapSparkHint
                                                } else {
                                                    selectedCategory.localizedRecommendation(strings)
                                                },
                                                sparks = categorySparks,
                                                selectedSparkId = selectedSparkId,
                                                isDarkTheme = isDarkTheme,
                                                strings = strings,
                                                appLanguage = appLanguage,
                                                isSearchActive = cleanQuery.isNotBlank(),
                                                onClearSearch = { sparkSearchQuery = "" },
                                                onSparkClick = { clickedSpark ->
                                                    selectedSparkId = clickedSpark.id
                                                    detailSparkId = clickedSpark.id
                                                },
                                                onSparkToggle = { toggledSpark, isEnabled ->
                                                    toggleSparkEnabled(toggledSpark.id, isEnabled)
                                                },
                                                onSparkFavoriteToggle = { target ->
                                                    val swipeStrings = swipeStringsFor(appLanguage)
                                                    val updated = target.copy(isFavorite = !target.isFavorite)
                                                    coroutineScope.launch {
                                                        localRepo.upsertSpark(updated)
                                                    }
                                                    undoBanner = IfxUndoBannerState(
                                                        message = if (updated.isFavorite) swipeStrings.addedToFavorites else swipeStrings.removedFromFavorites,
                                                        onUndo = {
                                                            coroutineScope.launch {
                                                                localRepo.upsertSpark(target)
                                                            }
                                                        }
                                                    )
                                                },
                                                onSparkEdit = { target ->
                                                    editingSparkId = target.id
                                                    selectedTab = HomeNavTab.BUILDER
                                                },
                                                onSparkDuplicate = { target ->
                                                    val copy = target.copy(
                                                        id = "spark_${System.currentTimeMillis()}",
                                                        title = IfxText.COPY_OF.of(appLanguage, target.localizedTitle(appLanguage)),
                                                        isOfficial = false,
                                                        enabled = false,
                                                        runsToday = 0,
                                                        totalRunsCount = 0,
                                                        isFavorite = false
                                                    )
                                                    coroutineScope.launch {
                                                        localRepo.upsertSpark(copy)
                                                    }
                                                    inAppNotice = copy.title to IfxText.DUPLICATED.of(appLanguage)
                                                },
                                                onSparkDelete = { target ->
                                                    deleteSpark(target)
                                                    val swipeStrings = swipeStringsFor(appLanguage)
                                                    undoBanner = IfxUndoBannerState(
                                                        message = swipeStrings.itemDeleted(target.localizedTitle(appLanguage)),
                                                        onUndo = { restoreSpark(target) }
                                                    )
                                                },
                                                onCreateCustomSparkClick = {
                                                    openAiCreatorOrPromptGuest()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            HomeNavTab.BUILDER -> {
                                val sparkBeingEdited = editingSparkId?.let { id -> sparks.firstOrNull { it.id == id } }
                                BuilderTabSection(
                                    sparks = sparks,
                                    editingSpark = sparkBeingEdited,
                                    onSelectSparkToEdit = { chosen ->
                                        editingSparkId = chosen.id
                                    },
                                    onSaveSpark = { updated ->
                                        if (isGuest) {
                                            guestUpgradeFeature = GuestLockedFeature.BUILDER_SAVE
                                            return@BuilderTabSection
                                        }
                                        val hasTimeSchedule = updated.params.any { it.type == SparkParamType.TIME } || CalendarWatch.follows(updated)
                                        val toSave = if (hasTimeSchedule && !updated.enabled && !IfxSparkScheduler.isOver(updated)) {
                                            updated.copy(enabled = true)
                                        } else {
                                            updated
                                        }
                                        coroutineScope.launch {
                                            localRepo.upsertSpark(toSave)
                                        }
                                        val nextLabel = IfxSparkScheduler.syncSparkSchedule(context, toSave)
                                        if (toSave.enabled) askForPermissions(toSave)
                                        if (nextLabel != null) {
                                            Toast.makeText(context, IfxText.NEXT_RUN.of(appLanguage, localizeSchedule(nextLabel, appLanguage)), Toast.LENGTH_SHORT).show()
                                        }
                                        selectedSparkId = toSave.id
                                        editingSparkId = null
                                        selectedTab = HomeNavTab.HOME
                                        detailSparkId = toSave.id
                                    },
                                    onDeleteSpark = { target ->
                                        val remaining = sparks.filterNot { it.id == target.id }
                                        IfxSparkScheduler.cancelSparkAlarm(context, target.id)
                                        coroutineScope.launch {
                                            localRepo.deleteSpark(target.id)
                                        }
                                        editingSparkId = null
                                        if (selectedSparkId == target.id) {
                                            selectedSparkId = remaining.firstOrNull()?.id
                                        }
                                        if (remaining.isEmpty()) {
                                            updateEmptyState(true)
                                        }
                                        selectedTab = HomeNavTab.HOME
                                    },
                                    onBackClick = { goBack() },
                                    onOpenBuilderClick = { showSparkBuilderSheet = true },
                                    onRecordDryRun = { entry ->
                                        coroutineScope.launch {
                                            localRepo.recordRun(entry)
                                        }
                                    }
                                )
                            }
                            HomeNavTab.NOTEBOOK -> {
                                NotebookTabSection(
                                    notes = persistedNotes,
                                    isDarkTheme = isDarkTheme,
                                    appLanguage = appLanguage,
                                    onSaveNote = { entry ->
                                        coroutineScope.launch {
                                            localRepo.saveNote(entry)
                                        }
                                        inAppNotice = entry.title to IfxText.SAVED_TO_NOTEBOOK.of(appLanguage)
                                    },
                                    onTogglePin = { noteId ->
                                        val swipeStrings = swipeStringsFor(appLanguage)
                                        val existing = persistedNotes.firstOrNull { it.id == noteId }
                                        val willPin = existing?.isPinned != true
                                        coroutineScope.launch {
                                            localRepo.togglePinNote(noteId)
                                        }
                                        undoBanner = IfxUndoBannerState(
                                            message = if (willPin) swipeStrings.pinnedToTopToast else swipeStrings.unpinnedToast,
                                            onUndo = {
                                                coroutineScope.launch {
                                                    localRepo.togglePinNote(noteId)
                                                }
                                            }
                                        )
                                    },
                                    onDeleteNote = { noteId ->
                                        val swipeStrings = swipeStringsFor(appLanguage)
                                        val snapshot = persistedNotes.firstOrNull { it.id == noteId }
                                        coroutineScope.launch {
                                            localRepo.deleteNote(noteId)
                                        }
                                        if (snapshot != null) {
                                            undoBanner = IfxUndoBannerState(
                                                message = swipeStrings.itemDeleted(snapshot.title),
                                                onUndo = {
                                                    coroutineScope.launch {
                                                        localRepo.saveNote(snapshot)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                            HomeNavTab.PROFILE -> {
                                ProfileTabSection(
                                    displayName = customDisplayName,
                                    email = if (isGuest) "" else account.email,
                                    provider = if (isGuest) "Guest" else account.provider,
                                    initials = currentInitials.ifBlank { "AL" },
                                    photoUri = customPhotoUri,
                                    studioAvatarIndex = studioAvatarIndex,
                                    isEmptyState = isEmptyState,
                                    isGuest = isGuest,
                                    isDarkTheme = isDarkTheme,
                                    themeMode = themeMode,
                                    appLanguage = appLanguage,
                                    isGmailConnected = isGmailConnected,
                                    onConnectGmailClick = { connectGmailAndOptionallyRun(null) },
                                    onOpenConnectedApps = { showConnectedAppsScreen = true },
                                    sparks = sparks,
                                    notesCount = persistedNotes.size,
                                    runHistory = persistedRunHistory,
                                    onThemeModeSelected = { chosenMode ->
                                        setThemeMode(chosenMode)
                                    },
                                    onLanguageSelected = { chosenLang ->
                                        setAppLanguage(chosenLang)
                                    },
                                    onEditProfileClick = {
                                        if (isGuest) {
                                            guestUpgradeFeature = GuestLockedFeature.PROFILE_CUSTOMIZE
                                        } else {
                                            showProfileSheet = true
                                        }
                                    },
                                    onToggleEmptyState = { targetEmpty ->
                                        updateEmptyState(targetEmpty)
                                    },
                                    onReplayAppTour = {
                                        wasEmptyBeforeTour = isEmptyState
                                        tourStepIndex = 0
                                        isTourActive = true
                                        coroutineScope.launch {
                                            UserPreferencesDataStore.resetAppTour(context)
                                        }
                                    },
                                    onRestoreDefaults = {
                                        coroutineScope.launch {
                                            localRepo.restoreDefaultSparks(defaultPreferenceSparks())
                                        }
                                        selectedSparkId = "deadline_email"
                                        geminiSuggestionAdded = false
                                        updateEmptyState(false)
                                        inAppNotice = "Sparks" to IfxText.DEFAULTS_RESTORED.of(appLanguage)
                                    },
                                    onNavigateToHome = { selectedTab = HomeNavTab.HOME },
                                    onNavigateToNotebook = { selectedTab = HomeNavTab.NOTEBOOK },
                                    onOpenSparkDetail = { spark ->
                                        selectedSparkId = spark.id
                                        detailSparkId = spark.id
                                    },
                                    onClearRunHistory = {
                                        coroutineScope.launch {
                                            localRepo.clearRunHistory()
                                        }
                                        inAppNotice = strings.runHistoryTab to IfxText.HISTORY_CLEARED.of(appLanguage)
                                    },
                                    onSwitchAccountClick = onSwitchAccountClick,
                                    onLogoutClick = onLogoutClick,
                                    onDeleteAccountConfirmed = { deleteAccount(null) },
                                    onSignInClick = onSignInClick
                                )
                            }
                        }
                    }
                }

                // 5. 3D Floating Action Button ("+ New Spark") -> Opens AI Spark Creator
                val fabBottomPadding by animateDpAsState(
                    targetValue = if (undoBanner != null) 84.dp else 18.dp,
                    animationSpec = tween(durationMillis = 200),
                    label = "fabBottomPadding"
                )
                if (!isTourActive && selectedTab == HomeNavTab.HOME) {
                    NewSparkFab(
                        label = strings.newSpark,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 22.dp, bottom = fabBottomPadding),
                        onClick = {
                            if (isGuest) {
                                guestUpgradeFeature = GuestLockedFeature.CREATE_AI_SPARK
                            } else if (isEmptyState) {
                                activateSpecializedState(preferredSparkId = "deadline_email")
                            } else {
                                showAiCreatorSheet = true
                            }
                        }
                    )
                }

                // 5a. 5-Second Bottom Undo Bar (Delete / Favorite / Pin)
                IfxUndoBar(
                    state = undoBanner,
                    onDismiss = { undoBanner = null },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                )

                // 5b. Floating Draggable `ifx AI` Bubble + Edge Docking + Hide-for-Now Overlay
                if (!isTourActive && !isFloatingAiHidden) {
                    IfxFloatingAiOverlay(
                        isDark = isDarkTheme,
                        appLanguage = appLanguage,
                        onOpenAssistant = { showAssistantScreen = true },
                        onHideForNow = { isFloatingAiHidden = true }
                    )
                }

                // Active Guided App Tour Coachmark Overlay (directs user through each page)
                if (isTourActive) {
                    val activeStep = AppTourCatalog.steps.getOrElse(tourStepIndex) { AppTourCatalog.steps.first() }
                    AppTourCoachmarkCard(
                        step = activeStep,
                        totalSteps = AppTourCatalog.steps.size,
                        onPrevious = {
                            if (tourStepIndex > 0) {
                                tourStepIndex--
                            }
                        },
                        onNext = {
                            if (tourStepIndex < AppTourCatalog.steps.lastIndex) {
                                tourStepIndex++
                            } else {
                                endTour(completed = true)
                            }
                        },
                        onSkip = { endTour(completed = false) },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
                }
            }

            // 6. Full-Width Bottom Navigation Bar
            IfxBottomNavigationBar(
                selectedTab = selectedTab,
                strings = strings,
                onTabSelected = { tab ->
                    detailSparkId = null
                    selectedTab = tab
                }
            )
        }

        // Sleek In-App IFX Notification Banner (replaces generic AI Toasts)
        inAppNotice?.let { (noticeTitle, noticeBody) ->
            Surface(
                onClick = { inAppNotice = null },
                shape = RoundedCornerShape(20.dp),
                color = IfxBlack,
                border = BorderStroke(1.2.dp, if (useDarkGridCanvas) IfxLime.copy(alpha = 0.45f) else IfxBlack),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(IfxLime),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✓", fontWeight = FontWeight.Black, fontSize = 14.sp, color = IfxBlack)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = noticeTitle,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = noticeBody,
                            fontFamily = Inter,
                            fontSize = 12.sp,
                            color = Color(0xFFB5BDC4),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    // AI Spark Creator Sheet (describe what you want -> Gemini drafts workflow in ~1s -> opens in Builder)
    guestUpgradeFeature?.let { lockedFeature ->
        GuestUpgradeSheet(
            feature = lockedFeature,
            onDismiss = { guestUpgradeFeature = null },
            onContinueWithGoogle = onGoogleSignInClick,
            onSignInWithEmail = onSignInClick
        )
    }

    if (showAiCreatorSheet) {
        val activeBuilderSpark = if (selectedTab == HomeNavTab.BUILDER) {
            editingSparkId?.let { id -> sparks.firstOrNull { it.id == id } }
        } else {
            null
        }
        AiSparkCreatorSheet(
            currentSpark = activeBuilderSpark,
            onDismiss = { showAiCreatorSheet = false },
            onSparkGenerated = { generated, reply ->
                val nextRun = saveAndSchedule(generated)
                selectedSparkId = generated.id
                editingSparkId = generated.id
                updateEmptyState(false)
                showAiCreatorSheet = false
                detailSparkId = null
                selectedTab = HomeNavTab.BUILDER
                notifications = listOf(
                    SparkNotificationItem(
                        id = "notif_ai_${System.currentTimeMillis()}",
                        sparkTitle = generated.title,
                        message = reply,
                        timestamp = "Just now",
                        isRead = false,
                        iconKind = generated.primaryIcon
                    )
                ) + notifications
                inAppNotice = generated.title to "$nextRun\n$reply"
            },
            onSparkUpdated = { changed, reply ->
                // A Spark for one time is off once it has run. With a new time it is wanted again.
                val hadRun = sparks.firstOrNull { it.id == changed.id }?.let { IfxSparkScheduler.isOver(it) } == true
                val updated = if (hadRun && !IfxSparkScheduler.isOver(changed)) changed.copy(enabled = true) else changed
                val nextRun = if (updated.enabled) saveAndSchedule(updated) + "\n" else "".also { saveAndSchedule(updated) }
                selectedSparkId = updated.id
                editingSparkId = updated.id
                showAiCreatorSheet = false
                notifications = listOf(
                    SparkNotificationItem(
                        id = "notif_ai_upd_${System.currentTimeMillis()}",
                        sparkTitle = updated.title,
                        message = reply,
                        timestamp = "Just now",
                        isRead = false,
                        iconKind = updated.primaryIcon
                    )
                ) + notifications
                inAppNotice = updated.title to "$nextRun$reply"
            },
            onSparkDeleted = { sparkId, sparkTitle, reply ->
                IfxSparkScheduler.cancelSparkAlarm(context, sparkId)
                coroutineScope.launch {
                    localRepo.deleteSpark(sparkId)
                }
                editingSparkId = null
                if (selectedSparkId == sparkId) {
                    selectedSparkId = sparks.firstOrNull { it.id != sparkId }?.id
                }
                showAiCreatorSheet = false
                selectedTab = HomeNavTab.HOME
                notifications = listOf(
                    SparkNotificationItem(
                        id = "notif_ai_del_${System.currentTimeMillis()}",
                        sparkTitle = sparkTitle,
                        message = reply,
                        timestamp = "Just now",
                        isRead = false,
                        iconKind = SparkIconKind.BELL_ALERT
                    )
                ) + notifications
                inAppNotice = sparkTitle to reply
            }
        )
    }

    // Newcomer Guided App Tour Invite Dialog ("Would you like a quick tour?")
    if (showTourInviteDialog) {
        AppTourInviteDialog(
            userName = customDisplayName,
            onStartTour = {
                showTourInviteDialog = false
                wasEmptyBeforeTour = isEmptyState
                tourStepIndex = 0
                isTourActive = true
            },
            onSkip = {
                showTourInviteDialog = false
                coroutineScope.launch {
                    UserPreferencesDataStore.setAppTourSkipped(context, true)
                }
            }
        )
    }

    // Interactive Notifications Center Modal Sheet (Read / Unread / Show All / Mark All Read)
    if (showNotificationsSheet) {
        NotificationsCenterSheet(
            notifications = notifications,
            strings = strings,
            onDismiss = { showNotificationsSheet = false },
            onToggleRead = { notifId ->
                notifications = notifications.map { item ->
                    if (item.id == notifId) item.copy(isRead = !item.isRead) else item
                }
            },
            onMarkAllRead = {
                notifications = notifications.map { it.copy(isRead = true) }
            },
            onClearAll = {
                notifications = emptyList()
            }
        )
    }

    // Profile Photo & User Preferences Customization Modal Sheet
    if (showProfileSheet) {
        ProfileAndPreferencesSheet(
            displayName = customDisplayName,
            email = if (isGuest) IfxText.GUEST_PROFILE.of(appLanguage) else account.email,
            provider = if (isGuest) IfxText.GUEST.of(appLanguage) else account.provider,
            initials = currentInitials.ifBlank { "AM" },
            photoUri = customPhotoUri,
            studioAvatarIndex = studioAvatarIndex,
            isEmptyState = isEmptyState,
            isGuest = isGuest,
            onDismiss = { showProfileSheet = false },
            onPickFromGallery = {
                photoPickerLauncher.launch("image/*")
            },
            onSelectStudioAvatar = { presetIndex ->
                studioAvatarIndex = presetIndex
                customPhotoUri = null
                coroutineScope.launch {
                    UserPreferencesDataStore.updateProfilePhoto(context, null)
                }
            },
            onUseInitialsPlaceholder = {
                studioAvatarIndex = 0
                customPhotoUri = null
                coroutineScope.launch {
                    UserPreferencesDataStore.updateProfilePhoto(context, null)
                }
                if (account != null) {
                    onAccountUpdated(account.copy(photoUri = null))
                }
            },
            onUpdateDisplayName = { newName ->
                val clean = newName.trim()
                if (clean.isNotBlank()) {
                    customDisplayName = clean
                    coroutineScope.launch {
                        UserPreferencesDataStore.updateDisplayName(context, clean)
                        // So that the account has this name on every phone and with every way to sign in
                        if (!isGuest) FirebaseAuthService.updateUserProfile(clean)
                    }
                    if (account != null) {
                        onAccountUpdated(
                            account.copy(
                                fullName = clean,
                                initials = SavedAccountInfo.computeInitials(clean)
                            )
                        )
                    }
                }
            },
            onToggleEmptyState = { targetEmpty ->
                updateEmptyState(targetEmpty)
                showProfileSheet = false
            },
            onReplayAppTour = {
                showProfileSheet = false
                wasEmptyBeforeTour = isEmptyState
                tourStepIndex = 0
                isTourActive = true
                coroutineScope.launch {
                    UserPreferencesDataStore.resetAppTour(context)
                }
            },
            onSwitchAccountClick = {
                showProfileSheet = false
                onSwitchAccountClick()
            },
            onLogoutClick = {
                showProfileSheet = false
                onLogoutClick()
            },
            onSignInClick = {
                showProfileSheet = false
                onSignInClick()
            }
        )
    }

    // New Spark & User Preference Customizer Modal Sheet
    if (showSparkBuilderSheet) {
        SparkCustomizationSheet(
            isEmptyState = isEmptyState,
            onDismiss = { showSparkBuilderSheet = false },
            onAddCustomSpark = { title, subtitle, chosenIconRes ->
                val newId = "spark_${System.currentTimeMillis()}"
                val cleanTitle = title.trim()
                val cleanSub = subtitle.trim().ifBlank { "Runs automatically in background" }
                val created = SparkRoutineItem(
                    id = newId,
                    title = cleanTitle,
                    subtitle = cleanSub,
                    enabled = true,
                    runsToday = 0,
                    iconRes = chosenIconRes,
                    secondaryIconRes = R.drawable.ic_tile_notebook,
                    isOfficial = false,
                    totalRunsCount = 0,
                    about = "$cleanTitle — $cleanSub. Open in Builder anytime to edit the full flowchart.",
                    triggerTitle = "Trigger for $cleanTitle",
                    actions = listOf(cleanSub),
                    sparkCode = "USR-${(1000..9999).random()}"
                )
                coroutineScope.launch {
                    localRepo.upsertSpark(created)
                }
                selectedSparkId = newId
                updateEmptyState(false)
                showSparkBuilderSheet = false
                inAppNotice = title to IfxText.ADDED_TO_SPARKS.of(appLanguage)
            },
            onResetToEmptyState = {
                updateEmptyState(true)
                showSparkBuilderSheet = false
            },
            onRestoreDefaults = {
                coroutineScope.launch {
                    localRepo.restoreDefaultSparks(defaultPreferenceSparks())
                }
                selectedSparkId = "deadline_email"
                geminiSuggestionAdded = false
                updateEmptyState(false)
                showSparkBuilderSheet = false
            }
        )
    }
}

/**
 * Full-page architectural square grid background drawn directly via [drawBehind] (zero extra layout node).
 */
internal fun Modifier.ifxSquareGridBackground(isDark: Boolean = false): Modifier = this.drawBehind {
    val cellSize = 52.dp.toPx()
    val gridLineColor = if (isDark) Color(0xFF181C19) else Color(0xFFEAECE5)
    val strokeWidth = 1.dp.toPx()

    var x = cellSize * 0.7f
    while (x < size.width) {
        drawLine(
            color = gridLineColor,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = strokeWidth
        )
        x += cellSize
    }

    var y = cellSize * 0.5f
    while (y < size.height) {
        drawLine(
            color = gridLineColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = strokeWidth
        )
        y += cellSize
    }
}

/**
 * Horizontal Scrollable Category Strip:
 * - Selected: Deep Ink Black capsule with crisp white label & circular Electric Lime count badge.
 * - Unselected: Crisp white capsule with bold black label & circular soft gray count badge.
 */
@Composable
private fun SparkCategoryMenuBar(
    sparks: List<SparkRoutineItem>,
    selectedCategory: SparkCategory,
    strings: IfxLocalizedStrings,
    onCategorySelected: (SparkCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIfxIsDark.current
    val hasFavorites = remember(sparks) { sparks.any { it.isFavorite } }
    val shuffledOtherCategoryNames = rememberSaveable {
        SparkCategory.entries
            .filter { it != SparkCategory.ALL && it != SparkCategory.FAVORITES }
            .shuffled()
            .joinToString(",") { it.name }
    }
    val orderedCategories = remember(shuffledOtherCategoryNames, hasFavorites, selectedCategory) {
        buildList {
            add(SparkCategory.ALL)
            if (hasFavorites || selectedCategory == SparkCategory.FAVORITES) {
                add(SparkCategory.FAVORITES)
            }
            addAll(
                shuffledOtherCategoryNames
                    .split(",")
                    .mapNotNull { name -> SparkCategory.entries.firstOrNull { it.name == name } }
            )
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        orderedCategories.forEach { category ->
            val isSelected = category == selectedCategory
            val categoryCount = remember(sparks, category) {
                filterSparksByCategory(sparks, category).size
            }

            val pillBg by animateColorAsState(
                targetValue = when {
                    isSelected && isDark -> IfxLime
                    isSelected -> IfxBlack
                    isDark -> Color(0xFF151917)
                    else -> Color.White
                },
                animationSpec = tween(220),
                label = "catPillBg"
            )
            val labelColor by animateColorAsState(
                targetValue = when {
                    isSelected && isDark -> IfxBlack
                    isSelected -> Color.White
                    isDark -> Color.White
                    else -> IfxBlack
                },
                animationSpec = tween(220),
                label = "catPillLabel"
            )
            val badgeBg by animateColorAsState(
                targetValue = when {
                    isSelected && isDark -> IfxBlack
                    isSelected -> IfxLime
                    isDark -> Color(0xFF252B27)
                    else -> Color(0xFFF1F3F5)
                },
                animationSpec = tween(220),
                label = "catBadgeBg"
            )
            val badgeFg = when {
                isSelected && isDark -> IfxLime
                isSelected -> IfxBlack
                isDark -> Color.White
                else -> IfxBlack
            }
            val borderCol = when {
                isSelected && isDark -> IfxLime
                isSelected -> IfxBlack
                isDark -> Color(0xFF2B312D)
                else -> Color(0xFFE0E4EA)
            }

            Surface(
                onClick = { onCategorySelected(category) },
                shape = CircleShape,
                color = pillBg,
                shadowElevation = if (isSelected && !isDark) 3.dp else 0.dp,
                border = BorderStroke(
                    width = 1.dp,
                    color = borderCol
                ),
                modifier = Modifier.height(46.dp)
            ) {
                Row(
                    modifier = Modifier.padding(start = 18.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = category.localizedLabel(strings),
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        letterSpacing = (-0.2).sp,
                        color = labelColor
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$categoryCount",
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            color = badgeFg
                        )
                    }
                }
            }
        }
    }
}

/**
 * Refined Profile Avatar Button:
 * - Displays the user's real photo cleanly cropped with a crisp hairline ring.
 * - Falls back to a bold IFX monogram (default: solid Ink Black with Electric Lime initials).
 */
@Composable
private fun ProfileAvatarButton(
    photoUri: String?,
    studioAvatarIndex: Int,
    initialsPlaceholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val loadedBitmap = rememberProfilePhoto(photoUri)

    val isDark = LocalIfxIsDark.current
    val (toneBg, toneFg) = when (studioAvatarIndex) {
        1 -> IfxLime to IfxBlack
        2 -> Color(0xFFEAE6DC) to IfxBlack
        3 -> Color(0xFFDCE4EE) to IfxBlack
        else -> (if (isDark) Color(0xFF161917) else IfxBlack) to IfxLime
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (loadedBitmap != null) Color.White else toneBg,
        shadowElevation = if (isDark) 0.dp else 2.dp,
        border = when {
            isDark -> BorderStroke(1.2.dp, Color(0xFF2E3631))
            loadedBitmap != null || studioAvatarIndex != 0 -> BorderStroke(1.2.dp, IfxBlack.copy(alpha = 0.16f))
            else -> null
        },
        modifier = modifier.size(46.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val avatarBitmap = loadedBitmap
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap,
                    contentDescription = "Profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            } else {
                Text(
                    text = initialsPlaceholder.take(2).uppercase(),
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    letterSpacing = 0.4.sp,
                    color = toneFg
                )
            }
        }
    }
}

/**
 * Refined Top-Right Notification Button:
 * Crisp white circle with 1.2.dp Ink Black border, outline vector bell, and Electric Lime unread dot perched on rim.
 */
@Composable
private fun NotificationBellButton(
    unreadCount: Int,
    isDarkTheme: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val circleBg = if (isDarkTheme) Color(0xFF161917) else Color.White
    val borderCol = if (isDarkTheme) Color(0xFF2B302C) else Color(0xFFD5D9CE)
    val bellTint = if (isDarkTheme) Color.White else IfxBlack

    Box(modifier = modifier.size(46.dp)) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = circleBg,
            shadowElevation = if (isDarkTheme) 0.dp else 1.dp,
            border = BorderStroke(1.2.dp, borderCol),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                SparkGlyphVector(
                    iconKind = SparkIconKind.BELL_ALERT,
                    tint = bellTint,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        if (unreadCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(IfxLime)
                    .border(1.4.dp, if (isDarkTheme) Color(0xFF161917) else IfxBlack, CircleShape)
            )
        }
    }
}

/**
 * State 1: Empty State ("Create your first Spark") with dark hero schematic card
 * and stacked asymmetric leaf-corner quick-start template pills.
 */
@Composable
private fun HomeEmptyStateSection(
    strings: IfxLocalizedStrings,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onHeroCreateClick: () -> Unit,
    onPresetChipClick: (presetId: String, presetTitle: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        // Dark Hero Empty Card (tappable to launch AI Spark Creator)
        Surface(
            onClick = onHeroCreateClick,
            shape = RoundedCornerShape(28.dp),
            color = IfxBlack,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Subtle architectural dark-olive tonal arc in the top-right corner
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        color = Color(0xFF212614),
                        radius = 78.dp.toPx(),
                        center = Offset(size.width - 14.dp.toPx(), 18.dp.toPx())
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 24.dp)
                ) {
                    EmptySparkHeroSchematic(
                        modifier = Modifier
                            .width(196.dp)
                            .height(38.dp)
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Text(
                        text = strings.createFirstSparkTitle,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        letterSpacing = (-1.0).sp,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = strings.createFirstSparkSub,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        color = Color(0xFFB3B8C2)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        val isDark = LocalIfxIsDark.current
        Text(
            text = strings.orStartFromTemplate,
            fontFamily = Inter,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.5.sp,
            letterSpacing = 1.1.sp,
            color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF4B525E)
        )

        Spacer(modifier = Modifier.height(12.dp))

        val deadlineTitle = SparkRoutineItem(id = "deadline_email", title = "Deadline Email", subtitle = "", isOfficial = true).localizedTitle(appLanguage)
        val morningTitle = SparkRoutineItem(id = "morning_briefing", title = "Morning Briefing", subtitle = "", isOfficial = true).localizedTitle(appLanguage)
        val weeklyTitle = SparkRoutineItem(id = "weekly_review", title = "Weekly Review", subtitle = "", isOfficial = true).localizedTitle(appLanguage)

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            TemplateLeafPill(
                label = deadlineTitle,
                iconKind = SparkIconKind.MAIL_DEADLINE,
                containerColor = IfxLime,
                labelColor = IfxBlack,
                iconCircleColor = IfxBlack,
                iconTint = IfxLime,
                border = null,
                onClick = { onPresetChipClick("deadline_email", deadlineTitle) }
            )
            TemplateLeafPill(
                label = morningTitle,
                iconKind = SparkIconKind.SUN_BRIEFING,
                containerColor = IfxBlack,
                labelColor = Color.White,
                iconCircleColor = IfxLime,
                iconTint = IfxBlack,
                border = if (isDark) BorderStroke(1.dp, Color(0xFF2D3430)) else null,
                onClick = { onPresetChipClick("morning_briefing", morningTitle) }
            )
            TemplateLeafPill(
                label = weeklyTitle,
                iconKind = SparkIconKind.CALENDAR_EVENT,
                containerColor = if (isDark) Color(0xFF161A18) else Color.White,
                labelColor = if (isDark) Color.White else IfxBlack,
                iconCircleColor = IfxLime,
                iconTint = IfxBlack,
                border = BorderStroke(1.2.dp, if (isDark) Color(0xFF2E3631) else IfxBlack),
                onClick = { onPresetChipClick("weekly_review", weeklyTitle) }
            )
        }
    }
}

@Composable
private fun TemplateLeafPill(
    label: String,
    iconKind: SparkIconKind,
    containerColor: Color,
    labelColor: Color,
    iconCircleColor: Color,
    iconTint: Color,
    border: BorderStroke?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(
            topStart = 26.dp,
            topEnd = 26.dp,
            bottomEnd = 26.dp,
            bottomStart = 6.dp
        ),
        color = containerColor,
        border = border,
        shadowElevation = if (containerColor == Color.White) 1.dp else 2.dp,
        modifier = modifier.height(52.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 9.dp, end = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(iconCircleColor),
                contentAlignment = Alignment.Center
            ) {
                SparkGlyphVector(
                    iconKind = iconKind,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = label,
                fontFamily = Inter,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.5.sp,
                letterSpacing = (-0.2).sp,
                color = labelColor
            )
        }
    }
}

@Composable
private fun EmptySparkHeroSchematic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cy = size.height / 2f
        val strokeWidth = 2.dp.toPx()

        // 1. Trigger Node: Solid Electric Lime Circle
        val circleRadius = 15.dp.toPx()
        val c1X = circleRadius + 1.dp.toPx()
        drawCircle(
            color = IfxLime,
            radius = circleRadius,
            center = Offset(c1X, cy)
        )

        // 2. Condition Node: Outlined Electric Lime Diamond
        val dR = 14.5.dp.toPx()
        val dX = size.width * 0.49f

        // Connector 1 -> 2
        drawLine(
            color = IfxLime,
            start = Offset(c1X + circleRadius, cy),
            end = Offset(dX - dR, cy),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        val diamond = Path().apply {
            moveTo(dX, cy - dR)
            lineTo(dX + dR, cy)
            lineTo(dX, cy + dR)
            lineTo(dX - dR, cy)
            close()
        }
        drawPath(
            path = diamond,
            color = IfxLime,
            style = Stroke(width = strokeWidth, join = StrokeJoin.Round)
        )

        // 3. Action Node: Dashed Electric Lime Rounded Square with '+'
        val sqSize = 29.dp.toPx()
        val sqX = size.width - sqSize - 2.dp.toPx()
        val sqY = cy - sqSize / 2f

        // Connector 2 -> 3
        drawLine(
            color = IfxLime,
            start = Offset(dX + dR, cy),
            end = Offset(sqX, cy),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        drawRoundRect(
            color = IfxLime,
            topLeft = Offset(sqX, sqY),
            size = Size(sqSize, sqSize),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            style = Stroke(
                width = 1.7.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
        )

        val plusHalf = 4.5.dp.toPx()
        val plusCx = sqX + sqSize / 2f
        drawLine(
            color = IfxLime,
            start = Offset(plusCx - plusHalf, cy),
            end = Offset(plusCx + plusHalf, cy),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = IfxLime,
            start = Offset(plusCx, cy - plusHalf),
            end = Offset(plusCx, cy + plusHalf),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * State 2: Populated Home Sparks Section with clean editorial header and high-contrast IFX cards.
 */
@Composable
private fun HomeSpecializedSparksSection(
    categoryTitle: String,
    categoryRecommendation: String,
    sparks: List<SparkRoutineItem>,
    selectedSparkId: String?,
    isDarkTheme: Boolean = false,
    strings: IfxLocalizedStrings,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    isSearchActive: Boolean = false,
    onClearSearch: () -> Unit = {},
    onSparkClick: (SparkRoutineItem) -> Unit,
    onSparkToggle: (SparkRoutineItem, Boolean) -> Unit,
    onSparkFavoriteToggle: (SparkRoutineItem) -> Unit = {},
    onSparkEdit: (SparkRoutineItem) -> Unit = {},
    onSparkDuplicate: (SparkRoutineItem) -> Unit = {},
    onSparkDelete: (SparkRoutineItem) -> Unit = {},
    onCreateCustomSparkClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = categoryTitle,
                fontFamily = Inter,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
                lineHeight = 28.sp,
                letterSpacing = (-0.6).sp,
                color = if (isDarkTheme) Color.White else IfxBlack
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = categoryRecommendation,
                fontFamily = Inter,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                color = if (isDarkTheme) Color(0xFF9CA3AF) else Color(0xFF525866)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (sparks.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = if (isDarkTheme) Color(0xFF151917) else Color.White,
                border = BorderStroke(1.2.dp, if (isDarkTheme) Color(0xFF2B312D) else Color(0xFFE4E7EC)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isSearchActive) noMatchingSparksFor(appLanguage) else strings.noCustomSparksYet,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = if (isDarkTheme) Color.White else IfxBlack
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isSearchActive) searchSparksPlaceholderFor(appLanguage) else strings.catMySparksSub,
                        fontFamily = Inter,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = if (isDarkTheme) Color(0xFF9CA3AF) else Color(0xFF686D76),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = if (isSearchActive) onClearSearch else onCreateCustomSparkClick,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDarkTheme) IfxLime else IfxBlack,
                            contentColor = if (isDarkTheme) IfxBlack else IfxLime
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (isSearchActive) strings.resetFilter else strings.newSpark,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
        } else {
            var longPressedSpark by remember { mutableStateOf<SparkRoutineItem?>(null) }

            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val swipeStrings = remember(appLanguage) { swipeStringsFor(appLanguage) }
                sparks.forEach { spark ->
                    key(spark.id) {
                        val isSelected = spark.id == selectedSparkId
                        IfxSwipeActionCard(
                            cornerRadius = 28.dp,
                            swipeRightLabel = if (spark.isFavorite) swipeStrings.unfavoriteStamp else swipeStrings.favoriteStamp,
                            swipeRightGlyph = IfxSwipeGlyph.STAR_FILLED,
                            onSwipeRight = { onSparkFavoriteToggle(spark) },
                            swipeLeftLabel = swipeStrings.deleteStamp,
                            swipeLeftGlyph = IfxSwipeGlyph.TRASH,
                            onSwipeLeft = { onSparkDelete(spark) },
                            enableTilt = true,
                            showTopStamp = true
                        ) {
                            Spark3DCard(
                                spark = spark,
                                isSelected = isSelected,
                                strings = strings,
                                appLanguage = appLanguage,
                                onClick = { onSparkClick(spark) },
                                onLongPress = { longPressedSpark = spark },
                                onToggle = { enabled -> onSparkToggle(spark, enabled) }
                            )
                        }
                    }
                }
            }

            longPressedSpark?.let { target ->
                SparkLongPressSheet(
                    spark = target,
                    displayTitle = target.localizedTitle(appLanguage),
                    isDarkTheme = isDarkTheme,
                    onDismiss = { longPressedSpark = null },
                    onToggleFavorite = { onSparkFavoriteToggle(target) },
                    onOpenInBuilder = { onSparkEdit(target) },
                    onDuplicate = { onSparkDuplicate(target) },
                    onToggleEnabled = { onSparkToggle(target, !target.enabled) },
                    onDelete = { onSparkDelete(target) }
                )
            }
        }
    }
}

/**
 * Editorial IFX Spark Card matched to each Spark's Detail Page topic palette (`spark.topic`):
 * - Uses `spark.topic.heroBg`, `heroContent`, and `heroSubtle` so Home & Detail colors match seamlessly.
 * - Top row: Overlapping horizontal circular service icons + bold `N STEPS` capsule pill.
 * - Middle: ExtraBold title + concise 2-3 line summary.
 * - Bottom: Stacked `USED` / `RUNS` live counter with formatted number + wide tactile `Active`/`Start` pill.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Spark3DCard(
    spark: SparkRoutineItem,
    isSelected: Boolean,
    strings: IfxLocalizedStrings,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onClick: () -> Unit,
    onLongPress: () -> Unit = {},
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val topic = spark.topic
    val customBgColor = remember(spark.customColorHex) {
        spark.customColorHex?.let { hex ->
            runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
        }
    }
    val isDarkCard = if (customBgColor != null) {
        spark.customColorHex.equals("#111412", ignoreCase = true)
    } else {
        topic == SparkTopic.NIGHT
    }

    val cardBg = customBgColor ?: topic.heroBg
    val titleColor = if (customBgColor != null) {
        if (isDarkCard) Color.White else IfxBlack
    } else {
        topic.heroContent
    }
    val descColor = if (customBgColor != null) {
        if (isDarkCard) Color(0xFFB5BDC4) else IfxBlack.copy(alpha = 0.76f)
    } else {
        topic.heroSubtle
    }
    val microLabelColor = descColor.copy(alpha = 0.78f)
    val badgeBg = if (isDarkCard) IfxLime else Color.White
    val stepsBg = if (isDarkCard) IfxLime else IfxBlack
    val stepsText = if (isDarkCard) IfxBlack else if (customBgColor != null) IfxLime else topic.tileIcon

    val cardBorderColor by animateColorAsState(
        targetValue = when {
            isSelected && isDarkCard -> IfxLime
            isSelected -> IfxBlack
            isDarkCard -> Color.White.copy(alpha = 0.16f)
            else -> IfxBlack.copy(alpha = 0.12f)
        },
        animationSpec = tween(durationMillis = 200),
        label = "sparkCardBorderColor"
    )
    val cardElevation by animateDpAsState(
        targetValue = if (isSelected) 10.dp else 4.dp,
        animationSpec = tween(durationMillis = 200),
        label = "sparkCardElevation"
    )

    val resolvedActionCount = remember(spark.actions, spark.actionTemplates) {
        spark.resolvedActions().size.coerceAtLeast(1)
    }
    val stepCount = 1 + resolvedActionCount
    val stepsLabel = "$stepCount ${if (stepCount == 1) strings.stepWord else strings.stepsWord}"

    val stackIcons = remember(spark.primaryIcon, spark.actionIcon, resolvedActionCount) {
        val list = mutableListOf(spark.primaryIcon, spark.actionIcon)
        if (resolvedActionCount > 1) {
            list.add(SparkIconKind.NOTEBOOK_PAGE)
        }
        list
    }

    val counterLabel = strings.runsUpper
    val rawCounter = spark.totalRunsCount
    val formattedCounter = remember(rawCounter, appLanguage) {
        NumberFormat.getIntegerInstance(appLanguage.toJavaLocale()).format(rawCounter)
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = cardBg,
        shadowElevation = cardElevation,
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else 1.2.dp,
            color = cardBorderColor
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            // Top Row: Overlapping horizontal circular service icons + bold N STEPS pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy((-8).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    stackIcons.forEach { glyph ->
                        SparkCircularIconBadge(
                            iconKind = glyph,
                            containerColor = badgeBg,
                            ringColor = cardBg
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (spark.isFavorite) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(IfxBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            IfxSwipeGlyphIcon(
                                glyph = IfxSwipeGlyph.STAR_FILLED,
                                tint = IfxLime,
                                size = 15.dp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(stepsBg)
                            .padding(horizontal = 13.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stepsLabel,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            color = stepsText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Middle: Bold Headline + Clean Summary
            Text(
                text = spark.localizedTitle(appLanguage),
                fontFamily = Inter,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 23.sp,
                lineHeight = 27.sp,
                letterSpacing = (-0.6).sp,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(7.dp))

            Text(
                text = spark.localizedAbout(appLanguage),
                fontFamily = Inter,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = descColor,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Bottom Row: Live Countable Metric + Full-Width Active/Start Toggle Pill
            val counterScale = remember(spark.id) { Animatable(1f) }
            var lastSeenCounter by remember(spark.id) { mutableIntStateOf(rawCounter) }
            LaunchedEffect(rawCounter) {
                if (rawCounter != lastSeenCounter) {
                    lastSeenCounter = rawCounter
                    counterScale.snapTo(1.14f)
                    counterScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.graphicsLayer {
                        val s = counterScale.value
                        scaleX = s
                        scaleY = s
                    }
                ) {
                    Text(
                        text = counterLabel,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        letterSpacing = 0.9.sp,
                        color = microLabelColor
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = formattedCounter,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp,
                        lineHeight = 24.sp,
                        letterSpacing = (-0.6).sp,
                        color = titleColor,
                        maxLines = 1
                    )
                }

                SparkCardActionPill(
                    enabled = spark.enabled,
                    isDarkCard = isDarkCard,
                    activeLabel = strings.active,
                    startLabel = strings.startAction,
                    onToggle = { targetEnabled -> onToggle(targetEnabled) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SparkCircularIconBadge(
    iconKind: SparkIconKind,
    containerColor: Color = Color.White,
    ringColor: Color = Color.Transparent,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(
                width = 2.dp,
                color = ringColor,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        SparkGlyphVector(
            iconKind = iconKind,
            tint = IfxBlack,
            modifier = Modifier.size(19.dp)
        )
    }
}

/**
 * Signature IFX Automation Ignition Pill:
 * - Tapping "Start" fires the 1050ms IFX node-flow signal sweep (`● ━━ ◇ ━━ ✓`) across the pill,
 *   lighting each automation node sequentially before locking into the high-contrast "Active" toggle bar.
 */
@Composable
private fun SparkCardActionPill(
    enabled: Boolean,
    isDarkCard: Boolean,
    activeLabel: String = "Active",
    startLabel: String = "Start",
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    var isIgniting by remember { mutableStateOf(false) }
    val ignitionProgress = remember { Animatable(0f) }

    val pillScale by animateFloatAsState(
        targetValue = if (isIgniting) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "pillTapScale"
    )

    val pillBg by animateColorAsState(
        targetValue = when {
            isIgniting -> IfxBlack
            enabled && isDarkCard -> IfxLime
            enabled -> IfxBlack
            isDarkCard -> Color(0xFF1A1D22)
            else -> Color.White
        },
        animationSpec = tween(220),
        label = "sparkActionPillBg"
    )
    val pillContent by animateColorAsState(
        targetValue = when {
            isIgniting -> IfxLime
            enabled && isDarkCard -> IfxBlack
            enabled -> Color.White
            isDarkCard -> Color.White
            else -> IfxBlack
        },
        animationSpec = tween(220),
        label = "sparkActionPillContent"
    )
    val thumbBg by animateColorAsState(
        targetValue = when {
            enabled && isDarkCard -> IfxBlack
            enabled -> IfxLime
            isDarkCard -> Color(0xFF2B2F38)
            else -> Color(0xFFF1F3F5)
        },
        animationSpec = tween(220),
        label = "sparkActionThumbBg"
    )
    val thumbGlyph by animateColorAsState(
        targetValue = when {
            enabled && isDarkCard -> IfxLime
            enabled -> IfxBlack
            isDarkCard -> Color.White
            else -> IfxBlack
        },
        animationSpec = tween(220),
        label = "sparkActionThumbGlyph"
    )

    Surface(
        onClick = {
            if (isIgniting) return@Surface
            if (!enabled) {
                isIgniting = true
                coroutineScope.launch {
                    ignitionProgress.snapTo(0f)
                    ignitionProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing)
                    )
                    isIgniting = false
                    onToggle(true)
                }
            } else {
                onToggle(false)
            }
        },
        shape = CircleShape,
        color = pillBg,
        shadowElevation = if (enabled || isIgniting) 2.dp else 0.dp,
        border = BorderStroke(
            width = 1.2.dp,
            color = when {
                isIgniting -> IfxLime.copy(alpha = 0.45f)
                enabled -> Color.Transparent
                isDarkCard -> Color.White.copy(alpha = 0.2f)
                else -> IfxBlack.copy(alpha = 0.22f)
            }
        ),
        modifier = modifier
            .height(50.dp)
            .graphicsLayer {
                scaleX = pillScale
                scaleY = pillScale
            }
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (isIgniting) {
                // IFX Topic Animation: Live 3-node automation circuit (If ● ━━ ◇ ━━ ✓ Then do)
                // Reads ignitionProgress.value inside DrawScope + reuses Path (zero recomposition / allocation per frame)
                val reusablePath = remember { Path() }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val p = ignitionProgress.value
                    val w = size.width
                    val h = size.height
                    val cy = h / 2f

                    // Subtle electric lime sweep fill behind the nodes
                    drawRect(
                        color = IfxLime.copy(alpha = 0.16f),
                        topLeft = Offset.Zero,
                        size = Size(w * p, h)
                    )

                    val x1 = w * 0.24f
                    val x2 = w * 0.50f
                    val x3 = w * 0.76f
                    val trackStroke = 2.4.dp.toPx()

                    // Dim rail between nodes
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(x1, cy),
                        end = Offset(x3, cy),
                        strokeWidth = trackStroke,
                        cap = StrokeCap.Round
                    )

                    // Lit Electric Lime signal traveling from Node 1 -> Node 3
                    val signalEnd = x1 + (x3 - x1) * ((p - 0.08f) / 0.80f).coerceIn(0f, 1f)
                    drawLine(
                        color = IfxLime,
                        start = Offset(x1, cy),
                        end = Offset(signalEnd, cy),
                        strokeWidth = trackStroke,
                        cap = StrokeCap.Round
                    )

                    // Node 1: Trigger Circle (lights up immediately)
                    val n1Lit = p >= 0.05f
                    drawCircle(
                        color = if (n1Lit) IfxLime else Color(0xFF3A3E48),
                        radius = 5.5.dp.toPx(),
                        center = Offset(x1, cy)
                    )

                    // Node 2: Condition Diamond (lights up at midpoint)
                    val n2Lit = p >= 0.45f
                    val dR = 6.dp.toPx()
                    reusablePath.reset()
                    reusablePath.moveTo(x2, cy - dR)
                    reusablePath.lineTo(x2 + dR, cy)
                    reusablePath.lineTo(x2, cy + dR)
                    reusablePath.lineTo(x2 - dR, cy)
                    reusablePath.close()
                    drawPath(
                        path = reusablePath,
                        color = if (n2Lit) IfxLime else Color(0xFF1F2229)
                    )
                    drawPath(
                        path = reusablePath,
                        color = if (n2Lit) IfxLime else Color.White.copy(alpha = 0.4f),
                        style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
                    )

                    // Node 3: Action Check Ring (ignites at end)
                    val n3Lit = p >= 0.82f
                    drawCircle(
                        color = if (n3Lit) IfxLime else Color(0xFF2B2F38),
                        radius = 7.dp.toPx(),
                        center = Offset(x3, cy)
                    )
                    if (n3Lit) {
                        reusablePath.reset()
                        reusablePath.moveTo(x3 - 3.2.dp.toPx(), cy + 0.2.dp.toPx())
                        reusablePath.lineTo(x3 - 0.6.dp.toPx(), cy + 2.8.dp.toPx())
                        reusablePath.lineTo(x3 + 3.6.dp.toPx(), cy - 2.4.dp.toPx())
                        drawPath(
                            path = reusablePath,
                            color = IfxBlack,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 20.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (enabled) activeLabel else startLabel,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        letterSpacing = (-0.2).sp,
                        color = pillContent
                    )

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(thumbBg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (enabled) {
                            Canvas(modifier = Modifier.size(14.dp)) {
                                val check = Path().apply {
                                    moveTo(size.width * 0.14f, size.height * 0.52f)
                                    lineTo(size.width * 0.42f, size.height * 0.80f)
                                    lineTo(size.width * 0.88f, size.height * 0.22f)
                                }
                                drawPath(
                                    path = check,
                                    color = thumbGlyph,
                                    style = Stroke(
                                        width = 2.2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        } else {
                            Canvas(modifier = Modifier.size(13.dp)) {
                                val play = Path().apply {
                                    moveTo(size.width * 0.24f, size.height * 0.14f)
                                    lineTo(size.width * 0.88f, size.height * 0.50f)
                                    lineTo(size.width * 0.24f, size.height * 0.86f)
                                    close()
                                }
                                drawPath(
                                    path = play,
                                    color = thumbGlyph,
                                    style = Stroke(
                                        width = 1.9.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewSparkFab(
    onClick: () -> Unit,
    label: String = "New Spark",
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = IfxLime,
        shadowElevation = 8.dp,
        border = BorderStroke(1.5.dp, IfxBlack),
        modifier = modifier.height(54.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Canvas(modifier = Modifier.size(16.dp)) {
                val stroke = 2.4.dp.toPx()
                drawLine(
                    color = IfxBlack,
                    start = Offset(size.width / 2f, 0f),
                    end = Offset(size.width / 2f, size.height),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = IfxBlack,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                fontFamily = Inter,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.5.sp,
                letterSpacing = (-0.2).sp,
                color = IfxBlack,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun IfxBottomNavigationBar(
    selectedTab: HomeNavTab,
    strings: IfxLocalizedStrings,
    onTabSelected: (HomeNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = IfxBlack,
        shadowElevation = 14.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HomeNavTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val localizedTabLabel = when (tab) {
                    HomeNavTab.HOME -> strings.navHome
                    HomeNavTab.BUILDER -> strings.navBuilder
                    HomeNavTab.NOTEBOOK -> strings.navNotebook
                    HomeNavTab.PROFILE -> strings.navProfile
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = IfxLime),
                            onClick = { onTabSelected(tab) }
                        )
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(if (isSelected) IfxLime else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        BottomNavIcon(
                            tab = tab,
                            tint = if (isSelected) IfxBlack else Color(0xFF9CA3AF),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = localizedTabLabel,
                        fontFamily = Inter,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.5.sp,
                        color = if (isSelected) Color.White else Color(0xFF9CA3AF),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNavIcon(
    tab: HomeNavTab,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.9.dp.toPx()

        when (tab) {
            HomeNavTab.HOME -> {
                val housePath = Path().apply {
                    moveTo(w * 0.12f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.88f, h * 0.46f)
                    lineTo(w * 0.88f, h * 0.88f)
                    lineTo(w * 0.12f, h * 0.88f)
                    close()
                }
                drawPath(
                    path = housePath,
                    color = tint,
                    style = Stroke(width = stroke, join = StrokeJoin.Round)
                )
                val doorPath = Path().apply {
                    moveTo(w * 0.38f, h * 0.88f)
                    lineTo(w * 0.38f, h * 0.58f)
                    lineTo(w * 0.62f, h * 0.58f)
                    lineTo(w * 0.62f, h * 0.88f)
                }
                drawPath(
                    path = doorPath,
                    color = tint,
                    style = Stroke(width = stroke, join = StrokeJoin.Round)
                )
            }
            HomeNavTab.BUILDER -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.12f),
                    size = Size(w * 0.30f, h * 0.30f),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                    style = Stroke(width = stroke)
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.58f, h * 0.58f),
                    size = Size(w * 0.30f, h * 0.30f),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                    style = Stroke(width = stroke)
                )
                val connector = Path().apply {
                    moveTo(w * 0.27f, h * 0.42f)
                    lineTo(w * 0.27f, h * 0.73f)
                    lineTo(w * 0.58f, h * 0.73f)
                }
                drawPath(
                    path = connector,
                    color = tint,
                    style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            HomeNavTab.NOTEBOOK -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.18f, h * 0.10f),
                    size = Size(w * 0.64f, h * 0.80f),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = Stroke(width = stroke)
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.32f, h * 0.34f),
                    end = Offset(w * 0.68f, h * 0.34f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.32f, h * 0.52f),
                    end = Offset(w * 0.68f, h * 0.52f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.32f, h * 0.70f),
                    end = Offset(w * 0.54f, h * 0.70f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
            HomeNavTab.PROFILE -> {
                // Minimal architectural user head + arched shoulders
                drawCircle(
                    color = tint,
                    radius = w * 0.19f,
                    center = Offset(w * 0.50f, h * 0.31f),
                    style = Stroke(width = stroke)
                )
                val shoulders = Path().apply {
                    moveTo(w * 0.16f, h * 0.86f)
                    cubicTo(
                        w * 0.18f, h * 0.58f,
                        w * 0.82f, h * 0.58f,
                        w * 0.84f, h * 0.86f
                    )
                }
                drawPath(
                    path = shoulders,
                    color = tint,
                    style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

/**
 * Clean Editorial Notification Inbox Sheet:
 * - Minimal header + subtle "Mark all read" action
 * - Clean segmented filter track (`All` | `Unread`)
 * - Hairline-separated notification rows with bespoke vector icons and subtle unread dot (zero status-pill clutter)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationsCenterSheet(
    notifications: List<SparkNotificationItem>,
    strings: IfxLocalizedStrings,
    onDismiss: () -> Unit,
    onToggleRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onClearAll: () -> Unit
) {
    val isDark = LocalIfxIsDark.current
    val appLanguage = LocalIfxLanguage.current
    val sheetBg = if (isDark) Color(0xFF141816) else Color.White
    val fg = if (isDark) Color.White else IfxBlack
    val subFg = if (isDark) Color(0xFF9CA3AF) else Color(0xFF686D76)
    var showUnreadOnly by rememberSaveable { mutableStateOf(false) }
    val unreadCount = notifications.count { !it.isRead }
    val displayedNotifications = if (showUnreadOnly) {
        notifications.filter { !it.isRead }
    } else {
        notifications
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp)
                .navigationBarsPadding()
        ) {
            // Minimal Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.inboxTitle,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 23.sp,
                    letterSpacing = (-0.5).sp,
                    color = fg
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (unreadCount > 0) {
                        Text(
                            text = strings.markAllRead,
                            fontFamily = Inter,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = if (isDark) IfxLime else Color(0xFF525866),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onMarkAllRead)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF222824) else Color(0xFFF3F4F6))
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = IfxText.CLOSE.of(LocalIfxLanguage.current),
                            tint = fg,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Clean Segmented Track (`All` | `Unread`)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (isDark) Color(0xFF1E2420) else Color(0xFFF3F4F6))
                    .padding(3.dp)
            ) {
                listOf(
                    false to "${strings.catAll} (${notifications.size})",
                    true to "${strings.unreadLabel} ($unreadCount)"
                ).forEach { (unreadTab, label) ->
                    val active = showUnreadOnly == unreadTab
                    Surface(
                        onClick = { showUnreadOnly = unreadTab },
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            active && isDark -> IfxLime
                            active -> Color.White
                            else -> Color.Transparent
                        },
                        shadowElevation = if (active && !isDark) 2.dp else 0.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = Inter,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                color = when {
                                    active && isDark -> IfxBlack
                                    active -> IfxBlack
                                    else -> subFg
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (displayedNotifications.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.noActivityYet,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        color = fg
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.noRunsEmptyHint,
                        fontFamily = Inter,
                        fontSize = 13.sp,
                        color = subFg,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    displayedNotifications.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggleRead(item.id) }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            // Subtle unread dot in left gutter
                            Box(
                                modifier = Modifier
                                    .padding(top = 15.dp)
                                    .width(12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (!item.isRead) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (isDark) IfxLime else IfxBlack)
                                    )
                                }
                            }

                            SparkGlyphTile(
                                iconKind = item.iconKind,
                                size = 38.dp,
                                cornerRadius = 11.dp,
                                containerColor = when {
                                    item.isRead && isDark -> Color(0xFF1F2521)
                                    item.isRead -> Color(0xFFF3F4F6)
                                    else -> IfxBlack
                                },
                                iconTint = if (item.isRead) subFg else IfxLime,
                                borderColor = if (isDark && !item.isRead) Color(0xFF2E3631) else Color.Transparent,
                                borderWidth = if (isDark && !item.isRead) 1.dp else 0.dp
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = localizeKnownSparkTitle(item.sparkTitle, appLanguage),
                                        fontFamily = Inter,
                                        fontWeight = if (item.isRead) FontWeight.SemiBold else FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = if (item.isRead) subFg else fg
                                    )
                                    Text(
                                        text = if (item.timestamp == "Just now") strings.justNow else item.timestamp,
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 12.sp,
                                        color = Color(0xFF8C929D)
                                    )
                                }

                                Spacer(modifier = Modifier.height(3.dp))

                                Text(
                                    text = localizeRunText(item.message, appLanguage),
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = when {
                                        item.isRead -> Color(0xFF8C929D)
                                        isDark -> Color(0xFFD1D5DB)
                                        else -> Color(0xFF374151)
                                    }
                                )
                            }
                        }

                        if (index < displayedNotifications.lastIndex) {
                            HorizontalDivider(
                                color = if (isDark) Color(0xFF232925) else Color(0xFFF1F3F5),
                                modifier = Modifier.padding(start = 62.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = strings.clearAll,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        color = subFg,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onClearAll)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Refined Account & Profile Sheet:
 * Clean editorial identity header with photo picker overlay, tasteful monogram tone swatches,
 * compact grouped settings surface, and crisp account actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileAndPreferencesSheet(
    displayName: String,
    email: String,
    provider: String,
    initials: String,
    photoUri: String?,
    studioAvatarIndex: Int,
    isEmptyState: Boolean,
    isGuest: Boolean,
    onDismiss: () -> Unit,
    onPickFromGallery: () -> Unit,
    onSelectStudioAvatar: (Int) -> Unit,
    onUseInitialsPlaceholder: () -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onToggleEmptyState: (Boolean) -> Unit,
    onReplayAppTour: () -> Unit,
    onSwitchAccountClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onSignInClick: () -> Unit
) {
    val isDark = LocalIfxIsDark.current
    val sheetBg = if (isDark) Color(0xFF141816) else Color.White
    val fg = if (isDark) Color.White else IfxBlack
    val subFg = if (isDark) Color(0xFF9CA3AF) else Color(0xFF686D76)
    var editedName by rememberSaveable(displayName) { mutableStateOf(displayName) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp)
                .navigationBarsPadding()
        ) {
            val appLanguage = LocalIfxLanguage.current
            val accountStrings = remember(appLanguage) { stringsForLanguage(appLanguage) }
            val sheetText = remember(appLanguage) {
                when (appLanguage) {
                    AppLanguage.TURKISH -> listOf("Hesap", "Fotoğrafı kaldır", "Görünen ad", "Uygulama turunu tekrar izle", "Giriş yap", "Misafirden çık", "Geçersiz ad", "Ad yalnızca harf, rakam ve boşluk içerebilir.", "Tamam")
                    AppLanguage.GERMAN -> listOf("Konto", "Foto entfernen", "Anzeigename", "App-Tour wiederholen", "Anmelden", "Gastmodus beenden", "Ungültiger Name", "Der Name darf nur Buchstaben, Zahlen und Leerzeichen enthalten.", "Verstanden")
                    AppLanguage.SPANISH -> listOf("Cuenta", "Quitar foto", "Nombre visible", "Repetir recorrido", "Iniciar sesión", "Salir de invitado", "Nombre inválido", "El nombre solo puede incluir letras, números y espacios.", "Entendido")
                    AppLanguage.FRENCH -> listOf("Compte", "Retirer la photo", "Nom affiché", "Revoir la visite", "Se connecter", "Quitter invité", "Nom invalide", "Le nom ne peut contenir que des lettres, chiffres et espaces.", "Compris")
                    AppLanguage.ITALIAN -> listOf("Account", "Rimuovi foto", "Nome visualizzato", "Ripeti tour app", "Accedi", "Esci da ospite", "Nome non valido", "Il nome può contenere solo lettere, numeri e spazi.", "Ho capito")
                    AppLanguage.PORTUGUESE -> listOf("Conta", "Remover foto", "Nome de exibição", "Rever tour do app", "Entrar", "Sair de convidado", "Nome inválido", "O nome só pode conter letras, números e espaços.", "Entendi")
                    AppLanguage.ARABIC -> listOf("الحساب", "إزالة الصورة", "الاسم الظاهر", "إعادة جولة التطبيق", "تسجيل الدخول", "الخروج من الضيف", "اسم غير صالح", "يمكن أن يحتوي الاسم على أحرف وأرقام ومسافات فقط.", "حسناً")
                    AppLanguage.JAPANESE -> listOf("アカウント", "写真を削除", "表示名", "アプリツアーを再再生", "ログイン", "ゲストを終了", "無効な名前", "名前には文字・数字・スペースのみ使用できます。", "OK")
                    AppLanguage.RUSSIAN -> listOf("Аккаунт", "Удалить фото", "Отображаемое имя", "Повторить тур", "Войти", "Выйти из гостя", "Некорректное имя", "Имя может содержать только буквы, цифры и пробелы.", "Понятно")
                    AppLanguage.ENGLISH -> listOf("Account", "Remove photo", "Display name", "Replay app tour", "Sign in", "Exit guest", "Invalid name", "Display name can only use letters, numbers, and spaces.", "Got it")
                }
            }
            var invalidNameError by remember { mutableStateOf(false) }

            if (invalidNameError) {
                AlertDialog(
                    onDismissRequest = { invalidNameError = false },
                    containerColor = sheetBg,
                    shape = RoundedCornerShape(26.dp),
                    title = {
                        Text(
                            text = sheetText[6],
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                            color = fg
                        )
                    },
                    text = {
                        Text(
                            text = sheetText[7],
                            fontFamily = Inter,
                            fontSize = 14.sp,
                            color = subFg
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { invalidNameError = false }) {
                            Text(
                                text = sheetText[8],
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) IfxLime else IfxBlack
                            )
                        }
                    }
                )
            }

            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sheetText[0],
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 23.sp,
                    letterSpacing = (-0.5).sp,
                    color = fg
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF222824) else Color(0xFFF3F4F6))
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = IfxText.CLOSE.of(LocalIfxLanguage.current),
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Centered Editorial Identity Block
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    ProfileAvatarButton(
                        photoUri = photoUri,
                        studioAvatarIndex = studioAvatarIndex,
                        initialsPlaceholder = initials,
                        onClick = onPickFromGallery,
                        modifier = Modifier.size(72.dp)
                    )

                    // Small crisp edit-photo badge
                    Surface(
                        onClick = onPickFromGallery,
                        shape = CircleShape,
                        color = IfxBlack,
                        border = BorderStroke(2.dp, sheetBg),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "+",
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = IfxLime
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = editedName.ifBlank { "Alex" },
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    letterSpacing = (-0.3).sp,
                    color = fg
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "$email  ·  $provider",
                    fontFamily = Inter,
                    fontSize = 13.sp,
                    color = subFg
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Clean Monogram Swatches (Ink, Lime, Sand, Slate) + Photo actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val swatches = listOf(
                        0 to IfxBlack,
                        1 to IfxLime,
                        2 to Color(0xFFEAE6DC),
                        3 to Color(0xFFDCE4EE)
                    )
                    swatches.forEach { (idx, color) ->
                        val selected = photoUri.isNullOrBlank() && studioAvatarIndex == idx
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 2.2.dp else 1.dp,
                                    color = when {
                                        selected && isDark -> IfxLime
                                        selected -> IfxBlack
                                        isDark -> Color(0xFF343B36)
                                        else -> Color(0xFFD0D5DD)
                                    },
                                    shape = CircleShape
                                )
                                .clickable {
                                    if (idx == 0) onUseInitialsPlaceholder() else onSelectStudioAvatar(idx)
                                }
                        )
                    }

                    if (!photoUri.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = sheetText[1],
                            fontFamily = Inter,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = subFg,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onUseInitialsPlaceholder)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Grouped Preferences Container
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) Color(0xFF1A201D) else Color(0xFFF8F9FA),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF2B312D) else Color(0xFFEAECEF)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { incoming ->
                            val cleanAllowed = incoming.all { it.isLetterOrDigit() || it.isWhitespace() || it == '-' || it == '_' || it == '.' }
                            if (!cleanAllowed) {
                                invalidNameError = true
                            } else {
                                editedName = incoming.take(40)
                                onUpdateDisplayName(editedName)
                            }
                        },
                        label = { Text(sheetText[2], fontFamily = Inter, fontSize = 12.5.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(13.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (isDark) IfxLime else IfxBlack,
                            unfocusedBorderColor = if (isDark) Color(0xFF2F3632) else Color(0xFFD6DAE0),
                            focusedLabelColor = if (isDark) IfxLime else IfxBlack,
                            unfocusedLabelColor = subFg,
                            focusedTextColor = fg,
                            unfocusedTextColor = fg,
                            cursorColor = if (isDark) IfxLime else IfxBlack,
                            focusedContainerColor = if (isDark) Color(0xFF121614) else Color.White,
                            unfocusedContainerColor = if (isDark) Color(0xFF121614) else Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider(color = if (isDark) Color(0xFF282E2A) else Color(0xFFEAECEF))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onReplayAppTour)
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sheetText[3],
                            fontFamily = Inter,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = fg
                        )
                        Text(
                            text = "›",
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFF8C929D)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = if (isGuest) onSignInClick else onSwitchAccountClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) IfxLime else IfxBlack,
                        contentColor = if (isDark) IfxBlack else Color.White
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(
                        text = if (isGuest) sheetText[4] else accountStrings.changeAccount,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Button(
                    onClick = onLogoutClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) Color(0xFF231618) else Color.White,
                        contentColor = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
                    ),
                    border = BorderStroke(1.2.dp, if (isDark) Color(0xFF4A2528) else Color(0xFFF3D1D1)),
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(
                        text = if (isGuest) sheetText[5] else accountStrings.logOut,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SparkCustomizationSheet(
    isEmptyState: Boolean,
    onDismiss: () -> Unit,
    onAddCustomSpark: (title: String, subtitle: String, iconRes: Int) -> Unit,
    onResetToEmptyState: () -> Unit,
    onRestoreDefaults: () -> Unit
) {
    val appLanguage = LocalIfxLanguage.current
    val isDark = LocalIfxIsDark.current
    val sheetBg = if (isDark) Color(0xFF141816) else Color.White
    val fg = if (isDark) Color.White else IfxBlack
    var newTitle by rememberSaveable { mutableStateOf("") }
    var newSubtitle by rememberSaveable { mutableStateOf("") }
    var selectedIconIndex by rememberSaveable { mutableIntStateOf(0) }

    val iconOptions = listOf(
        R.drawable.ic_tile_mail to IfxText.ICON_EMAIL.of(appLanguage),
        R.drawable.ic_tile_bell to IfxText.ICON_ALERT.of(appLanguage),
        R.drawable.ic_tile_notebook to IfxText.ICON_NOTES.of(appLanguage),
        R.drawable.ic_tile_cal to IfxText.ICON_CALENDAR.of(appLanguage)
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = if (isDark) IfxLime else IfxBlack,
        unfocusedBorderColor = if (isDark) Color(0xFF2F3632) else Color(0xFFD1D5DB),
        focusedLabelColor = if (isDark) IfxLime else IfxBlack,
        unfocusedLabelColor = if (isDark) Color(0xFF9CA3AF) else Color(0xFF686D76),
        focusedTextColor = fg,
        unfocusedTextColor = fg,
        cursorColor = if (isDark) IfxLime else IfxBlack,
        focusedContainerColor = if (isDark) Color(0xFF181D1A) else Color.White,
        unfocusedContainerColor = if (isDark) Color(0xFF181D1A) else Color.White
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = IfxText.CUSTOMIZE_SPARKS.of(appLanguage),
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    color = fg
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF222824) else Color(0xFFF3F4F6))
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = IfxText.CLOSE.of(LocalIfxLanguage.current),
                        tint = fg,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = IfxText.CHOOSE_ICON.of(appLanguage),
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = fg
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                iconOptions.forEachIndexed { index, (iconRes, label) ->
                    val isSelected = selectedIconIndex == index
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    isSelected -> IfxLime
                                    isDark -> Color(0xFF1B201D)
                                    else -> Color(0xFFF4F6F8)
                                }
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = when {
                                    isSelected -> if (isDark) IfxLime else IfxBlack
                                    isDark -> Color(0xFF2E3631)
                                    else -> Color(0xFFE5E7EB)
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { selectedIconIndex = index }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = iconRes),
                            contentDescription = label,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = if (isSelected) IfxBlack else fg
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = newTitle,
                onValueChange = { newTitle = it },
                label = { Text(IfxText.SPARK_NAME_HINT.of(appLanguage), fontFamily = Inter, fontSize = 13.sp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = newSubtitle,
                onValueChange = { newSubtitle = it },
                label = { Text(IfxText.SPARK_ACTION_HINT.of(appLanguage), fontFamily = Inter, fontSize = 13.sp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    if (newTitle.isNotBlank()) {
                        onAddCustomSpark(
                            newTitle,
                            newSubtitle,
                            iconOptions[selectedIconIndex].first
                        )
                    }
                },
                enabled = newTitle.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IfxLime,
                    contentColor = IfxBlack,
                    disabledContainerColor = if (isDark) Color(0xFF222824) else Color(0xFFE5E7EB),
                    disabledContentColor = Color(0xFF9CA3AF)
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = IfxText.ADD_SPARK_TO_HOME.of(appLanguage),
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRestoreDefaults,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) Color(0xFF1E2420) else IfxBlack,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Text(
                        text = IfxText.LOAD_DEFAULT_SPARKS.of(appLanguage),
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                if (!isEmptyState) {
                    Button(
                        onClick = onResetToEmptyState,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDark) Color(0xFF181D1A) else Color.White,
                            contentColor = fg
                        ),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF2F3632) else Color(0xFFD1D5DB)),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Text(
                            text = IfxText.SWITCH_TO_EMPTY.of(appLanguage),
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

private fun searchSparksPlaceholderFor(language: AppLanguage): String = when (language) {
    AppLanguage.ENGLISH -> "Search Sparks, triggers or actions..."
    AppLanguage.TURKISH -> "Spark, tetikleyici veya eylem ara..."
    AppLanguage.ARABIC -> "ابحث في Sparks أو المُشغّلات أو الإجراءات..."
    AppLanguage.GERMAN -> "Sparks, Auslöser oder Aktionen suchen..."
    AppLanguage.SPANISH -> "Buscar Sparks, disparadores o acciones..."
    AppLanguage.FRENCH -> "Rechercher Sparks, déclencheurs ou actions..."
    AppLanguage.ITALIAN -> "Cerca Spark, trigger o azioni..."
    AppLanguage.PORTUGUESE -> "Pesquisar Sparks, gatilhos ou ações..."
    AppLanguage.RUSSIAN -> "Поиск Spark, триггеров или действий..."
    AppLanguage.JAPANESE -> "Spark・トリガー・アクションを検索..."
}

private fun noMatchingSparksFor(language: AppLanguage): String = when (language) {
    AppLanguage.ENGLISH -> "No matching Sparks"
    AppLanguage.TURKISH -> "Eşleşen Spark bulunamadı"
    AppLanguage.ARABIC -> "لا توجد Sparks مطابقة"
    AppLanguage.GERMAN -> "Keine passenden Sparks"
    AppLanguage.SPANISH -> "No se encontraron Sparks"
    AppLanguage.FRENCH -> "Aucun Spark correspondant"
    AppLanguage.ITALIAN -> "Nessuno Spark corrispondente"
    AppLanguage.PORTUGUESE -> "Nenhum Spark encontrado"
    AppLanguage.RUSSIAN -> "Подходящих Spark не найдено"
    AppLanguage.JAPANESE -> "一致するSparkがありません"
}

@Preview(name = "Home Screen - State 1 (Empty)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun HomeScreenEmptyPreview() {
    IFXTheme {
        HomeScreen(
            account = SavedAccountInfo(
                fullName = "Alex Morgan",
                email = "alex@gmail.com",
                provider = "Google",
                initials = "AM"
            ),
            initialEmptyState = true
        )
    }
}

@Preview(name = "Home Screen - State 2 (Specialized Sparks)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun HomeScreenSpecializedPreview() {
    IFXTheme {
        HomeScreen(
            account = SavedAccountInfo(
                fullName = "Alex Morgan",
                email = "alex@gmail.com",
                provider = "Google",
                initials = "AM"
            ),
            initialEmptyState = false
        )
    }
}
