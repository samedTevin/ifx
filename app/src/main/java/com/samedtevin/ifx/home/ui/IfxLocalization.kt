package com.samedtevin.ifx.home.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.R
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.AppThemeMode
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val LocalIfxLanguage = compositionLocalOf { AppLanguage.ENGLISH }
val LocalIfxStrings = compositionLocalOf { stringsForLanguage(AppLanguage.ENGLISH) }
val LocalIfxSetLanguage = compositionLocalOf<(AppLanguage) -> Unit> { {} }
val LocalIfxThemeMode = compositionLocalOf { AppThemeMode.LIGHT }
val LocalIfxIsDark = compositionLocalOf { false }
val LocalIfxSetThemeMode = compositionLocalOf<(AppThemeMode) -> Unit> { {} }

data class IfxLocalizedStrings(
    // Navigation
    val navHome: String,
    val navBuilder: String,
    val navNotebook: String,
    val navProfile: String,
    // Home & Categories
    val hiGreeting: String,
    val pickedForYourDay: String,
    val tapSparkHint: String,
    val newSpark: String,
    val catRecommended: String,
    val catRecommendedSub: String,
    val catMostPopular: String,
    val catMostPopularSub: String,
    val catHealthy: String,
    val catHealthySub: String,
    val catProductivity: String,
    val catProductivitySub: String,
    val catFinance: String,
    val catFinanceSub: String,
    val catMySparks: String,
    val catMySparksSub: String,
    val catAll: String,
    val catAllSub: String,
    val catFavorites: String,
    val catFavoritesSub: String,
    val stepWord: String,
    val stepsWord: String,
    val runsUpper: String,
    val startAction: String,
    val createFirstSparkTitle: String,
    val createFirstSparkSub: String,
    val orStartFromTemplate: String,
    val noCustomSparksYet: String,
    val inboxTitle: String,
    val markAllRead: String,
    val unreadLabel: String,
    val clearAll: String,
    val noActivityYet: String,
    // Notebook
    val notebookTitle: String,
    val notebookSubtitle: String,
    val offlineBadge: String,
    val addNoteShort: String,
    val searchNotesPlaceholder: String,
    val nbFilterAutoSaved: String,
    val nbFilterManual: String,
    val nbFilterPinned: String,
    val manualBadge: String,
    val autoBadge: String,
    val pinAction: String,
    val pinnedState: String,
    val noMatchingNotes: String,
    val noNotesYet: String,
    val resetFilter: String,
    val createNoteButton: String,
    val editNoteTitle: String,
    val newNoteTitle: String,
    val noteTitleLabel: String,
    val noteDetailsLabel: String,
    val noteTagsLabel: String,
    val pinToTopLabel: String,
    val deleteShort: String,
    val saveOfflineButton: String,
    val justNow: String,
    val yesterday: String,
    // Profile
    val profileTitle: String,
    val guestStoredSubtitle: String,
    val edit: String,
    val active: String,
    val notes: String,
    val runs: String,
    val overviewTab: String,
    val runHistoryTab: String,
    val preferencesHeader: String,
    val languageLabel: String,
    val themeLabel: String,
    val accountHeader: String,
    val changeAccount: String,
    val helpAndAbout: String,
    val logOut: String,
    val deleteAccount: String,
    val filterAll: String,
    val filterLive: String,
    val filterDryRun: String,
    val clear: String,
    val noRunsTitle: String,
    val noRunsEmptyHint: String,
    val noRunsFilteredHint: String,
    val logoutConfirmTitle: String,
    val logoutConfirmBody: String,
    val deleteConfirmTitle: String,
    val deleteConfirmBody: String,
    val typeDeleteLabel: String,
    val cancel: String,
    val replayQuickTour: String,
    val homeLayout: String,
    val emptyStateShort: String,
    val restoreDefaultSparks: String,
    val aboutTaglineDesc: String,
    // Auth (Welcome, Login, Register, Forgot Password)
    val welcomeToIfx: String,
    val welcomeBackHero: String,
    val chooseHowToStart: String,
    val orUseAnotherWay: String,
    val emailAndPassword: String,
    val cloudBackupSub: String,
    val signInWithPasswordSub: String,
    val continueWithGoogle: String,
    val syncsGmailSub: String,
    val continueWithMicrosoft: String,
    val syncsOutlookSub: String,
    val continueAsGuest: String,
    val guestStaysSub: String,
    val haveAccountPrefix: String,
    val signIn: String,
    val signingIn: String,
    val continueAsPrefix: String,
    val notYouPrefix: String,
    val useDifferentAccount: String,
    val loginWelcomeBack: String,
    val loginSubtitle: String,
    val emailLabel: String,
    val passwordLabel: String,
    val confirmPasswordLabel: String,
    val enterPasswordPlaceholder: String,
    val forgotPasswordLink: String,
    val orContinueWith: String,
    val guestShort: String,
    val newToIfxPrefix: String,
    val createAccountLink: String,
    val createYourAccountTitle: String,
    val continueButton: String,
    val finishButton: String,
    val forgotSubtitle: String,
    val sendResetLink: String,
    val backToSignIn: String,
    val checkYourInbox: String,
    val openEmailApp: String
)

fun SparkCategory.localizedLabel(s: IfxLocalizedStrings): String = when (this) {
    SparkCategory.FAVORITES -> s.catFavorites
    SparkCategory.RECOMMENDED -> s.catRecommended
    SparkCategory.MOST_POPULAR -> s.catMostPopular
    SparkCategory.HEALTHY -> s.catHealthy
    SparkCategory.PRODUCTIVITY -> s.catProductivity
    SparkCategory.FINANCE -> s.catFinance
    SparkCategory.MY_SPARKS -> s.catMySparks
    SparkCategory.ALL -> s.catAll
}

fun SparkCategory.localizedRecommendation(s: IfxLocalizedStrings): String = when (this) {
    SparkCategory.FAVORITES -> s.catFavoritesSub
    SparkCategory.RECOMMENDED -> s.catRecommendedSub
    SparkCategory.MOST_POPULAR -> s.catMostPopularSub
    SparkCategory.HEALTHY -> s.catHealthySub
    SparkCategory.PRODUCTIVITY -> s.catProductivitySub
    SparkCategory.FINANCE -> s.catFinanceSub
    SparkCategory.MY_SPARKS -> s.catMySparksSub
    SparkCategory.ALL -> s.catAllSub
}

fun formatRelativeTimeLocalized(
    timestampMillis: Long,
    language: AppLanguage,
    s: IfxLocalizedStrings,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val diffMs = (nowMillis - timestampMillis).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val days = diffMs / 86_400_000L

    return when {
        minutes < 1 -> s.justNow
        minutes < 60 -> when (language) {
            AppLanguage.TURKISH -> "$minutes dk önce"
            AppLanguage.ARABIC -> "منذ $minutes د"
            AppLanguage.GERMAN -> "vor $minutes Min."
            AppLanguage.SPANISH -> "hace ${minutes}m"
            AppLanguage.FRENCH -> "il y a ${minutes}m"
            AppLanguage.ITALIAN -> "${minutes}m fa"
            AppLanguage.PORTUGUESE -> "há ${minutes}m"
            AppLanguage.RUSSIAN -> "$minutes мин назад"
            AppLanguage.JAPANESE -> "${minutes}分前"
            AppLanguage.ENGLISH -> "${minutes}m ago"
        }
        hours < 24 -> when (language) {
            AppLanguage.TURKISH -> "$hours sa önce"
            AppLanguage.ARABIC -> "منذ $hours س"
            AppLanguage.GERMAN -> "vor $hours Std."
            AppLanguage.SPANISH -> "hace ${hours}h"
            AppLanguage.FRENCH -> "il y a ${hours}h"
            AppLanguage.ITALIAN -> "${hours}h fa"
            AppLanguage.PORTUGUESE -> "há ${hours}h"
            AppLanguage.RUSSIAN -> "$hours ч назад"
            AppLanguage.JAPANESE -> "${hours}時間前"
            AppLanguage.ENGLISH -> "${hours}h ago"
        }
        days == 1L -> s.yesterday
        days < 7L -> when (language) {
            AppLanguage.TURKISH -> "$days gün önce"
            AppLanguage.ARABIC -> "منذ $days ي"
            AppLanguage.GERMAN -> "vor $days Tg."
            AppLanguage.SPANISH -> "hace ${days}d"
            AppLanguage.FRENCH -> "il y a ${days}j"
            AppLanguage.ITALIAN -> "${days}g fa"
            AppLanguage.PORTUGUESE -> "há ${days}d"
            AppLanguage.RUSSIAN -> "$days дн назад"
            AppLanguage.JAPANESE -> "${days}日前"
            AppLanguage.ENGLISH -> "${days}d ago"
        }
        else -> SimpleDateFormat("d MMM", language.toJavaLocale()).format(Date(timestampMillis))
    }
}

/**
 * Subtle, compact theme toggle pill (`🌙` / `☀`, `27.dp` tall) matching [IfxCompactLanguageChip]
 * so users can switch Dark / Light mode right on Welcome, Login, Register, Forgot Password, and Onboarding.
 */
