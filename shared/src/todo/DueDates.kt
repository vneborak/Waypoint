package com.vlad.neborak.waypoint.todo

/** A calendar date with no time zone, used to show due dates. */
data class CalendarDate(val year: Int, val month: Int, val day: Int)

/** Converts between epoch days (days since 1970-01-01) and calendar dates, and formats them. */
object DueDates {
    private const val MILLIS_PER_DAY = 86_400_000L
    private val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    /** The calendar date of [epochDay] in the proleptic Gregorian calendar. */
    fun toCalendarDate(epochDay: Long): CalendarDate {
        // Howard Hinnant's civil_from_days algorithm.
        val z = epochDay + 719_468
        val era = (if (z >= 0) z else z - 146_096) / 146_097
        val dayOfEra = z - era * 146_097
        val yearOfEra = (dayOfEra - dayOfEra / 1_460 + dayOfEra / 36_524 - dayOfEra / 146_096) / 365
        val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
        val shiftedMonth = (5 * dayOfYear + 2) / 153
        val day = (dayOfYear - (153 * shiftedMonth + 2) / 5 + 1).toInt()
        val month = (if (shiftedMonth < 10) shiftedMonth + 3 else shiftedMonth - 9).toInt()
        val year = (yearOfEra + era * 400 + if (month <= 2) 1 else 0).toInt()
        return CalendarDate(year, month, day)
    }

    /** The epoch day of a calendar date. */
    fun toEpochDay(date: CalendarDate): Long {
        // Howard Hinnant's days_from_civil algorithm.
        val year = (if (date.month <= 2) date.year - 1 else date.year).toLong()
        val era = (if (year >= 0) year else year - 399) / 400
        val yearOfEra = year - era * 400
        val shiftedMonth = if (date.month > 2) date.month - 3 else date.month + 9
        val dayOfYear = (153 * shiftedMonth + 2) / 5 + date.day - 1
        val dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear
        return era * 146_097 + dayOfEra - 719_468
    }

    /** The epoch day a UTC timestamp falls on. Material3's date picker reports dates this way. */
    fun epochDayFromUtcMillis(millis: Long): Long = millis.floorDiv(MILLIS_PER_DAY)

    /** Midnight UTC of [epochDay], the form Material3's date picker expects. */
    fun utcMillisFromEpochDay(epochDay: Long): Long = epochDay * MILLIS_PER_DAY

    /** For example "Dec 14, 2026". */
    fun format(epochDay: Long): String {
        val date = toCalendarDate(epochDay)
        return "${monthNames[date.month - 1]} ${date.day}, ${date.year}"
    }
}
