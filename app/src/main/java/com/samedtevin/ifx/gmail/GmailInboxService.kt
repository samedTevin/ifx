package com.samedtevin.ifx.gmail

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class GmailMessageSummary(
    val id: String,
    val subject: String,
    val from: String,
    val date: String,
    val snippet: String,
    val fullBody: String = snippet
) {
    fun toIncomingTriggerText(aiSummary: String? = null): String = buildString {
        append("Subject: ").append(subject)
        if (from.isNotBlank()) append("\nFrom: ").append(from)
        if (date.isNotBlank()) append("\nDate: ").append(date)
        if (!aiSummary.isNullOrBlank()) {
            append("\nSummary: ").append(aiSummary)
        }
        val bodyText = fullBody.ifBlank { snippet }.trim().take(1200)
        if (bodyText.isNotBlank()) {
            append("\n\n").append(bodyText)
        }
    }
}

data class ExtractedEmailSchedule(
    val eventTitle: String,
    val startMillis: Long?,
    val summary: String?
)

sealed interface GmailScanResult {
    data class Matched(val message: GmailMessageSummary, val totalMatched: Int) : GmailScanResult
    data object NoMatch : GmailScanResult
    data class Error(val message: String, val unauthorized: Boolean = false) : GmailScanResult
}

/**
 * Direct REST client for the official Gmail API v1 (`gmail.googleapis.com`).
 * Fetches the FULL email payload (all MIME parts, decoded from Base64URL) and uses Gemini 3.5 Flash-Lite
 * to strictly analyze the entire email for exact dates, deadlines, times, and summaries.
 */
object GmailInboxService {

    private const val BASE_URL = "https://gmail.googleapis.com/gmail/v1/users/me/messages"
    private const val TIMEOUT_MS = 10_000
    private val GEMINI_MODELS = listOf("gemini-3.5-flash-lite", "gemini-2.5-flash-lite")

    suspend fun searchLatestMatchingEmail(
        accessToken: String,
        keyword: String
    ): GmailScanResult = withContext(Dispatchers.IO) {
        val cleanKeyword = keyword.trim().ifBlank { "deadline" }
        try {
            val encodedQuery = URLEncoder.encode("in:anywhere $cleanKeyword", "UTF-8")
            val listUrl = "$BASE_URL?q=$encodedQuery&maxResults=5&includeSpamTrash=true"
            val (listCode, listBody) = httpGet(listUrl, accessToken)
            Log.d("GmailInboxService", "search(q=$cleanKeyword) http=$listCode len=${listBody.length}")

            if (listCode == 401 || listCode == 403) {
                return@withContext GmailScanResult.Error(
                    message = "Gmail permission expired or missing. Tap to reconnect.",
                    unauthorized = true
                )
            }
            if (listCode !in 200..299) {
                return@withContext GmailScanResult.Error("Gmail API error ($listCode).")
            }

            val listJson = JSONObject(listBody)
            val messagesArray = listJson.optJSONArray("messages")
            if (messagesArray != null && messagesArray.length() > 0) {
                val firstId = messagesArray.optJSONObject(0)?.optString("id").orEmpty()
                if (firstId.isNotBlank()) {
                    val fullUrl = "$BASE_URL/$firstId?format=full"
                    val (fullCode, fullBody) = httpGet(fullUrl, accessToken)
                    if (fullCode in 200..299) {
                        val parsed = parseMessageMetadataJson(fullBody)
                        if (parsed != null) {
                            return@withContext GmailScanResult.Matched(
                                message = parsed,
                                totalMatched = messagesArray.length()
                            )
                        }
                    }
                }
            }

            // Fallback scan of latest 10 messages (catches brand-new emails before Gmail search index updates)
            val recentUrl = "$BASE_URL?maxResults=10&includeSpamTrash=true"
            val (recentCode, recentBody) = httpGet(recentUrl, accessToken)
            if (recentCode in 200..299) {
                val recentArr = JSONObject(recentBody).optJSONArray("messages")
                if (recentArr != null) {
                    val lowerKey = cleanKeyword.lowercase()
                    for (i in 0 until recentArr.length()) {
                        val id = recentArr.optJSONObject(i)?.optString("id").orEmpty()
                        if (id.isBlank()) continue
                        val fullUrl = "$BASE_URL/$id?format=full"
                        val (fullCode, fullBody) = httpGet(fullUrl, accessToken)
                        if (fullCode !in 200..299) continue
                        val parsed = parseMessageMetadataJson(fullBody) ?: continue
                        val haystack = "${parsed.subject} ${parsed.fullBody} ${parsed.snippet} ${parsed.from}".lowercase()
                        if (haystack.contains(lowerKey)) {
                            return@withContext GmailScanResult.Matched(
                                message = parsed,
                                totalMatched = 1
                            )
                        }
                    }
                }
            }

            GmailScanResult.NoMatch
        } catch (e: Exception) {
            GmailScanResult.Error(e.localizedMessage ?: "Network error while scanning Gmail.")
        }
    }