@Composable
fun IfxCompactThemeChip(
    onDarkSurface: Boolean = LocalIfxIsDark.current,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIfxIsDark.current
    val onSetThemeMode = LocalIfxSetThemeMode.current
    val useDarkPill = onDarkSurface || isDark

    val bg = if (useDarkPill) Color(0xFF191C1A) else Color(0xFFF6F7F4)
    val border = if (useDarkPill) Color.White.copy(alpha = 0.20f) else Color(0xFFDADED3)
    val iconTint = if (isDark) IfxLime else if (useDarkPill) Color(0xFFE5E7EB) else Color(0xFF474D46)

    Surface(
        onClick = {
            onSetThemeMode(if (isDark) AppThemeMode.LIGHT else AppThemeMode.DARK)
        },
        shape = CircleShape,
        color = bg,
        border = BorderStroke(0.9.dp, border),
        modifier = modifier.height(27.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(13.dp)) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val stroke = 1.25.dp.toPx()
                if (isDark) {
                    // Crisp Sun icon (tap to switch to Light, or indicates Dark active with Lime glow)
                    val r = size.width * 0.24f
                    drawCircle(color = iconTint, radius = r, center = Offset(cx, cy), style = Stroke(width = stroke))
                    for (i in 0 until 8) {
                        val angle = (i * 45.0) * PI / 180.0
                        val r1 = size.width * 0.35f
                        val r2 = size.width * 0.47f
                        drawLine(
                            color = iconTint,
                            start = Offset(cx + (r1 * cos(angle)).toFloat(), cy + (r1 * sin(angle)).toFloat()),
                            end = Offset(cx + (r2 * cos(angle)).toFloat(), cy + (r2 * sin(angle)).toFloat()),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                    }
                } else {
                    // Crisp Crescent Moon icon
                    val r = size.width * 0.38f
                    val moon = Path().apply {
                        moveTo(cx + r * 0.15f, cy - r * 0.92f)
                        cubicTo(
                            cx - r * 0.85f, cy - r * 0.80f,
                            cx - r * 0.95f, cy + r * 0.75f,
                            cx + r * 0.25f, cy + r * 0.92f
                        )
                        cubicTo(
                            cx + r * 0.72f, cy + r * 0.92f,
                            cx + r * 0.95f, cy + r * 0.55f,
                            cx + r * 0.95f, cy + r * 0.35f
                        )
                        cubicTo(
                            cx + r * 0.32f, cy + r * 0.45f,
                            cx - r * 0.12f, cy - r * 0.22f,
                            cx + r * 0.15f, cy - r * 0.92f
                        )
                        close()
                    }
                    drawPath(
                        path = moon,
                        color = iconTint,
                        style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

/**
 * Paired compact utility pills (`[🌙/☀] [🌐 EN ▾]`) for Welcome, Login, Register, Forgot Password, and Onboarding.
 */
@Composable
fun IfxCompactHeaderControls(
    forceDarkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val useDark = forceDarkSurface || LocalIfxIsDark.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IfxCompactThemeChip(onDarkSurface = useDark)
        IfxCompactLanguageChip(onDarkSurface = useDark)
    }
}

/**
 * Subtle, compact language switcher pill (`🌐 EN ▾`) designed for Welcome, Login, Register, and Forgot Password
 * headers so users can switch languages before signing in without visual clutter.
 */
@Composable
fun IfxCompactLanguageChip(
    onDarkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val currentLanguage = LocalIfxLanguage.current
    val strings = LocalIfxStrings.current
    val onLanguageSelected = LocalIfxSetLanguage.current
    val useDarkPill = onDarkSurface || LocalIfxIsDark.current
    var showPicker by rememberSaveable { mutableStateOf(false) }

    val bg = if (useDarkPill) Color(0xFF191C1A) else Color(0xFFF6F7F4)
    val border = if (useDarkPill) Color.White.copy(alpha = 0.20f) else Color(0xFFDADED3)
    val fg = if (useDarkPill) Color(0xFFE5E7EB) else Color(0xFF474D46)

    Surface(
        onClick = { showPicker = true },
        shape = CircleShape,
        color = bg,
        border = BorderStroke(0.9.dp, border),
        modifier = modifier.height(27.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Canvas(modifier = Modifier.size(12.dp)) {
                val r = size.width * 0.44f
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val stroke = 1.15.dp.toPx()
                drawCircle(color = fg, radius = r, center = c, style = Stroke(width = stroke))
                drawLine(color = fg, start = Offset(c.x - r, c.y), end = Offset(c.x + r, c.y), strokeWidth = stroke)
                drawOval(
                    color = fg,
                    topLeft = Offset(c.x - r * 0.48f, c.y - r),
                    size = Size(r * 0.96f, r * 2f),
                    style = Stroke(width = stroke)
                )
            }
            Text(
                text = "${currentLanguage.shortBadge} ▾",
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 0.2.sp,
                color = fg
            )
        }
    }

    if (showPicker) {
        IfxLanguagePickerSheet(
            currentLanguage = currentLanguage,
            headerTitle = strings.languageLabel,
            onSelectLanguage = { chosen ->
                onLanguageSelected(chosen)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IfxLanguagePickerSheet(
    currentLanguage: AppLanguage,
    headerTitle: String,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIfxIsDark.current
    val sheetBg = if (isDark) Color(0xFF141816) else Color.White
    val handleCol = if (isDark) Color(0xFF343B36) else Color(0xFFD5D9CE)
    val titleCol = if (isDark) Color.White else IfxBlack
    val closeBg = if (isDark) Color(0xFF1E2420) else Color.White
    val closeBorder = if (isDark) Color(0xFF323934) else Color(0xFFD5D9CE)
    val cardBg = if (isDark) Color(0xFF1A1F1C) else Color.White
    val cardBorder = if (isDark) Color(0xFF2C332E) else Color(0xFFDADED3)
    val subCol = if (isDark) Color(0xFF9CA3AF) else Color(0xFF60675F)
    val dividerCol = if (isDark) Color(0xFF262C28) else Color(0xFFECEFE6)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(handleCol)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headerTitle,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    letterSpacing = (-0.5).sp,
                    color = titleCol
                )

                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = closeBg,
                    border = BorderStroke(1.2.dp, closeBorder),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "Close",
                            tint = titleCol,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Compact scrollable card (~5 rows visible at once so sheet stays ~48% of screen height)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 286.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    AppLanguage.entries.forEachIndexed { idx, lang ->
                        val selected = lang == currentLanguage
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectLanguage(lang) }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = lang.nativeName,
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = titleCol
                                )
                                Text(
                                    text = lang.englishName,
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 12.5.sp,
                                    color = subCol
                                )
                            }

                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(IfxLime),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.size(12.dp)) {
                                        val w = size.width
                                        val h = size.height
                                        val checkPath = Path().apply {
                                            moveTo(w * 0.16f, h * 0.52f)
                                            lineTo(w * 0.42f, h * 0.78f)
                                            lineTo(w * 0.86f, h * 0.24f)
                                        }
                                        drawPath(
                                            path = checkPath,
                                            color = IfxBlack,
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
                        if (idx < AppLanguage.entries.lastIndex) {
                            HorizontalDivider(color = dividerCol)
                        }
                    }
                }
            }
        }
    }
}

fun stringsForLanguage(language: AppLanguage): IfxLocalizedStrings = when (language) {
    AppLanguage.ENGLISH -> IfxLocalizedStrings(
        navHome = "Home",
        navBuilder = "Builder",
        navNotebook = "Notebook",
        navProfile = "Profile",
        hiGreeting = "Hi,",
        pickedForYourDay = "Picked for your day",
        tapSparkHint = "Tap a Spark to switch it on or off.",
        newSpark = "New Spark",
        catRecommended = "Recommended",
        catRecommendedSub = "Picked to automate your daily essentials",
        catMostPopular = "Most Popular",
        catMostPopularSub = "Most connected Sparks across ifx",
        catHealthy = "Healthy",
        catHealthySub = "Suggested for better rest, habits, and focus",
        catProductivity = "Productivity",
        catProductivitySub = "Keep deadlines, briefings, and meetings on track",
        catFinance = "Finance",
        catFinanceSub = "Track receipts and bill due dates automatically",
        catMySparks = "My Sparks",
        catMySparksSub = "Custom workflows created by you or AI",
        catAll = "All",
        catAllSub = "Browse all official and custom Sparks",
        catFavorites = "Favorites",
        catFavoritesSub = "Your starred Sparks for quick access",
        stepWord = "STEP",
        stepsWord = "STEPS",
        runsUpper = "RUNS",
        startAction = "Start",
        createFirstSparkTitle = "Create your\nfirst Spark",
        createFirstSparkSub = "Say a routine in plain words and Gemini drafts it for you.",
        orStartFromTemplate = "OR START FROM A TEMPLATE",
        noCustomSparksYet = "No custom Sparks yet",
        inboxTitle = "Inbox",
        markAllRead = "Mark all read",
        unreadLabel = "Unread",
        clearAll = "Clear all",
        noActivityYet = "No activity yet",
        notebookTitle = "Notebook",
        notebookSubtitle = "Local smart notes saved by your Sparks or written by you.",
        offlineBadge = "OFFLINE",
        addNoteShort = "+ Note",
        searchNotesPlaceholder = "Search notes, tags, or Sparks...",
        nbFilterAutoSaved = "Auto-saved",
        nbFilterManual = "Manual",
        nbFilterPinned = "Pinned",
        manualBadge = "MANUAL",
        autoBadge = "AUTO",
        pinAction = "Pin",
        pinnedState = "Pinned",
        noMatchingNotes = "No matching notes",
        noNotesYet = "No notes here yet",
        resetFilter = "Reset filter",
        createNoteButton = "+ Create Note",
        editNoteTitle = "Edit Note",
        newNoteTitle = "New Offline Note",
        noteTitleLabel = "Title",
        noteDetailsLabel = "Note details",
        noteTagsLabel = "Tags",
        pinToTopLabel = "Pin to top",
        deleteShort = "Delete",
        saveOfflineButton = "Save offline",
        justNow = "Just now",
        yesterday = "Yesterday",
        profileTitle = "Profile",
        guestStoredSubtitle = "Guest · stored on this device",
        edit = "Edit",
        active = "Active",
        notes = "Notes",
        runs = "Runs",
        overviewTab = "Overview",
        runHistoryTab = "Run History",
        preferencesHeader = "PREFERENCES",
        languageLabel = "Language",
        themeLabel = "Theme",
        accountHeader = "ACCOUNT",
        changeAccount = "Change account",
        helpAndAbout = "Help & about",
        logOut = "Log out",
        deleteAccount = "Delete account",
        filterAll = "All",
        filterLive = "Live",
        filterDryRun = "Dry-Run",
        clear = "Clear",
        noRunsTitle = "No runs recorded yet",
        noRunsEmptyHint = "Run any Spark or test with Dry-Run in Builder — every execution trace is logged locally offline.",
        noRunsFilteredHint = "No matching runs recorded for this filter.",
        logoutConfirmTitle = "Log out of ifx?",
        logoutConfirmBody = "You can sign back in any time. Sparks saved to your account stay safe.",
        deleteConfirmTitle = "Delete your account?",
        deleteConfirmBody = "This permanently removes your Sparks, notes and run history. This can't be undone.",
        typeDeleteLabel = "TYPE DELETE TO CONFIRM",
        cancel = "Cancel",
        replayQuickTour = "Replay guided quick tour",
        homeLayout = "Home layout",
        emptyStateShort = "Empty",
        restoreDefaultSparks = "Restore default Sparks",
        aboutTaglineDesc = "Draft personal workflows in plain language, inspect every step on the visual Builder canvas, verify safely with Dry-Run, and execute reliably offline.",
        welcomeToIfx = "Welcome\nto ifx",
        welcomeBackHero = "Welcome\nback",
        chooseHowToStart = "CHOOSE HOW TO START",
        orUseAnotherWay = "OR USE ANOTHER WAY",
        emailAndPassword = "Email & password",
        cloudBackupSub = "Cloud backup of your Sparks",
        signInWithPasswordSub = "Sign in with your password",
        continueWithGoogle = "Continue with Google",
        syncsGmailSub = "Syncs Gmail and Calendar",
        continueWithMicrosoft = "Continue with Microsoft",
        syncsOutlookSub = "Syncs Outlook and Calendar",
        continueAsGuest = "Continue as guest",
        guestStaysSub = "Anonymous. Stays on this device",
        haveAccountPrefix = "Have an account? ",
        signIn = "Sign in",
        signingIn = "Signing in...",
        continueAsPrefix = "Continue as",
        notYouPrefix = "Not",
        useDifferentAccount = "Use a different account",
        loginWelcomeBack = "Welcome back",
        loginSubtitle = "Sign in to pick up where your Sparks left off.",
        emailLabel = "Email",
        passwordLabel = "Password",
        confirmPasswordLabel = "Confirm password",
        enterPasswordPlaceholder = "Enter your password",
        forgotPasswordLink = "Forgot password?",
        orContinueWith = "or continue with",
        guestShort = "Guest",
        newToIfxPrefix = "New to ifx? ",
        createAccountLink = "Create account",
        createYourAccountTitle = "Create your account",
        continueButton = "Continue",
        finishButton = "Finish",
        forgotSubtitle = "Enter your email and we will send a reset link.",
        sendResetLink = "Send reset link",
        backToSignIn = "Back to sign in",
        checkYourInbox = "Check your inbox",
        openEmailApp = "Open email app"
    )

    AppLanguage.TURKISH -> IfxLocalizedStrings(
        navHome = "Ana Ekran",
        navBuilder = "Oluşturucu",
        navNotebook = "Notlar",
        navProfile = "Profil",
        hiGreeting = "Merhaba,",
        pickedForYourDay = "Günün için seçildi",
        tapSparkHint = "Açmak veya kapatmak için bir Spark'a dokunun.",
        newSpark = "Yeni Spark",
        catRecommended = "Önerilen",
        catRecommendedSub = "Günlük rutinlerinizi otomatikleştirmek için seçildi",
        catMostPopular = "En Popüler",
        catMostPopularSub = "ifx genelinde en çok kullanılan Spark'lar",
        catHealthy = "Sağlık",
        catHealthySub = "Daha iyi dinlenme, alışkanlık ve odak için",
        catProductivity = "Üretkenlik",
        catProductivitySub = "Son teslimleri, özetleri ve toplantıları takip edin",
        catFinance = "Finans",
        catFinanceSub = "Makbuzları ve fatura tarihlerini otomatik kaydedin",
        catMySparks = "Spark'larım",
        catMySparksSub = "Sizin veya AI'ın oluşturduğu özel akışlar",
        catAll = "Tümü",
        catAllSub = "Tüm resmi ve özel Spark'lara göz atın",
        catFavorites = "Favoriler",
        catFavoritesSub = "Hızlı erişim için yıldızladığın Spark'lar",
        stepWord = "ADIM",
        stepsWord = "ADIM",
        runsUpper = "ÇALIŞMA",
        startAction = "Başlat",
        createFirstSparkTitle = "İlk Spark'ını\noluştur",
        createFirstSparkSub = "Rutinini doğal dille söyle, Gemini senin için taslasın.",
        orStartFromTemplate = "VEYA ŞABLONDAN BAŞLA",
        noCustomSparksYet = "Henüz özel Spark yok",
        inboxTitle = "Gelen Kutusu",
        markAllRead = "Tümünü okundu say",
        unreadLabel = "Okunmamış",
        clearAll = "Tümünü temizle",
        noActivityYet = "Henüz etkinlik yok",
        notebookTitle = "Not Defteri",
        notebookSubtitle = "Spark'larınız tarafından veya sizin yazdığınız çevrimdışı akıllı notlar.",
        offlineBadge = "ÇEVRİMDIŞI",
        addNoteShort = "+ Not",
        searchNotesPlaceholder = "Not, etiket veya Spark ara...",
        nbFilterAutoSaved = "Otomatik",
        nbFilterManual = "Manuel",
        nbFilterPinned = "Sabitlenen",
        manualBadge = "MANUEL",
        autoBadge = "OTO",
        pinAction = "Sabitle",
        pinnedState = "Sabitlendi",
        noMatchingNotes = "Eşleşen not yok",
        noNotesYet = "Henüz not eklenmedi",
        resetFilter = "Filtreyi sıfırla",
        createNoteButton = "+ Not Oluştur",
        editNoteTitle = "Notu Düzenle",
        newNoteTitle = "Yeni Çevrimdışı Not",
        noteTitleLabel = "Başlık",
        noteDetailsLabel = "Not içeriği",
        noteTagsLabel = "Etiketler",
        pinToTopLabel = "En üste sabitle",
        deleteShort = "Sil",
        saveOfflineButton = "Çevrimdışı kaydet",
        justNow = "Az önce",
        yesterday = "Dün",
        profileTitle = "Profil",
        guestStoredSubtitle = "Misafir · bu cihazda kayıtlı",
        edit = "Düzenle",
        active = "Aktif",
        notes = "Notlar",
        runs = "Çalışma",
        overviewTab = "Genel",
        runHistoryTab = "Geçmiş",
        preferencesHeader = "TERCİHLER",
        languageLabel = "Dil",
        themeLabel = "Tema",
        accountHeader = "HESAP",
        changeAccount = "Hesap değiştir",
        helpAndAbout = "Yardım ve hakkında",
        logOut = "Çıkış yap",
        deleteAccount = "Hesabı sil",
        filterAll = "Tümü",
        filterLive = "Canlı",
        filterDryRun = "Test",
        clear = "Temizle",
        noRunsTitle = "Henüz çalışma kaydı yok",
        noRunsEmptyHint = "Bir Spark çalıştırın veya Oluşturucu'da Dry-Run deneyin — tüm adımlar çevrimdışı kaydedilir.",
        noRunsFilteredHint = "Bu filtre için kayıt bulunamadı.",
        logoutConfirmTitle = "ifx'ten çıkış yapılsın mı?",
        logoutConfirmBody = "İstediğiniz zaman tekrar giriş yapabilirsiniz. Hesabınıza kayıtlı Spark'lar güvende kalır.",
        deleteConfirmTitle = "Hesabınız silinsin mi?",
        deleteConfirmBody = "Bu işlem Spark'larınızı, notlarınızı ve çalışma geçmişinizi kalıcı olarak siler. Geri alınamaz.",
        typeDeleteLabel = "ONAYLAMAK İÇİN DELETE YAZIN",
        cancel = "İptal",
        replayQuickTour = "Hızlı uygulama turunu başlat",
        homeLayout = "Ana ekran düzeni",
        emptyStateShort = "Boş",
        restoreDefaultSparks = "Varsayılan Spark'ları geri yükle",
        aboutTaglineDesc = "Doğal dil ile kişisel otomasyonlar oluşturun, görsel Oluşturucu'da düzenleyin, Dry-Run ile test edin ve çevrimdışı çalıştırın.",
        welcomeToIfx = "ifx'e\nhoş geldin",
        welcomeBackHero = "Tekrar\nhoş geldin",
        chooseHowToStart = "NASIL BAŞLAYACAĞINI SEÇ",
        orUseAnotherWay = "VEYA BAŞKA BİR YÖNTEM SEÇ",
        emailAndPassword = "E-posta ve şifre",
        cloudBackupSub = "Spark'larınızın bulut yedeği",
        signInWithPasswordSub = "Şifrenizle giriş yapın",
        continueWithGoogle = "Google ile devam et",
        syncsGmailSub = "Gmail ve Takvim senkronizasyonu",
        continueWithMicrosoft = "Microsoft ile devam et",
        syncsOutlookSub = "Outlook ve Takvim senkronizasyonu",
        continueAsGuest = "Misafir olarak devam et",
        guestStaysSub = "Anonim. Yalnızca bu cihazda kalır",
        haveAccountPrefix = "Hesabın var mı? ",
        signIn = "Giriş yap",
        signingIn = "Giriş yapılıyor...",
        continueAsPrefix = "Devam et:",
        notYouPrefix = "Sen değil misin?",
        useDifferentAccount = "Farklı bir hesap kullan",
        loginWelcomeBack = "Tekrar hoş geldin",
        loginSubtitle = "Spark'larının kaldığı yerden devam etmek için giriş yap.",
        emailLabel = "E-posta",
        passwordLabel = "Şifre",
        confirmPasswordLabel = "Şifreyi onayla",
        enterPasswordPlaceholder = "Şifrenizi girin",
        forgotPasswordLink = "Şifremi unuttum?",
        orContinueWith = "veya şununla devam et",
        guestShort = "Misafir",
        newToIfxPrefix = "ifx'te yeni misin? ",
        createAccountLink = "Hesap oluştur",
        createYourAccountTitle = "Hesabını oluştur",
        continueButton = "Devam et",
        finishButton = "Bitir",
        forgotSubtitle = "E-posta adresinizi girin, sıfırlama bağlantısı gönderelim.",
        sendResetLink = "Sıfırlama bağlantısı gönder",
        backToSignIn = "Giriş ekranına dön",
        checkYourInbox = "Gelen kutunu kontrol et",
        openEmailApp = "E-posta uygulamasını aç"
    )

    AppLanguage.ARABIC -> IfxLocalizedStrings(
        navHome = "الرئيسية",
        navBuilder = "المُنشئ",
        navNotebook = "الملاحظات",
        navProfile = "الملف",
        hiGreeting = "مرحباً،",
        pickedForYourDay = "مختارة ليومك",
        tapSparkHint = "اضغط على أي Spark لتفعيله أو إيقافه.",
        newSpark = "Spark جديد",
        catRecommended = "موصى به",
        catRecommendedSub = "مختارة لأتمتة مهامك اليومية الأساسية",
        catMostPopular = "الأكثر شيوعاً",
        catMostPopularSub = "أكثر تدفقات Spark استخداماً في ifx",
        catHealthy = "الصحة",
        catHealthySub = "لتحسين الراحة والعادات والتركيز",
        catProductivity = "الإنتاجية",
        catProductivitySub = "تتبع المواعيد النهائية والملخصات والاجتماعات",
        catFinance = "المالية",
        catFinanceSub = "حفظ الإيصالات وتنبيهات الفواتير تلقائياً",
        catMySparks = "تدفقاتي",
        catMySparksSub = "تدفقات مخصصة أنشأتها أنت أو الذكاء الاصطناعي",
        catAll = "الكل",
        catAllSub = "تصفح جميع التدفقات الرسمية والمخصصة",
        catFavorites = "المفضلة",
        catFavoritesSub = "تدفقات Spark المميزة بنجمة للوصول السريع",
        stepWord = "خطوة",
        stepsWord = "خطوات",
        runsUpper = "التشغيلات",
        startAction = "ابدأ",
        createFirstSparkTitle = "أنشئ أول\nSpark لك",
        createFirstSparkSub = "صف روتينك بكلمات بسيطة وسيقوم Gemini بصياغته لك.",
        orStartFromTemplate = "أو ابدأ من قالب جاهز",
        noCustomSparksYet = "لا توجد تدفقات مخصصة بعد",
        inboxTitle = "الوارد",
        markAllRead = "تحديد الكل كمقروء",
        unreadLabel = "غير مقروء",
        clearAll = "مسح الكل",
        noActivityYet = "لا يوجد نشاط بعد",
        notebookTitle = "دفتر الملاحظات",
        notebookSubtitle = "ملاحظات ذكية محفوظة محلياً بدون إنترنت.",
        offlineBadge = "بدون إنترنت",
        addNoteShort = "+ ملاحظة",
        searchNotesPlaceholder = "ابحث في الملاحظات أو الوسوم...",
        nbFilterAutoSaved = "حفظ تلقائي",
        nbFilterManual = "يدوي",
        nbFilterPinned = "مثبتة",
        manualBadge = "يدوي",
        autoBadge = "تلقائي",
        pinAction = "تثبيت",
        pinnedState = "مثبتة",
        noMatchingNotes = "لا توجد ملاحظات مطابقة",
        noNotesYet = "لا توجد ملاحظات هنا بعد",
        resetFilter = "إعادة ضبط الفلتر",
        createNoteButton = "+ إنشاء ملاحظة",
        editNoteTitle = "تعديل الملاحظة",
        newNoteTitle = "ملاحظة جديدة بدون إنترنت",
        noteTitleLabel = "العنوان",
        noteDetailsLabel = "تفاصيل الملاحظة",
        noteTagsLabel = "الوسوم",
        pinToTopLabel = "تثبيت في الأعلى",
        deleteShort = "حذف",
        saveOfflineButton = "حفظ محلياً",
        justNow = "الآن",
        yesterday = "أمس",
        profileTitle = "الملف الشخصي",
        guestStoredSubtitle = "ضيف · محفوظ على هذا الجهاز",
        edit = "تعديل",
        active = "نشط",
        notes = "ملاحظات",
        runs = "تشغيلات",
        overviewTab = "نظرة عامة",
        runHistoryTab = "السجل",
        preferencesHeader = "التفضيلات",
        languageLabel = "اللغة",
        themeLabel = "المظهر",
        accountHeader = "الحساب",
        changeAccount = "تبديل الحساب",
        helpAndAbout = "المساعدة وحول التطبيق",
        logOut = "تسجيل الخروج",
        deleteAccount = "حذف الحساب",
        filterAll = "الكل",
        filterLive = "مباشر",
        filterDryRun = "تجريبي",
        clear = "مسح",
        noRunsTitle = "لا توجد عمليات مسجلة بعد",
        noRunsEmptyHint = "شغّل أي Spark أو جرّب الفحص التجريبي في المُنشئ لحفظ السجل محلياً.",
        noRunsFilteredHint = "لا توجد سجلات مطابقة لهذا الفلتر.",
        logoutConfirmTitle = "تسجيل الخروج من ifx؟",
        logoutConfirmBody = "يمكنك تسجيل الدخول مجدداً في أي وقت. تبقى تدفقات Spark المحفوظة في حسابك آمنة.",
        deleteConfirmTitle = "حذف حسابك؟",
        deleteConfirmBody = "سيؤدي هذا إلى إزالة تدفقات Spark والملاحظات وسجل التشغيل نهائياً. لا يمكن التراجع عن هذا الإجراء.",
        typeDeleteLabel = "اكتب DELETE للتأكيد",
        cancel = "إلغاء",
        replayQuickTour = "إعادة الجولة التعريفية",
        homeLayout = "تخطيط الرئيسية",
        emptyStateShort = "فارغ",
        restoreDefaultSparks = "استعادة التدفقات الافتراضية",
        aboutTaglineDesc = "أنشئ مهام الأتمتة الشخصية بلغة طبيعية، وراجع كل خطوة بصرياً، وشغّلها بثبات حتى بدون إنترنت.",
        welcomeToIfx = "مرحباً بك\nفي ifx",
        welcomeBackHero = "مرحباً\nبعودتك",
        chooseHowToStart = "اختر طريقة البدء",
        orUseAnotherWay = "أو استخدم طريقة أخرى",
        emailAndPassword = "البريد الإلكتروني وكلمة المرور",
        cloudBackupSub = "نسخ احتياطي سحابي لتدفقات Spark",
        signInWithPasswordSub = "تسجيل الدخول بكلمة المرور",
        continueWithGoogle = "المتابعة باستخدام Google",
        syncsGmailSub = "مزامنة Gmail والتقويم",
        continueWithMicrosoft = "المتابعة باستخدام Microsoft",
        syncsOutlookSub = "مزامنة Outlook والتقويم",
        continueAsGuest = "المتابعة كضيف",
        guestStaysSub = "مجهول الهوية. يبقى على هذا الجهاز",
        haveAccountPrefix = "لديك حساب بالفعل؟ ",
        signIn = "تسجيل الدخول",
        signingIn = "جارٍ تسجيل الدخول...",
        continueAsPrefix = "المتابعة باسم",
        notYouPrefix = "لست",
        useDifferentAccount = "استخدم حساباً آخر",
        loginWelcomeBack = "مرحباً بعودتك",
        loginSubtitle = "سجّل الدخول لمتابعة تدفقات Spark الخاصة بك.",
        emailLabel = "البريد الإلكتروني",
        passwordLabel = "كلمة المرور",
        confirmPasswordLabel = "تأكيد كلمة المرور",
        enterPasswordPlaceholder = "أدخل كلمة المرور",
        forgotPasswordLink = "نسيت كلمة المرور؟",
        orContinueWith = "أو المتابعة عبر",
        guestShort = "ضيف",
        newToIfxPrefix = "جديد في ifx؟ ",
        createAccountLink = "إنشاء حساب",
        createYourAccountTitle = "إنشاء حسابك",
        continueButton = "متابعة",
        finishButton = "إنهاء",
        forgotSubtitle = "أدخل بريدك الإلكتروني وسنرسل رابط إعادة التعيين.",
        sendResetLink = "إرسال رابط التعيين",
        backToSignIn = "العودة لتسجيل الدخول",
        checkYourInbox = "تحقق من بريدك الوارد",
        openEmailApp = "فتح تطبيق البريد"
    )

    AppLanguage.GERMAN -> IfxLocalizedStrings(
        navHome = "Start",
        navBuilder = "Editor",
        navNotebook = "Notizen",
        navProfile = "Profil",
        hiGreeting = "Hallo,",
        pickedForYourDay = "Für deinen Tag ausgewählt",
        tapSparkHint = "Tippe auf einen Spark, um ihn ein- oder auszuschalten.",
        newSpark = "Neuer Spark",
        catRecommended = "Empfohlen",
        catRecommendedSub = "Ausgewählt für deine täglichen Routinen",
        catMostPopular = "Beliebt",
        catMostPopularSub = "Meistgenutzte Sparks in ifx",
        catHealthy = "Gesundheit",
        catHealthySub = "Für besseren Schlaf, Gewohnheiten und Fokus",
        catProductivity = "Produktivität",
        catProductivitySub = "Fristen, Briefings und Meetings im Blick",
        catFinance = "Finanzen",
        catFinanceSub = "Belege und Rechnungen automatisch erfassen",
        catMySparks = "Meine Sparks",
        catMySparksSub = "Eigene oder KI-erstellte Workflows",
        catAll = "Alle",
        catAllSub = "Alle offiziellen und eigenen Sparks",
        catFavorites = "Favoriten",
        catFavoritesSub = "Deine markierten Sparks für schnellen Zugriff",
        stepWord = "SCHRITT",
        stepsWord = "SCHRITTE",
        runsUpper = "LÄUFE",
        startAction = "Starten",
        createFirstSparkTitle = "Erstelle deinen\nersten Spark",
        createFirstSparkSub = "Beschreibe deine Routine in einfachen Worten.",
        orStartFromTemplate = "ODER MIT VORLAGE STARTEN",
        noCustomSparksYet = "Noch keine eigenen Sparks",
        inboxTitle = "Posteingang",
        markAllRead = "Alle als gelesen",
        unreadLabel = "Ungelesen",
        clearAll = "Alle löschen",
        noActivityYet = "Noch keine Aktivität",
        notebookTitle = "Notizbuch",
        notebookSubtitle = "Lokale Offline-Notizen deiner Sparks oder von dir verfasst.",
        offlineBadge = "OFFLINE",
        addNoteShort = "+ Notiz",
        searchNotesPlaceholder = "Notizen, Tags oder Sparks suchen...",
        nbFilterAutoSaved = "Automatisch",
        nbFilterManual = "Manuell",
        nbFilterPinned = "Angepinnt",
        manualBadge = "MANUELL",
        autoBadge = "AUTO",
        pinAction = "Pin",
        pinnedState = "Angepinnt",
        noMatchingNotes = "Keine passenden Notizen",
        noNotesYet = "Noch keine Notizen vorhanden",
        resetFilter = "Filter zurücksetzen",
        createNoteButton = "+ Notiz erstellen",
        editNoteTitle = "Notiz bearbeiten",
        newNoteTitle = "Neue Offline-Notiz",
        noteTitleLabel = "Titel",
        noteDetailsLabel = "Notizinhalt",
        noteTagsLabel = "Tags",
        pinToTopLabel = "Oben anheften",
        deleteShort = "Löschen",
        saveOfflineButton = "Offline speichern",
        justNow = "Gerade eben",
        yesterday = "Gestern",
        profileTitle = "Profil",
        guestStoredSubtitle = "Gast · auf diesem Gerät gespeichert",
        edit = "Bearbeiten",
        active = "Aktiv",
        notes = "Notizen",
        runs = "Läufe",
        overviewTab = "Übersicht",
        runHistoryTab = "Verlauf",
        preferencesHeader = "EINSTELLUNGEN",
        languageLabel = "Sprache",
        themeLabel = "Design",
        accountHeader = "KONTO",
        changeAccount = "Konto wechseln",
        helpAndAbout = "Hilfe & Info",
        logOut = "Abmelden",
        deleteAccount = "Konto löschen",
        filterAll = "Alle",
        filterLive = "Live",
        filterDryRun = "Testlauf",
        clear = "Leeren",
        noRunsTitle = "Noch keine Läufe aufgezeichnet",
        noRunsEmptyHint = "Starte einen Spark oder nutze Dry-Run im Editor — jeder Ablauf wird lokal gespeichert.",
        noRunsFilteredHint = "Keine passenden Läufe für diesen Filter.",
        logoutConfirmTitle = "Von ifx abmelden?",
        logoutConfirmBody = "Du kannst dich jederzeit wieder anmelden. Gespeicherte Sparks bleiben sicher erhalten.",
        deleteConfirmTitle = "Konto löschen?",
        deleteConfirmBody = "Dadurch werden deine Sparks, Notizen und der Verlauf dauerhaft gelöscht. Dies kann nicht rückgängig gemacht werden.",
        typeDeleteLabel = "ZUR BESTÄTIGUNG DELETE EINGEBEN",
        cancel = "Abbrechen",
        replayQuickTour = "Kurztour erneut starten",
        homeLayout = "Start-Ansicht",
        emptyStateShort = "Leer",
        restoreDefaultSparks = "Standard-Sparks wiederherstellen",
        aboutTaglineDesc = "Erstelle persönliche Workflows in Alltagssprache, prüfe jeden Schritt visuell im Editor und führe sie zuverlässig offline aus.",
        welcomeToIfx = "Willkommen\nbei ifx",
        welcomeBackHero = "Willkommen\nzurück",
        chooseHowToStart = "WÄHLE WIE DU STARTEST",
        orUseAnotherWay = "ODER ANDERE METHODE NUTZEN",
        emailAndPassword = "E-Mail & Passwort",
        cloudBackupSub = "Cloud-Sicherung deiner Sparks",
        signInWithPasswordSub = "Mit Passwort anmelden",
        continueWithGoogle = "Weiter mit Google",
        syncsGmailSub = "Synchronisiert Gmail und Kalender",
        continueWithMicrosoft = "Weiter mit Microsoft",
        syncsOutlookSub = "Synchronisiert Outlook und Kalender",
        continueAsGuest = "Als Gast fortfahren",
        guestStaysSub = "Anonym. Bleibt auf diesem Gerät",
        haveAccountPrefix = "Bereits ein Konto? ",
        signIn = "Anmelden",
        signingIn = "Anmeldung...",
        continueAsPrefix = "Weiter als",
        notYouPrefix = "Nicht",
        useDifferentAccount = "Anderes Konto verwenden",
        loginWelcomeBack = "Willkommen zurück",
        loginSubtitle = "Melde dich an, um mit deinen Sparks fortzufahren.",
        emailLabel = "E-Mail",
        passwordLabel = "Passwort",
        confirmPasswordLabel = "Passwort bestätigen",
        enterPasswordPlaceholder = "Passwort eingeben",
        forgotPasswordLink = "Passwort vergessen?",
        orContinueWith = "oder weiter mit",
        guestShort = "Gast",
        newToIfxPrefix = "Neu bei ifx? ",
        createAccountLink = "Konto erstellen",
        createYourAccountTitle = "Konto erstellen",
        continueButton = "Weiter",
        finishButton = "Fertig",
        forgotSubtitle = "Gib deine E-Mail ein, um einen Link zum Zurücksetzen zu erhalten.",
        sendResetLink = "Link senden",
        backToSignIn = "Zurück zur Anmeldung",
        checkYourInbox = "Postfach prüfen",
        openEmailApp = "E-Mail-App öffnen"
    )

    AppLanguage.SPANISH -> IfxLocalizedStrings(
        navHome = "Inicio",
        navBuilder = "Editor",
        navNotebook = "Notas",
        navProfile = "Perfil",
        hiGreeting = "Hola,",
        pickedForYourDay = "Elegido para tu día",
        tapSparkHint = "Toca un Spark para activarlo o desactivarlo.",
        newSpark = "Nuevo Spark",
        catRecommended = "Recomendado",
        catRecommendedSub = "Elegidos para automatizar tu día a día",
        catMostPopular = "Más Populares",
        catMostPopularSub = "Los Sparks más usados en ifx",
        catHealthy = "Salud",
        catHealthySub = "Para mejorar descanso, hábitos y enfoque",
        catProductivity = "Productividad",
        catProductivitySub = "Mantén entregas, resúmenes y reuniones al día",
        catFinance = "Finanzas",
        catFinanceSub = "Registra recibos y vencimientos automáticamente",
        catMySparks = "Mis Sparks",
        catMySparksSub = "Flujos creados por ti o con IA",
        catAll = "Todos",
        catAllSub = "Explora todos los Sparks oficiales y propios",
        catFavorites = "Favoritos",
        catFavoritesSub = "Tus Sparks destacados para acceso rápido",
        stepWord = "PASO",
        stepsWord = "PASOS",
        runsUpper = "EJECUCIONES",
        startAction = "Iniciar",
        createFirstSparkTitle = "Crea tu\nprimer Spark",
        createFirstSparkSub = "Di tu rutina en palabras simples y Gemini la diseña por ti.",
        orStartFromTemplate = "O EMPIEZA CON UNA PLANTILLA",
        noCustomSparksYet = "Aún no hay Sparks propios",
        inboxTitle = "Bandeja",
        markAllRead = "Marcar todo leído",
        unreadLabel = "No leídos",
        clearAll = "Borrar todo",
        noActivityYet = "Sin actividad aún",
        notebookTitle = "Cuaderno",
        notebookSubtitle = "Notas inteligentes guardadas localmente sin conexión.",
        offlineBadge = "SIN CONEXIÓN",
        addNoteShort = "+ Nota",
        searchNotesPlaceholder = "Buscar notas, etiquetas o Sparks...",
        nbFilterAutoSaved = "Auto-guardado",
        nbFilterManual = "Manual",
        nbFilterPinned = "Fijadas",
        manualBadge = "MANUAL",
        autoBadge = "AUTO",
        pinAction = "Fijar",
        pinnedState = "Fijada",
        noMatchingNotes = "No hay notas coincidentes",
        noNotesYet = "Aún no hay notas aquí",
        resetFilter = "Restablecer filtro",
        createNoteButton = "+ Crear Nota",
        editNoteTitle = "Editar Nota",
        newNoteTitle = "Nueva Nota Offline",
        noteTitleLabel = "Título",
        noteDetailsLabel = "Detalles de la nota",
        noteTagsLabel = "Etiquetas",
        pinToTopLabel = "Fijar arriba",
        deleteShort = "Eliminar",
        saveOfflineButton = "Guardar offline",
        justNow = "Ahora",
        yesterday = "Ayer",
        profileTitle = "Perfil",
        guestStoredSubtitle = "Invitado · guardado en este dispositivo",
        edit = "Editar",
        active = "Activos",
        notes = "Notas",
        runs = "Ejecuciones",
        overviewTab = "Resumen",
        runHistoryTab = "Historial",
        preferencesHeader = "PREFERENCIAS",
        languageLabel = "Idioma",
        themeLabel = "Tema",
        accountHeader = "CUENTA",
        changeAccount = "Cambiar cuenta",
        helpAndAbout = "Ayuda y acerca de",
        logOut = "Cerrar sesión",
        deleteAccount = "Eliminar cuenta",
        filterAll = "Todo",
        filterLive = "En vivo",
        filterDryRun = "Prueba",
        clear = "Limpiar",
        noRunsTitle = "Aún no hay ejecuciones",
        noRunsEmptyHint = "Ejecuta un Spark o prueba Dry-Run en el Editor para registrar trazas sin conexión.",
        noRunsFilteredHint = "No hay ejecuciones para este filtro.",
        logoutConfirmTitle = "¿Cerrar sesión en ifx?",
        logoutConfirmBody = "Puedes volver a iniciar sesión en cualquier momento. Los Sparks de tu cuenta seguirán seguros.",
        deleteConfirmTitle = "¿Eliminar tu cuenta?",
        deleteConfirmBody = "Esto elimina permanentemente tus Sparks, notas e historial. No se puede deshacer.",
        typeDeleteLabel = "ESCRIBE DELETE PARA CONFIRMAR",
        cancel = "Cancelar",
        replayQuickTour = "Repetir recorrido rápido",
        homeLayout = "Diseño de inicio",
        emptyStateShort = "Vacío",
        restoreDefaultSparks = "Restaurar Sparks predeterminados",
        aboutTaglineDesc = "Crea flujos personales en lenguaje natural, revísalos visualmente en el Editor, pruébalos con Dry-Run y ejecútalos sin conexión.",
        welcomeToIfx = "Bienvenido\na ifx",
        welcomeBackHero = "Bienvenido\nde nuevo",
        chooseHowToStart = "ELIGE CÓMO EMPEZAR",
        orUseAnotherWay = "O USA OTRA OPCIÓN",
        emailAndPassword = "Correo y contraseña",
        cloudBackupSub = "Copia en la nube de tus Sparks",
        signInWithPasswordSub = "Inicia sesión con tu contraseña",
        continueWithGoogle = "Continuar con Google",
        syncsGmailSub = "Sincroniza Gmail y Calendario",
        continueWithMicrosoft = "Continuar con Microsoft",
        syncsOutlookSub = "Sincroniza Outlook y Calendario",
        continueAsGuest = "Continuar como invitado",
        guestStaysSub = "Anónimo. Se guarda en este dispositivo",
        haveAccountPrefix = "¿Ya tienes cuenta? ",
        signIn = "Iniciar sesión",
        signingIn = "Iniciando sesión...",
        continueAsPrefix = "Continuar como",
        notYouPrefix = "¿No eres",
        useDifferentAccount = "Usar otra cuenta",
        loginWelcomeBack = "Bienvenido de nuevo",
        loginSubtitle = "Inicia sesión para retomar tus Sparks.",
        emailLabel = "Correo electrónico",
        passwordLabel = "Contraseña",
        confirmPasswordLabel = "Confirmar contraseña",
        enterPasswordPlaceholder = "Ingresa tu contraseña",
        forgotPasswordLink = "¿Olvidaste tu contraseña?",
        orContinueWith = "o continúa con",
        guestShort = "Invitado",
        newToIfxPrefix = "¿Nuevo en ifx? ",
        createAccountLink = "Crear cuenta",
        createYourAccountTitle = "Crea tu cuenta",
        continueButton = "Continuar",
        finishButton = "Finalizar",
        forgotSubtitle = "Ingresa tu correo y te enviaremos un enlace para restablecerla.",
        sendResetLink = "Enviar enlace",
        backToSignIn = "Volver a iniciar sesión",
        checkYourInbox = "Revisa tu correo",
        openEmailApp = "Abrir app de correo"
    )

    AppLanguage.FRENCH -> IfxLocalizedStrings(
        navHome = "Accueil",
        navBuilder = "Éditeur",
        navNotebook = "Carnet",
        navProfile = "Profil",
        hiGreeting = "Salut,",
        pickedForYourDay = "Sélectionné pour vous",
        tapSparkHint = "Appuyez sur un Spark pour l'activer ou le désactiver.",
        newSpark = "Nouveau Spark",
        catRecommended = "Recommandé",
        catRecommendedSub = "Choisis pour automatiser votre quotidien",
        catMostPopular = "Populaires",
        catMostPopularSub = "Sparks les plus utilisés sur ifx",
        catHealthy = "Santé",
        catHealthySub = "Pour le repos, les habitudes et la concentration",
        catProductivity = "Productivité",
        catProductivitySub = "Gardez échéances, briefings et réunions à jour",
        catFinance = "Finances",
        catFinanceSub = "Suivez reçus et factures automatiquement",
        catMySparks = "Mes Sparks",
        catMySparksSub = "Flux personnalisés créés par vous ou l'IA",
        catAll = "Tous",
        catAllSub = "Parcourir tous les Sparks officiels et perso",
        catFavorites = "Favoris",
        catFavoritesSub = "Vos Sparks favoris pour un accès rapide",
        stepWord = "ÉTAPE",
        stepsWord = "ÉTAPES",
        runsUpper = "EXÉCUTIONS",
        startAction = "Démarrer",
        createFirstSparkTitle = "Créez votre\npremier Spark",
        createFirstSparkSub = "Décrivez une routine simplement et Gemini la prépare.",
        orStartFromTemplate = "OU PARTIR D'UN MODÈLE",
        noCustomSparksYet = "Aucun Spark personnalisé",
        inboxTitle = "Réception",
        markAllRead = "Tout marquer lu",
        unreadLabel = "Non lus",
        clearAll = "Tout effacer",
        noActivityYet = "Aucune activité",
        notebookTitle = "Carnet",
        notebookSubtitle = "Notes locales enregistrées hors ligne par vos Sparks ou par vous.",
        offlineBadge = "HORS LIGNE",
        addNoteShort = "+ Note",
        searchNotesPlaceholder = "Rechercher notes, tags ou Sparks...",
        nbFilterAutoSaved = "Auto",
        nbFilterManual = "Manuel",
        nbFilterPinned = "Épinglées",
        manualBadge = "MANUEL",
        autoBadge = "AUTO",
        pinAction = "Épingler",
        pinnedState = "Épinglée",
        noMatchingNotes = "Aucune note correspondante",
        noNotesYet = "Aucune note pour l'instant",
        resetFilter = "Réinitialiser",
        createNoteButton = "+ Créer une note",
        editNoteTitle = "Modifier la note",
        newNoteTitle = "Nouvelle note hors ligne",
        noteTitleLabel = "Titre",
        noteDetailsLabel = "Détails de la note",
        noteTagsLabel = "Tags",
        pinToTopLabel = "Épingler en haut",
        deleteShort = "Supprimer",
        saveOfflineButton = "Enregistrer hors ligne",
        justNow = "À l'instant",
        yesterday = "Hier",
        profileTitle = "Profil",
        guestStoredSubtitle = "Invité · stocké sur cet appareil",
        edit = "Modifier",
        active = "Actifs",
        notes = "Notes",
        runs = "Exécutions",
        overviewTab = "Aperçu",
        runHistoryTab = "Historique",
        preferencesHeader = "PRÉFÉRENCES",
        languageLabel = "Langue",
        themeLabel = "Thème",
        accountHeader = "COMPTE",
        changeAccount = "Changer de compte",
        helpAndAbout = "Aide et à propos",
        logOut = "Se déconnecter",
        deleteAccount = "Supprimer le compte",
        filterAll = "Tout",
        filterLive = "Direct",
        filterDryRun = "Simulation",
        clear = "Effacer",
        noRunsTitle = "Aucune exécution enregistrée",
        noRunsEmptyHint = "Lancez un Spark ou un Dry-Run dans l'Éditeur — chaque trace est enregistrée hors ligne.",
        noRunsFilteredHint = "Aucune exécution pour ce filtre.",
        logoutConfirmTitle = "Se déconnecter d'ifx ?",
        logoutConfirmBody = "Vous pouvez vous reconnecter à tout moment. Les Sparks enregistrés sur votre compte restent en sécurité.",
        deleteConfirmTitle = "Supprimer votre compte ?",
        deleteConfirmBody = "Cela supprime définitivement vos Sparks, notes et historique. Cette action est irréversible.",
        typeDeleteLabel = "TAPEZ DELETE POUR CONFIRMER",
        cancel = "Annuler",
        replayQuickTour = "Rejouer la visite guidée",
        homeLayout = "Disposition d'accueil",
        emptyStateShort = "Vide",
        restoreDefaultSparks = "Restaurer les Sparks par défaut",
        aboutTaglineDesc = "Créez des automatisations en langage naturel, inspectez-les dans l'Éditeur, testez avec Dry-Run et exécutez-les hors ligne.",
        welcomeToIfx = "Bienvenue\nsur ifx",
        welcomeBackHero = "Bon\nretour",
        chooseHowToStart = "CHOISISSEZ COMMENT DÉMARRER",
        orUseAnotherWay = "OU UTILISEZ UNE AUTRE MÉTHODE",
        emailAndPassword = "E-mail et mot de passe",
        cloudBackupSub = "Sauvegarde cloud de vos Sparks",
        signInWithPasswordSub = "Connectez-vous avec votre mot de passe",
        continueWithGoogle = "Continuer avec Google",
        syncsGmailSub = "Synchronise Gmail et Agenda",
        continueWithMicrosoft = "Continuer avec Microsoft",
        syncsOutlookSub = "Synchronise Outlook et Agenda",
        continueAsGuest = "Continuer en invité",
        guestStaysSub = "Anonyme. Reste sur cet appareil",
        haveAccountPrefix = "Déjà un compte ? ",
        signIn = "Se connecter",
        signingIn = "Connexion...",
        continueAsPrefix = "Continuer en tant que",
        notYouPrefix = "Pas",
        useDifferentAccount = "Utiliser un autre compte",
        loginWelcomeBack = "Bon retour",
        loginSubtitle = "Connectez-vous pour retrouver vos Sparks.",
        emailLabel = "E-mail",
        passwordLabel = "Mot de passe",
        confirmPasswordLabel = "Confirmer le mot de passe",
        enterPasswordPlaceholder = "Entrez votre mot de passe",
        forgotPasswordLink = "Mot de passe oublié ?",
        orContinueWith = "ou continuer avec",
        guestShort = "Invité",
        newToIfxPrefix = "Nouveau sur ifx ? ",
        createAccountLink = "Créer un compte",
        createYourAccountTitle = "Créez votre compte",
        continueButton = "Continuer",
        finishButton = "Terminer",
        forgotSubtitle = "Entrez votre e-mail pour recevoir un lien de réinitialisation.",
        sendResetLink = "Envoyer le lien",
        backToSignIn = "Retour à la connexion",
        checkYourInbox = "Vérifiez votre boîte mail",
        openEmailApp = "Ouvrir l'application mail"
    )

    AppLanguage.ITALIAN -> IfxLocalizedStrings(
        navHome = "Home",
        navBuilder = "Editor",
        navNotebook = "Taccuino",
        navProfile = "Profilo",
        hiGreeting = "Ciao,",
        pickedForYourDay = "Scelti per la tua giornata",
        tapSparkHint = "Tocca uno Spark per attivarlo o disattivarlo.",
        newSpark = "Nuovo Spark",
        catRecommended = "Consigliati",
        catRecommendedSub = "Scelti per automatizzare la tua giornata",
        catMostPopular = "Più Popolari",
        catMostPopularSub = "Gli Spark più usati su ifx",
        catHealthy = "Salute",
        catHealthySub = "Per riposo, abitudini e concentrazione",
        catProductivity = "Produttività",
        catProductivitySub = "Scadenze, briefing e riunioni sotto controllo",
        catFinance = "Finanza",
        catFinanceSub = "Registra ricevute e scadenze in automatico",
        catMySparks = "I miei Spark",
        catMySparksSub = "Flussi creati da te o con l'IA",
        catAll = "Tutti",
        catAllSub = "Sfoglia tutti gli Spark ufficiali e personali",
        catFavorites = "Preferiti",
        catFavoritesSub = "I tuoi Spark preferiti per un accesso rapido",
        stepWord = "PASSO",
        stepsWord = "PASSI",
        runsUpper = "ESECUZIONI",
        startAction = "Avvia",
        createFirstSparkTitle = "Crea il tuo\nprimo Spark",
        createFirstSparkSub = "Descrivi una routine con parole semplici.",
        orStartFromTemplate = "OPPURE INIZIA DA UN MODELLO",
        noCustomSparksYet = "Nessuno Spark personalizzato",
        inboxTitle = "Posta",
        markAllRead = "Segna tutti letti",
        unreadLabel = "Non letti",
        clearAll = "Cancella tutto",
        noActivityYet = "Nessuna attività",
        notebookTitle = "Taccuino",
        notebookSubtitle = "Note intelligenti salvate localmente anche offline.",
        offlineBadge = "OFFLINE",
        addNoteShort = "+ Nota",
        searchNotesPlaceholder = "Cerca note, tag o Spark...",
        nbFilterAutoSaved = "Auto-salvate",
        nbFilterManual = "Manuali",
        nbFilterPinned = "Fissate",
        manualBadge = "MANUALE",
        autoBadge = "AUTO",
        pinAction = "Fissa",
        pinnedState = "Fissata",
        noMatchingNotes = "Nessuna nota trovata",
        noNotesYet = "Ancora nessuna nota",
        resetFilter = "Reimposta filtro",
        createNoteButton = "+ Crea Nota",
        editNoteTitle = "Modifica Nota",
        newNoteTitle = "Nuova Nota Offline",
        noteTitleLabel = "Titolo",
        noteDetailsLabel = "Dettagli nota",
        noteTagsLabel = "Tag",
        pinToTopLabel = "Fissa in cima",
        deleteShort = "Elimina",
        saveOfflineButton = "Salva offline",
        justNow = "Ora",
        yesterday = "Ieri",
        profileTitle = "Profilo",
        guestStoredSubtitle = "Ospite · salvato su questo dispositivo",
        edit = "Modifica",
        active = "Attivi",
        notes = "Note",
        runs = "Esecuzioni",
        overviewTab = "Panoramica",
        runHistoryTab = "Cronologia",
        preferencesHeader = "PREFERENZE",
        languageLabel = "Lingua",
        themeLabel = "Tema",
        accountHeader = "ACCOUNT",
        changeAccount = "Cambia account",
        helpAndAbout = "Aiuto e info",
        logOut = "Esci",
        deleteAccount = "Elimina account",
        filterAll = "Tutti",
        filterLive = "Live",
        filterDryRun = "Test",
        clear = "Cancella",
        noRunsTitle = "Nessuna esecuzione registrata",
        noRunsEmptyHint = "Esegui uno Spark o prova Dry-Run nell'Editor — ogni traccia viene salvata offline.",
        noRunsFilteredHint = "Nessuna esecuzione per questo filtro.",
        logoutConfirmTitle = "Uscire da ifx?",
        logoutConfirmBody = "Puoi accedere di nuovo in qualsiasi momento. Gli Spark salvati sul tuo account restano al sicuro.",
        deleteConfirmTitle = "Eliminare il tuo account?",
        deleteConfirmBody = "Rimuove definitivamente i tuoi Spark, le note e la cronologia. L'azione è irreversibile.",
        typeDeleteLabel = "SCRIVI DELETE PER CONFERMARE",
        cancel = "Annulla",
        replayQuickTour = "Ripeti tour rapido",
        homeLayout = "Layout Home",
        emptyStateShort = "Vuoto",
        restoreDefaultSparks = "Ripristina Spark predefiniti",
        aboutTaglineDesc = "Crea automazioni personali in linguaggio semplice, modificale nell'Editor visivo e avviale offline in sicurezza.",
        welcomeToIfx = "Benvenuto\nin ifx",
        welcomeBackHero = "Bentornato",
        chooseHowToStart = "SCEGLI COME INIZIARE",
        orUseAnotherWay = "OPPURE USA UN ALTRO MODO",
        emailAndPassword = "Email e password",
        cloudBackupSub = "Backup cloud dei tuoi Spark",
        signInWithPasswordSub = "Accedi con la tua password",
        continueWithGoogle = "Continua con Google",
        syncsGmailSub = "Sincronizza Gmail e Calendario",
        continueWithMicrosoft = "Continua con Microsoft",
        syncsOutlookSub = "Sincronizza Outlook e Calendario",
        continueAsGuest = "Continua come ospite",
        guestStaysSub = "Anonimo. Resta su questo dispositivo",
        haveAccountPrefix = "Hai già un account? ",
        signIn = "Accedi",
        signingIn = "Accesso...",
        continueAsPrefix = "Continua come",
        notYouPrefix = "Non sei",
        useDifferentAccount = "Usa un altro account",
        loginWelcomeBack = "Bentornato",
        loginSubtitle = "Accedi per riprendere i tuoi Spark.",
        emailLabel = "Email",
        passwordLabel = "Password",
        confirmPasswordLabel = "Conferma password",
        enterPasswordPlaceholder = "Inserisci la password",
        forgotPasswordLink = "Password dimenticata?",
        orContinueWith = "oppure continua con",
        guestShort = "Ospite",
        newToIfxPrefix = "Nuovo su ifx? ",
        createAccountLink = "Crea account",
        createYourAccountTitle = "Crea il tuo account",
        continueButton = "Continua",
        finishButton = "Fine",
        forgotSubtitle = "Inserisci la tua email per ricevere il link di ripristino.",
        sendResetLink = "Invia link",
        backToSignIn = "Torna al login",
        checkYourInbox = "Controlla la posta",
        openEmailApp = "Apri app email"
    )

    AppLanguage.PORTUGUESE -> IfxLocalizedStrings(
        navHome = "Início",
        navBuilder = "Editor",
        navNotebook = "Caderno",
        navProfile = "Perfil",
        hiGreeting = "Olá,",
        pickedForYourDay = "Escolhidos para o seu dia",
        tapSparkHint = "Toque em um Spark para ativar ou desativar.",
        newSpark = "Novo Spark",
        catRecommended = "Recomendados",
        catRecommendedSub = "Escolhidos para automatizar seu dia a dia",
        catMostPopular = "Mais Populares",
        catMostPopularSub = "Sparks mais conectados no ifx",
        catHealthy = "Saúde",
        catHealthySub = "Para melhor descanso, hábitos e foco",
        catProductivity = "Produtividade",
        catProductivitySub = "Prazos, resumos e reuniões sempre em dia",
        catFinance = "Finanças",
        catFinanceSub = "Registre recibos e contas automaticamente",
        catMySparks = "Meus Sparks",
        catMySparksSub = "Fluxos criados por você ou por IA",
        catAll = "Todos",
        catAllSub = "Veja todos os Sparks oficiais e próprios",
        catFavorites = "Favoritos",
        catFavoritesSub = "Seus Sparks favoritos para acesso rápido",
        stepWord = "PASSO",
        stepsWord = "PASSOS",
        runsUpper = "EXECUÇÕES",
        startAction = "Iniciar",
        createFirstSparkTitle = "Crie seu\nprimeiro Spark",
        createFirstSparkSub = "Diga uma rotina com suas palavras e o Gemini cria.",
        orStartFromTemplate = "OU COMECE POR UM MODELO",
        noCustomSparksYet = "Nenhum Spark personalizado",
        inboxTitle = "Entrada",
        markAllRead = "Marcar tudo lido",
        unreadLabel = "Não lidos",
        clearAll = "Limpar tudo",
        noActivityYet = "Nenhuma atividade",
        notebookTitle = "Caderno",
        notebookSubtitle = "Notas locais salvas offline pelos seus Sparks ou por você.",
        offlineBadge = "OFFLINE",
        addNoteShort = "+ Nota",
        searchNotesPlaceholder = "Buscar notas, tags ou Sparks...",
        nbFilterAutoSaved = "Auto-salvas",
        nbFilterManual = "Manuais",
        nbFilterPinned = "Fixadas",
        manualBadge = "MANUAL",
        autoBadge = "AUTO",
        pinAction = "Fixar",
        pinnedState = "Fixada",
        noMatchingNotes = "Nenhuma nota correspondente",
        noNotesYet = "Nenhuma nota por aqui ainda",
        resetFilter = "Limpar filtro",
        createNoteButton = "+ Criar Nota",
        editNoteTitle = "Editar Nota",
        newNoteTitle = "Nova Nota Offline",
        noteTitleLabel = "Título",
        noteDetailsLabel = "Detalhes da nota",
        noteTagsLabel = "Tags",
        pinToTopLabel = "Fixar no topo",
        deleteShort = "Excluir",
        saveOfflineButton = "Salvar offline",
        justNow = "Agora",
        yesterday = "Ontem",
        profileTitle = "Perfil",
        guestStoredSubtitle = "Convidado · salvo neste dispositivo",
        edit = "Editar",
        active = "Ativos",
        notes = "Notas",
        runs = "Execuções",
        overviewTab = "Visão geral",
        runHistoryTab = "Histórico",
        preferencesHeader = "PREFERÊNCIAS",
        languageLabel = "Idioma",
        themeLabel = "Tema",
        accountHeader = "CONTA",
        changeAccount = "Trocar conta",
        helpAndAbout = "Ajuda e sobre",
        logOut = "Sair",
        deleteAccount = "Excluir conta",
        filterAll = "Todos",
        filterLive = "Ao vivo",
        filterDryRun = "Teste",
        clear = "Limpar",
        noRunsTitle = "Nenhuma execução registrada",
        noRunsEmptyHint = "Execute um Spark ou teste com Dry-Run no Editor — tudo fica salvo offline.",
        noRunsFilteredHint = "Nenhuma execução para este filtro.",
        logoutConfirmTitle = "Sair do ifx?",
        logoutConfirmBody = "Você pode entrar novamente a qualquer momento. Os Sparks salvos na sua conta ficam protegidos.",
        deleteConfirmTitle = "Excluir sua conta?",
        deleteConfirmBody = "Isso remove permanentemente seus Sparks, notas e histórico. Esta ação não pode ser desfeita.",
        typeDeleteLabel = "DIGITE DELETE PARA CONFIRMAR",
        cancel = "Cancelar",
        replayQuickTour = "Repetir tour rápido",
        homeLayout = "Layout inicial",
        emptyStateShort = "Vazio",
        restoreDefaultSparks = "Restaurar Sparks padrão",
        aboutTaglineDesc = "Crie fluxos pessoais em linguagem natural, inspecione no Editor visual, valide com Dry-Run e execute offline.",
        welcomeToIfx = "Bem-vindo\nao ifx",
        welcomeBackHero = "Bem-vindo\nde volta",
        chooseHowToStart = "ESCOLHA COMO COMEÇAR",
        orUseAnotherWay = "OU USE OUTRA FORMA",
        emailAndPassword = "E-mail e senha",
        cloudBackupSub = "Backup na nuvem dos seus Sparks",
        signInWithPasswordSub = "Entre com sua senha",
        continueWithGoogle = "Continuar com Google",
        syncsGmailSub = "Sincroniza Gmail e Agenda",
        continueWithMicrosoft = "Continuar com Microsoft",
        syncsOutlookSub = "Sincroniza Outlook e Agenda",
        continueAsGuest = "Continuar como convidado",
        guestStaysSub = "Anônimo. Fica neste dispositivo",
        haveAccountPrefix = "Já tem conta? ",
        signIn = "Entrar",
        signingIn = "Entrando...",
        continueAsPrefix = "Continuar como",
        notYouPrefix = "Não é",
        useDifferentAccount = "Usar outra conta",
        loginWelcomeBack = "Bem-vindo de volta",
        loginSubtitle = "Entre para continuar de onde seus Sparks pararam.",
        emailLabel = "E-mail",
        passwordLabel = "Senha",
        confirmPasswordLabel = "Confirmar senha",
        enterPasswordPlaceholder = "Digite sua senha",
        forgotPasswordLink = "Esqueceu a senha?",
        orContinueWith = "ou continue com",
        guestShort = "Convidado",
        newToIfxPrefix = "Novo no ifx? ",
        createAccountLink = "Criar conta",
        createYourAccountTitle = "Crie sua conta",
        continueButton = "Continuar",
        finishButton = "Concluir",
        forgotSubtitle = "Digite seu e-mail e enviaremos um link de redefinição.",
        sendResetLink = "Enviar link",
        backToSignIn = "Voltar ao login",
        checkYourInbox = "Verifique seu e-mail",
        openEmailApp = "Abrir app de e-mail"
    )

    AppLanguage.RUSSIAN -> IfxLocalizedStrings(
        navHome = "Главная",
        navBuilder = "Конструктор",
        navNotebook = "Заметки",
        navProfile = "Профиль",
        hiGreeting = "Привет,",
        pickedForYourDay = "Подобрано на сегодня",
        tapSparkHint = "Нажмите на Spark, чтобы включить или выключить.",
        newSpark = "Новый Spark",
        catRecommended = "Рекомендуемые",
        catRecommendedSub = "Подобраны для ежедневной автоматизации",
        catMostPopular = "Популярные",
        catMostPopularSub = "Самые популярные Spark в ifx",
        catHealthy = "Здоровье",
        catHealthySub = "Для отдыха, привычек и концентрации",
        catProductivity = "Продуктивность",
        catProductivitySub = "Дедлайны, сводки и встречи под контролем",
        catFinance = "Финансы",
        catFinanceSub = "Учет чеков и счетов автоматически",
        catMySparks = "Мои Spark",
        catMySparksSub = "Сценарии, созданные вами или ИИ",
        catAll = "Все",
        catAllSub = "Все официальные и личные Spark",
        catFavorites = "Избранное",
        catFavoritesSub = "Ваши избранные Spark для быстрого доступа",
        stepWord = "ШАГ",
        stepsWord = "ШАГОВ",
        runsUpper = "ЗАПУСКИ",
        startAction = "Старт",
        createFirstSparkTitle = "Создайте свой\nпервый Spark",
        createFirstSparkSub = "Опишите рутину простыми словами, и Gemini соберет ее.",
        orStartFromTemplate = "ИЛИ НАЧНИТЕ С ШАБЛОНА",
        noCustomSparksYet = "Пока нет своих Spark",
        inboxTitle = "Входящие",
        markAllRead = "Прочитать все",
        unreadLabel = "Непрочитанные",
        clearAll = "Очистить все",
        noActivityYet = "Пока нет активности",
        notebookTitle = "Блокнот",
        notebookSubtitle = "Локальные офлайн-заметки от ваших Spark и созданные вручную.",
        offlineBadge = "ОФЛАЙН",
        addNoteShort = "+ Заметка",
        searchNotesPlaceholder = "Поиск заметок, тегов или Spark...",
        nbFilterAutoSaved = "Авто",
        nbFilterManual = "Вручную",
        nbFilterPinned = "Закрепленные",
        manualBadge = "ВРУЧНУЮ",
        autoBadge = "АВТО",
        pinAction = "Закрепить",
        pinnedState = "Закреплено",
        noMatchingNotes = "Совпадений не найдено",
        noNotesYet = "Заметок пока нет",
        resetFilter = "Сбросить фильтр",
        createNoteButton = "+ Создать заметку",
        editNoteTitle = "Изменить заметку",
        newNoteTitle = "Новая офлайн-заметка",
        noteTitleLabel = "Заголовок",
        noteDetailsLabel = "Текст заметки",
        noteTagsLabel = "Теги",
        pinToTopLabel = "Закрепить наверху",
        deleteShort = "Удалить",
        saveOfflineButton = "Сохранить офлайн",
        justNow = "Только что",
        yesterday = "Вчера",
        profileTitle = "Профиль",
        guestStoredSubtitle = "Гость · хранится на устройстве",
        edit = "Изменить",
        active = "Активно",
        notes = "Заметки",
        runs = "Запуски",
        overviewTab = "Обзор",
        runHistoryTab = "История",
        preferencesHeader = "НАСТРОЙКИ",
        languageLabel = "Язык",
        themeLabel = "Тема",
        accountHeader = "АККАУНТ",
        changeAccount = "Сменить аккаунт",
        helpAndAbout = "Справка и о приложении",
        logOut = "Выйти",
        deleteAccount = "Удалить аккаунт",
        filterAll = "Все",
        filterLive = "Запуски",
        filterDryRun = "Тест",
        clear = "Очистить",
        noRunsTitle = "Запусков пока нет",
        noRunsEmptyHint = "Запустите Spark или проверьте через Dry-Run — все шаги сохраняются офлайн.",
        noRunsFilteredHint = "Нет записей для выбранного фильтра.",
        logoutConfirmTitle = "Выйти из ifx?",
        logoutConfirmBody = "Вы сможете войти снова в любое время. Сохраненные в аккаунте Spark останутся в безопасности.",
        deleteConfirmTitle = "Удалить ваш аккаунт?",
        deleteConfirmBody = "Это навсегда удалит ваши Spark, заметки и историю запусков. Действие нельзя отменить.",
        typeDeleteLabel = "ВВЕДИТЕ DELETE ДЛЯ ПОДТВЕРЖДЕНИЯ",
        cancel = "Отмена",
        replayQuickTour = "Повторить быстрый тур",
        homeLayout = "Вид главной",
        emptyStateShort = "Пусто",
        restoreDefaultSparks = "Сбросить Spark по умолчанию",
        aboutTaglineDesc = "Создавайте личные сценарии обычными словами, проверяйте шаги в визуальном конструкторе и запускайте их офлайн.",
        welcomeToIfx = "Добро пожаловать\nв ifx",
        welcomeBackHero = "С возвращением",
        chooseHowToStart = "ВЫБЕРИТЕ СПОСОБ ВХОДА",
        orUseAnotherWay = "ИЛИ ДРУГОЙ СПОСОБ",
        emailAndPassword = "Email и пароль",
        cloudBackupSub = "Облачное хранение ваших Spark",
        signInWithPasswordSub = "Войти с помощью пароля",
        continueWithGoogle = "Продолжить с Google",
        syncsGmailSub = "Синхронизация Gmail и Календаря",
        continueWithMicrosoft = "Продолжить с Microsoft",
        syncsOutlookSub = "Синхронизация Outlook и Календаря",
        continueAsGuest = "Продолжить как гость",
        guestStaysSub = "Анонимно. Только на этом устройстве",
        haveAccountPrefix = "Уже есть аккаунт? ",
        signIn = "Войти",
        signingIn = "Вход...",
        continueAsPrefix = "Продолжить как",
        notYouPrefix = "Не",
        useDifferentAccount = "Другой аккаунт",
        loginWelcomeBack = "С возвращением",
        loginSubtitle = "Войдите, чтобы продолжить работу со своими Spark.",
        emailLabel = "Email",
        passwordLabel = "Пароль",
        confirmPasswordLabel = "Подтвердите пароль",
        enterPasswordPlaceholder = "Введите пароль",
        forgotPasswordLink = "Забыли пароль?",
        orContinueWith = "или продолжить через",
        guestShort = "Гость",
        newToIfxPrefix = "Впервые в ifx? ",
        createAccountLink = "Создать аккаунт",
        createYourAccountTitle = "Создайте аккаунт",
        continueButton = "Далее",
        finishButton = "Готово",
        forgotSubtitle = "Введите email, и мы отправим ссылку для сброса пароля.",
        sendResetLink = "Отправить ссылку",
        backToSignIn = "Назад ко входу",
        checkYourInbox = "Проверьте почту",
        openEmailApp = "Открыть почту"
    )

    AppLanguage.JAPANESE -> IfxLocalizedStrings(
        navHome = "ホーム",
        navBuilder = "ビルダー",
        navNotebook = "ノート",
        navProfile = "プロフィール",
        hiGreeting = "こんにちは、",
        pickedForYourDay = "今日のおすすめ",
        tapSparkHint = "タップしてSparkのオン・オフを切り替えます。",
        newSpark = "新規 Spark",
        catRecommended = "おすすめ",
        catRecommendedSub = "毎日のルーティン自動化に最適",
        catMostPopular = "人気",
        catMostPopularSub = "IFXで最も使われているSpark",
        catHealthy = "健康",
        catHealthySub = "睡眠・習慣・集中のサポート",
        catProductivity = "生産性",
        catProductivitySub = "締切・ブリーフィング・会議を管理",
        catFinance = "家計・金融",
        catFinanceSub = "領収書や支払期限を自動で記録",
        catMySparks = "マイSpark",
        catMySparksSub = "自分やAIが作成したカスタムフロー",
        catAll = "すべて",
        catAllSub = "すべての公式・カスタムSpark",
        catFavorites = "お気に入り",
        catFavoritesSub = "よく使うSparkにすぐアクセス",
        stepWord = "ステップ",
        stepsWord = "ステップ",
        runsUpper = "実行回数",
        startAction = "開始",
        createFirstSparkTitle = "最初のSparkを\n作成しよう",
        createFirstSparkSub = "普段の言葉で伝えるだけでGeminiがフローを作成します。",
        orStartFromTemplate = "またはテンプレートから開始",
        noCustomSparksYet = "カスタムSparkはまだありません",
        inboxTitle = "受信トレイ",
        markAllRead = "すべて既読にする",
        unreadLabel = "未読",
        clearAll = "すべて消去",
        noActivityYet = "アクティビティはまだありません",
        notebookTitle = "ノートブック",
        notebookSubtitle = "オフラインで端末に保存されるスマートノート。",
        offlineBadge = "オフライン",
        addNoteShort = "+ ノート",
        searchNotesPlaceholder = "ノート、タグ、Sparkを検索...",
        nbFilterAutoSaved = "自動保存",
        nbFilterManual = "手動",
        nbFilterPinned = "ピン留め",
        manualBadge = "手動",
        autoBadge = "自動",
        pinAction = "固定",
        pinnedState = "固定中",
        noMatchingNotes = "一致するノートがありません",
        noNotesYet = "まだノートがありません",
        resetFilter = "フィルターをリセット",
        createNoteButton = "+ ノートを作成",
        editNoteTitle = "ノートを編集",
        newNoteTitle = "新規オフラインノート",
        noteTitleLabel = "タイトル",
        noteDetailsLabel = "ノートの内容",
        noteTagsLabel = "タグ",
        pinToTopLabel = "先頭に固定",
        deleteShort = "削除",
        saveOfflineButton = "オフライン保存",
        justNow = "たった今",
        yesterday = "昨日",
        profileTitle = "プロフィール",
        guestStoredSubtitle = "ゲスト · この端末に保存",
        edit = "編集",
        active = "有効",
        notes = "ノート",
        runs = "実行数",
        overviewTab = "概要",
        runHistoryTab = "実行履歴",
        preferencesHeader = "設定",
        languageLabel = "言語",
        themeLabel = "テーマ",
        accountHeader = "アカウント",
        changeAccount = "アカウントを切り替え",
        helpAndAbout = "ヘルプと情報",
        logOut = "ログアウト",
        deleteAccount = "アカウントを削除",
        filterAll = "すべて",
        filterLive = "本番",
        filterDryRun = "テスト",
        clear = "クリア",
        noRunsTitle = "実行履歴はまだありません",
        noRunsEmptyHint = "Sparkの実行やビルダーでのDry-Run結果がオフラインで記録されます。",
        noRunsFilteredHint = "このフィルターに一致する履歴はありません。",
        logoutConfirmTitle = "ifxからログアウトしますか？",
        logoutConfirmBody = "いつでも再ログインできます。アカウントに保存されたSparkは安全に保たれます。",
        deleteConfirmTitle = "アカウントを削除しますか？",
        deleteConfirmBody = "Spark、ノート、実行履歴が完全に削除されます。この操作は取り消せません。",
        typeDeleteLabel = "確認のため DELETE と入力してください",
        cancel = "キャンセル",
        replayQuickTour = "クイックツアーを再開",
        homeLayout = "ホーム表示",
        emptyStateShort = "空表示",
        restoreDefaultSparks = "初期Sparkを復元",
        aboutTaglineDesc = "自然な言葉でワークフローを作成し、ビジュアルビルダーで確認・テストしてオフラインでも確実に自動実行します。",
        welcomeToIfx = "ifxへ\nようこそ",
        welcomeBackHero = "おかえりなさい",
        chooseHowToStart = "開始方法を選択",
        orUseAnotherWay = "または別の方法で続行",
        emailAndPassword = "メールとパスワード",
        cloudBackupSub = "Sparkをクラウドにバックアップ",
        signInWithPasswordSub = "パスワードでサインイン",
        continueWithGoogle = "Googleで続行",
        syncsGmailSub = "Gmailとカレンダーを同期",
        continueWithMicrosoft = "Microsoftで続行",
        syncsOutlookSub = "Outlookとカレンダーを同期",
        continueAsGuest = "ゲストとして続行",
        guestStaysSub = "匿名 · この端末のみに保存",
        haveAccountPrefix = "アカウントをお持ちですか？ ",
        signIn = "サインイン",
        signingIn = "サインイン中...",
        continueAsPrefix = "続行:",
        notYouPrefix = "別のアカウントですか？",
        useDifferentAccount = "別のアカウントを使用",
        loginWelcomeBack = "おかえりなさい",
        loginSubtitle = "サインインしてSparkを再開しましょう。",
        emailLabel = "メールアドレス",
        passwordLabel = "パスワード",
        confirmPasswordLabel = "パスワード（確認）",
        enterPasswordPlaceholder = "パスワードを入力",
        forgotPasswordLink = "パスワードをお忘れですか？",
        orContinueWith = "または次で続行",
        guestShort = "ゲスト",
        newToIfxPrefix = "ifxは初めてですか？ ",
        createAccountLink = "アカウント作成",
        createYourAccountTitle = "アカウントを作成",
        continueButton = "次へ",
        finishButton = "完了",
        forgotSubtitle = "メールアドレスを入力するとリセットリンクを送信します。",
        sendResetLink = "リセットリンクを送信",
        backToSignIn = "サインインに戻る",
        checkYourInbox = "受信トレイを確認",
        openEmailApp = "メールアプリを開く"
    )
}
