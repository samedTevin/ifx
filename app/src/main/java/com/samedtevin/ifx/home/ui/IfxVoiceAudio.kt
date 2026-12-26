package com.samedtevin.ifx.home.ui

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AudioEffect
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.os.Process
import android.util.Log
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import java.io.ByteArrayOutputStream
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.math.abs

internal const val LIVE_VOICE_TAG = "IfxGeminiLive"
internal const val INPUT_SAMPLE_RATE = 16_000
internal const val OUTPUT_SAMPLE_RATE = 24_000

/** Gemini Live recommends 20-40 ms input chunks. */
internal const val MIC_FRAME_MS = 40
internal const val MIC_FRAME_BYTES = INPUT_SAMPLE_RATE / 1000 * MIC_FRAME_MS * 2

internal fun pcm16At(bytes: ByteArray, sampleIndex: Int): Int =
    (bytes[sampleIndex * 2 + 1].toInt() shl 8) or (bytes[sampleIndex * 2].toInt() and 0xFF)

internal fun putPcm16(bytes: ByteArray, sampleIndex: Int, value: Int) {
    bytes[sampleIndex * 2] = (value and 0xFF).toByte()
    bytes[sampleIndex * 2 + 1] = ((value shr 8) and 0xFF).toByte()
}

// ---------------------------------------------------------------------------------------------
// Route
// ---------------------------------------------------------------------------------------------

/**
 * Which microphone and which kind of playback belong together.
 *
 * A phone removes its own sound from the microphone only if both sides are marked as a call. Mixed
 * with media playback it leaves a distorted echo, or cuts the user's voice away together with it.
 */
internal enum class LiveAudioRoute(
    val usage: Int,
    val micSources: List<Int>,
    val removesEcho: Boolean,
    val maxEchoDelayMs: Int
) {
    /** The phone's own loudspeaker, used like a call on speakerphone. */
    LOUDSPEAKER(
        AudioAttributes.USAGE_VOICE_COMMUNICATION,
        listOf(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC
        ),
        removesEcho = true,
        maxEchoDelayMs = 800
    ),

    /** Hardly any echo, so both sides can have the best sound. Bluetooth is slow, though. */
    HEADPHONES(
        AudioAttributes.USAGE_MEDIA,
        listOf(MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC),
        removesEcho = false,
        maxEchoDelayMs = 1_200
    ),

    /** The communication microphone can be silent here, and the PC's echo comes over a second late. */
    EMULATOR(
        AudioAttributes.USAGE_MEDIA,
        listOf(MediaRecorder.AudioSource.MIC, MediaRecorder.AudioSource.VOICE_RECOGNITION),
        removesEcho = false,
        maxEchoDelayMs = 2_500
    );

    /**
     * A phone answers within a moment, so the assistant can pause to hear whether somebody talks.
     * The emulator's echo is too late for that.
     */
    val pausesToListen: Boolean get() = this != EMULATOR

    /** Kept while the app runs, so that only the first conversation has to find out. */
    val learnedEcho = LearnedEcho()

    val attributes: AudioAttributes
        get() = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

    companion object {
        fun of(isEmulator: Boolean, outputTypes: List<Int>): LiveAudioRoute = when {
            isEmulator -> EMULATOR
            outputTypes.any { it in HEADPHONE_TYPES } -> HEADPHONES
            else -> LOUDSPEAKER
        }

        /**
         * Where a conversation that began on the loudspeaker is heard from now on, most wanted first.
         * @return the index in [available] or null to leave it to the phone.
         */
        fun bestCallDevice(available: List<Int>): Int? =
            CALL_DEVICE_TYPES.firstOrNull { it in available }?.let(available::indexOf)

        private val HEADPHONE_TYPES = setOf(
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_HEARING_AID
        )
        private val CALL_DEVICE_TYPES = listOf(
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        )
    }
}

/**
 * Borrows the phone's audio for a conversation: pauses music from other apps, which would otherwise
 * play into the microphone, and switches to speakerphone where [route] needs it.
 *
 * @param playsVoice false if this only listens, so that there is no echo to remove.
 */
