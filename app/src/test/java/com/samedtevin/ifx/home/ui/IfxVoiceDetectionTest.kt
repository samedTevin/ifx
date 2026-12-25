package com.samedtevin.ifx.home.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.IdentityHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Plays whole conversations through [LiveMicGate] in a simulated room. */
class IfxVoiceDetectionTest {

    /**
     * Speech-like sound: syllables with a gliding pitch, changing vowels and hissing consonants.
     * Different seeds say different things. The level (RMS) is about 1000.
     */
    private fun speech(seconds: Double, rate: Int, seed: Int): FloatArray {
        val random = Random(seed)
        val out = FloatArray((seconds * rate).toInt())
        var at = 0
        while (at < out.size) {
            val consonant = (random.nextDouble(0.03, 0.08) * rate).toInt()
            for (i in 0 until consonant) if (at + i < out.size) out[at + i] = random.nextInt(-500, 500).toFloat()
            at += consonant
            val vowel = (random.nextDouble(0.10, 0.22) * rate).toInt()
            val pitch = random.nextDouble(110.0, 230.0)
            val glide = random.nextDouble(-0.25, 0.25)
            val strengths = DoubleArray(16) { random.nextDouble(0.1, 1.0) / (1 + it * 0.25) }
            var phase = 0.0
            for (i in 0 until vowel) {
                if (at + i >= out.size) break
                phase += 2 * PI * pitch * (1 + glide * i / vowel) / rate
                val envelope = sin(PI * i / vowel)
                out[at + i] = (1_300 * envelope * strengths.indices.sumOf { strengths[it] * sin(phase * (it + 1)) }).toFloat()
            }
            at += vowel + (random.nextDouble(0.02, 0.09) * rate).toInt()
        }
        return out
    }

    private class Heard(
        val userSent: Float,
        val echoSentMs: Int,
        val otherSentMs: Int,
        val order: List<Int>,
        /** When the assistant was hushed, and whether it still is at the end. */
        val hushedAtMs: List<Int>,
        val staysHushed: Boolean,
        val stoppedAtMs: Int?
    )

    private class Reply(val atMs: Int, val voice: FloatArray, val volume: Float)

