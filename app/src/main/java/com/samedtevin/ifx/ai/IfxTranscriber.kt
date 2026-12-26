package com.samedtevin.ifx.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.samedtevin.ifx.data.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Writes down what the user said to the voice assistant.
 *
 * Gemini Live understands people much better than its own transcripts suggest: those guess the
 * language anew for every sentence, so a short Turkish one can turn into Spanish. The Firebase
 * library has no way to tell it the language and the names to expect, so that is asked for here.
 */
object IfxTranscriber {
    /**
     * The first one makes fewer mistakes, and leaves the quota of the second one to the typed
     * assistant. Google switches it off on 2027-05-07; from then on, only the second one answers.
     */
    private val MODELS = listOf("gemini-3.1-flash-lite", "gemini-3.5-flash-lite")
    private const val TIMEOUT_MS = 4_500L
    private const val NOTHING = "-"

    /**
     * @param pcm16k what was said, as 16 bit mono PCM at 16 kHz.
     * @param lastReply what the assistant had said before, which often explains a short answer.
     * @return the words, empty if there are none, or null if that could not be found out.
     */
    suspend fun transcribe(
        pcm16k: ByteArray,
        language: AppLanguage,
        sparkTitles: List<String>,
        lastReply: String
    ): String? {
        val request = content {
            inlineData(wavOf(pcm16k), "audio/wav")
            text(
                (if (lastReply.isBlank()) "" else "The assistant had said: \"${lastReply.takeLast(200)}\"\n") +
                    "Write down what the user says in the recording."
            )
        }
        for (modelName in MODELS) {
            try {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = modelName,
                    systemInstruction = content { text(instructions(language, sparkTitles)) },
                    generationConfig = generationConfig {
                        temperature = 0f
                        maxOutputTokens = 400
                    }
                )
                withTimeout(TIMEOUT_MS) { model.generateContent(request) }.text?.let { return wordsOf(it) }
            } catch (e: TimeoutCancellationException) {
                Log.w("IfxTranscriber", "$modelName took too long")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("IfxTranscriber", "$modelName failed: ${e.message}")
            }
        }
        return null
    }

    private fun instructions(language: AppLanguage, sparkTitles: List<String>): String {
        val name = language.englishName
        return """
            You write down what people say to the voice assistant of an Android app.
            - The app is called ifx. People say it like "ifiks", "efiks", "ifeks", "if eks", "afiks" or "ay ef eks", often in "ifx nedir?" or "ifx uygulaması". Whenever it sounds like that, write ifx, in lowercase.
            - Write exactly the words that are spoken, with the usual spelling and punctuation, and nothing else. Never put a space inside a word: in $name, endings belong to it. Never answer them, never correct or translate them.
            - The user speaks $name. Short words that exist in several languages are $name, too. Only if whole sentences are clearly in another language, write them in that language.
            - Other names they may use: "Spark" (an automation; also with endings, and it can sound like "park"), "Samed Tevin", "Gmail". Write a name only where it is spoken, and never add one.
            - Their Sparks: ${sparkTitles.joinToString(", ") { "\"$it\"" }.ifBlank { "none" }}.
            - If no words can be made out, write only $NOTHING
        """.trimIndent()
    }

    internal fun wordsOf(answer: String): String =
        answer.replace('\n', ' ').trim().trim('"').trim().takeIf { it != NOTHING }.orEmpty()

    internal fun wavOf(pcm16k: ByteArray): ByteArray {
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray()).putInt(36 + pcm16k.size).put("WAVEfmt ".toByteArray())
        header.putInt(16).putShort(1).putShort(1).putInt(16_000).putInt(32_000).putShort(2).putShort(16)
        header.put("data".toByteArray()).putInt(pcm16k.size)
        return header.array() + pcm16k
    }
}
