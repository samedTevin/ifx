package com.samedtevin.ifx.home.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.firebase.Firebase
import com.google.firebase.ai.LiveGenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ActivityDetectionConfig
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.FunctionCallPart
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InlineData
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.LiveServerContent
import com.google.firebase.ai.type.LiveServerGoAway
import com.google.firebase.ai.type.LiveServerToolCall
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.realtimeInputConfig
import com.samedtevin.ifx.ai.IfxAssistantAction
import com.samedtevin.ifx.ai.IfxTranscriber
import com.samedtevin.ifx.ai.findSparks
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.AppThemeMode
import com.samedtevin.ifx.data.IfxAiMode
import com.samedtevin.ifx.data.IfxAiVoicePreset
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/** The first one that accepts a connection is used. 2.5 takes seconds to answer and is known to break off replies. */
private val GEMINI_LIVE_AUDIO_MODELS = listOf(
    "gemini-3.1-flash-live-preview",
    "gemini-2.5-flash-native-audio-preview-12-2025",
    "gemini-3.8-live"
)

/**
 * Maps IFX's [AppLanguage] to a full BCP-47 speech locale tag.
 */
fun AppLanguage.toSpeechLocaleTag(): String = when (this) {
    AppLanguage.ENGLISH -> "en-US"
    AppLanguage.TURKISH -> "tr-TR"
    AppLanguage.SPANISH -> "es-ES"
    AppLanguage.GERMAN -> "de-DE"
    AppLanguage.FRENCH -> "fr-FR"
    AppLanguage.ITALIAN -> "it-IT"
    AppLanguage.PORTUGUESE -> "pt-BR"
    AppLanguage.ARABIC -> "ar-SA"
    AppLanguage.JAPANESE -> "ja-JP"
    AppLanguage.RUSSIAN -> "ru-RU"
}

private fun AppLanguage.liveLanguageName(): String = when (this) {
    AppLanguage.ENGLISH -> "English"
    AppLanguage.TURKISH -> "Turkish"
    AppLanguage.SPANISH -> "Spanish"
    AppLanguage.GERMAN -> "German"
    AppLanguage.FRENCH -> "French"
    AppLanguage.ITALIAN -> "Italian"
    AppLanguage.PORTUGUESE -> "Portuguese"
    AppLanguage.ARABIC -> "Arabic"
    AppLanguage.JAPANESE -> "Japanese"
    AppLanguage.RUSSIAN -> "Russian"
}

private data class IfxVoiceUiStrings(
    val listening: String,
    val speaking: String,
    val connecting: String,
    val stop: String,
    val allowMic: String,
    val connectFailed: String,
    val sessionEnded: String,
    val micUnavailable: String
)

private fun voiceUiStringsFor(language: AppLanguage): IfxVoiceUiStrings = when (language) {
    AppLanguage.ENGLISH -> IfxVoiceUiStrings(
        listening = "ifx AI Live · Listening…",
        speaking = "ifx AI Live · Speaking…",
        connecting = "Connecting to ifx AI Live…",
        stop = "Stop",
        allowMic = "Allow microphone access to talk with ifx AI",
        connectFailed = "Could not start live voice — check your connection",
        sessionEnded = "Voice session ended — tap the mic to talk again",
        micUnavailable = "Microphone could not be opened on this device"
    )
    AppLanguage.TURKISH -> IfxVoiceUiStrings(
        listening = "ifx AI Canlı · Dinliyor…",
        speaking = "ifx AI Canlı · Konuşuyor…",
        connecting = "ifx AI Canlı bağlanıyor…",
        stop = "Durdur",
        allowMic = "ifx AI ile konuşmak için mikrofon izni verin",
        connectFailed = "Canlı ses başlatılamadı — internet bağlantınızı kontrol edin",
        sessionEnded = "Ses oturumu sona erdi — tekrar konuşmak için mikrofona dokunun",
        micUnavailable = "Bu cihazda mikrofon açılamadı"
    )
    AppLanguage.SPANISH -> IfxVoiceUiStrings(
        listening = "ifx AI en vivo · Escuchando…",
        speaking = "ifx AI en vivo · Hablando…",
        connecting = "Conectando con ifx AI…",
        stop = "Detener",
        allowMic = "Permite el acceso al micrófono para hablar con ifx AI",
        connectFailed = "No se pudo iniciar la voz en vivo — revisa tu conexión",
        sessionEnded = "Sesión de voz finalizada — toca el micrófono para hablar",
        micUnavailable = "No se pudo abrir el micrófono en este dispositivo"
    )
    AppLanguage.GERMAN -> IfxVoiceUiStrings(
        listening = "ifx AI Live · Hört zu…",
        speaking = "ifx AI Live · Spricht…",
        connecting = "Verbinde mit ifx AI Live…",
        stop = "Stopp",
        allowMic = "Mikrofonzugriff erlauben, um mit ifx AI zu sprechen",
        connectFailed = "Live-Sprache konnte nicht gestartet werden — Verbindung prüfen",
        sessionEnded = "Sprachsitzung beendet — tippe auf das Mikrofon",
        micUnavailable = "Mikrofon konnte auf diesem Gerät nicht geöffnet werden"
    )
    AppLanguage.FRENCH -> IfxVoiceUiStrings(
        listening = "ifx AI Live · Écoute…",
        speaking = "ifx AI Live · Parle…",
        connecting = "Connexion à ifx AI Live…",
        stop = "Arrêter",
        allowMic = "Autorisez le microphone pour parler avec ifx AI",
        connectFailed = "Impossible de démarrer la voix — vérifiez la connexion",
        sessionEnded = "Session vocale terminée — touchez le micro pour reprendre",
        micUnavailable = "Impossible d'ouvrir le microphone sur cet appareil"
    )
    AppLanguage.ITALIAN -> IfxVoiceUiStrings(
        listening = "ifx AI Live · In ascolto…",
        speaking = "ifx AI Live · Sta parlando…",
        connecting = "Connessione a ifx AI Live…",
        stop = "Ferma",
        allowMic = "Consenti il microfono per parlare con ifx AI",
        connectFailed = "Impossibile avviare la voce live — controlla la connessione",
        sessionEnded = "Sessione vocale terminata — tocca il microfono per riprendere",
        micUnavailable = "Impossibile aprire il microfono su questo dispositivo"
    )
    AppLanguage.PORTUGUESE -> IfxVoiceUiStrings(
        listening = "ifx AI Ao vivo · Ouvindo…",
        speaking = "ifx AI Ao vivo · Falando…",
        connecting = "Conectando ao ifx AI Ao vivo…",
        stop = "Parar",
        allowMic = "Permita o acesso ao microfone para falar com ifx AI",
        connectFailed = "Não foi possível iniciar a voz — verifique a conexão",
        sessionEnded = "Sessão de voz encerrada — toque no microfone para falar",
        micUnavailable = "Não foi possível abrir o microfone neste dispositivo"
    )
    AppLanguage.ARABIC -> IfxVoiceUiStrings(
        listening = "ifx AI مباشر · يستمع…",
        speaking = "ifx AI مباشر · يتحدث…",
        connecting = "جاري الاتصال بـ ifx AI…",
        stop = "إيقاف",
        allowMic = "اسمح بالوصول إلى الميكروفون للتحدث مع ifx AI",
        connectFailed = "تعذر بدء الصوت المباشر — تحقق من الاتصال",
        sessionEnded = "انتهت الجلسة الصوتية — اضغط على الميكروفون للمتابعة",
        micUnavailable = "تعذر فتح الميكروفون على هذا الجهاز"
    )
    AppLanguage.JAPANESE -> IfxVoiceUiStrings(
        listening = "ifx AI ライブ · 聞き取り中…",
        speaking = "ifx AI ライブ · 応答中…",
        connecting = "ifx AI ライブに接続中…",
        stop = "停止",
        allowMic = "ifx AIと話すにはマイクへのアクセスを許可してください",
        connectFailed = "ライブ音声を開始できませんでした — 接続を確認してください",
        sessionEnded = "音声セッションが終了しました — マイクをタップして再開",
        micUnavailable = "このデバイスでマイクを開けませんでした"
    )
    AppLanguage.RUSSIAN -> IfxVoiceUiStrings(
        listening = "ifx AI Live · Слушает…",
        speaking = "ifx AI Live · Говорит…",
        connecting = "Подключение к ifx AI Live…",
        stop = "Стоп",
        allowMic = "Разрешите доступ к микрофону для общения с ifx AI",
        connectFailed = "Не удалось запустить голос — проверьте подключение",
        sessionEnded = "Голосовой сеанс завершён — нажмите на микрофон",
        micUnavailable = "Не удалось открыть микрофон на этом устройстве"
    )
}

