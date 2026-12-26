package com.samedtevin.ifx

import com.samedtevin.ifx.ai.IfxAssistantAction
import com.samedtevin.ifx.ai.IfxAssistantEngine
import com.samedtevin.ifx.ai.IfxTranscriber
import com.samedtevin.ifx.ai.SparkAssistantStore
import com.samedtevin.ifx.ai.findSparks
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class SparkCommandsTest {

    private fun spark(id: String, title: String) = SparkRoutineItem(id = id, title = title, subtitle = "")

    private val sparks = listOf(
        spark("water", "Su içme"),
        spark("meeting", "Toplantı Uyarısı"),
        spark("morning", "Sabah Toplantı Özeti"),
        spark("bill", "Fatura Hatırlatıcı"),
        spark("gym", "Evening Workout")
    )

    private fun found(name: String) = findSparks(name, sparks, AppLanguage.TURKISH).map { it.id }

    @Test
    fun `a Spark is found the way people call it`() {
        assertEquals(listOf("meeting"), found("Toplantı Uyarısı"))
        assertEquals(listOf("meeting"), found("toplanti uyarisi spark'ı"))
        assertEquals(listOf("meeting"), found("TOPLANTI UYARISINI"))
        assertEquals(listOf("water"), found("su içme"))
        assertEquals(listOf("bill"), found("fatura"))
        assertEquals(listOf("bill"), found("Fatura Hatırlatıcısı"))
        assertEquals(listOf("gym"), found("workout"))
    }

    @Test
    fun `nothing is found for another name, and both if it fits two`() {
        assertEquals(emptyList<String>(), found("Uyku"))
        assertEquals(emptyList<String>(), found(""))
        assertEquals(listOf("meeting", "morning"), found("toplantı"))
    }

    private fun reply(action: String, id: String) = IfxAssistantEngine.parseAssistantJson(
        """{"reply":"Tamam, sildim.","action":"$action","matchedSparkId":"$id"}""", "", sparks, AppLanguage.TURKISH
    )!!

    @Test
    fun `the typed assistant asks before it deletes, whatever Gemini claims`() {
        val reply = reply("DELETE_SPARK", "bill")
        assertEquals(IfxAssistantAction.DeleteSpark(sparks[3]), reply.action)
        assertEquals("\"Fatura Hatırlatıcı\" silinsin mi?", reply.text)
    }

    @Test
    fun `the typed assistant opens and runs Sparks, but only existing ones`() {
        assertEquals(IfxAssistantAction.OpenSpark(sparks[0]), reply("OPEN_SPARK", "water").action)
        assertEquals(sparks[0], (reply("RUN_SPARK", "water").action as IfxAssistantAction.RunSpark).spark)
        for (action in listOf("OPEN_SPARK", "RUN_SPARK", "DELETE_SPARK")) {
            assertEquals(IfxAssistantAction.None, reply(action, "unknown").action)
        }
    }

    @Test
    fun `without a connection deleting a Spark is understood, too`() {
        fun offline(text: String) = IfxAssistantEngine.offlineFallback(text, sparks, emptyList(), AppLanguage.TURKISH).action
        assertEquals(IfxAssistantAction.DeleteSpark(sparks[3]), offline("Fatura Hatırlatıcı Spark'ını siler misin"))
        assertTrue(offline("Silent Fatura Hatırlatıcı") is IfxAssistantAction.ShowSparkCard)
    }

    @Test
    fun `Spark commands in a chat survive a restart`() {
        val actions = listOf(
            IfxAssistantAction.OpenSpark(sparks[1]),
            IfxAssistantAction.DeleteSpark(sparks[1]),
            IfxAssistantAction.RunSpark(sparks[1], startedAtMillis = 1_790_000_000_000L)
        )
        for (action in actions) {
            val stored = SparkAssistantStore.encodeAction(action)
            assertEquals(action, SparkAssistantStore.decodeAction(stored, sparks))
            assertEquals(IfxAssistantAction.None, SparkAssistantStore.decodeAction(stored, emptyList()))
        }
    }

    @Test
    fun `what was written down is cleaned up`() {
        assertEquals("Ne haber?", IfxTranscriber.wordsOf(" \"Ne haber?\"\n"))
        assertEquals("", IfxTranscriber.wordsOf("-\n"))
        assertEquals("", IfxTranscriber.wordsOf("  "))
    }

    @Test
    fun `a recording is sent as a valid WAV file`() {
        val pcm = ByteArray(640) { it.toByte() }
        val wav = IfxTranscriber.wavOf(pcm)
        val header = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals("RIFF", String(wav, 0, 4))
        assertEquals(wav.size - 8, header.getInt(4))
        assertEquals("WAVEfmt ", String(wav, 8, 8))
        assertEquals(16_000, header.getInt(24))
        assertEquals("data", String(wav, 36, 4))
        assertEquals(pcm.size, header.getInt(40))
        assertArrayEquals(pcm, wav.copyOfRange(44, wav.size))
    }
}
