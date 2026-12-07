package com.samedtevin.ifx

import com.samedtevin.ifx.ai.GeminiSparkGenerator
import com.samedtevin.ifx.home.ui.SparkIconKind
import com.samedtevin.ifx.home.ui.SparkParamType
import com.samedtevin.ifx.home.ui.SparkTopic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GeminiSparkGeneratorTest {

    @Test
    fun parseGeminiJsonToSpark_parsesValidStructuredJson() {
        val raw = """
            {
              "title": "Morning Stretch",
              "about": "Reminds you to stretch every weekday morning and logs a note.",
              "topic": "ROUTINE",
              "triggerIcon": "CLOCK_TRIGGER",
              "actionIcon": "HABIT_ROUTINE",
              "triggerTitle": "Every weekday at 07:30 AM",
              "actions": [
                "Send stretch reminder notification",
                "Save daily log to Notebook"
              ],
              "time": "07:30 AM",
              "keyword": null,
              "destination": "Personal"
            }
        """.trimIndent()

        val spark = GeminiSparkGenerator.parseGeminiJsonToSpark(raw, "stretch at 7:30", nowMillis = 12345L)
        assertNotNull(spark)
        spark!!
        assertEquals("ai_12345", spark.id)
        assertEquals("Morning Stretch", spark.title)
        assertEquals(SparkTopic.ROUTINE, spark.topic)
        assertEquals(SparkIconKind.CLOCK_TRIGGER, spark.primaryIcon)
        assertEquals(SparkIconKind.HABIT_ROUTINE, spark.actionIcon)
        assertEquals("Every weekday at 07:30 AM", spark.triggerTitle)
        assertEquals(2, spark.actions.size)
        assertFalse(spark.isOfficial)
        assertEquals(2, spark.params.size)
        assertEquals(SparkParamType.TIME, spark.params[0].type)
        assertEquals("07:30 AM", spark.params[0].value)
        assertEquals(SparkParamType.DESTINATION, spark.params[1].type)
        assertEquals("Personal", spark.params[1].value)
    }

    @Test
    fun parseGeminiJsonToSpark_stripsMarkdownFencesAndHandlesUnknownEnums() {
        val fenced = """
            ```json
            {
              "title": "Exam Alert",
              "about": "Watches inbox for exam dates.",
              "topic": "UNKNOWN_TOPIC",
              "triggerIcon": "MAIL_DEADLINE",
              "actionIcon": "BAD_ICON",
              "triggerTitle": "Email arrives containing exam",
              "actions": ["Add event to Calendar"],
              "time": "null",
              "keyword": "exam",
              "destination": null
            }
            ```
        """.trimIndent()

        val spark = GeminiSparkGenerator.parseGeminiJsonToSpark(fenced, "exam alert", nowMillis = 99L)
        assertNotNull(spark)
        spark!!
        assertEquals(SparkTopic.CUSTOM, spark.topic)
        assertEquals(SparkIconKind.MAIL_DEADLINE, spark.primaryIcon)
        assertEquals(SparkIconKind.BELL_ALERT, spark.actionIcon)
        assertEquals(1, spark.params.size)
        assertEquals(SparkParamType.KEYWORD, spark.params.first().type)
        assertEquals("exam", spark.params.first().value)
    }

    @Test
    fun parseGeminiJsonToSpark_returnsNullOnMalformedJson() {
        assertNull(GeminiSparkGenerator.parseGeminiJsonToSpark("not json at all", "test"))
        assertNull(GeminiSparkGenerator.parseGeminiJsonToSpark("""{"title":""}""", "test"))
    }
}
