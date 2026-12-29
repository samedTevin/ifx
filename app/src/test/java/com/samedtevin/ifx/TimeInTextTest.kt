package com.samedtevin.ifx

import com.samedtevin.ifx.engine.TimeInText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimeInTextTest {

    private fun timeOf(text: String, current: String = "02:10 AM") =
        TimeInText.written(text)?.let { TimeInText.clockTime(it, current) }

    @Test
    fun `the time written in a step is the time of the Spark`() {
        assertEquals("02:21 AM", timeOf("Every day at 02:21 am"))
        assertEquals("02:21 AM", timeOf("Every day at 02:21"))
        assertEquals("02:30 PM", timeOf("Her gün 14:30'da su iç"))
        assertEquals("09:05 PM", timeOf("Her akşam 21.05"))
        assertEquals("12:00 AM", timeOf("At 12:00 AM"))
        assertEquals("12:15 AM", timeOf("Her gece 00:15"))
        assertEquals("12:15 PM", timeOf("Her öğlen 12:15"))
    }

    @Test
    fun `a bare hour stays in the half of the day the Spark is in`() {
        assertEquals("08:45 PM", timeOf("Every evening at 8:45", current = "08:30 PM"))
        assertEquals("08:45 AM", timeOf("Every morning at 8:45", current = "08:30 AM"))
    }

    @Test
    fun `the description of a Spark follows its time but keeps other times`() {
        assertEquals("Her gün saat 02:58'da su iç", TimeInText.moved("Her gün saat 02:10'da su iç", "02:10 AM", "02:58 AM"))
        assertEquals("Every evening at 21:15", TimeInText.moved("Every evening at 8:30", "08:30 PM", "09:15 PM"))
        assertEquals("Before the 09:00 AM class", TimeInText.moved("Before the 09:00 AM class", "08:30 AM", "08:15 AM"))
    }

    @Test
    fun `half typed times, dates and other numbers are no time`() {
        assertNull(timeOf("Every day at 02:2"))
        assertNull(timeOf("Every day at 25:10"))
        assertNull(timeOf("Every day at 10:75"))
        assertNull(timeOf("On 12.10.2026"))
        assertNull(timeOf("Drink 2 glasses of water"))
    }

    @Test
    fun `a time from the clock goes into the text`() {
        assertEquals("Every day at 02:21 AM", TimeInText.withTime("Every day at 02:10 AM", "02:21 AM"))
        assertEquals("Her gün 14:45'te su iç", TimeInText.withTime("Her gün 14:30'te su iç", "02:45 PM"))
        assertEquals("Every morning", TimeInText.withTime("Every morning", "02:45 PM"))
    }
}
