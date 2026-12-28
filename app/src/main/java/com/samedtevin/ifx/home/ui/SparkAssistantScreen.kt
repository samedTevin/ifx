package com.samedtevin.ifx.home.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.ai.AssistantConversation
import com.samedtevin.ifx.ai.IfxAssistantAction
import com.samedtevin.ifx.ai.IfxAssistantEngine
import com.samedtevin.ifx.ai.PersistedAssistantMessage
import com.samedtevin.ifx.ai.SparkAssistantStore
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.AppThemeMode
import com.samedtevin.ifx.data.IfxAiMode
import com.samedtevin.ifx.data.IfxAiVoicePreset
import com.samedtevin.ifx.data.UserPreferencesDataStore
import com.samedtevin.ifx.data.UserSessionPreferences
import com.samedtevin.ifx.data.local.RunExecutionStatus
import com.samedtevin.ifx.data.local.RunHistoryEntry
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private data class AssistantChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val action: IfxAssistantAction = IfxAssistantAction.None
) {
    /** The user has said something, but it is not known yet what. */
    val isBeingWrittenDown get() = isUser && text == HEARD

    companion object {
        const val HEARD = "…"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SparkAssistantScreen(
    ownerKey: String,
    userName: String,
    sparks: List<SparkRoutineItem>,
    runHistory: List<RunHistoryEntry>,
    isGuest: Boolean = false,
    isVoiceWelcomeDue: Boolean = false,
    onVoiceWelcomed: () -> Unit = {},
    onGuestLimitReached: () -> Unit = {},
    onBack: () -> Unit,
    onNavigateTab: (HomeNavTab) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit = {},
    onOpenNewSparkCreator: () -> Unit = {},
    onToggleSparkEnabled: (String, Boolean) -> Unit,
    onOpenSpark: (SparkRoutineItem) -> Unit,
    onOpenSparkInBuilder: (SparkRoutineItem) -> Unit,
    onDeleteSpark: (SparkRoutineItem) -> Unit,
    onRestoreSpark: (SparkRoutineItem) -> Unit,
    onRunSpark: (SparkRoutineItem) -> Unit,
    onAddGeneratedSpark: (SparkRoutineItem) -> Unit,
    /** Adds it without leaving the chat. Returns when it runs, in words. */
    onSaveGeneratedSpark: (SparkRoutineItem) -> String,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val isDark = LocalIfxIsDark.current
    val appLanguage = LocalIfxLanguage.current
    val layoutDir = if (appLanguage == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    val aStrings = remember(appLanguage) { assistantUiStringsFor(appLanguage) }
    val coroutineScope = rememberCoroutineScope()

    val initialSnapshot = remember(ownerKey) { SparkAssistantStore.ensureLoaded(context, ownerKey) }
    val storeSnapshot by remember(ownerKey) { SparkAssistantStore.snapshotFlow(ownerKey) }
        .collectAsState(initial = initialSnapshot)
    var conversations by remember(ownerKey) { mutableStateOf(storeSnapshot.conversations) }
    var activeConversationId by remember(ownerKey) { mutableStateOf(storeSnapshot.activeConversationId) }
    val messages = remember(ownerKey) {
        mutableStateListOf<AssistantChatMessage>().apply {
            val initialConv = initialSnapshot.conversations.firstOrNull { it.id == initialSnapshot.activeConversationId }
            initialConv?.messages?.forEach { m ->
                add(
                    AssistantChatMessage(
                        id = m.id,
                        isUser = m.isUser,
                        text = m.text,
                        action = SparkAssistantStore.decodeAction(m, sparks)
                    )
                )
            }
        }
    }
    val sessionPrefs by remember(context) {
        UserPreferencesDataStore.observePreferences(context)
    }.collectAsState(initial = UserSessionPreferences())
    val selectedAiMode = sessionPrefs.aiMode
    val selectedVoicePreset = sessionPrefs.aiVoicePreset
    var modePickerOpen by remember { mutableStateOf(false) }

    var inputText by remember { mutableStateOf("") }
    var activeLiveAssistantMsgId by remember { mutableStateOf<String?>(null) }
    var isThinking by remember { mutableStateOf(false) }
    var isBuildingSpark by remember { mutableStateOf(false) }
    var buildingStep by remember { mutableIntStateOf(1) }
    var isOfflineFallback by remember { mutableStateOf(false) }
    var recentlyCompleted by remember { mutableStateOf(false) }
    var statusActionNote by remember { mutableStateOf<String?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var headerMenuExpanded by remember { mutableStateOf(false) }
    var chatsSheetOpen by remember { mutableStateOf(false) }
    var pendingDeleteConversationId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(recentlyCompleted) {
        if (recentlyCompleted) {
            delay(2400L)
            recentlyCompleted = false
            statusActionNote = null
        }
    }

    fun hydrateMessagesFor(convId: String?) {
        messages.clear()
        val conv = conversations.firstOrNull { it.id == convId } ?: return
        conv.messages.forEach { m ->
            messages.add(
                AssistantChatMessage(
                    id = m.id,
                    isUser = m.isUser,
                    text = m.text,
                    action = SparkAssistantStore.decodeAction(m, sparks)
                )
            )
        }
    }

    LaunchedEffect(storeSnapshot) {
        conversations = storeSnapshot.conversations
        if (activeConversationId != storeSnapshot.activeConversationId) {
            activeConversationId = storeSnapshot.activeConversationId
            hydrateMessagesFor(storeSnapshot.activeConversationId)
        }
    }

    fun persistCurrentMessages(firstUserPrompt: String? = null) {
        val convId = activeConversationId ?: "conv_${System.currentTimeMillis()}".also {
            activeConversationId = it
        }
        val persistedMsgs = messages.filterNot { it.isBeingWrittenDown }.map { msg ->
            val encoded = SparkAssistantStore.encodeAction(msg.action)
            encoded.copy(
                id = msg.id,
                isUser = msg.isUser,
                text = msg.text
            )
        }
        val existing = conversations.firstOrNull { it.id == convId }
        val title = existing?.title?.takeIf { it.isNotBlank() && it != aStrings.newChatTitle }
            ?: firstUserPrompt?.trim()?.take(32)?.ifBlank { null }
            ?: aStrings.newChatTitle
        val updatedConv = AssistantConversation(
            id = convId,
            title = title,
            updatedAtMillis = System.currentTimeMillis(),
            messages = persistedMsgs
        )
        val nextList = listOf(updatedConv) + conversations.filterNot { it.id == convId }
        conversations = nextList
        SparkAssistantStore.save(context, ownerKey, nextList, convId)
    }

    fun replaceAction(messageId: String, action: IfxAssistantAction) {
        val index = messages.indexOfFirst { it.id == messageId }
        if (index < 0) return
        messages[index] = messages[index].copy(action = action)
        persistCurrentMessages()
    }

    fun startNewConversation(force: Boolean = false) {
        if (isThinking && !force) return
        activeConversationId = null
        activeLiveAssistantMsgId = null
        messages.clear()
        SparkAssistantStore.save(context, ownerKey, conversations, null)
    }

    fun deleteConversationById(targetId: String?, force: Boolean = false) {
        if (isThinking && !force) return
        activeLiveAssistantMsgId = null
        if (targetId == null) {
            messages.clear()
            SparkAssistantStore.save(context, ownerKey, conversations, null)
            return
        }
        val remaining = conversations.filterNot { it.id == targetId }
        conversations = remaining
        if (activeConversationId == targetId) {
            activeConversationId = null
            messages.clear()
        }
        SparkAssistantStore.save(context, ownerKey, remaining, activeConversationId)
    }

    fun joinLiveTranscript(existing: String, chunk: String): String {
        if (existing.isEmpty()) {
            return chunk.trimStart().replace(Regex("^[.,;:\\s]+"), "")
        }
        if (chunk.isEmpty()) return existing
        val prevLast = existing.last()
        val nextFirst = chunk.first()
        val needsSpace = !prevLast.isWhitespace() && !nextFirst.isWhitespace() && (
            prevLast in charArrayOf('.', '!', '?', ',', ':', ';') ||
                (prevLast.isLetterOrDigit() && nextFirst.isUpperCase())
            )
        return if (needsSpace) "$existing $chunk" else "$existing$chunk"
    }

    fun translateCurrentConversationTo(targetLang: AppLanguage) {
        val snapshot = messages.toList()
        if (snapshot.isEmpty()) return
        coroutineScope.launch {
            val translated = IfxAssistantEngine.translateConversationMessages(
                texts = snapshot.map { it.text },
                targetLanguage = targetLang
            ) ?: return@launch
            snapshot.forEachIndexed { idx, oldMsg ->
                val liveIdx = messages.indexOfFirst { it.id == oldMsg.id }
                val newText = translated.getOrNull(idx)
                if (liveIdx >= 0 && !newText.isNullOrBlank() && messages[liveIdx].text == oldMsg.text) {
                    messages[liveIdx] = messages[liveIdx].copy(text = newText)
                }
            }
            persistCurrentMessages()
        }
    }

    val liveVoice = rememberIfxLiveAssistantController(
        userName = userName,
        appLanguage = appLanguage,
        sparks = sparks,
        aiMode = selectedAiMode,
        voicePreset = selectedVoicePreset,
        shouldGreetOnConnect = isVoiceWelcomeDue,
        onGreeted = onVoiceWelcomed,
        earlierMessages = { messages.filterNot { it.isBeingWrittenDown }.map { Triple(it.id, it.isUser, it.text) } },
        onUserSpoke = { id ->
            activeLiveAssistantMsgId = null
            messages.add(AssistantChatMessage(id = id, isUser = true, text = AssistantChatMessage.HEARD))
        },
        onUserWords = { id, words ->
            // It is gone if the chat was cleared in the meantime.
            val index = messages.indexOfLast { it.id == id }
            if (index >= 0) {
                if (words.isEmpty()) messages.removeAt(index) else messages[index] = messages[index].copy(text = words)
                persistCurrentMessages(firstUserPrompt = messages.firstOrNull { it.isUser && !it.isBeingWrittenDown }?.text)
            }
        },
        onAssistantTranscriptChunk = { chunk ->
            val existingIdx = activeLiveAssistantMsgId?.let { id -> messages.indexOfLast { it.id == id } } ?: -1
            if (existingIdx >= 0) {
                val prev = messages[existingIdx]
                messages[existingIdx] = prev.copy(text = joinLiveTranscript(prev.text, chunk))
            } else {
                val newId = "live_a_${System.currentTimeMillis()}"
                activeLiveAssistantMsgId = newId
                messages.add(AssistantChatMessage(id = newId, isUser = false, text = chunk.trimStart()))
            }
        },
        onActionExecuted = { action, label ->
            val existingIdx = activeLiveAssistantMsgId?.let { id -> messages.indexOfLast { it.id == id } } ?: -1
            if (existingIdx >= 0) {
                val prev = messages[existingIdx]
                messages[existingIdx] = prev.copy(action = action)
            } else {
                val newId = "live_act_${System.currentTimeMillis()}"
                activeLiveAssistantMsgId = newId
                messages.add(
                    AssistantChatMessage(
                        id = newId,
                        isUser = false,
                        text = "",
                        action = action
                    )
                )
            }
            statusActionNote = when (action) {
                is IfxAssistantAction.OpenPage -> "${aStrings.openingPrefix} ${localizedAssistantActionLabel(action, appLanguage)}"
                is IfxAssistantAction.OpenSpark -> "${aStrings.openingPrefix} ${localizedAssistantActionLabel(action, appLanguage)}"
                is IfxAssistantAction.DeleteSpark ->
                    IfxText.SPARK_DELETED.of(appLanguage, localizedAssistantActionLabel(action, appLanguage))
                is IfxAssistantAction.ShowSparkCard -> localizedAssistantActionLabel(action, appLanguage)
                else -> label
            }
            recentlyCompleted = true
            persistCurrentMessages()
        },
        onSetThemeMode = onSetThemeMode,
        onNavigateTab = onNavigateTab,
        onOpenNewSparkCreator = onOpenNewSparkCreator,
        onToggleSparkEnabled = onToggleSparkEnabled,
        onOpenSpark = onOpenSpark,
        onOpenSparkInBuilder = onOpenSparkInBuilder,
        onDeleteSpark = onDeleteSpark,
        onRunSpark = onRunSpark,
        onSetLanguage = onSetLanguage,
        onTranslateConversation = { targetLang -> translateCurrentConversationTo(targetLang) },
        onClearConversation = { deleteConversationById(activeConversationId, force = true) },
        onStartNewChat = { startNewConversation(force = true) },
        onCloseAssistant = { onBack() },
        onCloseApp = { (context as? Activity)?.finishAffinity() },
        onSessionEnded = {
            activeLiveAssistantMsgId = null
            if (messages.isNotEmpty()) {
                val firstUser = messages.firstOrNull { it.isUser && !it.isBeingWrittenDown }?.text
                persistCurrentMessages(firstUserPrompt = firstUser)
            }
        }
    )
    val isListening = liveVoice.isListening || liveVoice.isConnecting
    val headerLogoState = when {
        isListening || isThinking || isBuildingSpark -> IfxAiLogoState.THINKING
        isOfflineFallback -> IfxAiLogoState.OFFLINE
        recentlyCompleted -> IfxAiLogoState.DONE
        else -> IfxAiLogoState.IDLE
    }

    fun sendPrompt(raw: String, minThinkingMs: Long = 1250L) {
        liveVoice.stopLiveVoice()
        val clean = raw.trim()
        if (clean.isBlank() || isThinking) return
        if (isGuest) {
            val totalGuestMsgs = conversations.sumOf { conv -> conv.messages.count { it.isUser } }
            val currentUnsaved = if (activeConversationId == null) messages.count { it.isUser } else 0
            if (totalGuestMsgs + currentUnsaved >= 2) {
                onGuestLimitReached()
                return
            }
        }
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
        val historySnapshot = messages.map { it.isUser to it.text }
        val sparkToConfirm = (messages.lastOrNull()?.action as? IfxAssistantAction.DeleteSpark)?.spark
        messages.add(
            AssistantChatMessage(
                id = "u_${System.currentTimeMillis()}",
                isUser = true,
                text = clean
            )
        )
        persistCurrentMessages(firstUserPrompt = clean)
        inputText = ""
        val lowerClean = clean.lowercase()
        val looksLikeSparkBuild = lowerClean.contains("remind") || lowerClean.contains("every ") ||
            lowerClean.contains("create a spark") || lowerClean.contains("automate") ||
            lowerClean.contains("schedule") || lowerClean.contains("hatırlat") || lowerClean.contains("oluştur")
        isThinking = true
        isBuildingSpark = looksLikeSparkBuild
        buildingStep = 1
        isOfflineFallback = false
        statusActionNote = null
        activeJob = coroutineScope.launch {
            val started = System.currentTimeMillis()
            val stepTicker = if (looksLikeSparkBuild) {
                launch {
                    delay(420L)
                    buildingStep = 2
                    delay(520L)
                    buildingStep = 3
                }
            } else {
                null
            }
            var reply = IfxAssistantEngine.respond(
                userMessage = clean,
                sparks = sparks,
                runHistory = runHistory,
                appLanguage = appLanguage,
                recentHistory = historySnapshot,
                aiMode = selectedAiMode
            )
            val elapsed = System.currentTimeMillis() - started
            if (elapsed < minThinkingMs) {
                delay(minThinkingMs - elapsed)
            }
            stepTicker?.cancel()
            isThinking = false
            isBuildingSpark = false
            activeJob = null
            isOfflineFallback = !reply.generatedByGemini && !reply.blockedByGuardrail
            recentlyCompleted = !isOfflineFallback
            when (val act = reply.action) {
                is IfxAssistantAction.SwitchTheme -> {
                    onSetThemeMode(act.mode)
                    statusActionNote = localizedAssistantActionLabel(act, appLanguage)
                }
                is IfxAssistantAction.SwitchLanguage -> {
                    onSetLanguage(act.language)
                    translateCurrentConversationTo(act.language)
                    statusActionNote = act.language.nativeName
                }
                is IfxAssistantAction.OpenPage -> {
                    statusActionNote = "${aStrings.openingPrefix} ${localizedAssistantActionLabel(act, appLanguage)}"
                }
                is IfxAssistantAction.OpenSpark -> {
                    statusActionNote = "${aStrings.openingPrefix} ${localizedAssistantActionLabel(act, appLanguage)}"
                }
                is IfxAssistantAction.ShowSparkCard -> if (act.isNewlyCreated) {
                    reply = reply.copy(text = "${reply.text}\n${onSaveGeneratedSpark(act.spark)}")
                }
                is IfxAssistantAction.RunSpark -> {
                    onRunSpark(act.spark)
                    statusActionNote = localizedAssistantActionLabel(act, appLanguage)
                }
                is IfxAssistantAction.DeleteSpark -> if (act.spark.id == sparkToConfirm?.id) {
                    // They were asked about it just before, and agreed.
                    onDeleteSpark(act.spark)
                    // The card moves down to the answer.
                    messages.lastOrNull { it.action is IfxAssistantAction.DeleteSpark }?.let { replaceAction(it.id, IfxAssistantAction.None) }
                    val text = IfxText.SPARK_DELETED.of(appLanguage, localizedAssistantActionLabel(act, appLanguage))
                    reply = reply.copy(text = text)
                    statusActionNote = text
                }
                IfxAssistantAction.ClearConversation -> {
                    deleteConversationById(activeConversationId, force = true)
                    statusActionNote = localizedAssistantActionLabel(act, appLanguage)
                }
                IfxAssistantAction.StartNewChat -> {
                    startNewConversation(force = true)
                    statusActionNote = localizedAssistantActionLabel(act, appLanguage)
                }
                IfxAssistantAction.CloseAssistant -> {
                    statusActionNote = localizedAssistantActionLabel(act, appLanguage)
                    coroutineScope.launch {
                        delay(500L)
                        onBack()
                    }
                }
                IfxAssistantAction.CloseApp -> {
                    statusActionNote = localizedAssistantActionLabel(act, appLanguage)
                    coroutineScope.launch {
                        delay(650L)
                        (context as? Activity)?.finishAffinity()
                    }
                }
                IfxAssistantAction.StopVoiceSession -> {
                    liveVoice.stopLiveVoice()
                    statusActionNote = localizedAssistantActionLabel(act, appLanguage)
                }
                else -> Unit
            }
            if (reply.action !is IfxAssistantAction.ClearConversation && reply.action !is IfxAssistantAction.StartNewChat) {
                messages.add(
                    AssistantChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        isUser = false,
                        text = reply.text,
                        action = reply.action
                    )
                )
                persistCurrentMessages(firstUserPrompt = clean)
            }
        }
    }

    fun startCreateSparkConversation() {
        if (isThinking) return
        if (messages.isEmpty()) {
            messages.add(
                AssistantChatMessage(
                    id = "create_intro_${System.currentTimeMillis()}",
                    isUser = false,
                    text = aStrings.createSparkIntro
                )
            )
            persistCurrentMessages(firstUserPrompt = aStrings.tileCreateTitle)
        } else {
            onOpenNewSparkCreator()
        }
    }

    LaunchedEffect(messages.size, isThinking, isListening) {
        if (messages.isNotEmpty()) {
            val targetIdx = if (isThinking) messages.size else messages.lastIndex
            listState.animateScrollToItem(targetIdx.coerceAtLeast(0))
        }
    }
    LaunchedEffect(messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty() && isListening) {
            listState.scrollToItem(messages.lastIndex)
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
            // 1. Pixel-Exact State-Driven `ifx AI` Header Bar (44dp height, 20dp side padding, 12dp gaps)
            val specInk = Color(0xFF0B0B0C)
            val specLime = Color(0xFFC6FF3D)
            val specMuted = if (isDark) Color(0xFF9CA3AF) else Color(0xFF4B5543)
            val headerOutline = if (isDark) borderCol else specInk
            val isBusy = isThinking || isListening

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Back button: 44dp circle, white, 2dp black border, line left arrow (stroke 2.5dp)
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = surfaceBg,
                        border = BorderStroke(2.dp, headerOutline),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            HeaderBackArrowGlyph(tint = fg, modifier = Modifier.size(18.dp))
                        }
                    }

                    // 2. Logo: 40dp `ifx` rounded square with live state badge
                    IfxAiLogoBadge(
                        size = 40.dp,
                        state = headerLogoState,
                        compactBadge = true,
                        isDark = isDark
                    )

                    // 3. Title & dynamic status stacked + 220dp Menu Open card
                    Box(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !isBusy) { headerMenuExpanded = !headerMenuExpanded }
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "ifx AI",
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    lineHeight = 20.sp,
                                    letterSpacing = (-0.5).sp,
                                    color = fg
                                )
                                if (!isBusy && !isOfflineFallback) {
                                    HeaderChevronGlyph(
                                        pointingUp = headerMenuExpanded,
                                        tint = fg,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                when {
                                    isListening -> {
                                        HeaderWaveformGlyph(tint = fg, modifier = Modifier.size(width = 18.dp, height = 12.dp))
                                        Text(
                                            text = aStrings.listeningStatus,
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = specMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    isBuildingSpark -> {
                                        HeaderSpinnerArcGlyph(tint = fg, modifier = Modifier.size(12.dp))
                                        Text(
                                            text = aStrings.buildingStepStatus(buildingStep),
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = specMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    isThinking -> {
                                        HeaderThreeDotsGlyph(tint = fg, modifier = Modifier.size(width = 16.dp, height = 8.dp))
                                        Text(
                                            text = aStrings.thinkingStatus,
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = specMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    isOfflineFallback -> {
                                        HeaderDashedRingGlyph(tint = specMuted, modifier = Modifier.size(12.dp))
                                        Text(
                                            text = aStrings.offlineStatus,
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = specMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    recentlyCompleted -> {
                                        HeaderRightArrowGlyph(tint = fg, modifier = Modifier.size(12.dp))
                                        Text(
                                            text = statusActionNote ?: aStrings.doneStatus,
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = specMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    else -> {
                                        // Ready: small black dot with lime ring
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(specLime)
                                                .padding(2.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
                                                    .background(specInk)
                                            )
                                        }
                                        Text(
                                            text = aStrings.readySubtitle,
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = specMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // 7. MENU OPEN: 220dp wide card, 2dp black border, soft shadow, 46dp rows
                        DropdownMenu(
                            expanded = headerMenuExpanded,
                            onDismissRequest = { headerMenuExpanded = false },
                            containerColor = surfaceBg,
                            border = BorderStroke(2.dp, headerOutline),
                            shape = RoundedCornerShape(20.dp),
                            shadowElevation = 10.dp,
                            modifier = Modifier.widthIn(min = 220.dp)
                        ) {
                            DropdownMenuItem(
                                modifier = Modifier.height(46.dp),
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        AssistantNewChatGlyph(tint = fg, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = aStrings.newChatTitle,
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            color = fg
                                        )
                                    }
                                },
                                onClick = {
                                    headerMenuExpanded = false
                                    startNewConversation()
                                    liveVoice.onChatChanged()
                                }
                            )
                            HorizontalDivider(color = if (isDark) borderCol else Color(0xFFE4E9DA))
                            DropdownMenuItem(
                                modifier = Modifier.height(46.dp),
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SparkGlyphVector(
                                            iconKind = SparkIconKind.CLOCK_TRIGGER,
                                            tint = fg,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = aStrings.chatHistoryItem,
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.5.sp,
                                            color = fg
                                        )
                                    }
                                },
                                onClick = {
                                    headerMenuExpanded = false
                                    chatsSheetOpen = true
                                }
                            )
                            HorizontalDivider(color = if (isDark) borderCol else Color(0xFFE4E9DA))
                            DropdownMenuItem(
                                modifier = Modifier.height(46.dp),
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SparkGlyphVector(
                                            iconKind = SparkIconKind.NOTEBOOK_PAGE,
                                            tint = fg,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = aStrings.tileNotebookPrompt,
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.5.sp,
                                            color = fg
                                        )
                                    }
                                },
                                onClick = {
                                    headerMenuExpanded = false
                                    onNavigateTab(HomeNavTab.NOTEBOOK)
                                }
                            )
                            HorizontalDivider(color = if (isDark) borderCol else Color(0xFFE4E9DA))
                            DropdownMenuItem(
                                modifier = Modifier.height(46.dp),
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        AssistantTrashGlyph(tint = fg, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = aStrings.clearConversationItem,
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.5.sp,
                                            color = fg
                                        )
                                    }
                                },
                                onClick = {
                                    headerMenuExpanded = false
                                    if (messages.isNotEmpty()) {
                                        pendingDeleteConversationId = activeConversationId ?: ""
                                    } else {
                                        Toast.makeText(context, aStrings.noSavedChats, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                    }

                    // 4. Right Action Button: 44dp circle changing by state
                    when {
                        isBusy -> {
                            Surface(
                                onClick = {
                                    activeJob?.cancel()
                                    activeJob = null
                                    isThinking = false
                                    isBuildingSpark = false
                                    liveVoice.stopLiveVoice()
                                },
                                shape = CircleShape,
                                color = specInk,
                                border = if (isDark) BorderStroke(1.5.dp, borderCol) else null,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(specLime)
                                    )
                                }
                            }
                        }
                        isOfflineFallback -> {
                            Surface(
                                onClick = { isOfflineFallback = false },
                                shape = CircleShape,
                                color = specLime,
                                border = BorderStroke(2.dp, specInk),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    HeaderRefreshGlyph(tint = specInk, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        else -> {
                            Surface(
                                onClick = { startNewConversation(); liveVoice.onChatChanged() },
                                shape = CircleShape,
                                color = surfaceBg,
                                border = BorderStroke(2.dp, headerOutline),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    AssistantNewChatGlyph(tint = fg, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }

                // Under-bar progress row: 3-segment bar (Building) OR 4dp track (Thinking)
                if (isBuildingSpark) {
                    AssistantBuildingProgressBar(
                        completedSteps = buildingStep.coerceIn(1, 3),
                        isDark = isDark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 6.dp)
                    )
                } else if (isThinking) {
                    AssistantThinkingProgressBar(
                        isDark = isDark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 6.dp)
                    )
                }

                // Offline 40dp full-width black pill banner
                if (isOfflineFallback) {
                    Surface(
                        shape = CircleShape,
                        color = specInk,
                        border = if (isDark) BorderStroke(1.dp, borderCol) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .height(40.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(specLime),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("!", fontWeight = FontWeight.Black, fontSize = 13.sp, color = specInk)
                            }
                            Text(
                                text = aStrings.offlineBannerText,
                                fontFamily = Inter,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
                    // Display Headline: "Ask [ifx] / anything" (structured cleanly in every language)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (aStrings.askPrefix.isNotEmpty()) {
                            Text(
                                text = aStrings.askPrefix,
                                fontFamily = Inter,
                                fontWeight = FontWeight.Black,
                                fontSize = 38.sp,
                                lineHeight = 42.sp,
                                letterSpacing = (-1.3).sp,
                                color = fg,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
                                fontSize = 36.sp,
                                lineHeight = 40.sp,
                                letterSpacing = (-1.1).sp,
                                color = IfxBlack,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        if (aStrings.askAfterPill.isNotEmpty()) {
                            Text(
                                text = aStrings.askAfterPill,
                                fontFamily = Inter,
                                fontWeight = FontWeight.Black,
                                fontSize = 38.sp,
                                lineHeight = 42.sp,
                                letterSpacing = (-1.3).sp,
                                color = fg,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = aStrings.askSuffix,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Black,
                        fontSize = 38.sp,
                        lineHeight = 42.sp,
                        letterSpacing = (-1.3).sp,
                        color = fg,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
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

                    // 2x2 Action Tiles — all open a brief conversational flow + loading bubble before navigating!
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
                            onClick = { startCreateSparkConversation() },
                            modifier = Modifier.weight(1f)
                        )
                        AssistantTileCard(
                            title = aStrings.tileBuilderTitle,
                            subtitle = aStrings.tileBuilderSub,
                            isLime = true,
                            iconKind = SparkIconKind.HABIT_ROUTINE,
                            isDarkApp = isDark,
                            onClick = { sendPrompt(aStrings.tileBuilderPrompt) },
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
                            onClick = { sendPrompt(aStrings.tileNotebookPrompt) },
                            modifier = Modifier.weight(1f)
                        )
                        AssistantTileCard(
                            title = aStrings.tileHistoryTitle,
                            subtitle = aStrings.tileHistorySub,
                            isLime = false,
                            iconKind = SparkIconKind.CLOCK_TRIGGER,
                            isDarkApp = isDark,
                            onClick = { sendPrompt(aStrings.tileHistoryPrompt) },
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
                            if (msg.text.isNotBlank()) {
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
                            }

                            when (val act = msg.action) {
                                is IfxAssistantAction.ShowSparkCard -> {
                                    val savedSpark = sparks.firstOrNull { it.id == act.spark.id }
                                    // One that has been deleted since is not active, whatever it was when it was made.
                                    val liveSpark = savedSpark ?: act.spark.copy(enabled = false)
                                    AssistantSparkActionCard(
                                        spark = liveSpark,
                                        appLanguage = appLanguage,
                                        turnOnLabel = if (liveSpark.enabled) aStrings.activeChip else aStrings.turnOnChip,
                                        editLabel = aStrings.editChip,
                                        onTurnOnClick = {
                                            if (savedSpark == null) {
                                                onAddGeneratedSpark(liveSpark.copy(enabled = true))
                                            } else {
                                                onToggleSparkEnabled(liveSpark.id, !liveSpark.enabled)
                                            }
                                        },
                                        onEditClick = {
                                            if (savedSpark == null) {
                                                onAddGeneratedSpark(liveSpark.copy(enabled = true))
                                            } else {
                                                onOpenSparkInBuilder(liveSpark)
                                            }
                                        }
                                    )
                                }

                                is IfxAssistantAction.OpenPage -> {
                                    AssistantNavigationPillCard(
                                        openingLabel = aStrings.openingPageHeader,
                                        pageTitle = localizedAssistantActionLabel(act, appLanguage),
                                        goLabel = aStrings.goButton,
                                        isDarkApp = isDark,
                                        onGoClick = { onNavigateTab(act.tab) }
                                    )
                                }

                                is IfxAssistantAction.SwitchTheme -> {
                                    AssistantNavigationPillCard(
                                        openingLabel = aStrings.themeUpdatedHeader,
                                        pageTitle = localizedAssistantActionLabel(act, appLanguage),
                                        goLabel = "✓",
                                        isDarkApp = isDark,
                                        onGoClick = { onSetThemeMode(act.mode) }
                                    )
                                }

                                is IfxAssistantAction.SwitchLanguage -> {
                                    AssistantNavigationPillCard(
                                        openingLabel = aStrings.languageUpdatedHeader,
                                        pageTitle = localizedAssistantActionLabel(act, appLanguage),
                                        goLabel = "✓",
                                        isDarkApp = isDark,
                                        onGoClick = { onSetLanguage(act.language) }
                                    )
                                }

                                is IfxAssistantAction.OpenSpark -> {
                                    AssistantNavigationPillCard(
                                        openingLabel = IfxText.OPENING_SPARK_HEADER.of(appLanguage),
                                        pageTitle = localizedAssistantActionLabel(act, appLanguage),
                                        goLabel = aStrings.goButton,
                                        isDarkApp = isDark,
                                        onGoClick = { onOpenSpark(act.spark) }
                                    )
                                }

                                is IfxAssistantAction.RunSpark -> {
                                    val run = runHistory.firstOrNull { it.sparkId == act.spark.id && it.timestampMillis >= act.startedAtMillis }
                                    AssistantNavigationPillCard(
                                        openingLabel = when (run?.status) {
                                            null -> IfxText.SPARK_STARTED_HEADER.of(appLanguage)
                                            RunExecutionStatus.FAILED -> IfxText.FAILED.of(appLanguage)
                                            else -> aStrings.doneStatus.uppercase()
                                        },
                                        pageTitle = localizedAssistantActionLabel(act, appLanguage),
                                        goLabel = aStrings.goButton,
                                        isDarkApp = isDark,
                                        onGoClick = { onOpenSpark(act.spark) }
                                    )
                                }

                                is IfxAssistantAction.DeleteSpark -> {
                                    val swipeStrings = swipeStringsFor(appLanguage)
                                    val exists = sparks.any { it.id == act.spark.id }
                                    AssistantNavigationPillCard(
                                        openingLabel = (if (exists) IfxText.DELETE_SPARK_HEADER else IfxText.SPARK_DELETED_HEADER).of(appLanguage),
                                        pageTitle = localizedAssistantActionLabel(act, appLanguage),
                                        goLabel = if (exists) swipeStrings.delete else swipeStrings.undoButton,
                                        isDarkApp = isDark,
                                        // Only the button deletes, so that it does not happen by accident.
                                        onCardClick = {},
                                        onGoClick = {
                                            if (exists) {
                                                onDeleteSpark(act.spark)
                                            } else {
                                                onRestoreSpark(act.spark)
                                                // Not the question again: it is one of their Sparks like before.
                                                replaceAction(msg.id, IfxAssistantAction.ShowSparkCard(act.spark))
                                            }
                                        }
                                    )
                                }

                                IfxAssistantAction.ClearConversation,
                                IfxAssistantAction.StartNewChat,
                                IfxAssistantAction.CloseAssistant,
                                IfxAssistantAction.CloseApp,
                                IfxAssistantAction.StopVoiceSession -> {
                                    AssistantNavigationPillCard(
                                        openingLabel = aStrings.doneStatus.uppercase(),
                                        pageTitle = localizedAssistantActionLabel(act, appLanguage),
                                        goLabel = "✓",
                                        isDarkApp = isDark,
                                        onGoClick = {}
                                    )
                                }

                                IfxAssistantAction.None -> Unit
                            }
                        }
                    }

                    // Animated 3-dot AI Typing Bubble while generating/loading
                    if (isThinking) {
                        item(key = "ai_typing_bubble") {
                            AssistantTypingBubble(
                                surfaceBg = surfaceBg,
                                borderCol = borderCol,
                                isDark = isDark
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(6.dp)) }
                }

                // Quick action chips above composer (44dp minimum tap targets)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onOpenNewSparkCreator,
                        shape = CircleShape,
                        color = IfxBlack,
                        border = if (isDark) BorderStroke(1.dp, Color(0xFF2E3631)) else null,
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = "✦ ${aStrings.newSparkChip}",
                                fontFamily = Inter,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = IfxLime,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        onClick = { onNavigateTab(HomeNavTab.BUILDER) },
                        shape = CircleShape,
                        color = surfaceBg,
                        border = BorderStroke(1.dp, borderCol),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = aStrings.tileBuilderTitle,
                                fontFamily = Inter,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = fg,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        onClick = { onNavigateTab(HomeNavTab.NOTEBOOK) },
                        shape = CircleShape,
                        color = surfaceBg,
                        border = BorderStroke(1.dp, borderCol),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = aStrings.tileNotebookTitle,
                                fontFamily = Inter,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = fg,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        onClick = { onNavigateTab(HomeNavTab.PROFILE) },
                        shape = CircleShape,
                        color = surfaceBg,
                        border = BorderStroke(1.dp, borderCol),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = stringsForLanguage(appLanguage).navProfile,
                                fontFamily = Inter,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = fg,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2b. Live Gemini voice listening / status strip
            IfxVoiceStatusStrip(
                isListening = isListening,
                statusHint = liveVoice.statusHint,
                isDark = isDark,
                micLevel = liveVoice.micLevel,
                isSpeaking = liveVoice.isModelSpeaking,
                onStop = { liveVoice.stopLiveVoice() },
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
            )
            if (isListening && liveVoice.continuesChat) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = IfxText.CONTINUES_CHAT.of(appLanguage),
                        fontFamily = Inter,
                        fontSize = 12.sp,
                        color = fg.copy(alpha = 0.7f),
                        modifier = Modifier.weight(1f)
                    )
                    IfxChoiceChip(text = "+ ${aStrings.newChatTitle}", isSelected = false, isDark = isDark) {
                        startNewConversation(force = true)
                        liveVoice.onChatChanged()
                    }
                }
            }

            // 3. Two-Row Message Composer Box: Text field on top (48dp), [Model] [Mic] ... [Send] below
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = surfaceBg,
                shadowElevation = 4.dp,
                border = BorderStroke(
                    width = 2.dp,
                    color = if (isListening) IfxLime else if (isDark) Color(0xFF343B36) else IfxBlack
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Top row: 48dp text input field
                    BasicTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (inputText.isNotBlank() && !isThinking) {
                                    sendPrompt(inputText)
                                }
                            }
                        ),
                        textStyle = TextStyle(
                            fontFamily = Inter,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.5.sp,
                            color = fg
                        ),
                        cursorBrush = SolidColor(if (isDark) IfxLime else IfxBlack),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (inputText.isEmpty()) {
                                    Text(
                                        text = aStrings.inputPlaceholder,
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.5.sp,
                                        color = if (isDark) Color(0xFF9CA8A0) else Color(0xFF4B5543),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onPreviewKeyEvent { keyEvent ->
                                val isEnter = keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter
                                if (isEnter && keyEvent.type == KeyEventType.KeyUp) {
                                    if (inputText.isNotBlank() && !isThinking) {
                                        sendPrompt(inputText)
                                    }
                                    true
                                } else {
                                    isEnter && keyEvent.type == KeyEventType.KeyDown
                                }
                            }
                    )

                    // Second row: [Model button] [Mic] ....... [Send]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IfxComposerModelButton(
                            selectedMode = selectedAiMode,
                            appLanguage = appLanguage,
                            isDark = isDark,
                            enabled = !isThinking,
                            onClick = { modePickerOpen = true }
                        )

                        IfxVoiceMicButton(
                            isListening = isListening,
                            isDark = isDark,
                            size = 44.dp,
                            enabled = !isThinking,
                            onClick = { liveVoice.toggleLiveVoice() }
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (isDark) IfxLime else IfxBlack)
                                .clickable(enabled = inputText.isNotBlank() && !isThinking) {
                                    sendPrompt(inputText)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            AssistantUpArrowGlyph(
                                tint = if (isDark) IfxBlack else IfxLime,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Mode & Voice Persona Selector Sheet (Auto / ifx Pulse / ifx Flow / locked ifx Core + Woman/Man Voices)
        if (modePickerOpen) {
            IfxAiModeAndVoiceSheet(
                selectedMode = selectedAiMode,
                selectedVoice = selectedVoicePreset,
                appLanguage = appLanguage,
                isDark = isDark,
                onSelectMode = { chosenMode ->
                    if (!chosenMode.isLocked) {
                        coroutineScope.launch {
                            UserPreferencesDataStore.setAiMode(context, chosenMode)
                        }
                        if (isListening) {
                            liveVoice.stopLiveVoice()
                        }
                    }
                },
                onSelectVoice = { chosenVoice ->
                    coroutineScope.launch {
                        UserPreferencesDataStore.setAiVoicePreset(context, chosenVoice)
                    }
                    if (isListening) {
                        liveVoice.stopLiveVoice()
                    }
                },
                onDismiss = { modePickerOpen = false }
            )
        }

        // Saved Conversations Management Bottom Sheet (switch, create, or delete any chat)
        if (chatsSheetOpen) {
            ModalBottomSheet(
                onDismissRequest = { chatsSheetOpen = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = surfaceBg,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = aStrings.conversationsTitle,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = fg
                        )
                        Surface(
                            onClick = {
                                chatsSheetOpen = false
                                startNewConversation()
                                liveVoice.onChatChanged()
                            },
                            shape = CircleShape,
                            color = if (isDark) IfxLime else IfxBlack
                        ) {
                            Text(
                                text = "+ ${aStrings.newChatTitle}",
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp,
                                color = if (isDark) IfxBlack else IfxLime,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (conversations.isEmpty()) {
                        Text(
                            text = aStrings.noSavedChats,
                            fontFamily = Inter,
                            fontSize = 14.sp,
                            color = subFg,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            conversations.forEach { conv ->
                                val isSelected = conv.id == activeConversationId
                                Surface(
                                    onClick = {
                                        chatsSheetOpen = false
                                        activeConversationId = conv.id
                                        hydrateMessagesFor(conv.id)
                                        liveVoice.onChatChanged()
                                        SparkAssistantStore.save(context, ownerKey, conversations, conv.id)
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isSelected) {
                                        if (isDark) Color(0xFF1F2721) else Color(0xFFF3FAE4)
                                    } else {
                                        if (isDark) Color(0xFF1B201D) else Color(0xFFF8F9FA)
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.4.dp else 1.dp,
                                        color = if (isSelected) {
                                            if (isDark) IfxLime else IfxBlack
                                        } else {
                                            borderCol
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) IfxLime else borderCol)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = conv.title,
                                                fontFamily = Inter,
                                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                fontSize = 14.5.sp,
                                                color = fg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${conv.messages.size} ${aStrings.messagesWord}",
                                                fontFamily = Inter,
                                                fontSize = 12.sp,
                                                color = subFg
                                            )
                                        }
                                        Surface(
                                            onClick = { pendingDeleteConversationId = conv.id },
                                            shape = CircleShape,
                                            color = if (isDark) Color(0xFF281719) else Color(0xFFFEF2F2),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isDark) Color(0xFF4A2528) else Color(0xFFFECACA)
                                            ),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                AssistantTrashGlyph(
                                                    tint = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626),
                                                    modifier = Modifier.size(15.dp)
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
        }

        if (pendingDeleteConversationId != null) {
            AlertDialog(
                onDismissRequest = { pendingDeleteConversationId = null },
                containerColor = surfaceBg,
                titleContentColor = fg,
                textContentColor = subFg,
                shape = RoundedCornerShape(24.dp),
                title = {
                    Text(
                        text = aStrings.clearDialogTitle,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = fg
                    )
                },
                text = {
                    Text(
                        text = aStrings.clearDialogMessage,
                        fontFamily = Inter,
                        fontSize = 14.5.sp,
                        lineHeight = 20.sp,
                        color = subFg
                    )
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteConversationId = null }) {
                        Text(
                            text = aStrings.clearDialogCancel,
                            fontFamily = Inter,
                            fontWeight = FontWeight.SemiBold,
                            color = subFg
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val target = pendingDeleteConversationId?.ifBlank { null }
                            pendingDeleteConversationId = null
                            deleteConversationById(target)
                            liveVoice.onChatChanged()
                        }
                    ) {
                        Text(
                            text = aStrings.clearDialogConfirm,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun AssistantBuildingProgressBar(
    completedSteps: Int,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val activeColor = if (isDark) Color(0xFFC6FF3D) else Color(0xFF0B0B0C)
    val inactiveColor = if (isDark) Color(0xFF262D28) else Color(0xFFD5DBC8)
    Row(
        modifier = modifier.height(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        repeat(3) { idx ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(if (idx < completedSteps) activeColor else inactiveColor)
            )
        }
    }
}

@Composable
private fun HeaderBackArrowGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = 2.5.dp.toPx()
        val cy = size.height / 2f
        drawLine(tint, Offset(size.width * 0.84f, cy), Offset(size.width * 0.18f, cy), strokeWidth = s, cap = StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.44f, size.height * 0.22f), Offset(size.width * 0.16f, cy), strokeWidth = s, cap = StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.44f, size.height * 0.78f), Offset(size.width * 0.16f, cy), strokeWidth = s, cap = StrokeCap.Round)
    }
}

@Composable
private fun HeaderRightArrowGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = 2.dp.toPx()
        val cy = size.height / 2f
        drawLine(tint, Offset(size.width * 0.14f, cy), Offset(size.width * 0.84f, cy), strokeWidth = s, cap = StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.56f, size.height * 0.22f), Offset(size.width * 0.86f, cy), strokeWidth = s, cap = StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.56f, size.height * 0.78f), Offset(size.width * 0.86f, cy), strokeWidth = s, cap = StrokeCap.Round)
    }
}

@Composable
private fun HeaderChevronGlyph(pointingUp: Boolean, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = 2.2.dp.toPx()
        val p = Path().apply {
            if (pointingUp) {
                moveTo(size.width * 0.16f, size.height * 0.68f)
                lineTo(size.width * 0.50f, size.height * 0.32f)
                lineTo(size.width * 0.84f, size.height * 0.68f)
            } else {
                moveTo(size.width * 0.16f, size.height * 0.34f)
                lineTo(size.width * 0.50f, size.height * 0.70f)
                lineTo(size.width * 0.84f, size.height * 0.34f)
            }
        }
        drawPath(p, color = tint, style = Stroke(width = s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun HeaderWaveformGlyph(tint: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase"
    )
    Canvas(modifier = modifier) {
        val s = 2.dp.toPx()
        val baseHeights = listOf(0.45f, 0.85f, 1.0f, 0.75f, 0.45f)
        val step = size.width / 5f
        baseHeights.forEachIndexed { idx, base ->
            val mod = (0.65f + 0.35f * sin(phase + idx * 0.9f)).coerceIn(0.35f, 1f)
            val halfH = (size.height * base * mod) / 2f
            val x = step * idx + step / 2f
            drawLine(tint, Offset(x, size.height / 2f - halfH), Offset(x, size.height / 2f + halfH), strokeWidth = s, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun HeaderThreeDotsGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = 2.dp.toPx()
        val cy = size.height / 2f
        val xs = listOf(size.width * 0.18f, size.width * 0.50f, size.width * 0.82f)
        xs.forEach { x -> drawCircle(tint, radius = r, center = Offset(x, cy)) }
    }
}

@Composable
private fun HeaderSpinnerArcGlyph(tint: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "spinnerArc")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "spinnerDeg"
    )
    Canvas(modifier = modifier) {
        val s = 2.dp.toPx()
        drawArc(
            color = tint,
            startAngle = angle,
            sweepAngle = 255f,
            useCenter = false,
            style = Stroke(width = s, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun HeaderDashedRingGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCircle(
            color = tint,
            style = Stroke(
                width = 1.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
            )
        )
    }
}

@Composable
private fun HeaderRefreshGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = 2.2.dp.toPx()
        val inset = s
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        drawArc(tint, startAngle = -140f, sweepAngle = 125f, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(width = s, cap = StrokeCap.Round))
        drawArc(tint, startAngle = 40f, sweepAngle = 125f, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(width = s, cap = StrokeCap.Round))
        // Small arrowheads
        drawLine(tint, Offset(size.width * 0.82f, size.height * 0.22f), Offset(size.width * 0.86f, size.height * 0.44f), strokeWidth = s, cap = StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.82f, size.height * 0.44f), Offset(size.width * 0.64f, size.height * 0.42f), strokeWidth = s, cap = StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.18f, size.height * 0.78f), Offset(size.width * 0.14f, size.height * 0.56f), strokeWidth = s, cap = StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.18f, size.height * 0.56f), Offset(size.width * 0.36f, size.height * 0.58f), strokeWidth = s, cap = StrokeCap.Round)
    }
}

@Composable
private fun AssistantThinkingProgressBar(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "thinkingBar")
    val fraction by transition.animateFloat(
        initialValue = -0.40f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "thinkingBarPos"
    )
    Canvas(modifier = modifier.height(4.dp)) {
        val trackColor = if (isDark) Color(0xFF262D28) else Color(0xFFE4E9DA)
        val barColor = if (isDark) Color(0xFFC6FF3D) else Color(0xFF0B0B0C)
        val r = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = trackColor, cornerRadius = r)
        val segWidth = size.width * 0.40f
        val left = (fraction * size.width).coerceIn(0f, size.width)
        val right = (fraction * size.width + segWidth).coerceIn(0f, size.width)
        if (right > left) {
            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, 0f),
                size = Size(right - left, size.height),
                cornerRadius = r
            )
        }
    }
}

@Composable
private fun AssistantTypingBubble(
    surfaceBg: Color,
    borderCol: Color,
    isDark: Boolean
) {
    val transition = rememberInfiniteTransition(label = "aiTypingTransition")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aiTypingPhase"
    )
    val dotColor = if (isDark) IfxLime else IfxBlack

    Surface(
        shape = RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = 5.dp,
            bottomEnd = 20.dp
        ),
        color = surfaceBg,
        border = BorderStroke(1.dp, borderCol)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { index ->
                val wave = sin(phase - index * 0.9f)
                val yOffset = (-3.5f * wave).dp
                val dotAlpha = (0.45f + 0.55f * ((wave + 1f) / 2f)).coerceIn(0.35f, 1f)
                Box(
                    modifier = Modifier
                        .offset(y = yOffset)
                        .size(8.dp)
                        .alpha(dotAlpha)
                        .clip(CircleShape)
                        .background(dotColor)
                )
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
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(IfxLime),
                contentAlignment = Alignment.Center
            ) {
                AssistantRightArrowGlyph(
                    tint = IfxBlack,
                    modifier = Modifier.size(16.dp)
                )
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
                        text = "$stepCount ${stringsForLanguage(appLanguage).stepWord}",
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
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = turnOnLabel,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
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
                            color = IfxBlack,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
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
    onCardClick: (() -> Unit)? = null,
    onGoClick: () -> Unit
) {
    Surface(
        onClick = onCardClick ?: onGoClick,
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
                    .clickable(onClick = onGoClick)
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(
                    text = goLabel,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    color = IfxBlack,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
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
private fun AssistantRightArrowGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 2.2.dp.toPx()
        val w = size.width
        val h = size.height
        val cy = h * 0.50f
        drawLine(
            color = tint,
            start = Offset(w * 0.16f, cy),
            end = Offset(w * 0.84f, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        val head = Path().apply {
            moveTo(w * 0.54f, h * 0.20f)
            lineTo(w * 0.84f, cy)
            lineTo(w * 0.54f, h * 0.80f)
        }
        drawPath(
            path = head,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun AssistantUpArrowGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 2.3.dp.toPx()
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        drawLine(
            color = tint,
            start = Offset(cx, h * 0.84f),
            end = Offset(cx, h * 0.18f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        val head = Path().apply {
            moveTo(w * 0.20f, h * 0.46f)
            lineTo(cx, h * 0.16f)
            lineTo(w * 0.80f, h * 0.46f)
        }
        drawPath(
            path = head,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun AssistantNewChatGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawLine(tint, Offset(w * 0.5f, h * 0.14f), Offset(w * 0.5f, h * 0.86f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.14f, h * 0.5f), Offset(w * 0.86f, h * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
private fun AssistantTrashGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 1.7.dp.toPx()
        val w = size.width
        val h = size.height
        // Lid
        drawLine(tint, Offset(w * 0.16f, h * 0.26f), Offset(w * 0.84f, h * 0.26f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.36f, h * 0.12f),
            size = Size(w * 0.28f, h * 0.14f),
            cornerRadius = CornerRadius(2.dp.toPx()),
            style = Stroke(width = stroke)
        )
        // Bin body
        val body = Path().apply {
            moveTo(w * 0.24f, h * 0.26f)
            lineTo(w * 0.28f, h * 0.86f)
            lineTo(w * 0.72f, h * 0.86f)
            lineTo(w * 0.76f, h * 0.26f)
        }
        drawPath(body, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.42f, h * 0.42f), Offset(w * 0.42f, h * 0.70f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.58f, h * 0.42f), Offset(w * 0.58f, h * 0.70f), strokeWidth = stroke, cap = StrokeCap.Round)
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

internal data class AssistantUiStrings(
    val headerTitle: String,
    val readySubtitle: String,
    val activeSubtitle: String,
    val typingSubtitle: String,
    val newChatTitle: String,
    val askPrefix: String,
    val askAfterPill: String = "",
    val askSuffix: String,
    val landingSubtitle: String,
    val tileCreateTitle: String,
    val tileCreateSub: String,
    val tileCreatePrompt: String,
    val tileBuilderTitle: String,
    val tileBuilderSub: String,
    val tileBuilderPrompt: String,
    val tileNotebookTitle: String,
    val tileNotebookSub: String,
    val tileNotebookPrompt: String,
    val tileHistoryTitle: String,
    val tileHistorySub: String,
    val tileHistoryPrompt: String,
    val tryAskingHeader: String,
    val tryPrompt1: String,
    val tryPromptDark: String,
    val tryPromptLight: String,
    val todayPill: String,
    val greeting: (String) -> String,
    val turnOnChip: String,
    val activeChip: String,
    val editChip: String,
    val openingPageHeader: String,
    val themeUpdatedHeader: String,
    val languageUpdatedHeader: String,
    val goButton: String,
    val newSparkChip: String,
    val inputPlaceholder: String,
    val createSparkIntro: String,
    val clearDialogTitle: String,
    val clearDialogMessage: String,
    val clearDialogCancel: String,
    val clearDialogConfirm: String,
    val conversationsTitle: String,
    val noSavedChats: String,
    val messagesWord: String,
    val thinkingStatus: String,
    val listeningStatus: String,
    val buildingStepStatus: (Int) -> String,
    val offlineStatus: String,
    val doneStatus: String,
    val openingPrefix: String,
    val offlineBannerText: String,
    val chatHistoryItem: String,
    val clearConversationItem: String
)

internal fun assistantUiStringsFor(language: AppLanguage): AssistantUiStrings = when (language) {
    AppLanguage.TURKISH -> AssistantUiStrings(
        headerTitle = "Spark Asistanı",
        readySubtitle = "Yardıma hazır",
        activeSubtitle = "Spark'larını ve sayfaları bilir",
        typingSubtitle = "Yazıyor...",
        newChatTitle = "Yeni sohbet",
        askPrefix = "",
        askAfterPill = "'e",
        askSuffix = "her şeyi sor",
        landingSubtitle = "Spark oluşturmak veya doğru sayfaya gitmek için sohbet et.",
        tileCreateTitle = "Spark Oluştur",
        tileCreateSub = "Tek cümleyle anlat",
        tileCreatePrompt = "Son tarih e-postalarını bana hatırlat",
        tileBuilderTitle = "Oluşturucuyu Aç",
        tileBuilderSub = "Akışı görsel düzenle",
        tileBuilderPrompt = "Oluşturucuyu aç",
        tileNotebookTitle = "Not Defteri",
        tileNotebookSub = "Kayıtlı notların",
        tileNotebookPrompt = "Not Defterini aç",
        tileHistoryTitle = "Çalışma geçmişi",
        tileHistorySub = "Nelerin çalıştığını gör",
        tileHistoryPrompt = "Çalışma geçmişimi göster",
        tryAskingHeader = "BUNLARI SORABİLİRSİN",
        tryPrompt1 = "Son Spark'ım neden hata verdi?",
        tryPromptDark = "Uygulamayı karanlık moda geçir",
        tryPromptLight = "Uygulamayı aydınlık moda geçir",
        todayPill = "Bugün",
        greeting = { name -> "Merhaba $name. Ne otomatikleştirmek istediğini söyle ya da seni istediğin sayfaya götüreyim." },
        turnOnChip = "Aç",
        activeChip = "Aktif",
        editChip = "Düzenle",
        openingPageHeader = "SAYFA AÇILIYOR",
        themeUpdatedHeader = "TEMA GÜNCELLENDİ",
        languageUpdatedHeader = "DİL GÜNCELLENDİ",
        goButton = "Git →",
        newSparkChip = "Yeni Spark",
        inputPlaceholder = "Sor veya bir Spark tarif et",
        createSparkIntro = "Harika! Ne otomatikleştirmek istediğini tek cümleyle yaz (örneğin: \"Hafta içi her sabah 08:00'de su içmemi hatırlat\").",
        clearDialogTitle = "Sohbeti temizle?",
        clearDialogMessage = "Bu sohbeti silmek istediğine emin misin? Bu işlem geri alınamaz.",
        clearDialogCancel = "Vazgeç",
        clearDialogConfirm = "Sil",
        conversationsTitle = "Sohbetler",
        noSavedChats = "Henüz kayıtlı sohbet yok.",
        messagesWord = "mesaj",
        thinkingStatus = "Düşünüyor...",
        listeningStatus = "Dinliyor...",
        buildingStepStatus = { step -> "Oluşturuluyor · adım $step / 3" },
        offlineStatus = "Çevrimdışı · bağlanıyor",
        doneStatus = "Tamamlandı",
        openingPrefix = "Açılıyor:",
        offlineBannerText = "Bağlantı yok. Çevrimdışı modda yanıtlandı.",
        chatHistoryItem = "Sohbet geçmişi",
        clearConversationItem = "Sohbeti temizle"
    )
    AppLanguage.ARABIC -> AssistantUiStrings(
        headerTitle = "مساعد Spark",
        readySubtitle = "جاهز للمساعدة",
        activeSubtitle = "يعرف Sparks وصفحاتك",
        typingSubtitle = "يكتب...",
        newChatTitle = "محادثة جديدة",
        askPrefix = "اسأل ",
        askSuffix = "أي شيء",
        landingSubtitle = "تحدث لإنشاء Spark أو اطلب مني نقلك إلى الصفحة المناسبة.",
        tileCreateTitle = "إنشاء Spark",
        tileCreateSub = "صفه في جملة",
        tileCreatePrompt = "ذكّرني برسائل المواعيد النهائية",
        tileBuilderTitle = "فتح المنشئ",
        tileBuilderSub = "عدّل المسار مرئياً",
        tileBuilderPrompt = "افتح المنشئ",
        tileNotebookTitle = "الدفتر",
        tileNotebookSub = "ملاحظاتك المحفوظة",
        tileNotebookPrompt = "افتح الدفتر",
        tileHistoryTitle = "سجل التشغيل",
        tileHistorySub = "شاهد ما تم تشغيله",
        tileHistoryPrompt = "أظهر سجل التشغيل",
        tryAskingHeader = "جرّب أن تسأل",
        tryPrompt1 = "لماذا فشل آخر Spark؟",
        tryPromptDark = "حوّل التطبيق إلى الوضع الداكن",
        tryPromptLight = "حوّل التطبيق إلى الوضع الفاتح",
        todayPill = "اليوم",
        greeting = { name -> "مرحباً $name. أخبرني بما تريد أتمتته، أو اطلب مني فتح أي صفحة." },
        turnOnChip = "تشغيل",
        activeChip = "نشط",
        editChip = "تعديل",
        openingPageHeader = "فتح الصفحة",
        themeUpdatedHeader = "تم تحديث المظهر",
        languageUpdatedHeader = "تم تحديث اللغة",
        goButton = "انتقال ←",
        newSparkChip = "Spark جديد",
        inputPlaceholder = "اسأل أو صف Spark",
        createSparkIntro = "رائع! صف ما تريد أتمتته في جملة واحدة (مثلاً: \"ذكّرني بشرب الماء كل صباح الساعة 8\").",
        clearDialogTitle = "مسح المحادثة؟",
        clearDialogMessage = "هل أنت متأكد من أنك تريد حذف هذه المحادثة؟ لا يمكن التراجع عن ذلك.",
        clearDialogCancel = "إلغاء",
        clearDialogConfirm = "حذف",
        conversationsTitle = "المحادثات",
        noSavedChats = "لا توجد محادثات محفوظة بعد.",
        messagesWord = "رسالة",
        thinkingStatus = "يفكر...",
        listeningStatus = "يستمع...",
        buildingStepStatus = { step -> "جاري البناء · خطوة $step من 3" },
        offlineStatus = "غير متصل · يعيد الاتصال",
        doneStatus = "تم",
        openingPrefix = "فتح",
        offlineBannerText = "لا يوجد اتصال. تم الرد دون إنترنت.",
        chatHistoryItem = "سجل المحادثات",
        clearConversationItem = "مسح المحادثة"
    )
    AppLanguage.GERMAN -> AssistantUiStrings(
        headerTitle = "Spark-Assistent",
        readySubtitle = "Bereit zu helfen",
        activeSubtitle = "Kennt deine Sparks und Seiten",
        typingSubtitle = "Schreibt…",
        newChatTitle = "Neuer Chat",
        askPrefix = "Frag ",
        askSuffix = "alles",
        landingSubtitle = "Beschreib einen Spark oder lass dich zur richtigen Seite bringen.",
        tileCreateTitle = "Spark erstellen",
        tileCreateSub = "In einem Satz beschreiben",
        tileCreatePrompt = "Erinnere mich an E-Mails mit Fristen",
        tileBuilderTitle = "Editor öffnen",
        tileBuilderSub = "Ablauf visuell bearbeiten",
        tileBuilderPrompt = "Editor öffnen",
        tileNotebookTitle = "Notizbuch",
        tileNotebookSub = "Deine gespeicherten Notizen",
        tileNotebookPrompt = "Notizbuch öffnen",
        tileHistoryTitle = "Verlauf",
        tileHistorySub = "Sieh, was gelaufen ist",
        tileHistoryPrompt = "Zeig mir meinen Ausführungsverlauf",
        tryAskingHeader = "FRAG ZUM BEISPIEL",
        tryPrompt1 = "Was ging beim letzten Spark schief?",
        tryPromptDark = "Stell die App auf den Dunkelmodus um",
        tryPromptLight = "Stell die App auf den hellen Modus um",
        todayPill = "Heute",
        greeting = { name -> "Hallo $name. Sag mir, was du automatisieren möchtest, oder lass dich zu einer Seite bringen." },
        turnOnChip = "Einschalten",
        activeChip = "Aktiv",
        editChip = "Bearbeiten",
        openingPageHeader = "SEITE WIRD GEÖFFNET",
        themeUpdatedHeader = "DESIGN AKTUALISIERT",
        languageUpdatedHeader = "SPRACHE AKTUALISIERT",
        goButton = "Los →",
        newSparkChip = "Neuer Spark",
        inputPlaceholder = "Frag oder beschreib einen Spark",
        createSparkIntro = "Gern! Beschreib in einem Satz, was du automatisieren möchtest (zum Beispiel: \"Erinnere mich werktags um 8 Uhr ans Wassertrinken\").",
        clearDialogTitle = "Unterhaltung löschen?",
        clearDialogMessage = "Möchtest du diese Unterhaltung wirklich löschen? Das kann nicht rückgängig gemacht werden.",
        clearDialogCancel = "Abbrechen",
        clearDialogConfirm = "Löschen",
        conversationsTitle = "Unterhaltungen",
        noSavedChats = "Noch keine gespeicherten Unterhaltungen.",
        messagesWord = "Nachrichten",
        thinkingStatus = "Denkt nach…",
        listeningStatus = "Hört zu…",
        buildingStepStatus = { step -> "Wird erstellt · Schritt $step von 3" },
        offlineStatus = "Offline · verbindet neu",
        doneStatus = "Fertig",
        openingPrefix = "Öffne",
        offlineBannerText = "Keine Verbindung. Offline beantwortet.",
        chatHistoryItem = "Chatverlauf",
        clearConversationItem = "Unterhaltung löschen"
    )
    AppLanguage.SPANISH -> AssistantUiStrings(
        headerTitle = "Asistente de Spark",
        readySubtitle = "Listo para ayudar",
        activeSubtitle = "Conoce tus Sparks y páginas",
        typingSubtitle = "Escribiendo…",
        newChatTitle = "Nuevo chat",
        askPrefix = "Pregunta a ",
        askSuffix = "lo que quieras",
        landingSubtitle = "Chatea para crear un Spark o pídeme que te lleve a la página correcta.",
        tileCreateTitle = "Crear un Spark",
        tileCreateSub = "Descríbelo en una frase",
        tileCreatePrompt = "Recuérdame los correos con fecha límite",
        tileBuilderTitle = "Abrir el Editor",
        tileBuilderSub = "Edita un flujo visualmente",
        tileBuilderPrompt = "Abrir el Editor",
        tileNotebookTitle = "Cuaderno",
        tileNotebookSub = "Tus notas guardadas",
        tileNotebookPrompt = "Abrir el cuaderno",
        tileHistoryTitle = "Historial",
        tileHistorySub = "Mira qué se ejecutó",
        tileHistoryPrompt = "Muéstrame mi historial de ejecuciones",
        tryAskingHeader = "PRUEBA A PREGUNTAR",
        tryPrompt1 = "¿Por qué falló mi último Spark?",
        tryPromptDark = "Cambia la app al modo oscuro",
        tryPromptLight = "Cambia la app al modo claro",
        todayPill = "Hoy",
        greeting = { name -> "Hola, $name. Dime qué quieres automatizar o pídeme que te lleve a cualquier página." },
        turnOnChip = "Activar",
        activeChip = "Activo",
        editChip = "Editar",
        openingPageHeader = "ABRIENDO PÁGINA",
        themeUpdatedHeader = "TEMA ACTUALIZADO",
        languageUpdatedHeader = "IDIOMA ACTUALIZADO",
        goButton = "Ir →",
        newSparkChip = "Nuevo Spark",
        inputPlaceholder = "Pregunta o describe un Spark",
        createSparkIntro = "¡Claro! Describe en una frase lo que quieres automatizar (por ejemplo: \"Recuérdame beber agua de lunes a viernes a las 8\").",
        clearDialogTitle = "¿Borrar la conversación?",
        clearDialogMessage = "¿Seguro que quieres eliminar esta conversación? No se puede deshacer.",
        clearDialogCancel = "Cancelar",
        clearDialogConfirm = "Eliminar",
        conversationsTitle = "Conversaciones",
        noSavedChats = "Aún no hay conversaciones guardadas.",
        messagesWord = "mensajes",
        thinkingStatus = "Pensando…",
        listeningStatus = "Escuchando…",
        buildingStepStatus = { step -> "Creando · paso $step de 3" },
        offlineStatus = "Sin conexión · reconectando",
        doneStatus = "Listo",
        openingPrefix = "Abriendo",
        offlineBannerText = "Sin conexión. Respuesta en modo offline.",
        chatHistoryItem = "Historial de chats",
        clearConversationItem = "Borrar conversación"
    )
    AppLanguage.FRENCH -> AssistantUiStrings(
        headerTitle = "Assistant Spark",
        readySubtitle = "Prêt à vous aider",
        activeSubtitle = "Connaît vos Sparks et vos pages",
        typingSubtitle = "Écrit…",
        newChatTitle = "Nouveau chat",
        askPrefix = "Demandez à ",
        askSuffix = "ce que vous voulez",
        landingSubtitle = "Discutez pour créer un Spark ou demandez-moi d'ouvrir la bonne page.",
        tileCreateTitle = "Créer un Spark",
        tileCreateSub = "Décrivez-le en une phrase",
        tileCreatePrompt = "Rappelle-moi les e-mails avec une échéance",
        tileBuilderTitle = "Ouvrir l'Éditeur",
        tileBuilderSub = "Modifiez un flux visuellement",
        tileBuilderPrompt = "Ouvrir l'Éditeur",
        tileNotebookTitle = "Carnet",
        tileNotebookSub = "Vos notes enregistrées",
        tileNotebookPrompt = "Ouvrir le carnet",
        tileHistoryTitle = "Historique",
        tileHistorySub = "Voyez ce qui a été exécuté",
        tileHistoryPrompt = "Montre-moi mon historique d'exécution",
        tryAskingHeader = "ESSAYEZ DE DEMANDER",
        tryPrompt1 = "Pourquoi mon dernier Spark a échoué ?",
        tryPromptDark = "Passe l'application en mode sombre",
        tryPromptLight = "Passe l'application en mode clair",
        todayPill = "Aujourd'hui",
        greeting = { name -> "Bonjour $name. Dites-moi quoi automatiser ou demandez-moi d'ouvrir une page." },
        turnOnChip = "Activer",
        activeChip = "Actif",
        editChip = "Modifier",
        openingPageHeader = "OUVERTURE DE LA PAGE",
        themeUpdatedHeader = "THÈME MIS À JOUR",
        languageUpdatedHeader = "LANGUE MISE À JOUR",
        goButton = "Ouvrir →",
        newSparkChip = "Nouveau Spark",
        inputPlaceholder = "Demandez ou décrivez un Spark",
        createSparkIntro = "Avec plaisir ! Décrivez en une phrase ce que vous voulez automatiser (par exemple : « Rappelle-moi de boire de l'eau en semaine à 8 h »).",
        clearDialogTitle = "Effacer la conversation ?",
        clearDialogMessage = "Voulez-vous vraiment supprimer cette conversation ? Cette action est irréversible.",
        clearDialogCancel = "Annuler",
        clearDialogConfirm = "Supprimer",
        conversationsTitle = "Conversations",
        noSavedChats = "Aucune conversation enregistrée.",
        messagesWord = "messages",
        thinkingStatus = "Réfléchit…",
        listeningStatus = "Écoute…",
        buildingStepStatus = { step -> "Création · étape $step sur 3" },
        offlineStatus = "Hors ligne · reconnexion",
        doneStatus = "Terminé",
        openingPrefix = "Ouverture :",
        offlineBannerText = "Pas de connexion. Réponse hors ligne.",
        chatHistoryItem = "Historique des chats",
        clearConversationItem = "Effacer la conversation"
    )
    AppLanguage.ITALIAN -> AssistantUiStrings(
        headerTitle = "Assistente Spark",
        readySubtitle = "Pronto ad aiutarti",
        activeSubtitle = "Conosce i tuoi Spark e le pagine",
        typingSubtitle = "Sta scrivendo…",
        newChatTitle = "Nuova chat",
        askPrefix = "Chiedi a ",
        askSuffix = "qualsiasi cosa",
        landingSubtitle = "Chatta per creare uno Spark o chiedimi di portarti alla pagina giusta.",
        tileCreateTitle = "Crea uno Spark",
        tileCreateSub = "Descrivilo in una frase",
        tileCreatePrompt = "Ricordami le email con una scadenza",
        tileBuilderTitle = "Apri l'Editor",
        tileBuilderSub = "Modifica un flusso visivamente",
        tileBuilderPrompt = "Apri l'Editor",
        tileNotebookTitle = "Taccuino",
        tileNotebookSub = "Le tue note salvate",
        tileNotebookPrompt = "Apri il taccuino",
        tileHistoryTitle = "Cronologia",
        tileHistorySub = "Guarda cosa è stato eseguito",
        tileHistoryPrompt = "Mostrami la cronologia delle esecuzioni",
        tryAskingHeader = "PROVA A CHIEDERE",
        tryPrompt1 = "Perché il mio ultimo Spark è fallito?",
        tryPromptDark = "Passa l'app alla modalità scura",
        tryPromptLight = "Passa l'app alla modalità chiara",
        todayPill = "Oggi",
        greeting = { name -> "Ciao $name. Dimmi cosa vuoi automatizzare o chiedimi di aprire una pagina." },
        turnOnChip = "Attiva",
        activeChip = "Attivo",
        editChip = "Modifica",
        openingPageHeader = "APERTURA PAGINA",
        themeUpdatedHeader = "TEMA AGGIORNATO",
        languageUpdatedHeader = "LINGUA AGGIORNATA",
        goButton = "Vai →",
        newSparkChip = "Nuovo Spark",
        inputPlaceholder = "Chiedi o descrivi uno Spark",
        createSparkIntro = "Certo! Descrivi in una frase cosa vuoi automatizzare (per esempio: \"Ricordami di bere acqua nei giorni feriali alle 8\").",
        clearDialogTitle = "Cancellare la conversazione?",
        clearDialogMessage = "Vuoi davvero eliminare questa conversazione? L'azione è irreversibile.",
        clearDialogCancel = "Annulla",
        clearDialogConfirm = "Elimina",
        conversationsTitle = "Conversazioni",
        noSavedChats = "Nessuna conversazione salvata.",
        messagesWord = "messaggi",
        thinkingStatus = "Sta pensando…",
        listeningStatus = "In ascolto…",
        buildingStepStatus = { step -> "Creazione · passo $step di 3" },
        offlineStatus = "Offline · riconnessione",
        doneStatus = "Fatto",
        openingPrefix = "Apro",
        offlineBannerText = "Nessuna connessione. Risposta offline.",
        chatHistoryItem = "Cronologia chat",
        clearConversationItem = "Cancella conversazione"
    )
    AppLanguage.PORTUGUESE -> AssistantUiStrings(
        headerTitle = "Assistente Spark",
        readySubtitle = "Pronto para ajudar",
        activeSubtitle = "Conhece seus Sparks e páginas",
        typingSubtitle = "Digitando…",
        newChatTitle = "Novo chat",
        askPrefix = "Pergunte ao ",
        askSuffix = "o que quiser",
        landingSubtitle = "Converse para criar um Spark ou peça para eu levar você à página certa.",
        tileCreateTitle = "Criar um Spark",
        tileCreateSub = "Descreva em uma frase",
        tileCreatePrompt = "Lembre-me dos e-mails com prazo",
        tileBuilderTitle = "Abrir o Editor",
        tileBuilderSub = "Edite um fluxo visualmente",
        tileBuilderPrompt = "Abrir o Editor",
        tileNotebookTitle = "Caderno",
        tileNotebookSub = "Suas notas salvas",
        tileNotebookPrompt = "Abrir o caderno",
        tileHistoryTitle = "Histórico",
        tileHistorySub = "Veja o que foi executado",
        tileHistoryPrompt = "Mostre meu histórico de execuções",
        tryAskingHeader = "EXPERIMENTE PERGUNTAR",
        tryPrompt1 = "Por que meu último Spark falhou?",
        tryPromptDark = "Mude o app para o modo escuro",
        tryPromptLight = "Mude o app para o modo claro",
        todayPill = "Hoje",
        greeting = { name -> "Olá, $name. Diga o que você quer automatizar ou peça para eu abrir qualquer página." },
        turnOnChip = "Ativar",
        activeChip = "Ativo",
        editChip = "Editar",
        openingPageHeader = "ABRINDO PÁGINA",
        themeUpdatedHeader = "TEMA ATUALIZADO",
        languageUpdatedHeader = "IDIOMA ATUALIZADO",
        goButton = "Ir →",
        newSparkChip = "Novo Spark",
        inputPlaceholder = "Pergunte ou descreva um Spark",
        createSparkIntro = "Claro! Descreva em uma frase o que você quer automatizar (por exemplo: \"Lembre-me de beber água nos dias úteis às 8h\").",
        clearDialogTitle = "Limpar a conversa?",
        clearDialogMessage = "Tem certeza de que quer excluir esta conversa? Esta ação não pode ser desfeita.",
        clearDialogCancel = "Cancelar",
        clearDialogConfirm = "Excluir",
        conversationsTitle = "Conversas",
        noSavedChats = "Nenhuma conversa salva ainda.",
        messagesWord = "mensagens",
        thinkingStatus = "Pensando…",
        listeningStatus = "Ouvindo…",
        buildingStepStatus = { step -> "Criando · etapa $step de 3" },
        offlineStatus = "Offline · reconectando",
        doneStatus = "Concluído",
        openingPrefix = "Abrindo",
        offlineBannerText = "Sem conexão. Respondido offline.",
        chatHistoryItem = "Histórico de chats",
        clearConversationItem = "Limpar conversa"
    )
    AppLanguage.RUSSIAN -> AssistantUiStrings(
        headerTitle = "Помощник Spark",
        readySubtitle = "Готов помочь",
        activeSubtitle = "Знает ваши Spark и страницы",
        typingSubtitle = "Печатает…",
        newChatTitle = "Новый чат",
        askPrefix = "Спросите ",
        askSuffix = "о чём угодно",
        landingSubtitle = "Опишите Spark в чате или попросите открыть нужную страницу.",
        tileCreateTitle = "Создать Spark",
        tileCreateSub = "Опишите одной фразой",
        tileCreatePrompt = "Напоминай мне о письмах с дедлайном",
        tileBuilderTitle = "Конструктор",
        tileBuilderSub = "Измените сценарий наглядно",
        tileBuilderPrompt = "Открыть конструктор",
        tileNotebookTitle = "Блокнот",
        tileNotebookSub = "Ваши сохранённые заметки",
        tileNotebookPrompt = "Открыть блокнот",
        tileHistoryTitle = "История",
        tileHistorySub = "Посмотрите, что запускалось",
        tileHistoryPrompt = "Покажи историю запусков",
        tryAskingHeader = "ПОПРОБУЙТЕ СПРОСИТЬ",
        tryPrompt1 = "Что не так с последним Spark?",
        tryPromptDark = "Включи тёмную тему",
        tryPromptLight = "Включи светлую тему",
        todayPill = "Сегодня",
        greeting = { name -> "Здравствуйте, $name. Скажите, что автоматизировать, или попросите открыть любую страницу." },
        turnOnChip = "Включить",
        activeChip = "Активно",
        editChip = "Изменить",
        openingPageHeader = "ОТКРЫВАЮ СТРАНИЦУ",
        themeUpdatedHeader = "ТЕМА ОБНОВЛЕНА",
        languageUpdatedHeader = "ЯЗЫК ОБНОВЛЁН",
        goButton = "Открыть →",
        newSparkChip = "Новый Spark",
        inputPlaceholder = "Спросите или опишите Spark",
        createSparkIntro = "Конечно! Опишите одной фразой, что автоматизировать (например: «Напоминай мне пить воду по будням в 8:00»).",
        clearDialogTitle = "Очистить чат?",
        clearDialogMessage = "Удалить этот чат? Это действие нельзя отменить.",
        clearDialogCancel = "Отмена",
        clearDialogConfirm = "Удалить",
        conversationsTitle = "Чаты",
        noSavedChats = "Сохранённых чатов пока нет.",
        messagesWord = "сообщ.",
        thinkingStatus = "Думаю…",
        listeningStatus = "Слушаю…",
        buildingStepStatus = { step -> "Создаю · шаг $step из 3" },
        offlineStatus = "Офлайн · переподключение",
        doneStatus = "Готово",
        openingPrefix = "Открываю:",
        offlineBannerText = "Нет соединения. Ответ дан офлайн.",
        chatHistoryItem = "История чатов",
        clearConversationItem = "Очистить чат"
    )
    AppLanguage.JAPANESE -> AssistantUiStrings(
        headerTitle = "Sparkアシスタント",
        readySubtitle = "いつでもどうぞ",
        activeSubtitle = "あなたのSparkとページを把握しています",
        typingSubtitle = "入力中…",
        newChatTitle = "新しいチャット",
        askPrefix = "",
        askAfterPill = "に",
        askSuffix = "何でも聞いてください",
        landingSubtitle = "チャットでSparkを作成したり、目的のページを開いたりできます。",
        tileCreateTitle = "Sparkを作成",
        tileCreateSub = "一文で説明",
        tileCreatePrompt = "締め切りのメールを知らせて",
        tileBuilderTitle = "ビルダーを開く",
        tileBuilderSub = "フローを視覚的に編集",
        tileBuilderPrompt = "ビルダーを開く",
        tileNotebookTitle = "ノートブック",
        tileNotebookSub = "保存したノート",
        tileNotebookPrompt = "ノートブックを開く",
        tileHistoryTitle = "実行履歴",
        tileHistorySub = "実行内容を確認",
        tileHistoryPrompt = "実行履歴を見せて",
        tryAskingHeader = "質問の例",
        tryPrompt1 = "前回のSparkはなぜ失敗したの？",
        tryPromptDark = "アプリをダークモードに切り替えて",
        tryPromptLight = "アプリをライトモードに切り替えて",
        todayPill = "今日",
        greeting = { name -> "こんにちは、${name}さん。自動化したいことを教えてください。ページを開くこともできます。" },
        turnOnChip = "オンにする",
        activeChip = "有効",
        editChip = "編集",
        openingPageHeader = "ページを開いています",
        themeUpdatedHeader = "テーマを更新しました",
        languageUpdatedHeader = "言語を更新しました",
        goButton = "開く →",
        newSparkChip = "新しいSpark",
        inputPlaceholder = "質問するか、Sparkを説明",
        createSparkIntro = "もちろんです！自動化したいことを一文で書いてください（例：「平日の朝8時に水を飲むよう知らせて」）。",
        clearDialogTitle = "会話を消去しますか？",
        clearDialogMessage = "この会話を削除してもよろしいですか？この操作は取り消せません。",
        clearDialogCancel = "キャンセル",
        clearDialogConfirm = "削除",
        conversationsTitle = "会話",
        noSavedChats = "保存された会話はまだありません。",
        messagesWord = "件のメッセージ",
        thinkingStatus = "考え中…",
        listeningStatus = "聞いています…",
        buildingStepStatus = { step -> "作成中 · ステップ $step/3" },
        offlineStatus = "オフライン · 再接続中",
        doneStatus = "完了",
        openingPrefix = "表示中：",
        offlineBannerText = "接続がありません。オフラインで回答しました。",
        chatHistoryItem = "チャット履歴",
        clearConversationItem = "会話を消去"
    )
    AppLanguage.ENGLISH -> AssistantUiStrings(
        headerTitle = "Spark Assistant",
        readySubtitle = "Ready to help",
        activeSubtitle = "Knows your Sparks and pages",
        typingSubtitle = "Typing...",
        newChatTitle = "New chat",
        askPrefix = "Ask ",
        askSuffix = "anything",
        landingSubtitle = "Chat to create a Spark, or ask me to take you to the right page.",
        tileCreateTitle = "Create a Spark",
        tileCreateSub = "Describe it in a sentence",
        tileCreatePrompt = "Remind me about deadline emails",
        tileBuilderTitle = "Open Builder",
        tileBuilderSub = "Edit a flow visually",
        tileBuilderPrompt = "Open Builder",
        tileNotebookTitle = "Notebook",
        tileNotebookSub = "Your saved notes",
        tileNotebookPrompt = "Open Notebook",
        tileHistoryTitle = "Run history",
        tileHistorySub = "See what ran",
        tileHistoryPrompt = "Show me my run history",
        tryAskingHeader = "TRY ASKING",
        tryPrompt1 = "Why did my last Spark fail?",
        tryPromptDark = "Switch the app to dark mode",
        tryPromptLight = "Switch the app to light mode",
        todayPill = "Today",
        greeting = { name -> "Hi $name. Tell me what to automate, or ask me to take you to any page." },
        turnOnChip = "Turn on",
        activeChip = "Active",
        editChip = "Edit",
        openingPageHeader = "OPENING PAGE",
        themeUpdatedHeader = "THEME UPDATED",
        languageUpdatedHeader = "LANGUAGE UPDATED",
        goButton = "Go →",
        newSparkChip = "New Spark",
        inputPlaceholder = "Ask or describe a Spark",
        createSparkIntro = "Sure! Describe what you want to automate in one sentence (for example: \"Every weekday at 8 AM remind me to drink water\").",
        clearDialogTitle = "Clear conversation?",
        clearDialogMessage = "Are you sure you want to delete this conversation? This cannot be undone.",
        clearDialogCancel = "Cancel",
        clearDialogConfirm = "Delete",
        conversationsTitle = "Conversations",
        noSavedChats = "No saved conversations yet.",
        messagesWord = "messages",
        thinkingStatus = "Thinking…",
        listeningStatus = "Listening…",
        buildingStepStatus = { step -> "Building · step $step of 3" },
        offlineStatus = "Offline · reconnecting",
        doneStatus = "Done",
        openingPrefix = "Opening",
        offlineBannerText = "No connection. Drafting needs internet.",
        chatHistoryItem = "Chat history",
        clearConversationItem = "Clear conversation"
    )
}
