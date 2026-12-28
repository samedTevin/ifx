package com.samedtevin.ifx.ai

import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.engine.IfxWorkflowEngine
import com.samedtevin.ifx.engine.formatRuleDate
import com.samedtevin.ifx.engine.parseRuleDate
import com.samedtevin.ifx.home.ui.IfxText
import com.samedtevin.ifx.home.ui.SparkEditableParam
import com.samedtevin.ifx.home.ui.SparkParamType
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

/** When a new Spark runs, as far as the user said so. */
internal class SparkTiming(val time: String?, val day: String?) {
    val isOnce = time != null && parseRuleDate(day) != null

    val params: List<SparkEditableParam>
        get() = listOfNotNull(
            time?.let { SparkEditableParam(key = "time", label = "Time", value = it, type = SparkParamType.TIME) },
            day?.let { SparkEditableParam(key = "repeat", label = "Repeat", value = it, type = SparkParamType.DAY) }
        )

    /** "In 1 minute" or "tomorrow" is wrong when it is read later. The date is shown next to it. */
    fun triggerTitle(written: String, language: AppLanguage): String =
        if (isOnce) IfxText.ONCE_AT.of(language, time.orEmpty()) else written

    companion object {
        private val REPEATING = listOf(
            "Daily", "Weekdays", "Weekends", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
        )
        private val LOOSE_TIME = Regex("""(\d{1,2})(?:[:.](\d{2}))?\s*([AaPp])?\.?(?:[Mm]\.?)?""")
        private val IN_A_WHILE = Regex(
            """(?<!\d)(\d{1,3})\s*(dk|dakika|min|mins|minutes?|saat|hours?)\s*(?:sonra\p{L}*|later|from now)|\bin\s+(\d{1,3}|an?)\s*(min|mins|minutes?|hours?)\b""",
            RegexOption.IGNORE_CASE
        )

        /** For the instructions of a model, which does not know what time it is. */
        fun now(nowMillis: Long = System.currentTimeMillis()): String =
            SimpleDateFormat("EEEE, MMM d, yyyy, hh:mm a", Locale.ENGLISH).format(Date(nowMillis))

        const val RULES =
            "\"time\", \"inMinutes\" and \"day\" say when the Spark runs. A time counted from now (\"in 1 minute\", \"5 dk sonra\", " +
                "\"half an hour from now\") goes into \"inMinutes\" as a number, with \"time\" and \"day\" null. " +
                "Otherwise \"time\" is the clock time, like \"07:30 AM\". \"day\" is one of Daily, Weekdays, Weekends, Monday, Tuesday, Wednesday, Thursday, Friday, Saturday, Sunday " +
                "if it repeats, or a date like \"Dec 14, 2026\" if it is for one day only (today, tonight, tomorrow, a date, once). " +
                "If they do not say which days, \"day\" is null. Never make up a time that they did not mention. " +
                "A Spark that runs before the events in the user's calendar (\"before my meetings\", \"toplantılarımdan 10 dk önce\") has \"triggerIcon\" CALENDAR_EVENT, " +
                "\"minutesBefore\" (15 if they do not say how long before), \"time\" null, and only notifications or notes as actions. " +
                "For every other Spark \"minutesBefore\" is null."

        fun from(json: JSONObject, nowMillis: Long): SparkTiming {
            val minutes = json.optDouble("inMinutes", 0.0)
            if (minutes > 0) return inMinutes(minutes, nowMillis)
            val time = clockTime(json.optString("time"))
            val written = json.optString("day").trim()
            val day = REPEATING.firstOrNull { it.equals(written, ignoreCase = true) }
                ?: parseRuleDate(written)?.let { formatRuleDate(upcoming(it, nowMillis)) }
            return SparkTiming(time ?: "09:00 AM".takeIf { day != null }, day)
        }

        /** At the end of the year, "January 3" is in the next one. Models like to stay in the current year. */
        private fun upcoming(date: Calendar, nowMillis: Long): Long {
            val today = parseRuleDate(formatRuleDate(nowMillis))
            if (date.before(today)) date.add(Calendar.YEAR, 1)
            return date.timeInMillis
        }

        /** Without a model: only "in 5 minutes" and the like, in English and Turkish. */
        fun fromWords(prompt: String, nowMillis: Long): SparkTiming? {
            val found = IN_A_WHILE.find(prompt)?.groupValues ?: return null
            val number = found[1].ifEmpty { found[3] }.let { it.toIntOrNull() ?: 1 }
            val unit = found[2].ifEmpty { found[4] }.lowercase()
            return inMinutes(if (unit == "saat" || unit.startsWith("hour")) number * 60.0 else number.toDouble(), nowMillis)
        }

        /** Alarms are set to the minute, so it is the minute nearest to that moment, but never the current one. */
        private fun inMinutes(minutes: Double, nowMillis: Long): SparkTiming {
            val target = nowMillis + (minutes.coerceIn(1.0, 366 * 24 * 60.0) * 60_000).roundToLong()
            val minute = (target + 30_000L) / 60_000L * 60_000L
            return SparkTiming(SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date(minute)), formatRuleDate(minute))
        }

        /** "9 pm", "21:00" or "9.30 PM" as the engine wants it: "09:30 PM". */
        private fun clockTime(raw: String): String? {
            val (hour, minute, half) = LOOSE_TIME.matchEntire(raw.trim())?.destructured ?: return null
            val suffix = if (half.isEmpty() || hour.toInt() > 12) "" else " ${half.uppercase()}M"
            val (h, m) = IfxWorkflowEngine.parseHourMinute("$hour:${minute.ifEmpty { "00" }}$suffix") ?: return null
            return String.format(Locale.ENGLISH, "%02d:%02d %s", (h + 11) % 12 + 1, m, if (h < 12) "AM" else "PM")
        }
    }
}