internal class LiveAudioRouting(context: Context, private val playsVoice: Boolean = true) {
    private val manager = context.getSystemService(AudioManager::class.java)
    val route = LiveAudioRoute.of(
        isEmulator = isRunningOnEmulator(),
        outputTypes = manager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.map { it.type }.orEmpty()
    )
    private val request = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(route.attributes)
            .build()
    } else {
        null
    }
    private val headphonesWatcher = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>?) = chooseCallDevice()
        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>?) = chooseCallDevice()
    }
    private var isCall = false

    @Suppress("DEPRECATION")
    fun acquire() {
        val manager = manager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                request?.let { manager.requestAudioFocus(it) }
            } else {
                manager.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            }
        }
        // Anything but the normal mode means that the user is on a real call.
        if (!playsVoice || route != LiveAudioRoute.LOUDSPEAKER || manager.mode != AudioManager.MODE_NORMAL) return
        isCall = true
        runCatching { manager.mode = AudioManager.MODE_IN_COMMUNICATION }
        // Reports the devices that are there already, too.
        manager.registerAudioDeviceCallback(headphonesWatcher, null)
        chooseCallDevice()
        Log.d(LIVE_VOICE_TAG, "Speakerphone on: mode=${manager.mode}")
    }

    @Suppress("DEPRECATION")
    private fun chooseCallDevice() {
        val manager = manager ?: return
        if (!isCall) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val devices = manager.availableCommunicationDevices
                val best = LiveAudioRoute.bestCallDevice(devices.map { it.type })?.let(devices::get) ?: return
                if (manager.communicationDevice?.id != best.id) manager.setCommunicationDevice(best)
            } else {
                val outputs = manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { it.type }
                val best = LiveAudioRoute.bestCallDevice(outputs)?.let(outputs::get)
                // Bluetooth would need its own call connection here; the loudspeaker always works.
                manager.isSpeakerphoneOn = best == null || best == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER ||
                    best == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
            }
        }.onFailure { Log.w(LIVE_VOICE_TAG, "Choosing the loudspeaker failed", it) }
    }

    @Suppress("DEPRECATION")
    fun release() {
        val manager = manager ?: return
        if (isCall) {
            isCall = false
            runCatching { manager.unregisterAudioDeviceCallback(headphonesWatcher) }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    manager.clearCommunicationDevice()
                } else {
                    manager.isSpeakerphoneOn = false
                }
            }
            runCatching { manager.mode = AudioManager.MODE_NORMAL }
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                request?.let { manager.abandonAudioFocusRequest(it) }
            } else {
                manager.abandonAudioFocus(null)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Microphone
// ---------------------------------------------------------------------------------------------

private class OpenedMic(
    val recorder: AudioRecord,
    private val effects: List<AudioEffect>
) {
    fun release() {
        effects.forEach { runCatching { it.release() } }
        runCatching { recorder.release() }
    }
}

/**
 * Works out when a frame was recorded. Reads arrive late and in bursts whenever the device is busy,
 * so the time comes from counting samples, tied to the clock by the promptest recent read.
 */
internal class MicClock {
    private var recordedMs = 0L

    /** How late the latest reads were. The smallest one counts. */
    private val offsets = ArrayDeque<Long>()

    /** @return the start time of a frame of [frameMs] that was read just now. */
    fun startOf(frameMs: Int, nowMs: Long): Long {
        recordedMs += frameMs
        offsets.addLast(nowMs - recordedMs)
        // Forgets the older ones, as they are wrong once the recorder has dropped samples: everything
        // would seem to be recorded too early, and the assistant's voice to come from someone else.
        while (offsets.size > PROMPT_WITHIN_MS / frameMs) offsets.removeFirst()
        return offsets.min() + recordedMs - frameMs
    }

    private companion object {
        /** Longer than the recorder can keep what was not read yet. */
        const val PROMPT_WITHIN_MS = 2_000
    }
}

/**
 * Records the microphone on its own audio-priority thread, so neither UI work nor a slow network
 * can make [AudioRecord] overrun and drop words. Recording starts before the Live session is
 * connected; what was said meanwhile waits in a bounded backlog and is sent once it is open.
 */
internal class LiveMicCapture(
    private val route: LiveAudioRoute,
    private val played: PlayedAudio = PlayedAudio(),
    private val onHush: (Boolean) -> Unit = {},
    private val onInterrupt: () -> Unit = {},
    private val onLevel: (Float) -> Unit
) {
    private val frames = Channel<ByteArray>(
        capacity = MAX_BACKLOG_FRAMES,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    @Volatile
    private var running = false

    @Volatile
    private var mic: OpenedMic? = null

    /** Set while a function call is being answered; frames are kept and sent afterwards. */
    @Volatile
    var holdForToolCall = false

    /** Whether anyone has spoken since [start]. */
    @Volatile
    var heardVoice = false
        private set

    /** Whether somebody is talking right now, or was a moment ago. */
    @Volatile
    var isHearingVoice = false
        private set

    @Volatile
    private var wasFalseAlarm = false

    @Volatile
    private var wasStoppedAtOnce = false

    private var upNext: ByteArray? = null

    val isRunning: Boolean get() = running

    fun start(): Boolean {
        val opened = openMic(attempt = 0) ?: return false
        mic = opened
        running = true
        thread(name = "ifx-live-mic", isDaemon = true) { captureLoop(opened) }
        return true
    }

    fun stop() {
        running = false
        // Unblocks a pending read(); the capture thread then releases the recorder itself.
        runCatching { mic?.recorder?.stop() }
        frames.close()
    }

    /** The assistant was stopped although nobody said anything. */
    fun onFalseAlarm() {
        wasFalseAlarm = true
    }

    /** A reply was stopped as soon as it could be heard: most likely by itself. */
    fun onStoppedAtOnce() {
        wasStoppedAtOnce = true
    }

    /**
     * The next audio of somebody's voice, merging frames when catching up, or [VOICE_ENDS].
     * Waits while nobody talks. Null once capture has ended.
     */
    suspend fun nextPayload(): ByteArray? {
        var payload = upNext ?: frames.receiveCatching().getOrNull() ?: return null
        upNext = null
        while (payload !== VOICE_ENDS && payload.size < MAX_PAYLOAD_BYTES) {
            val next = frames.tryReceive().getOrNull() ?: break
            if (next === VOICE_ENDS) {
                upNext = next
                break
            }
            payload += next
        }
        return payload
    }

    private fun captureLoop(first: OpenedMic) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        var current = first
        val gate = LiveMicGate(played, route.maxEchoDelayMs, route.pausesToListen, route.learnedEcho, onHush, onInterrupt)
        gate.log = { Log.d(LIVE_VOICE_TAG, it) }
        var clock = MicClock()
        val buffer = ByteArray(MIC_FRAME_BYTES)
        var filled = 0
        var failedReads = 0
        var zeroFrames = 0
        var reopens = 0
        var lastLevel = 0f
        var lastLevelAt = 0L
        try {
            current.recorder.startRecording()
            while (running) {
                val read = current.recorder.read(buffer, filled, buffer.size - filled)
                if (!running) break
                if (read <= 0) failedReads++ else failedReads = 0

                if (read > 0) filled += read
                val isFull = filled == buffer.size
                if (isFull) zeroFrames = if (buffer.all { it == 0.toByte() }) zeroFrames + 1 else 0

                // A dead recorder, or a source that this device feeds with pure zeros: try another.
                val isDead = failedReads >= MAX_FAILED_READS
                if (isDead || (zeroFrames >= MAX_ZERO_FRAMES && reopens < MAX_SILENT_REOPENS)) {
                    if (isDead && reopens >= MAX_DEAD_REOPENS) break
                    reopens++
                    Log.w(LIVE_VOICE_TAG, "Reopening microphone (read=$read zeroFrames=$zeroFrames attempt=$reopens)")
                    runCatching { current.recorder.stop() }
                    current.release()
                    current = openMic(attempt = reopens) ?: break
                    mic = current
                    if (!running) break
                    current.recorder.startRecording()
                    clock = MicClock()
                    filled = 0
                    failedReads = 0
                    zeroFrames = 0
                    continue
                }
                if (read <= 0) {
                    Thread.sleep(20L)
                    continue
                }

                if (!isFull) continue
                filled = 0

                val startMs = clock.startOf(MIC_FRAME_MS, audioClockMs())
                if (wasFalseAlarm) {
                    wasFalseAlarm = false
                    gate.onFalseAlarm()
                }
                if (wasStoppedAtOnce) {
                    wasStoppedAtOnce = false
                    gate.onStoppedAtOnce()
                }
                val sent = gate.process(buffer.copyOf(), startMs, holdForToolCall)
                sent.forEach { if (gate.isOpen || it !== gate.silence) frames.trySend(it) }
                heardVoice = gate.heardVoice
                isHearingVoice = gate.isOpen

                val level = gate.level
                val now = System.currentTimeMillis()
                if (now - lastLevelAt >= 120L && abs(level - lastLevel) >= 0.06f) {
                    lastLevel = level
                    lastLevelAt = now
                    onLevel(level)
                }
            }
        } catch (e: Exception) {
            Log.w(LIVE_VOICE_TAG, "Microphone capture ended", e)
        } finally {
            running = false
            runCatching { current.recorder.stop() }
            current.release()
            frames.close()
            onHush(false) // Nobody listens any more, so the reply must not wait for that.
        }
    }

    @SuppressLint("MissingPermission")
    private fun openMic(attempt: Int): OpenedMic? {
        val minBuffer = AudioRecord.getMinBufferSize(
            INPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        // One second of headroom: read() keeps up normally, this only absorbs scheduling hiccups.
        val bufferBytes = maxOf(minBuffer * 2, INPUT_SAMPLE_RATE * 2)
        val sources = route.micSources
        for (i in sources.indices) {
            val source = sources[(attempt + i) % sources.size]
            val recorder = runCatching {
                AudioRecord(
                    source,
                    INPUT_SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferBytes
                )
            }.getOrNull() ?: continue
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                continue
            }
            val session = recorder.audioSessionId
            val echo = enableEffect(route.removesEcho && AcousticEchoCanceler.isAvailable()) {
                AcousticEchoCanceler.create(session)
            }
            val noise = enableEffect(route.removesEcho && NoiseSuppressor.isAvailable()) {
                NoiseSuppressor.create(session)
            }
            Log.d(LIVE_VOICE_TAG, "Microphone open: source=$source aec=${echo != null} ns=${noise != null}")
            return OpenedMic(recorder, listOfNotNull(echo, noise))
        }
        return null
    }

    private fun enableEffect(available: Boolean, create: () -> AudioEffect?): AudioEffect? {
        if (!available) return null
        val effect = runCatching { create() }.getOrNull() ?: return null
        val enabled = runCatching { effect.setEnabled(true) == AudioEffect.SUCCESS && effect.enabled }
            .getOrDefault(false)
        if (!enabled) runCatching { effect.release() }
        return effect.takeIf { enabled }
    }

    private companion object {
        const val MAX_BACKLOG_FRAMES = 15_000 / MIC_FRAME_MS
        const val MAX_PAYLOAD_BYTES = MIC_FRAME_BYTES * 3
        const val MAX_FAILED_READS = 10
        const val MAX_ZERO_FRAMES = 2_000 / MIC_FRAME_MS
        const val MAX_SILENT_REOPENS = 2
        const val MAX_DEAD_REOPENS = 4
    }
}

internal fun isRunningOnEmulator(): Boolean {
    return Build.FINGERPRINT.contains("generic", ignoreCase = true) ||
        Build.FINGERPRINT.contains("emulator", ignoreCase = true) ||
        Build.MODEL.contains("Emulator", ignoreCase = true) ||
        Build.MODEL.contains("Android SDK built for", ignoreCase = true) ||
        Build.PRODUCT.contains("sdk_gphone", ignoreCase = true)
}

// ---------------------------------------------------------------------------------------------
// Playback
// ---------------------------------------------------------------------------------------------

/** The part of [AudioTrack] that [LiveAudioPlayer] needs, so its timing can be unit tested. */
internal interface PcmSink {
    /** Frames that must be written before playback is guaranteed to start. */
    val startFrames: Int

    /** Frames played since [start]. */
    val playedFrames: Int

    /** Starts at full volume. */
    fun start()

    fun setVolume(volume: Float)

    /** Falls silent at once, but keeps whatever has not been played for [resume]. */
    fun pause()

    fun resume()

    /** Blocks until written. @return bytes written, 0 if paused meanwhile, or less on failure. */
    fun write(pcm: ByteArray, offset: Int, length: Int): Int

    /** Stops at once and drops whatever has not been played. */
    fun stopAndClear()

    fun release()
}

private class AudioTrackSink(private val track: AudioTrack) : PcmSink {
    override val startFrames: Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        track.setStartThresholdInFrames(OUTPUT_SAMPLE_RATE / 1000 * 40)
    } else {
        track.bufferSizeInFrames // Older versions only start once the whole buffer is full.
    }

    override val playedFrames: Int
        get() = track.playbackHeadPosition

    override fun start() {
        track.setVolume(1f)
        track.play()
    }

    override fun setVolume(volume: Float) {
        runCatching { track.setVolume(volume) }
    }

    override fun pause() {
        runCatching { track.pause() }
    }

    override fun resume() {
        runCatching { track.play() }
    }

    override fun write(pcm: ByteArray, offset: Int, length: Int): Int =
        track.write(pcm, offset, length, AudioTrack.WRITE_BLOCKING)

    override fun stopAndClear() {
        runCatching {
            // The mixer ramps volume changes, so this ends in a short fade instead of a click.
            track.setVolume(0f)
            Thread.sleep(20L)
            track.pause()
            track.flush()
        }
    }

    override fun release() {
        runCatching { track.release() }
    }
}

