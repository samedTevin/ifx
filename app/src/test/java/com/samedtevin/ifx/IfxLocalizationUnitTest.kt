package com.samedtevin.ifx

import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.engine.IfxWorkflowEngine
import com.samedtevin.ifx.engine.SparkExecutionContext
import com.samedtevin.ifx.data.local.RunExecutionMode
import com.samedtevin.ifx.home.ui.IfxText
import com.samedtevin.ifx.home.ui.SparkCategory
import com.samedtevin.ifx.home.ui.SparkEditableParam
import com.samedtevin.ifx.home.ui.SparkParamType
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import com.samedtevin.ifx.home.ui.builderStringsForLanguage
import com.samedtevin.ifx.home.ui.canonicalizeNotebookTag
import com.samedtevin.ifx.home.ui.connectedAppsStringsFor
import com.samedtevin.ifx.home.ui.formatRelativeTimeLocalized
import com.samedtevin.ifx.home.ui.localizeNotebookTag
import com.samedtevin.ifx.home.ui.localizeBuilderOption
import com.samedtevin.ifx.home.ui.localizeRunText
import com.samedtevin.ifx.home.ui.localizeSchedule
import com.samedtevin.ifx.home.ui.localizeStepHint
import com.samedtevin.ifx.home.ui.localizedAbout
import com.samedtevin.ifx.home.ui.localizedActions
import com.samedtevin.ifx.home.ui.localizedLabel
import com.samedtevin.ifx.home.ui.localizedRecommendation
import com.samedtevin.ifx.home.ui.localizedTitle
import com.samedtevin.ifx.home.ui.localizedTriggerText
import com.samedtevin.ifx.home.ui.stringsForLanguage
import com.samedtevin.ifx.home.ui.swipeStringsFor
import com.samedtevin.ifx.home.ui.validateNotebookTagsInput
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IfxLocalizationUnitTest {

    @Test
    fun appLanguage_resolvesAllTenSupportedLanguagesAndDefaultsToEnglish() {
        assertEquals(10, AppLanguage.entries.size)
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromCode("ar"))
        assertEquals(AppLanguage.TURKISH, AppLanguage.fromCode("TR"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("unknown"))

        AppLanguage.entries.forEach { lang ->
            assertEquals(lang, AppLanguage.fromCode(lang.code))
            assertEquals(2, lang.shortBadge.length)
            assertTrue(lang.nativeName.isNotBlank())
        }
    }

    @Test
    fun stringsForLanguage_populatesHomeNotebookProfileAndAuthAcrossAllLanguages() {
        val english = stringsForLanguage(AppLanguage.ENGLISH)

        AppLanguage.entries.forEach { lang ->
            val s = stringsForLanguage(lang)
            assertTrue(s.addNoteShort.isNotBlank())
            assertTrue(s.offlineBadge.isNotBlank())
            assertTrue(s.nbFilterAutoSaved.isNotBlank())
            assertTrue(s.nbFilterManual.isNotBlank())
            assertTrue(s.nbFilterPinned.isNotBlank())
            assertTrue(s.manualBadge.isNotBlank())
            assertTrue(s.autoBadge.isNotBlank())
            assertTrue(s.pinAction.isNotBlank())
            assertTrue(s.pinnedState.isNotBlank())
            assertTrue(s.logoutConfirmTitle.isNotBlank())
            assertTrue(s.deleteConfirmTitle.isNotBlank())
            assertTrue(s.welcomeToIfx.isNotBlank())
            assertTrue(s.loginWelcomeBack.isNotBlank())
            assertTrue(s.createYourAccountTitle.isNotBlank())

            SparkCategory.entries.forEach { category ->
                assertTrue(category.localizedLabel(s).isNotBlank())
                assertTrue(category.localizedRecommendation(s).isNotBlank())
            }
            assertEquals(SparkCategory.ALL, SparkCategory.entries.first())

            if (lang != AppLanguage.ENGLISH) {
                assertNotEquals(
                    "Expected ${lang.englishName} Recommended category to be translated",
                    english.catRecommended,
                    s.catRecommended
                )
                assertNotEquals(
                    "Expected ${lang.englishName} Auto-saved filter to be translated",
                    english.nbFilterAutoSaved,
                    s.nbFilterAutoSaved
                )
                assertNotEquals(
                    "Expected ${lang.englishName} Yesterday label to be translated",
                    english.yesterday,
                    s.yesterday
                )
            }
        }
    }

    @Test
    fun formatRelativeTimeLocalized_formatsHoursAndYesterdayPerLanguage() {
        val now = 1_700_000_000_000L
        val sevenHoursAgo = now - 7 * 3_600_000L
        val oneDayAgo = now - 24 * 3_600_000L

        val en = stringsForLanguage(AppLanguage.ENGLISH)
        val tr = stringsForLanguage(AppLanguage.TURKISH)
        val ar = stringsForLanguage(AppLanguage.ARABIC)

        assertEquals("7h ago", formatRelativeTimeLocalized(sevenHoursAgo, AppLanguage.ENGLISH, en, now))
        assertEquals("7 sa önce", formatRelativeTimeLocalized(sevenHoursAgo, AppLanguage.TURKISH, tr, now))
        assertEquals("منذ 7 س", formatRelativeTimeLocalized(sevenHoursAgo, AppLanguage.ARABIC, ar, now))

        assertEquals(en.yesterday, formatRelativeTimeLocalized(oneDayAgo, AppLanguage.ENGLISH, en, now))
        assertEquals(tr.yesterday, formatRelativeTimeLocalized(oneDayAgo, AppLanguage.TURKISH, tr, now))
        assertEquals(ar.yesterday, formatRelativeTimeLocalized(oneDayAgo, AppLanguage.ARABIC, ar, now))
    }

    @Test
    fun officialSparksAndBuilderStrings_localizeAcrossAllLanguagesWithoutMutatingCustomSparks() {
        val officialDeadline = SparkRoutineItem(
            id = "deadline_email",
            title = "Deadline Email",
            subtitle = "deadline · 1 day before",
            isOfficial = true,
            about = "Watches your inbox for deadline emails.",
            triggerTemplate = "Email arrives containing \"{keyword}\"",
            actionTemplates = listOf("Add Calendar reminder ({lead_time})", "Save summary to Notebook"),
            params = listOf(
                SparkEditableParam("keyword", "Keyword", "deadline", SparkParamType.KEYWORD, true),
                SparkEditableParam("lead_time", "Reminder", "1 day before", SparkParamType.DURATION, false)
            )
        )
        val customUserSpark = SparkRoutineItem(
            id = "custom_123",
            title = "My Gym Flow",
            subtitle = "",
            isOfficial = false,
            about = "Custom user description"
        )

        AppLanguage.entries.forEach { lang ->
            val b = builderStringsForLanguage(lang)
            assertTrue(b.ifLabel.isNotBlank())
            assertTrue(b.thenDoLabel.isNotBlank())
            assertTrue(b.dryRun.isNotBlank())
            assertTrue(b.startBadge.isNotBlank())

            assertEquals("My Gym Flow", customUserSpark.localizedTitle(lang))
            assertEquals("Custom user description", customUserSpark.localizedAbout(lang))

            if (lang != AppLanguage.ENGLISH) {
                assertNotEquals("Deadline Email", officialDeadline.localizedTitle(lang))
                assertNotEquals(officialDeadline.about, officialDeadline.localizedAbout(lang))
                assertTrue(officialDeadline.localizedTriggerText(lang).contains("deadline"))
                assertEquals(2, officialDeadline.localizedActions(lang).size)
            }
        }
    }

    @Test
    fun notebookTags_localizeAndCanonicalizeAcrossAllTenLanguages() {
        val presets = listOf("Deadline", "Study", "Personal", "Review", "Work", "Idea", "Inbox")
        AppLanguage.entries.forEach { lang ->
            val s = stringsForLanguage(lang)
            assertFalse(
                "noteTagsLabel should not contain developer '(comma' hint in ${lang.englishName}",
                s.noteTagsLabel.contains("(")
            )
            val swipe = swipeStringsFor(lang)
            val connected = connectedAppsStringsFor(lang)
            assertTrue(swipe.undoButton.isNotBlank())
            assertTrue(connected.manageAccessBtn.isNotBlank())

            presets.forEach { canonical ->
                val localized = localizeNotebookTag(canonical, lang)
                assertTrue(localized.isNotBlank())
                assertEquals(canonical, canonicalizeNotebookTag(localized))
            }
            // Custom user tag stays verbatim
            assertEquals("GraduationProject", localizeNotebookTag("GraduationProject", lang))
        }

        assertEquals("Son Tarih", localizeNotebookTag("Deadline", AppLanguage.TURKISH))
        assertEquals("Gelen Kutusu", localizeNotebookTag("Inbox", AppLanguage.TURKISH))
        assertEquals("Favoriler", SparkCategory.FAVORITES.localizedLabel(stringsForLanguage(AppLanguage.TURKISH)))
    }

    @Test
    fun notebookTagValidation_flagsInvalidInputAndAcceptsValidLocalizedTags() {
        assertNull(validateNotebookTagsInput("", AppLanguage.TURKISH))
        assertNull(validateNotebookTagsInput("Çalışma, İş, Gelen Kutusu", AppLanguage.TURKISH))
        assertNull(validateNotebookTagsInput("دراسة، عمل", AppLanguage.ARABIC))
        assertNull(validateNotebookTagsInput("学習、仕事", AppLanguage.JAPANESE))

        assertNotNull(validateNotebookTagsInput("Work@@Study", AppLanguage.ENGLISH))
        assertNotNull(validateNotebookTagsInput("Çalışma,, İş", AppLanguage.TURKISH))
        assertNotNull(validateNotebookTagsInput("Çalışma,", AppLanguage.TURKISH))
        assertNotNull(validateNotebookTagsInput("Study Work Personal", AppLanguage.ENGLISH))
        assertNotNull(validateNotebookTagsInput("a, b, c, d, e, f, g, h, i", AppLanguage.ENGLISH))
    }

    @Test
    fun shortTexts_areTranslatedAndKeepTheirPlaceholders() {
        val placeholder = Regex("""\{\d\}""")
        // Names, and words that are the same in some languages.
        val sameInSome = 5
        IfxText.entries.forEach { text ->
            val expected = placeholder.findAll(text.en).map { it.value }.toSet()
            val shown = AppLanguage.entries.associateWith { text.of(it) }
            shown.forEach { (language, value) ->
                assertTrue("$text $language", value.isNotBlank())
                assertEquals("$text $language", expected, placeholder.findAll(value).map { it.value }.toSet())
            }
            val english = shown.filter { (language, value) -> language != AppLanguage.ENGLISH && value == text.en }.keys
            assertTrue("$text is still English in $english", english.size < sameInSome)
            listOf(AppLanguage.TURKISH, AppLanguage.ARABIC, AppLanguage.RUSSIAN, AppLanguage.JAPANESE).forEach {
                assertFalse("$text $it", it in english)
            }
        }
    }

    @Test
    fun runResults_areShownInTheLanguageOfTheApp() = runBlocking {
        val spark = SparkRoutineItem(
            id = "morning_briefing",
            title = "Morning Briefing",
            subtitle = "",
            isOfficial = true,
            triggerTitle = "Clock hits 08:00 AM",
            actions = listOf("Send daily briefing notification")
        )
        val run = IfxWorkflowEngine.execute(spark, RunExecutionMode.MANUAL)
        val dryRun = IfxWorkflowEngine.execute(spark, RunExecutionMode.DRY_RUN)
        (AppLanguage.entries - AppLanguage.ENGLISH).forEach { language ->
            assertNotEquals("$language", run.summary, localizeRunText(run.summary, language))
            assertNotEquals("$language", dryRun.summary, localizeRunText(dryRun.summary, language))
        }
        assertEquals("\"Sabah Özeti\" çalıştı: 1 eylem tamamlandı.", localizeRunText(run.summary, AppLanguage.TURKISH).replace("Sabah Brifingi", "Sabah Özeti"))
        assertEquals(
            "3. [Yapıldı] \"Gym\" bildirimi gönderildi",
            localizeRunText("3. [Executed] Sent Android notification \"Gym\"", AppLanguage.TURKISH)
        )
        assertEquals("My own words", localizeRunText("My own words", AppLanguage.GERMAN))
        assertEquals("Heute · 08:00 AM", localizeSchedule("Today · 08:00 AM", AppLanguage.GERMAN))
        assertEquals("20 sn sonra", localizeSchedule("in 20s", AppLanguage.TURKISH))
        assertEquals("Pazartesi · 08:00 AM", localizeSchedule("Mon · 08:00 AM", AppLanguage.TURKISH))
        assertEquals("Einmal wiederholen", localizeBuilderOption("Retry once", AppLanguage.GERMAN))
        assertEquals("Hemen", localizeStepHint("Gmail · Immediately", AppLanguage.TURKISH).substringAfter(" · "))
    }

    @Test
    fun notifications_areInTheLanguageOfTheApp() {
        val spark = SparkRoutineItem(
            id = "morning_briefing",
            title = "Morning Briefing",
            subtitle = "",
            isOfficial = true,
            triggerTitle = "Clock hits 08:00 AM",
            actions = listOf("Send daily briefing notification")
        )
        val english = IfxWorkflowEngine.parseActions(spark).single()
        val turkish = IfxWorkflowEngine.parseActions(spark, SparkExecutionContext(language = AppLanguage.TURKISH)).single()
        assertEquals(english.kind, turkish.kind)
        assertEquals("Morning Briefing", english.title)
        assertEquals(spark.localizedTitle(AppLanguage.TURKISH), turkish.title)
        assertFalse(turkish.body, "Send" in turkish.body || "Clock" in turkish.body)
    }
}