    /** All times in seconds, as they appear in the microphone recording. */
    private inner class Room(
        seconds: Double,
        private val delayMs: Int = 0,
        private val echoVolume: Float = 0f,
        /** Like a phone whose own echo cancellation fails now and then, for 400 ms every 3 seconds. */
        private val echoComesInBursts: Boolean = false,
        /** What a phone's echo cancellation leaves can sound like something else altogether. */
        private val echoIsDistorted: Boolean = false
    ) {
        private val rate = INPUT_SAMPLE_RATE
        private val noise = FloatArray((seconds * rate).toInt())
        private val user = FloatArray(noise.size)
        private val replies = ArrayList<Reply>()
        private val random = Random(7)

        init {
            for (i in noise.indices) noise[i] = random.nextInt(-25, 25).toFloat()
        }

        fun userSpeaks(at: Double, seconds: Double, rms: Int, seed: Int) = apply {
            speech(seconds, rate, seed).forEachIndexed { i, v -> user[(at * rate).toInt() + i] += v * rms / 1_000f }
        }

        fun assistantSpeaks(at: Double, seconds: Double, seed: Int, volume: Float = echoVolume) = apply {
            val voice = speech(seconds, OUTPUT_SAMPLE_RATE, seed).also { for (i in it.indices) it[i] *= 4f }
            replies += Reply((at * 1000).toInt(), voice, volume)
        }

        fun hum(level: Int) = apply {
            for (i in noise.indices) noise[i] += random.nextInt(-level, level) + (level * sin(2 * PI * 100 * i / rate)).toFloat()
        }

        fun clicks() = apply {
            for (at in noise.indices step rate / 4) {
                for (i in 0 until minOf(480, noise.size - at)) noise[at + i] += (random.nextInt(-6_000, 6_000) * exp(-i / 90.0)).toFloat()
            }
        }

        /** @param onPhone if the assistant is paused to listen, and really stops for the user. */
        fun listen(onPhone: Boolean = false, learned: LearnedEcho = LearnedEcho()): Heard {
            val played = PlayedAudio()
            var nowMs = 0
            var loudness = 1f
            var isPaused = false
            var pausedMs = 0
            val hushedAtMs = ArrayList<Int>()
            var stoppedAtMs: Int? = null
            val stopped = BooleanArray(replies.size)
            val gate = LiveMicGate(
                played,
                pausesToListen = onPhone,
                learned = learned,
                onHush = { on ->
                    if (on) hushedAtMs += nowMs
                    if (onPhone) {
                        isPaused = on
                        if (on) played.pause(START + nowMs) else played.resume(START + nowMs)
                    } else {
                        loudness = if (on) LiveAudioPlayer.HUSHED_VOLUME else 1f
                        played.setVolume(START + nowMs, loudness)
                    }
                },
                onInterrupt = {
                    val now = nowMs - pausedMs
                    val playing = replies.indices.filter { !stopped[it] && now in replies[it].atMs..replies[it].atMs + replies[it].voice.size / 24 }
                    if (playing.isNotEmpty()) stoppedAtMs = stoppedAtMs ?: nowMs
                    if (onPhone && playing.isNotEmpty()) {
                        playing.forEach { stopped[it] = true }
                        played.cutAt(START + nowMs)
                        isPaused = false
                    }
                }
            )
            val speaker = FloatArray(noise.size)
            val echo = FloatArray(noise.size)
            val size = MIC_FRAME_BYTES / 2
            val frames = noise.size / size
            val index = IdentityHashMap<ByteArray, Int>()
            val order = ArrayList<Int>()
            val writtenMs = IntArray(replies.size)
            for (f in 0 until frames) {
                if (isPaused) pausedMs += MIC_FRAME_MS
                replies.forEachIndexed { r, reply ->
                    if (!isPaused && !stopped[r]) for (i in f * size until (f + 1) * size) {
                        val from = (i - (reply.atMs + pausedMs) * rate / 1000) * 3 / 2
                        if (from in reply.voice.indices) speaker[i] += reply.voice[from] * reply.volume * loudness
                    }
                }
                // Loudspeaker to microphone: directly, and as reverberation off the walls.
                for (i in f * size until (f + 1) * size) {
                    for ((ms, strength) in WALLS) echo[i] += speaker.getOrElse(i - (delayMs + ms) * rate / 1000) { 0f } * strength
                    if (echoIsDistorted) echo[i] *= DISTORTION[i / (rate / 100) % DISTORTION.size]
                    if (echoComesInBursts && i / (rate * 2 / 5) % 7 == 6) echo[i] *= 5f
                }
                nowMs = (f + 1) * MIC_FRAME_MS
                replies.forEachIndexed { r, reply ->
                    val at = reply.atMs + pausedMs
                    val voice = reply.voice
                    // Like LiveAudioPlayer: written in slices, up to 300 ms before they are heard.
                    while (!isPaused && !stopped[r] && at <= nowMs && at + writtenMs[r] < nowMs + 300 && (writtenMs[r] + 20) * 24 <= voice.size) {
                        val slice = pcm(voice, writtenMs[r] * 24, 20 * 24)
                        played.write(slice, 0, slice.size, if (writtenMs[r] == 0) START + at else null)
                        writtenMs[r] += 20
                    }
                }
                val mix = FloatArray(size) { noise[f * size + it] + user[f * size + it] + echo[f * size + it] }
                val frame = pcm(mix, 0, size)
                index[frame] = f
                val sent = gate.process(frame, START + f * MIC_FRAME_MS)
                sent.forEachIndexed { i, audio ->
                    // Frames without the echo that was subtracted are new arrays, and always the latest ones.
                    if (audio.any { it != 0.toByte() }) order += index[audio] ?: (f - (sent.size - 1 - i))
                }
            }
            fun level(of: FloatArray, f: Int): Float {
                var energy = 0f
                for (i in f * size until (f + 1) * size) energy += of[i] * of[i]
                return sqrt(energy / size)
            }
            val userLoudest = (0 until frames).maxOf { level(user, it) }
            val spoken = (0 until frames).filter { userLoudest > 0 && level(user, it) > userLoudest * 0.06f }.toSet()
            val echoed = (0 until frames).filter { it !in spoken && level(echo, it) > 60 }.toSet()
            return Heard(
                userSent = if (spoken.isEmpty()) 0f else spoken.count { it in order }.toFloat() / spoken.size,
                echoSentMs = order.count { it in echoed } * MIC_FRAME_MS,
                otherSentMs = order.count { it !in echoed && it !in spoken } * MIC_FRAME_MS,
                order = order,
                hushedAtMs = hushedAtMs,
                staysHushed = loudness != 1f || isPaused,
                stoppedAtMs = stoppedAtMs
            )
        }

        private fun pcm(samples: FloatArray, from: Int, count: Int) = ByteArray(count * 2).also { out ->
            for (i in 0 until count) putPcm16(out, i, samples[from + i].toInt().coerceIn(-32_768, 32_767))
        }
    }