    /**
     * Strictly analyzes the FULL email (subject + decoded body) with Gemini 3.5 Flash-Lite
     * to extract exact deadline/event date & time in any language or phrasing.
     */
    suspend fun analyzeFullEmailWithAi(
        email: GmailMessageSummary,
        nowMillis: Long = System.currentTimeMillis()
    ): ExtractedEmailSchedule? = withContext(Dispatchers.IO) {
        val nowIso = SimpleDateFormat("yyyy-MM-dd HH:mm (EEEE)", Locale.ENGLISH).format(Date(nowMillis))
        val prompt = """
            You are a strict email deadline & schedule extractor for IFX.
            Current local date/time: $nowIso
            Read the ENTIRE email below carefully and extract:
            1. "eventTitle": Short, clear Calendar event title (2-6 words) based on what the email asks the user to do.
            2. "isoDateTime": Exact local date & time in "yyyy-MM-dd HH:mm" format if ANY deadline, due date, appointment, or relative date ("tomorrow at 8 am", "next Friday", "14 december 2026 at 4:00 am", "yarın saat 15:00", etc.) is mentioned. If only a date is mentioned without a time, default to "09:00". If NO date/time exists anywhere in the email, return null.
            3. "summary": Plain, easy-to-read 1-2 sentence explanation for a normal person describing what the email says, any action required, and key dates/amounts/locations. No raw headers or jargon.

            Output ONLY valid JSON (no markdown fences):
            {"eventTitle": "...", "isoDateTime": "yyyy-MM-dd HH:mm" or null, "summary": "..."}

            EMAIL SUBJECT: ${email.subject}
            EMAIL FROM: ${email.from}
            EMAIL SENT DATE: ${email.date}
            FULL EMAIL BODY:
            ${email.fullBody.ifBlank { email.snippet }.take(2500)}
        """.trimIndent()

        for (modelName in GEMINI_MODELS) {
            val attempt = runCatching {
                withTimeout(9_000L) {
                    val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                        modelName = modelName,
                        generationConfig = generationConfig {
                            temperature = 0.1f
                            responseMimeType = "application/json"
                        }
                    )
                    val raw = model.generateContent(prompt).text?.trim().orEmpty()
                    parseAiScheduleJson(raw, fallbackTitle = email.subject)
                }
            }
            if (attempt.isSuccess && attempt.getOrNull() != null) {
                return@withContext attempt.getOrNull()
            }
        }
        null
    }

    internal fun parseAiScheduleJson(raw: String, fallbackTitle: String): ExtractedEmailSchedule? {
        val cleaned = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val s = cleaned.indexOf('{')
        val e = cleaned.lastIndexOf('}')
        if (s == -1 || e <= s) return null
        val json = runCatching { JSONObject(cleaned.substring(s, e + 1)) }.getOrNull() ?: return null
        val title = json.optString("eventTitle", "").trim().ifBlank { fallbackTitle }
        val summary = json.optString("summary", "").trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
        val iso = if (json.isNull("isoDateTime")) null else json.optString("isoDateTime", "").trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
        val millis = iso?.let {
            runCatching {
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH).apply { isLenient = false }.parse(it)?.time
            }.getOrNull()
        }
        return ExtractedEmailSchedule(eventTitle = title, startMillis = millis, summary = summary)
    }

    internal fun parseMessageMetadataJson(rawJson: String): GmailMessageSummary? {
        val json = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
        val id = json.optString("id").trim()
        if (id.isBlank()) return null

        val snippet = json.optString("snippet", "").trim()
        val payload = json.optJSONObject("payload")
        val headers = payload?.optJSONArray("headers")
        var subject = "(No subject)"
        var from = ""
        var date = ""

        if (headers != null) {
            for (i in 0 until headers.length()) {
                val h = headers.optJSONObject(i) ?: continue
                when (h.optString("name").lowercase()) {
                    "subject" -> subject = h.optString("value").trim().ifBlank { "(No subject)" }
                    "from" -> from = h.optString("value").trim()
                    "date" -> date = h.optString("value").trim()
                }
            }
        }

        val extractedBody = payload?.let { extractFullBodyText(it) }.orEmpty().trim()
        val fullBody = extractedBody.ifBlank { snippet }

        return GmailMessageSummary(
            id = id,
            subject = subject,
            from = from,
            date = date,
            snippet = snippet,
            fullBody = fullBody
        )
    }

    private fun extractFullBodyText(payload: JSONObject): String {
        val plainParts = mutableListOf<String>()
        val htmlParts = mutableListOf<String>()

        fun walk(part: JSONObject) {
            val mime = part.optString("mimeType", "").lowercase()
            val data = part.optJSONObject("body")?.optString("data", "").orEmpty()
            if (data.isNotBlank()) {
                val decoded = decodeBase64Url(data)
                if (decoded.isNotBlank()) {
                    when {
                        mime.startsWith("text/plain") -> plainParts.add(decoded)
                        mime.startsWith("text/html") -> htmlParts.add(stripHtml(decoded))
                        mime.isBlank() -> plainParts.add(decoded)
                    }
                }
            }
            val subParts: JSONArray? = part.optJSONArray("parts")
            if (subParts != null) {
                for (i in 0 until subParts.length()) {
                    subParts.optJSONObject(i)?.let { walk(it) }
                }
            }
        }

        walk(payload)
        return when {
            plainParts.isNotEmpty() -> plainParts.joinToString("\n").trim()
            htmlParts.isNotEmpty() -> htmlParts.joinToString("\n").trim()
            else -> ""
        }
    }

    internal fun decodeBase64Url(encoded: String): String = runCatching {
        if (encoded.isBlank()) return@runCatching ""
        val out = ByteArray((encoded.length * 3) / 4 + 3)
        var outIndex = 0
        var buffer = 0
        var bitsCollected = 0
        for (ch in encoded) {
            if (ch == '=') break
            val value = when (ch) {
                in 'A'..'Z' -> ch.code - 'A'.code
                in 'a'..'z' -> ch.code - 'a'.code + 26
                in '0'..'9' -> ch.code - '0'.code + 52
                '+', '-' -> 62
                '/', '_' -> 63
                ' ', '\n', '\r', '\t' -> continue
                else -> return@runCatching ""
            }
            buffer = (buffer shl 6) or value
            bitsCollected += 6
            if (bitsCollected >= 8) {
                bitsCollected -= 8
                out[outIndex++] = ((buffer shr bitsCollected) and 0xFF).toByte()
            }
        }
        String(out, 0, outIndex, Charsets.UTF_8)
    }.getOrDefault("")

    private fun stripHtml(html: String): String = html
        .replace(Regex("<style[^>]*>[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("<script[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]+>"), " ")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace(Regex("[ \\t]+"), " ")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()

    private fun httpGet(urlString: String, accessToken: String): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            code to body
        } finally {
            conn.disconnect()
        }
    }
}
