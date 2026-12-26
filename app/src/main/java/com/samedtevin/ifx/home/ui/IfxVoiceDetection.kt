package com.samedtevin.ifx.home.ui

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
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
    private val energy = FloatArray(ring.size / BLOCK) // Of each block in [ring], to look up levels quickly.
    private var end = 0L // Everything from here on is silence.
    private var sum = 0
    private var count = 0
    private var volume = 1f

    /** What was written, but is only heard once playback goes on. Null while it is not paused. */
    private var postponed: ArrayList<Float>? = null

    /** @param restartAtMs when this audio will be heard; null if it directly follows the last. */
    @Synchronized
    fun write(pcm24k: ByteArray, offset: Int, length: Int, restartAtMs: Long?) {
        if (restartAtMs != null) skipTo(restartAtMs * SAMPLES_PER_MS)
        for (i in 0 until length / 2) {
            sum += pcm16At(pcm24k, offset / 2 + i)
            if (++count == OUTPUT_SAMPLE_RATE / ANALYSIS_RATE) {
                append(volume * sum / count)
                sum = 0
                count = 0
            }
        }
    }

    /** The volume was changed: also applies to what was written, but is heard after [nowMs]. */
    @Synchronized
    fun setVolume(nowMs: Long, volume: Float) {
        val from = maxOf(nowMs * SAMPLES_PER_MS, end - ring.size)
        for (i in from until end) ring[slot(i)] *= volume / this.volume
        this.volume = volume
        for (block in from / BLOCK..end / BLOCK) measure(block)
    }

    /** Playback is held: what was written beyond [nowMs] is heard after [resume]. */
    @Synchronized
    fun pause(nowMs: Long) {
        if (postponed != null) return
        val rest = ArrayList<Float>()
        for (i in maxOf(nowMs * SAMPLES_PER_MS, end - ring.size) until end) rest.add(at(i))
        cutAt(nowMs)
        postponed = rest
    }

    @Synchronized
    fun resume(nowMs: Long) {
        val rest = postponed ?: return
        postponed = null
        skipTo(nowMs * SAMPLES_PER_MS)
        rest.forEach(::append)
    }

    /** Playback was stopped: what was written beyond [nowMs] is never heard. */
    @Synchronized
    fun cutAt(nowMs: Long) {
        postponed = null
        end = minOf(end, nowMs * SAMPLES_PER_MS)
        measure(end / BLOCK)
    }

    @Synchronized
    fun copy(startSample: Long, into: FloatArray, length: Int) {
        for (i in 0 until length) into[i] = at(startSample + i)
    }

    /** The loudest 8 ms (RMS) that was heard between two times, give or take 8 ms. */
    @Synchronized
    fun level(fromMs: Long, toMs: Long): Float {
        val first = maxOf(fromMs * SAMPLES_PER_MS, end - ring.size) / BLOCK
        val last = (minOf(toMs * SAMPLES_PER_MS, end) - 1) / BLOCK
        var loudest = 0f
        for (block in first..last) loudest = maxOf(loudest, energy[slot(block * BLOCK) / BLOCK])
        return sqrt(loudest / BLOCK)
    }

    /** The average level (RMS) that was heard between two times. */
    @Synchronized
    fun averageLevel(fromMs: Long, toMs: Long): Float {
        var energy = 0f
        for (i in fromMs * SAMPLES_PER_MS until toMs * SAMPLES_PER_MS) at(i).let { energy += it * it }
        return sqrt(energy / ((toMs - fromMs) * SAMPLES_PER_MS))
    }

    private fun skipTo(sample: Long) {
        end = maxOf(end, sample - ring.size)
        while (end < sample) append(0f)
    }

    private fun append(value: Float) {
        postponed?.let {
            it.add(value)
            return
        }
        val slot = slot(end++)
        ring[slot] = value
        energy[slot / BLOCK] = value * value + if (slot % BLOCK == 0) 0f else energy[slot / BLOCK]
    }

    private fun measure(block: Long) {
        var total = 0f
        for (i in block * BLOCK until minOf((block + 1) * BLOCK, end)) total += ring[slot(i)].let { it * it }
        energy[slot(block * BLOCK) / BLOCK] = total
    }

    private fun at(sample: Long) = if (sample < end && sample >= end - ring.size) ring[slot(sample)] else 0f

    private fun slot(sample: Long) = (sample and (ring.size - 1L)).toInt()

    private companion object {
        const val BLOCK = 8 * SAMPLES_PER_MS
    }
}

/**
 * Finds out how long the assistant's voice takes from the player to the microphone.
 *
 * That depends on the device: tens of milliseconds on a phone, over a second on an emulator. Each
 * half second of microphone audio is compared with everything played shortly before (GCC-PHAT).
 * An echo keeps matching at the same delay, so the evidence adds up; another voice never does.
 */
internal class EchoFinder(private val played: PlayedAudio, maxDelayMs: Int = MAX_DELAY_MS) {
    private val maxLag = maxDelayMs * SAMPLES_PER_MS
    private val block = FloatArray(BLOCK_FRAMES * FRAME_SAMPLES)
    private var filled = 0
    private var blockStart = 0L

    private val reference = FloatArray(maxLag + block.size)
    private val fftSize = generateSequence(1) { it * 2 }.first { it >= reference.size + block.size }
    private val speechBand = 200 * fftSize / ANALYSIS_RATE..3_600 * fftSize / ANALYSIS_RATE
    private val fft = Fft(fftSize)
    private val re = FloatArray(fftSize)
    private val im = FloatArray(fftSize)
    private val match = FloatArray(maxLag + 1)
    private val evidence = FloatArray(maxLag + 1)

    /** The echo's delay in samples, or null while no echo was ever recognised. */
    var delay: Int? = null
        private set

    /** How much of the last block was echo, from 0 to 1. Rooms and loudspeakers keep it below 1. */
    var echoShare = 0f
        private set

    /** Whether the last block was silent, so that its [echoShare] means nothing. */
    var wasSilent = false
        private set

    /** Whether the reply that is playing now was seen to arrive after [delay]. */
    var isAligned = false
        private set

    var onDelayFound: (Int) -> Unit = {}

    fun restartBlock() {
        filled = 0
    }

    /** Playback may start with a slightly different delay each time. */
    fun onNewReply() {
        isAligned = false
    }

    /** @return true if this frame completed a block and the block was examined. */
    fun add(frame: FloatArray, startSample: Long): Boolean {
        if (filled == 0) blockStart = startSample
        frame.copyInto(block, filled, 0, FRAME_SAMPLES)
        filled += FRAME_SAMPLES
        if (filled < block.size) return false
        filled = 0
        examine()
        return true
    }

