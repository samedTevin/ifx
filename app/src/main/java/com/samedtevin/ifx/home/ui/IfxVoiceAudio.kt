package com.samedtevin.ifx.home.ui

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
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
    private var offsetMs = Double.MAX_VALUE

    /** @return the start time of a frame of [frameMs] that was read just now. */
    fun startOf(frameMs: Int, nowMs: Long): Long {
        recordedMs += frameMs
        // Creeps up slowly, to recover if the recorder dropped samples.
        offsetMs = minOf(offsetMs + 0.5, (nowMs - recordedMs).toDouble())
        return offsetMs.toLong() + recordedMs - frameMs
    }
}

/**
 * Records the microphone on its own audio-priority thread, so neither UI work nor a slow network
 * can make [AudioRecord] overrun and drop words. Recording starts before the Live session is
 * connected; what was said meanwhile waits in a bounded backlog and is sent once it is open.
 */
internal class LiveMicCapture(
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

    /** The next audio to send, merging frames when catching up. Null once capture has ended. */
    suspend fun nextPayload(): ByteArray? {
        var payload = frames.receiveCatching().getOrNull() ?: return null
        while (payload.size < MAX_PAYLOAD_BYTES) {
            payload += frames.tryReceive().getOrNull() ?: break
        }
        return payload
    }

    private fun captureLoop(first: OpenedMic) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        var current = first
        val gate = LiveMicGate(played, onHush, onInterrupt)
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
                gate.process(buffer.copyOf(), startMs, holdForToolCall).forEach { frames.trySend(it) }
                heardVoice = gate.heardVoice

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
            runCatching { current.recorder.stop() }
            current.release()
            frames.close()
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
        val emulator = isRunningOnEmulator()
        // VOICE_COMMUNICATION brings echo cancellation on phones but can be silent on emulators.
        val sources = if (emulator) {
            listOf(MediaRecorder.AudioSource.MIC, MediaRecorder.AudioSource.VOICE_RECOGNITION)
        } else {
            listOf(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                MediaRecorder.AudioSource.MIC
            )
        }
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
            val echo = if (emulator) null else enableEffect(AcousticEchoCanceler.isAvailable()) {
                AcousticEchoCanceler.create(session)
            }
            val noise = if (emulator) null else enableEffect(NoiseSuppressor.isAvailable()) {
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

private fun isRunningOnEmulator(): Boolean {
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

    /** Blocks until written. @return bytes written, or a value <= 0 on failure. */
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
    /** [pcm] is null for the end-of-turn marker. */
    private class Item(val generation: Int, val pcm: ByteArray?)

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
    private var isBuffering = false

    // Whether the server is still sending the current reply, and whether the rest of it is unwanted.
    private var isReceiving = false
    private var isSkipping = false

    /** Nothing playing and nothing waiting to be played. */
    val isIdle: Boolean
        get() = !isSpeaking && !isBuffering && queue.isEmpty()

    init {
        thread(name = "ifx-live-player", isDaemon = true) { Playback().run() }
    }

    @Synchronized
    fun enqueue(pcm: ByteArray) {
        isReceiving = true
        if (running && !isSkipping && pcm.size >= 2) queue.add(Item(generation.get(), pcm))
    }

    /** Tells the player no more audio follows, so it can finish without waiting for any. */
    @Synchronized
    fun endTurn() {
        isReceiving = false
        isSkipping = false
        if (running) queue.add(Item(generation.get(), null))
    }

    /** The server stopped replying because the user interrupted: drops everything queued so far. */
    @Synchronized
    fun interrupt() {
        isReceiving = false
        isSkipping = false
        generation.incrementAndGet()
    }

    /**
     * The user is talking over the reply. Silences it at once, including what is still to come:
     * the server takes a while to notice, and sometimes does not at all.
     */
    @Synchronized
    fun stopReply() {
        if (isIdle) return
        isSkipping = isReceiving
        generation.incrementAndGet()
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
                current = generation.get()
                resetTurn()
            }
            if (item != null && item.generation == current) {
                if (item.pcm == null) {
                    turnEnded = true
                } else {
                    isBuffering = true
                    if (ready.isEmpty()) waitingSince = System.currentTimeMillis()
                    turnEnded = false
                    ready.addLast(item.pcm)
                    readyBytes += item.pcm.size
                }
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

        private fun startFlowing() {
            if (!started) {
                synchronized(volumeLock) {
                    sink.start()
                    setVolume(1f)
                }
                started = true
                writtenFrames = 0
            }
            flowing = true
            fadeInSample = 0
            isResuming = true
            if (!isSpeaking) {
                isSpeaking = true
                onSpeakingChanged(true)
            }
        }

        private fun finishTurn() {
            if (started) {
                if (flowing) writeFadeOut()
                // Too short to start by itself: top up with silence until the sink begins.
                val missing = sink.startFrames - writtenFrames
                if (missing > 0) write(ByteArray(missing * 2))
                val deadline = System.currentTimeMillis() + queuedFrames() * 1000L / OUTPUT_SAMPLE_RATE + 500L
                while (running && current == generation.get() &&
                    queuedFrames() > 0 && System.currentTimeMillis() < deadline
                ) {
                    Thread.sleep(POLL_MS)
                }
            }
            resetTurn()
        }

        private fun resetTurn() {
            if (started) {
                if (queuedFrames() > 0) played.cutAt(audioClockMs())
                sink.stopAndClear()
            }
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
            while (offset < usable && running && current == generation.get()) {
                val heardAt = if (isResuming) audioClockMs() + queuedFrames() * 1000L / OUTPUT_SAMPLE_RATE else null
                val written = sink.write(pcm, offset, minOf(SLICE_BYTES, usable - offset))
                if (written <= 0) error("Audio output failed with code $written")
                played.write(pcm, offset, written, heardAt)
                isResuming = false
                offset += written
                writtenFrames += written / 2
            }
            if (offset >= 2) lastSample = pcm16At(pcm, offset / 2 - 1)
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
        private const val LOW_WATER_FRAMES = OUTPUT_SAMPLE_RATE / 1000 * 30
        private const val SLICE_BYTES = OUTPUT_SAMPLE_RATE / 1000 * 20 * 2
        private const val POLL_MS = 5L

        /** @return null if this device cannot open an audio output. */
        fun create(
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
                    .setAudioAttributes(assistantAudioAttributes())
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

private fun assistantAudioAttributes(): AudioAttributes = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_MEDIA)
    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
    .build()

/** Pauses music and videos from other apps, which would otherwise play into the microphone. */
internal class LiveAudioFocus(context: Context) {
    private val manager = context.getSystemService(AudioManager::class.java)
    private val request = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(assistantAudioAttributes())
            .build()
    } else {
        null
    }

    @Suppress("DEPRECATION")
    fun acquire() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                request?.let { manager?.requestAudioFocus(it) }
            } else {
                manager?.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            }
        }
    }

    @Suppress("DEPRECATION")
    fun release() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                request?.let { manager?.abandonAudioFocusRequest(it) }
            } else {
                manager?.abandonAudioFocus(null)
            }
        }
    }
}