    private fun assertInOrder(heard: Heard) = assertEquals(heard.order.distinct().sorted(), heard.order)

    @Test
    fun `quiet and loud voices are heard from the first syllable`() {
        for (rms in listOf(60, 150, 900, 4_000)) {
            val heard = Room(6.0).userSpeaks(at = 1.0, seconds = 0.4, rms, seed = 1).userSpeaks(at = 3.0, seconds = 1.5, rms, seed = 2).listen()
            assertTrue("level $rms: only ${heard.userSent} was sent", heard.userSent >= 0.98f)
            assertInOrder(heard)
        }
    }

    @Test
    fun `silence, clicks and a running fan are not taken for speech`() {
        assertEquals(0, Room(8.0).listen().otherSentMs)
        assertEquals(0, Room(8.0).clicks().listen().otherSentMs)
        for (level in listOf(100, 400, 1_000)) assertEquals("fan at $level", 0, Room(12.0).hum(level).listen().otherSentMs)
    }

    @Test
    fun `a voice is heard over a running fan`() {
        for (at in listOf(0.0, 8.0)) {
            val heard = Room(12.0).hum(400).userSpeaks(at, seconds = 1.5, rms = 1_200, seed = 3).listen()
            assertTrue("at $at: only ${heard.userSent} was sent", heard.userSent >= 0.95f)
        }
    }

    @Test
    fun `the assistant never hears itself, however late its voice comes back`() {
        for (delay in listOf(60, 300, 1_300, 2_200)) {
            for (volume in listOf(0.05f, 0.4f, 1f)) {
                val heard = Room(24.0, delay, volume)
                    .assistantSpeaks(at = 0.1, seconds = 1.0, seed = 10) // Over before its echo arrives.
                    .assistantSpeaks(at = 5.0, seconds = 4.0, seed = 11)
                    .assistantSpeaks(at = 13.0, seconds = 0.6, seed = 12)
                    .assistantSpeaks(at = 17.0, seconds = 3.0, seed = 13)
                    .listen()
                assertEquals("sent after $delay ms at volume $volume", 0, heard.order.size * MIC_FRAME_MS)
            }
        }
    }

    @Test
    fun `answers right after the assistant are heard, its echo is not`() {
        for (delay in listOf(120, 1_300)) {
            val echoEnds = 1.0 + 3.0 + delay / 1000.0
            val heard = Room(14.0, delay, echoVolume = 0.4f)
                .assistantSpeaks(at = 1.0, seconds = 3.0, seed = 20)
                .userSpeaks(at = echoEnds + 0.3, seconds = 0.4, rms = 900, seed = 21)
                .assistantSpeaks(at = 8.0, seconds = 1.5, seed = 22)
                .userSpeaks(at = 8.0 + 1.5 + delay / 1000.0 + 0.3, seconds = 1.5, rms = 900, seed = 23)
                .listen()
            assertTrue("delay $delay: only ${heard.userSent} was sent", heard.userSent >= 0.95f)
            assertEquals("echo sent after $delay ms", 0, heard.echoSentMs)
            assertInOrder(heard)
            assertEquals("an answer is not an interruption", null, heard.stoppedAtMs)
        }
    }

    @Test
    fun `the first answer is heard when there is no echo at all`() {
        val heard = Room(6.0).assistantSpeaks(at = 0.5, seconds = 1.0, seed = 30)
            .userSpeaks(at = 2.2, seconds = 0.4, rms = 900, seed = 31).listen()
        assertTrue("only ${heard.userSent} was sent", heard.userSent >= 0.95f)
    }

    @Test
    fun `the user can interrupt the assistant`() {
        for (delay in listOf(120, 1_300)) {
            val heard = Room(14.0, delay, echoVolume = 0.12f)
                .assistantSpeaks(at = 0.5, seconds = 12.0, seed = 40)
                .userSpeaks(at = 7.0, seconds = 2.0, rms = 2_500, seed = 41)
                .listen()
            assertTrue("delay $delay: only ${heard.userSent} was sent", heard.userSent >= 0.9f)
            // Sent from the first hint of a voice on, which can come slightly early.
            assertTrue("nothing before the user speaks", heard.order.first() * MIC_FRAME_MS >= 6_300)
            assertTrue("nothing long after", heard.order.last() * MIC_FRAME_MS <= 10_500)
            assertTrue("stopped at ${heard.stoppedAtMs}", heard.stoppedAtMs ?: 0 in 7_100..8_500)
            assertFalse("the assistant is loud again", heard.staysHushed)
        }
    }

