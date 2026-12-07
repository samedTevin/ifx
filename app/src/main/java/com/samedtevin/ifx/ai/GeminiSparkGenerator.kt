package com.samedtevin.ifx.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.generationConfig
import com.samedtevin.ifx.R
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.home.ui.SparkEditableParam
import com.samedtevin.ifx.home.ui.SparkIconKind
import com.samedtevin.ifx.home.ui.SparkParamType
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import com.samedtevin.ifx.home.ui.SparkTopic
import com.samedtevin.ifx.home.ui.draftSparkFromPrompt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class SparkGenerationResult(
    val spark: SparkRoutineItem,
    val generatedByGemini: Boolean,
    val fallbackReason: String? = null
)

/**
 * Generates structured IFX Sparks via Firebase AI Logic (Gemini 3.5 Flash-Lite)
 * and automatically falls back to local offline parsing if offline or unavailable.
 */
object GeminiSparkGenerator {

    private val MODEL_CANDIDATES = listOf(
        "gemini-3.5-flash-lite",
        "gemini-2.5-flash-lite"
    )
    private const val TIMEOUT_MS = 14_000L

    private fun buildModel(modelName: String) =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.25f
                responseMimeType = "application/json"
            }
        )

    suspend fun generateSpark(
        userPrompt: String,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): SparkGenerationResult = withContext(Dispatchers.IO) {
        val clean = userPrompt.trim()
        if (clean.isBlank()) {
            return@withContext SparkGenerationResult(
                spark = draftSparkFromPrompt("Custom Spark"),
                generatedByGemini = false,
                fallbackReason = "Empty prompt"
            )
        }

        val prompt = buildPrompt(clean, appLanguage)
        var lastError: Throwable? = null
        for (modelName in MODEL_CANDIDATES) {
            val attempt = runCatching {
                withTimeout(TIMEOUT_MS) {
                    val response = buildModel(modelName).generateContent(prompt)
                    val rawText = response.text?.trim().orEmpty()
                    parseGeminiJsonToSpark(rawText, clean)
                        ?: error("Unparseable Gemini JSON response")
                }
            }
            if (attempt.isSuccess) {
                return@withContext SparkGenerationResult(
                    spark = attempt.getOrThrow(),
                    generatedByGemini = true
                )
            }
            lastError = attempt.exceptionOrNull()
            Log.w("GeminiSparkGenerator", "Model $modelName failed: ${lastError?.message}")
        }

        Log.w("GeminiSparkGenerator", "Gemini fallback triggered: ${lastError?.message}", lastError)
        SparkGenerationResult(
            spark = draftSparkFromPrompt(clean),
            generatedByGemini = false,
            fallbackReason = lastError?.message ?: "Offline fallback"
        )
    }

    private fun buildPrompt(userPrompt: String, appLanguage: AppLanguage): String = """
        You are the workflow compiler for IFX, an Android personal automation app ("If X, then do Y").
        Convert the user's request into a single JSON object with these exact keys:
        {
          "title": "Short 2-4 word Spark name in ${appLanguage.englishName}",
          "about": "One concise sentence describing the automation in ${appLanguage.englishName}",
          "topic": "One of: EMAIL, SCHEDULE, FOCUS, ROUTINE, FINANCE, NIGHT, CUSTOM",
          "triggerIcon": "One of: CLOCK_TRIGGER, MAIL_DEADLINE, CALENDAR_EVENT, MOON_SLEEP, RECEIPT_DOC, FOCUS_TIMER, GEMINI_AGENT",
          "actionIcon": "One of: BELL_ALERT, CALENDAR_EVENT, NOTEBOOK_PAGE, HABIT_ROUTINE, SILENT_DND, WALLET_VAULT",
          "triggerTitle": "Clear trigger condition in ${appLanguage.englishName}",
          "actions": ["1 to 3 concrete action steps in ${appLanguage.englishName}"],
          "time": "12-hour time like 07:30 AM if a time was mentioned, otherwise null",
          "keyword": "Short keyword if an email/message keyword was mentioned, otherwise null",
          "destination": "Notebook or Calendar name if mentioned, otherwise null"
        }
        Rules:
        - Output ONLY valid JSON (no markdown fences, no commentary).
        - If an action adds a calendar event, mention Calendar in that action string.
        - If an action saves a note, mention Notebook in that action string.
        - Keep title concise (<= 32 chars) and actions concise (<= 60 chars each).

        User request: "$userPrompt"
    """.trimIndent()

    internal fun parseGeminiJsonToSpark(
        rawText: String,
        originalPrompt: String,
        nowMillis: Long = System.currentTimeMillis()
    ): SparkRoutineItem? {
        val cleaned = rawText
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val startIdx = cleaned.indexOf('{')
        val endIdx = cleaned.lastIndexOf('}')
        if (startIdx == -1 || endIdx <= startIdx) return null

        val json = runCatching { JSONObject(cleaned.substring(startIdx, endIdx + 1)) }.getOrNull()
            ?: return null

        val title = json.optString("title").trim().take(40)
        val triggerTitle = json.optString("triggerTitle").trim()
        if (title.isBlank() || triggerTitle.isBlank()) return null

        val about = json.optString("about").trim()
            .ifBlank { originalPrompt.trim().replaceFirstChar { it.uppercase() } }

        val actionsJson = json.optJSONArray("actions")
        val actions = buildList {
            if (actionsJson != null) {
                for (i in 0 until actionsJson.length()) {
                    val item = actionsJson.optString(i).trim()
                    if (item.length >= 3) add(item)
                }
            }
        }.take(3).ifEmpty { listOf("Send smart notification") }

        val topic = enumOrDefault(json.optString("topic"), SparkTopic.CUSTOM)
        val primaryIcon = enumOrDefault(json.optString("triggerIcon"), SparkIconKind.GEMINI_AGENT)
        val actionIcon = enumOrDefault(json.optString("actionIcon"), SparkIconKind.BELL_ALERT)

        val params = buildList {
            val timeVal = json.optNullableString("time")
            if (timeVal != null) {
                add(
                    SparkEditableParam(
                        key = "time",
                        label = "Time",
                        value = timeVal,
                        type = SparkParamType.TIME,
                        appliesToTrigger = true
                    )
                )
            }
            val keywordVal = json.optNullableString("keyword")
            if (keywordVal != null) {
                add(
                    SparkEditableParam(
                        key = "keyword",
                        label = "Keyword",
                        value = keywordVal,
                        type = SparkParamType.KEYWORD,
                        appliesToTrigger = true
                    )
                )
            }
            val destVal = json.optNullableString("destination")
            if (destVal != null) {
                add(
                    SparkEditableParam(
                        key = "destination",
                        label = "Destination",
                        value = destVal,
                        type = SparkParamType.DESTINATION,
                        appliesToTrigger = false
                    )
                )
            }
        }

        return SparkRoutineItem(
            id = "ai_$nowMillis",
            title = title,
            subtitle = actions.first(),
            enabled = true,
            runsToday = 0,
            iconRes = R.drawable.ic_tile_bell,
            secondaryIconRes = R.drawable.ic_tile_notebook,
            topic = topic,
            primaryIcon = primaryIcon,
            actionIcon = actionIcon,
            isOfficial = false,
            totalRunsCount = 0,
            about = about,
            triggerTitle = triggerTitle,
            actions = actions,
            sparkCode = "AI-${(1000..9999).random()}",
            params = params
        )
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (isNull(key)) return null
        val value = optString(key, "").trim()
        return value.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String, fallback: T): T {
        val normalized = raw.trim().uppercase()
        return enumValues<T>().firstOrNull { it.name == normalized } ?: fallback
    }
}
