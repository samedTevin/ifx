package com.samedtevin.ifx

import com.samedtevin.ifx.ai.GeminiSparkGenerator
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.engine.CalendarEvent
import com.samedtevin.ifx.engine.CalendarWatch
import com.samedtevin.ifx.engine.IfxSparkScheduler
import com.samedtevin.ifx.engine.IfxWorkflowEngine
import com.samedtevin.ifx.engine.SparkActionKind
import com.samedtevin.ifx.home.ui.SparkParamType
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import com.samedtevin.ifx.home.ui.defaultPreferenceSparks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CalendarWatchTest {
    /** Monday, December 28, 2026 */
    private fun at(hour: Int, minute: Int = 0, day: Int = 28) = Calendar.getInstance().apply {
        clear()
        set(2026, Calendar.DECEMBER, day, hour, minute)
    }.timeInMillis

    private val headsUp = defaultPreferenceSparks().first { it.id == "meeting_headsup" }
    private val project = CalendarEvent("Proje toplantısı", at(14), "samed@example.com", "Oda 3")
    private val exam = CalendarEvent("Sınav", at(10, day = 29), "Üniversite")

    private fun SparkRoutineItem.with(type: SparkParamType, value: String) =
        copy(params = params.map { if (it.type == type) it.copy(value = value) else it })

    private fun waiting(spark: SparkRoutineItem, now: Long, announced: Set<String> = emptySet()) =
        CalendarWatch.waitingFor(spark, listOf(exam, project), announced, now)

    private fun fromAi(fields: String) = GeminiSparkGenerator.parseGeminiJsonToSpark(
        """{"title":"Toplantı","triggerTitle":"Toplantıdan önce","triggerIcon":"CALENDAR_EVENT","actions":["Bildirim gönder"],$fields}""",
        "", at(9), AppLanguage.TURKISH
    )!!

    @Test
    fun runsBeforeTheNextEvent() {
        assertEquals(at(13, 45), CalendarWatch.nextRunMillis(headsUp, waiting(headsUp, at(9)), at(9)))
        val earlier = headsUp.with(SparkParamType.DURATION, "1 hour before")
        assertEquals(at(13), CalendarWatch.nextRunMillis(earlier, waiting(earlier, at(9)), at(9)))
        assertNull(CalendarWatch.nextRunMillis(headsUp, emptyList(), at(9)))
    }

    @Test
    fun announcesEachEventOnce() {
        assertTrue(CalendarWatch.due(headsUp, waiting(headsUp, at(9)), at(9)).isEmpty())
        assertEquals(listOf(project), CalendarWatch.due(headsUp, waiting(headsUp, at(13, 45)), at(13, 45)))
        val rest = waiting(headsUp, at(13, 45), setOf(project.key))
        assertTrue(CalendarWatch.due(headsUp, rest, at(13, 45)).isEmpty())
        assertEquals(at(9, 45, day = 29), CalendarWatch.nextRunMillis(headsUp, rest, at(13, 45)))
    }

    @Test
    fun eventAddedLate_isAnnouncedRightAway_butNotOnceItHasStarted() {
        assertEquals(at(13, 55) + 5_000L, CalendarWatch.nextRunMillis(headsUp, waiting(headsUp, at(13, 55)), at(13, 55)))
        assertEquals(listOf(exam), waiting(headsUp, at(14)))
    }

    @Test
    fun movedEvent_isAnnouncedAgain_andTheSameEventInTwoCalendarsOnce() {
        val moved = project.copy(startMillis = at(16))
        val events = listOf(moved, moved.copy(calendar = "Aile"))
        assertEquals(listOf(moved), CalendarWatch.waitingFor(headsUp, events, setOf(project.key), at(13, 50)))
    }

    @Test
    fun chosenCalendar_isUsedInAnyLanguage_andIgnoredIfThereIsNone() {
        assertEquals(listOf(exam), waiting(headsUp.with(SparkParamType.DESTINATION, "University"), at(9)))
        assertEquals(listOf(project, exam), waiting(headsUp.with(SparkParamType.DESTINATION, "Work"), at(9)))
        val shopping = listOf(project.copy(calendar = "Alışveriş"), exam.copy(calendar = "İş".lowercase()))
        assertEquals(1, CalendarWatch.waitingFor(headsUp.with(SparkParamType.DESTINATION, "Work"), shopping, emptySet(), at(9)).size)
    }

    @Test
    fun notificationAndNote_areAboutTheEvent() {
        val context = CalendarWatch.contextFor(project, AppLanguage.TURKISH, at(13, 45))
        val (notification, note) = IfxWorkflowEngine.parseActions(headsUp, context)
        assertEquals(SparkActionKind.SEND_NOTIFICATION, notification.kind)
        assertEquals("Toplantı Uyarısı", notification.title)
        assertEquals("Proje toplantısı · 15 dk sonra başlıyor (14:00)", notification.body)
        assertEquals("Proje toplantısı", note.title)
        assertTrue(note.body, note.body.contains("14:00") && note.body.contains("Oda 3"))
    }

    @Test
    fun onlySparksThatWaitForEvents_followTheCalendar() {
        assertEquals(listOf("meeting_headsup"), defaultPreferenceSparks().filter { CalendarWatch.follows(it) }.map { it.id })
        assertFalse(CalendarWatch.follows(fromAi(""""time":"09:00 AM"""")))
        assertFalse(CalendarWatch.follows(fromAi(""""minutesBefore":10""").copy(actions = listOf("Add to calendar"))))
    }

    @Test
    fun aiCanMakeOne() {
        val spark = fromAi(""""minutesBefore":10,"day":"Weekdays","time":null""")
        assertTrue(CalendarWatch.follows(spark))
        assertEquals(at(13, 50), CalendarWatch.nextRunMillis(spark, waiting(spark, at(9)), at(9)))
        val saturday = CalendarEvent("Kahvaltı", at(10, day = 26))
        assertTrue(CalendarWatch.waitingFor(spark, listOf(saturday), emptySet(), at(9, day = 25)).isEmpty())
        val tomorrow = fromAi(""""minutesBefore":10,"day":"Dec 29, 2026"""")
        assertEquals(listOf(exam), waiting(tomorrow, at(9)))
        assertFalse(IfxSparkScheduler.isOver(tomorrow, at(9)))
    }
}
