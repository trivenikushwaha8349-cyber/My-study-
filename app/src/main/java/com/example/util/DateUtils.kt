package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.max

object DateUtils {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val displayFormat: SimpleDateFormat
        get() = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    private val shortDisplayFormat: SimpleDateFormat
        get() = SimpleDateFormat("dd MMM", Locale.getDefault())

    private val monthYearFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    private val dayOfWeekFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE", Locale.getDefault())

    fun todayDateString(): String = isoFormat.format(Date())

    fun parseDate(dateStr: String): Date? {
        return try {
            isoFormat.parse(dateStr)
        } catch (_: Exception) {
            null
        }
    }

    fun addDays(dateStr: String, days: Int): String {
        val base = parseDate(dateStr) ?: Date()
        val cal = Calendar.getInstance().apply {
            time = base
            add(Calendar.DAY_OF_YEAR, days)
        }
        return isoFormat.format(cal.time)
    }

    fun daysBetween(startStr: String, endStr: String): Long {
        val start = parseDate(startStr) ?: return 0L
        val end = parseDate(endStr) ?: return 0L
        val diff = end.time - start.time
        return TimeUnit.MILLISECONDS.toDays(diff)
    }

    fun daysRemainingFromToday(targetDateStr: String): Long {
        val today = todayDateString()
        return max(0L, daysBetween(today, targetDateStr))
    }

    fun formatDisplayDate(dateStr: String): String {
        val parsed = parseDate(dateStr) ?: return dateStr
        return displayFormat.format(parsed)
    }

    fun formatShortDate(dateStr: String): String {
        val parsed = parseDate(dateStr) ?: return dateStr
        return shortDisplayFormat.format(parsed)
    }

    fun formatDayOfWeek(dateStr: String): String {
        val parsed = parseDate(dateStr) ?: return ""
        return dayOfWeekFormat.format(parsed)
    }

    fun monthYearTitle(year: Int, monthZeroIndexed: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat.format(cal.time)
    }

    fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun buildMonthGrid(year: Int, monthZeroIndexed: Int): List<String?> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val result = mutableListOf<String?>()
        repeat(firstDayOfWeek) { result.add(null) }
        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            result.add(isoFormat.format(cal.time))
        }
        while (result.size % 7 != 0) {
            result.add(null)
        }
        return result
    }

    fun lastNDays(n: Int): List<String> {
        val today = todayDateString()
        return (-(n - 1)..0).map { offset -> addDays(today, offset) }
    }

    fun currentYearMonthPrefix(): String {
        return todayDateString().take(7)
    }

    fun computeDurationDays(startDate: String, endDate: String): Long {
        return max(1L, daysBetween(startDate, endDate))
    }

    fun formatMinutesAsHoursMinutes(totalMinutes: Long): String {
        val hrs = totalMinutes / 60
        val mins = totalMinutes % 60
        return if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
    }

    fun formatSecondsAsTimer(totalSeconds: Long): String {
        val hrs = totalSeconds / 3600
        val mins = (totalSeconds % 3600) / 60
        val secs = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    }
}
