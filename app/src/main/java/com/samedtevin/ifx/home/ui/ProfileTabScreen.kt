package com.samedtevin.ifx.home.ui

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samedtevin.ifx.R
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.AppThemeMode
import com.samedtevin.ifx.data.local.RunExecutionMode
import com.samedtevin.ifx.data.local.RunExecutionStatus
import com.samedtevin.ifx.data.local.RunHistoryEntry
import com.samedtevin.ifx.data.local.formatDurationShort
import com.samedtevin.ifx.data.local.formatRelativeTime
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class ProfileSubTab {
    OVERVIEW,
    RUN_HISTORY
}

private enum class RunHistoryFilter(val labelEn: String, val labelTr: String) {
    ALL("All", "Tümü"),
    LIVE("Live", "Canlı"),
    DRY_RUN("Dry-Run", "Test")
}

private enum class ProfileRowIconKind {
    GLOBE,
    PALETTE,
    SWAP_ACCOUNT,
    HELP_CIRCLE,
    LOGOUT_EXIT,
    TRASH_DELETE
}

/**
 * Editorial IFX Profile Tab matching the high-contrast IFX design language:
 * - Signature Electric Lime "Profile" capsule headline.
 * - Deep charcoal identity card (#0F1110) with lime-ring monogram/photo, Edit pill, and live
 *   Electric Lime metrics (`Active`, `Notes`, `Runs`).
 * - Sleek sub-tab switcher (`Overview` | `Run History`) keeping Preferences & Account ultra-clean
 *   while giving full access to SQLite execution traces.
 * - Preferences (`Language`, `Theme` [Light | Dark | Auto]) and Account (`Change account`,
 *   `Help & about`, `Log out`, `Delete account`).
 */
