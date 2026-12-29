package com.samedtevin.ifx

import com.samedtevin.ifx.engine.IfxWorkflowEngine
import com.samedtevin.ifx.engine.YearInText
import com.samedtevin.ifx.gmail.ExtractedEmailSchedule
import com.samedtevin.ifx.gmail.GmailInboxService
import com.samedtevin.ifx.gmail.GmailInboxService.withYearOf
import com.samedtevin.ifx.gmail.GmailMessageSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class YearInTextTest {
    private fun at(year: Int, month: Int, day: Int, hour: Int = 14) = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, day, hour, 0)
    }.timeInMillis

    private val sent = at(2026, 12, 29, 3)

    @Test
    fun dateWithoutAYear_isTheNextOne() {
        listOf(
            "Deadline: project presentation January 8 at 14:00", "Son teslim 8 Ocak saat 14:00", "Frist: 8. Januar, 14:00 Uhr",
            "الموعد النهائي ٨ يناير", "締切は1月8日です", "Deadline: January 8\n\nOn Mon, Dec 28, 2026 at 5:00 PM Ali wrote:", "Due January 8 © 2026 Shop"
        ).forEach { assertEquals(it, at(2027, 1, 8), YearInText.corrected(at(2026, 1, 8), it, sent)) }
        // The right answer stays as it is, and so does a date that has just passed.
        assertEquals(at(2027, 1, 8), YearInText.corrected(at(2027, 1, 8), "January 8", sent))
        assertEquals(at(2026, 12, 30), YearInText.corrected(at(2026, 12, 30), "30 Aralık", sent))
        assertEquals(at(2026, 12, 20), YearInText.corrected(at(2026, 12, 20), "The deadline was December 20", sent))
        assertEquals(at(2027, 1, 8), YearInText.corrected(at(2024, 1, 8), "January 8", sent))
    }

    @Test
    fun yearThatIsWritten_counts() {
        listOf(
            "January 8, 2026", "8 Ocak 2026", "8th of January 2026", "08.01.2026", "01/08/2026", "2026-01-08", "8.1.26", "8-10 January 2026",
            "2026年1月8日", "٨ يناير ٢٠٢٦"
        ).forEach {
            assertTrue(it, YearInText.isWritten(at(2026, 1, 8), "Deadline: $it at 14:00"))
            assertEquals(it, at(2026, 1, 8), YearInText.corrected(at(2026, 1, 8), "Deadline: $it at 14:00", sent))
        }
        listOf("January 18, 2026", "January 8 at 14:00", "28 Dec 2026", "Room 2026, January 8").forEach {
            assertFalse(it, YearInText.isWritten(at(2026, 1, 8), it))
        }
    }

    @Test
    fun emailOfLongAgo_isReadAsOfItsOwnDay() {
        val september = GmailMessageSummary("m1", "Deadline", "a@example.com", "", "", "Deadline: September 20", at(2026, 9, 14))
        fun start(email: GmailMessageSummary, millis: Long) = with(ExtractedEmailSchedule("x", millis, null)) { withYearOf(email, sent) }.startMillis
        assertEquals(at(2026, 9, 20), start(september, at(2026, 9, 20)))
        assertEquals(at(2027, 1, 8), start(september.copy(fullBody = "Deadline: January 8", sentMillis = null), at(2026, 1, 8)))
        assertEquals(1798502400000, GmailInboxService.parseMessageMetadataJson("""{"id":"m1","internalDate":"1798502400000"}""")!!.sentMillis)
    }

    @Test
    fun textWithoutAModel_isReadTheSameWay() {
        assertEquals(at(2027, 1, 8), IfxWorkflowEngine.extractDateTimeFromText("Deadline January 8 at 14:00", sent))
        assertEquals(at(2026, 1, 8), IfxWorkflowEngine.extractDateTimeFromText("Deadline January 8, 2026 at 14:00", sent))
        assertEquals(at(2026, 12, 30), IfxWorkflowEngine.extractDateTimeFromText("30 Aralık 14:00", sent))
    }
}