/**
 * Filters out non-speech noise tags (e.g. `<noise>`, `[noise]`) and stray punctuation-only artifacts.
 */
private fun sanitizeLiveTranscriptChunk(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    val cleaned = raw
        .replace(Regex("<[^>]+>"), "")
        .replace(Regex("\\[(noise|silence|inaudible|music|applause|laughter)]", RegexOption.IGNORE_CASE), "")
        .replace(Regex("[ \\t]{2,}"), " ")
    // Drop pure-punctuation noise bursts like "." or "..." when no letters/digits exist
    return if (cleaned.trim().all { it in setOf('.', ',', '!', '?', '-', '_', '~', '·') } && cleaned.trim().length <= 2) {
        ""
    } else {
        cleaned
    }
}

/**
 * [LiveMicGate] tells the server when somebody talks. Left to itself, the server now and then missed
 * whole sentences and short words, or broke off its reply because of a noise.
 */
@OptIn(PublicPreviewAPI::class)
private fun liveSpeechDetection() = realtimeInputConfig {
    automaticActivityDetection = ActivityDetectionConfig.disabled()
}

/**
 * Opens a [LiveSession] on the first model of [GEMINI_LIVE_AUDIO_MODELS] that accepts one.
 * Cancelling the caller closes a half-open session instead of leaking it.
 */
@OptIn(PublicPreviewAPI::class)
private suspend fun connectLiveSession(buildModel: (String) -> LiveGenerativeModel): LiveSession? {
    for (modelName in GEMINI_LIVE_AUDIO_MODELS) {
        var opened: LiveSession? = null
        val failure = try {
            withTimeout(10_000L) {
                val session = buildModel(modelName).connect()
                opened = session
                delay(350L)
                if (session.isClosed()) error("Server closed the session immediately")
            }
            Log.d(LIVE_VOICE_TAG, "Live session open on $modelName")
            return opened
        } catch (e: TimeoutCancellationException) {
            e
        } catch (e: CancellationException) {
            closeQuietly(opened)
            throw e
        } catch (e: Exception) {
            e
        }
        Log.w(LIVE_VOICE_TAG, "Live connect failed on $modelName", failure)
        closeQuietly(opened)
    }
    return null
}

@OptIn(PublicPreviewAPI::class)
private suspend fun closeQuietly(session: LiveSession?) {
    if (session == null) return
    withContext(NonCancellable) {
        runCatching { session.stopReceiving() }
        runCatching { session.close() }
    }
}

/**
 * Streams what people say until capture ends, the session closes or sending keeps failing.
 */
@OptIn(PublicPreviewAPI::class)
private suspend fun streamMicrophone(
    mic: LiveMicCapture,
    session: LiveSession,
    turns: SpokenTurns,
    onSpoken: (SpokenTurns.Turn) -> Unit
) {
    var consecutiveErrors = 0
    var isTalking = false
    while (!session.isClosed() && consecutiveErrors < 4) {
        val payload = mic.nextPayload() ?: return
        try {
            if (payload === VOICE_ENDS) {
                turns.end()?.let(onSpoken)
                if (isTalking) session.sendStopActivityRealtime()
                isTalking = false
            } else {
                if (!isTalking) {
                    turns.begin()
                    session.sendStartActivityRealtime()
                }
                isTalking = true
                turns.onSound(payload)
                session.sendAudioRealtime(InlineData(payload, "audio/pcm;rate=$INPUT_SAMPLE_RATE"))
            }
            consecutiveErrors = 0
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            consecutiveErrors++
            Log.w(LIVE_VOICE_TAG, "Sending microphone audio failed ($consecutiveErrors)", e)
        }
    }
}

private class LiveAudioPipeline(
    val mic: LiveMicCapture,
    val player: LiveAudioPlayer?,
    val routing: LiveAudioRouting,
    val turns: SpokenTurns = SpokenTurns(),
    val afterReply: AfterReply = AfterReply(),
    val stoppedReply: StoppedReply = StoppedReply(),
    val brokenReply: BrokenReply = BrokenReply()
) {
    fun onNewReply() {
        stoppedReply.onNewReply()
        player?.forgetStoppedReply()
    }

    fun release() {
        mic.stop()
        player?.release()
        routing.release()
    }
}

class IfxLiveVoiceController(
    val isListening: Boolean,
    val isConnecting: Boolean,
    val isModelSpeaking: Boolean,
    val micLevel: Float,
    val statusHint: String?,
    val toggleLiveVoice: () -> Unit,
    val stopLiveVoice: () -> Unit,
    /** Whether the assistant knows what was said in this chat before. */
    val continuesChat: Boolean = false,
    /** To be called when the user has opened another chat, or cleared this one. */
    val onChatChanged: () -> Unit = {}
)

/**
 * Full bidirectional **Firebase AI Logic (Gemini Live API)** voice assistant controller for `ifx AI`.
 * - Connects via `Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(...)` with `ResponseModality.AUDIO`.
 * - Shows the assistant's replies as they are transcribed, and what the user said as [IfxTranscriber] wrote it down.
 * - Streams 16 kHz microphone audio via [LiveMicCapture], which records from the moment the user taps the mic,
 *   and plays the 24 kHz Gemini voice via [LiveAudioPlayer] with barge-in interruption.
 * - Intercepts Function Calling tools (`setDarkMode`, `navigateToScreen`, `toggleSpark`, `deleteSpark`, `setLanguage` …).
 *
 * @param earlierMessages what is in the chat already (id, whether the user said it, text). Tapping the microphone goes on from there.
 * @param onUserSpoke the user has said something. The words follow shortly.
 * @param onUserWords what it was, for the same id. Empty if there were no words.
 */
