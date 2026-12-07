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
}
