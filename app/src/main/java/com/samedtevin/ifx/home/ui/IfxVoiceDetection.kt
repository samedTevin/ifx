package com.samedtevin.ifx.home.ui

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Voice and echo analysis runs at 8 kHz: enough for speech, half the work. */
private const val ANALYSIS_RATE = 8_000
private const val SAMPLES_PER_MS = ANALYSIS_RATE / 1000
private const val FRAME_SAMPLES = MIC_FRAME_MS * SAMPLES_PER_MS

/** The clock shared by playback and capture. */
internal fun audioClockMs(): Long = System.nanoTime() / 1_000_000L

/**
 * Remembers what the loudspeaker played and when, so that the microphone gate can recognise the
 * assistant's own voice. Written by the playback thread, read by the capture thread.
 */
internal class PlayedAudio {
    private val ring = FloatArray(1 shl 16) // 8 seconds
    private var end = 0L // Everything from here on is silence.
    private var sum = 0
    private var count = 0

    /** @param restartAtMs when this audio will be heard; null if it directly follows the last. */
    @Synchronized
    fun write(pcm24k: ByteArray, offset: Int, length: Int, restartAtMs: Long?) {
        if (restartAtMs != null) skipTo(restartAtMs * SAMPLES_PER_MS)
        for (i in 0 until length / 2) {
            sum += pcm16At(pcm24k, offset / 2 + i)
            if (++count == OUTPUT_SAMPLE_RATE / ANALYSIS_RATE) {
                ring[slot(end++)] = sum.toFloat() / count
                sum = 0
                count = 0
            }
        }
    }

    /** Playback was stopped: what was written beyond [nowMs] is never heard. */
    @Synchronized
    fun cutAt(nowMs: Long) {
        end = minOf(end, nowMs * SAMPLES_PER_MS)
    }

    @Synchronized
    fun copy(startSample: Long, into: FloatArray, length: Int) {
        for (i in 0 until length) into[i] = at(startSample + i)
    }

    /** The loudest 10 ms (RMS) that was heard between two times. */
    @Synchronized
    fun level(fromMs: Long, toMs: Long): Float {
        val block = 10 * SAMPLES_PER_MS
        var loudest = 0f
        var start = maxOf(fromMs * SAMPLES_PER_MS, end - ring.size)
        val stop = minOf(toMs * SAMPLES_PER_MS, end)
        while (start < stop) {
            var energy = 0f
            for (i in start until start + block) at(i).let { energy += it * it }
            loudest = maxOf(loudest, energy / block)
            start += block
        }
        return sqrt(loudest)
    }

    /** The average level (RMS) that was heard between two times. */
    @Synchronized
    fun averageLevel(fromMs: Long, toMs: Long): Float {
        var energy = 0f
        for (i in fromMs * SAMPLES_PER_MS until toMs * SAMPLES_PER_MS) at(i).let { energy += it * it }
        return sqrt(energy / ((toMs - fromMs) * SAMPLES_PER_MS))
    }

    private fun skipTo(sample: Long) {
        for (i in maxOf(end, sample - ring.size) until sample) ring[slot(i)] = 0f
        end = maxOf(end, sample)
    }

    private fun at(sample: Long) = if (sample < end && sample >= end - ring.size) ring[slot(sample)] else 0f

    private fun slot(sample: Long) = (sample and (ring.size - 1L)).toInt()
}

/**
 * Finds out how long the assistant's voice takes from the player to the microphone.
 *
 * That depends on the device: tens of milliseconds on a phone, over a second on an emulator. Each
 * half second of microphone audio is compared with everything played shortly before (GCC-PHAT).
 * An echo keeps matching at the same delay, so the evidence adds up; another voice never does.
 */
internal class EchoFinder(private val played: PlayedAudio) {
    private val block = FloatArray(BLOCK_FRAMES * FRAME_SAMPLES)
    private var filled = 0
    private var blockStart = 0L

    private val fft = Fft(FFT_SIZE)
    private val re = FloatArray(FFT_SIZE)
    private val im = FloatArray(FFT_SIZE)
    private val reference = FloatArray(MAX_LAG + block.size)
    private val match = FloatArray(MAX_LAG + 1)
    private val evidence = FloatArray(MAX_LAG + 1)

    /** The echo's delay in ms, or null while no echo was ever recognised. */
    var delayMs: Int? = null
        private set

