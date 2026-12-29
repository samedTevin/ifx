package com.samedtevin.ifx.gmail

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.generationConfig
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.engine.SparkExecutionContext
import com.samedtevin.ifx.engine.YearInText
import com.samedtevin.ifx.home.ui.IfxText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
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
    val fullBody: String = snippet,
    val sentMillis: Long? = null
) {
    fun toIncomingTriggerText(aiSummary: String? = null): String = buildString {
        append("Subject: ").append(subject)
        if (from.isNotBlank()) append("\nFrom: ").append(from)
        if (date.isNotBlank()) append("\nDate: ").append(date)
        if (!aiSummary.isNullOrBlank()) {
            append("\nSummary: ").append(aiSummary.replace(Regex("\\s+"), " "))
        }
        val wholeText = fullBody.ifBlank { snippet }.trim()
        val bodyText = if (wholeText.length > MAX_TEXT_CHARS) wholeText.take(MAX_TEXT_CHARS).trimEnd() + "…" else wholeText
        if (bodyText.isNotBlank()) {
            append("\n\n").append(bodyText)
        }
    }

    private companion object {
        const val MAX_TEXT_CHARS = 4_000
    }
}

data class ExtractedEmailSchedule(
    val eventTitle: String,
    val startMillis: Long?,
    val summary: String?
)

