package com.samedtevin.ifx

import com.samedtevin.ifx.data.local.RunExecutionMode
import com.samedtevin.ifx.data.local.RunExecutionStatus
import com.samedtevin.ifx.engine.ActionDispatchResult
import com.samedtevin.ifx.engine.IfxActionDispatcher
import com.samedtevin.ifx.engine.IfxSparkScheduler
import com.samedtevin.ifx.engine.IfxWorkflowEngine
import com.samedtevin.ifx.engine.SparkExecutionContext
import com.samedtevin.ifx.home.ui.SparkEditableParam
import com.samedtevin.ifx.home.ui.SparkIconKind
import com.samedtevin.ifx.home.ui.SparkParamType
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import com.samedtevin.ifx.home.ui.SparkTopic
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class IfxWorkflowEngineAndSchedulerTest {

    private class RecordingDispatcher : IfxActionDispatcher {
        val notifications = mutableListOf<String>()
        val calendarEvents = mutableListOf<String>()
        val notebookNotes = mutableListOf<String>()

        override suspend fun sendNotification(
            sparkId: String,
            sparkTitle: String,
            title: String,
            message: String
        ): ActionDispatchResult {
            notifications.add("$title: $message")
            return ActionDispatchResult(true, "Sent $title")
        }

        override suspend fun addCalendarEvent(
            title: String,
            description: String,
            startMillis: Long,
            durationMinutes: Int,
            reminderMinutes: Int,
            sourceKey: String?
        ): ActionDispatchResult {
            calendarEvents.add(title)
            return ActionDispatchResult(true, "Added $title")
        }

        override suspend fun saveNotebookNote(
            sparkId: String,
            sparkTitle: String,
            title: String,
            content: String,
            tags: List<String>,
            sourceKey: String?
        ): ActionDispatchResult {
            notebookNotes.add(title)
            return ActionDispatchResult(true, "Saved $title")
        }
    }

    @Test
    fun sameMinuteGrace_schedulesInFiveSecondsInsteadOfTomorrow() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 30, 23, 32, 18)
            set(Calendar.MILLISECOND, 0)
        }
        val spark = SparkRoutineItem(
            id = "test_grace",
            title = "Routine Reminder",
            subtitle = "11:32 PM",
            params = listOf(
                SparkEditableParam("time", "Time", "11:32 PM", SparkParamType.TIME)
            )
        )

        val nextMillis = IfxSparkScheduler.computeNextTriggerMillis(
            spark = spark,
            nowMillis = cal.timeInMillis,
            allowSameMinuteGrace = true
        )

        assertNotNull(nextMillis)
        assertEquals(cal.timeInMillis + 5_000L, nextMillis)
    }

    @Test
    fun postFireReschedule_advancesToNextDayWithoutDoubleFiring() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 30, 23, 32, 5)
            set(Calendar.MILLISECOND, 0)
        }
        val spark = SparkRoutineItem(
            id = "test_next_day",
            title = "Routine Reminder",
            subtitle = "11:32 PM",
            params = listOf(
                SparkEditableParam("time", "Time", "11:32 PM", SparkParamType.TIME)
            )
        )

        val nextMillis = IfxSparkScheduler.computeNextTriggerMillis(
            spark = spark,
            nowMillis = cal.timeInMillis,
            allowSameMinuteGrace = false
        )

        assertNotNull(nextMillis)
        // Must be roughly 24 hours ahead (tomorrow at 23:32:00), never within the same minute!
        val diffHours = ((nextMillis!! - cal.timeInMillis) / 3_600_000L)
        assertTrue("Expected ~23-24h ahead, got ${diffHours}h", diffHours in 23L..24L)
    }

    @Test
    fun deadlineEmail_liveRunDispatchesBothCalendarAndNotebook() = runBlocking {
        val dispatcher = RecordingDispatcher()
        val spark = SparkRoutineItem(
            id = "deadline_email",
            title = "Deadline Email",
            subtitle = "deadline · 1 day before",
            topic = SparkTopic.EMAIL,
            primaryIcon = SparkIconKind.MAIL_DEADLINE,
            actionIcon = SparkIconKind.CALENDAR_EVENT,
            triggerTemplate = "Email arrives containing \"{keyword}\"",
            actionTemplates = listOf(
                "Add Calendar reminder ({lead_time})",
                "Save summary to Notebook"
            ),
            params = listOf(
                SparkEditableParam("keyword", "Keyword", "deadline", SparkParamType.KEYWORD, true),
                SparkEditableParam("lead_time", "Reminder", "1 day before", SparkParamType.DURATION, false)
            )
        )

        val outcome = IfxWorkflowEngine.execute(
            spark = spark,
            mode = RunExecutionMode.MANUAL,
            context = SparkExecutionContext(sampleIncomingText = "Project deadline is Dec 14"),
            dispatcher = dispatcher
        )

        assertEquals(RunExecutionStatus.PASSED, outcome.status)
        assertEquals(1, dispatcher.calendarEvents.size)
        assertEquals(1, dispatcher.notebookNotes.size)
        assertEquals(2, outcome.actionsExecutedCount)
    }

    @Test
    fun dryRun_hasZeroSideEffectsOnDispatcher() = runBlocking {
        val dispatcher = RecordingDispatcher()
        val spark = SparkRoutineItem(
            id = "morning_briefing",
            title = "Morning Briefing",
            subtitle = "08:00 AM",
            triggerTemplate = "Clock hits {time}",
            actionTemplates = listOf("Send daily briefing notification"),
            params = listOf(
                SparkEditableParam("time", "Time", "08:00 AM", SparkParamType.TIME, true)
            )
        )

        val outcome = IfxWorkflowEngine.execute(
            spark = spark,
            mode = RunExecutionMode.DRY_RUN,
            dispatcher = dispatcher
        )

        assertEquals(RunExecutionStatus.PASSED, outcome.status)
        assertEquals(0, dispatcher.notifications.size)
        assertEquals(1, outcome.actionsExecutedCount)
    }

    @Test
    fun customBuilderCalendarStep_withoutCalendarWord_stillInsertsCalendarEvent() = runBlocking {
        val dispatcher = RecordingDispatcher()
        val customSpark = SparkRoutineItem(
            id = "custom_cal_1",
            title = "Graduation Defense Prep",
            subtitle = "SWE497 rehearsal",
            isOfficial = false,
            actionIcon = SparkIconKind.CALENDAR_EVENT,
            actions = listOf("[Calendar] Rehearse slides with Dr. Eman")
        )

        val outcome = IfxWorkflowEngine.execute(
            spark = customSpark,
            mode = RunExecutionMode.MANUAL,
            dispatcher = dispatcher
        )

        assertEquals(RunExecutionStatus.PASSED, outcome.status)
        assertEquals(1, dispatcher.calendarEvents.size)
        assertEquals("Rehearse slides with Dr. Eman", dispatcher.calendarEvents.first())
    }
}
