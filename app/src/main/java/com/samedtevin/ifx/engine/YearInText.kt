package com.samedtevin.ifx.engine

import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

/** "January 8" in an email of December is in the next year. Models like to stay in the current one. */
internal object YearInText {
    /** Until then a date without a year can still be meant as one that is over: "the deadline was December 20". */
    private val LOOKING_BACK_MS = TimeUnit.DAYS.toMillis(90)

    /** [dateMillis] as a model has read it in [text], which was written at [writtenMillis]. */
    fun corrected(dateMillis: Long, text: String, writtenMillis: Long): Long =
        if (isWritten(dateMillis, text)) dateMillis else next(dateMillis, writtenMillis)

    /** The same day and time in the first year in which it is not long over. */
    fun next(dateMillis: Long, writtenMillis: Long): Long {
        val date = Calendar.getInstance().apply { timeInMillis = dateMillis }
        while (date.timeInMillis < writtenMillis - LOOKING_BACK_MS) date.add(Calendar.YEAR, 1)
        return date.timeInMillis
    }

    /** Whether the year stands next to that day, as in "January 8, 2026", "08.01.26" or "2026-01-08". A year somewhere else means nothing. */
    fun isWritten(dateMillis: Long, text: String): Boolean {
        val date = Calendar.getInstance().apply { timeInMillis = dateMillis }
        val day = "0?${date.get(Calendar.DAY_OF_MONTH)}"
        val month = "0?${date.get(Calendar.MONTH) + 1}"
        val year = date.get(Calendar.YEAR)
        val short = "%02d".format(Locale.ENGLISH, year % 100)
        val gap = "[^0-9\\n©]"
        val digits = text.map { if (it.isDigit()) '0' + Character.digit(it, 10) else it }.joinToString("")
        return listOf(
            "$day$gap{1,20}(?:[0-9]{1,2}$gap{1,20})?$year",
            "$year$gap{1,3}$month$gap{1,3}$day",
            "(?:$day[./\\-]$month|$month[./\\-]$day)[./\\-]$short"
        ).any { Regex("(?<![0-9])(?:$it)(?![0-9])").containsMatchIn(digits) }
    }
}