/** What a Spark that runs because of this email works with. [schedule] is null if AI could not read the email. */
fun GmailMessageSummary.runContext(schedule: ExtractedEmailSchedule?, language: AppLanguage) = SparkExecutionContext(
    language = language,
    sampleIncomingText = toIncomingTriggerText(aiSummary = schedule?.summary),
    eventTitleOverride = schedule?.eventTitle ?: subject,
    eventStartMillisOverride = schedule?.startMillis,
    emailId = id,
    emailNamesNoDate = schedule != null && schedule.startMillis == null,
    enforceStrictTriggerMatch = false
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
    private const val JUST_ARRIVED_MS = 15 * 60_000L
    private const val INVISIBLE = "[\\u00AD\\u034F\\u200B-\\u200F\\u2060\\uFEFF]"
    private val GEMINI_MODELS = listOf("gemini-3.5-flash-lite", "gemini-3.1-flash-lite")

    /** With [onlyRecent], an email that has been in the inbox for a while is not taken for one that has arrived. */
    suspend fun searchLatestMatchingEmail(
        accessToken: String,
        keyword: String,
        onlyRecent: Boolean = false
    ): GmailScanResult = withContext(Dispatchers.IO) {
        val cleanKeyword = keyword.trim()
        try {
            val encodedQuery = URLEncoder.encode(searchQuery(cleanKeyword, onlyRecent), "UTF-8")
            val inbox = async { justArrived(accessToken) }
            val (listCode, listBody) = httpGet("$BASE_URL?q=$encodedQuery&maxResults=5", accessToken)
            Log.d("GmailInboxService", "search http=$listCode len=${listBody.length}")

            if (listCode == 401 || listCode == 403) {
                return@withContext GmailScanResult.Error(
                    message = "Gmail permission expired or missing. Tap to reconnect.",
                    unauthorized = true
                )
            }
            if (listCode !in 200..299) {
                return@withContext GmailScanResult.Error(IfxText.GMAIL_NOT_REACHED.en)
            }
            val found = messageIds(listBody)

            // The search may not know an email yet that has just arrived.
            for (id in inbox.await().takeWhile { it != found.firstOrNull() }) {
                val (code, body) = httpGet("$BASE_URL/$id?format=full", accessToken)
                if (code !in 200..299) continue
                val email = parseMessageMetadataJson(body) ?: continue
                val text = "${email.subject} ${email.fullBody} ${email.snippet} ${email.from}"
                if (EmailKeywords.isIn(text, cleanKeyword)) {
                    return@withContext GmailScanResult.Matched(message = email, totalMatched = found.size + 1)
                }
            }

            val newest = found.firstOrNull() ?: return@withContext GmailScanResult.NoMatch
            val (code, body) = httpGet("$BASE_URL/$newest?format=full", accessToken)
            parseMessageMetadataJson(body)?.takeIf { code in 200..299 }
                ?.let { GmailScanResult.Matched(message = it, totalMatched = found.size) }
                ?: GmailScanResult.Error(IfxText.GMAIL_NOT_REACHED.en)
        } catch (e: Exception) {
            Log.w("GmailInboxService", "search failed", e)
            GmailScanResult.Error((if (e is IOException) IfxText.NEEDS_INTERNET else IfxText.GMAIL_NOT_REACHED).en)
        }
    }

    /** Only what is in the inbox: no spam, no trash, no advertising. */
    internal fun searchQuery(keyword: String, onlyRecent: Boolean = false): String =
        "in:inbox -category:promotions -category:social ${if (onlyRecent) "newer_than:7d " else ""}${EmailKeywords.query(keyword)}".trim()

    internal fun isPromotion(rawJson: String): Boolean {
        val labels = runCatching { JSONObject(rawJson) }.getOrNull()?.optJSONArray("labelIds") ?: return false
        return (0 until labels.length()).any { labels.optString(it) in setOf("CATEGORY_PROMOTIONS", "CATEGORY_SOCIAL") }
    }

    /** The newest emails of the inbox that are only minutes old, without advertising. */
    private suspend fun justArrived(accessToken: String): List<String> = coroutineScope {
        val (code, body) = runCatching { httpGet("$BASE_URL?labelIds=INBOX&maxResults=5", accessToken) }.getOrDefault(0 to "")
        if (code !in 200..299) return@coroutineScope emptyList()
        val since = System.currentTimeMillis() - JUST_ARRIVED_MS
        messageIds(body)
            .map { id -> async { id to runCatching { httpGet("$BASE_URL/$id?format=minimal", accessToken).second }.getOrDefault("") } }
            .awaitAll()
            .filter { (_, email) -> isNewerThan(email, since) && !isPromotion(email) }
            .map { it.first }
    }

    internal fun isNewerThan(rawJson: String, millis: Long): Boolean =
        (runCatching { JSONObject(rawJson) }.getOrNull()?.optString("internalDate")?.toLongOrNull() ?: 0L) > millis

    private fun messageIds(rawJson: String): List<String> {
        val messages = JSONObject(rawJson).optJSONArray("messages") ?: return emptyList()
        return (0 until messages.length()).mapNotNull { i -> messages.optJSONObject(i)?.optString("id")?.takeIf { it.isNotBlank() } }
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
            2. "isoDateTime": Exact local date & time in "yyyy-MM-dd HH:mm" format if ANY deadline, due date, appointment, or relative date ("tomorrow at 8 am", "next Friday", "14 december 2026 at 4:00 am", "yarın saat 15:00", etc.) is mentioned. If only a date is mentioned without a time, default to "09:00". Relative dates count from EMAIL SENT DATE, not from the current date. If the email gives a date without a year, it is the next such date after EMAIL SENT DATE: "January 8" in an email sent in December 2026 is 2027-01-08. If NO date/time exists anywhere in the email, or the only date is when a parcel or an order arrives, return null.
            3. "summary": Plain, easy-to-read 1-2 sentence explanation for a normal person describing what the email says, any action required, and key dates/amounts/locations. Write it in the language of the email. State only what the email itself says: add no duties, advice or conclusions of your own. No raw headers or jargon.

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
                    parseAiScheduleJson(raw, fallbackTitle = email.subject)?.withYearOf(email, nowMillis)
                }
            }
            attempt.getOrNull()?.let { return@withContext it }
            Log.w("GmailInboxService", "$modelName did not read the email: ${attempt.exceptionOrNull()?.javaClass?.simpleName ?: "no answer"}")
        }
        null
    }

    internal fun ExtractedEmailSchedule.withYearOf(email: GmailMessageSummary, nowMillis: Long): ExtractedEmailSchedule =
        copy(startMillis = startMillis?.let { YearInText.corrected(it, "${email.subject}\n${email.fullBody.ifBlank { email.snippet }}", email.sentMillis ?: nowMillis) })

    internal fun parseAiScheduleJson(raw: String, fallbackTitle: String): ExtractedEmailSchedule? {
        val cleaned = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val s = cleaned.indexOf('{')
        val e = cleaned.lastIndexOf('}')
        if (s == -1 || e <= s) return null
        val json = runCatching { JSONObject(cleaned.substring(s, e + 1)) }.getOrNull() ?: return null
        val title = json.optString("eventTitle", "").trim().takeIf { it.isNotBlank() && !it.equals("null", true) } ?: fallbackTitle
        val summary = json.optString("summary", "").trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
        val iso = if (json.isNull("isoDateTime")) null else json.optString("isoDateTime", "").trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
        // Not every answer keeps to the format: "2026-12-30T17:00:00", or a day alone.
        val millis = iso?.replace('T', ' ')?.let { if (it.length == 10) "$it 09:00" else it }?.let {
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

        val extractedBody = withoutInvisibleText(payload?.let { extractFullBodyText(it) }.orEmpty())
        val fullBody = extractedBody.ifBlank { snippet }

        return GmailMessageSummary(
            id = id,
            subject = subject,
            from = from,
            date = date,
            snippet = snippet,
            fullBody = fullBody,
            sentMillis = json.optString("internalDate").toLongOrNull()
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

    /** Newsletters pad their preview with characters that cannot be seen. In a note they are a hole. Within words they stay: some scripts need them. */
    internal fun withoutInvisibleText(text: String): String = text
        .replace(Regex("&(?:zwnj|zwj|shy|#8203|#8204|#8205|#847|#173|#65279);"), "")
        .replace(Regex("(?<!\\S)$INVISIBLE+|$INVISIBLE+(?!\\S)"), "")
        .replace(Regex("[ \\t\\u00A0\\u2007]+"), " ")
        .lines().joinToString("\n") { it.trim() }
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()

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
