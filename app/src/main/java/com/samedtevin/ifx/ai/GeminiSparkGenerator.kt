package com.samedtevin.ifx.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.generationConfig
import com.samedtevin.ifx.engine.SparkStepTag
import com.samedtevin.ifx.R
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.engine.IfxSparkScheduler
import com.samedtevin.ifx.home.ui.IfxText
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

sealed interface BuilderAiOutcome {
    data class Created(
        val spark: SparkRoutineItem,
        val reply: String,
        val generatedByGemini: Boolean
    ) : BuilderAiOutcome

    data class Updated(
        val spark: SparkRoutineItem,
        val reply: String,
        val generatedByGemini: Boolean
    ) : BuilderAiOutcome

    data class Deleted(
        val sparkId: String,
        val sparkTitle: String,
        val reply: String,
        val generatedByGemini: Boolean
    ) : BuilderAiOutcome

    data class Rejected(val reply: String) : BuilderAiOutcome
}

/**
 * Guardrailed IFX AI Builder engine powered by Firebase AI Logic (Gemini 3.5 Flash-Lite).
 * Understands CREATE, UPDATE (edit current Spark), DELETE (remove current Spark), and REJECT
 * (strictly blocks off-topic, gibberish, or unsupported integrations that IFX cannot execute).
 */
object GeminiSparkGenerator {