/**
 * Plays the assistant's 24 kHz voice without clicks, gaps or cut-off endings.
 *
 * One thread owns the [PcmSink]. It buffers [PREBUFFER_MS] before starting, ramps to and from
 * silence wherever the signal starts or stops, and only goes idle after the last sample was
 * really played, not merely written: Gemini sends speech faster than real time, so when the last
 * write returns, hundreds of milliseconds are still waiting to be heard.
 */
internal class LiveAudioPlayer(
    private val sink: PcmSink,
    private val played: PlayedAudio = PlayedAudio(),
    private val onSpeakingChanged: (Boolean) -> Unit = {}
) {
    private sealed class Item(val generation: Int)
    private class Audio(generation: Int, val pcm: ByteArray) : Item(generation)
    private class End(generation: Int) : Item(generation)
    private class Resume(generation: Int, val isComplete: Boolean) : Item(generation)

    private val queue = LinkedBlockingQueue<Item>()
    private val generation = AtomicInteger(0)
    private val volumeLock = Any()

    @Volatile
    private var running = true

    /** True from the first sound of a reply until it has been heard completely. */
    @Volatile
    var isSpeaking = false
        private set

    @Volatile
    private var speakingSinceMs = 0L

    /** Whether the reply can only be heard for a moment so far: nobody reacts to it that quickly. */
    val hasJustBegun: Boolean
        get() = isSpeaking && System.currentTimeMillis() - speakingSinceMs < JUST_BEGUN_MS

    @Volatile
    private var isBuffering = false

    @Volatile
    private var isPaused = false

    // Whether the server is still sending the current reply, and whether the rest of it is unwanted.
    @get:Synchronized
    var isReceiving = false
        private set
    private var isSkipping = false

    /** The generation of the reply that was stopped last, as long as it can go on. */
    private var stopped: Int? = null
    private var isResumed = false

    /** Nothing playing and nothing waiting to be played. */
    val isIdle: Boolean
        get() = !isSpeaking && !isBuffering && queue.isEmpty()

    init {
        thread(name = "ifx-live-player", isDaemon = true) { Playback().run() }
    }

    @Synchronized
    fun enqueue(pcm: ByteArray) {
        isReceiving = true
        if (!running || pcm.size < 2) return
        if (isSkipping) {
            stopped?.let { queue.add(Audio(it, pcm)) }
        } else {
            stopped = null
            queue.add(Audio(generation.get(), pcm))
        }
    }

    /** Tells the player no more audio follows, so it can finish without waiting for any. */
    @Synchronized
    fun endTurn() {
        isReceiving = false
        if (running) queue.add(End(stopped?.takeIf { isSkipping } ?: generation.get()))
        isSkipping = false
    }

    /** The server stopped replying because it heard the user: silences everything it sent so far. */
    @Synchronized
    fun interrupt() {
        if (!isIdle) stopped = generation.get()
        isReceiving = false
        isSkipping = false
        dropCurrent()
    }

    /**
     * The user is talking over the reply. Silences it at once, including what is still to come:
     * the server takes a while to notice, and sometimes does not at all.
     */
    @Synchronized
    fun stopReply(): Boolean {
        if (isIdle) return false
        stopped = generation.get()
        isSkipping = isReceiving
        dropCurrent()
        return true
    }

    /** A pause ends with the reply that was paused: nothing of it is heard any more. */
    private fun dropCurrent() = synchronized(volumeLock) {
        generation.incrementAndGet()
        if (isPaused) played.cutAt(audioClockMs())
        isPaused = false
    }

    /** It was only a noise: goes on with the stopped reply from the last pause that was heard. */
    @Synchronized
    fun resumeReply() {
        if (stopped == null) return
        stopped = null
        isResumed = true
        isSkipping = false
        queue.add(Resume(generation.get(), isComplete = !isReceiving))
    }

    /** The user wants something else, or already gets it. Also ends a reply that has just gone on. */
    @Synchronized
    fun forgetStoppedReply() {
        stopped = null
        if (isResumed && !isIdle) dropCurrent()
        isResumed = false
    }

    /** The next reply is the rest of this one: both are heard, one after the other. */
    @Synchronized
    fun expectRest() {
        isResumed = false
    }

    /**
     * Holds the current reply to hear whether the user is talking, or goes on exactly where it was.
     * It still counts as speaking meanwhile. Nothing new starts, either.
     */
    fun pause(on: Boolean) = synchronized(volumeLock) {
        if (isPaused == on) return
        isPaused = on
        if (on) {
            sink.pause()
            played.pause(audioClockMs())
        } else {
            played.resume(audioClockMs())
            if (isSpeaking) sink.resume()
        }
    }

    /** Turns the current reply down, or up again, to hear whether the user is talking. */
    fun hush(on: Boolean) = synchronized(volumeLock) {
        if (isSpeaking) setVolume(if (on) HUSHED_VOLUME else 1f)
    }

    private fun setVolume(volume: Float) {
        sink.setVolume(volume)
        played.setVolume(audioClockMs(), volume)
    }

    fun release() {
        running = false
        generation.incrementAndGet()
    }

    private inner class Playback {
        private val ready = ArrayDeque<ByteArray>()
        private var readyBytes = 0
        private var current = 0
        private var started = false
        private var flowing = false
        private var turnEnded = false
        private var waitingSince = 0L
        private var writtenFrames = 0
        private var fadeInSample = 0
        private var isResuming = false
        private var lastSample = 0

        // What was written last, and the rest of a reply that was stopped.
        private val latest = ByteArrayOutputStream()
        private var unwritten = ByteArray(0)
        private val held = ArrayDeque<ByteArray>()
        private var heldGeneration = -1
        private var heldIsComplete = false

        fun run() {
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO) }
            try {
                while (running) step()
            } catch (e: Exception) {
                Log.w(LIVE_VOICE_TAG, "Audio playback ended", e)
            } finally {
                running = false
                queue.clear()
                if (started) sink.stopAndClear()
                goIdle()
                sink.release()
            }
        }

        private fun step() {
            val item = queue.poll(if (ready.isEmpty() || !flowing) POLL_MS else 0L, TimeUnit.MILLISECONDS)
            // Checked after polling, so the first audio after an interruption is never discarded.
            if (current != generation.get()) {
                if (started || ready.isNotEmpty()) holdRest()
                current = generation.get()
                resetTurn()
            }
            if (isPaused) waitingSince = System.currentTimeMillis()
            if (item != null && item.generation == current) {
                when (item) {
                    is Audio -> {
                        held.clear()
                        turnEnded = false
                        buffer(item.pcm)
                    }
                    is End -> turnEnded = true
                    is Resume -> {
                        turnEnded = item.isComplete || heldIsComplete
                        held.forEach(::buffer)
                        held.clear()
                    }
                }
            } else if (item != null && item.generation == heldGeneration) {
                if (item is Audio) held.addLast(item.pcm) else if (item is End) heldIsComplete = true
            }

            if (isPaused) {
                Thread.sleep(POLL_MS)
                return
            }

            if (!flowing) {
                val waited = System.currentTimeMillis() - waitingSince
                val canStart = ready.isNotEmpty() &&
                    (readyBytes >= PREBUFFER_BYTES || turnEnded || waited >= MAX_PREBUFFER_WAIT_MS)
                when {
                    canStart -> startFlowing()
                    ready.isEmpty() && turnEnded -> finishTurn()
                    ready.isEmpty() && isSpeaking && waited >= STALLED_TURN_MS -> finishTurn()
                }
                return
            }

            val next = ready.removeFirstOrNull()
            when {
                next != null -> {
                    readyBytes -= next.size
                    write(fadeIn(next))
                    waitingSince = System.currentTimeMillis()
                }
                turnEnded || System.currentTimeMillis() - waitingSince >= STALLED_TURN_MS -> finishTurn()
                // The network fell behind. Land softly on silence, then buffer again.
                queuedFrames() <= LOW_WATER_FRAMES -> {
                    writeFadeOut()
                    flowing = false
                    waitingSince = System.currentTimeMillis()
                }
            }
        }

        private fun buffer(pcm: ByteArray) {
            isBuffering = true
            if (ready.isEmpty()) waitingSince = System.currentTimeMillis()
            ready.addLast(pcm)
            readyBytes += pcm.size
        }

        /** Keeps what was not heard, beginning at the last pause before that. */
        private fun holdRest() {
            held.clear()
            heldGeneration = current
            heldIsComplete = turnEnded
            val all = latest.toByteArray()
            val unheard = (all.size - queuedFrames() * 2).coerceAtLeast(0)
            held.addLast(all.copyOfRange(lastPause(all, unheard), all.size))
            held.addLast(unwritten)
            held.addAll(ready)
        }

        /** The quietest moment in the second before [end], as a position in [pcm]. */
        private fun lastPause(pcm: ByteArray, end: Int): Int {
            var best = end
            var least = Long.MAX_VALUE
            var from = (end - SLICE_BYTES).coerceAtLeast(0)
            while (from >= 0 && end - from <= RESUME_BACK_BYTES) {
                var loudness = 0L
                for (i in from / 2 until minOf(from + SLICE_BYTES, end) / 2) loudness += abs(pcm16At(pcm, i))
                if (loudness < least) {
                    least = loudness
                    best = from
                }
                from -= SLICE_BYTES
            }
            return best
        }

        private fun startFlowing() {
            val isFirst = !isSpeaking
            synchronized(volumeLock) {
                if (isPaused) return
                if (!started) {
                    sink.start()
                    setVolume(1f)
                    started = true
                    writtenFrames = 0
                }
                if (isFirst) speakingSinceMs = System.currentTimeMillis()
                isSpeaking = true
            }
            flowing = true
            fadeInSample = 0
            isResuming = true
            if (isFirst) onSpeakingChanged(true)
        }

        private fun finishTurn() {
            if (started) {
                if (flowing) writeFadeOut()
                // Too short to start by itself: top up with silence until the sink begins.
                val missing = sink.startFrames - writtenFrames
                if (missing > 0) write(ByteArray(missing * 2))
                fun latestEnd() = System.currentTimeMillis() + queuedFrames() * 1000L / OUTPUT_SAMPLE_RATE + 500L
                var deadline = latestEnd()
                while (running && current == generation.get() &&
                    queuedFrames() > 0 && System.currentTimeMillis() < deadline
                ) {
                    Thread.sleep(POLL_MS)
                    if (isPaused) deadline = latestEnd()
                }
            }
            resetTurn()
        }

        private fun resetTurn() {
            if (started) {
                if (queuedFrames() > 0) played.cutAt(audioClockMs())
                sink.stopAndClear()
            }
            latest.reset()
            unwritten = ByteArray(0)
            started = false
            flowing = false
            turnEnded = false
            writtenFrames = 0
            lastSample = 0
            ready.clear()
            readyBytes = 0
            isBuffering = false
            goIdle()
        }

        private fun goIdle() {
            if (isSpeaking) {
                isSpeaking = false
                onSpeakingChanged(false)
            }
        }

        private fun queuedFrames(): Int =
            if (started) (writtenFrames - sink.playedFrames).coerceAtLeast(0) else 0

        /** Writes in short slices so an interruption takes effect immediately. */
        private fun write(pcm: ByteArray) {
            val usable = pcm.size - pcm.size % 2
            var offset = 0
            var failures = 0
            while (offset < usable && running && current == generation.get()) {
                if (isPaused) {
                    Thread.sleep(POLL_MS)
                    continue
                }
                val heardAt = if (isResuming) audioClockMs() + queuedFrames() * 1000L / OUTPUT_SAMPLE_RATE else null
                val written = sink.write(pcm, offset, minOf(SLICE_BYTES, usable - offset))
                if (written == 0 && ++failures < MAX_EMPTY_WRITES) {
                    Thread.sleep(POLL_MS) // Paused in the middle of it.
                    continue
                }
                if (written <= 0) error("Audio output failed with code $written")
                failures = 0
                played.write(pcm, offset, written, heardAt)
                remember(pcm, offset, written)
                isResuming = false
                offset += written
                writtenFrames += written / 2
            }
            unwritten = pcm.copyOfRange(offset, usable)
            if (offset >= 2) lastSample = pcm16At(pcm, offset / 2 - 1)
        }

        private fun remember(pcm: ByteArray, offset: Int, length: Int) {
            if (latest.size() > 2 * LATEST_BYTES) {
                val kept = latest.toByteArray()
                latest.reset()
                latest.write(kept, kept.size - LATEST_BYTES, LATEST_BYTES)
            }
            latest.write(pcm, offset, length)
        }

        /** Ramps up over [FADE_SAMPLES], continuing across chunks: the first can be one sample. */
        private fun fadeIn(pcm: ByteArray): ByteArray {
            if (fadeInSample >= FADE_SAMPLES) return pcm
            val out = pcm.copyOf()
            for (i in 0 until out.size / 2) {
                if (fadeInSample >= FADE_SAMPLES) break
                putPcm16(out, i, pcm16At(out, i) * fadeInSample / FADE_SAMPLES)
                fadeInSample++
            }
            return out
        }

        private fun writeFadeOut() {
            if (lastSample == 0) return
            val from = lastSample
            val ramp = ByteArray(FADE_SAMPLES * 2)
            for (i in 0 until FADE_SAMPLES) {
                putPcm16(ramp, i, from * (FADE_SAMPLES - 1 - i) / FADE_SAMPLES)
            }
            write(ramp)
        }
    }

    companion object {
        /** A seventh as loud: still intelligible, but quieter than any user in the microphone. */
        const val HUSHED_VOLUME = 0.15f
        const val FADE_SAMPLES = OUTPUT_SAMPLE_RATE / 1000 * 6
        private const val PREBUFFER_MS = 120
        private const val PREBUFFER_BYTES = OUTPUT_SAMPLE_RATE / 1000 * PREBUFFER_MS * 2
        private const val MAX_PREBUFFER_WAIT_MS = 300L
        private const val STALLED_TURN_MS = 1_200L
        private const val JUST_BEGUN_MS = 700L
        private const val LOW_WATER_FRAMES = OUTPUT_SAMPLE_RATE / 1000 * 30
        private const val SLICE_BYTES = OUTPUT_SAMPLE_RATE / 1000 * 20 * 2
        private const val RESUME_BACK_BYTES = OUTPUT_SAMPLE_RATE * 2

        /** More than the output can hold, plus [RESUME_BACK_BYTES]. */
        private const val LATEST_BYTES = OUTPUT_SAMPLE_RATE * 2 * 2
        private const val POLL_MS = 5L
        private const val MAX_EMPTY_WRITES = 100

        /** @return null if this device cannot open an audio output. */
        fun create(
            route: LiveAudioRoute,
            played: PlayedAudio = PlayedAudio(),
            onSpeakingChanged: (Boolean) -> Unit = {}
        ): LiveAudioPlayer? {
            val minBuffer = AudioTrack.getMinBufferSize(
                OUTPUT_SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(route.attributes)
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(OUTPUT_SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuffer * 2, OUTPUT_SAMPLE_RATE / 1000 * 300 * 2))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return null
            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return null
            }
            return LiveAudioPlayer(AudioTrackSink(track), played, onSpeakingChanged)
        }
    }
}
