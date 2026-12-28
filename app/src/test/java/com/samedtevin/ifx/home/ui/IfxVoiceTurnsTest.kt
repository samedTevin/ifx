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
    fun `a noise right at the beginning of the answer does not silence it for good`() {
        val stopped = StoppedReply().apply { onUserWords(900) }
        stopped.onNewReply()
        stopped.onStopped(1_600)
        val at = stopped.resumesAt(1_600, 20_000)
        assertTrue("went on at $at", at ?: 0 in 3_700..4_000)
    }

    @Test
    fun `the server gets time to tell what it heard`() {
        val stopped = StoppedReply().apply { onStopped(1_000) }
        stopped.onHeardByServer(2_000)
        val at = stopped.resumesAt(2_000, 20_000)
        assertTrue("went on at $at", at ?: 0 in 4_400..4_700)
    }

    @Test
    fun `a stopped reply waits until the server can listen again, but not for the whole of a long one`() {
        val short = StoppedReply().apply { onStopped(1_000) }.resumesAt(1_000, 30_000, isReplying = { it < 2_500 })
        assertTrue("went on at $short", short ?: 0 in 4_500..4_900)
        val long = StoppedReply().apply { onStopped(1_000) }.resumesAt(1_000, 60_000, isReplying = { it < 40_000 })
        assertTrue("went on at $long", long ?: 0 in 5_000..5_400)
    }

    // ---- Replies that break off ----

    private fun BrokenReply.says(nowMs: Long, words: String, soundMs: Long = words.length * 60L) = onReply(nowMs, words, soundMs)

    @Test
    fun `a reply that ends in the middle of a sentence is asked for its rest, but not forever`() {
        val reply = BrokenReply()
        for (round in 0 until 5) {
            val t = 10_000L * round
            reply.says(t, "You can build")
            reply.says(t + 200, " your own Sparks and")
            reply.onTurnComplete(t + 300)
            assertTrue(reply.isDoubtful)
            assertNull("more may still come", reply.wordsToGoOnFrom(t + 600, isPlayerIdle = false))
            val words = reply.wordsToGoOnFrom(t + 1_100, isPlayerIdle = false)
            assertEquals(if (round < 4) "You can build your own Sparks and" else null, words)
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
    fun `a noise that makes the server drop the rest of a reply costs nothing of it`() {
        val reply = BrokenReply()
        reply.says(1_000, "You can build your own Sparks.")
        reply.onStopped()
        reply.onCutByServer()
        reply.onTurnComplete(1_300)
        assertNull("the user may be talking", reply.wordsToGoOnFrom(3_000, isPlayerIdle = true))
        reply.onResumed(4_000)
        assertTrue("nothing else may happen before the rest", reply.isDoubtful)
        assertEquals("You can build your own Sparks.", reply.wordsToGoOnFrom(4_800, isPlayerIdle = false))
        reply.says(5_500, " Then test them with a Dry-Run.")
        reply.onGenerated()
        reply.onTurnComplete(5_600)
        assertNull(reply.wordsToGoOnFrom(60_000, isPlayerIdle = true))
    }

    @Test
    fun `nothing is asked for if the whole reply had arrived, or the user did talk`() {
        val whole = BrokenReply()
        whole.says(1_000, "You can build your own Sparks.")
        whole.onGenerated()
        whole.onStopped()
        whole.onCutByServer()
        whole.onResumed(4_000)
        whole.onTurnComplete(4_100)
        assertNull(whole.wordsToGoOnFrom(60_000, isPlayerIdle = true))

        val interrupted = BrokenReply()
        interrupted.says(1_000, "You can build your own")
        interrupted.onStopped()
        interrupted.onCutByServer()
        interrupted.onExplained()
        interrupted.onResumed(4_000)
        assertNull(interrupted.wordsToGoOnFrom(60_000, isPlayerIdle = true))

        val answeredAnyway = BrokenReply()
        answeredAnyway.says(1_000, "You can build your own")
        answeredAnyway.onCutByServer()
        answeredAnyway.says(2_000, "Okay, I'm listening.")
        answeredAnyway.onTurnComplete(2_100)
        assertNull(answeredAnyway.wordsToGoOnFrom(60_000, isPlayerIdle = true))
    }

    @Test
    fun `a stopped reply that the server went on with is judged as a whole`() {
        val reply = BrokenReply()
        reply.says(1_000, "You can build your own")
        reply.onStopped()
        reply.says(1_200, " Sparks and")
        reply.onTurnComplete(1_300)
        assertNull(reply.wordsToGoOnFrom(3_000, isPlayerIdle = true))
        reply.onResumed(3_500)
        assertEquals("You can build your own Sparks and", reply.wordsToGoOnFrom(3_600, isPlayerIdle = false))
    }

    @Test
    fun `an announced list without its items is not complete`() {
        for (words in listOf("You can do these things:", "Here is how it works. 1.")) {
            val reply = BrokenReply()
            reply.says(1_000, words)
            reply.onTurnComplete(1_100)
            assertEquals(words, reply.wordsToGoOnFrom(2_000, isPlayerIdle = false))
        }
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

    // ---- What the user says ----

    @Test
    fun `the recording is written down, and Gemini Live only helps out`() {
        val turns = SpokenTurns()
        assertNull("nobody has spoken", turns.end())
        turns.begin()
        turns.onSound(byteArrayOf(1, 2))
        turns.onSound(byteArrayOf(3, 4))
        val first = turns.end()!!
        assertNull("over already", turns.end())
        assertEquals(listOf<Byte>(1, 2, 3, 4), turns.recordingOf(first)!!.toList())

        assertFalse(turns.onLiveWords("No, a ver.")!!.hasFailed)
        assertEquals("Ne haber?", turns.onWrittenDown(first, "Ne haber?"))
        assertNull("known better", turns.onLiveWords(" Late"))

        turns.begin()
        val second = turns.end()!!
        turns.onLiveWords(" Bana ifx'i")
        assertEquals("Bana ifx'i", turns.onWrittenDown(second, null))
        assertEquals("the rest is shown, too", " Bana ifx'i anlat.", turns.onLiveWords(" anlat.")!!.takeIf { it.hasFailed }?.liveWords.toString())

        turns.begin()
        assertEquals("a noise", "", turns.onWrittenDown(turns.end()!!.also { turns.onLiveWords("나이스 샷.") }, ""))
        assertFalse(turns.isLatest(second))
        assertEquals(3, turns.count)
    }

    @Test
    fun `a recording that is too long is left to Gemini Live`() {
        val turns = SpokenTurns()
        turns.begin()
        repeat(61) { turns.onSound(ByteArray(32_000)) }
        assertNull(turns.recordingOf(turns.end()!!))
    }

    @Test
    fun `a Spark is only deleted after the user has answered`() {
        val confirmation = DeleteConfirmation()
        assertFalse("asked first", confirmation.isConfirmed("water", turn = 4))
        assertFalse("nobody has answered yet", confirmation.isConfirmed("water", turn = 4))
        assertFalse("another one", confirmation.isConfirmed("bill", turn = 5))
        assertTrue(confirmation.isConfirmed("water", turn = 5))
        assertFalse("it counts once", confirmation.isConfirmed("water", turn = 5))
        assertFalse("that was long ago", confirmation.isConfirmed("bill", turn = 9))
        assertTrue(confirmation.isConfirmed("bill", turn = 11))
    }

    // ---- Transcripts ----

    @Test
    fun `the name of the app is written correctly, and nothing else is changed`() {
        assertEquals("Bana ifx'i anlatsana.", withOwnName("Bana AFX'i anlatsana."))
        for (heard in listOf("Hafix", "IFX", "İfix", "ifiks", "Afiks", "I.F.X", "FX", "Efiks", "İfex", "İfx")) assertEquals("ifx nedir?", withOwnName("$heard nedir?"))
        for (text in listOf("If X happens, turn it on.", "Hafıza dolu", "Fix it", "Eksik mi?", "affix", "Netflix")) assertEquals(text, withOwnName(text))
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

    @Test
    fun dictatingAgain_addsToTheTextOrReplacesIt() {
        val first = DictatedPrompt().onMicrophone().onWords("Her sabah 8'de su hatırlat.")
        assertFalse(first.hasChoice)
        val again = first.onMicrophone().onWords("Saat 9 olsun.")
        assertTrue(again.hasChoice)
        assertEquals("Her sabah 8'de su hatırlat. Saat 9 olsun.", again.text)
        val fresh = again.copy(startOver = true)
        assertEquals("Saat 9 olsun.", fresh.text)
        assertEquals("Saat 9 olsun. Teşekkürler.", fresh.onWords("Teşekkürler.").text)
        assertEquals(again.text, fresh.copy(startOver = false).text)
        assertEquals("Saat 9 olsun. Bir de not al.", fresh.onMicrophone().onWords("Bir de not al.").text)
    }

    @Test
    fun wordsThatComeLate_belongToTheOldText() {
        val again = DictatedPrompt().onMicrophone().onWords("Bir.").onMicrophone().onWords("Üç.").onWords("İki.", isLate = true)
        assertEquals("Bir. İki. Üç.", again.text)
        assertEquals("Üç.", again.copy(startOver = true).text)
    }

    @Test
    fun typedText_isKeptAndCanBeAddedTo() {
        val typed = DictatedPrompt().onTyped("Su iç")
        assertEquals("Su iç", typed.text)
        assertEquals("Su iç her saat", typed.onMicrophone().onWords("her saat").text)
        assertEquals("Çay iç", typed.onMicrophone().onWords("her saat").onTyped("Çay iç").text)
    }

    @Test
    fun typingLetterByLetter_keepsTheSpaces() {
        fun DictatedPrompt.type(words: String) = words.fold(this) { prompt, letter -> prompt.onTyped(prompt.text + letter) }
        assertEquals("Her gün 10:00 da su iç ", DictatedPrompt().type("Her gün 10:00 da su iç ").text)
        val dictated = DictatedPrompt().onMicrophone().onWords("Su iç")
        assertEquals("Su iç her saat", dictated.type(" her saat").text)
        assertEquals("Su iç her saat", dictated.onMicrophone().type(" her saat").text)
        assertEquals("Çay iç", dictated.onMicrophone().copy(startOver = true).type("Çay iç").text)
    }

    @Test
    fun newSession_knowsWhatWasSaidInTheChat() {
        val chat = LiveConversation(listOf(Triple("u1", true, "Adım Ece."), Triple("a1", false, "Memnun oldum."), Triple("a2", false, "")))
        assertFalse(chat.isEmpty)
        chat.addReply("Hoş ")
        chat.addReply("geldin.")
        chat.setUserWords("u2", "Adım ne?")
        assertEquals("User: Adım Ece.\nYou: Memnun oldum.\nYou: Hoş geldin.\nUser: Adım ne?", chat.transcript())
        assertEquals("Hoş geldin.", chat.lastAssistantWords())
        assertTrue(LiveConversation().isEmpty)
    }

    @Test
    fun deletionAskedInAnOldSession_isNotConfirmedByTheNewOne() {
        val confirmation = DeleteConfirmation()
        assertFalse(confirmation.isConfirmed("a", 1))
        confirmation.clear()
        assertFalse(confirmation.isConfirmed("a", 2))
        assertTrue(confirmation.isConfirmed("a", 3))
    }
}