    @Test
    fun `the user can interrupt although the loudspeaker is louder than they are`() {
        for (delay in listOf(60, 120, 220)) {
            val heard = Room(14.0, delay, echoVolume = 0.5f)
                .assistantSpeaks(at = 0.5, seconds = 12.0, seed = 45)
                .userSpeaks(at = 7.0, seconds = 2.5, rms = 1_000, seed = 46)
                .listen()
            assertTrue("delay $delay: only ${heard.userSent} was sent", heard.userSent >= 0.8f)
            // Sent from the first hint of a voice on, which can come slightly early.
            assertTrue("nothing before the user speaks", heard.order.first() * MIC_FRAME_MS >= 6_300)
            assertTrue("hushed at ${heard.hushedAtMs}", heard.hushedAtMs.any { it in 7_000..8_000 })
            assertTrue("stopped at ${heard.stoppedAtMs}", heard.stoppedAtMs ?: 0 in 7_100..8_500)
            assertFalse("the assistant is loud again", heard.staysHushed)
        }
    }

    @Test
    fun `the assistant is rarely hushed for nothing`() {
        for (volume in listOf(0.1f, 0.5f, 1f)) {
            val heard = Room(40.0, delayMs = 120, echoVolume = volume)
                .assistantSpeaks(at = 0.5, seconds = 18.0, seed = 47)
                .assistantSpeaks(at = 21.0, seconds = 17.0, seed = 48)
                .listen()
            assertEquals("sent at volume $volume", 0, heard.order.size)
            assertTrue("volume $volume: hushed at ${heard.hushedAtMs}", heard.hushedAtMs.size <= 2)
            assertFalse(heard.staysHushed)
        }
    }

    @Test
    fun `bursts of echo are not taken for the user`() {
        for (volume in listOf(0.05f, 0.1f, 0.2f)) {
            val heard = Room(40.0, delayMs = 120, echoVolume = volume, echoComesInBursts = true)
                .assistantSpeaks(at = 0.5, seconds = 18.0, seed = 52)
                .assistantSpeaks(at = 21.0, seconds = 17.0, seed = 53)
                .listen()
            assertEquals("sent at volume $volume", 0, heard.order.size)
            assertTrue("the bursts are suspicious", heard.hushedAtMs.isNotEmpty())
            assertFalse(heard.staysHushed)
        }
    }

    @Test
    fun `a phone that lets the assistant through in bursts never stops it`() {
        for (volume in listOf(0.02f, 0.05f, 0.1f, 0.2f)) for (seed in 52..54) {
            val heard = Room(40.0, delayMs = 120, echoVolume = volume, echoComesInBursts = true)
                .assistantSpeaks(at = 0.5, seconds = 18.0, seed = seed)
                .assistantSpeaks(at = 21.0, seconds = 17.0, seed = seed + 10)
                .listen(onPhone = true)
            assertEquals("volume $volume, reply $seed", null, heard.stoppedAtMs)
            assertEquals("sent at volume $volume, reply $seed", 0, heard.order.size)
            assertTrue("paused ${heard.hushedAtMs.size} times at volume $volume, reply $seed", heard.hushedAtMs.size <= 3)
            assertFalse(heard.staysHushed)
        }
    }

    @Test
    fun `the user can interrupt on a phone`() {
        for (volume in listOf(0.002f, 0.05f, 0.1f)) for (seed in 55..57) {
            val heard = Room(18.0, delayMs = 120, echoVolume = volume, echoComesInBursts = true)
                .assistantSpeaks(at = 0.5, seconds = 14.0, seed = 54)
                .userSpeaks(at = 8.0, seconds = 2.5, rms = 1_200, seed = seed)
                .listen(onPhone = true)
            assertTrue("volume $volume, user $seed: stopped at ${heard.stoppedAtMs}", heard.stoppedAtMs ?: 0 in 8_000..9_500)
            // It takes some syllables to tell them apart, the first of which can be lost.
            assertTrue("volume $volume, user $seed: only ${heard.userSent} was sent", heard.userSent >= 0.85f)
            assertFalse(heard.staysHushed)
            assertInOrder(heard)
        }
    }

    @Test
    fun `whoever is still talking when a reply begins gets to finish`() {
        val heard = Room(14.0, delayMs = 120, echoVolume = 0.05f)
            .assistantSpeaks(at = 0.5, seconds = 6.0, seed = 58)
            .userSpeaks(at = 7.4, seconds = 2.5, rms = 1_000, seed = 59)
            .assistantSpeaks(at = 8.2, seconds = 4.0, seed = 61)
            .listen(onPhone = true)
        assertTrue("stopped at ${heard.stoppedAtMs}", heard.stoppedAtMs ?: 0 in 8_200..9_500)
        assertTrue("only ${heard.userSent} was sent", heard.userSent >= 0.9f)
    }

