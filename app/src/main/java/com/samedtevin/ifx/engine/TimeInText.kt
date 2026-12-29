package com.samedtevin.ifx.engine

import java.util.Locale

/** The clock time that a step names in words, as in "Every day at 02:21 AM". It has to be the time at which the Spark runs. */
internal object TimeInText {
    // Not the start of a date like 12.10.2026. A set must not start with ":", Android would read it as the name of a class.
    private val TIME = Regex("""(?<![\d.:])(\d{1,2})[.:](\d{2})(?!\d|[.:]\d)(?:\s?([AaPp])[Mm]\b)?""")

    /** The time just as it is written in [text], or null. */
    fun written(text: String): String? = find(text)?.value

    /** [written] as the engine wants it, like "02:21 AM". A bare "8:30" stays in the same half of the day as [current]. */
    fun clockTime(written: String, current: String): String? {
        val (hourText, minute, half) = find(written)?.destructured ?: return null
        val hour = hourText.toInt()
        val isAfternoon = when {
            half.isNotEmpty() -> half.equals("p", ignoreCase = true)
            hourText.length == 1 && hour > 0 -> current.trim().endsWith("PM", ignoreCase = true)
            else -> hour >= 12
        }
        return format12(hour % 12 + if (isAfternoon) 12 else 0, minute.toInt())
    }

    /** [text] with the time it names changed to [time], written the same way as before. */
    fun withTime(text: String, time: String): String {
        val old = find(text) ?: return text
        val (hour, minute) = IfxWorkflowEngine.parseHourMinute(time) ?: return text
        val new = if (old.groupValues[3].isEmpty()) String.format(Locale.ENGLISH, "%02d:%02d", hour, minute) else format12(hour, minute)
        return text.replaceRange(old.range, new)
    }

    /** [text] with its time changed from [from] to [to]. A text that names another time stays as it is. */
    fun moved(text: String, from: String, to: String): String {
        val named = written(text)?.let { clockTime(it, from) } ?: return text
        val isSame = IfxWorkflowEngine.parseHourMinute(named) == IfxWorkflowEngine.parseHourMinute(from)
        return if (isSame) withTime(text, to) else text
    }

    private fun find(text: String): MatchResult? = TIME.findAll(text).firstOrNull {
        val hour = it.groupValues[1].toInt()
        it.groupValues[2].toInt() < 60 && if (it.groupValues[3].isEmpty()) hour < 24 else hour in 1..12
    }

    private fun format12(hour: Int, minute: Int): String =
        String.format(Locale.ENGLISH, "%02d:%02d %s", (hour + 11) % 12 + 1, minute, if (hour < 12) "AM" else "PM")
}