    /** How much of the last block was echo, from 0 to 1. Rooms and loudspeakers keep it below 1. */
    var echoShare = 0f
        private set

    var onDelayFound: (Int) -> Unit = {}

    fun restartBlock() {
        filled = 0
    }

    /** @return true if this frame completed a block and the block was examined. */
    fun add(frame: FloatArray, startMs: Long): Boolean {
        if (filled == 0) blockStart = startMs * SAMPLES_PER_MS
        frame.copyInto(block, filled, 0, FRAME_SAMPLES)
        filled += FRAME_SAMPLES
        if (filled < block.size) return false
        filled = 0
        examine()
        return true
    }

    private fun examine() {
        echoShare = 0f
        if (rmsOf(block) < MIN_BLOCK_RMS) return
        played.copy(blockStart - MAX_LAG, reference, reference.size)
        if (rmsOf(reference) < MIN_BLOCK_RMS) return
        correlate()

        val now = strongest(match)
        for (i in evidence.indices) evidence[i] = evidence[i] * EVIDENCE_DECAY + match[i]
        val overall = strongest(evidence)
        val before = delayMs
        when {
            now.strength >= SURE_IN_ONE_BLOCK -> {
                delayMs = now.lag / SAMPLES_PER_MS
                // The delay moved, e.g. because the audio route changed: old evidence is void.
                if (abs(now.lag - overall.lag) > SAME_LAG) match.copyInto(evidence)
            }
            // Old evidence alone must not outvote a block that does not match it.
            overall.strength >= SURE_OVER_TIME && abs(match[overall.lag]) >= SUPPORTS ->
                delayMs = overall.lag / SAMPLES_PER_MS
        }
        val delay = delayMs ?: return
        echoShare = shareAt(delay * SAMPLES_PER_MS)
        if (before == null || abs(before - delay) > 20) onDelayFound(delay)
    }

    private fun shareAt(lag: Int): Float {
        var best = 0f
        for (l in maxOf(0, lag - SAME_LAG)..minOf(MAX_LAG, lag + SAME_LAG)) {
            var cross = 0f
            var mic = 1f
            var ref = 1f
            for (i in block.indices) {
                val a = block[i]
                val b = reference[MAX_LAG - l + i]
                cross += a * b
                mic += a * a
                ref += b * b
            }
            best = maxOf(best, abs(cross) / sqrt(mic * ref))
        }
        return best
    }

    /** Fills [match] with the similarity per lag, scaled so that unrelated sound has RMS 1. */
    private fun correlate() {
        re.fill(0f)
        im.fill(0f)
        // Two real signals in one complex transform.
        block.copyInto(re)
        reference.copyInto(im)
        fft.transform(re, im)
        for (k in 1 until FFT_SIZE / 2) {
            val n = FFT_SIZE - k
            val micRe = (re[k] + re[n]) / 2
            val micIm = (im[k] - im[n]) / 2
            val refRe = (im[k] + im[n]) / 2
            val refIm = (re[n] - re[k]) / 2
            // reference * conj(mic), keeping only the phase. Conjugated for the inverse transform.
            val x = refRe * micRe + refIm * micIm
            val y = refIm * micRe - refRe * micIm
            val scale = if (k in SPEECH_BAND) 1 / (sqrt(x * x + y * y) + 1e-6f) else 0f
            re[k] = x * scale
            im[k] = -y * scale
            re[n] = re[k]
            im[n] = -im[k]
        }
        for (k in intArrayOf(0, FFT_SIZE / 2)) {
            re[k] = 0f
            im[k] = 0f
        }
        fft.transform(re, im)
        for (lag in 0..MAX_LAG) match[lag] = re[MAX_LAG - lag]
        val scale = 1f / (rmsOf(match) + 1e-6f)
        for (i in match.indices) match[i] *= scale
    }

    private class Peak(val lag: Int, val strength: Float)

    private fun strongest(values: FloatArray): Peak {
        var best = 0
        for (i in values.indices) if (abs(values[i]) > abs(values[best])) best = i
        return Peak(best, abs(values[best]) / (rmsOf(values) + 1e-6f))
    }

