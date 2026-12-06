package com.samedtevin.ifx

import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.home.ui.SparkCategory
import com.samedtevin.ifx.home.ui.SparkEditableParam
import com.samedtevin.ifx.home.ui.SparkParamType
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import com.samedtevin.ifx.home.ui.builderStringsForLanguage
import com.samedtevin.ifx.home.ui.formatRelativeTimeLocalized
import com.samedtevin.ifx.home.ui.localizedAbout
import com.samedtevin.ifx.home.ui.localizedActions
import com.samedtevin.ifx.home.ui.localizedLabel
import com.samedtevin.ifx.home.ui.localizedRecommendation
import com.samedtevin.ifx.home.ui.localizedTitle
import com.samedtevin.ifx.home.ui.localizedTriggerText
import com.samedtevin.ifx.home.ui.stringsForLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
}
