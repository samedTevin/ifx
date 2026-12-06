package com.samedtevin.ifx.home.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.ai.IfxAssistantAction
import com.samedtevin.ifx.ai.IfxAssistantEngine
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.AppThemeMode
import com.samedtevin.ifx.data.local.RunHistoryEntry
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter
import kotlinx.coroutines.launch

private data class AssistantChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val action: IfxAssistantAction = IfxAssistantAction.None
)

@Composable
fun SparkAssistantScreen(
    userName: String,
    sparks: List<SparkRoutineItem>,
    runHistory: List<RunHistoryEntry>,
    onBack: () -> Unit,
    onNavigateTab: (HomeNavTab) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onToggleSparkEnabled: (String, Boolean) -> Unit,
    onOpenSparkInBuilder: (SparkRoutineItem) -> Unit,
    onAddGeneratedSpark: (SparkRoutineItem) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val isDark = LocalIfxIsDark.current
    val appLanguage = LocalIfxLanguage.current
    val layoutDir = if (appLanguage == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    val aStrings = remember(appLanguage) { assistantUiStringsFor(appLanguage) }
    val coroutineScope = rememberCoroutineScope()

    val messages = remember { mutableStateListOf<AssistantChatMessage>() }
    var inputText by remember { mutableStateOf("") }
    var isThinking by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                inputText = spoken
            }
        }
    }

    fun sendPrompt(raw: String) {
        val clean = raw.trim()
        if (clean.isBlank() || isThinking) return
        if (messages.isEmpty()) {
            val firstName = userName.trim().substringBefore(" ").ifBlank { "Alex" }
            messages.add(
                AssistantChatMessage(
                    id = "welcome_${System.currentTimeMillis()}",
                    isUser = false,
                    text = aStrings.greeting(firstName)
                )
            )
        }
        messages.add(
            AssistantChatMessage(
                id = "u_${System.currentTimeMillis()}",
                isUser = true,
                text = clean
            )
        )
        inputText = ""
        isThinking = true
        coroutineScope.launch {
            val reply = IfxAssistantEngine.respond(
                userMessage = clean,
                sparks = sparks,
                runHistory = runHistory,
                appLanguage = appLanguage
            )
            isThinking = false
            // Auto-apply theme switch immediately when requested
            if (reply.action is IfxAssistantAction.SwitchTheme) {
                onSetThemeMode(reply.action.mode)
            }
            messages.add(
                AssistantChatMessage(
                    id = "a_${System.currentTimeMillis()}",
                    isUser = false,
                    text = reply.text,
                    action = reply.action
                )
            )
        }
    }

    LaunchedEffect(messages.size, isThinking) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val fg = if (isDark) Color.White else IfxBlack
    val subFg = if (isDark) Color(0xFF9CA3AF) else Color(0xFF525866)
    val surfaceBg = if (isDark) Color(0xFF151917) else Color.White
    val borderCol = if (isDark) Color(0xFF2B312D) else Color(0xFFDDE2E8)

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(if (isDark) Color(0xFF0C0E0D) else Color(0xFFFCFDF9))
                .ifxSquareGridBackground(isDark = isDark)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // 1. Top Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = surfaceBg,
                        border = BorderStroke(1.dp, borderCol),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("←", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = fg)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(IfxBlack)
                            .border(
                                width = if (isDark) 1.dp else 0.dp,
                                color = if (isDark) Color(0xFF2E3631) else Color.Transparent,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        FourPointSparkleGlyph(tint = IfxLime, modifier = Modifier.size(20.dp))
                    }

                    Column {
                        Text(
                            text = aStrings.headerTitle,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(IfxLime)
                                    .border(1.dp, IfxBlack, CircleShape)
                            )
                            Text(
                                text = if (messages.isEmpty()) aStrings.readySubtitle else aStrings.activeSubtitle,
                                fontFamily = Inter,
                                fontSize = 12.sp,
                                color = subFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Box {
                    Surface(
                        onClick = { menuExpanded = true },
                        shape = CircleShape,
                        color = surfaceBg,
                        border = BorderStroke(1.dp, borderCol),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("···", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = fg)
                        }
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = surfaceBg,
                        border = BorderStroke(1.dp, borderCol),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text(aStrings.clearChat, fontFamily = Inter, color = fg) },
                            onClick = {
                                menuExpanded = false
                                messages.clear()
                            }
                        )
                    }
                }
            }

            // 2. Main Body: Landing (Image 1) vs Active Chat (Image 2)
            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 10.dp)
                ) {
                    // Display Headline: "Ask [ifx] / anything"
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = aStrings.askPrefix,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Black,
                            fontSize = 40.sp,
                            lineHeight = 44.sp,
                            letterSpacing = (-1.4).sp,
                            color = fg
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(IfxLime)
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "ifx",
                                fontFamily = Inter,
                                fontWeight = FontWeight.Black,
                                fontSize = 38.sp,
                                lineHeight = 42.sp,
                                letterSpacing = (-1.2).sp,
                                color = IfxBlack
                            )
                        }
                    }
                    Text(
                        text = aStrings.askSuffix,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Black,
                        fontSize = 40.sp,
                        lineHeight = 44.sp,
                        letterSpacing = (-1.4).sp,
                        color = fg
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = aStrings.landingSubtitle,
                        fontFamily = Inter,
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        color = subFg
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // 2x2 Action Tiles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AssistantTileCard(
                            title = aStrings.tileCreateTitle,
                            subtitle = aStrings.tileCreateSub,
                            isLime = false,
                            iconKind = SparkIconKind.GEMINI_AGENT,
                            isDarkApp = isDark,
                            onClick = { sendPrompt(aStrings.tileCreatePrompt) },
                            modifier = Modifier.weight(1f)
                        )
                        AssistantTileCard(
                            title = aStrings.tileBuilderTitle,
                            subtitle = aStrings.tileBuilderSub,
                            isLime = true,
                            iconKind = SparkIconKind.HABIT_ROUTINE,
                            isDarkApp = isDark,
                            onClick = { onNavigateTab(HomeNavTab.BUILDER) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AssistantTileCard(
                            title = aStrings.tileNotebookTitle,
                            subtitle = aStrings.tileNotebookSub,
                            isLime = true,
                            iconKind = SparkIconKind.NOTEBOOK_PAGE,
                            isDarkApp = isDark,
                            onClick = { onNavigateTab(HomeNavTab.NOTEBOOK) },
                            modifier = Modifier.weight(1f)
                        )
                        AssistantTileCard(
                            title = aStrings.tileHistoryTitle,
                            subtitle = aStrings.tileHistorySub,
                            isLime = false,
                            iconKind = SparkIconKind.CLOCK_TRIGGER,
                            isDarkApp = isDark,
                            onClick = { onNavigateTab(HomeNavTab.PROFILE) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Text(
                        text = aStrings.tryAskingHeader,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 1.1.sp,
                        color = subFg
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    TryAskingRow(
                        text = aStrings.tryPrompt1,
                        isDark = isDark,
                        onClick = { sendPrompt(aStrings.tryPrompt1) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    TryAskingRow(
                        text = if (isDark) aStrings.tryPromptLight else aStrings.tryPromptDark,
                        isDark = isDark,
                        onClick = { sendPrompt(if (isDark) aStrings.tryPromptLight else aStrings.tryPromptDark) }
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isDark) Color(0xFF1E2420) else Color(0xFFECEFE6))
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = aStrings.todayPill,
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = subFg
                                )
                            }
                        }
                    }

                    items(messages, key = { it.id }) { msg ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Chat Bubble
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 20.dp,
                                    topEnd = 20.dp,
                                    bottomStart = if (msg.isUser) 20.dp else 5.dp,
                                    bottomEnd = if (msg.isUser) 5.dp else 20.dp
                                ),
                                color = if (msg.isUser) IfxBlack else surfaceBg,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (msg.isUser) {
                                        if (isDark) Color(0xFF2E3631) else IfxBlack
                                    } else {
                                        borderCol
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth(0.84f)
                            ) {
                                Text(
                                    text = msg.text,
                                    fontFamily = Inter,
                                    fontWeight = if (msg.isUser) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 15.sp,
                                    lineHeight = 21.sp,
                                    color = if (msg.isUser) Color.White else fg,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }

                            // Rich Interactive Action Card
                            when (val act = msg.action) {
                                is IfxAssistantAction.ShowSparkCard -> {
                                    val liveSpark = sparks.firstOrNull { it.id == act.spark.id } ?: act.spark
                                    AssistantSparkActionCard(
                                        spark = liveSpark,
                                        appLanguage = appLanguage,
                                        turnOnLabel = if (liveSpark.enabled) aStrings.activeChip else aStrings.turnOnChip,
                                        editLabel = aStrings.editChip,
                                        onTurnOnClick = {
                                            if (act.isNewlyCreated && sparks.none { it.id == liveSpark.id }) {
                                                onAddGeneratedSpark(liveSpark.copy(enabled = true))
                                            } else {
                                                onToggleSparkEnabled(liveSpark.id, !liveSpark.enabled)
                                            }
                                        },
                                        onEditClick = {
                                            if (act.isNewlyCreated && sparks.none { it.id == liveSpark.id }) {
                                                onAddGeneratedSpark(liveSpark)
                                            } else {
                                                onOpenSparkInBuilder(liveSpark)
                                            }
                                        }
                                    )
                                }

                                is IfxAssistantAction.OpenPage -> {
                                    AssistantNavigationPillCard(
                                        openingLabel = aStrings.openingPageHeader,
                                        pageTitle = act.label,
                                        goLabel = aStrings.goButton,
                                        isDarkApp = isDark,
                                        onGoClick = { onNavigateTab(act.tab) }
                                    )
                                }

                                is IfxAssistantAction.SwitchTheme -> {
                                    AssistantNavigationPillCard(
                                        openingLabel = aStrings.themeUpdatedHeader,
                                        pageTitle = act.label,
                                        goLabel = "✓",
                                        isDarkApp = isDark,
                                        onGoClick = { onSetThemeMode(act.mode) }
                                    )
                                }

                                IfxAssistantAction.None -> Unit
                            }
                        }
                    }

                    if (isThinking) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = surfaceBg,
                                border = BorderStroke(1.dp, borderCol)
                            ) {
                                Text(
                                    text = aStrings.thinkingText,
                                    fontFamily = Inter,
                                    fontSize = 13.5.sp,
                                    color = subFg,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(6.dp)) }
                }

                // Quick suggestion chips above composer (Image 2)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { sendPrompt(aStrings.tileCreatePrompt) },
                        shape = CircleShape,
                        color = IfxBlack,
                        border = if (isDark) BorderStroke(1.dp, Color(0xFF2E3631)) else null
                    ) {
                        Text(
                            text = "✦ ${aStrings.newSparkChip}",
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = IfxLime,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                    Surface(
                        onClick = { onNavigateTab(HomeNavTab.BUILDER) },
                        shape = CircleShape,
                        color = surfaceBg,
                        border = BorderStroke(1.dp, borderCol)
                    ) {
                        Text(
                            text = aStrings.tileBuilderTitle,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                    Surface(
                        onClick = { onNavigateTab(HomeNavTab.NOTEBOOK) },
                        shape = CircleShape,
                        color = surfaceBg,
                        border = BorderStroke(1.dp, borderCol)
                    ) {
                        Text(
                            text = aStrings.tileNotebookTitle,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // 3. Bottom Composer Capsule: Voice Mic + Input + Send Arrow
            Surface(
                shape = CircleShape,
                color = surfaceBg,
                border = BorderStroke(1.3.dp, if (isDark) Color(0xFF343B36) else IfxBlack),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .height(58.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Voice Mic Button
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF222824) else Color(0xFFEDEFE8))
                            .clickable {
                                try {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(
                                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                        )
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, appLanguage.code)
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, aStrings.inputPlaceholder)
                                    }
                                    voiceLauncher.launch(intent)
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Voice input unavailable on this device", Toast.LENGTH_SHORT).show()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AssistantMicGlyph(tint = fg, modifier = Modifier.size(19.dp))
                    }

                    BasicTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = Inter,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            color = fg
                        ),
                        cursorBrush = SolidColor(if (isDark) IfxLime else IfxBlack),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                                if (inputText.isEmpty()) {
                                    Text(
                                        text = aStrings.inputPlaceholder,
                                        fontFamily = Inter,
                                        fontSize = 15.sp,
                                        color = subFg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    // Send Button
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (isDark) IfxLime else IfxBlack)
                            .clickable(enabled = inputText.isNotBlank() && !isThinking) {
                                sendPrompt(inputText)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "↑",
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = if (isDark) IfxBlack else IfxLime
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantTileCard(
    title: String,
    subtitle: String,
    isLime: Boolean,
    iconKind: SparkIconKind,
    isDarkApp: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (isLime) IfxLime else if (isDarkApp) Color(0xFF151917) else IfxBlack
    val titleCol = if (isLime) IfxBlack else Color.White
    val subCol = if (isLime) IfxBlack.copy(alpha = 0.72f) else Color(0xFFA2A7B0)
    val circleBg = if (isLime) IfxBlack else IfxLime
    val iconTint = if (isLime) IfxLime else IfxBlack

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = bg,
        border = if (!isLime && isDarkApp) BorderStroke(1.dp, Color(0xFF2B312D)) else null,
        modifier = modifier.height(142.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(circleBg),
                contentAlignment = Alignment.Center
            ) {
                if (iconKind == SparkIconKind.GEMINI_AGENT) {
                    FourPointSparkleGlyph(tint = iconTint, modifier = Modifier.size(19.dp))
                } else {
                    SparkGlyphVector(iconKind = iconKind, tint = iconTint, modifier = Modifier.size(19.dp))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = titleCol,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontFamily = Inter,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    color = subCol,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TryAskingRow(
    text: String,
    isDark: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isDark) Color(0xFF151917) else Color.White,
        border = BorderStroke(1.dp, if (isDark) Color(0xFF2B312D) else Color(0xFFE0E4EA)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = text,
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                color = if (isDark) Color.White else IfxBlack,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(IfxLime),
                contentAlignment = Alignment.Center
            ) {
                Text("→", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = IfxBlack)
            }
        }
    }
}

@Composable
private fun AssistantSparkActionCard(
    spark: SparkRoutineItem,
    appLanguage: AppLanguage,
    turnOnLabel: String,
    editLabel: String,
    onTurnOnClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val stepCount = 1 + spark.resolvedActions().size.coerceAtLeast(1)
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = IfxLime,
        modifier = Modifier.fillMaxWidth(0.92f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                    listOf(spark.primaryIcon, spark.actionIcon).forEach { icon ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.5.dp, IfxLime, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            SparkGlyphVector(iconKind = icon, tint = IfxBlack, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(IfxBlack)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "$stepCount STEPS",
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.7.sp,
                        color = IfxLime
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = spark.localizedTitle(appLanguage),
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = IfxBlack
                )
                Text(
                    text = spark.localizedAbout(appLanguage),
                    fontFamily = Inter,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = IfxBlack.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onTurnOnClick,
                    shape = CircleShape,
                    color = IfxBlack,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = turnOnLabel,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = Color.White
                        )
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(IfxLime),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✓", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = IfxBlack)
                        }
                    }
                }

                Surface(
                    onClick = onEditClick,
                    shape = CircleShape,
                    color = IfxLime,
                    border = BorderStroke(1.3.dp, IfxBlack),
                    modifier = Modifier
                        .weight(0.85f)
                        .height(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = editLabel,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp,
                            color = IfxBlack
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantNavigationPillCard(
    openingLabel: String,
    pageTitle: String,
    goLabel: String,
    isDarkApp: Boolean,
    onGoClick: () -> Unit
) {
    Surface(
        onClick = onGoClick,
        shape = CircleShape,
        color = IfxBlack,
        border = if (isDarkApp) BorderStroke(1.dp, Color(0xFF2E3631)) else null,
        modifier = Modifier.fillMaxWidth(0.88f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(IfxLime),
                    contentAlignment = Alignment.Center
                ) {
                    SparkGlyphVector(iconKind = SparkIconKind.CLOCK_TRIGGER, tint = IfxBlack, modifier = Modifier.size(19.dp))
                }
                Column {
                    Text(
                        text = openingLabel,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        color = IfxLime
                    )
                    Text(
                        text = pageTitle,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(IfxLime)
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(
                    text = goLabel,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    color = IfxBlack
                )
            }
        }
    }
}

@Composable
fun FourPointSparkleGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val p = Path().apply {
            moveTo(cx, 0f)
            quadraticTo(cx, cy, w, cy)
            quadraticTo(cx, cy, cx, h)
            quadraticTo(cx, cy, 0f, cy)
            quadraticTo(cx, cy, cx, 0f)
            close()
        }
        drawPath(path = p, color = tint)
    }
}

@Composable
private fun AssistantMicGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 1.8.dp.toPx()
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.34f, h * 0.10f),
            size = Size(w * 0.32f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
            style = Stroke(width = stroke)
        )
        drawArc(
            color = tint,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.20f, h * 0.34f),
            size = Size(w * 0.60f, h * 0.38f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.72f),
            end = Offset(w * 0.50f, h * 0.90f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.34f, h * 0.90f),
            end = Offset(w * 0.66f, h * 0.90f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

private data class AssistantUiStrings(
    val headerTitle: String,
    val readySubtitle: String,
    val activeSubtitle: String,
    val clearChat: String,
    val askPrefix: String,
    val askSuffix: String,
    val landingSubtitle: String,
    val tileCreateTitle: String,
    val tileCreateSub: String,
    val tileCreatePrompt: String,
    val tileBuilderTitle: String,
    val tileBuilderSub: String,
    val tileNotebookTitle: String,
    val tileNotebookSub: String,
    val tileHistoryTitle: String,
    val tileHistorySub: String,
    val tryAskingHeader: String,
    val tryPrompt1: String,
    val tryPromptDark: String,
    val tryPromptLight: String,
    val todayPill: String,
    val greeting: (String) -> String,
    val thinkingText: String,
    val turnOnChip: String,
    val activeChip: String,
    val editChip: String,
    val openingPageHeader: String,
    val themeUpdatedHeader: String,
    val goButton: String,
    val newSparkChip: String,
    val inputPlaceholder: String
)

private fun assistantUiStringsFor(language: AppLanguage): AssistantUiStrings = when (language) {
    AppLanguage.TURKISH -> AssistantUiStrings(
        headerTitle = "Spark Asistanı",
        readySubtitle = "Yardıma hazır",
        activeSubtitle = "Spark'larını ve sayfaları bilir",
        clearChat = "Sohbeti temizle",
        askPrefix = "",
        askSuffix = "'e sor",
        landingSubtitle = "Spark oluşturmak veya doğru sayfaya gitmek için sohbet et.",
        tileCreateTitle = "Spark Oluştur",
        tileCreateSub = "Tek cümleyle anlat",
        tileCreatePrompt = "Son tarih e-postalarını bana hatırlat",
        tileBuilderTitle = "Oluşturucuyu Aç",
        tileBuilderSub = "Akışı görsel düzenle",
        tileNotebookTitle = "Not Defteri",
        tileNotebookSub = "Kayıtlı notların",
        tileHistoryTitle = "Çalışma geçmişi",
        tileHistorySub = "Nelerin çalıştığını gör",
        tryAskingHeader = "BUNLARI SORABİLİRSİN",
        tryPrompt1 = "Son Spark'ım neden hata verdi?",
        tryPromptDark = "Uygulamayı karanlık moda geçir",
        tryPromptLight = "Uygulamayı aydınlık moda geçir",
        todayPill = "Bugün",
        greeting = { name -> "Merhaba $name. Ne otomatikleştirmek istediğini söyle ya da seni istediğin sayfaya götüreyim." },
        thinkingText = "Düşünüyor...",
        turnOnChip = "Aç",
        activeChip = "Aktif",
        editChip = "Düzenle",
        openingPageHeader = "SAYFA AÇILIYOR",
        themeUpdatedHeader = "TEMA GÜNCELLENDİ",
        goButton = "Git →",
        newSparkChip = "Yeni Spark",
        inputPlaceholder = "Sor veya bir Spark tarif et"
    )
    AppLanguage.ARABIC -> AssistantUiStrings(
        headerTitle = "مساعد Spark",
        readySubtitle = "جاهز للمساعدة",
        activeSubtitle = "يعرف Sparks وصفحاتك",
        clearChat = "مسح المحادثة",
        askPrefix = "اسأل ",
        askSuffix = "أي شيء",
        landingSubtitle = "تحدث لإنشاء Spark أو اطلب مني نقلك إلى الصفحة المناسبة.",
        tileCreateTitle = "إنشاء Spark",
        tileCreateSub = "صفه في جملة",
        tileCreatePrompt = "ذكّرني برسائل المواعيد النهائية",
        tileBuilderTitle = "فتح المنشئ",
        tileBuilderSub = "عدّل المسار مرئياً",
        tileNotebookTitle = "الدفتر",
        tileNotebookSub = "ملاحظاتك المحفوظة",
        tileHistoryTitle = "سجل التشغيل",
        tileHistorySub = "شاهد ما تم تشغيله",
        tryAskingHeader = "جرّب أن تسأل",
        tryPrompt1 = "لماذا فشل آخر Spark؟",
        tryPromptDark = "حوّل التطبيق إلى الوضع الداكن",
        tryPromptLight = "حوّل التطبيق إلى الوضع الفاتح",
        todayPill = "اليوم",
        greeting = { name -> "مرحباً $name. أخبرني بما تريد أتمتته، أو اطلب مني فتح أي صفحة." },
        thinkingText = "جاري التفكير...",
        turnOnChip = "تشغيل",
        activeChip = "نشط",
        editChip = "تعديل",
        openingPageHeader = "فتح الصفحة",
        themeUpdatedHeader = "تم تحديث المظهر",
        goButton = "انتقال ←",
        newSparkChip = "Spark جديد",
        inputPlaceholder = "اسأل أو صف Spark"
    )
    else -> AssistantUiStrings(
        headerTitle = "Spark Assistant",
        readySubtitle = "Ready to help",
        activeSubtitle = "Knows your Sparks and pages",
        clearChat = "Clear chat",
        askPrefix = "Ask ",
        askSuffix = "anything",
        landingSubtitle = "Chat to create a Spark, or ask me to take you to the right page.",
        tileCreateTitle = "Create a Spark",
        tileCreateSub = "Describe it in a sentence",
        tileCreatePrompt = "Remind me about deadline emails",
        tileBuilderTitle = "Open Builder",
        tileBuilderSub = "Edit a flow visually",
        tileNotebookTitle = "Notebook",
        tileNotebookSub = "Your saved notes",
        tileHistoryTitle = "Run history",
        tileHistorySub = "See what ran",
        tryAskingHeader = "TRY ASKING",
        tryPrompt1 = "Why did my last Spark fail?",
        tryPromptDark = "Switch the app to dark mode",
        tryPromptLight = "Switch the app to light mode",
        todayPill = "Today",
        greeting = { name -> "Hi $name. Tell me what to automate, or ask me to take you to any page." },
        thinkingText = "Thinking...",
        turnOnChip = "Turn on",
        activeChip = "Active",
        editChip = "Edit",
        openingPageHeader = "OPENING PAGE",
        themeUpdatedHeader = "THEME UPDATED",
        goButton = "Go →",
        newSparkChip = "New Spark",
        inputPlaceholder = "Ask or describe a Spark"
    )
}