    companion object {
        const val MAX_DELAY_MS = 2_500
        const val BLOCK_FRAMES = 480 / MIC_FRAME_MS
        private const val MAX_LAG = MAX_DELAY_MS * SAMPLES_PER_MS
        private const val FFT_SIZE = 32_768
        private val SPEECH_BAND = 200 * FFT_SIZE / ANALYSIS_RATE..3_600 * FFT_SIZE / ANALYSIS_RATE
        private const val SAME_LAG = 5 * SAMPLES_PER_MS
        private const val MIN_BLOCK_RMS = 30f
        private const val EVIDENCE_DECAY = 0.8f

        // Measured with real speech: another voice reached 15, both in one block and over time.
        private const val SURE_IN_ONE_BLOCK = 18f
        private const val SURE_OVER_TIME = 17f
        private const val SUPPORTS = 5f
    }
}

private fun rmsOf(values: FloatArray): Float {
    var energy = 0.0
    for (v in values) energy += v * v
    return sqrt(energy / values.size).toFloat()
}

/** In-place forward FFT for a power-of-two [size]. */
private class Fft(private val size: Int) {
    private val cosTable = FloatArray(size / 2) { cos(-2 * PI * it / size).toFloat() }
    private val sinTable = FloatArray(size / 2) { sin(-2 * PI * it / size).toFloat() }

    fun transform(re: FloatArray, im: FloatArray) {
        var j = 0
        for (i in 1 until size) {
            var bit = size shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j or bit
            if (i < j) {
                re[i] = re[j].also { re[j] = re[i] }
                im[i] = im[j].also { im[j] = im[i] }
            }
        }
        var length = 2
        while (length <= size) {
            val half = length / 2
            val step = size / length
            for (start in 0 until size step length) {
                for (k in 0 until half) {
                    val a = start + k
                    val b = a + half
                    val c = cosTable[k * step]
                    val s = sinTable[k * step]
                    val x = re[b] * c - im[b] * s
                    val y = re[b] * s + im[b] * c
                    re[b] = re[a] - x
                    im[b] = im[a] - y
                    re[a] += x
                    im[a] += y
                }
            }
            length *= 2
        }
    }
}

/** Tells a voice from the room's noise, however loud either of them is. */
internal class VoiceDetector {
    /** The last frame at 8 kHz without rumble, for [EchoFinder]. */
    val samples = FloatArray(FRAME_SAMPLES)

    var rms = 0f
        private set

    /** Sounds with a pitch: every syllable has one, clicks and fans do not. */
    var isVoiced = false
        private set

    /** Clearly louder than the room. Catches whispering and hissing sounds. */
    var isLoud = false
        private set

    /** The room's noise level; a guess until the room was heard for a moment. */
    val floor: Float
        get() = if (knowsRoom) (minOf(minima.min(), currentMinimum) * 1.25f).coerceIn(15f, 2_000f) else 75f

    val knowsRoom get() = framesHeard >= 320 / MIC_FRAME_MS
    private var framesHeard = 0

    // The quietest moment of the last seconds. Speech has pauses, so it does not raise this.
    private val minima = FloatArray(8) { Float.MAX_VALUE }
    private var currentMinimum = Float.MAX_VALUE
    private var framesInMinimum = 0
    private var bucket = 0
    private var previousRms = Float.NaN
    private var lastIn = 0f
    private var lastOut = 0f

    fun analyze(pcm: ByteArray, learnRoom: Boolean) {
        var energy = 0f
        for (i in 0 until FRAME_SAMPLES) {
            val a = highPass(pcm, i * 2)
            val b = highPass(pcm, i * 2 + 1)
            energy += a * a + b * b
            samples[i] = (a + b) / 2
        }
        rms = sqrt(energy / (FRAME_SAMPLES * 2))
        if (learnRoom) learnRoom()
        isVoiced = isAboveRoom(rms) && periodicity() >= 0.6f
        isLoud = knowsRoom && rms >= maxOf(150f, floor * 2.2f)
    }

    fun isAboveRoom(rms: Float) = rms >= maxOf(30f, floor * 1.6f)

    private fun highPass(pcm: ByteArray, index: Int): Float {
        val x = if (index * 2 + 1 < pcm.size) pcm16At(pcm, index).toFloat() else 0f
        lastOut = x - lastIn + 0.96f * lastOut
        lastIn = x
        return lastOut
    }

    private fun learnRoom() {
        if (framesHeard > 0) currentMinimum = minOf(currentMinimum, (rms + previousRms) / 2)
        previousRms = rms
        framesHeard++
        if (++framesInMinimum == 500 / MIC_FRAME_MS) {
            minima[bucket] = currentMinimum
            bucket = (bucket + 1) % minima.size
            currentMinimum = Float.MAX_VALUE
            framesInMinimum = 0
        }
    }

