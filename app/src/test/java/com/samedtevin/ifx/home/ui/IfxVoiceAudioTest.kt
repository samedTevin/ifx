package com.samedtevin.ifx.home.ui

import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.MediaRecorder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class IfxVoiceAudioTest {

    // ---- Playback ----

    /** Plays in real time like an AudioTrack: write() blocks while the buffer is full. */
    private class FakeSink(override val startFrames: Int = 960, private val capacity: Int = 7_200) : PcmSink {
        val heard = ArrayList<Short>()
        private val pending = ArrayList<Short>()
        private var startedAt = 0L
        private var running = false
        private var playing = false
        private var played = 0
        private var paused = false
        private var wasPlaying = false

        @Synchronized
        private fun advance() {
            val now = System.nanoTime()
            if (running && !paused && !playing && pending.size >= startFrames) {
                playing = true
                startedAt = now
            }
            if (!playing) return
            val due = ((now - startedAt) * OUTPUT_SAMPLE_RATE / 1_000_000_000L).toInt()
            startedAt += due * 1_000_000_000L / OUTPUT_SAMPLE_RATE
            val n = minOf(due, pending.size)
            heard.addAll(pending.subList(0, n))
            pending.subList(0, n).clear()
            played += n
        }

        override val playedFrames: Int
            @Synchronized get() { advance(); return played }

        @Synchronized
        override fun start() { running = true; paused = false; played = 0; loudness = 1f }

        @Volatile
        var loudness = 0f
        override fun setVolume(volume: Float) { loudness = volume }

        @Synchronized
        override fun pause() { advance(); paused = true; wasPlaying = playing; playing = false }

        @Synchronized
        override fun resume() { paused = false; playing = wasPlaying; startedAt = System.nanoTime() }

        // Like AudioTrack: waits for room, but not while it is paused.
        override fun write(pcm: ByteArray, offset: Int, length: Int): Int {
            fun isFull() = pending.size + length / 2 > capacity
            while (synchronized(this) { advance(); running && !paused && isFull() }) Thread.sleep(1)
            synchronized(this) {
                if (paused && isFull()) return 0
                for (i in 0 until length / 2) {
                    val lo = pcm[offset + i * 2].toInt() and 0xFF
                    pending.add(((pcm[offset + i * 2 + 1].toInt() shl 8) or lo).toShort())
                }
                advance()
            }
            return length
        }

        @Synchronized
        override fun stopAndClear() { advance(); running = false; playing = false; paused = false; pending.clear(); played = 0 }
        override fun release() = Unit

        @Synchronized
        fun snapshot(): ShortArray = heard.toShortArray()
    }

    private fun tone(ms: Int, amplitude: Int = 8_000, hz: Double = 220.0): ByteArray {
        val n = OUTPUT_SAMPLE_RATE / 1000 * ms
        return ByteArray(n * 2).also { out ->
            for (i in 0 until n) {
                // Cosine-like phase: starts and ends far from zero, so any hard edge would click.
                val v = (amplitude * sin(2 * PI * hz * i / OUTPUT_SAMPLE_RATE + PI / 2)).toInt()
                out[i * 2] = (v and 0xFF).toByte()
                out[i * 2 + 1] = (v shr 8).toByte()
            }
        }
    }

    private fun waitUntil(timeoutMs: Long = 4_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMs
        while (!condition()) {
            assertTrue("timed out", System.currentTimeMillis() < end)
            Thread.sleep(2)
        }
    }

    private fun LiveAudioPlayer.playAll(vararg chunks: ByteArray) {
        chunks.forEach(::enqueue)
        endTurn()
        waitUntil { isIdle }
    }

    /** A 220 Hz tone moves < 500 per sample at this amplitude; a click jumps by thousands. */
    private fun assertNoClicks(pcm: ShortArray) {
        var previous = 0
        for (sample in pcm + 0) {
            assertTrue("jump from $previous to $sample", abs(sample - previous) < 900)
            previous = sample.toInt()
        }
    }

    private operator fun ShortArray.plus(last: Int): ShortArray = this + shortArrayOf(last.toShort())

    @Test
    fun `the end of a reply is heard completely`() {
        val sink = FakeSink()
        val player = LiveAudioPlayer(sink)
        val reply = tone(900)
        player.playAll(*reply.toList().chunked(1_920).map { it.toByteArray() }.toTypedArray())

        val heard = sink.snapshot()
        assertEquals(reply.size / 2 + LiveAudioPlayer.FADE_SAMPLES, heard.size)
        assertNoClicks(heard)
        player.release()
    }

    @Test
    fun `a one-sample first chunk still gets a soft start`() {
        val sink = FakeSink()
        val player = LiveAudioPlayer(sink)
        player.playAll(tone(200).copyOf(2), tone(300))
        assertNoClicks(sink.snapshot())
        player.release()
    }

    @Test
    fun `a very short reply is played`() {
        val sink = FakeSink(startFrames = 7_200)
        val player = LiveAudioPlayer(sink)
        player.playAll(tone(60))
        assertTrue(sink.snapshot().count { it.toInt() != 0 } > 1_200)
        player.release()
    }

    @Test
    fun `a network gap neither clicks nor loses audio`() {
        val sink = FakeSink()
        val player = LiveAudioPlayer(sink)
        player.enqueue(tone(200))
        Thread.sleep(450)
        assertTrue("still the same reply", player.isSpeaking)
        player.playAll(tone(300))

        val heard = sink.snapshot()
        assertNoClicks(heard)
        assertTrue(heard.size >= OUTPUT_SAMPLE_RATE / 1000 * 500)
        player.release()
    }

    @Test
    fun `interrupting drops the old reply and plays the next one`() {
        val sink = FakeSink()
        val player = LiveAudioPlayer(sink)
        player.enqueue(tone(3_000))
        waitUntil { sink.snapshot().size > 2_400 }
        player.interrupt()
        val next = ByteArray(OUTPUT_SAMPLE_RATE / 1000 * 300 * 2) { if (it % 2 == 0) 100 else 0 }
        player.playAll(next)

        val heard = sink.snapshot()
        assertTrue("old reply stopped early", heard.size < OUTPUT_SAMPLE_RATE)
        assertArrayEquals(
            ShortArray(7_000) { 100 },
            heard.copyOfRange(heard.size - LiveAudioPlayer.FADE_SAMPLES - 7_000, heard.size - LiveAudioPlayer.FADE_SAMPLES)
        )
        player.release()
    }

    @Test
    fun `a stopped reply stays silent although more of it arrives, and the next one is heard`() {
        for (serverNotices in listOf(true, false)) {
            val sink = FakeSink()
            val player = LiveAudioPlayer(sink)
            repeat(10) { player.enqueue(tone(200)) }
            waitUntil { sink.snapshot().size > 4_800 }
            player.stopReply()
            waitUntil { player.isIdle }
            val heard = sink.snapshot().size
            repeat(5) { player.enqueue(tone(200)) }
            Thread.sleep(300)
            assertEquals(heard, sink.snapshot().size)
            assertTrue(player.isIdle)

            if (serverNotices) player.interrupt() else player.endTurn()
            player.playAll(tone(300))
            assertTrue("only ${sink.snapshot().size - heard}", sink.snapshot().size - heard >= 7_200)
            player.release()
        }
    }

    @Test
    fun `stopping a reply that was received completely does not affect the next one`() {
        val sink = FakeSink()
        val player = LiveAudioPlayer(sink)
        repeat(10) { player.enqueue(tone(200)) }
        player.endTurn()
        waitUntil { sink.snapshot().size > 4_800 }
        player.stopReply()
        waitUntil { player.isIdle }
        val heard = sink.snapshot().size
        assertTrue("stopped early", heard < 24_000)
        player.playAll(tone(300))
        assertTrue(sink.snapshot().size - heard >= 7_200)
        player.stopReply() // Nothing is playing: must not swallow the next reply either.
        player.playAll(tone(300))
        assertTrue(sink.snapshot().size - heard >= 14_400)
        player.release()
    }

    @Test
    fun `a reply that was stopped by a noise goes on without losing anything`() {
        for (isComplete in listOf(true, false)) {
            val sink = FakeSink()
            val player = LiveAudioPlayer(sink)
            // Each 200 ms at another level, to see what was heard.
            fun part(i: Int) = ByteArray(OUTPUT_SAMPLE_RATE / 1000 * 200 * 2).also { for (k in 0 until it.size / 2) putPcm16(it, k, 1_000 + i * 100) }
            for (i in 0 until 6) player.enqueue(part(i))
            waitUntil { sink.snapshot().size > 12_000 }
            player.stopReply()
            waitUntil { player.isIdle }
            val before = sink.snapshot()
            for (i in 6 until 9) player.enqueue(part(i))
            if (isComplete) player.endTurn()
            Thread.sleep(200)
            assertEquals("silent meanwhile", before.size, sink.snapshot().size)

            player.resumeReply()
            if (!isComplete) player.endTurn()
            waitUntil { !player.isIdle }
            waitUntil { player.isIdle }
            val after = sink.snapshot().drop(before.size)
            val stoppedIn = (before.max() - 1_000) / 100
            for (i in stoppedIn + 1 until 9) assertTrue("part $i after part $stoppedIn", after.count { it.toInt() == 1_000 + i * 100 } >= 4_500)
            assertTrue("does not start all over", after.none { it.toInt() == 1_000 } || stoppedIn <= 5)
            player.release()
        }
    }

    @Test
    fun `the rest of a reply that the server cut off follows what was still to be heard`() {
        val sink = FakeSink()
        val player = LiveAudioPlayer(sink)
        fun part(i: Int) = ByteArray(OUTPUT_SAMPLE_RATE / 1000 * 200 * 2).also { for (k in 0 until it.size / 2) putPcm16(it, k, 1_000 + i * 100) }
        for (i in 0 until 8) player.enqueue(part(i))
        waitUntil { sink.snapshot().size > 7_000 }
        player.stopReply()
        player.interrupt()
        waitUntil { player.isIdle }
        val before = sink.snapshot()

        // It was only a noise. The rest is asked for, and arrives while the old part is still playing.
        player.resumeReply()
        waitUntil { player.isSpeaking }
        player.endTurn()
        player.expectRest()
        player.forgetStoppedReply()
        for (i in 8 until 11) player.enqueue(part(i))
        player.endTurn()
        waitUntil { player.isIdle }
        val after = sink.snapshot().drop(before.size)
        val stoppedIn = (before.max() - 1_000) / 100
        for (i in stoppedIn + 1 until 11) assertTrue("part $i after part $stoppedIn", after.count { it.toInt() == 1_000 + i * 100 } >= 4_000)
        player.release()
    }

    @Test
    fun `a stopped reply does not come back once the user got a new one`() {
        val sink = FakeSink()
        val player = LiveAudioPlayer(sink)
        player.enqueue(tone(2_000))
        player.endTurn()
        waitUntil { sink.snapshot().size > 4_800 }
        player.stopReply()
        player.forgetStoppedReply()
        player.resumeReply()
        Thread.sleep(200)
        assertTrue("forgotten", player.isIdle)

        player.enqueue(tone(2_000))
        player.endTurn()
        waitUntil { player.isSpeaking }
        player.interrupt()
        player.resumeReply()
        waitUntil { player.isSpeaking }
        val start = sink.snapshot().size
        // The user's words arrive after all, and then the answer to them.
        player.forgetStoppedReply()
        player.playAll(tone(300))
        assertTrue("the old reply ended", sink.snapshot().size - start < OUTPUT_SAMPLE_RATE)
        player.release()
    }

    // ---- Route ----

    @Test
    fun `the loudspeaker is used like a call, headphones are not`() {
        assertEquals(LiveAudioRoute.LOUDSPEAKER, LiveAudioRoute.of(false, listOf(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE, AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)))
        assertEquals(LiveAudioRoute.HEADPHONES, LiveAudioRoute.of(false, listOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)))
        assertEquals(LiveAudioRoute.EMULATOR, LiveAudioRoute.of(true, listOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)))
        // Both sides have to be marked as a call, or the phone does not remove its own voice.
        assertEquals(AudioAttributes.USAGE_VOICE_COMMUNICATION, LiveAudioRoute.LOUDSPEAKER.usage)
        assertEquals(MediaRecorder.AudioSource.VOICE_COMMUNICATION, LiveAudioRoute.LOUDSPEAKER.micSources.first())
    }

    @Test
    fun `a call is never heard through the earpiece`() {
        val phone = listOf(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE, AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)
        assertEquals(1, LiveAudioRoute.bestCallDevice(phone))
        assertEquals(2, LiveAudioRoute.bestCallDevice(phone + AudioDeviceInfo.TYPE_WIRED_HEADSET))
        assertEquals(null, LiveAudioRoute.bestCallDevice(listOf(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE)))
    }

    @Test
    fun `a reply that never finishes does not stay on air`() {
        val player = LiveAudioPlayer(FakeSink())
        player.enqueue(tone(200))
        waitUntil { player.isSpeaking }
        waitUntil { player.isIdle }
        assertFalse(player.isSpeaking)
        player.release()
    }

    @Test
    fun `a paused reply goes on exactly where it was`() {
        // In the middle, and when everything was written but not heard yet.
        for (pausedAfter in listOf(4_800, 21_000)) {
            val sink = FakeSink()
            val player = LiveAudioPlayer(sink)
            val reply = tone(1_000)
            reply.toList().chunked(1_920).forEach { player.enqueue(it.toByteArray()) }
            player.endTurn()
            waitUntil { sink.snapshot().size > pausedAfter }
            player.pause(true)
            val before = sink.snapshot().size
            Thread.sleep(900)
            assertEquals("silent while paused", before, sink.snapshot().size)
            assertTrue("still the same reply", player.isSpeaking)

            player.pause(false)
            waitUntil { player.isIdle }
            val heard = sink.snapshot()
            assertEquals("paused after $before", reply.size / 2 + LiveAudioPlayer.FADE_SAMPLES, heard.size)
            assertNoClicks(heard)
            player.release()
        }
    }

    @Test
    fun `nothing starts while the player is paused`() {
        val sink = FakeSink()
        val player = LiveAudioPlayer(sink)
        player.pause(true)
        player.enqueue(tone(300))
        player.endTurn()
        Thread.sleep(500)
        assertEquals(0, sink.snapshot().size)
        player.pause(false)
        waitUntil { sink.snapshot().size >= 7_200 }
        waitUntil { player.isIdle }
        player.release()
    }

    @Test
    fun `a reply that is stopped while it is paused does not hold up the next one`() {
        for (stop in listOf<(LiveAudioPlayer) -> Unit>({ it.stopReply() }, { it.interrupt() })) {
            val sink = FakeSink()
            val played = PlayedAudio()
            val player = LiveAudioPlayer(sink, played)
            player.enqueue(tone(1_500))
            waitUntil { sink.snapshot().size > 4_800 }
            player.pause(true)
            stop(player)
            player.pause(false)
            waitUntil { player.isIdle }
            val before = sink.snapshot().size
            assertTrue("the rest is not heard", before < 36_000)

            player.interrupt()
            player.enqueue(tone(600))
            player.endTurn()
            waitUntil { sink.snapshot().size > before + 2_400 }
            val now = audioClockMs()
            assertTrue("its echo is expected", played.level(now, now + 100) > 4_000)
            waitUntil { player.isIdle }
            assertTrue(sink.snapshot().size - before >= 14_400)
            player.release()
        }
    }

    @Test
    fun `hushing a reply lowers it at once, and the next reply is loud again`() {
        val sink = FakeSink()
        val played = PlayedAudio()
        val player = LiveAudioPlayer(sink, played)
        try {
            player.hush(true)
            player.enqueue(tone(600))
            waitUntil { player.isSpeaking && sink.playedFrames > 0 }
            assertEquals("a request before the reply is void", 1f, sink.loudness)

            val before = audioClockMs()
            player.hush(true)
            assertEquals(LiveAudioPlayer.HUSHED_VOLUME, sink.loudness)
            assertTrue("what is still to be heard counts as quiet", played.level(before + 40, before + 200) < 8_000 * 0.2f)
            player.hush(false)
            assertEquals(1f, sink.loudness)

            player.hush(true)
            player.interrupt()
            waitUntil { player.isIdle }
            player.enqueue(tone(300))
            waitUntil { player.isSpeaking && sink.playedFrames > 0 }
            assertEquals(1f, sink.loudness)
            val now = audioClockMs()
            assertTrue("the echo of the next reply is expected at full level", played.level(now, now + 100) > 4_000)
        } finally {
            player.release()
        }
    }
}