    private fun examine() {
        echoShare = 0f
        wasSilent = rmsOf(block) < MIN_BLOCK_RMS
        if (wasSilent) return
        played.copy(blockStart - maxLag, reference, reference.size)
        if (rmsOf(reference) < MIN_BLOCK_RMS) return
        correlate()

        val now = strongest(match)
        for (i in evidence.indices) evidence[i] = evidence[i] * EVIDENCE_DECAY + match[i]
        val overall = strongest(evidence)
        val before = delay
        when {
            now.strength >= SURE_IN_ONE_BLOCK -> {
                delay = now.lag
                // The delay moved, e.g. because the audio route changed: old evidence is void.
                if (abs(now.lag - overall.lag) > SAME_LAG) match.copyInto(evidence)
            }
            // Old evidence alone must not outvote a block that does not match it.
            overall.strength >= SURE_OVER_TIME && abs(match[overall.lag]) >= SUPPORTS -> delay = overall.lag
        }
        val found = delay ?: return
        echoShare = shareAt(found)
        val support = (maxOf(0, found - SAME_LAG)..minOf(maxLag, found + SAME_LAG)).maxOf { abs(match[it]) }
        if (support >= SUPPORTS) isAligned = true else if (now.strength >= SUPPORTS * 2) isAligned = false
        if (before == null || abs(before - found) > 20 * SAMPLES_PER_MS) onDelayFound(found / SAMPLES_PER_MS)
    }

    private fun shareAt(lag: Int): Float = similarity(block) { reference.getOrElse(maxLag - lag + it) { 0f } }

    /** The same for any stretch of audio, given what was played from [delay] and [SAME_LAG] before it. */
    fun shareOf(heard: FloatArray, startSample: Long): Float {
        val source = FloatArray(heard.size + 2 * SAME_LAG)
        played.copy(startSample - (delay ?: return 0f) - SAME_LAG, source, source.size)
        return similarity(heard) { source[SAME_LAG + it] }
    }

    /** The best match when shifted by up to [SAME_LAG] either way. */
    private inline fun similarity(heard: FloatArray, playedAt: (Int) -> Float): Float {
        var energy = 1f
        for (v in heard) energy += v * v
        var best = 0f
        for (shift in -SAME_LAG..SAME_LAG) {
            var cross = 0f
            var other = 1f
            for (i in heard.indices) {
                val b = playedAt(i + shift)
                cross += heard[i] * b
                other += b * b
            }
            best = maxOf(best, abs(cross) / sqrt(energy * other))
        }
        return best
    }

    /** Fills [match] with the similarity per lag, scaled so that unrelated sound has RMS 1. */
    private fun correlate() {
        re.fill(0f)
        im.fill(0f)
        // Two real signals in one complex transform.
        copySoftened(block, re)
        copySoftened(reference, im)
        fft.transform(re, im)
        for (k in 1 until fftSize / 2) {
            val n = fftSize - k
            val micRe = (re[k] + re[n]) / 2
            val micIm = (im[k] - im[n]) / 2
            val refRe = (im[k] + im[n]) / 2
            val refIm = (re[n] - re[k]) / 2
            // reference * conj(mic), keeping only the phase. Conjugated for the inverse transform.
            val x = refRe * micRe + refIm * micIm
            val y = refIm * micRe - refRe * micIm
            val scale = if (k in speechBand) 1 / (sqrt(x * x + y * y) + 1e-6f) else 0f
            re[k] = x * scale
            im[k] = -y * scale
            re[n] = re[k]
            im[n] = -im[k]
        }
        for (k in intArrayOf(0, fftSize / 2)) {
            re[k] = 0f
            im[k] = 0f
        }
        fft.transform(re, im)
        for (lag in 0..maxLag) match[lag] = re[maxLag - lag]
        val scale = 1f / (rmsOf(match) + 1e-6f)
        for (i in match.indices) match[i] *= scale
    }

    /** Both are cut out of the middle of words. Those edges would match each other at [maxLag]. */
    private fun copySoftened(from: FloatArray, to: FloatArray) {
        from.copyInto(to)
        for (i in 0 until SOFT_EDGE) {
            to[i] *= i / SOFT_EDGE.toFloat()
            to[from.size - 1 - i] *= i / SOFT_EDGE.toFloat()
        }
    }

    private class Peak(val lag: Int, val strength: Float)

    private fun strongest(values: FloatArray): Peak {
        var best = 0
        for (i in 0..maxLag - 2 * SOFT_EDGE) if (abs(values[i]) > abs(values[best])) best = i
        return Peak(best, abs(values[best]) / (rmsOf(values) + 1e-6f))
    }

    companion object {
        const val MAX_DELAY_MS = 2_500
        const val BLOCK_FRAMES = 480 / MIC_FRAME_MS
        private const val SOFT_EDGE = 20 * SAMPLES_PER_MS
        private const val SAME_LAG = 5 * SAMPLES_PER_MS
        private const val MIN_BLOCK_RMS = 30f
        private const val EVIDENCE_DECAY = 0.8f

        // Measured with real speech: another voice reached 15, both in one block and over time.
        private const val SURE_IN_ONE_BLOCK = 18f
        private const val SURE_OVER_TIME = 17f
        private const val SUPPORTS = 5f
    }
}

/**
 * Subtracts the assistant's voice from the microphone, so that a user talking at the same time can
 * be heard although a phone's loudspeaker is louder than they are.
 *
 * It learns how the loudspeaker and the room change the sound (a Kalman filter per frequency) and
 * learns least while the user is talking. What it cannot model is left over, typically a quarter.
 */
internal class EchoCanceller(private val played: PlayedAudio) {
    private val fft = Fft(SIZE)
    private val roomRe = FloatArray(SIZE)
    private val roomIm = FloatArray(SIZE)
    private val doubt = FloatArray(SIZE) { 1f }
    private val unexplained = FloatArray(SIZE) { 1_000f }
    private val refRe = FloatArray(SIZE)
    private val refIm = FloatArray(SIZE)
    private val re = FloatArray(SIZE)
    private val im = FloatArray(SIZE)

    private class Heard(val mic: FloatArray, val startSample: Long)

    private var delay: Int? = null
    private val latest = ArrayDeque<Heard>()

    // The room as it was known before this reply.
    private val knownRe = FloatArray(SIZE)
    private val knownIm = FloatArray(SIZE)

    /** Each reply can start some milliseconds early or late, which first spoils what was learned. */
    fun onNewReply() {
        roomRe.copyInto(knownRe)
        roomIm.copyInto(knownIm)
    }

    /**
     * Shifts along if the echo arrives earlier or later than before.
     * @return false if what was learned about the room does not help at the new delay.
     */
    fun follow(found: Int): Boolean {
        val current = delay
        if (current == null) delay = found
        if (current == null || current == found) return true
        val best = (found - 1..found + 1).minBy { leftover(it, knownRe, knownIm) }
        if (leftover(best, knownRe, knownIm) < leftover(current, roomRe, roomIm) * 0.8f) {
            delay = best
            knownRe.copyInto(roomRe)
            knownIm.copyInto(roomIm)
            return true
        }
        if (abs(found - current) <= LEAD / 2) return true
        delay = found
        return false
    }

    /** What would be left of the latest frames, as energy. */
    private fun leftover(delay: Int, roomRe: FloatArray, roomIm: FloatArray): Float {
        var energy = 0f
        for (frame in latest) {
            predict(frame.startSample, delay, roomRe, roomIm)
            for (i in 0 until FRAME_SAMPLES) (frame.mic[i] - re[SIZE - FRAME_SAMPLES + i] / SIZE).let { energy += it * it }
        }
        return energy
    }