    /** 1 for a perfectly repeating wave between 70 and 400 Hz, near 0 for noise. */
    private fun periodicity(): Float {
        val longest = ANALYSIS_RATE / 70
        val window = FRAME_SAMPLES - longest
        var best = 0f
        for (lag in ANALYSIS_RATE / 400..longest) {
            var cross = 0f
            var first = 1e-3f
            var second = 1e-3f
            for (i in 0 until window) {
                val a = samples[i]
                val b = samples[i + lag]
                cross += a * b
                first += a * a
                second += b * b
            }
            best = maxOf(best, cross / sqrt(first * second))
        }
        return best
    }
}

/**
 * Decides what the server hears for each microphone frame.
 *
 * - Room noise and clicks are replaced by silence, so they cannot trigger or interrupt a reply.
 * - A voice, however quiet, goes through untouched together with the half second before it.
 * - The assistant's own voice coming back from the loudspeaker never goes through, no matter how
 *   late it arrives. While that is possible a voice is first compared with what was played, which
 *   costs no words: everything held back is sent as soon as it is known to be the user.
 * - A voice clearly louder than that echo goes through, so the user can interrupt.
 */
internal class LiveMicGate(private val played: PlayedAudio = PlayedAudio()) {
    private class Frame(val pcm: ByteArray, val startMs: Long, var voiced: Boolean, val loud: Boolean, val rms: Float) {
        /** Free of echo, as far as is known. */
        var clean = true

        /** So close to an echo that it may be sent along with speech, but is no proof of any. */
        var nearEcho = false

        /** Contains echo, but something much louder too. */
        var overEcho = false
    }

    private val detector = VoiceDetector()
    private val echo = EchoFinder(played)
    private val recent = ArrayDeque<Frame>()
    private val waiting = ArrayDeque<ByteArray>()
    private val silence = ByteArray(MIC_FRAME_BYTES)

    private var isOpen = false
    private var isInterrupting = false
    private var quietFrames = 0
    private var examinedBlocks = 0
    private var framesSinceVoice = Int.MAX_VALUE / 2

    // How loud the echo is compared with what was played.
    private var echoGain = 0f
    private var echoFrames = 0
    private var usualEchoShare = 0f

    // Headphones or good echo cancellation: the assistant was heard for long enough without echo.
    private var hasNoEcho = false
    private val loudlyPlayed = IntArray(EchoFinder.MAX_DELAY_MS / 100 + 1)
    private val butSilent = IntArray(loudlyPlayed.size)

    /** 0 while no voice is being sent, up to 1 for a loud one. */
    var level = 0f
        private set

    /** Whether anyone has spoken yet. */
    var heardVoice = false
        private set

    var onEchoDelayFound: (Int) -> Unit by echo::onDelayFound

    /**
     * @param startMs when the frame was recorded, on [audioClockMs].
     * @return the frames to send, oldest first. Empty while they are held for a tool call.
     */
    fun process(pcm: ByteArray, startMs: Long, holdForToolCall: Boolean = false): List<ByteArray> {
        val send = decide(pcm, startMs)
        if (holdForToolCall) {
            // Gemini can close the socket if audio arrives while a tool call is pending.
            send.filterTo(waiting) { it !== silence }
            while (waiting.size > MAX_WAITING_FRAMES) waiting.removeFirst()
            return emptyList()
        }
        if (waiting.isEmpty()) return send
        return (waiting + send).also { waiting.clear() }
    }