    @Test
    fun `a phone waits longer for the echo after it was mistaken for the user`() {
        val learned = LearnedEcho()
        val gate = LiveMicGate(pausesToListen = true, learned = learned)
        val before = learned.tailMs
        gate.onFalseAlarm()
        assertTrue(learned.tailMs > before)
        repeat(10) { gate.onFalseAlarm() }
        assertTrue("the user would not get a word in", learned.tailMs <= 800)
    }

    @Test
    fun `turning up the volume is not an interruption`() {
        val heard = Room(18.0, delayMs = 120, echoVolume = 0.15f)
            .assistantSpeaks(at = 1.0, seconds = 4.0, seed = 50)
            .assistantSpeaks(at = 8.0, seconds = 6.0, seed = 51, volume = 0.6f)
            .listen()
        assertEquals(0, heard.order.size)
    }

    @Test
    fun `speech during a tool call is delayed, not lost`() {
        val gate = LiveMicGate()
        val voice = speech(1.2, INPUT_SAMPLE_RATE, seed = 60)
        val frames = voice.toList().chunked(MIC_FRAME_BYTES / 2).map { part ->
            ByteArray(MIC_FRAME_BYTES).also { out -> part.forEachIndexed { i, v -> putPcm16(out, i, v.toInt()) } }
        }
        val during = frames.dropLast(1).flatMapIndexed { i, f -> gate.process(f, START + i * MIC_FRAME_MS, holdForToolCall = true) }
        assertTrue(during.isEmpty())
        val after = gate.process(frames.last(), START + frames.size * MIC_FRAME_MS)
        assertEquals(frames.size, after.size)
        assertTrue(frames.zip(after).all { (said, sent) -> said === sent })
    }

    @Test
    fun `audio cut off by an interruption counts as never played`() {
        val played = PlayedAudio()
        val loud = ByteArray(OUTPUT_SAMPLE_RATE * 2) { 40 }
        played.write(loud, 0, loud.size, START)
        played.cutAt(START + 400)
        assertTrue(played.level(START + 300, START + 400) > 1_000)
        assertEquals(0f, played.level(START + 400, START + 1_000))
        played.write(loud, 0, loud.size, START + 700)
        assertEquals(0f, played.level(START + 400, START + 690))
        assertTrue(played.level(START + 700, START + 800) > 1_000)
    }

    @Test
    fun `audio that waits for the end of a pause is heard after it`() {
        val played = PlayedAudio()
        val loud = ByteArray(OUTPUT_SAMPLE_RATE * 2) { 40 }
        played.write(loud, 0, loud.size, START)
        played.pause(START + 400)
        played.write(loud, 0, loud.size / 5, null)
        assertEquals(0f, played.level(START + 416, START + 3_000))
        played.resume(START + 900)
        assertTrue(played.level(START + 300, START + 400) > 1_000)
        assertEquals(0f, played.level(START + 416, START + 884))
        assertTrue("600 ms were left, and 200 ms were added", played.averageLevel(START + 900, START + 1_700) > 5_000)
        assertEquals(0f, played.level(START + 1_716, START + 3_000))

        played.pause(START + 1_000)
        played.cutAt(START + 1_100)
        played.write(loud, 0, loud.size, START + 2_000)
        assertEquals("the rest is gone", 0f, played.level(START + 1_016, START + 1_984))
        assertTrue("the next reply is not", played.level(START + 2_000, START + 2_100) > 1_000)
    }

    @Test
    fun `frames read late in a burst keep the time they were recorded`() {
        val clock = MicClock()
        val prompt = (1..10).map { clock.startOf(MIC_FRAME_MS, START + it * 40L) }
        // The thread stalls for 400 ms, then reads the ten waiting frames at once.
        val burst = (11..20).map { clock.startOf(MIC_FRAME_MS, START + 800L) }
        (prompt + burst).forEachIndexed { i, start -> assertEquals((START + i * 40).toDouble(), start.toDouble(), 12.0) }
    }

    private companion object {
        /** Every 10 ms another polarity and strength: nothing is left that could be compared. */
        val DISTORTION = Random(5).let { random -> FloatArray(997) { random.nextFloat() * if (random.nextBoolean()) 1 else -1 } }
        const val START = 1_000_000L

        /** Delay in ms and strength of each way the sound takes. */
        val WALLS = listOf(0 to 1f, 13 to 0.5f, 29 to 0.4f, 47 to 0.3f, 80 to 0.2f, 120 to 0.1f)
    }
}