@OptIn(PublicPreviewAPI::class)
@Composable
fun rememberIfxLiveAssistantController(
    userName: String,
    appLanguage: AppLanguage,
    sparks: List<SparkRoutineItem>,
    aiMode: IfxAiMode = IfxAiMode.AUTO,
    voicePreset: IfxAiVoicePreset = IfxAiVoicePreset.AOEDE,
    shouldGreetOnConnect: Boolean = false,
    onGreeted: () -> Unit = {},
    earlierMessages: () -> List<Triple<String, Boolean, String>> = { emptyList() },
    onUserSpoke: (id: String) -> Unit,
    onUserWords: (id: String, words: String) -> Unit,
    onAssistantTranscriptChunk: (String) -> Unit,
    onActionExecuted: (IfxAssistantAction, String) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onNavigateTab: (HomeNavTab) -> Unit,
    onOpenNewSparkCreator: () -> Unit,
    onToggleSparkEnabled: (String, Boolean) -> Unit,
    onOpenSpark: (SparkRoutineItem) -> Unit,
    onOpenSparkInBuilder: (SparkRoutineItem) -> Unit,
    onDeleteSpark: (SparkRoutineItem) -> Unit,
    onRunSpark: (SparkRoutineItem) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onTranslateConversation: (AppLanguage) -> Unit = {},
    onClearConversation: () -> Unit = {},
    onStartNewChat: () -> Unit = {},
    onCloseAssistant: () -> Unit = {},
    onCloseApp: () -> Unit = {},
    onSessionEnded: () -> Unit
): IfxLiveVoiceController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val latestUserName by rememberUpdatedState(userName)
    val latestLanguage by rememberUpdatedState(appLanguage)
    val latestSparks by rememberUpdatedState(sparks)
    val latestAiMode by rememberUpdatedState(aiMode)
    val latestVoicePreset by rememberUpdatedState(voicePreset)
    val latestShouldGreet by rememberUpdatedState(shouldGreetOnConnect)
    val latestOnGreeted by rememberUpdatedState(onGreeted)
    val latestEarlierMessages by rememberUpdatedState(earlierMessages)
    val latestOnUserSpoke by rememberUpdatedState(onUserSpoke)
    val latestOnUserWords by rememberUpdatedState(onUserWords)
    val latestOnAssistantChunk by rememberUpdatedState(onAssistantTranscriptChunk)
    val latestOnAction by rememberUpdatedState(onActionExecuted)
    val latestOnSetTheme by rememberUpdatedState(onSetThemeMode)
    val latestOnNavigate by rememberUpdatedState(onNavigateTab)
    val latestOnOpenCreator by rememberUpdatedState(onOpenNewSparkCreator)
    val latestOnToggleSpark by rememberUpdatedState(onToggleSparkEnabled)
    val latestOnOpenSpark by rememberUpdatedState(onOpenSpark)
    val latestOnOpenSparkInBuilder by rememberUpdatedState(onOpenSparkInBuilder)
    val latestOnDeleteSpark by rememberUpdatedState(onDeleteSpark)
    val latestOnRunSpark by rememberUpdatedState(onRunSpark)
    val latestOnSetLanguage by rememberUpdatedState(onSetLanguage)
    val latestOnTranslateConversation by rememberUpdatedState(onTranslateConversation)
    val latestOnClearConversation by rememberUpdatedState(onClearConversation)
    val latestOnStartNewChat by rememberUpdatedState(onStartNewChat)
    val latestOnCloseAssistant by rememberUpdatedState(onCloseAssistant)
    val latestOnCloseApp by rememberUpdatedState(onCloseApp)
    val latestOnSessionEnded by rememberUpdatedState(onSessionEnded)

    var isListening by remember { mutableStateOf(false) }
    var isConnecting by remember { mutableStateOf(false) }
    var isModelSpeaking by remember { mutableStateOf(false) }
    var micLevel by remember { mutableFloatStateOf(0f) }
    var statusHint by remember { mutableStateOf<String?>(null) }

    var activeSession by remember { mutableStateOf<LiveSession?>(null) }
    var activePipeline by remember { mutableStateOf<LiveAudioPipeline?>(null) }
    var sessionJobs by remember { mutableStateOf<List<Job>>(emptyList()) }
    var activeConversation by remember { mutableStateOf<LiveConversation?>(null) }
    var languageSetByVoice by remember { mutableStateOf<AppLanguage?>(null) }
    val manualStopRequested = remember { AtomicBoolean(false) }
    val deleteConfirmation = remember { DeleteConfirmation() }
    var continuesChat by remember { mutableStateOf(false) }
    var chatChanges by remember { mutableIntStateOf(0) }

    LaunchedEffect(statusHint, isListening, isConnecting) {
        if (statusHint != null && !isListening && !isConnecting) {
            delay(3500L)
            statusHint = null
        }
    }

    /** @param keepAudio leaves the microphone and the voice running for the next connection. */
    fun terminateSession(notifyEnd: Boolean = true, keepAudio: Boolean = false) {
        manualStopRequested.set(true)

        val jobs = sessionJobs
        sessionJobs = emptyList()
        jobs.forEach { it.cancel() }

        if (!keepAudio) {
            activePipeline?.release()
            activePipeline = null
        }

        val session = activeSession
        activeSession = null
        val wasActive = isListening || isConnecting || session != null
        isListening = false
        isConnecting = false
        if (!keepAudio) isModelSpeaking = false
        micLevel = 0f

        if (session != null) {
            scope.launch(Dispatchers.IO) {
                runCatching { session.stopReceiving() }
                runCatching { session.close() }
            }
        }
        if (wasActive && notifyEnd) {
            latestOnSessionEnded()
        }
    }

    /** For everything that ends the conversation or leaves its screen: first say it, then do it. */
    fun afterReply(action: () -> Unit) {
        activePipeline?.afterReply?.schedule(System.currentTimeMillis(), action) ?: action()
    }

    DisposableEffect(Unit) {
        onDispose { terminateSession(notifyEnd = false) }
    }

    /** @param alreadySpoke whether the assistant announced this before it called the function. */
    fun handleFunctionCall(call: FunctionCallPart, alreadySpoke: Boolean): FunctionResponsePart {
        Log.d(LIVE_VOICE_TAG, "Tool call received: ${call.name} args=${call.args} alreadySpoke=$alreadySpoke")
        fun textArg(name: String) = call.args[name]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        fun flagArg(name: String) = call.args[name]?.jsonPrimitive?.booleanOrNull ?: true
        fun response(status: String, vararg details: Pair<String, JsonPrimitive>) = FunctionResponsePart(
            name = call.name,
            response = JsonObject(mapOf("status" to JsonPrimitive(status)) + details),
            id = call.id
        )
        fun done(toSay: String, vararg details: Pair<String, JsonPrimitive>) = response(
            "ok",
            "instruction" to JsonPrimitive(
                if (alreadySpoke) {
                    "You already told the user. Do not say anything else."
                } else {
                    "Say only one short sentence now: $toSay"
                }
            ),
            *details
        )
        fun report(action: IfxAssistantAction, label: String = localizedAssistantActionLabel(action, latestLanguage)) {
            latestOnAction(action, label)
        }
        fun withSpark(use: (SparkRoutineItem, title: String) -> FunctionResponsePart): FunctionResponsePart {
            val query = textArg("sparkTitle")
            val matches = findSparks(query, latestSparks, latestLanguage)
            fun titlesOf(sparks: List<SparkRoutineItem>) = sparks.joinToString(", ") { "\"${it.localizedTitle(latestLanguage)}\"" }
            return when (matches.size) {
                1 -> use(matches.single(), matches.single().localizedTitle(latestLanguage))
                0 -> response("not_found", "message" to JsonPrimitive("There is no Spark called \"$query\". There are: ${titlesOf(latestSparks.take(40))}"))
                else -> response("unclear", "message" to JsonPrimitive("It could be ${titlesOf(matches)}. Ask which one they mean."))
            }
        }

        return when (call.name) {
            "setDarkMode" -> {
                val enabled = flagArg("enabled")
                val targetMode = if (enabled) AppThemeMode.DARK else AppThemeMode.LIGHT
                val action = IfxAssistantAction.SwitchTheme(mode = targetMode, label = "")
                val localizedLabel = localizedAssistantActionLabel(action, latestLanguage)
                scope.launch(Dispatchers.Main) {
                    latestOnSetTheme(targetMode)
                    report(action.copy(label = localizedLabel), localizedLabel)
                }
                done(
                    "that the ${if (enabled) "dark" else "light"} theme is on.",
                    "darkModeEnabled" to JsonPrimitive(enabled)
                )
            }

            "navigateToScreen" -> {
                val screen = textArg("screenName").lowercase(Locale.ENGLISH)
                val isCreator = listOf("new", "creator", "create").any { it in screen }
                val (tab, name) = when {
                    isCreator -> HomeNavTab.BUILDER to "New Spark Creator"
                    "build" in screen -> HomeNavTab.BUILDER to "Builder"
                    "note" in screen -> HomeNavTab.NOTEBOOK to "Notebook"
                    "prof" in screen || "setting" in screen -> HomeNavTab.PROFILE to "Profile"
                    else -> HomeNavTab.HOME to "Home"
                }
                afterReply {
                    report(IfxAssistantAction.OpenPage(tab, "Open $name"), "Opening $name")
                    if (isCreator) latestOnOpenCreator() else latestOnNavigate(tab)
                }
                done("that you are taking them to $name now.", "opening" to JsonPrimitive(name))
            }

            "toggleSpark" -> withSpark { spark, title ->
                val enabled = flagArg("enabled")
                scope.launch(Dispatchers.Main) {
                    latestOnToggleSpark(spark.id, enabled)
                    report(IfxAssistantAction.ShowSparkCard(spark = spark.copy(enabled = enabled), isNewlyCreated = false))
                }
                done(
                    "that this Spark is ${if (enabled) "on" else "paused"}.",
                    "sparkTitle" to JsonPrimitive(title),
                    "enabled" to JsonPrimitive(enabled)
                )
            }

            "openSpark" -> withSpark { spark, title ->
                val isForEditing = call.args["edit"]?.jsonPrimitive?.booleanOrNull == true
                afterReply {
                    report(IfxAssistantAction.OpenSpark(spark))
                    if (isForEditing) latestOnOpenSparkInBuilder(spark) else latestOnOpenSpark(spark)
                }
                done("that you are taking them to this Spark now.", "sparkTitle" to JsonPrimitive(title))
            }

            "runSpark" -> withSpark { spark, title ->
                scope.launch(Dispatchers.Main) {
                    report(IfxAssistantAction.RunSpark(spark, System.currentTimeMillis()))
                    latestOnRunSpark(spark)
                }
                done("that you have started this Spark.", "sparkTitle" to JsonPrimitive(title))
            }

            "deleteSpark" -> withSpark { spark, title ->
                if (deleteConfirmation.isConfirmed(spark.id, activePipeline?.turns?.count ?: 0)) {
                    scope.launch(Dispatchers.Main) {
                        latestOnDeleteSpark(spark)
                        report(IfxAssistantAction.DeleteSpark(spark))
                    }
                    done("that this Spark is deleted.", "sparkTitle" to JsonPrimitive(title))
                } else {
                    response(
                        "not_deleted_yet",
                        "sparkTitle" to JsonPrimitive(title),
                        "instruction" to JsonPrimitive(
                            "Ask now, in one short sentence, whether they really want to delete it. " +
                                "If they say yes, call deleteSpark again. If not, keep it."
                        )
                    )
                }
            }

            "setLanguage" -> {
                val rawCode = textArg("languageCode")
                val targetLang = AppLanguage.entries.firstOrNull {
                    it.code.equals(rawCode, ignoreCase = true) ||
                        it.name.equals(rawCode, ignoreCase = true) ||
                        it.liveLanguageName().equals(rawCode, ignoreCase = true)
                }
                if (targetLang != null) {
                    val translateChat = flagArg("translateConversation")
                    scope.launch(Dispatchers.Main) {
                        if (targetLang != latestLanguage) languageSetByVoice = targetLang
                        latestOnSetLanguage(targetLang)
                        if (translateChat) {
                            latestOnTranslateConversation(targetLang)
                        }
                        val label = targetLang.nativeName
                        report(IfxAssistantAction.SwitchLanguage(language = targetLang, label = label), label)
                    }
                    done(
                        "that the app is in ${targetLang.liveLanguageName()} now, in that language.",
                        "language" to JsonPrimitive(targetLang.liveLanguageName()),
                        "conversationTranslated" to JsonPrimitive(translateChat)
                    )
                } else {
                    response("unsupported", "message" to JsonPrimitive("Unsupported language: $rawCode"))
                }
            }

            "stopVoiceSession" -> {
                afterReply {
                    report(IfxAssistantAction.StopVoiceSession)
                    terminateSession(notifyEnd = true)
                }
                done("a goodbye of one or two words.")
            }

            "clearConversation" -> {
                afterReply {
                    latestOnClearConversation()
                    report(IfxAssistantAction.ClearConversation)
                    chatChanges++
                }
                done("that you are clearing the conversation.")
            }

            "startNewChat" -> {
                afterReply {
                    latestOnStartNewChat()
                    report(IfxAssistantAction.StartNewChat)
                    chatChanges++
                }
                done("that you are opening a new chat.")
            }

            "closeAssistant" -> {
                afterReply {
                    report(IfxAssistantAction.CloseAssistant)
                    terminateSession(notifyEnd = true)
                    latestOnCloseAssistant()
                }
                done("that you are closing the assistant, or a goodbye.")
            }

            "closeApp" -> {
                afterReply {
                    report(IfxAssistantAction.CloseApp)
                    terminateSession(notifyEnd = true)
                    latestOnCloseApp()
                }
                done("a goodbye of one or two words.")
            }

            else -> response("unknown_function")
        }
    }

    @SuppressLint("MissingPermission")
    fun startLiveSession(
        carryOverPrompt: String? = null,
        reconnectAttempt: Int = 0,
        conversation: LiveConversation = LiveConversation(latestEarlierMessages())
    ) {
        val runningAudio = activePipeline?.takeIf { reconnectAttempt > 0 && it.mic.isRunning }
        terminateSession(notifyEnd = false, keepAudio = runningAudio != null)
        manualStopRequested.set(false)

        val language = latestLanguage
        val vStrings = voiceUiStringsFor(language)
        isConnecting = true
        isListening = false
        micLevel = 0f
        statusHint = if (reconnectAttempt == 0) vStrings.connecting else null

        if (runningAudio == null) deleteConfirmation.clear()
        val pipeline = runningAudio ?: run {
            // Record right away: connecting can take seconds, and people start talking when they tap.
            val played = PlayedAudio()
            val stoppedReply = StoppedReply()
            val brokenReply = BrokenReply()
            val routing = LiveAudioRouting(context)
            // Before the microphone and the voice are opened, so that both start on the right route.
            routing.acquire()
            val player = LiveAudioPlayer.create(routing.route, played) { speaking ->
                scope.launch(Dispatchers.Main) {
                    isModelSpeaking = speaking
                    if (speaking) micLevel = 0f
                }
            }
            LiveAudioPipeline(
                mic = LiveMicCapture(
                    route = routing.route,
                    played = played,
                    onHush = { on -> if (routing.route.pausesToListen) player?.pause(on) else player?.hush(on) },
                    onInterrupt = {
                        val hadJustBegun = player?.hasJustBegun == true
                        if (player?.stopReply() == true) {
                            if (hadJustBegun) activePipeline?.mic?.onStoppedAtOnce()
                            Log.d(LIVE_VOICE_TAG, "The user is talking: reply stopped")
                            stoppedReply.onStopped(System.currentTimeMillis())
                            brokenReply.onStopped()
                        }
                    },
                    onLevel = { level -> scope.launch(Dispatchers.Main) { micLevel = level } }
                ),
                player = player,
                routing = routing,
                stoppedReply = stoppedReply,
                brokenReply = brokenReply
            )
        }
        activePipeline = pipeline
        activeConversation = conversation
        if (reconnectAttempt == 0) continuesChat = !conversation.isEmpty
        pipeline.brokenReply.onExplained()
        if (runningAudio == null && !pipeline.mic.start()) {
            terminateSession(notifyEnd = false)
            statusHint = vStrings.micUnavailable
            return
        }

        val mainJob = scope.launch {
            val sparkSummary = latestSparks.take(40).joinToString(", ") {
                "${it.localizedTitle(language)} (${if (it.enabled) "active" else "paused"})"
            }.ifBlank { "none yet" }

            val liveTools = listOf(
                Tool.functionDeclarations(
                    listOf(
                        FunctionDeclaration(
                            name = "setDarkMode",
                            description = "Switches the ifx app theme between dark mode and light mode.",
                            parameters = mapOf(
                                "enabled" to Schema.boolean("True for dark mode, false for light mode.")
                            )
                        ),
                        FunctionDeclaration(
                            name = "navigateToScreen",
                            description = "Takes the user to a screen of the ifx app. Only when they ask to open it or go there, never for a question about how something works or is made.",
                            parameters = mapOf(
                                "screenName" to Schema.string(
                                    "Target screen name: 'home', 'builder', 'notebook', 'profile', or 'new_spark'."
                                )
                            )
                        ),
                        FunctionDeclaration(
                            name = "toggleSpark",
                            description = "Activates or pauses an existing Spark automation by name.",
                            parameters = mapOf(
                                "sparkTitle" to Schema.string("Name or partial title of the Spark."),
                                "enabled" to Schema.boolean("True to activate the Spark, false to pause it.")
                            )
                        ),
                        FunctionDeclaration(
                            name = "openSpark",
                            description = "Takes the user to the page of one of their Sparks. Only when they ask to go to it, open it, see it or edit it.",
                            parameters = mapOf(
                                "sparkTitle" to Schema.string("Name or partial title of the Spark."),
                                "edit" to Schema.boolean("True to open it in the Builder, because the user wants to change it (default false).")
                            )
                        ),
                        FunctionDeclaration(
                            name = "runSpark",
                            description = "Runs one of the user's Sparks once, right now. Not for turning it on or off.",
                            parameters = mapOf("sparkTitle" to Schema.string("Name or partial title of the Spark."))
                        ),
                        FunctionDeclaration(
                            name = "deleteSpark",
                            description = "Deletes one of the user's Sparks. The first call deletes nothing, but tells you to ask whether they are sure. Call it again after they have said yes.",
                            parameters = mapOf("sparkTitle" to Schema.string("Name or partial title of the Spark."))
                        ),
                        FunctionDeclaration(
                            name = "setLanguage",
                            description = "Changes the ifx app interface language and optionally translates all existing messages in the current chat into that language.",
                            parameters = mapOf(
                                "languageCode" to Schema.string("Language code such as en, tr, es, de, fr, it, pt, ar, ja, or ru."),
                                "translateConversation" to Schema.boolean("True to also translate all existing chat messages into the new language (default true).")
                            )
                        ),
                        FunctionDeclaration(
                            name = "stopVoiceSession",
                            description = "Ends the live voice conversation and stops listening (use when the user says goodbye, or asks to stop listening or to close the conversation). Not when they only say stop or wait: that means stop talking.",
                            parameters = emptyMap()
                        ),
                        FunctionDeclaration(
                            name = "clearConversation",
                            description = "Deletes and removes all messages from the current chat conversation (use when the user asks to delete, remove or clear it).",
                            parameters = emptyMap()
                        ),
                        FunctionDeclaration(
                            name = "startNewChat",
                            description = "Starts a fresh empty chat while keeping previous chats saved in history (use when the user asks for a new chat).",
                            parameters = emptyMap()
                        ),
                        FunctionDeclaration(
                            name = "closeAssistant",
                            description = "Closes the ifx AI assistant screen and navigates back inside the app (use when the user asks to close the assistant or to go back).",
                            parameters = emptyMap()
                        ),
                        FunctionDeclaration(
                            name = "closeApp",
                            description = "Closes and exits the ifx Android app cleanly (use when the user asks to close or exit the app).",
                            parameters = emptyMap()
                        )
                    )
                )
            )

            val modeDirective = when (latestAiMode) {
                IfxAiMode.QUICK -> "ACTIVE MODE: ifx Pulse (Quick). Keep every reply super crisp (1 short sentence) for instant everyday Spark control."
                IfxAiMode.DEEP -> "ACTIVE MODE: ifx Flow (Detailed Analysis). Give clear, thoughtful explanations (2-4 short sentences) covering triggers, steps, and tips when designing or troubleshooting Sparks."
                else -> "ACTIVE MODE: ifx Auto. Keep simple actions brief (1 sentence) and give richer guidance when the user asks how to build or troubleshoot a Spark."
            }

            val systemPrompt = content {
                text(
                    liveSystemPrompt(
                        language = language,
                        userName = latestUserName,
                        modeDirective = modeDirective,
                        sparkSummary = sparkSummary,
                        transcript = conversation.transcript()
                    )
                )
            }

            val selectedVoice = latestVoicePreset
            val selectedTemp = when (latestAiMode) {
                IfxAiMode.QUICK -> 0.30f
                IfxAiMode.DEEP -> 0.60f
                else -> 0.45f
            }

            val connected = connectLiveSession { modelName ->
                Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
                    modelName = modelName,
                    generationConfig = liveGenerationConfig {
                        responseModality = ResponseModality.AUDIO
                        temperature = selectedTemp
                        speechConfig = SpeechConfig(voice = Voice(selectedVoice.geminiVoiceName))
                        inputAudioTranscription = AudioTranscriptionConfig()
                        outputAudioTranscription = AudioTranscriptionConfig()
                        realtimeInputConfig = liveSpeechDetection()
                    },
                    tools = liveTools,
                    systemInstruction = systemPrompt
                )
            }
            if (connected == null) {
                terminateSession(notifyEnd = false)
                statusHint = vStrings.connectFailed
                return@launch
            }

            activeSession = connected
            isConnecting = false
            isListening = true
            statusHint = null
            val connectedAt = System.currentTimeMillis()

            // Per-session turn-tracking state for silent-turn recovery & seamless socket reconnect
            val turnLock = Any()
            val pendingUserTranscript = StringBuilder()
            val lastUserTranscriptMs = AtomicLong(0L)
            val modelRespondedThisTurn = AtomicBoolean(true)
            val watchdogNudgedTurn = AtomicBoolean(false)
            // Between the first and the last piece of a reply.
            val isReplying = AtomicBoolean(false)
            val brokenReply = pipeline.brokenReply
            /** Shows at once that something was heard, and what it was as soon as that is known. */
            fun writeDown(turn: SpokenTurns.Turn) {
                val lastReply = conversation.lastAssistantWords()
                conversation.setUserWords(turn.id, turn.liveWords.toString())
                synchronized(turnLock) {
                    pendingUserTranscript.setLength(0)
                    modelRespondedThisTurn.set(false)
                    watchdogNudgedTurn.set(false)
                }
                // Not a job of the session: the last words before it ends are to be seen, too.
                scope.launch {
                    latestOnUserSpoke(turn.id)
                    val words = pipeline.turns.wordsOf(turn, latestLanguage, latestSparks, lastReply)
                    conversation.setUserWords(turn.id, words)
                    latestOnUserWords(turn.id, words)
                    if (words.isEmpty() || !pipeline.turns.isLatest(turn) || activeSession !== connected) return@launch
                    synchronized(turnLock) {
                        if (modelRespondedThisTurn.get()) return@launch
                        pendingUserTranscript.setLength(0)
                        pendingUserTranscript.append(words)
                        lastUserTranscriptMs.set(System.currentTimeMillis())
                    }
                    pipeline.stoppedReply.onUserWords(System.currentTimeMillis())
                }
            }
            suspend fun askForTheRest(words: String) {
                pipeline.afterReply.onReply(System.currentTimeMillis())
                Log.w(LIVE_VOICE_TAG, "The reply broke off after '${words.takeLast(40)}': asking for the rest")
                runCatching { connected.send(restOfReplyPrompt(language, words)) }
                    .onFailure { err -> Log.w(LIVE_VOICE_TAG, "Asking for the rest failed", err) }
            }

            // 1. Receive job: transcripts, audio playback chunks, barge-in interruption, and Function Calling
            val receiveJob = launch(Dispatchers.IO) {
                var goAwayReceived = false
                try {
                    connected.receive().collect { message ->
                        when (message) {
                            is LiveServerContent -> {
                                val rawIn = message.inputTranscription?.text
                                val rawOut = message.outputTranscription?.text
                                if (rawIn != null || rawOut != null) {
                                    Log.d(LIVE_VOICE_TAG, "Transcript | user='$rawIn' | model='$rawOut'")
                                }
                                val userText = withOwnName(sanitizeLiveTranscriptChunk(rawIn))
                                val modelText = sanitizeLiveTranscriptChunk(rawOut)
                                val now = System.currentTimeMillis()
                                // Null once it is known better what the user said.
                                val liveTurn = if (userText.isEmpty()) null else pipeline.turns.onLiveWords(userText)
                                liveTurn?.let { conversation.setUserWords(it.id, it.liveWords.toString()) }
                                conversation.addReply(modelText)
                                if (userText.isNotEmpty()) {
                                    brokenReply.onExplained()
                                    pipeline.stoppedReply.onUserWords(now)
                                    pipeline.player?.forgetStoppedReply()
                                    lastUserTranscriptMs.set(now)
                                    synchronized(turnLock) {
                                        if (liveTurn != null && !modelRespondedThisTurn.get()) pendingUserTranscript.append(userText)
                                    }
                                }
                                if (modelText.isNotEmpty()) {
                                    modelRespondedThisTurn.set(true)
                                    // The text can be ahead of its sound.
                                    if (isReplying.compareAndSet(false, true)) pipeline.onNewReply()
                                    pipeline.afterReply.onReply(now)
                                }
                                if (liveTurn?.hasFailed == true || modelText.isNotEmpty()) {
                                    withContext(Dispatchers.Main) {
                                        if (liveTurn?.hasFailed == true) latestOnUserWords(liveTurn.id, liveTurn.liveWords.toString().trim())
                                        if (modelText.isNotEmpty()) latestOnAssistantChunk(modelText)
                                    }
                                }

                                if (message.interrupted) {
                                    brokenReply.onCutByServer()
                                    Log.d(LIVE_VOICE_TAG, "Gemini stopped replying: it heard the user")
                                    isReplying.set(false)
                                    if (pipeline.player?.isIdle == false || brokenReply.isRestMissing) {
                                        pipeline.stoppedReply.onStopped(now)
                                    }
                                    pipeline.stoppedReply.onHeardByServer(now)
                                    pipeline.player?.interrupt()
                                } else {
                                    val sound = message.content?.parts
                                        ?.filterIsInstance<InlineDataPart>()
                                        ?.filter { it.inlineData.isNotEmpty() }
                                        .orEmpty()
                                    if (rawOut != null || sound.isNotEmpty()) {
                                        val soundMs = sound.sumOf { it.inlineData.size } / (OUTPUT_SAMPLE_RATE * 2 / 1000)
                                        brokenReply.onReply(now, rawOut, soundMs.toLong())
                                    }
                                    sound.forEach { part ->
                                            modelRespondedThisTurn.set(true)
                                            pipeline.afterReply.onReply(now)
                                            if (isReplying.compareAndSet(false, true)) pipeline.onNewReply()
                                            pipeline.player?.enqueue(part.inlineData)
                                        }
                                }
                                if (message.generationComplete || message.turnComplete) {
                                    Log.d(LIVE_VOICE_TAG, if (message.turnComplete) "Turn complete" else "Generation complete")
                                    isReplying.set(false)
                                    pipeline.player?.endTurn()
                                    pipeline.afterReply.onReplyOver(now)
                                }
                                if (message.generationComplete) brokenReply.onGenerated()
                                if (message.turnComplete) brokenReply.onTurnComplete(now)
                            }

                            is LiveServerToolCall -> {
                                val calls = message.functionCalls
                                if (calls.isNotEmpty()) {
                                    modelRespondedThisTurn.set(true)
                                    brokenReply.onExplained()
                                    pipeline.mic.holdForToolCall = true
                                    try {
                                        val alreadySpoke = isReplying.get()
                                        val responses = calls.map { handleFunctionCall(it, alreadySpoke) }
                                        runCatching { connected.sendFunctionResponse(responses) }
                                            .onFailure { err -> Log.w(LIVE_VOICE_TAG, "sendFunctionResponse failed", err) }
                                        delay(260L)
                                    } finally {
                                        pipeline.mic.holdForToolCall = false
                                    }
                                }
                            }

                            is LiveServerGoAway -> {
                                goAwayReceived = true
                                Log.w(LIVE_VOICE_TAG, "Gemini Live GoAway received; reconnecting seamlessly")
                            }

                            else -> Unit
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(LIVE_VOICE_TAG, "Live receive loop ended", e)
                } finally {
                    if (activeSession === connected && !manualStopRequested.get()) {
                        // What has arrived is still played to its end.
                        pipeline.player?.endTurn()
                        pipeline.afterReply.onReplyOver(System.currentTimeMillis())
                        while (pipeline.afterReply.isPending) delay(60L)
                    }
                    if (activeSession === connected && !manualStopRequested.get()) {
                        if (reconnectAttempt < 2) {
                            val unanswered = synchronized(turnLock) {
                                when {
                                    !modelRespondedThisTurn.get() ->
                                        pendingUserTranscript.toString().trim().takeIf { it.length >= 2 }
                                    isReplying.get() -> restOfReplyPrompt(language, conversation.lastAssistantWords())
                                    else -> null
                                }
                            }
                            // A session that worked for a while hit the server's time limit, not a fault.
                            val wasStable = System.currentTimeMillis() - connectedAt >= 60_000L
                            val nextAttempt = if (wasStable) 1 else reconnectAttempt + 1
                            Log.d(LIVE_VOICE_TAG, "Live session closed (goAway=$goAwayReceived); auto-reconnecting (attempt=$nextAttempt) carryOver='$unanswered'")
                            withContext(Dispatchers.Main) {
                                if (activeSession === connected && !manualStopRequested.get()) {
                                    startLiveSession(
                                        carryOverPrompt = unanswered,
                                        reconnectAttempt = nextAttempt,
                                        conversation = conversation
                                    )
                                }
                            }
                        } else {
                            withContext(Dispatchers.Main) {
                                statusHint = vStrings.sessionEnded
                                terminateSession(notifyEnd = true)
                            }
                        }
                    }
                }
            }

            // 2. Microphone job. If it stops while the session is still open the assistant would be deaf,
            //    so close the session: the receive job above then reconnects with a fresh microphone.
            val micJob = launch(Dispatchers.IO) {
                streamMicrophone(pipeline.mic, connected, pipeline.turns, ::writeDown)
                if (activeSession === connected && !connected.isClosed()) {
                    Log.w(LIVE_VOICE_TAG, "Microphone stream stopped; restarting the session")
                    runCatching { connected.close() }
                }
            }

            // 3. Silent-turn watchdog: if user spoke clearly and Gemini stalled >5s with zero output,
            //    nudge once with the transcribed utterance so the user NEVER gets dead silence!
            val watchdogJob = launch(Dispatchers.IO) {
                while (isActive && activeSession === connected && !connected.isClosed()) {
                    delay(400L)
                    if (!modelRespondedThisTurn.get() &&
                        !watchdogNudgedTurn.get() &&
                        pipeline.player?.isIdle != false &&
                        !pipeline.mic.holdForToolCall &&
                        !pipeline.afterReply.isPending
                    ) {
                        val elapsed = System.currentTimeMillis() - lastUserTranscriptMs.get()
                        if (elapsed >= 5_000L) {
                            val utterance = synchronized(turnLock) { pendingUserTranscript.toString().trim() }
                            if (utterance.length >= 2) {
                                watchdogNudgedTurn.set(true)
                                Log.d(LIVE_VOICE_TAG, "Silent-turn watchdog nudging Gemini for: '$utterance'")
                                runCatching { connected.send(utterance) }
                                    .onFailure { err -> Log.w(LIVE_VOICE_TAG, "Watchdog nudge failed", err) }
                            }
                        }
                    }
                }
            }

            // 4. What waits for the end of a reply, and replies that were stopped by a mere noise
            val turnJob = launch(Dispatchers.IO) {
                while (isActive) {
                    delay(60L)
                    val now = System.currentTimeMillis()
                    brokenReply.wordsToGoOnFrom(now, pipeline.player?.isIdle != false)?.let { words ->
                        isReplying.set(false)
                        pipeline.player?.endTurn()
                        pipeline.player?.expectRest()
                        askForTheRest(words)
                    }
                    if (!brokenReply.isDoubtful) {
                        pipeline.afterReply.take(now, pipeline.player?.isIdle != false)?.let { action ->
                            scope.launch(Dispatchers.Main) { if (activePipeline === pipeline) action() }
                        }
                    }
                    val isHearingVoice = pipeline.mic.isHearingVoice
                    val isServerReplying = pipeline.player?.isReceiving == true
                    if (pipeline.stoppedReply.shouldResume(now, isHearingVoice, isServerReplying)) {
                        Log.d(LIVE_VOICE_TAG, "Nobody said anything: the reply goes on")
                        pipeline.mic.onFalseAlarm()
                        pipeline.player?.resumeReply()
                        brokenReply.onResumed(now)
                    }
                }
            }

            // 5. Carry over what is left to answer after a reconnect, OR welcome the user once per app start
            val kickoffJob = when {
                !carryOverPrompt.isNullOrBlank() -> launch(Dispatchers.IO) {
                    delay(180L)
                    if (!connected.isClosed()) {
                        Log.d(LIVE_VOICE_TAG, "Replaying carried-over utterance on fresh session: '$carryOverPrompt'")
                        runCatching { connected.send(carryOverPrompt) }
                            .onFailure { err -> Log.w(LIVE_VOICE_TAG, "Carry-over send failed", err) }
                    }
                }
                reconnectAttempt == 0 && latestShouldGreet -> launch(Dispatchers.IO) {
                    withContext(Dispatchers.Main) { latestOnGreeted() }
                    delay(250L)
                    // Whoever already started talking wants an answer, not a greeting over their words.
                    // It may only have been the tap on the screen, though: words show up as a transcript.
                    var waitedMs = 0L
                    while ((pipeline.mic.isHearingVoice || (pipeline.mic.heardVoice && waitedMs < 1_500L)) &&
                        lastUserTranscriptMs.get() == 0L && waitedMs < 6_000L
                    ) {
                        delay(100L)
                        waitedMs += 100L
                    }
                    if (!connected.isClosed() && lastUserTranscriptMs.get() == 0L) {
                        runCatching {
                            connected.send(
                                "The user has just opened ifx AI. Welcome them by name in ${language.englishName} and ask how you " +
                                    "can help, all in one short, friendly sentence, for example \"${livePhrasesFor(language).greeting}\""
                            )
                        }.onFailure { err ->
                            Log.w(LIVE_VOICE_TAG, "Initial greeting send failed", err)
                        }
                    }
                }
                else -> null
            }

            sessionJobs = listOfNotNull(receiveJob, micJob, watchdogJob, turnJob, kickoffJob)
        }

        sessionJobs = listOf(mainJob)
    }

    // Another chat is another conversation: the session must not know what was said in the old one.
    LaunchedEffect(chatChanges) {
        if (chatChanges == 0 || !(isConnecting || activeSession != null)) return@LaunchedEffect
        Log.d(LIVE_VOICE_TAG, "Another chat: starting a new session")
        val conversation = LiveConversation(latestEarlierMessages())
        continuesChat = !conversation.isEmpty
        startLiveSession(reconnectAttempt = 1, conversation = conversation)
    }

    // The instructions of a session cannot be changed, and the old ones insist on the old language.
    LaunchedEffect(appLanguage) {
        val conversation = activeConversation?.takeIf { isConnecting || activeSession != null } ?: return@LaunchedEffect
        Log.d(LIVE_VOICE_TAG, "The app is in ${appLanguage.englishName} now: starting a new session")
        val restart = { startLiveSession(reconnectAttempt = 1, conversation = conversation) }
        val isConfirming = languageSetByVoice == appLanguage
        languageSetByVoice = null
        if (isConfirming || activePipeline?.player?.isIdle == false) afterReply(restart) else restart()
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startLiveSession()
        } else {
            isConnecting = false
            isListening = false
            statusHint = voiceUiStringsFor(latestLanguage).allowMic
        }
    }

    val toggle = {
        if (isListening || isConnecting) {
            terminateSession(notifyEnd = true)
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                startLiveSession()
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    return IfxLiveVoiceController(
        isListening = isListening,
        isConnecting = isConnecting,
        isModelSpeaking = isModelSpeaking,
        micLevel = micLevel,
        statusHint = statusHint,
        toggleLiveVoice = toggle,
        continuesChat = continuesChat,
        onChatChanged = { chatChanges++ },
        stopLiveVoice = { terminateSession(notifyEnd = true) }
    )
}

/** What was said in [turn], or else what Gemini Live made of it. Empty if there were no words. */
private suspend fun SpokenTurns.wordsOf(
    turn: SpokenTurns.Turn,
    language: AppLanguage,
    sparks: List<SparkRoutineItem>,
    lastReply: String
): String {
    val startedAt = System.currentTimeMillis()
    val words = recordingOf(turn)?.let { sound ->
        withContext(Dispatchers.IO) {
            IfxTranscriber.transcribe(sound, language, sparks.take(40).map { it.localizedTitle(language) }, lastReply)
        }
    }
    val live = turn.liveWords.toString().trim()
    return onWrittenDown(turn, words?.let(::withOwnName)).also {
        Log.d(LIVE_VOICE_TAG, "Written down after ${System.currentTimeMillis() - startedAt} ms | user='$words' | live='$live'")
    }
}

/**
 * Live voice prompt dictation controller for the AI Spark Creator sheet, powered by
 * **Firebase AI Logic (Gemini Live API)** and [IfxTranscriber].
 *
 * @param onStarted the user has tapped the microphone and can talk.
 * @param onWords what was said, one sentence or more at a time, and whether it comes late: from before the current recording.
 */
@OptIn(PublicPreviewAPI::class)
@Composable
fun rememberIfxLivePromptDictation(
    appLanguage: AppLanguage,
    onStarted: () -> Unit,
    onWords: (words: String, isLate: Boolean) -> Unit
): IfxLiveVoiceController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestLanguage by rememberUpdatedState(appLanguage)
    val latestOnStarted by rememberUpdatedState(onStarted)
    val latestOnWords by rememberUpdatedState(onWords)

    var isListening by remember { mutableStateOf(false) }
    var isConnecting by remember { mutableStateOf(false) }
    var isModelSpeaking by remember { mutableStateOf(false) }
    var micLevel by remember { mutableFloatStateOf(0f) }
    var statusHint by remember { mutableStateOf<String?>(null) }

    var activeSession by remember { mutableStateOf<LiveSession?>(null) }
    var activePipeline by remember { mutableStateOf<LiveAudioPipeline?>(null) }
    var sessionJobs by remember { mutableStateOf<List<Job>>(emptyList()) }

    LaunchedEffect(statusHint, isListening, isConnecting) {
        if (statusHint != null && !isListening && !isConnecting) {
            delay(3500L)
            statusHint = null
        }
    }

    var writing by remember { mutableStateOf<Job?>(null) }
    fun writeDown(turn: SpokenTurns.Turn, turns: SpokenTurns) {
        val before = writing
        writing = scope.launch {
            val words = async { turns.wordsOf(turn, latestLanguage, emptyList(), "") }
            before?.join()
            words.await().takeIf { it.isNotEmpty() }?.let {
                latestOnWords(it, activePipeline.let { current -> current != null && current.turns !== turns })
            }
        }
    }

    fun terminateSession() {
        val jobs = sessionJobs
        sessionJobs = emptyList()
        jobs.forEach { it.cancel() }

        val pipeline = activePipeline
        activePipeline = null
        pipeline?.release()
        // Whoever taps the microphone right after the last word has not been given the time to finish.
        pipeline?.turns?.let { turns -> turns.end()?.let { writeDown(it, turns) } }

        val session = activeSession
        activeSession = null
        isListening = false
        isConnecting = false
        isModelSpeaking = false
        micLevel = 0f

        if (session != null) {
            scope.launch(Dispatchers.IO) {
                runCatching { session.stopReceiving() }
                runCatching { session.close() }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { terminateSession() }
    }

    @SuppressLint("MissingPermission")
    fun startDictationSession() {
        terminateSession()
        val vStrings = voiceUiStringsFor(latestLanguage)
        isConnecting = true
        statusHint = vStrings.connecting

        val routing = LiveAudioRouting(context, playsVoice = false)
        val pipeline = LiveAudioPipeline(
            mic = LiveMicCapture(
                route = routing.route,
                onLevel = { level -> scope.launch(Dispatchers.Main) { micLevel = level } }
            ),
            player = null,
            routing = routing
        )
        activePipeline = pipeline
        routing.acquire()
        if (!pipeline.mic.start()) {
            terminateSession()
            statusHint = vStrings.micUnavailable
            return
        }
        latestOnStarted()

        val mainJob = scope.launch {
            val langName = latestLanguage.liveLanguageName()
            val langTag = latestLanguage.toSpeechLocaleTag()
            val systemPrompt = content {
                text(
                    "You are a quiet listening helper for the IFX Spark Creator. " +
                        "The user is dictating an automation prompt in $langName ($langTag). " +
                        "Listen silently and do not interrupt."
                )
            }

            val connected = connectLiveSession { modelName ->
                Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
                    modelName = modelName,
                    generationConfig = liveGenerationConfig {
                        responseModality = ResponseModality.AUDIO
                        inputAudioTranscription = AudioTranscriptionConfig()
                        realtimeInputConfig = liveSpeechDetection()
                    },
                    systemInstruction = systemPrompt
                )
            }
            if (connected == null) {
                terminateSession()
                statusHint = vStrings.connectFailed
                return@launch
            }

            activeSession = connected
            isConnecting = false
            isListening = true
            statusHint = null

            val receiveJob = launch(Dispatchers.IO) {
                try {
                    connected.receive().collect { message ->
                        if (message is LiveServerContent) {
                            val rawIn = message.inputTranscription?.text
                            if (rawIn != null) {
                                Log.d(LIVE_VOICE_TAG, "Creator live transcript | user='$rawIn'")
                            }
                            val userText = withOwnName(sanitizeLiveTranscriptChunk(rawIn))
                            if (userText.isNotEmpty() && pipeline.turns.onLiveWords(userText)?.hasFailed == true) {
                                withContext(Dispatchers.Main) {
                                    latestOnWords(userText, false)
                                }
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(LIVE_VOICE_TAG, "Creator dictation receive ended", e)
                }
                // Never keep showing "Listening" after the server hung up.
                withContext(Dispatchers.Main) {
                    if (activeSession === connected) {
                        terminateSession()
                        statusHint = vStrings.sessionEnded
                    }
                }
            }

            val micJob = launch(Dispatchers.IO) {
                streamMicrophone(pipeline.mic, connected, pipeline.turns) { turn ->
                    scope.launch { writeDown(turn, pipeline.turns) }
                }
                if (activeSession === connected) runCatching { connected.close() }
            }

            sessionJobs = listOf(receiveJob, micJob)
        }

        sessionJobs = listOf(mainJob)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startDictationSession()
        } else {
            isConnecting = false
            isListening = false
            statusHint = voiceUiStringsFor(latestLanguage).allowMic
        }
    }

    val toggle = {
        if (isListening || isConnecting) {
            terminateSession()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                startDictationSession()
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    return IfxLiveVoiceController(
        isListening = isListening,
        isConnecting = isConnecting,
        isModelSpeaking = false,
        micLevel = micLevel,
        statusHint = statusHint,
        toggleLiveVoice = toggle,
        stopLiveVoice = { terminateSession() }
    )
}

/** One of a few short answers next to the microphone. */
@Composable
internal fun IfxChoiceChip(text: String, isSelected: Boolean, isDark: Boolean, onClick: () -> Unit) {
    val outline = if (isDark) Color(0xFF343B36) else Color(0xFFD0D5DD)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isSelected) IfxLime else Color.Transparent,
        border = BorderStroke(1.2.dp, if (isSelected) IfxLime else outline)
    ) {
        Text(
            text = text,
            fontFamily = Inter,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            color = if (isSelected || !isDark) IfxBlack else Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

/**
 * Branded IFX circular microphone button with a pulsing Electric Lime ring while live.
 */
@Composable
fun IfxVoiceMicButton(
    isListening: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    size: Dp = 44.dp,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "micPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.12f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "micPulseScale"
    )

    val bgColor = when {
        isListening -> IfxLime
        isDark -> Color(0xFF222824)
        else -> Color(0xFFF3F5EE)
    }
    val iconColor = when {
        isListening -> IfxBlack
        isDark -> Color.White
        else -> IfxBlack
    }

    Box(
        modifier = modifier
            .size(size)
            .scale(if (isListening) pulseScale else 1f)
            .clip(CircleShape)
            .background(bgColor)
            .then(
                if (isListening) {
                    Modifier.border(2.dp, IfxBlack, CircleShape)
                } else {
                    Modifier
                }
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        IfxMicVectorGlyph(
            tint = iconColor,
            modifier = Modifier.size(size * 0.45f)
        )
    }
}

/**
 * Compact live "Listening…" bar with real-time voice-reactive equalizer bars and a tap-to-stop pill,
 * or a subtle inline status/hint strip.
 */
@Composable
fun IfxVoiceStatusStrip(
    isListening: Boolean,
    statusHint: String?,
    isDark: Boolean,
    onStop: () -> Unit,
    appLanguage: AppLanguage = LocalIfxLanguage.current,
    micLevel: Float = -1f,
    isSpeaking: Boolean = false,
    modifier: Modifier = Modifier
) {
    val vStrings = remember(appLanguage) { voiceUiStringsFor(appLanguage) }
    AnimatedVisibility(
        visible = isListening || !statusHint.isNullOrBlank(),
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(150)),
        modifier = modifier
    ) {
        if (isListening) {
            val smoothLevel by animateFloatAsState(
                targetValue = if (micLevel >= 0f) micLevel else 0.5f,
                animationSpec = tween(90),
                label = "smoothMicLevel"
            )
            val eqTransition = rememberInfiniteTransition(label = "voiceEq")
            val idle1 by eqTransition.animateFloat(
                initialValue = 0.25f,
                targetValue = 0.45f,
                animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
                label = "bar1"
            )
            val idle2 by eqTransition.animateFloat(
                initialValue = 0.40f,
                targetValue = 0.22f,
                animationSpec = infiniteRepeatable(tween(360), RepeatMode.Reverse),
                label = "bar2"
            )
            val idle3 by eqTransition.animateFloat(
                initialValue = 0.28f,
                targetValue = 0.48f,
                animationSpec = infiniteRepeatable(tween(460), RepeatMode.Reverse),
                label = "bar3"
            )

            val bars = if (micLevel >= 0f) {
                listOf(
                    (0.22f + smoothLevel * 0.78f).coerceIn(0.2f, 1f),
                    (0.22f + smoothLevel * 1.00f).coerceIn(0.2f, 1f),
                    (0.22f + smoothLevel * 0.68f).coerceIn(0.2f, 1f)
                )
            } else {
                listOf(idle1, idle2, idle3)
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = IfxBlack,
                border = BorderStroke(1.5.dp, IfxLime),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.height(18.dp)
                        ) {
                            bars.forEach { frac ->
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height((18.dp * frac).coerceAtLeast(4.dp))
                                        .clip(CircleShape)
                                        .background(IfxLime)
                                )
                            }
                        }
                        Text(
                            text = statusHint ?: if (isSpeaking) vStrings.speaking else vStrings.listening,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                    }

                    Surface(
                        onClick = onStop,
                        shape = CircleShape,
                        color = IfxLime
                    ) {
                        Text(
                            text = vStrings.stop,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = IfxBlack,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        } else if (!statusHint.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) Color(0xFF1D231F) else Color(0xFFEEF1E8),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF313934) else Color(0xFFD5DBC8)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusHint,
                    fontFamily = Inter,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = if (isDark) Color(0xFFD1D8D3) else Color(0xFF4B5543),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

/**
 * Plays a crisp one-shot voice sample of [voicePreset] in [appLanguage] via Firebase AI Logic (Gemini Live API)
 * and cleans up the session & AudioTrack immediately once the short sample completes or is cancelled.
 */
@OptIn(PublicPreviewAPI::class)
suspend fun playIfxVoicePreview(
    voicePreset: IfxAiVoicePreset,
    appLanguage: AppLanguage
) = withContext(Dispatchers.IO) {
    val langName = appLanguage.liveLanguageName()
    val sampleLine = when (appLanguage) {
        AppLanguage.TURKISH -> "Merhaba, ben ${voicePreset.geminiVoiceName}. ifx otomasyonların için hazırım."
        AppLanguage.GERMAN -> "Hallo, ich bin ${voicePreset.geminiVoiceName}. Bereit für deine ifx-Automationen."
        AppLanguage.SPANISH -> "Hola, soy ${voicePreset.geminiVoiceName}. Listo para ayudarte con ifx."
        AppLanguage.FRENCH -> "Bonjour, je suis ${voicePreset.geminiVoiceName}. Prêt à vous aider sur ifx."
        AppLanguage.ITALIAN -> "Ciao, sono ${voicePreset.geminiVoiceName}. Pronto ad aiutarti con ifx."
        AppLanguage.PORTUGUESE -> "Olá, sou ${voicePreset.geminiVoiceName}. Pronto para ajudar no ifx."
        AppLanguage.ARABIC -> "مرحباً، أنا ${voicePreset.geminiVoiceName}. جاهز لمساعدتك في ifx."
        AppLanguage.JAPANESE -> "こんにちは、${voicePreset.geminiVoiceName}です。ifxの自動化をお手伝いします。"
        AppLanguage.RUSSIAN -> "Привет, я ${voicePreset.geminiVoiceName}. Готов помочь с автоматизациями ifx."
        AppLanguage.ENGLISH -> "Hi, I'm ${voicePreset.geminiVoiceName}, ready to help with your ifx automations."
    }

    var session: LiveSession? = null
    var player: LiveAudioPlayer? = null
    try {
        val active = connectLiveSession { modelName ->
            Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
                modelName = modelName,
                generationConfig = liveGenerationConfig {
                    responseModality = ResponseModality.AUDIO
                    temperature = 0.2f
                    speechConfig = SpeechConfig(voice = Voice(voicePreset.geminiVoiceName))
                },
                systemInstruction = content {
                    text("Read the user's exact sentence aloud warmly and naturally in $langName. Say nothing else.")
                }
            )
        } ?: return@withContext
        session = active
        // Nothing is recorded meanwhile, so this is ordinary media playback.
        val output = LiveAudioPlayer.create(LiveAudioRoute.HEADPHONES) ?: return@withContext
        player = output

        val collectJob = launch {
            active.receive().collect { msg ->
                if (msg is LiveServerContent) {
                    msg.content?.parts?.filterIsInstance<InlineDataPart>()?.forEach { output.enqueue(it.inlineData) }
                    if (msg.generationComplete || msg.turnComplete) {
                        output.endTurn()
                        active.stopReceiving()
                    }
                }
            }
        }
        try {
            active.send("Say aloud: $sampleLine")
            withTimeoutOrNull(12_000L) { collectJob.join() }
            withTimeoutOrNull(12_000L) {
                while (!output.isIdle) delay(30L)
            }
        } finally {
            collectJob.cancel()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.d(LIVE_VOICE_TAG, "Voice preview ended: ${e.message}")
    } finally {
        player?.release()
        closeQuietly(session)
    }
}

@Composable
internal fun IfxMicVectorGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = (w * 0.11f).coerceIn(1.8.dp.toPx(), 2.5.dp.toPx()), cap = StrokeCap.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.34f, h * 0.10f),
            size = Size(w * 0.32f, h * 0.46f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
            style = stroke
        )
        drawArc(
            color = tint,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.20f, h * 0.26f),
            size = Size(w * 0.60f, h * 0.46f),
            style = stroke
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.72f),
            end = Offset(w * 0.50f, h * 0.90f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.34f, h * 0.90f),
            end = Offset(w * 0.66f, h * 0.90f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )
    }
}
