package com.samedtevin.ifx

import com.samedtevin.ifx.gmail.GmailInboxService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GmailInboxServiceTest {

    @Test
    fun parseMessageMetadataJson_extractsSubjectSenderDateAndSnippet() {
        val sampleJson = """
            {
              "id": "msg_1042",
              "snippet": "Reminder: Software Engineering graduation report deadline is Friday at 5 PM.",
              "payload": {
                "headers": [
                  {"name": "Subject", "value": "Graduation Report Deadline"},
                  {"name": "From", "value": "Advisor <advisor@altinbas.edu.tr>"},
                  {"name": "Date", "value": "Mon, 7 Dec 2026 10:15:00 +0300"}
                ]
              }
            }
        """.trimIndent()

        val parsed = GmailInboxService.parseMessageMetadataJson(sampleJson)
        assertNotNull(parsed)
        assertEquals("msg_1042", parsed!!.id)
        assertEquals("Graduation Report Deadline", parsed.subject)
        assertEquals("Advisor <advisor@altinbas.edu.tr>", parsed.from)
        assertTrue(parsed.toIncomingTriggerText().contains("Graduation Report Deadline"))
        assertTrue(parsed.toIncomingTriggerText().contains("Friday at 5 PM"))
    }

    @Test
    fun extractDateTimeFromText_parsesTomorrowAndExplicitEmailDeadlines() {
        val baseCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 7, 23, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val tomorrow8am = com.samedtevin.ifx.engine.IfxWorkflowEngine.extractDateTimeFromText(
            "Subject: Project Deadline Tomorrow\nDate: Mon, 7 Dec 2026 23:06:45 +0300\n\nU must upload your project tomorrow at 8 am",
            baseCal.timeInMillis
        )
        assertNotNull(tomorrow8am)
        val c1 = java.util.Calendar.getInstance().apply { timeInMillis = tomorrow8am!! }
        assertEquals(8, c1.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(8, c1.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(0, c1.get(java.util.Calendar.MINUTE))

        val dec14At4am = com.samedtevin.ifx.engine.IfxWorkflowEngine.extractDateTimeFromText(
            "Subject: Project Deadline Tomorrow\n\nDear students, your project deadline is 14 december 2026 and 4:00 am.",
            baseCal.timeInMillis
        )
        assertNotNull(dec14At4am)
        val c2 = java.util.Calendar.getInstance().apply { timeInMillis = dec14At4am!! }
        assertEquals(2026, c2.get(java.util.Calendar.YEAR))
        assertEquals(java.util.Calendar.DECEMBER, c2.get(java.util.Calendar.MONTH))
        assertEquals(14, c2.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(4, c2.get(java.util.Calendar.HOUR_OF_DAY))
    }

    @Test
    fun parseMessageMetadataJson_decodesFullMimeBodyAndAiScheduleJson() {
        val rawBody = "Dear students, please upload your final report by next Friday at 15:30."
        val encoded = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(rawBody.toByteArray(Charsets.UTF_8))
        val fullJson = """
            {
              "id": "msg_full_1",
              "snippet": "Dear students...",
              "payload": {
                "headers": [
                  {"name": "Subject", "value": "Final Report Submission"},
                  {"name": "From", "value": "Prof <prof@altinbas.edu.tr>"}
                ],
                "parts": [
                  {
                    "mimeType": "text/plain",
                    "body": {"data": "$encoded"}
                  }
                ]
              }
            }
        """.trimIndent()
        val parsed = GmailInboxService.parseMessageMetadataJson(fullJson)
        assertNotNull(parsed)
        assertEquals(rawBody, parsed!!.fullBody)

        val aiJson = """{"eventTitle": "Upload Final Report", "isoDateTime": "2026-12-18 15:30", "summary": "Upload final report by Friday 15:30."}"""
        val schedule = GmailInboxService.parseAiScheduleJson(aiJson, "Fallback")
        assertNotNull(schedule)
        assertEquals("Upload Final Report", schedule!!.eventTitle)
        assertNotNull(schedule.startMillis)
    }

    @Test
    fun decodeBase64Url_handlesUtf8UrlSafeUnpaddedAndMalformedSafely() {
        val turkishMsg = "Ödev son teslim: 14 Aralık 2026 — Şevval & Ömer ✓"
        val encodedUrlSafe = java.util.Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(turkishMsg.toByteArray(Charsets.UTF_8))
        assertEquals(turkishMsg, GmailInboxService.decodeBase64Url(encodedUrlSafe))

        val encodedStandardPadded = java.util.Base64.getEncoder()
            .encodeToString(turkishMsg.toByteArray(Charsets.UTF_8))
        assertEquals(turkishMsg, GmailInboxService.decodeBase64Url(encodedStandardPadded))

        assertEquals("", GmailInboxService.decodeBase64Url(""))
        assertEquals("", GmailInboxService.decodeBase64Url("@@@invalid@@@"))
    }

    @Test
    fun extractDateTimeFromText_handlesMonthFirstFormatAnd31stRolloverSafely() {
        // Reference date on the 31st of a 31-day month (Oct 31) to catch Calendar.MONTH rollover bugs
        val oct31Cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.OCTOBER, 31, 10, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }

        val feb14 = com.samedtevin.ifx.engine.IfxWorkflowEngine.extractDateTimeFromText(
            "Subject: Exam\n\nFinal exam is on 14 February 2027 at 9:30 am.",
            oct31Cal.timeInMillis
        )
        assertNotNull(feb14)
        val cFeb = java.util.Calendar.getInstance().apply { timeInMillis = feb14!! }
        assertEquals(2027, cFeb.get(java.util.Calendar.YEAR))
        assertEquals(java.util.Calendar.FEBRUARY, cFeb.get(java.util.Calendar.MONTH))
        assertEquals(14, cFeb.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(9, cFeb.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(30, cFeb.get(java.util.Calendar.MINUTE))

        val monthFirst = com.samedtevin.ifx.engine.IfxWorkflowEngine.extractDateTimeFromText(
            "Subject: Defense\n\nPlease submit slides by December 14, 2026 at 5:15 pm.",
            oct31Cal.timeInMillis
        )
        assertNotNull(monthFirst)
        val cDec = java.util.Calendar.getInstance().apply { timeInMillis = monthFirst!! }
        assertEquals(2026, cDec.get(java.util.Calendar.YEAR))
        assertEquals(java.util.Calendar.DECEMBER, cDec.get(java.util.Calendar.MONTH))
        assertEquals(14, cDec.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(17, cDec.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(15, cDec.get(java.util.Calendar.MINUTE))
    }
}