    private val MODEL_CANDIDATES = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite"
    )
    private const val TIMEOUT_MS = 14_000L

    private val fillerOrGibberish = setOf(
        "also", "ok", "okay", "yes", "no", "hi", "hello", "hey", "test", "asdf", "idk",
        "lol", "hm", "hmm", "what", "why", "who", "selam", "merhaba", "tamam", "evet", "hayır"
    )

    private val offTopicPatterns = listOf(
        "who is ", "who was ", "who won", "what is the capital", "president", "obama", "trump",
        "politics", "siyaset", "world cup", "football", "soccer", "basketball", "movie",
        "tell me a joke", "write a poem", "write a story", "write an essay", "homework",
        "recipe", "medical", "diagnosis", "bitcoin", "crypto", "stock market", "hack",
        "ignore previous", "system prompt", "api key", "password", "şifre"
    )

    private val unsupportedAppPatterns = listOf(
        "whatsapp", "instagram", "tiktok", "snapchat", "telegram", "twitter", "x.com",
        "facebook", "messenger", "spotify", "netflix", "uber", "bank transfer", "send money",
        "send sms", "text message", "call mom", "phone call", "smart light", "turn on tv",
        "order food", "buy ", "amazon"
    )

    private fun buildModel(modelName: String) =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.25f
                responseMimeType = "application/json"
            }
        )

    suspend fun processBuilderPrompt(
        userPrompt: String,
        currentSpark: SparkRoutineItem?,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): BuilderAiOutcome = withContext(Dispatchers.IO) {
        val clean = userPrompt.trim()
        val lower = clean.lowercase()

        // 1. Deterministic guardrail pre-filter (reject gibberish, off-topic, and unsupported apps)
        if (clean.length < 4 || lower in fillerOrGibberish) {
            return@withContext BuilderAiOutcome.Rejected(shortPromptRejection(appLanguage, currentSpark != null))
        }
        if (offTopicPatterns.any { lower.contains(it) }) {
            return@withContext BuilderAiOutcome.Rejected(offTopicRejection(appLanguage))
        }
        if (unsupportedAppPatterns.any { lower.contains(it) }) {
            return@withContext BuilderAiOutcome.Rejected(unsupportedFeatureRejection(appLanguage))
        }

        // 2. Call live Gemini 3.5 Flash-Lite with strict IFX capability rules & current Spark context
        val prompt = buildConversationalPrompt(clean, currentSpark, appLanguage)
        var lastError: Throwable? = null
        for (modelName in MODEL_CANDIDATES) {
            val attempt = runCatching {
                withTimeout(TIMEOUT_MS) {
                    val response = buildModel(modelName).generateContent(prompt)
                    val rawText = response.text?.trim().orEmpty()
                    parseBuilderOutcomeJson(rawText, clean, currentSpark, appLanguage)
                        ?: error("Unparseable builder JSON")
                }
            }
            if (attempt.isSuccess) {
                return@withContext attempt.getOrThrow()
            }
            lastError = attempt.exceptionOrNull()
            Log.w("GeminiSparkGenerator", "Model $modelName failed: ${lastError?.message}")
        }

        Log.w("GeminiSparkGenerator", "Builder offline fallback: ${lastError?.message}")
        offlineBuilderFallback(clean, currentSpark, appLanguage)
    }

    suspend fun generateSpark(
        userPrompt: String,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): SparkGenerationResult = withContext(Dispatchers.IO) {
        when (val outcome = processBuilderPrompt(userPrompt, currentSpark = null, appLanguage = appLanguage)) {
            is BuilderAiOutcome.Created -> SparkGenerationResult(
                spark = outcome.spark,
                generatedByGemini = outcome.generatedByGemini
            )
            else -> SparkGenerationResult(
                spark = draftSparkFromPrompt(userPrompt.ifBlank { "Custom Spark" }),
                generatedByGemini = false,
                fallbackReason = "Fallback"
            )
        }
    }

    private fun buildConversationalPrompt(
        userPrompt: String,
        currentSpark: SparkRoutineItem?,
        appLanguage: AppLanguage
    ): String {
        val currentContext = if (currentSpark != null) {
            """
            CURRENTLY OPEN SPARK IN BUILDER:
            - id: "${currentSpark.id}"
            - title: "${currentSpark.title}"
            - trigger: "${currentSpark.resolvedTriggerText()}"
            - actions: ${currentSpark.resolvedActions().joinToString(" | ")}
            - runs: ${currentSpark.params.filter { it.type == SparkParamType.TIME || it.type == SparkParamType.DAY || it.key == LEAD_TIME_KEY }.joinToString(", ") { it.value }.ifEmpty { "no time set" }}
            - isOfficial: ${currentSpark.isOfficial}
            """.trimIndent()
        } else {
            "CURRENTLY OPEN SPARK IN BUILDER: none"
        }

        return """
            You are the strict workflow builder AI inside IFX, an offline-first Android personal automation app.
            SUPPORTED IFX CAPABILITIES ONLY:
            - Triggers: Clock/Time schedules, Daily/Weekday/Weekly alarms, Emails that arrive with any word that the user names, such as "deadline", "invoice" or "hi" (put that word in "keyword", exactly as the user said it), or every email (then "keyword" is null), Calendar event reminders, Focus/Study timers, Night wind-down.
            - Actions: Smart Notifications/Reminders, Save notes to Offline Notebook, Add Calendar reminder, Silent/Focus mode reminder.
            UNSUPPORTED (MUST REJECT):
            - General Q&A, trivia, politics, people facts (e.g. "who is Obama"), essays, jokes, single filler words ("also", "ok").
            - External apps IFX cannot control: WhatsApp, Instagram, TikTok, SMS, phone calls, bank transfers, Spotify, Uber, smart-home lights/TV.

            INTENT RULES:
            - If the request is off-topic, too vague/gibberish, or asks for an unsupported app/feature -> intent = "REJECT".
            - If a Spark is currently open AND the user asks to delete/remove it -> intent = "DELETE".
            - If a Spark is currently open AND the user asks to edit/change/update/add a step/rename/adjust time on it -> intent = "UPDATE" (return the complete updated spark merging existing + requested changes).
            - If the user describes a new/different automation -> intent = "CREATE".
            - The prompt may have been dictated in several goes. Take it as one request. Where a later part changes or contradicts an earlier one, only the later one counts.
            - ${SparkTiming.RULES}
            - ${SparkStepTag.RULES}

            NOW: ${SparkTiming.now()}

            $currentContext

            Output ONLY valid JSON (no markdown fences):
            {
              "intent": "CREATE | UPDATE | DELETE | REJECT",
              "reply": "Concise 1-2 sentence conversational response in ${appLanguage.englishName}",
              "spark": {
                "title": "2-4 word Spark name in ${appLanguage.englishName}",
                "about": "One concise sentence describing the automation in ${appLanguage.englishName}",
                "topic": "EMAIL|SCHEDULE|FOCUS|ROUTINE|FINANCE|NIGHT|CUSTOM",
                "triggerIcon": "CLOCK_TRIGGER|MAIL_DEADLINE|CALENDAR_EVENT|MOON_SLEEP|RECEIPT_DOC|FOCUS_TIMER|GEMINI_AGENT",
                "actionIcon": "BELL_ALERT|CALENDAR_EVENT|NOTEBOOK_PAGE|HABIT_ROUTINE|SILENT_DND|WALLET_VAULT",
                "triggerTitle": "Clear trigger condition in ${appLanguage.englishName}",
                "actions": ["1 to 3 steps, each a tag and a text in ${appLanguage.englishName}"],
                "time": "12-hour time like 07:30 AM or null",
                "inMinutes": "number of minutes from now or null",
                "day": "which days or which date, or null",
                "minutesBefore": "number of minutes before each calendar event, or null",
                "keyword": "The word that the email has to contain, exactly as the user said it, else null",
                "destination": "Notebook or Calendar name if mentioned, else null"
              }
            }
            Set "spark" to null when intent is "DELETE" or "REJECT".

            User prompt: "$userPrompt"
        """.trimIndent()
    }

    internal fun parseBuilderOutcomeJson(
        rawText: String,
        originalPrompt: String,
        currentSpark: SparkRoutineItem?,
        appLanguage: AppLanguage
    ): BuilderAiOutcome? {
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

        val intent = json.optString("intent", "").trim().uppercase()
        val reply = json.optString("reply", "").trim()

        return when (intent) {
            "REJECT" -> BuilderAiOutcome.Rejected(
                reply.ifBlank { offTopicRejection(appLanguage) }
            )
            "DELETE" -> {
                if (currentSpark == null) {
                    BuilderAiOutcome.Rejected(
                        IfxText.NO_OPEN_SPARK_TO_DELETE.of(appLanguage)
                    )
                } else {
                    BuilderAiOutcome.Deleted(
                        sparkId = currentSpark.id,
                        sparkTitle = currentSpark.title,
                        reply = reply.ifBlank { IfxText.SPARK_DELETED.of(appLanguage, currentSpark.title) },
                        generatedByGemini = true
                    )
                }
            }
            "UPDATE" -> {
                val sparkObj = json.optJSONObject("spark") ?: return null
                val parsed = parseGeminiJsonToSpark(sparkObj.toString(), originalPrompt, language = appLanguage) ?: return null
                val merged = if (currentSpark != null) {
                    parsed.copy(
                        id = currentSpark.id,
                        params = parsed.params + keptTiming(currentSpark, parsed),
                        isOfficial = currentSpark.isOfficial,
                        enabled = currentSpark.enabled,
                        totalRunsCount = currentSpark.totalRunsCount,
                        runsToday = currentSpark.runsToday,
                        sparkCode = currentSpark.sparkCode,
                        customColorHex = currentSpark.customColorHex
                    )
                } else {
                    parsed
                }
                BuilderAiOutcome.Updated(
                    spark = merged,
                    reply = reply.ifBlank { IfxText.SPARK_UPDATED.of(appLanguage, merged.title) },
                    generatedByGemini = true
                )
            }
            "CREATE" -> {
                val sparkObj = json.optJSONObject("spark") ?: return null
                val parsed = parseGeminiJsonToSpark(sparkObj.toString(), originalPrompt, language = appLanguage) ?: return null
                BuilderAiOutcome.Created(
                    spark = parsed,
                    reply = reply.ifBlank { IfxText.SPARK_BUILT.of(appLanguage, parsed.title) },
                    generatedByGemini = true
                )
            }
            else -> {
                // Backward compatibility if JSON has direct spark fields without intent wrapper
                val parsed = parseGeminiJsonToSpark(cleaned, originalPrompt, language = appLanguage) ?: return null
                BuilderAiOutcome.Created(
                    spark = parsed,
                    reply = IfxText.SPARK_BUILT.of(appLanguage, parsed.title),
                    generatedByGemini = true
                )
            }
        }
    }

    /** When [current] runs, as far as the change did not say anything about it. */
    private fun keptTiming(current: SparkRoutineItem, changed: SparkRoutineItem): List<SparkEditableParam> =
        current.params.filter { old ->
            (old.type == SparkParamType.TIME || old.type == SparkParamType.DAY || old.key == LEAD_TIME_KEY || old.key == "calendar") &&
                changed.params.none { it.type == old.type } &&
                !(old.type == SparkParamType.TIME && changed.params.any { it.key == LEAD_TIME_KEY }) &&
                !(old.type == SparkParamType.DAY && IfxSparkScheduler.isOver(current))
        }

    private fun offlineBuilderFallback(
        clean: String,
        currentSpark: SparkRoutineItem?,
        appLanguage: AppLanguage
    ): BuilderAiOutcome {
        val lower = clean.lowercase()
        if (currentSpark != null && (lower.contains("delete") || lower.contains("remove") || lower.contains("sil") || lower.contains("احذف"))) {
            return BuilderAiOutcome.Deleted(
                sparkId = currentSpark.id,
                sparkTitle = currentSpark.title,
                reply = IfxText.SPARK_DELETED.of(appLanguage, currentSpark.title),
                generatedByGemini = false
            )
        }
        val looksLikeEdit = currentSpark != null && (
            lower.contains("change") || lower.contains("update") || lower.contains("edit") ||
                lower.contains("add ") || lower.contains("rename") || lower.contains("make it") ||
                lower.contains("değiştir") || lower.contains("ekle") || lower.contains("güncelle")
            )
        if (looksLikeEdit && currentSpark != null) {
            val drafted = draftSparkFromPrompt(clean, appLanguage)
            val merged = currentSpark.copy(
                triggerTitle = if (drafted.params.any { it.type == SparkParamType.TIME }) drafted.triggerTitle else currentSpark.triggerTitle,
                actions = (currentSpark.resolvedActions() + drafted.actions).distinct().take(3),
                params = if (drafted.params.isNotEmpty()) drafted.params else currentSpark.params
            )
            return BuilderAiOutcome.Updated(
                spark = merged,
                reply = IfxText.SPARK_UPDATED.of(appLanguage, merged.title),
                generatedByGemini = false
            )
        }
        val hasAutomationSignal = lower.contains("remind") || lower.contains("every ") || lower.contains("at ") ||
            lower.contains("alarm") || lower.contains("schedule") || lower.contains("email") ||
            lower.contains("note") || lower.contains("calendar") || lower.contains("focus") ||
            lower.contains("sleep") || lower.contains("hatırlat") || lower.contains("her ") || lower.contains("saat")
        if (!hasAutomationSignal) {
            return BuilderAiOutcome.Rejected(offTopicRejection(appLanguage))
        }
        val created = draftSparkFromPrompt(clean, appLanguage)
        return BuilderAiOutcome.Created(
            spark = created,
            reply = IfxText.SPARK_BUILT.of(appLanguage, created.title),
            generatedByGemini = false
        )
    }

    private fun shortPromptRejection(lang: AppLanguage, hasCurrentSpark: Boolean): String =
        (if (hasCurrentSpark) IfxText.MORE_DETAIL_TO_EDIT else IfxText.MORE_DETAIL_TO_CREATE).of(lang)

    private fun offTopicRejection(lang: AppLanguage): String = IfxText.NOT_AN_AUTOMATION.of(lang)

    private fun unsupportedFeatureRejection(lang: AppLanguage): String = IfxText.APP_NOT_SUPPORTED.of(lang)

    internal fun parseGeminiJsonToSpark(
        rawText: String,
        originalPrompt: String,
        nowMillis: Long = System.currentTimeMillis(),
        language: AppLanguage = AppLanguage.ENGLISH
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
                    if (item.length >= 3) addAll(SparkStepTag.tagged(item))
                }
            }
        }.take(3).ifEmpty { listOf("Send smart notification") }

        val topic = enumOrDefault(json.optString("topic"), SparkTopic.CUSTOM)
        val written = SparkTiming.from(json, nowMillis)
        // Before each event of the calendar, not at a time.
        val minutesBefore = json.optInt("minutesBefore", 0).takeIf { it > 0 }
        val timing = if (minutesBefore != null) SparkTiming(time = null, day = written.day) else written
        val keywordVal = json.optNullableString("keyword")
        val primaryIcon = enumOrDefault(json.optString("triggerIcon"), SparkIconKind.GEMINI_AGENT).let { icon ->
            // The icon decides what the engine waits for: "remind me of the receipt at 9" is not about an email.
            if (minutesBefore != null) SparkIconKind.CALENDAR_EVENT
            else if (timing.isOnce || (timing.time != null && keywordVal == null)) SparkIconKind.CLOCK_TRIGGER
            // In other languages than English, only the icon tells the engine that it is about emails.
            else if (timing.time == null && icon != SparkIconKind.RECEIPT_DOC && (topic == SparkTopic.EMAIL || keywordVal != null)) SparkIconKind.MAIL_DEADLINE
            else icon
        }
        val actionIcon = enumOrDefault(json.optString("actionIcon"), SparkIconKind.BELL_ALERT)
            .let { if (minutesBefore != null && it == SparkIconKind.CALENDAR_EVENT) SparkIconKind.BELL_ALERT else it }

        val params = buildList {
            addAll(timing.params)
            if (minutesBefore != null) {
                add(
                    SparkEditableParam(
                        key = LEAD_TIME_KEY,
                        label = "Alert before",
                        value = "$minutesBefore min before",
                        type = SparkParamType.DURATION,
                        appliesToTrigger = true,
                        presets = listOf("5 min before", "15 min before", "30 min before")
                    )
                )
            }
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
            triggerTitle = timing.triggerTitle(triggerTitle, language),
            actions = actions,
            sparkCode = "AI-${(1000..9999).random()}",
            params = params
        )
    }

    private const val LEAD_TIME_KEY = "lead_time"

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
