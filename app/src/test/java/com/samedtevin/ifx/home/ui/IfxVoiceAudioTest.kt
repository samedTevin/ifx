package com.samedtevin.ifx.home.ui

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

        @Synchronized
        private fun advance() {
            val now = System.nanoTime()
            if (running && !playing && pending.size >= startFrames) {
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
        override fun start() { running = true; played = 0 }

        override fun write(pcm: ByteArray, offset: Int, length: Int): Int {
            while (synchronized(this) { advance(); running && pending.size + length / 2 > capacity }) Thread.sleep(1)
            synchronized(this) {
                for (i in 0 until length / 2) {
                    val lo = pcm[offset + i * 2].toInt() and 0xFF
                    pending.add(((pcm[offset + i * 2 + 1].toInt() shl 8) or lo).toShort())
                }
                advance()
            }
            return length
        }

        @Synchronized
        override fun stopAndClear() { advance(); running = false; playing = false; pending.clear(); played = 0 }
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
    fun `a reply that never finishes does not stay on air`() {
        val player = LiveAudioPlayer(FakeSink())
        player.enqueue(tone(200))
        waitUntil { player.isSpeaking }
        waitUntil { player.isIdle }
        assertFalse(player.isSpeaking)
        player.release()
    }
}