    private fun decide(pcm: ByteArray, startMs: Long): List<ByteArray> {
        val echoIsPossible = isHeard(startMs - EchoFinder.MAX_DELAY_MS, startMs + MIC_FRAME_MS)
        detector.analyze(pcm, learnRoom = !echoIsPossible)
        val frame = Frame(pcm, startMs, detector.isVoiced, detector.isLoud, detector.rms)
        val hasSound = frame.voiced || frame.loud
        if (hasSound && framesSinceVoice > HANG_FRAMES) {
            examinedBlocks = 0
            echo.restartBlock()
        }
        framesSinceVoice = if (hasSound) 0 else framesSinceVoice + 1

        if (echoIsPossible) {
            if (echo.add(detector.samples, startMs)) {
                examinedBlocks++
                if (echo.delayMs != null) {
                    hasNoEcho = false
                    recent.forEach(::judge)
                    learnFromBlock()
                    // The user has finished; what is left is the rest of the assistant's words.
                    if (isInterrupting && !isMostlyUser()) close()
                }
            }
            watchForNoEcho(startMs, hasSound)
        }
        judge(frame)
        learnEchoLevel(frame)

        if (isOpen) return listOf(whileOpen(frame, hasSound))

        level = 0f
        recent.addLast(frame)
        val limit = if (echoIsPossible) MAX_HELD_FRAMES else PRE_ROLL_FRAMES + LOUD_WINDOW
        while (recent.size > limit) recent.removeFirst()

        if (!detector.knowsRoom && !echoIsPossible) return listOf(silence)
        // The first frames were judged before the room was known: a hum may have passed for a voice.
        if (!heardVoice) recent.forEach { it.voiced = it.voiced && detector.isAboveRoom(it.rms) }

        val neededBlocks = if (!echoIsPossible) 0 else if (echo.delayMs != null || hasNoEcho) 1 else 2
        if (examinedBlocks >= neededBlocks) {
            val speech = startOfSpeech()
            if (speech >= 0) return open(speech, interrupting = false)
            val interruption = startOfInterruption()
            if (interruption >= 0) return open(interruption, interrupting = true)
        }
        return listOf(silence)
    }

    private fun open(firstVoice: Int, interrupting: Boolean): List<ByteArray> {
        isOpen = true
        isInterrupting = interrupting
        heardVoice = true
        quietFrames = 0
        level = levelOf(recent.last().rms)
        // An interrupting user drowns out the echo, so their softer syllables are sent as well.
        return recent.drop(maxOf(0, firstVoice - if (interrupting) 2 else PRE_ROLL_FRAMES))
            .filter { interrupting || it.clean && !(it.nearEcho && !it.voiced && !it.loud) }
            .map { it.pcm }
            .also { recent.clear() }
    }

    private fun whileOpen(frame: Frame, hasSound: Boolean): ByteArray {
        val passes = frame.clean || isInterrupting
        quietFrames = if (hasSound && frame.clean) 0 else quietFrames + 1
        if (quietFrames > HANG_FRAMES) close()
        level = if (hasSound && passes) levelOf(frame.rms) else 0f
        return if (passes) frame.pcm else silence
    }

    private fun close() {
        isOpen = false
        isInterrupting = false
    }

    /** Marks whether [frame] was recorded while the assistant's voice reached the microphone. */
    private fun judge(frame: Frame) {
        val delay = echo.delayMs
        val from = frame.startMs - (delay ?: 0)
        val to = from + MIC_FRAME_MS
        val hasEcho = when {
            delay != null -> isHeard(from - REVERB_MS, to + 40)
            hasNoEcho -> isHeard(from - 40, to)
            else -> isHeard(from - UNKNOWN_DELAY_MS, to)
        }
        frame.nearEcho = !hasEcho && delay != null && isHeard(from - REVERB_MS - 120, to + 160)
        frame.overEcho = hasEcho && isLouderThanEcho(frame)
        frame.clean = !hasEcho || frame.overEcho
    }

    private fun isLouderThanEcho(frame: Frame): Boolean =
        echoFrames >= ECHO_LEARNING_FRAMES && (frame.voiced || frame.loud) &&
            frame.rms >= maxOf(
                if (hasNoEcho) MIN_INTERRUPTION_RMS / 2 else MIN_INTERRUPTION_RMS,
                detector.floor * 3,
                playedWithReverb(frame) * echoGain * 2
            )

    /** The level of what was played for this frame, including what still lingers in the room. */
    private fun playedWithReverb(frame: Frame): Float {
        val start = frame.startMs - (echo.delayMs ?: 0)
        var energy = 0f
        var weight = 1f
        for (i in 0..4) {
            val level = played.averageLevel(start - i * MIC_FRAME_MS - 20, start - i * MIC_FRAME_MS + MIC_FRAME_MS)
            energy = maxOf(energy, level * level * weight)
            weight *= 0.5f
        }
        return maxOf(sqrt(energy), AUDIBLE_RMS)
    }

