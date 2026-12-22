package com.example.data

import java.util.Calendar
import java.util.Locale

/**
 * Pure-Kotlin Gregorian calendar date compatible with minSdk 24 (no java.time desugaring needed).
 */
data class CalendarDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<CalendarDate> {

    override fun compareTo(other: CalendarDate): Int {
        if (year != other.year) return year - other.year
        if (month != other.month) return month - other.month
        return day - other.day
    }

    fun toIso(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    /** 0 = Sunday, 1 = Monday, ..., 6 = Saturday */
    fun dayOfWeekIndex(): Int {
        val cal = toJavaCalendar()
        return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    val isSunday: Boolean get() = dayOfWeekIndex() == 0
    val isSaturday: Boolean get() = dayOfWeekIndex() == 6
    val isSecondSaturday: Boolean get() = isSaturday && day in 8..14

    val weekdayFull: String get() = WEEKDAY_FULL[dayOfWeekIndex()]
    val weekdayShort: String get() = WEEKDAY_SHORT[dayOfWeekIndex()]
    val weekdayMalayalam: String get() = WEEKDAY_MALAYALAM[dayOfWeekIndex()]
    val monthFull: String get() = MONTH_FULL[month - 1]
    val monthShort: String get() = MONTH_SHORT[month - 1]

    fun formatReadable(): String = "$weekdayFull, $day $monthFull $year"
    fun formatMedium(): String = "$day $monthShort $year"
    fun formatMonthYear(): String = "$monthFull $year"

    fun plusDays(days: Int): CalendarDate {
        val cal = toJavaCalendar()
        cal.add(Calendar.DAY_OF_MONTH, days)
        return fromJavaCalendar(cal)
    }

    fun minusDays(days: Int): CalendarDate = plusDays(-days)

    fun plusMonths(months: Int): CalendarDate {
        var newMonth = month + months
        var newYear = year
        while (newMonth > 12) {
            newMonth -= 12
            newYear += 1
        }
        while (newMonth < 1) {
            newMonth += 12
            newYear -= 1
        }
        val maxDay = lengthOfMonth(newYear, newMonth)
        return CalendarDate(newYear, newMonth, day.coerceAtMost(maxDay))
    }

    fun toEpochDay(): Long {
        // Howard Hinnant's civil-from-days inverse algorithm (UTC independent)
        val y = year.toLong() - if (month <= 2) 1L else 0L
        val era = (if (y >= 0L) y else y - 399L) / 400L
        val yoe = y - era * 400L
        val m = month.toLong()
        val doy = (153L * (if (m > 2L) m - 3L else m + 9L) + 2L) / 5L + day.toLong() - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146097L + doe - 719468L
    }

    fun daysUntil(other: CalendarDate): Long = other.toEpochDay() - toEpochDay()

    fun toJavaCalendar(hour: Int = 12, minute: Int = 0): Calendar =
        Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }

    companion object {
        val WEEKDAY_FULL = listOf(
            "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
        )
        val WEEKDAY_SHORT = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val WEEKDAY_INITIAL = listOf("S", "M", "T", "W", "T", "F", "S")
        val WEEKDAY_MALAYALAM = listOf(
            "ഞായർ", "തിങ്കൾ", "ചൊവ്വ", "ബുധൻ", "വ്യാഴം", "വെള്ളി", "ശനി"
        )
        val WEEKDAY_MALAYALAM_SHORT = listOf(
            "ഞാ", "തി", "ചൊ", "ബു", "വ്യാ", "വെ", "ശ"
        )
        val MONTH_FULL = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val MONTH_SHORT = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )

        fun today(): CalendarDate = fromJavaCalendar(Calendar.getInstance())

        fun fromJavaCalendar(cal: Calendar): CalendarDate = CalendarDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )

        fun parseIso(iso: String): CalendarDate? {
            val parts = iso.trim().split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12) return null
            if (d !in 1..lengthOfMonth(y, m)) return null
            return CalendarDate(y, m, d)
        }

        fun isLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

        fun lengthOfMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 30
        }

        fun firstDayOfMonth(year: Int, month: Int): CalendarDate = CalendarDate(year, month, 1)

        fun formatTime12Hour(hour: Int, minute: Int): String {
            val h = hour.coerceIn(0, 23)
            val m = minute.coerceIn(0, 59)
            val period = if (h < 12) "AM" else "PM"
            val h12 = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            return String.format(Locale.US, "%d:%02d %s", h12, m, period)
        }
    }
}