    /** Puts the expected echo at the end of [re], and the spectrum of what was played in [refRe] and [refIm]. */
    private fun predict(startSample: Long, delay: Int, roomRe: FloatArray, roomIm: FloatArray) {
        played.copy(startSample - delay + LEAD - (SIZE - FRAME_SAMPLES), refRe, SIZE)
        refIm.fill(0f)
        fft.transform(refRe, refIm)
        for (k in 0 until SIZE) {
            re[k] = roomRe[k] * refRe[k] - roomIm[k] * refIm[k]
            im[k] = -(roomRe[k] * refIm[k] + roomIm[k] * refRe[k])
        }
        fft.transform(re, im)
    }

    fun subtract(mic: FloatArray, startSample: Long): FloatArray {
        latest.addLast(Heard(mic.copyOf(), startSample))
        if (latest.size > COMPARED_FRAMES) latest.removeFirst()
        val delay = delay ?: return mic.copyOf()
        val startMs = (startSample - delay) / SAMPLES_PER_MS
        if (played.level(startMs - SIZE / SAMPLES_PER_MS, startMs + MIC_FRAME_MS) < 30f) return mic.copyOf()
        predict(startSample, delay, roomRe, roomIm)
        val left = FloatArray(FRAME_SAMPLES) { mic[it] - re[SIZE - FRAME_SAMPLES + it] / SIZE }

        re.fill(0f)
        im.fill(0f)
        left.copyInto(re, SIZE - FRAME_SAMPLES)
        fft.transform(re, im)
        val part = FRAME_SAMPLES.toFloat() / SIZE
        for (k in 0 until SIZE) {
            val refEnergy = refRe[k] * refRe[k] + refIm[k] * refIm[k]
            unexplained[k] = 0.9f * unexplained[k] + 0.1f * (re[k] * re[k] + im[k] * im[k])
            val step = doubt[k] / (refEnergy * doubt[k] * part + unexplained[k] + 1e-3f)
            roomRe[k] += step * (refRe[k] * re[k] + refIm[k] * im[k])
            roomIm[k] += step * (refRe[k] * im[k] - refIm[k] * re[k])
            val size = roomRe[k] * roomRe[k] + roomIm[k] * roomIm[k]
            doubt[k] = 0.998f * maxOf(1 - part * step * refEnergy, 0f) * doubt[k] + 0.002f * size + 1e-9f
        }
        keepOnlyTheRoom()
        return if (rmsOf(left) < rmsOf(mic)) left else mic.copyOf()
    }

    /** Echoes later than [LENGTH] cannot be told from chance. */
    private fun keepOnlyTheRoom() {
        for (k in 0 until SIZE) {
            re[k] = roomRe[k]
            im[k] = -roomIm[k]
        }
        fft.transform(re, im)
        for (i in 0 until SIZE) {
            roomRe[i] = if (i < LENGTH) re[i] / SIZE else 0f
            roomIm[i] = 0f
        }
        fft.transform(roomRe, roomIm)
    }

    private companion object {
        const val SIZE = 2_048
        const val LENGTH = 160 * SAMPLES_PER_MS
        const val LEAD = 10 * SAMPLES_PER_MS
        const val COMPARED_FRAMES = 6
    }
}

/**
 * Recognises the assistant by its melody. What a phone lets through of an echo is distorted beyond
 * any comparison of the waves themselves, but it keeps the pitch and the overtones of the words
 * that were played, and nobody else hits those at the same moment.
 */
internal class VoiceMatcher(private val played: PlayedAudio) {
    private val fft = Fft(SIZE)
    private val re = FloatArray(SIZE)
    private val im = FloatArray(SIZE)
    private val window = FloatArray(SIZE) { (0.5 - 0.5 * cos(2 * PI * (it + 0.5) / SIZE)).toFloat() }

    /**
     * @param heard 8 kHz audio that was recorded from [startSample] on.
     * @return about 1 for an echo of what was played up to [maxDelayMs] before, about 0 for anybody else.
     */
    fun similarity(heard: FloatArray, startSample: Long, maxDelayMs: Int): Float {
        val hops = (heard.size - SIZE) / HOP + 1
        if (hops < 1) return 0f
        val lags = maxDelayMs * SAMPLES_PER_MS / LAG_STEP
        val source = FloatArray(heard.size + lags * LAG_STEP)
        played.copy(startSample - lags * LAG_STEP, source, source.size)
        val melody = Array(hops) { overtones(heard, it * HOP) }
        val candidates = arrayOfNulls<Overtones>((source.size - SIZE) / LAG_STEP + 1)
        var best = 0f
        val matches = FloatArray(hops)
        val total = melody.sumOf { it.loudness.toDouble() }.toFloat()
        val loudest = melody.maxOf { it.loudness }
        for (lag in 0..lags) {
            var all = 0f
            for (hop in 0 until hops) {
                val at = (lags - lag) + hop * HOP / LAG_STEP
                val other = candidates[at] ?: overtones(source, at * LAG_STEP).also { candidates[at] = it }
                var match = 0f
                for (k in 0 until BINS) match += melody[hop].shape[k] * other.shape[k]
                all += match * melody[hop].loudness
                matches[hop] = if (melody[hop].loudness > loudest * 0.04f) match else 0f
            }
            // The end of an echo is blurred by the room, so its clearest tenth of a second counts, too.
            var clearest = 0f
            for (from in 0..maxOf(0, hops - CLEAR_HOPS)) {
                var sum = 0f
                for (hop in from until minOf(hops, from + CLEAR_HOPS)) sum += matches[hop]
                clearest = maxOf(clearest, sum / CLEAR_HOPS)
            }
            best = maxOf(best, 0.65f * all / total + 0.35f * clearest)
        }
        return best
    }

    private class Overtones(val shape: FloatArray, val loudness: Float)

    /** The spectrum without its overall form, which differs from room to room and phone to phone. */
    private fun overtones(from: FloatArray, start: Int): Overtones {
        for (i in 0 until SIZE) re[i] = from[start + i] * window[i]
        im.fill(0f)
        fft.transform(re, im)
        val level = FloatArray(BINS + 2 * SMOOTH) { i ->
            val k = FIRST_BIN - SMOOTH + i
            ln(re[k] * re[k] + im[k] * im[k] + 1e3f)
        }
        val shape = FloatArray(BINS)
        var sum = 0f
        for (i in 0 until 2 * SMOOTH) sum += level[i]
        var energy = 1e-3f
        for (k in 0 until BINS) {
            sum += level[k + 2 * SMOOTH]
            shape[k] = level[k + SMOOTH] - sum / (2 * SMOOTH + 1)
            energy += shape[k] * shape[k]
            sum -= level[k]
        }
        val scale = 1 / sqrt(energy)
        for (k in 0 until BINS) shape[k] *= scale
        // The loudest part counts most: that is the user, if there is one.
        var loudness = 1e-3f
        for (i in 0 until SIZE) loudness += from[start + i] * from[start + i]
        return Overtones(shape, loudness)
    }

