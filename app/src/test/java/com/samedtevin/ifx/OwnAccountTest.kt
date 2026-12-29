package com.samedtevin.ifx

import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.local.IfxLocalRepository
import com.samedtevin.ifx.engine.IfxWorkflowEngine
import com.samedtevin.ifx.engine.SparkActionKind
import com.samedtevin.ifx.engine.SparkExecutionContext
import com.samedtevin.ifx.engine.SparkStepTag
import com.samedtevin.ifx.home.ui.IfxText
import com.samedtevin.ifx.home.ui.SparkIconKind
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import com.samedtevin.ifx.home.ui.defaultPreferenceSparks
import com.samedtevin.ifx.home.ui.localizedActions
import com.samedtevin.ifx.welcome.SavedAccountInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OwnAccountTest {
    private val email = "ada.byron57@example.com"

    @Test
    fun startOfTheEmail_isNotAName() {
        assertNull(SavedAccountInfo.realName("Ada.byron57", email))
        assertNull(SavedAccountInfo.realName(" ", email))
        assertNull(SavedAccountInfo.realName(null, email))
        assertEquals("Ada Lovelace", SavedAccountInfo.realName("Ada Lovelace", email))
        assertEquals("Ada Byron", SavedAccountInfo.nameFromEmail(email))
        assertEquals("User", SavedAccountInfo.nameFromEmail("57@example.com"))
    }

    @Test
    fun rememberedStartOfTheEmail_doesNotReplaceTheRealName() {
        val google = SavedAccountInfo("Ada Lovelace", email, photoUri = "google")
        assertEquals("Ada Lovelace", google.withProfileOf(SavedAccountInfo("Ada.byron57", email)).fullName)
        val chosen = google.withProfileOf(SavedAccountInfo("Countess", email, photoUri = "own"))
        assertEquals("Countess" to "own", chosen.fullName to chosen.photoUri)
        assertEquals("CO", chosen.initials)
    }

    @Test
    fun everyAccountHasItsOwnFile_andTheFirstKeepsWhatWasThere() {
        val known = mutableMapOf<String, String>()
        fun open(owner: String) = IfxLocalRepository.fileNameFor(owner, known).also { known[owner] = it }
        assertEquals("ifx_local.db", open("user_a"))
        val second = open("user_b")
        val guest = open("guest")
        assertEquals(3, setOf("ifx_local.db", second, guest).size)
        assertEquals("ifx_local.db", open("user_a"))
        assertEquals(second, open("user_b"))
    }

    private fun notification(spark: SparkRoutineItem, context: SparkExecutionContext) =
        IfxWorkflowEngine.parseActions(spark, context).first().body

    private fun own(action: String) = SparkRoutineItem(
        id = "own", title = "Water", subtitle = "", isOfficial = false, triggerTitle = "Clock hits 08:00 AM", actions = listOf(action),
        actionIcon = SparkIconKind.BELL_ALERT
    )

    @Test
    fun reminders_sayWhatTheUserWantsToRead() {
        val turkish = SparkExecutionContext(language = AppLanguage.TURKISH)
        assertEquals("Drink a glass of water", notification(own("Send a notification to drink a glass of water"), turkish))
        assertEquals("Drink water now", notification(own("Send reminder: \"Drink water now\""), turkish))
        assertEquals("Su iç ve yürü", notification(own("Bildirim gönder: Su iç ve yürü"), turkish))
        // The title says it already
        assertEquals("Vakti geldi.", notification(own("Remind me to water"), turkish))
        assertEquals("Vakti geldi.", notification(own("Send a notification"), turkish))
        assertEquals("Vakti geldi.", notification(own("Send me a notification when it is eight"), turkish))
        // Words that only start alike stay as they are
        assertEquals("Send the report to Ada", IfxWorkflowEngine.reminderIn("Send the report to Ada"))
        defaultPreferenceSparks().filter { it.id in setOf("morning_briefing", "routine_reminder", "focus_session", "night_winddown") }.forEach { spark ->
            AppLanguage.entries.forEach { language ->
                val text = notification(spark, SparkExecutionContext(language = language))
                assertNotEquals(spark.id, "", text)
                listOf("Send", "Clock", "Start", "Remind:").forEach { assertEquals("${spark.id} $language: $text", false, it in text) }
            }
        }
    }

    @Test
    fun orders_areNotShownInAnyLanguage() {
        listOf(
            "Send a smart notification", "Akıllı bildirim gönder", "Eine Benachrichtigung senden", "Enviar una notificación", "Envoyer une notification",
            "Invia una notifica", "Enviar uma notificação", "Отправить уведомление", "إرسال إشعار", "通知を送信する"
        ).forEach { assertEquals("", IfxWorkflowEngine.reminderIn(it)) }
        assertEquals("Su iç", IfxWorkflowEngine.reminderIn("Su iç"))
    }

    @Test
    fun steps_doWhatTheirTagSays_inAnyLanguage() {
        fun kinds(icon: SparkIconKind, vararg steps: String) = IfxWorkflowEngine.parseActions(
            own("x").copy(actionIcon = icon, actions = steps.flatMap { SparkStepTag.tagged(it) })
        ).map { it.kind }
        val all = listOf(SparkActionKind.SEND_NOTIFICATION, SparkActionKind.SAVE_NOTEBOOK_ENTRY, SparkActionKind.ADD_CALENDAR_EVENT)
        // The icon of the Spark is of one of its steps only
        SparkIconKind.entries.forEach { icon ->
            assertEquals(all, kinds(icon, "[Notification] Su iç, takvim ve notebook", "[Notebook] Özeti kaydet", "[Calendar] Teslim günü"))
            assertEquals(all, kinds(icon, "Akıllı bildirim gönder", "Çevrimdışı Not Defteri'ne kaydet", "Takvime ekle"))
        }
        assertEquals(listOf("Su iç", "Özeti kaydet"), own("x").copy(actions = listOf("[Notification] Su iç", "[Notebook] Özeti kaydet")).localizedActions(AppLanguage.TURKISH))
    }

    @Test
    fun emailNotification_saysThatAnEmailCame() {
        val mail = SparkExecutionContext(
            language = AppLanguage.TURKISH,
            emailId = "m1",
            sampleIncomingText = "From: Ada Lovelace <ada@example.com>\nSubject: Proje teslimi\n\nMerhaba"
        )
        val bill = defaultPreferenceSparks().first { it.id == "bill_due_alert" }
        assertEquals("Ada Lovelace mail gönderdi: Proje teslimi", notification(bill, mail))
        val deadline = defaultPreferenceSparks().first { it.id == "deadline_email" }
        val (title, text) = IfxWorkflowEngine.doneNotification(deadline, mail, IfxText.DONE_CALENDAR_AND_NOTE.en)
        assertEquals("Yeni mail: Proje teslimi", title)
        assertEquals("Takvimine eklendi ve not olarak kaydedildi.", text)
    }
}
