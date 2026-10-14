package com.unes.projecttracker.ui.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Expense dates are stored as epoch days (date-only, no zone). All formatting and
 * calendar math here is done in UTC so an epoch day always maps to the same date.
 */
object DateUtils {
    private const val MILLIS_PER_DAY = 86_400_000L
    private val UTC: TimeZone = TimeZone.getTimeZone("UTC")

    fun todayEpochDay(
        nowMillis: Long = System.currentTimeMillis(),
        zone: TimeZone = TimeZone.getDefault()
    ): Long {
        return Math.floorDiv(nowMillis + zone.getOffset(nowMillis), MILLIS_PER_DAY)
    }

    fun getCurrentEpochDay(): Long = todayEpochDay()

    fun epochDayToMillis(epochDay: Long): Long = epochDay * MILLIS_PER_DAY

    fun millisToEpochDay(millis: Long): Long = Math.floorDiv(millis, MILLIS_PER_DAY)

    private fun calendarOf(epochDay: Long): Calendar =
        Calendar.getInstance(UTC).apply { timeInMillis = epochDayToMillis(epochDay) }

    private fun Calendar.toEpochDay(): Long = millisToEpochDay(timeInMillis)

    fun year(epochDay: Long): Int = calendarOf(epochDay).get(Calendar.YEAR)

    /** Monday-based week start. Epoch day 0 (1970-01-01) was a Thursday. */
    fun weekStart(epochDay: Long): Long = epochDay - Math.floorMod(epochDay + 3, 7L)

    fun monthStart(epochDay: Long): Long =
        calendarOf(epochDay).apply { set(Calendar.DAY_OF_MONTH, 1) }.toEpochDay()

    fun addMonths(epochDay: Long, months: Int): Long =
        calendarOf(epochDay).apply { add(Calendar.MONTH, months) }.toEpochDay()

    fun yearStart(epochDay: Long): Long =
        calendarOf(epochDay).apply { set(Calendar.DAY_OF_YEAR, 1) }.toEpochDay()

    fun addYears(epochDay: Long, years: Int): Long =
        calendarOf(epochDay).apply { add(Calendar.YEAR, years) }.toEpochDay()

    private fun format(epochDay: Long, pattern: String, locale: Locale = Locale.getDefault()): String =
        SimpleDateFormat(pattern, locale).apply { timeZone = UTC }.format(Date(epochDayToMillis(epochDay)))

    /** "Today", "Yesterday", otherwise "Oct 12, 2026". */
    fun formatDate(epochDay: Long, locale: Locale = Locale.getDefault()): String {
        val today = todayEpochDay()
        return when (epochDay) {
            today -> "Today"
            today - 1 -> "Yesterday"
            else -> format(epochDay, "MMM d, yyyy", locale)
        }
    }

    /** List section header: "Today", "Yesterday", "Mon, Oct 12" (year added when not this year). */
    fun formatDayHeader(epochDay: Long): String {
        val today = todayEpochDay()
        return when (epochDay) {
            today -> "Today"
            today - 1 -> "Yesterday"
            else -> if (year(epochDay) == year(today)) format(epochDay, "EEE, MMM d") else format(epochDay, "EEE, MMM d, yyyy")
        }
    }

    fun formatShortDate(epochDay: Long): String {
        return if (year(epochDay) == year(todayEpochDay())) format(epochDay, "MMM d") else format(epochDay, "MMM d, yyyy")
    }

    fun formatMonthYear(epochDay: Long): String = format(epochDay, "MMMM yyyy")

    fun formatShortMonth(epochDay: Long): String = format(epochDay, "MMM")

    fun formatShortMonthYear(epochDay: Long): String = format(epochDay, "MMM yy")

    fun formatIso(epochDay: Long): String = format(epochDay, "yyyy-MM-dd", Locale.US)

    fun formatDayOfMonth(epochDay: Long): String = format(epochDay, "d")
}