    private companion object {
        const val SIZE = 512
        const val HOP = 20 * SAMPLES_PER_MS
        const val LAG_STEP = 10 * SAMPLES_PER_MS
        const val FIRST_BIN = 8 // 125 Hz
        const val BINS = 150 // up to 2.5 kHz
        const val SMOOTH = 6
        const val CLEAR_HOPS = 5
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
        isVoiced = isAboveRoom(rms) && hasPitch(samples)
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

    /** Whether the wave repeats itself between 70 and 400 times a second, as voices do. */
    fun hasPitch(samples: FloatArray): Boolean {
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
        return best >= 0.6f
    }
}

/** How far this phone can be trusted to remove the echo. Worth knowing in the next conversation, too. */
internal class LearnedEcho {
    /** For how long some of the assistant's voice can still arrive after playback has stopped. */
    var tailMs = 400

    /** By how much too early it may seem to arrive, as nobody knows exactly when a sound is heard. */
    var earlyMs = 120

    /** How loud the user usually is in the microphone. 0 as long as nobody has spoken. */
    var voiceRms = 0f

    /** How much of it was heard since the last time that it passed for a user. */
    var framesWithoutMistake = 0

    /** A single word is over before there is any proof. Trusted until that goes wrong once. */
    var trustsShortWords = true
}

/** Comes after the last frame of what somebody said. */
internal val VOICE_ENDS = ByteArray(0)

/**
 * Decides what the server hears for each microphone frame.
 *
 * - Room noise and clicks are replaced by silence, so they cannot trigger or interrupt a reply.
 * - A voice, however quiet, goes through untouched together with the half second before it.
 * - The assistant's own voice coming back from the loudspeaker never goes through, no matter how
 *   late it arrives. While that is possible a voice is first compared with what was played, which
 *   costs no words: everything held back is sent as soon as it is known to be the user.
 * - The user can interrupt. A voice clearly louder than the echo goes through at once. On a phone the
 *   loudspeaker drowns out the user, so if there may be a voice below the echo the assistant is
 *   hushed for a moment ([onHush]): its echo gets quieter with it, a user does not.
 * - Phones remove most of the echo, but let some through now and then: distorted, amplified, and
 *   impossible to tell from a user. So with [pausesToListen] nothing counts as an interruption while
 *   the assistant is heard. It is paused instead, and whoever still talks once its echo has died
 *   away is the user. If nobody does, it goes on where it was, and needs a stronger reason next time.
 *
 * [onInterrupt] is called whenever somebody has started to talk, whether or not a reply is playing.
 */
internal class LiveMicGate(
    private val played: PlayedAudio = PlayedAudio(),
    private val maxEchoDelayMs: Int = EchoFinder.MAX_DELAY_MS,
    private val pausesToListen: Boolean = false,
    private val learned: LearnedEcho = LearnedEcho(),
    private val onHush: (Boolean) -> Unit = {},
    private val onInterrupt: () -> Unit = {}
) {
    private class Frame(
        val pcm: ByteArray,
        val startMs: Long,
        var voiced: Boolean,
        val loud: Boolean,
        val rms: Float,
        /** The frame without the assistant's voice, as far as that can be subtracted. */
        val left: FloatArray,
        val leftRms: Float,
        val leftVoiced: Boolean,
        /** The frame at 8 kHz as it was recorded. */
        val heard: FloatArray
    ) {
        /** What was played for this frame if the echo takes [playedDelayMs]. */
        var playedLevel = 0f
        var playedDelayMs = -1

        /** Free of echo, as far as is known. */
        var clean = true

        /** The assistant's voice arrived together with this frame, so [left] is the better version. */
        var hasEcho = false

        /** So close to an echo that it may be sent along with speech, but is no proof of any. */
        var nearEcho = false

        /** Contains echo, but something much louder too. */
        var overEcho = false

        /** Belongs to a block that sounds like what was played, however loud it is. */
        var isAssistant = false

        /** How much more is left after subtracting the echo than usual; 0 if that is unknown. */
        var surplus = 0f

        /** Speaks for a user below the echo if positive. */
        val hint: Float
            get() = if (surplus == 0f) 0f else ln(surplus).coerceIn(-0.5f, 2.5f) * if (leftVoiced) 1f else 0.5f
    }

    /** What is being sent. Most of it is for the log only: bad recordings explain misunderstandings. */
    private class Words {
        private var frames = 0
        private var voiced = 0
        private var energy = 0f
        private var peak = 0
        private var clipped = 0

        /** Which of the latest frames were voiced. */
        private var latest = 0

        /** Whether there was a syllable. Knocking and rustling are loud, but have hardly any voice. */
        var areSpoken = false
            private set

        fun begin() {
            frames = 0
            latest = 0
            areSpoken = false
            voiced = 0
            energy = 0f
            peak = 0
            clipped = 0
        }

        fun add(frame: Frame) {
            frames++
            latest = (latest shl 1 or if (frame.voiced) 1 else 0) and (1 shl SYLLABLE_WINDOW) - 1
            if (latest.countOneBits() >= SYLLABLE_FRAMES) areSpoken = true
            if (frame.voiced) voiced++
            energy += frame.rms * frame.rms
            for (i in 0 until MIC_FRAME_BYTES / 2) {
                val value = abs(pcm16At(frame.pcm, i))
                peak = maxOf(peak, value)
                if (value >= 32_000) clipped++
            }
        }

        override fun toString() = "${frames * MIC_FRAME_MS} ms, voiced=${voiced * MIC_FRAME_MS} ms " +
            "rms=${sqrt(energy / maxOf(1, frames)).toInt()} peak=$peak clipped=$clipped"
    }

    private val words = Words()
    private val detector = VoiceDetector()
    private val echo = EchoFinder(played, maxEchoDelayMs)
    private val canceller = EchoCanceller(played)
    private val matcher = VoiceMatcher(played)
    private val recent = ArrayDeque<Frame>()
    private val lastBlock = ArrayDeque<Frame>()
    private val waiting = ArrayDeque<ByteArray>()

    /** The beginning of what may be no more than a noise. */
    private val untold = ArrayList<ByteArray>()

    /** Whether the server knows that somebody is talking, and so waits for [VOICE_ENDS]. */
    private var isTold = false
    private var assistantHeardAtMs = Long.MIN_VALUE / 2

    /** Takes the place of a frame that nobody should hear. */
    val silence = ByteArray(MIC_FRAME_BYTES)

    /** Whether somebody's voice is being sent. */
    var isOpen = false
        private set
    private var isInterrupting = false
    private var voicedFrames = 0

    /** Phones turn the user down while they play something, and Gemini then misses short words. */
    private var gain = 1f
    private var quietFrames = 0
    private var examinedBlocks = 0
    private var framesSinceVoice = Int.MAX_VALUE / 2
    private var nextSample = 0L

    // How loud the echo is compared with what was played, before and after subtracting it.
    private var echoGain = 0f
    private var usuallyLeft = 0f
    private var echoFrames = 0
    private var leftFrames = 0
    private var usualEchoShare = 0f

    private var framesWithoutEcho = 0

    // Listening for a user below the echo.
    private var isHushed = false
    private var hushedAtMs = 0L
    private var isProbing = false
    private var lastHint = 0f
    private var mistakes = 0
    private var nextProbeMs = 0L
    private var suspectedAtMs = 0L
    private var isShortWord = false
    private var isAsLoudAsUser = false
    private var lastSimilarity = 0f
    private var lastDoubtMs = Long.MIN_VALUE / 2

    // Headphones or good echo cancellation: the assistant was heard for long enough without echo.
    private var hasNoEcho = false
    private val loudlyPlayed = IntArray(maxEchoDelayMs / 100 + 1)
    private val butSilent = IntArray(loudlyPlayed.size)

    /** 0 while no voice is being sent, up to 1 for a loud one. */
    var level = 0f
        private set

    /** Whether anyone has spoken yet. */
    var heardVoice = false
        private set

    var log: (String) -> Unit = {}

    init {
        echo.onDelayFound = { log("Assistant echo recognised, arriving after $it ms") }
    }

    /**
     * @param startMs when the frame was recorded, on [audioClockMs].
     * @return the frames to send, oldest first, and [VOICE_ENDS] once somebody has finished talking.
     * Empty while they are held for a tool call.
     */
    fun process(pcm: ByteArray, startMs: Long, holdForToolCall: Boolean = false): List<ByteArray> {
        val send = tell(decide(pcm, startMs))
        if (holdForToolCall) {
            // Gemini can close the socket if audio arrives while a tool call is pending.
            send.filterTo(waiting) { it !== silence }
            while (waiting.size > MAX_WAITING_FRAMES) waiting.removeAt(waiting.indexOfFirst { it !== VOICE_ENDS })
            return emptyList()
        }
        if (waiting.isEmpty()) return send
        return (waiting + send).also { waiting.clear() }
    }

    /**
     * The server answers whatever it is told about, and breaks off its reply for it. So it hears of
     * nothing without a syllable in it, and of the end only when it is certain that nobody goes on.
     */
    private fun tell(frames: List<ByteArray>): List<ByteArray> = when {
        isOpen && !isTold && !words.areSpoken -> {
            untold += frames
            while (untold.size > MAX_UNTOLD_FRAMES) untold.removeAt(0)
            emptyList()
        }
        isOpen -> {
            isTold = true
            (untold + frames).also { untold.clear() }
        }
        isTold && !isProbing -> {
            isTold = false
            frames + VOICE_ENDS
        }
        else -> frames.also { untold.clear() }
    }

    private fun decide(pcm: ByteArray, recordedAtMs: Long): List<ByteArray> {
        val startSample = follow(recordedAtMs * SAMPLES_PER_MS)
        val startMs = startSample / SAMPLES_PER_MS
        val echoIsPossible = if (pausesToListen) isAssistantHeard(startMs) else isHeard(startMs - maxEchoDelayMs, startMs + MIC_FRAME_MS)
        if (echoIsPossible) assistantHeardAtMs = startMs
        detector.analyze(pcm, learnRoom = !echoIsPossible)
        val left = if (echoIsPossible) canceller.subtract(detector.samples, startSample) else detector.samples.copyOf()
        val frame = Frame(
            pcm, startMs, detector.isVoiced, detector.isLoud, detector.rms,
            left, rmsOf(left), leftVoiced = echoIsPossible && detector.hasPitch(left), detector.samples.copyOf()
        )
        val hasSound = frame.voiced || frame.loud
        if (hasSound && framesSinceVoice > HANG_FRAMES) {
            examinedBlocks = 0
            echo.restartBlock()
        }
        framesSinceVoice = if (hasSound) 0 else framesSinceVoice + 1

        judge(frame)
        learnEchoLevel(frame)
        if (pausesToListen && echoIsPossible && !isHushed && ++learned.framesWithoutMistake % FORGIVEN_AFTER_FRAMES == 0) {
            mistakes = maxOf(0, mistakes - 1)
        }
        framesWithoutEcho = if (frame.hasEcho) 0 else framesWithoutEcho + 1
        if (framesWithoutEcho == NEW_REPLY_FRAMES) {
            echo.onNewReply()
            canceller.onNewReply()
        }
        lastBlock.addLast(frame)
        while (lastBlock.size > EchoFinder.BLOCK_FRAMES) lastBlock.removeFirst()
        if (!isOpen) {
            recent.addLast(frame)
            val limit = if (echoIsPossible || isProbing) MAX_HELD_FRAMES else PRE_ROLL_FRAMES + LOUD_WINDOW
            while (recent.size > limit) recent.removeFirst()
        }

        if (echoIsPossible) {
            val wasAligned = echo.isAligned
            if (echo.add(detector.samples, startSample)) {
                examinedBlocks++
                echo.delay?.let {
                    if (hasNoEcho) relearnWhatIsLeft()
                    hasNoEcho = false
                    if (!canceller.follow(it)) relearnWhatIsLeft()
                    // What was left before that says nothing about a user.
                    if (!wasAligned) nextProbeMs = maxOf(nextProbeMs, startMs + (HINT_FRAMES + 1) * MIC_FRAME_MS)
                    learnFromBlock()
                    if (!isMostlyUser()) lastBlock.forEach { frame -> frame.isAssistant = true }
                    recent.forEach(::judge)
                    // The user has finished; what is left is the rest of the assistant's words.
                    if (!pausesToListen && isInterrupting && !isMostlyUser() && lastBlock.count(::isUser) < 2) close()
                }
            }
            if (!pausesToListen) watchForNoEcho(startMs, hasSound)
        }

        // Not the reply that was just stopped for them: that is over.
        if (isOpen && pausesToListen && !frame.clean && isHeard(startMs, startMs + MIC_FRAME_MS + learned.earlyMs)) {
            // A reply begins. Whoever is still talking gets to finish first.
            val isTalking = quietFrames <= STILL_TALKING_FRAMES
            close()
            recent.addLast(frame)
            if (isTalking && startMs >= nextProbeMs) pauseToListen(startMs)
            return listOf(silence)
        }
        if (isOpen) return listOf(whileOpen(frame, hasSound))

        level = 0f
        if (!detector.knowsRoom && !echoIsPossible) return listOf(silence)
        // The first frames were judged before the room was known: a hum may have passed for a voice.
        if (!heardVoice) recent.forEach { it.voiced = it.voiced && detector.isAboveRoom(it.rms) }

        if (pausesToListen) {
            val firstWord = when {
                isProbing -> listen(frame)
                echoIsPossible -> -1.also { if (startMs >= nextProbeMs && isSuspicious(startMs)) pauseToListen(suspectedAtMs) }
                else -> startOfSpeech().let { if (it >= 0 && isLoudEnough(frame)) it else -1 }
            }
            return if (firstWord >= 0) open(firstWord, interrupting = isProbing) else listOf(silence)
        }

        val neededBlocks = if (!echoIsPossible) 0 else if (echo.delay != null || hasNoEcho) 1 else 2
        if (examinedBlocks >= neededBlocks) {
            val speech = startOfSpeech()
            if (speech >= 0) return open(speech, interrupting = false)
        }
        if (examinedBlocks >= neededBlocks) {
            val interruption = startOfInterruption()
            if (interruption >= 0) return open(interruption, interrupting = true)
        }
        val belowEcho = if (echoIsPossible) probe(frame) else -1
        if (belowEcho >= 0) return open(belowEcho, interrupting = true)
        if (!echoIsPossible) endProbe()
        return listOf(silence)
    }

    /** Frames follow each other without a gap, unless the recorder really dropped some. */
    private fun follow(sample: Long): Long {
        val start = if (abs(sample - nextSample) > 30 * SAMPLES_PER_MS) sample else nextSample
        nextSample = start + FRAME_SAMPLES
        return start
    }

    private fun open(firstVoice: Int, interrupting: Boolean): List<ByteArray> {
        isOpen = true
        isInterrupting = interrupting
        isProbing = false
        if (interrupting) {
            if (!pausesToListen) mistakes = 0
            onInterrupt()
        }
        hush(interrupting && !pausesToListen)
        voicedFrames = if (interrupting) INTERRUPTING_FRAMES else VOICED_FRAMES
        heardVoice = true
        quietFrames = 0
        level = levelOf(recent.last().rms)
        words.begin()
        recent.drop(firstVoice).forEach(words::add)
        gain = if (interrupting) (CLEAR_VOICE_RMS / recent.maxOf { if (it.voiced) it.rms else 1f }).coerceIn(1f, MAX_GAIN) else 1f
        // An interrupting user is sent with their softer syllables, although those contain echo.
        return recent.drop(maxOf(0, firstVoice - if (interrupting) 5 else PRE_ROLL_FRAMES))
            .filter { interrupting || it.clean && !(it.nearEcho && !it.voiced && !it.loud) }
            .map(::audible)
            .also { recent.clear() }
    }

    private fun whileOpen(frame: Frame, hasSound: Boolean): ByteArray {
        val passes = frame.clean || isInterrupting
        val isUser = hasSound && frame.clean || isInterrupting && isUser(frame)
        words.add(frame)
        if (frame.voiced && frame.clean && !isInterrupting) {
            learned.voiceRms += (frame.rms - learned.voiceRms) * if (learned.voiceRms == 0f) 1f else 0.05f
        }
        quietFrames = if (isUser) 0 else quietFrames + 1
        level = if (hasSound && passes) levelOf(frame.rms) else 0f
        if (frame.voiced && frame.clean && ++voicedFrames == INTERRUPTING_FRAMES) onInterrupt()
        if (quietFrames > HANG_FRAMES) close()
        return if (passes) audible(frame) else silence
    }

    /** What the server gets to hear of [frame], without the assistant's voice if possible. */
    private fun audible(frame: Frame): ByteArray {
        if (!frame.hasEcho && gain == 1f) return frame.pcm
        if (!frame.hasEcho) {
            return ByteArray(MIC_FRAME_BYTES).also { out ->
                for (i in 0 until MIC_FRAME_BYTES / 2) {
                    putPcm16(out, i, (pcm16At(frame.pcm, i) * gain).toInt().coerceIn(-32_768, 32_767))
                }
            }
        }
        return ByteArray(MIC_FRAME_BYTES).also { out ->
            for (i in 0 until FRAME_SAMPLES) {
                val value = frame.left[i] * gain
                val next = frame.left[minOf(i + 1, FRAME_SAMPLES - 1)] * gain
                putPcm16(out, i * 2, value.toInt().coerceIn(-32_768, 32_767))
                putPcm16(out, i * 2 + 1, ((value + next) / 2).toInt().coerceIn(-32_768, 32_767))
            }
        }
    }

    private fun close() {
        log("Voice ends: $words background=${detector.floor.toInt()} usual=${learned.voiceRms.toInt()} interrupting=$isInterrupting")
        isOpen = false
        isInterrupting = false
        hush(false)
    }

    /**
     * What [onInterrupt] was called for turned out to be no user, because no words arrived. Whatever
     * it was must not stop the assistant again and again.
     */
    fun onFalseAlarm() {
        mistakes = minOf(mistakes + 2, MAX_MISTAKES)
        nextProbeMs = nextSample / SAMPLES_PER_MS + AFTER_FALSE_ALARM_MS
        if (isShortWord) learned.trustsShortWords = false else learned.tailMs = minOf(learned.tailMs + 150, MAX_TAIL_MS)
    }

    /** See [LiveMicCapture.onStoppedAtOnce]. Otherwise the answer to that would stop itself again. */
    fun onStoppedAtOnce() {
        learned.earlyMs = minOf(learned.earlyMs + 150, MAX_EARLY_MS)
    }

    private fun hush(on: Boolean) {
        if (isHushed == on) return
        isHushed = on
        if (on) hushedAtMs = lastBlock.last().startMs + MIC_FRAME_MS
        onHush(on)
    }

    /**
     * Whether it is worth pausing the assistant to find out if the user is talking: there is a voice,
     * and it does not say what was played.
     */
    private fun isSuspicious(startMs: Long): Boolean {
        val voice = recent.takeLast(SUSPICIOUS_WINDOW)
        // A phone that removes nothing drowns the user out, but its echo can be subtracted here.
        fun loudness(frame: Frame) = if (frame.hasEcho) frame.leftRms else frame.rms
        // Not the end of a word: that is only its echo in the room, which resembles nothing any more.
        val loudest = voice.maxOf(::loudness)
        // What a phone fails to remove of the echo is far quieter than people talk to it.
        if (loudest < learned.voiceRms * QUIETEST_INTERRUPTION) return false
        val quietest = maxOf(MIN_SUSPICIOUS_RMS, detector.floor * 2.5f, loudest * 0.3f)
        fun isVoice(frame: Frame) = (if (frame.hasEcho) frame.leftVoiced else frame.voiced) && loudness(frame) >= quietest
        if (voice.count(::isVoice) < SUSPICIOUS_FRAMES || voice.takeLast(2).none(::isVoice)) return false
        val first = voice.first(::isVoice)
        val from = first.startMs - MIC_FRAME_MS
        val parts = voice.filter { it.startMs >= from }
        val similarity = matcher.similarity(
            joined(parts) { if (it.hasEcho) it.left else it.heard },
            (parts.first().startMs + learned.earlyMs) * SAMPLES_PER_MS, learned.tailMs + learned.earlyMs
        )
        lastSimilarity = similarity
        if (similarity >= SAME_VOICE - 0.03f * mistakes) {
            nextProbeMs = startMs + 2 * MIC_FRAME_MS
            return false
        }
        suspectedAtMs = first.startMs
        return true
    }

    /**
     * Whether what is heard can be the user, going by how loud they usually are: right after the
     * assistant it may be the rest of its echo. At other times nearly everything can be.
     */
    private fun isLoudEnough(frame: Frame): Boolean {
        val loudest = recent.maxOf { if (it.voiced || it.loud) it.rms else 0f }
        if (frame.startMs - assistantHeardAtMs < ECHO_FORGOTTEN_MS) {
            return loudest >= maxOf(MIN_SUSPICIOUS_RMS, learned.voiceRms * QUIETEST_INTERRUPTION)
        }
        if (loudest >= learned.voiceRms * QUIETEST_VOICE) return true
        // Somebody who goes on like that has moved away from the phone.
        if (frame.voiced) learned.voiceRms *= 0.95f
        return false
    }

    private fun pauseToListen(suspectedAtMs: Long) {
        this.suspectedAtMs = suspectedAtMs
        log("Is the user talking? similarity=$lastSimilarity mistakes=$mistakes loudness=${recent.takeLast(SUSPICIOUS_WINDOW).map { it.rms.toInt() }}")
        isAsLoudAsUser = learned.voiceRms > 0 && recent.takeLast(SUSPICIOUS_WINDOW).any { it.voiced && it.rms >= learned.voiceRms * 0.5f }
        isProbing = true
        hush(true)
    }

    /**
     * Waits for the echo to die away, then for a voice.
     * @return the index of the user's first word in [recent], or -1 while there is no proof of any.
     */
    private fun listen(frame: Frame): Int {
        val firstWord = recent.indexOfFirst { it.startMs >= suspectedAtMs }.coerceAtLeast(0)
        fun isClean(i: Int) = recent[i].clean && recent[i].startMs >= hushedAtMs
        isShortWord = false
        fun isProof(i: Int) = isClean(i) && recent[i].voiced && recent[i].rms >= learned.voiceRms * QUIETEST_INTERRUPTION / 2
        if (firstWindow(OVER_ECHO_WINDOW, PROOF_FRAMES, ::isProof) != null) return firstWord
        val listenedMs = frame.startMs + MIC_FRAME_MS - hushedAtMs - learned.tailMs
        val hearsSomething = recent.indices.any { isClean(it) && recent[it].voiced }
        if (listenedMs < if (hearsSomething) LISTEN_LONGER_MS else LISTEN_MS) return -1

        // A single word like "stop" is over by now. Whoever is not heard says it again.
        val isRepeated = suspectedAtMs - lastDoubtMs < REPEATED_WITHIN_MS
        isShortWord = learned.trustsShortWords && if (isRepeated) {
            lastSimilarity < OTHER_WORD_AGAIN || isAsLoudAsUser
        } else {
            lastSimilarity < OTHER_WORD && learned.framesWithoutMistake >= SHORT_WORD_LEARNING_FRAMES
        }
        learned.framesWithoutMistake = 0
        lastDoubtMs = frame.startMs
        if (isShortWord) return firstWord
        log("No, that was the assistant")
        mistakes = minOf(mistakes + 1, MAX_MISTAKES)
        endProbe()
        nextProbeMs = frame.startMs + BREAK_MS
        return -1
    }

    /**
     * Hushes the assistant if there may be a user below its echo, then listens whether they remain.
     * @return the index of the user's first word in [recent], or -1 while there is no proof of any.
     */
    private fun probe(frame: Frame): Int {
        if (!isProbing) {
            if (frame.startMs < nextProbeMs || !(echo.isAligned || hasNoEcho)) return -1
            val hint = recent.takeLast(HINT_FRAMES).sumOf { it.hint.toDouble() } / HINT_FRAMES
            if (hint < neededHint(frame.startMs)) return -1
            log("Is the user talking? hint=$hint needed=${neededHint(frame.startMs)}")
            lastHint = hint.toFloat()
            isProbing = true
            hush(true)
            return -1
        }
        val settledAtMs = hushedAtMs + HUSH_SETTLES_MS + delayMs
        val hushed = recent.filter { it.startMs >= settledAtMs }
        if (hushed.count(::isUser) >= PROOF_FRAMES) {
            // Turned up or distorted, the assistant is still recognisable now that it is quiet.
            val share = echo.shareOf(joined(hushed), hushed.first().startMs * SAMPLES_PER_MS)
            log("A voice remains, echoShare=$share usually=$usualEchoShare")
            if (hasNoEcho || share < usualEchoShare * OTHER_VOICE) {
                // From the first hint on: there can be a pause between that word and the ones that were proof.
                return recent.indexOfFirst { it.startMs >= hushedAtMs - 400 && it.surplus >= 1.5f }
            }
            if (hushed.size >= SAME_VOICE_FRAMES) {
                relearnWhatIsLeft()
                return -1
            }
        }
        if (hushed.size >= PROBE_FRAMES) {
            log("No, that was the assistant")
            mistakes++
            endProbe()
        }
        return -1
    }

    /**
     * The hint that is needed at [nowMs]. Some phones let the echo through in bursts, which look like
     * a user. After each mistake it takes a stronger hint for a while, and longer every time.
     */
    private fun neededHint(nowMs: Long): Float {
        if (mistakes == 0) return SUSPICIOUS
        val forgotten = (nowMs - nextProbeMs) / (MISTAKE_FADES_MS * minOf(mistakes, MAX_MISTAKES)).toFloat()
        return maxOf(SUSPICIOUS, lastHint * MISTAKE_MARGIN * (1 - forgotten))
    }

    private fun joined(frames: List<Frame>, samples: (Frame) -> FloatArray = { it.heard }) =
        FloatArray(frames.size * FRAME_SAMPLES).also { all ->
            frames.forEachIndexed { i, frame -> samples(frame).copyInto(all, i * FRAME_SAMPLES) }
        }

    /** The echo sounds different from now on, so what is left of it says nothing about a user yet. */
    private fun relearnWhatIsLeft() {
        leftFrames = 0
        // A paused assistant is silent, so [listen] needs no echo level. The user's own voice can look like a late echo.
        if (isProbing && !pausesToListen) endProbe()
    }

    private fun endProbe() {
        if (!isProbing) return
        isProbing = false
        nextProbeMs = lastBlock.last().startMs + delayMs + PROBE_PAUSE_MS
        hush(false)
    }

    /** While the assistant is hushed: a voice that did not become quieter with it. */
    private fun isUser(frame: Frame) = frame.leftVoiced && frame.surplus >= CERTAIN

    private val delayMs get() = (echo.delay ?: 0) / SAMPLES_PER_MS

    /** Marks whether [frame] was recorded while the assistant's voice reached the microphone. */
    private fun judge(frame: Frame) {
        val from = frame.startMs - delayMs
        val to = from + MIC_FRAME_MS
        val isKnown = echo.delay != null
        val hasEcho = when {
            isKnown -> isHeard(from - REVERB_MS, to + 40)
            hasNoEcho -> isHeard(from - 40, to)
            else -> isHeard(from - UNKNOWN_DELAY_MS, to)
        }
        frame.hasEcho = hasEcho && isKnown
        frame.nearEcho = !hasEcho && isKnown && isHeard(from - REVERB_MS - 120, to + 160)
        val knowsLevel = hasEcho && echoFrames >= ECHO_LEARNING_FRAMES
        val level = if (hasEcho) playedWithReverb(frame) else 0f
        frame.overEcho = knowsLevel && (frame.voiced || frame.loud) &&
            frame.rms >= maxOf(MIN_INTERRUPTION_RMS, detector.floor * 3, level * echoGain * 2)
        val expected = maxOf(MIN_LEFT_RMS, detector.floor * 1.5f, level * usuallyLeft)
        frame.surplus = if (hasEcho && leftFrames >= ECHO_LEARNING_FRAMES) frame.leftRms / expected else 0f
        frame.clean = !hasEcho || frame.overEcho
        if (pausesToListen) {
            frame.clean = !isAssistantHeard(frame.startMs)
            frame.nearEcho = false
            // What the phone has already cleaned only gets worse.
            frame.hasEcho = frame.hasEcho && echoGain >= RAW_ECHO
        }
    }

    /** The level of what was played for this frame, including what still lingers in the room. */
    private fun playedWithReverb(frame: Frame): Float {
        if (frame.playedDelayMs == delayMs) return frame.playedLevel
        val start = frame.startMs - delayMs
        var energy = 0f
        var weight = 1f
        for (i in 0..4) {
            val level = played.averageLevel(start - i * MIC_FRAME_MS - 20, start - i * MIC_FRAME_MS + MIC_FRAME_MS)
            energy = maxOf(energy, level * level * weight)
            weight *= 0.5f
        }
        frame.playedDelayMs = delayMs
        frame.playedLevel = maxOf(sqrt(energy), AUDIBLE_RMS)
        return frame.playedLevel
    }

    private fun learnEchoLevel(frame: Frame) {
        if (frame.clean || isHushed || (echo.delay == null && !hasNoEcho)) return
        val level = playedWithReverb(frame)
        echoGain = learned(echoGain, frame.rms / level, ++echoFrames)
        usuallyLeft = learned(usuallyLeft, frame.leftRms / level, ++leftFrames)
    }

    /** A moving average. A user's softer syllables must not pass for a louder echo. */
    private fun learned(usual: Float, now: Float, frames: Int): Float {
        val limit = if (frames <= ECHO_LEARNING_FRAMES) 4f else usual * 2
        return usual + (minOf(now, limit) - usual) * maxOf(0.05f, 1f / frames)
    }

    /** Loud, but just as similar to what was played as ever: somebody turned up the volume. */
    private fun learnFromBlock() {
        val frames = lastBlock.filter { !it.clean || it.overEcho }
        if (isHushed || echo.wasSilent || frames.size < EchoFinder.BLOCK_FRAMES / 2 || isMostlyUser()) return
        usualEchoShare += (echo.echoShare - usualEchoShare) * if (usualEchoShare == 0f) 1f else 0.2f
        if (frames.count { it.overEcho } >= 2) {
            echoGain = frames.maxOf { it.rms / playedWithReverb(it) }
            relearnWhatIsLeft()
        }
    }

    /** The echo no longer explains what is heard. */
    private fun isMostlyUser() = !echo.wasSilent && echo.echoShare < usualEchoShare * 0.6f

    /** Rules out one possible delay after the other: loud words were played, yet the room was silent. */
    private fun watchForNoEcho(startMs: Long, hasSound: Boolean) {
        if (echo.delay != null || hasNoEcho) return
        for (i in loudlyPlayed.indices) {
            val from = startMs - i * 100L
            if (played.averageLevel(from, from + MIC_FRAME_MS) < LOUD_WORDS_RMS) continue
            loudlyPlayed[i]++
            if (!hasSound) butSilent[i]++
        }
        hasNoEcho = loudlyPlayed.indices.all { loudlyPlayed[it] >= 15 && butSilent[it] >= loudlyPlayed[it] * 0.7f }
        if (hasNoEcho) {
            log("The assistant is not heard in the microphone")
            echoGain = 0.02f
            usuallyLeft = 0.02f
            echoFrames = ECHO_LEARNING_FRAMES
            leftFrames = ECHO_LEARNING_FRAMES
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
        if (echo.delay != null && !isMostlyUser()) return -1
        val from = recent.size - 2 * EchoFinder.BLOCK_FRAMES
        // A burst of echo does not become an interruption by the silence after it.
        firstWindow(OVER_ECHO_WINDOW, OVER_ECHO_FRAMES) { it >= from && recent[it].overEcho && !recent[it].isAssistant } ?: return -1
        val start = firstWindow(OVER_ECHO_WINDOW, OVER_ECHO_FRAMES) { it >= from && recent[it].overEcho } ?: return -1
        log("A voice louder than the assistant, echoShare=${echo.echoShare} usually=$usualEchoShare")
        return start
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

    /** On a phone: whether a frame that began at [startMs] can contain the assistant's voice. */
    private fun isAssistantHeard(startMs: Long) =
        isHeard(startMs - learned.tailMs, startMs + MIC_FRAME_MS + learned.earlyMs)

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

        // Below the echo: a hint is enough to hush the assistant, but not to interrupt it.
        private const val HINT_FRAMES = 4
        private const val SUSPICIOUS = 0.5f
        private const val MISTAKE_MARGIN = 1.3f
        private const val MISTAKE_FADES_MS = 8_000
        private const val MAX_MISTAKES = 4
        private const val CERTAIN = 2.5f
        private const val OTHER_VOICE = 0.75f
        private const val NEW_REPLY_FRAMES = 200 / MIC_FRAME_MS
        private const val MIN_LEFT_RMS = 50f
        private const val HUSH_SETTLES_MS = 80
        private const val PROOF_FRAMES = 3
        private const val INTERRUPTING_FRAMES = 4
        private const val STILL_TALKING_FRAMES = 120 / MIC_FRAME_MS
        private const val CLEAR_VOICE_RMS = 3_000f
        private const val MAX_GAIN = 4f

        // Pausing the assistant to listen.
        private const val SUSPICIOUS_WINDOW = 320 / MIC_FRAME_MS
        private const val SUSPICIOUS_FRAMES = 3
        private const val MIN_SUSPICIOUS_RMS = 200f

        /** Of the user's usual loudness. Seen on a phone: 0.1 to 0.2 for echo, about 1 for the user. */
        private const val QUIETEST_INTERRUPTION = 0.25f
        private const val QUIETEST_VOICE = 0.05f
        private const val ECHO_FORGOTTEN_MS = 2_000
        private const val SYLLABLE_FRAMES = 3
        private const val SYLLABLE_WINDOW = 8
        private const val MAX_UNTOLD_FRAMES = 1_000 / MIC_FRAME_MS
        private const val SAME_VOICE = 0.28f
        private const val OTHER_WORD = 0.13f
        private const val OTHER_WORD_AGAIN = 0.18f
        private const val RAW_ECHO = 0.15f
        private const val LISTEN_MS = 200
        private const val LISTEN_LONGER_MS = 440
        private const val BREAK_MS = 400
        private const val REPEATED_WITHIN_MS = 4_000
        private const val AFTER_FALSE_ALARM_MS = 4_000
        private const val MAX_TAIL_MS = 700
        private const val MAX_EARLY_MS = 570
        private const val SHORT_WORD_LEARNING_FRAMES = 5_000 / MIC_FRAME_MS
        private const val FORGIVEN_AFTER_FRAMES = 15_000 / MIC_FRAME_MS
        private const val SAME_VOICE_FRAMES = 8
        private const val PROBE_FRAMES = 560 / MIC_FRAME_MS
        private const val PROBE_PAUSE_MS = 200
    }
}
