package com.samedtevin.ifx.home.ui

import com.samedtevin.ifx.data.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IfxVoiceTurnsTest {

    // ---- What waits for the end of a reply ----

    /** Asks every 60 ms, as the app does. @return when the action ran, or null. */
    private fun AfterReply.runsAt(from: Long, until: Long, isPlayerIdle: (Long) -> Boolean): Long? =
        (from..until step 60).firstOrNull { take(it, isPlayerIdle(it)) != null }

    @Test
    fun `a screen is only left after the announcement was heard`() {
        val afterReply = AfterReply()
        afterReply.schedule(1_000) {}
        afterReply.onReply(1_500)
        afterReply.onReplyOver(1_700)
        // Received by 1.7 s, but heard from 1.6 s to 4 s.
        val at = afterReply.runsAt(1_000, 20_000) { it !in 1_600..4_000 }
        assertTrue("ran at $at", at ?: 0 in 4_300..4_500)
        assertNull("runs only once", afterReply.runsAt(20_000, 40_000) { true })
    }

    @Test
    fun `a pause in the announcement is not its end`() {
        val afterReply = AfterReply()
        afterReply.schedule(1_000) {}
        assertNull(afterReply.runsAt(1_000, 3_000) { true })
        afterReply.onReply(3_000)
        assertNull(afterReply.runsAt(3_000, 6_000) { true })
        afterReply.onReplyOver(6_000)
        assertTrue(afterReply.runsAt(6_000, 7_000) { true } != null)
    }

    @Test
    fun `it happens without an announcement, too`() {
        val afterReply = AfterReply()
        afterReply.schedule(1_000) {}
        val at = afterReply.runsAt(1_000, 20_000) { true }
        assertTrue("ran at $at", at ?: 0 in 5_900..6_200)
    }

    // ---- Replies that were stopped ----

    private fun StoppedReply.resumesAt(from: Long, until: Long, isHearing: (Long) -> Boolean = { false }, isReplying: (Long) -> Boolean = { false }) =
        (from..until step 60).firstOrNull { shouldResume(it, isHearing(it), isReplying(it)) }

    @Test
    fun `a reply goes on after a noise, but not after words`() {
        val noise = StoppedReply().apply { onStopped(1_000) }
        val at = noise.resumesAt(1_000, 20_000, isHearing = { it < 2_000 })
        assertTrue("went on at $at", at ?: 0 in 4_100..4_300)
        assertNull("only once", noise.resumesAt(4_400, 20_000))

        val words = StoppedReply().apply { onStopped(1_000) }
        assertNull(words.resumesAt(1_000, 2_500))
        words.onUserWords(2_500)
        assertNull(words.resumesAt(2_500, 20_000))
    }

    @Test
    fun `words that were known before the server stopped the reply count, too`() {
        val stopped = StoppedReply().apply { onUserWords(900) }
        stopped.onStopped(1_000)
        assertNull(stopped.resumesAt(1_000, 20_000))
    }

    @Test
    fun `the server gets time to tell what it heard`() {
        val stopped = StoppedReply().apply { onStopped(1_000) }
        stopped.onHeardByServer(2_000)
        val at = stopped.resumesAt(2_000, 20_000)
        assertTrue("went on at $at", at ?: 0 in 6_900..7_200)
    }

    @Test
    fun `a stopped reply waits until the server can listen again`() {
        val at = StoppedReply().apply { onStopped(1_000) }.resumesAt(1_000, 30_000, isReplying = { it < 6_000 })
        assertTrue("went on at $at", at ?: 0 in 8_000..8_400)
        assertTrue("not forever", StoppedReply().apply { onStopped(1_000) }.resumesAt(1_000, 30_000, isReplying = { true }) != null)
    }

    // ---- Words that never arrived ----

    private fun MissedWords.repeatsAt(from: Long, until: Long, voice: LongRange, isReplying: (Long) -> Boolean = { false }) =
        (from..until step 60).filter { shouldRepeat(it, it in voice, isReplying(it)) }

    @Test
    fun `a short word during a reply is repeated once the server can listen`() {
        val at = MissedWords().repeatsAt(0, 30_000, voice = 1_000L..2_000L, isReplying = { it < 7_000 })
        assertEquals(1, at.size)
        assertTrue("repeated at $at", at.single() in 7_000..7_100)
    }

    @Test
    fun `words without any reaction are repeated once`() {
        val at = MissedWords().repeatsAt(0, 30_000, voice = 1_000L..2_000L)
        assertEquals(1, at.size)
        assertTrue("repeated at $at", at.single() in 4_900..5_200)
    }

    @Test
    fun `words that arrived are not repeated`() {
        val missed = MissedWords()
        assertTrue(missed.repeatsAt(0, 2_900, voice = 1_000L..2_000L).isEmpty())
        missed.onServerReaction()
        assertTrue(missed.repeatsAt(2_900, 30_000, voice = 1_000L..2_000L).isEmpty())
        assertFalse(missed.shouldRepeat(40_000, isHearingVoice = false, isServerReplying = false))
    }

    // ---- Replies that break off ----

    private fun BrokenReply.says(nowMs: Long, words: String, soundMs: Long = words.length * 60L) = onReply(nowMs, words, soundMs)

    @Test
    fun `a reply that ends in the middle of a sentence is asked for its rest, but not forever`() {
        val reply = BrokenReply()
        for (round in 0 until 3) {
            val t = 10_000L * round
            reply.says(t, "You can build")
            reply.says(t + 200, " your own Sparks and")
            reply.onTurnComplete(t + 300)
            assertTrue(reply.isDoubtful)
            assertNull("more may still come", reply.wordsToGoOnFrom(t + 600, isPlayerIdle = false))
            val words = reply.wordsToGoOnFrom(t + 1_100, isPlayerIdle = false)
            assertEquals(if (round < 2) "You can build your own Sparks and" else null, words)
            assertNull("only once for each reply", reply.wordsToGoOnFrom(t + 9_000, isPlayerIdle = true))
        }
    }

    @Test
    fun `complete replies are left alone in every language`() {
        val replies = listOf("You're welcome.", "¡Hasta luego!", "またね！", "はい、聞いています。何をしましょうか。", "ماذا سنفعل اليوم؟", "He said that it is \"done.\"", "**Bitte sehr, gern geschehen!**", "Görüşürüz")
        for (words in replies) {
            val reply = BrokenReply()
            reply.says(1_000, words.dropLast(3))
            reply.says(1_100, words.takeLast(3))
            reply.onTurnComplete(1_200)
            assertFalse(words, reply.isDoubtful)
            assertNull(words, reply.wordsToGoOnFrom(60_000, isPlayerIdle = true))
        }
    }

    @Test
    fun `the end of an earlier turn does not break the reply that has just begun`() {
        val reply = BrokenReply()
        reply.says(1_000, "You can build your own")
        reply.onTurnComplete(1_010)
        reply.says(1_100, " Sparks.")
        assertFalse(reply.isDoubtful)
        reply.onTurnComplete(3_000)
        assertNull(reply.wordsToGoOnFrom(60_000, isPlayerIdle = true))
    }

    @Test
    fun `words that were written but not spoken are asked for`() {
        val reply = BrokenReply()
        val text = "You can build your own Sparks in the Visual Builder and test them with a Dry-Run."
        reply.says(1_000, text, soundMs = 1_200)
        reply.onTurnComplete(1_100)
        assertEquals("You can build your", reply.wordsToGoOnFrom(2_000, isPlayerIdle = false))
        reply.says(5_000, text, soundMs = 0)
        reply.onTurnComplete(5_100)
        assertEquals("nothing was heard at all", "", reply.wordsToGoOnFrom(6_000, isPlayerIdle = true))
    }

    @Test
    fun `a reply that the user or a command ended is not broken`() {
        val reply = BrokenReply()
        reply.says(1_000, "You can build your own")
        reply.onExplained()
        reply.onTurnComplete(1_100)
        assertNull(reply.wordsToGoOnFrom(60_000, isPlayerIdle = true))
        assertNull("nothing was said at all", BrokenReply().apply { onTurnComplete(1_000) }.wordsToGoOnFrom(9_000, isPlayerIdle = true))
    }

    @Test
    fun `a server that falls silent in the middle of a reply is noticed once everything was heard`() {
        val reply = BrokenReply()
        reply.says(1_000, "You can build your own")
        assertNull("still playing", reply.wordsToGoOnFrom(20_000, isPlayerIdle = false))
        assertNull("may only be slow", reply.wordsToGoOnFrom(3_000, isPlayerIdle = true))
        assertEquals("You can build your own", reply.wordsToGoOnFrom(6_000, isPlayerIdle = true))
        assertNull(reply.wordsToGoOnFrom(12_000, isPlayerIdle = true))
    }

    // ---- Language ----

    @Test
    fun `the instructions contain no phrase in another language than the chosen one`() {
        fun LivePhrases.all() = listOf(greeting, youAreWelcome, goodbye, listening, onMyWay, refusal)
        for (language in AppLanguage.entries) {
            val prompt = liveSystemPrompt(language, "Kral", "", "", "")
            val rule = "RESPOND IN ${language.englishName.uppercase()}."
            assertTrue(prompt.startsWith(rule) && prompt.lines().last().startsWith(rule))
            assertTrue(livePhrasesFor(language).goodbye in prompt)
            val own = livePhrasesFor(language).all()
            for (other in AppLanguage.entries - language) {
                val foreign = livePhrasesFor(other).all().filter { it !in own && it in prompt }
                assertTrue("$language: $foreign", foreign.isEmpty())
            }
        }
    }
}
