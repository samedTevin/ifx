package com.samedtevin.ifx

import com.samedtevin.ifx.ai.BuilderAiOutcome
import com.samedtevin.ifx.ai.GeminiSparkGenerator
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.local.RunExecutionMode
import com.samedtevin.ifx.data.local.RunExecutionStatus
import com.samedtevin.ifx.engine.IfxSparkScheduler
import com.samedtevin.ifx.engine.IfxWorkflowEngine
import com.samedtevin.ifx.engine.SparkExecutionContext
import com.samedtevin.ifx.home.ui.SparkIconKind
import com.samedtevin.ifx.home.ui.SparkParamType
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import com.samedtevin.ifx.home.ui.draftSparkFromPrompt
import com.samedtevin.ifx.home.ui.localizePresetParamValue
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class SparkTimingTest {
    /** Sunday, 27 December 2026. */
    private fun at(hour: Int, minute: Int, second: Int = 0, day: Int = 27) = Calendar.getInstance().apply {
        clear()
        set(2026, Calendar.DECEMBER, day, hour, minute, second)
    }.timeInMillis

    private fun json(timing: String, icon: String = "CLOCK_TRIGGER") =
        """{"title":"Su iç","triggerTitle":"1 dakika sonra","triggerIcon":"$icon","actions":["Bildirim gönder"],$timing}"""

    private fun spark(timing: String, now: Long, icon: String = "CLOCK_TRIGGER") =
        GeminiSparkGenerator.parseGeminiJsonToSpark(json(timing, icon), "x", now, AppLanguage.TURKISH)!!

    private fun SparkRoutineItem.value(type: SparkParamType) = params.firstOrNull { it.type == type }?.value

    private fun SparkRoutineItem.next(now: Long, justAdded: Boolean = true) =
        IfxSparkScheduler.computeNextTriggerMillis(this, now, allowSameMinuteGrace = justAdded)

    @Test
    fun inOneMinute_runsOnceAboutAMinuteLater() {
        for (second in 0..59) {
            val now = at(1, 2, second)
            val spark = spark(""""time":null,"inMinutes":1,"day":null""", now)
            val wait = spark.next(now)!! - now
            assertTrue("after $wait ms", wait in 30_000L..90_000L)
        }
        val spark = spark(""""inMinutes":1""", at(1, 2, 10))
        assertEquals("01:03 AM", spark.value(SparkParamType.TIME))
        assertEquals("Dec 27, 2026", spark.value(SparkParamType.DAY))
        assertEquals("Bir kez, saat 01:03 AM", spark.triggerTitle)
    }

    @Test
    fun inOneMinute_overMidnight() {
        val now = at(23, 59, 40)
        val spark = spark(""""inMinutes":1""", now)
        assertEquals("Dec 28, 2026", spark.value(SparkParamType.DAY))
        assertEquals(at(0, 1, day = 28), spark.next(now))
    }

    @Test
    fun oneTimeSpark_isOverAfterwards_andNotRepeated() {
        val spark = spark(""""inMinutes":5""", at(10, 0))
        val fired = spark.next(at(10, 0))!!
        assertFalse(IfxSparkScheduler.isOver(spark, at(10, 1)))
        assertTrue(IfxSparkScheduler.isOver(spark, fired))
        assertNull(spark.next(fired, justAdded = false))
        assertNull(spark.next(at(10, 5, day = 28)))
    }

    @Test
    fun addedALittleTooLate_stillRunsRightAway() {
        val spark = spark(""""inMinutes":1""", at(10, 0))
        assertEquals(at(10, 4, 5), spark.next(at(10, 4)))
        assertNull(spark.next(at(10, 30)))
    }

    @Test
    fun turnedOnAgain_runsTheNextTimeItIsThatLate() {
        val spark = spark(""""inMinutes":1""", at(10, 0))
        val sameDay = IfxSparkScheduler.withUpcomingDate(spark, at(12, 0))
        assertEquals(at(10, 1, day = 28), sameDay.next(at(12, 0)))
        val nextMorning = IfxSparkScheduler.withUpcomingDate(spark, at(8, 0, day = 29))
        assertEquals(at(10, 1, day = 29), nextMorning.next(at(8, 0, day = 29)))
        assertEquals(spark, IfxSparkScheduler.withUpcomingDate(spark, at(10, 0)))
    }

    @Test
    fun datePickedInTheBuilder_runsOnThatDate() {
        val spark = spark(""""time":"9 AM","day":"Dec 30, 2026"""", at(10, 0))
        assertEquals(at(9, 0, day = 30), spark.next(at(10, 0)))
        fun run(now: Long) = runBlocking {
            IfxWorkflowEngine.execute(
                spark, RunExecutionMode.DRY_RUN, SparkExecutionContext(referenceTimeMillis = now, enforceStrictTriggerMatch = true)
            ).status
        }
        assertEquals(RunExecutionStatus.PASSED, run(at(9, 0, day = 30)))
        assertFalse(run(at(9, 0, day = 29)) == RunExecutionStatus.PASSED)
        assertEquals("30 Ara 2026", localizePresetParamValue("Dec 30, 2026", AppLanguage.TURKISH))
    }

    @Test
    fun dateInJanuary_isNextYear() {
        val exam = spark(""""time":"10:00 AM","day":"Jan 3, 2026"""", at(10, 0))
        assertEquals("Jan 3, 2027", exam.value(SparkParamType.DAY))
        assertEquals("Bir kez, saat 10:00 AM", exam.triggerTitle)
        assertEquals("Dec 27, 2026", spark(""""time":"09:00 AM","day":"Dec 27, 2026"""", at(10, 0)).value(SparkParamType.DAY))
    }

    @Test
    fun weekdays_areKept() {
        val spark = spark(""""time":"07:30","day":"weekdays"""", at(10, 0))
        assertEquals("07:30 AM", spark.value(SparkParamType.TIME))
        assertEquals("Weekdays", spark.value(SparkParamType.DAY))
        assertEquals(at(7, 30, day = 28), spark.next(at(10, 0)))
        assertEquals("1 dakika sonra", spark.triggerTitle)
    }

    @Test
    fun timesAsModelsWriteThem() {
        val times = mapOf("9 PM" to "09:00 PM", "21:05" to "09:05 PM", "9.30 pm" to "09:30 PM", "12 AM" to "12:00 AM", "0:15" to "12:15 AM", "21:00 PM" to "09:00 PM")
        for ((written, time) in times) assertEquals(time, spark(""""time":"$written"""", 0L).value(SparkParamType.TIME))
        for (written in listOf("soon", "null", "", "25:00")) assertNull(spark(""""time":"$written"""", 0L).value(SparkParamType.TIME))
    }

    @Test
    fun reminderAboutAReceipt_doesNotWaitForAnEmail() {
        assertEquals(SparkIconKind.CLOCK_TRIGGER, spark(""""inMinutes":1""", 0L, "RECEIPT_DOC").primaryIcon)
        assertEquals(SparkIconKind.CLOCK_TRIGGER, spark(""""inMinutes":1,"keyword":"fatura"""", 0L, "RECEIPT_DOC").primaryIcon)
        assertEquals(SparkIconKind.MAIL_DEADLINE, spark(""""keyword":"fatura"""", 0L, "MAIL_DEADLINE").primaryIcon)
    }

    @Test
    fun withoutInternet_inOneMinuteIsUnderstoodToo() {
        for (prompt in listOf("1 dk sonra bildirim gönder", "notify me in 1 minute", "1 dakika sonra su içmeyi hatırlat")) {
            val spark = draftSparkFromPrompt(prompt, AppLanguage.TURKISH)
            val now = System.currentTimeMillis()
            assertTrue(prompt, spark.next(now)!! - now in 0L..95_000L)
        }
        assertNull(draftSparkFromPrompt("bana su içmeyi hatırlat").next(0L))
    }

    @Test
    fun changingSomethingElse_keepsTheTime() {
        val weekdays = spark(""""time":"08:00 AM","day":"Weekdays"""", at(10, 0))
        fun change(timing: String) = (GeminiSparkGenerator.parseBuilderOutcomeJson(
            """{"intent":"UPDATE","reply":"ok","spark":${json(timing)}}""", "x", weekdays, AppLanguage.TURKISH
        ) as BuilderAiOutcome.Updated).spark
        assertEquals("08:00 AM", change(""""time":null""").value(SparkParamType.TIME))
        assertEquals("Weekdays", change(""""time":null""").value(SparkParamType.DAY))
        val later = change(""""time":"09:00 AM"""")
        assertEquals("09:00 AM", later.value(SparkParamType.TIME))
        assertEquals("Weekdays", later.value(SparkParamType.DAY))
        assertEquals(2, later.params.size)
    }
}
