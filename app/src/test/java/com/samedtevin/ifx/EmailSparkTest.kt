package com.samedtevin.ifx

import com.samedtevin.ifx.ai.GeminiSparkGenerator
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.local.RunExecutionMode
import com.samedtevin.ifx.data.local.RunExecutionStatus
import com.samedtevin.ifx.engine.ActionDispatchResult
import com.samedtevin.ifx.engine.IfxActionDispatcher
import com.samedtevin.ifx.engine.IfxWorkflowEngine
import com.samedtevin.ifx.engine.SparkExecutionContext
import com.samedtevin.ifx.engine.SparkTriggerKind
import com.samedtevin.ifx.gmail.EmailKeywords
import com.samedtevin.ifx.gmail.ExtractedEmailSchedule
import com.samedtevin.ifx.gmail.GmailInboxService
import com.samedtevin.ifx.gmail.GmailMessageSummary
import com.samedtevin.ifx.gmail.runContext
import com.samedtevin.ifx.home.ui.SparkEditableParam
import com.samedtevin.ifx.home.ui.SparkParamType
import com.samedtevin.ifx.home.ui.defaultPreferenceSparks
import com.samedtevin.ifx.home.ui.draftSparkFromPrompt
import com.samedtevin.ifx.home.ui.localizeRunText
import com.samedtevin.ifx.home.ui.looksLikeGibberish
import com.samedtevin.ifx.home.ui.validateParamValue
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class EmailSparkTest {
    private class Recorder : IfxActionDispatcher {
        val events = mutableListOf<Long>()
        val keys = mutableListOf<String?>()
        var notes = 0
        var note = ""
        val notifications = mutableListOf<String>()

        override suspend fun sendNotification(sparkId: String, sparkTitle: String, title: String, message: String): ActionDispatchResult {
            notifications.add(message)
            return ActionDispatchResult(true, "Sent")
        }

        override suspend fun addCalendarEvent(
            title: String, description: String, startMillis: Long, durationMinutes: Int, reminderMinutes: Int, sourceKey: String?
        ): ActionDispatchResult {
            events.add(startMillis)
            keys.add(sourceKey)
            return ActionDispatchResult(true, "Added")
        }

        override suspend fun saveNotebookNote(
            sparkId: String, sparkTitle: String, title: String, content: String, tags: List<String>, sourceKey: String?
        ): ActionDispatchResult {
            notes++
            note = "$title\n$content"
            keys.add(sourceKey)
            return ActionDispatchResult(true, "Saved")
        }
    }

    private fun at(day: Int, hour: Int, month: Int = Calendar.DECEMBER) = Calendar.getInstance().apply {
        clear()
        set(2026, month, day, hour, 0)
    }.timeInMillis

    private val spark = defaultPreferenceSparks().first { it.id == "deadline_email" }
    private val now = at(27, 14)
    private val greeting = GmailMessageSummary("m1", "Happy holidays", "Shop <a@example.com>", "", "", "No deadline here. See you at 5 pm.")

    private fun run(context: SparkExecutionContext, recorder: Recorder, on: com.samedtevin.ifx.home.ui.SparkRoutineItem = spark) = runBlocking {
        IfxWorkflowEngine.execute(on, RunExecutionMode.MANUAL, context.copy(referenceTimeMillis = now), recorder)
    }

    private fun read(start: Long?) = ExtractedEmailSchedule("Rapor", start, "Özet")

    @Test
    fun emailWithoutDate_isOnlyANote() {
        val recorder = Recorder()
        val outcome = run(greeting.runContext(read(null), AppLanguage.TURKISH), recorder)
        assertTrue(recorder.events.isEmpty())
        assertEquals(1, recorder.notes)
        assertEquals(RunExecutionStatus.PASSED, outcome.status)
        assertEquals("Bu mailde tarih bulunamadı, takvime eklenmedi.", localizeRunText(outcome.summary, AppLanguage.TURKISH))
        assertTrue(outcome.stepTrace.toString(), outcome.stepTrace.any { localizeRunText(it, AppLanguage.TURKISH) == "2. [Atlandı] Bu mailde tarih bulunamadı, takvime eklenmedi." })
    }

    @Test
    fun emailWithDate_isAdded_unlessThatDayIsOver() {
        val recorder = Recorder()
        run(greeting.runContext(read(at(30, 17)), AppLanguage.TURKISH), recorder)
        run(greeting.runContext(read(at(27, 9)), AppLanguage.TURKISH), recorder)
        val over = run(greeting.runContext(read(at(14, 10)), AppLanguage.TURKISH), recorder)
        assertEquals(listOf(at(30, 17), at(27, 9)), recorder.events)
        assertEquals("Bu maildeki tarih geçmiş, takvime eklenmedi.", localizeRunText(over.summary, AppLanguage.TURKISH))
    }

    @Test
    fun emailThatTheAiCouldNotRead_isNotGuessed() {
        val recorder = Recorder()
        listOf("Please hand it in by January 5th", "Bugün 17:00 değil, yarın", "The deadline is 30 December 2026 at 17:00").forEach { text ->
            val outcome = run(greeting.copy(fullBody = text).runContext(null, AppLanguage.TURKISH), recorder)
            assertEquals("Yapay zekâ bu maili okuyamadı, takvime eklenmedi. Birazdan tekrar dene.", localizeRunText(outcome.summary, AppLanguage.TURKISH))
        }
        assertTrue(recorder.events.isEmpty())
    }

    @Test
    fun timeThatTheUserHasChosen_counts() {
        val recorder = Recorder()
        val timed = spark.copy(params = spark.params + SparkEditableParam(key = "time", label = "Time", value = "06:00 PM", type = SparkParamType.TIME))
        run(greeting.runContext(read(null), AppLanguage.TURKISH), recorder, timed)
        assertEquals(listOf(at(27, 18)), recorder.events)
    }

    @Test
    fun sameEmail_hasTheSameKeys_andAnotherOneHasOthers() {
        val first = Recorder().also { run(greeting.runContext(read(at(30, 17)), AppLanguage.TURKISH), it) }
        val again = Recorder().also { run(greeting.runContext(read(at(30, 18)), AppLanguage.ENGLISH), it) }
        val other = Recorder().also { run(greeting.copy(id = "m2").runContext(read(at(30, 17)), AppLanguage.TURKISH), it) }
        assertEquals(2, first.keys.filterNotNull().distinct().size)
        assertEquals(first.keys, again.keys)
        assertTrue(first.keys.none { it in other.keys })
    }

    @Test
    fun noEmail_doesNothing() {
        val recorder = Recorder()
        val outcome = run(SparkExecutionContext(sampleIncomingText = "", enforceStrictTriggerMatch = true), recorder)
        assertEquals(RunExecutionStatus.SKIPPED, outcome.status)
        assertTrue(recorder.events.isEmpty() && recorder.notes == 0)
        assertEquals("\"deadline\" ile eşleşen e-posta yok", localizeRunText(outcome.summary, AppLanguage.TURKISH))
    }

    @Test
    fun keywordDeepInTheEmail_isTrusted() {
        val recorder = Recorder()
        run(greeting.copy(fullBody = "x ".repeat(900) + "deadline").runContext(read(at(30, 17)), AppLanguage.TURKISH), recorder)
        assertEquals(1, recorder.events.size)
    }

    @Test
    fun note_isTheEmailItself_notWhatTheAiMadeOfIt() {
        val recorder = Recorder()
        val email = GmailMessageSummary("m3", "Proje deadline 30 Aralık 17:00", "Ali <a@example.com>", "", "", "Projenin son teslimi 30 Aralık saat 17:00.\n\nSelamlar")
        val answer = ExtractedEmailSchedule("Proje Teslimi", at(30, 17), "Çalışmanın bu saate kadar tamamlanması gerekmektedir.")
        run(email.runContext(answer, AppLanguage.TURKISH), recorder)
        assertEquals(
            "Proje deadline 30 Aralık 17:00\nProjenin son teslimi 30 Aralık saat 17:00.\n\nSelamlar\n\nZaman: Çar, 30 Ara · 17:00\nGönderen: Ali",
            recorder.note
        )
        run(email.copy(fullBody = "").runContext(answer, AppLanguage.TURKISH), recorder)
        assertFalse(recorder.note, "gerekmektedir" in recorder.note)
    }

    @Test
    fun longEmail_hasASummaryOnTop_andIsStillComplete() {
        val recorder = Recorder()
        val text = (1..60).joinToString("\n") { "Satır $it burada duruyor." }
        run(greeting.copy(fullBody = text).runContext(ExtractedEmailSchedule("Rapor", null, "Kısaca\n\nbu."), AppLanguage.TURKISH), recorder)
        assertEquals("Happy holidays\nÖzet: Kısaca bu.\n\n$text\n\nGönderen: Shop", recorder.note)
        run(greeting.copy(fullBody = "x".repeat(9_000)).runContext(null, AppLanguage.TURKISH), recorder)
        assertTrue("x".repeat(4_000) + "…" in recorder.note)
    }

    @Test
    fun linesThatTheEmailProgramHasBroken_areWholeAgain() {
        val broken = "Merhaba,\nprojenin son teslimi 30 Aralık saat 17:00, raporu ve sunumu tek dosya olarak\nyüklemeyi unutmayın.\n\n- rapor\n- sunum"
        assertEquals(
            "Merhaba,\nprojenin son teslimi 30 Aralık saat 17:00, raporu ve sunumu tek dosya olarak yüklemeyi unutmayın.\n\n- rapor\n- sunum",
            IfxWorkflowEngine.unwrapLines(broken)
        )
    }

    @Test
    fun answerOfTheAi_isReadInEveryShape() {
        fun read(title: String, date: String) =
            GmailInboxService.parseAiScheduleJson("""{"eventTitle": $title, "isoDateTime": $date, "summary": "x"}""", "Subject")!!
        assertEquals("Subject", read("null", "null").eventTitle)
        assertEquals(null, read("null", "null").startMillis)
        assertEquals(at(30, 17), read("\"Rapor\"", "\"2026-12-30 17:00\"").startMillis)
        assertEquals(at(30, 17), read("\"Rapor\"", "\"2026-12-30T17:00:00\"").startMillis)
        assertEquals(at(30, 9), read("\"Rapor\"", "\"2026-12-30\"").startMillis)
    }

    @Test
    fun deadline_isFoundInEveryLanguageOfTheApp() {
        val emails = mapOf(
            AppLanguage.ENGLISH to "The report is due by Friday.",
            AppLanguage.TURKISH to "PROJENİN SON TESLİMİ 5 Ocak",
            AppLanguage.ARABIC to "والموعد النهائي هو ٣ يناير",
            AppLanguage.GERMAN to "Die Frist endet am 4. Januar.",
            AppLanguage.SPANISH to "La fecha límite es el 3 de enero.",
            AppLanguage.FRENCH to "La date limite est le 8 janvier.",
            AppLanguage.ITALIAN to "La scadenza è il 10 gennaio.",
            AppLanguage.PORTUGUESE to "O prazo termina em 6 de janeiro.",
            AppLanguage.RUSSIAN to "Крайний срок — 12 января.",
            AppLanguage.JAPANESE to "レポート締切は1月7日です。"
        )
        assertEquals(AppLanguage.entries.toSet(), emails.keys)
        emails.forEach { (language, text) -> assertTrue("$language", EmailKeywords.isIn(text, "Deadline")) }
        listOf("Kurzfristig verfügbar", "Projeye baktım, eline sağlık.", "Person günlüğü").forEach { assertFalse(it, EmailKeywords.isIn(it, "deadline")) }
        assertFalse(EmailKeywords.isIn("Son teslim yarın", "exam"))
        val query = EmailKeywords.query("deadline")
        assertTrue(query, query.startsWith("{deadline \"due date\"") && "\"son teslim\"" in query && query.endsWith("}"))
    }

    @Test
    fun anyWordOfTheUser_isSearchedForAsItIs() {
        assertEquals("in:inbox -category:promotions -category:social hi", GmailInboxService.searchQuery("hi"))
        assertEquals("in:inbox -category:promotions -category:social", GmailInboxService.searchQuery(""))
        listOf("Hi Ali", "oh, hi!", "(hi)").forEach { assertTrue(it, EmailKeywords.isIn(it, "hi")) }
        listOf("this is it", "history", "Hiç", "deadline").forEach { assertFalse(it, EmailKeywords.isIn(it, "hi")) }
        assertFalse(EmailKeywords.isIn("For example", "exam"))
        assertTrue(EmailKeywords.isIn("Faturanız hazır", "fatura"))
        assertTrue(EmailKeywords.isIn("anything", ""))
    }

    @Test
    fun sparkWithAnyWord_waitsForEmails_andSaysWhichOneCame() {
        fun made(icon: String, keyword: String) = GeminiSparkGenerator.parseGeminiJsonToSpark(
            """{"title": "Selam Uyarısı", "about": "x", "topic": "EMAIL", "triggerIcon": "$icon", "actionIcon": "BELL_ALERT",
                "triggerTitle": "Mailde hi geçince", "actions": ["Bildirim gönder"], "time": null, "keyword": $keyword}""",
            "mailde hi geçince bildirim gönder", now, AppLanguage.TURKISH
        )!!
        for (spark in listOf(made("GEMINI_AGENT", "\"hi\""), made("MAIL_DEADLINE", "\"hi\""), made("BELL_ALERT", "null"))) {
            assertEquals(SparkTriggerKind.EMAIL_KEYWORD, IfxWorkflowEngine.classifyTrigger(spark))
            assertFalse(IfxWorkflowEngine.usesCalendar(spark))
        }
        val recorder = Recorder()
        val email = GmailMessageSummary("m4", "Selam", "Ali <a@example.com>", "", "", "hi, nasılsın?")
        // It needs no date, and so it does not need AI either.
        val outcome = run(email.runContext(null, AppLanguage.TURKISH), recorder, made("MAIL_DEADLINE", "\"hi\""))
        assertEquals(RunExecutionStatus.PASSED, outcome.status)
        assertEquals(listOf("Bildirim gönder\nAli: Selam"), recorder.notifications)
        assertTrue(IfxWorkflowEngine.usesCalendar(this.spark))
        val offline = draftSparkFromPrompt("Send me a notification when an email says \"hi\"")
        assertEquals("hi", offline.params.single { it.type == SparkParamType.KEYWORD }.value)
    }

    @Test
    fun builder_takesAnyWordAsKeyword_andRealWordsAsTitle() {
        fun keyword(word: String) = SparkEditableParam(key = "keyword", label = "Keyword", value = word, type = SparkParamType.KEYWORD)
        listOf("hi", "sınıf", "ödül", "KVKK", "2026", "срок", "الموعد", "締め切り", "ödev teslimi").forEach {
            assertEquals(it, null, validateParamValue(keyword(it), AppLanguage.TURKISH))
            assertTrue(it, IfxWorkflowEngine.validateSpark(spark.copy(params = listOf(keyword(it)))).isEmpty())
        }
        assertTrue(validateParamValue(keyword("h"), AppLanguage.TURKISH) != null)
        listOf("Sınıf", "Ödül", "Срок", "締め切り", "Masada Adam").forEach { assertFalse(it, looksLikeGibberish(it)) }
        listOf("asdf", "bcdfg", "aaaaa", "qwerty").forEach { assertTrue(it, looksLikeGibberish(it)) }
    }

    @Test
    fun onlyTheInboxIsSearched() {
        val query = GmailInboxService.searchQuery("exam")
        assertEquals("in:inbox -category:promotions -category:social exam", query)
        assertEquals("in:inbox -category:promotions -category:social newer_than:7d exam", GmailInboxService.searchQuery("exam", onlyRecent = true))
        assertTrue(GmailInboxService.isPromotion("""{"id":"1","labelIds":["INBOX","CATEGORY_PROMOTIONS"]}"""))
        assertFalse(GmailInboxService.isPromotion("""{"id":"1","labelIds":["INBOX","CATEGORY_UPDATES","SENT"]}"""))
        assertTrue(GmailInboxService.isNewerThan("""{"id":"1","internalDate":"1000"}""", 999))
        assertFalse(GmailInboxService.isNewerThan("""{"id":"1","internalDate":"1000"}""", 1000))
        assertFalse(GmailInboxService.isNewerThan("", 0))
    }

    @Test
    fun invisiblePadding_isRemoved_butWordsStay() {
        val padding = "\u200C \u034F \u00AD ".repeat(40)
        assertEquals("Happy holidays 💫\n\nHi there", GmailInboxService.withoutInvisibleText("Happy  holidays 💫 $padding\n\n\n\n&#8204; Hi\u00A0there"))
        assertEquals("می\u200Cخواهم", GmailInboxService.withoutInvisibleText("می\u200Cخواهم"))
    }
}