@Composable
fun ProfileTabSection(
    displayName: String,
    email: String,
    provider: String,
    initials: String,
    photoUri: String?,
    studioAvatarIndex: Int,
    isEmptyState: Boolean,
    isGuest: Boolean,
    isDarkTheme: Boolean,
    themeMode: AppThemeMode,
    appLanguage: AppLanguage,
    isGmailConnected: Boolean = false,
    onConnectGmailClick: () -> Unit = {},
    onOpenConnectedApps: () -> Unit = {},
    sparks: List<SparkRoutineItem>,
    notesCount: Int,
    runHistory: List<RunHistoryEntry>,
    onThemeModeSelected: (AppThemeMode) -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    onEditProfileClick: () -> Unit,
    onToggleEmptyState: (Boolean) -> Unit,
    onReplayAppTour: () -> Unit,
    onRestoreDefaults: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToNotebook: () -> Unit,
    onOpenSparkDetail: (SparkRoutineItem) -> Unit,
    onClearRunHistory: () -> Unit,
    onSwitchAccountClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteAccountConfirmed: () -> Unit,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = remember(appLanguage) { stringsForLanguage(appLanguage) }
    val activeSparksCount = remember(sparks) { sparks.count { it.enabled } }

    var activeSubTab by rememberSaveable { mutableStateOf(ProfileSubTab.OVERVIEW) }
    var historyFilter by rememberSaveable { mutableStateOf(RunHistoryFilter.ALL) }
    var inspectingRun by remember { mutableStateOf<RunHistoryEntry?>(null) }

    var showLanguageSheet by rememberSaveable { mutableStateOf(false) }
    var showHelpAboutSheet by rememberSaveable { mutableStateOf(false) }
    var showLogoutConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirmDialog by rememberSaveable { mutableStateOf(false) }

    // Adaptive surface & text tokens for Light vs Dark mode
    val cardSurface = if (isDarkTheme) Color(0xFF151816) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF262B27) else Color(0xFFDADED3)
    val rowDivider = if (isDarkTheme) Color(0xFF222723) else Color(0xFFECEFE6)
    val sectionHeaderColor = if (isDarkTheme) Color(0xFF9AA199) else Color(0xFF565C54)
    val primaryTextColor = if (isDarkTheme) Color.White else IfxBlack
    val secondaryTextColor = if (isDarkTheme) Color(0xFF9CA3AF) else Color(0xFF596057)
    val chevronColor = if (isDarkTheme) Color(0xFF8B938A) else Color(0xFF474D46)
    val segmentedTrackBg = if (isDarkTheme) Color(0xFF202521) else Color(0xFFEDEFE8)
    val dangerRed = if (isDarkTheme) Color(0xFFF87171) else Color(0xFFC53029)

    val filteredRuns = remember(runHistory, historyFilter) {
        when (historyFilter) {
            RunHistoryFilter.ALL -> runHistory
            RunHistoryFilter.LIVE -> runHistory.filter { it.mode != RunExecutionMode.DRY_RUN }
            RunHistoryFilter.DRY_RUN -> runHistory.filter { it.mode == RunExecutionMode.DRY_RUN }
        }
    }

    val identitySubtitle = remember(isGuest, provider, email, strings) {
        if (isGuest) {
            strings.guestStoredSubtitle
        } else {
            if (email.isNotBlank()) "$provider · $email" else provider
        }
    }

    val layoutDir = if (appLanguage == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Signature Electric Lime "Profile" Capsule Header
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(IfxLime)
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            Text(
                text = strings.profileTitle,
                fontFamily = Inter,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 34.sp,
                lineHeight = 38.sp,
                letterSpacing = (-1.2).sp,
                color = IfxBlack
            )
        }

        // 2. Dark Identity & Live Metrics Card (#0F1110)
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF0F1110),
            shadowElevation = if (isDarkTheme) 0.dp else 4.dp,
            border = if (isDarkTheme) BorderStroke(1.dp, Color(0xFF242924)) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileHeroAvatarCircle(
                        photoUri = photoUri,
                        studioAvatarIndex = studioAvatarIndex,
                        initials = initials,
                        onClick = onEditProfileClick
                    )

                    Spacer(modifier = Modifier.width(15.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName.ifBlank { "Alex" },
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            letterSpacing = (-0.5).sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = identitySubtitle,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Normal,
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp,
                            color = Color(0xFF9CA3AF),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        onClick = onEditProfileClick,
                        shape = CircleShape,
                        color = IfxLime
                    ) {
                        Text(
                            text = strings.edit,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = IfxBlack,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                HorizontalDivider(color = Color(0xFF252922))

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ProfileHeroMetricItem(
                        value = "$activeSparksCount",
                        label = strings.active,
                        onClick = onNavigateToHome,
                        modifier = Modifier.weight(1f)
                    )
                    ProfileHeroMetricItem(
                        value = "$notesCount",
                        label = strings.notes,
                        onClick = onNavigateToNotebook,
                        modifier = Modifier.weight(1f)
                    )
                    ProfileHeroMetricItem(
                        value = "${runHistory.size}",
                        label = strings.runs,
                        onClick = { activeSubTab = ProfileSubTab.RUN_HISTORY },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Sleek Profile Sub-Tab Capsule (`Overview` | `Run History`)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(segmentedTrackBg)
                .padding(4.dp)
        ) {
            val tabs = listOf(
                ProfileSubTab.OVERVIEW to strings.overviewTab,
                ProfileSubTab.RUN_HISTORY to "${strings.runHistoryTab} (${runHistory.size})"
            )
            tabs.forEach { (tab, title) ->
                val selected = activeSubTab == tab
                val pillBg by animateColorAsState(
                    targetValue = when {
                        selected && isDarkTheme -> IfxLime
                        selected -> IfxBlack
                        else -> Color.Transparent
                    },
                    animationSpec = tween(180),
                    label = "profileSubTabBg"
                )
                val pillFg = when {
                    selected && isDarkTheme -> IfxBlack
                    selected -> Color.White
                    else -> secondaryTextColor
                }

                Surface(
                    onClick = { activeSubTab = tab },
                    shape = CircleShape,
                    color = pillBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            fontFamily = Inter,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = pillFg
                        )
                    }
                }
            }
        }

        // 4. Sub-Tab Content (`Overview` matches uploaded screenshot; `Run History` shows SQLite execution traces)
        Crossfade(
            targetState = activeSubTab,
            animationSpec = tween(durationMillis = 200),
            label = "profileSubTabCrossfade"
        ) { subTab ->
            when (subTab) {
                ProfileSubTab.OVERVIEW -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        // PREFERENCES Section
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.preferencesHeader,
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp,
                                letterSpacing = 1.2.sp,
                                color = sectionHeaderColor,
                                modifier = Modifier.padding(start = 4.dp)
                            )

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = cardSurface,
                                border = BorderStroke(1.dp, cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Row 1: Language
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showLanguageSheet = true }
                                            .padding(horizontal = 18.dp, vertical = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(13.dp)
                                        ) {
                                            ProfileVectorIcon(
                                                kind = ProfileRowIconKind.GLOBE,
                                                tint = primaryTextColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = strings.languageLabel,
                                                fontFamily = Inter,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 15.5.sp,
                                                color = primaryTextColor
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = appLanguage.nativeName,
                                                fontFamily = Inter,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 15.sp,
                                                color = secondaryTextColor
                                            )
                                            ProfileChevronRight(tint = chevronColor)
                                        }
                                    }

                                    HorizontalDivider(color = rowDivider)

                                    // Row 2: Theme + [ Light | Dark | Auto ] Segmented Capsule
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(13.dp)
                                        ) {
                                            ProfileVectorIcon(
                                                kind = ProfileRowIconKind.PALETTE,
                                                tint = primaryTextColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = strings.themeLabel,
                                                fontFamily = Inter,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 15.5.sp,
                                                color = primaryTextColor
                                            )
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(CircleShape)
                                                .background(segmentedTrackBg)
                                                .padding(4.dp)
                                        ) {
                                            AppThemeMode.entries.forEach { mode ->
                                                val active = themeMode == mode
                                                val segBg by animateColorAsState(
                                                    targetValue = when {
                                                        active && isDarkTheme -> IfxLime
                                                        active -> IfxBlack
                                                        else -> Color.Transparent
                                                    },
                                                    animationSpec = tween(180),
                                                    label = "themeSegmentBg"
                                                )
                                                val segText = when {
                                                    active && isDarkTheme -> IfxBlack
                                                    active -> Color.White
                                                    else -> secondaryTextColor
                                                }

                                                Surface(
                                                    onClick = { onThemeModeSelected(mode) },
                                                    shape = CircleShape,
                                                    color = segBg,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Box(
                                                        modifier = Modifier.padding(vertical = 9.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = mode.labelFor(appLanguage),
                                                            fontFamily = Inter,
                                                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                            fontSize = 13.5.sp,
                                                            color = segText
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // CONNECTED APPS Section (Screen 1: Gmail Inbox + More triggers -> Manage >)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (appLanguage) {
                                        AppLanguage.TURKISH -> "BAĞLI UYGULAMALAR"
                                        AppLanguage.ARABIC -> "التطبيقات المتصلة"
                                        else -> "CONNECTED APPS"
                                    },
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 1.2.sp,
                                    color = sectionHeaderColor
                                )
                                Text(
                                    text = when (appLanguage) {
                                        AppLanguage.TURKISH -> "Yönet ›"
                                        AppLanguage.ARABIC -> "إدارة ‹"
                                        else -> "Manage ›"
                                    },
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = primaryTextColor,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onOpenConnectedApps)
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = if (isDarkTheme) Color(0xFF151917) else Color.White,
                                border = BorderStroke(1.2.dp, cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val cardFill = if (isDarkTheme) Color(0xFF151917) else Color.White
                                val softGreyCircle = if (isDarkTheme) Color(0xFF202622) else Color(0xFFEEF1E8)
                                val greyTint = if (isDarkTheme) Color(0xFFA8B0A6) else Color(0xFF4B5543)
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Row 1: Gmail Inbox
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(onClick = onConnectGmailClick)
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(IfxBlack),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            GmailMGlyph(tint = IfxLime, modifier = Modifier.size(20.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Gmail Inbox",
                                                fontFamily = Inter,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.sp,
                                                color = primaryTextColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = when (appLanguage) {
                                                    AppLanguage.TURKISH -> "E-posta Spark'ları için salt okunur erişim"
                                                    AppLanguage.ARABIC -> "وصول للقراءة فقط لأتمتة البريد"
                                                    else -> "Read-only access for Email Sparks"
                                                },
                                                fontFamily = Inter,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp,
                                                color = secondaryTextColor,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (isGmailConnected) IfxLime else softGreyCircle)
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = if (isGmailConnected) {
                                                    if (appLanguage == AppLanguage.TURKISH) "Bağlı ✓" else "Connected ✓"
                                                } else {
                                                    if (appLanguage == AppLanguage.TURKISH) "Bağla" else "Connect"
                                                },
                                                fontFamily = Inter,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp,
                                                color = if (isGmailConnected) IfxBlack else primaryTextColor,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = if (isDarkTheme) Color(0xFF282E2A) else Color(0xFFEAECEF))

                                    // Row 2: More triggers (3 overlapping grey circles: WhatsApp, Telegram, Instagram)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(onClick = onOpenConnectedApps)
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                                            listOf(
                                                ComingSoonIntegration.WHATSAPP,
                                                ComingSoonIntegration.TELEGRAM,
                                                ComingSoonIntegration.INSTAGRAM
                                            ).forEach { brand ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(softGreyCircle)
                                                        .border(1.5.dp, cardFill, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    ComingSoonBrandGlyph(
                                                        app = brand,
                                                        tint = greyTint,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (appLanguage == AppLanguage.TURKISH) "Daha fazla tetikleyici" else "More triggers",
                                                fontFamily = Inter,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.sp,
                                                color = primaryTextColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (appLanguage == AppLanguage.TURKISH) "Mesajlaşma, sağlık" else "Messaging, health",
                                                fontFamily = Inter,
                                                fontSize = 12.sp,
                                                color = secondaryTextColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        SoonLockPill(
                                            label = if (appLanguage == AppLanguage.TURKISH) "Yakında" else "Soon",
                                            bg = softGreyCircle,
                                            fg = secondaryTextColor
                                        )
                                    }
                                }
                            }
                        }

                        // ACCOUNT Section
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.accountHeader,
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp,
                                letterSpacing = 1.2.sp,
                                color = sectionHeaderColor,
                                modifier = Modifier.padding(start = 4.dp)
                            )

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = cardSurface,
                                border = BorderStroke(1.dp, cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Row 1: Change account
                                    ProfileActionRow(
                                        iconKind = ProfileRowIconKind.SWAP_ACCOUNT,
                                        label = strings.changeAccount,
                                        textColor = primaryTextColor,
                                        iconTint = primaryTextColor,
                                        showChevron = true,
                                        chevronColor = chevronColor,
                                        onClick = if (isGuest) onSignInClick else onSwitchAccountClick
                                    )

                                    HorizontalDivider(color = rowDivider)

                                    // Row 2: Help & about
                                    ProfileActionRow(
                                        iconKind = ProfileRowIconKind.HELP_CIRCLE,
                                        label = strings.helpAndAbout,
                                        textColor = primaryTextColor,
                                        iconTint = primaryTextColor,
                                        showChevron = true,
                                        chevronColor = chevronColor,
                                        onClick = { showHelpAboutSheet = true }
                                    )

                                    HorizontalDivider(color = rowDivider)

                                    // Row 3: Log out
                                    ProfileActionRow(
                                        iconKind = ProfileRowIconKind.LOGOUT_EXIT,
                                        label = strings.logOut,
                                        textColor = primaryTextColor,
                                        iconTint = primaryTextColor,
                                        showChevron = false,
                                        chevronColor = chevronColor,
                                        onClick = { showLogoutConfirmDialog = true }
                                    )

                                    HorizontalDivider(color = rowDivider)

                                    // Row 4: Delete account (Red destructive action)
                                    ProfileActionRow(
                                        iconKind = ProfileRowIconKind.TRASH_DELETE,
                                        label = strings.deleteAccount,
                                        textColor = dangerRed,
                                        iconTint = dangerRed,
                                        showChevron = false,
                                        chevronColor = chevronColor,
                                        onClick = { showDeleteConfirmDialog = true }
                                    )
                                }
                            }
                        }
                    }
                }

                ProfileSubTab.RUN_HISTORY -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RunHistoryFilter.entries.forEach { filter ->
                                    val selected = historyFilter == filter
                                    val filterLabel = when (filter) {
                                        RunHistoryFilter.ALL -> strings.filterAll
                                        RunHistoryFilter.LIVE -> strings.filterLive
                                        RunHistoryFilter.DRY_RUN -> strings.filterDryRun
                                    }
                                    Surface(
                                        onClick = { historyFilter = filter },
                                        shape = CircleShape,
                                        color = when {
                                            selected && isDarkTheme -> IfxLime
                                            selected -> IfxBlack
                                            else -> cardSurface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) Color.Transparent else cardBorder
                                        )
                                    ) {
                                        Text(
                                            text = filterLabel,
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = when {
                                                selected && isDarkTheme -> IfxBlack
                                                selected -> IfxLime
                                                else -> primaryTextColor
                                            },
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }

                            if (runHistory.isNotEmpty()) {
                                Text(
                                    text = strings.clear,
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = secondaryTextColor,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onClearRunHistory)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (filteredRuns.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = cardSurface,
                                border = BorderStroke(1.dp, cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = strings.noRunsTitle,
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = primaryTextColor
                                    )
                                    Text(
                                        text = if (runHistory.isEmpty()) strings.noRunsEmptyHint else strings.noRunsFilteredHint,
                                        fontFamily = Inter,
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.sp,
                                        color = secondaryTextColor
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                filteredRuns.forEach { entry ->
                                    key(entry.id) {
                                        ProfileTabRunHistoryCard(
                                            entry = entry,
                                            appLanguage = appLanguage,
                                            strings = strings,
                                            isDarkTheme = isDarkTheme,
                                            onClick = { inspectingRun = entry }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Execution Trace Inspector Bottom Sheet
    val selectedTrace = inspectingRun
    if (selectedTrace != null) {
        val linkedSpark = sparks.firstOrNull { it.id == selectedTrace.sparkId }
        ProfileRunTraceDetailSheet(
            entry = selectedTrace,
            hasLinkedSpark = linkedSpark != null,
            onDismiss = { inspectingRun = null },
            onOpenSpark = {
                inspectingRun = null
                if (linkedSpark != null) {
                    onOpenSparkDetail(linkedSpark)
                }
            }
        )
    }

    // Language Selection Bottom Sheet
    if (showLanguageSheet) {
        IfxLanguagePickerSheet(
            currentLanguage = appLanguage,
            headerTitle = strings.languageLabel,
            onSelectLanguage = { chosen ->
                onLanguageSelected(chosen)
                showLanguageSheet = false
            },
            onDismiss = { showLanguageSheet = false }
        )
    }

    // Help & About IFX Bottom Sheet (includes Replay Quick Tour & Home Layout controls)
    if (showHelpAboutSheet) {
        HelpAndAboutSheet(
            strings = strings,
            isEmptyState = isEmptyState,
            onToggleEmptyState = { empty ->
                onToggleEmptyState(empty)
                showHelpAboutSheet = false
            },
            onReplayAppTour = {
                showHelpAboutSheet = false
                onReplayAppTour()
            },
            onRestoreDefaults = {
                showHelpAboutSheet = false
                onRestoreDefaults()
            },
            onDismiss = { showHelpAboutSheet = false }
        )
    }

    // Custom IFX Log Out Confirmation Modal (matches PNG 1)
    if (showLogoutConfirmDialog) {
        IfxLogoutConfirmDialog(
            strings = strings,
            layoutDir = layoutDir,
            onConfirmLogout = {
                showLogoutConfirmDialog = false
                onLogoutClick()
            },
            onDismiss = { showLogoutConfirmDialog = false }
        )
    }

    // Custom IFX Delete Account Confirmation Modal with "TYPE DELETE TO CONFIRM" (matches PNG 2)
    if (showDeleteConfirmDialog) {
        IfxDeleteAccountConfirmDialog(
            strings = strings,
            layoutDir = layoutDir,
            onConfirmDelete = {
                showDeleteConfirmDialog = false
                onDeleteAccountConfirmed()
            },
            onDismiss = { showDeleteConfirmDialog = false }
        )
    }
    }
}

@Composable
private fun IfxLogoutConfirmDialog(
    strings: IfxLocalizedStrings,
    layoutDir: LayoutDirection,
    onConfirmLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIfxIsDark.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = if (isDark) Color(0xFF151917) else Color.White,
            border = if (isDark) BorderStroke(1.dp, Color(0xFF2D3530)) else null,
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.Start
            ) {
                // Top-left 52.dp Electric Lime circular icon badge
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(IfxLime),
                    contentAlignment = Alignment.Center
                ) {
                    ProfileVectorIcon(
                        kind = ProfileRowIconKind.LOGOUT_EXIT,
                        tint = IfxBlack,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = strings.logoutConfirmTitle,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                    lineHeight = 29.sp,
                    letterSpacing = (-0.6).sp,
                    color = if (isDark) Color.White else IfxBlack
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = strings.logoutConfirmBody,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = if (isDark) Color(0xFFA3ABA6) else Color(0xFF565C54)
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Primary Pill Button
                Button(
                    onClick = onConfirmLogout,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) IfxLime else IfxBlack,
                        contentColor = if (isDark) IfxBlack else IfxLime
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(
                        text = strings.logOut,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = if (isDark) IfxBlack else IfxLime
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.cancel,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        color = if (isDark) Color.White else IfxBlack
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun IfxDeleteAccountConfirmDialog(
    strings: IfxLocalizedStrings,
    layoutDir: LayoutDirection,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIfxIsDark.current
    val appLanguage = LocalIfxLanguage.current
    val (requiredWord, localizedTypeLabel) = remember(appLanguage, strings.typeDeleteLabel) {
        when (appLanguage) {
            AppLanguage.TURKISH -> "SİL" to "ONAYLAMAK İÇİN SİL YAZIN"
            AppLanguage.ARABIC -> "حذف" to "اكتب حذف للتأكيد"
            AppLanguage.GERMAN -> "LÖSCHEN" to "ZUM BESTÄTIGEN LÖSCHEN EINGEBEN"
            AppLanguage.SPANISH -> "ELIMINAR" to "ESCRIBE ELIMINAR PARA CONFIRMAR"
            AppLanguage.FRENCH -> "SUPPRIMER" to "TAPEZ SUPPRIMER POUR CONFIRMER"
            AppLanguage.ITALIAN -> "ELIMINA" to "SCRIVI ELIMINA PER CONFERMARE"
            AppLanguage.PORTUGUESE -> "EXCLUIR" to "DIGITE EXCLUIR PARA CONFIRMAR"
            AppLanguage.RUSSIAN -> "УДАЛИТЬ" to "ВВЕДИТЕ УДАЛИТЬ ДЛЯ ПОДТВЕРЖДЕНИЯ"
            AppLanguage.JAPANESE -> "削除" to "確認のため「削除」と入力"
            AppLanguage.ENGLISH -> "DELETE" to strings.typeDeleteLabel
        }
    }
    var typedConfirmation by rememberSaveable { mutableStateOf("") }
    val normalizedInput = typedConfirmation.trim()
    val isReadyToDelete = normalizedInput.equals(requiredWord, ignoreCase = true) ||
        normalizedInput.equals("DELETE", ignoreCase = true) ||
        (appLanguage == AppLanguage.TURKISH && normalizedInput.equals("SIL", ignoreCase = true))
    val crimsonRed = Color(0xFFB82921)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = if (isDark) Color(0xFF151917) else Color.White,
            border = if (isDark) BorderStroke(1.dp, Color(0xFF2D3530)) else null,
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.Start
            ) {
                // Top-left 52.dp soft blush-red circular icon badge
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF34181A) else Color(0xFFFDE8E6)),
                    contentAlignment = Alignment.Center
                ) {
                    ProfileVectorIcon(
                        kind = ProfileRowIconKind.TRASH_DELETE,
                        tint = if (isDark) Color(0xFFF87171) else crimsonRed,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = strings.deleteConfirmTitle,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                    lineHeight = 29.sp,
                    letterSpacing = (-0.6).sp,
                    color = if (isDark) Color.White else IfxBlack
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = strings.deleteConfirmBody,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = if (isDark) Color(0xFFA3ABA6) else Color(0xFF565C54)
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = localizedTypeLabel,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp,
                    letterSpacing = 1.0.sp,
                    color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF565C54)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Pill-shaped input field ("DELETE")
                BasicTextField(
                    value = typedConfirmation,
                    onValueChange = { typedConfirmation = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        letterSpacing = 0.5.sp,
                        color = if (isDark) Color.White else IfxBlack
                    ),
                    cursorBrush = SolidColor(if (isDark) IfxLime else IfxBlack),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF0E110F) else Color.White)
                                .border(
                                    width = 1.2.dp,
                                    color = when {
                                        isReadyToDelete && isDark -> Color(0xFFF87171)
                                        isReadyToDelete -> crimsonRed
                                        isDark -> Color(0xFF343B36)
                                        else -> Color(0xFF222522)
                                    },
                                    shape = CircleShape
                                )
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (typedConfirmation.isEmpty()) {
                                Text(
                                    text = requiredWord,
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    letterSpacing = 0.5.sp,
                                    color = Color(0xFF757B73)
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Primary Crimson Pill Button ("Delete account")
                Button(
                    onClick = onConfirmDelete,
                    enabled = isReadyToDelete,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = crimsonRed,
                        contentColor = Color.White,
                        disabledContainerColor = crimsonRed.copy(alpha = 0.45f),
                        disabledContentColor = Color.White.copy(alpha = 0.90f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(
                        text = strings.deleteAccount,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.cancel,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        color = if (isDark) Color.White else IfxBlack
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun ProfileHeroAvatarCircle(
    photoUri: String?,
    studioAvatarIndex: Int,
    initials: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val loadedBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = photoUri) {
        value = if (photoUri.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                try {
                    val uri = Uri.parse(photoUri)
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    val (toneBg, toneFg) = when (studioAvatarIndex) {
        1 -> IfxLime to IfxBlack
        2 -> Color(0xFFEAE6DC) to IfxBlack
        3 -> Color(0xFFDCE4EE) to IfxBlack
        else -> Color(0xFF141813) to IfxLime
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (loadedBitmap != null) Color.Black else toneBg,
        border = BorderStroke(1.8.dp, IfxLime),
        modifier = modifier.size(62.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (loadedBitmap != null) {
                Image(
                    bitmap = loadedBitmap!!,
                    contentDescription = "Profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            } else {
                Text(
                    text = initials.take(2).uppercase(),
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    letterSpacing = 0.4.sp,
                    color = toneFg
                )
            }
        }
    }
}

@Composable
private fun ProfileHeroMetricItem(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = value,
            fontFamily = Inter,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 23.sp,
            letterSpacing = (-0.5).sp,
            color = IfxLime
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = label,
            fontFamily = Inter,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = Color(0xFF9CA3AF)
        )
    }
}

@Composable
private fun ProfileActionRow(
    iconKind: ProfileRowIconKind,
    label: String,
    textColor: Color,
    iconTint: Color,
    showChevron: Boolean,
    chevronColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            ProfileVectorIcon(
                kind = iconKind,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.5.sp,
                color = textColor
            )
        }

        if (showChevron) {
            ProfileChevronRight(tint = chevronColor)
        }
    }
}

@Composable
private fun ProfileChevronRight(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(14.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.34f, h * 0.20f)
            lineTo(w * 0.68f, h * 0.50f)
            lineTo(w * 0.34f, h * 0.80f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Crisp custom Canvas vector icons matching the uploaded Profile screenshot:
 * Globe, Artist Palette, Swap Arrows, Help Question Circle, Exit Bracket Arrow, and Trash Can.
 */
@Composable
private fun ProfileVectorIcon(
    kind: ProfileRowIconKind,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val reusablePath = remember { Path() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.75.dp.toPx()

        when (kind) {
            ProfileRowIconKind.GLOBE -> {
                val r = w * 0.43f
                val c = Offset(w * 0.5f, h * 0.5f)
                drawCircle(color = tint, radius = r, center = c, style = Stroke(width = stroke))
                drawLine(
                    color = tint,
                    start = Offset(c.x - r, c.y),
                    end = Offset(c.x + r, c.y),
                    strokeWidth = stroke
                )
                drawOval(
                    color = tint,
                    topLeft = Offset(c.x - r * 0.48f, c.y - r),
                    size = Size(r * 0.96f, r * 2f),
                    style = Stroke(width = stroke)
                )
            }

            ProfileRowIconKind.PALETTE -> {
                val r = w * 0.43f
                val c = Offset(w * 0.5f, h * 0.5f)
                reusablePath.reset()
                reusablePath.moveTo(c.x, c.y - r)
                reusablePath.cubicTo(c.x + r * 1.1f, c.y - r, c.x + r * 1.1f, c.y + r * 0.55f, c.x + r * 0.28f, c.y + r * 0.55f)
                reusablePath.cubicTo(c.x + r * 0.05f, c.y + r * 0.55f, c.x + r * 0.05f, c.y + r, c.x - r * 0.22f, c.y + r)
                reusablePath.cubicTo(c.x - r * 1.05f, c.y + r, c.x - r * 1.05f, c.y - r, c.x, c.y - r)
                reusablePath.close()
                drawPath(
                    path = reusablePath,
                    color = tint,
                    style = Stroke(width = stroke, join = StrokeJoin.Round)
                )
                val dotR = 1.35.dp.toPx()
                drawCircle(color = tint, radius = dotR, center = Offset(w * 0.34f, h * 0.42f))
                drawCircle(color = tint, radius = dotR, center = Offset(w * 0.48f, h * 0.30f))
                drawCircle(color = tint, radius = dotR, center = Offset(w * 0.65f, h * 0.38f))
            }

            ProfileRowIconKind.SWAP_ACCOUNT -> {
                // Top right-pointing arrow
                val topY = h * 0.33f
                drawLine(
                    color = tint,
                    start = Offset(w * 0.16f, topY),
                    end = Offset(w * 0.82f, topY),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                reusablePath.reset()
                reusablePath.moveTo(w * 0.64f, topY - h * 0.15f)
                reusablePath.lineTo(w * 0.83f, topY)
                reusablePath.lineTo(w * 0.64f, topY + h * 0.15f)
                drawPath(reusablePath, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

                // Bottom left-pointing arrow
                val botY = h * 0.67f
                drawLine(
                    color = tint,
                    start = Offset(w * 0.84f, botY),
                    end = Offset(w * 0.18f, botY),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                reusablePath.reset()
                reusablePath.moveTo(w * 0.36f, botY - h * 0.15f)
                reusablePath.lineTo(w * 0.17f, botY)
                reusablePath.lineTo(w * 0.36f, botY + h * 0.15f)
                drawPath(reusablePath, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            ProfileRowIconKind.HELP_CIRCLE -> {
                val r = w * 0.43f
                val c = Offset(w * 0.5f, h * 0.5f)
                drawCircle(color = tint, radius = r, center = c, style = Stroke(width = stroke))
                reusablePath.reset()
                reusablePath.moveTo(w * 0.39f, h * 0.38f)
                reusablePath.cubicTo(w * 0.39f, h * 0.25f, w * 0.62f, h * 0.25f, w * 0.62f, h * 0.39f)
                reusablePath.cubicTo(w * 0.62f, h * 0.48f, w * 0.50f, h * 0.49f, w * 0.50f, h * 0.57f)
                drawPath(reusablePath, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
                drawCircle(color = tint, radius = 1.25.dp.toPx(), center = Offset(w * 0.50f, h * 0.71f))
            }

            ProfileRowIconKind.LOGOUT_EXIT -> {
                // Left open door bracket
                reusablePath.reset()
                reusablePath.moveTo(w * 0.46f, h * 0.16f)
                reusablePath.lineTo(w * 0.22f, h * 0.16f)
                reusablePath. cubicTo(w * 0.16f, h * 0.16f, w * 0.14f, h * 0.20f, w * 0.14f, h * 0.26f)
                reusablePath.lineTo(w * 0.14f, h * 0.74f)
                reusablePath.cubicTo(w * 0.14f, h * 0.80f, w * 0.16f, h * 0.84f, w * 0.22f, h * 0.84f)
                reusablePath.lineTo(w * 0.46f, h * 0.84f)
                drawPath(reusablePath, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

                // Right exit arrow
                drawLine(
                    color = tint,
                    start = Offset(w * 0.38f, h * 0.50f),
                    end = Offset(w * 0.86f, h * 0.50f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                reusablePath.reset()
                reusablePath.moveTo(w * 0.68f, h * 0.33f)
                reusablePath.lineTo(w * 0.86f, h * 0.50f)
                reusablePath.lineTo(w * 0.68f, h * 0.67f)
                drawPath(reusablePath, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            ProfileRowIconKind.TRASH_DELETE -> {
                // Lid + handle
                drawLine(
                    color = tint,
                    start = Offset(w * 0.18f, h * 0.26f),
                    end = Offset(w * 0.82f, h * 0.26f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.37f, h * 0.13f),
                    size = Size(w * 0.26f, h * 0.13f),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                    style = Stroke(width = stroke)
                )
                // Bin body
                reusablePath.reset()
                reusablePath.moveTo(w * 0.25f, h * 0.26f)
                reusablePath.lineTo(w * 0.29f, h * 0.84f)
                reusablePath.lineTo(w * 0.71f, h * 0.84f)
                reusablePath.lineTo(w * 0.75f, h * 0.26f)
                drawPath(reusablePath, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                // Vertical ribs
                drawLine(
                    color = tint,
                    start = Offset(w * 0.43f, h * 0.42f),
                    end = Offset(w * 0.43f, h * 0.70f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.57f, h * 0.42f),
                    end = Offset(w * 0.57f, h * 0.70f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun ProfileTabRunHistoryCard(
    entry: RunHistoryEntry,
    appLanguage: AppLanguage,
    strings: IfxLocalizedStrings,
    isDarkTheme: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isFailed = entry.status == RunExecutionStatus.FAILED
    val isDryRun = entry.mode == RunExecutionMode.DRY_RUN
    val cardBg = if (isDarkTheme) Color(0xFF151816) else Color.White
    val borderCol = if (isDarkTheme) Color(0xFF262B27) else Color(0xFFDADED3)
    val titleCol = if (isDarkTheme) Color.White else IfxBlack
    val metaCol = if (isDarkTheme) Color(0xFF9CA3AF) else Color(0xFF686D76)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderCol),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SparkGlyphTile(
                iconKind = entry.iconKind,
                size = 40.dp,
                cornerRadius = 12.dp,
                containerColor = IfxBlack,
                iconTint = if (isFailed) Color(0xFFFCA5A5) else IfxLime,
                borderColor = Color.Transparent,
                borderWidth = 0.dp
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = localizeKnownSparkTitle(entry.sparkTitle, appLanguage),
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = titleCol,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${formatRelativeTimeLocalized(entry.timestampMillis, appLanguage, strings)} · ${formatDurationShort(entry.durationMs)}",
                    fontFamily = Inter,
                    fontSize = 12.5.sp,
                    color = metaCol,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val badgeBg = when {
                isFailed -> if (isDarkTheme) Color(0xFF3A1A1D) else Color(0xFFFEE2E2)
                isDryRun -> if (isDarkTheme) Color(0xFF232925) else Color(0xFFEDEFE8)
                else -> IfxLime
            }
            val badgeFg = when {
                isFailed -> if (isDarkTheme) Color(0xFFF87171) else Color(0xFFB91C1C)
                isDryRun && isDarkTheme -> Color(0xFFD1D5DB)
                else -> IfxBlack
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(badgeBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = when {
                        isFailed -> "FAILED"
                        isDryRun -> strings.filterDryRun.uppercase()
                        else -> strings.filterLive.uppercase()
                    },
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                    color = badgeFg
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileRunTraceDetailSheet(
    entry: RunHistoryEntry,
    hasLinkedSpark: Boolean,
    onDismiss: () -> Unit,
    onOpenSpark: () -> Unit
) {
    val isDark = LocalIfxIsDark.current
    val sheetBg = if (isDark) Color(0xFF141816) else Color.White
    val fg = if (isDark) Color.White else IfxBlack
    val subFg = if (isDark) Color(0xFF9CA3AF) else Color(0xFF686D76)
    val isFailed = entry.status == RunExecutionStatus.FAILED
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    SparkGlyphTile(
                        iconKind = entry.iconKind,
                        size = 42.dp,
                        cornerRadius = 12.dp,
                        containerColor = IfxBlack,
                        iconTint = if (isFailed) Color(0xFFFCA5A5) else IfxLime,
                        borderColor = if (isDark) Color(0xFF2E3631) else Color.Transparent,
                        borderWidth = if (isDark) 1.dp else 0.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.sparkTitle,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                            letterSpacing = (-0.3).sp,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${entry.mode.label} · ${formatRelativeTime(entry.timestampMillis)} · ${formatDurationShort(entry.durationMs)}",
                            fontFamily = Inter,
                            fontSize = 12.5.sp,
                            color = subFg
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF222824) else Color(0xFFF3F4F6))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = fg)
                }
            }

            if (entry.summary.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        isFailed && isDark -> Color(0xFF2A1618)
                        isFailed -> Color(0xFFFEF2F2)
                        isDark -> Color(0xFF1A201D)
                        else -> Color(0xFFF8F9FA)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = when {
                            isFailed && isDark -> Color(0xFF5A252A)
                            isFailed -> Color(0xFFFECACA)
                            isDark -> Color(0xFF2B312D)
                            else -> Color(0xFFE5E7EB)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = entry.summary,
                        fontFamily = Inter,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = when {
                            isFailed && isDark -> Color(0xFFFCA5A5)
                            isFailed -> Color(0xFF991B1B)
                            isDark -> Color(0xFFE5E7EB)
                            else -> Color(0xFF374151)
                        },
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (entry.stepTrace.isNotEmpty()) {
                Text(
                    text = "EXECUTION TRACE",
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    letterSpacing = 0.9.sp,
                    color = subFg
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    entry.stepTrace.forEachIndexed { index, stepLine ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (isFailed) Color(0xFFFEE2E2) else IfxLime),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.5.sp,
                                    color = if (isFailed) Color(0xFFB91C1C) else IfxBlack
                                )
                            }
                            Text(
                                text = stepLine,
                                fontFamily = Inter,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                                color = fg,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (hasLinkedSpark) {
                Button(
                    onClick = onOpenSpark,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) IfxLime else IfxBlack,
                        contentColor = if (isDark) IfxBlack else IfxLime
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = "Open Spark  →",
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
            }

            val touchedCalendar = remember(entry.stepTrace, entry.summary) {
                entry.summary.contains("Calendar", ignoreCase = true) ||
                    entry.stepTrace.any { it.contains("Calendar", ignoreCase = true) || it.contains("@gmail.com", ignoreCase = true) }
            }
            if (touchedCalendar && entry.mode != RunExecutionMode.DRY_RUN) {
                val ctx = LocalContext.current
                Button(
                    onClick = {
                        try {
                            val calUri = CalendarContract.CONTENT_URI.buildUpon()
                                .appendPath("time")
                                .appendPath(entry.timestampMillis.toString())
                                .build()
                            val viewIntent = Intent(Intent.ACTION_VIEW).setData(calUri)
                            ctx.startActivity(viewIntent)
                        } catch (_: Exception) {
                            Toast.makeText(ctx, "No Calendar app found", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) Color(0xFF1F2622) else IfxLime,
                        contentColor = if (isDark) IfxLime else IfxBlack
                    ),
                    border = BorderStroke(1.3.dp, if (isDark) IfxLime.copy(alpha = 0.6f) else IfxBlack),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = "Open Google Calendar  ↗",
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HelpAndAboutSheet(
    strings: IfxLocalizedStrings,
    isEmptyState: Boolean,
    onToggleEmptyState: (Boolean) -> Unit,
    onReplayAppTour: () -> Unit,
    onRestoreDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIfxIsDark.current
    val sheetBg = if (isDark) Color(0xFF141816) else Color.White
    val fg = if (isDark) Color.White else IfxBlack
    val subFg = if (isDark) Color(0xFF9CA3AF) else Color(0xFF686D76)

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
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.helpAndAbout,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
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
                        contentDescription = "Close",
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Redesigned Editorial IFX Brand Hero Card
            val appLang = LocalIfxLanguage.current
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = IfxBlack,
                border = if (isDark) BorderStroke(1.dp, Color(0xFF2B312D)) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IfxAiLogoBadge(
                            size = 46.dp,
                            state = IfxAiLogoState.IDLE,
                            compactBadge = true,
                            isDark = true,
                            cutoutColor = IfxBlack
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "ifx",
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 22.sp,
                                    letterSpacing = (-0.6).sp,
                                    color = Color.White
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(IfxLime)
                                        .padding(horizontal = 9.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "v1.0",
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        color = IfxBlack
                                    )
                                }
                            }
                            Text(
                                text = "Say It. See It. Test It. Run It.",
                                fontFamily = Inter,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = IfxLime
                            )
                        }
                    }

                    Text(
                        text = strings.aboutTaglineDesc,
                        fontFamily = Inter,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = Color(0xFFB5BDC4)
                    )

                    // Capability pills
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("Offline-First", "Gemini AI", "10 Languages").forEach { pill ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFF1D221F))
                                    .border(1.dp, Color(0xFF2D3530), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = pill,
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Project & Developer Metadata Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) Color(0xFF1A201D) else Color(0xFFF8F9FA),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF2B312D) else Color(0xFFE4E7EC)),
                modifier = Modifier.fillMaxWidth()
            ) {
                val metaRows = listOf(
                    (if (appLang == AppLanguage.TURKISH) "Geliştirici" else if (appLang == AppLanguage.ARABIC) "المطور" else "Built by") to "Samed Tevin",
                    (if (appLang == AppLanguage.TURKISH) "Üniversite" else if (appLang == AppLanguage.ARABIC) "الجامعة" else "Institution") to "Altınbaş University",
                    (if (appLang == AppLanguage.TURKISH) "Lisans" else if (appLang == AppLanguage.ARABIC) "الرخصة" else "License") to "MIT License"
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    metaRows.forEachIndexed { idx, (label, value) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                fontFamily = Inter,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp,
                                color = subFg
                            )
                            Text(
                                text = value,
                                fontFamily = Inter,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = fg
                            )
                        }
                        if (idx < metaRows.lastIndex) {
                            HorizontalDivider(color = if (isDark) Color(0xFF282E2A) else Color(0xFFEAECEF))
                        }
                    }
                }
            }

            // Quick Actions Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) Color(0xFF1A201D) else Color(0xFFF8F9FA),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF2B312D) else Color(0xFFE4E7EC)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onReplayAppTour)
                            .padding(horizontal = 18.dp, vertical = 15.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.replayQuickTour,
                            fontFamily = Inter,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        ProfileChevronRight(tint = subFg)
                    }

                    HorizontalDivider(color = if (isDark) Color(0xFF282E2A) else Color(0xFFEAECEF))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onRestoreDefaults)
                            .padding(horizontal = 18.dp, vertical = 15.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.restoreDefaultSparks,
                            fontFamily = Inter,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        ProfileChevronRight(tint = subFg)
                    }
                }
            }
        }
    }
}