    private fun learnEchoLevel(frame: Frame) {
        if (frame.clean || (echo.delayMs == null && !hasNoEcho)) return
        // A user's softer syllables must not pass for a louder echo.
        val limit = if (echoFrames >= ECHO_LEARNING_FRAMES) echoGain * 2 else 4f
        val ratio = minOf(frame.rms / playedWithReverb(frame), limit)
        echoFrames++
        echoGain += (ratio - echoGain) * maxOf(0.05f, 1f / echoFrames)
    }

    /** Loud, but just as similar to what was played as ever: somebody turned up the volume. */
    private fun learnFromBlock() {
        val frames = recent.takeLast(EchoFinder.BLOCK_FRAMES).filter { !it.clean || it.overEcho }
        if (frames.size < EchoFinder.BLOCK_FRAMES / 2 || isMostlyUser()) return
        usualEchoShare += (echo.echoShare - usualEchoShare) * if (usualEchoShare == 0f) 1f else 0.2f
        if (frames.count { it.overEcho } >= 2) {
            echoGain = frames.maxOf { it.rms / playedWithReverb(it) }
            recent.forEach(::judge)
        }
    }

    /** The echo no longer explains what is heard. */
    private fun isMostlyUser() = echo.echoShare < usualEchoShare * 0.6f

    /** Rules out one possible delay after the other: loud words were played, yet the room was silent. */
    private fun watchForNoEcho(startMs: Long, hasSound: Boolean) {
        if (echo.delayMs != null || hasNoEcho) return
        for (i in loudlyPlayed.indices) {
            val from = startMs - i * 100L
            if (played.averageLevel(from, from + MIC_FRAME_MS) < LOUD_WORDS_RMS) continue
            loudlyPlayed[i]++
            if (!hasSound) butSilent[i]++
        }
        hasNoEcho = loudlyPlayed.indices.all { loudlyPlayed[it] >= 15 && butSilent[it] >= loudlyPlayed[it] * 0.7f }
        if (hasNoEcho) {
            echoGain = 0.02f
            echoFrames = ECHO_LEARNING_FRAMES
            recent.forEach(::judge)
        }
    }

    /** @return the index of the first voiced frame in [recent], or -1 if nobody is speaking. */
    private fun startOfSpeech(): Int {
        fun proof(i: Int) = recent[i].clean && !recent[i].nearEcho && !recent[i].overEcho
        return firstWindow(VOICED_WINDOW, VOICED_FRAMES) { proof(it) && recent[it].voiced }
            ?: firstWindow(LOUD_WINDOW, LOUD_FRAMES) { proof(it) && recent[it].loud }
            ?: -1
    }

    private fun startOfInterruption(): Int {
        if (echo.delayMs != null && !isMostlyUser()) return -1
        return firstWindow(OVER_ECHO_WINDOW, OVER_ECHO_FRAMES) { recent[it].overEcho } ?: -1
    }

    private inline fun firstWindow(size: Int, needed: Int, matches: (Int) -> Boolean): Int? {
        val hits = BooleanArray(recent.size) { matches(it) }
        for (start in hits.indices) {
            if (!hits[start]) continue
            var found = 0
            for (i in start until minOf(start + size, hits.size)) if (hits[i]) found++
            if (found >= needed) return start
        }
        return null
    }

    private fun isHeard(fromMs: Long, toMs: Long) = played.level(fromMs, toMs) > AUDIBLE_RMS

    private fun levelOf(rms: Float) = (rms / 3_800f).coerceIn(0.14f, 1f)

    companion object {
        const val PRE_ROLL_FRAMES = 480 / MIC_FRAME_MS
        const val HANG_FRAMES = 880 / MIC_FRAME_MS
        private const val MAX_HELD_FRAMES = 4_000 / MIC_FRAME_MS
        private const val MAX_WAITING_FRAMES = 6_000 / MIC_FRAME_MS

        // Speech has two voiced frames close together, or hisses for a third of a second.
        private const val VOICED_WINDOW = 6
        private const val VOICED_FRAMES = 2
        private const val LOUD_WINDOW = 10
        private const val LOUD_FRAMES = 8
        private const val OVER_ECHO_WINDOW = 8
        private const val OVER_ECHO_FRAMES = 5

        private const val AUDIBLE_RMS = 100f
        private const val LOUD_WORDS_RMS = 1_500f
        private const val REVERB_MS = 160
        private const val UNKNOWN_DELAY_MS = 300
        private const val ECHO_LEARNING_FRAMES = 1_000 / MIC_FRAME_MS
        private const val MIN_INTERRUPTION_RMS = 500f
    }
}
