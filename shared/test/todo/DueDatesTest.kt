package com.vlad.neborak.waypoint.todo

import kotlin.test.Test
import kotlin.test.assertEquals

class DueDatesTest {
    @Test
    fun `epoch day zero is 1 January 1970`() {
        assertEquals(CalendarDate(1970, 1, 1), DueDates.toCalendarDate(0))
        assertEquals(0, DueDates.toEpochDay(CalendarDate(1970, 1, 1)))
    }

    @Test
    fun `known dates convert both ways`() {
        val known = mapOf(
            20_801L to CalendarDate(2026, 12, 14),
            11_016L to CalendarDate(2000, 2, 29),
            -1L to CalendarDate(1969, 12, 31),
            19_782L to CalendarDate(2024, 2, 29),
        )
        known.forEach { (epochDay, date) ->
            assertEquals(date, DueDates.toCalendarDate(epochDay), "epoch day $epochDay")
            assertEquals(epochDay, DueDates.toEpochDay(date), "date $date")
        }
    }

    @Test
    fun `every day of several years round-trips`() {
        for (epochDay in -800L..40_000L) {
            assertEquals(epochDay, DueDates.toEpochDay(DueDates.toCalendarDate(epochDay)))
        }
    }

    @Test
    fun `picker timestamps map to the day they fall on`() {
        val millis = DueDates.utcMillisFromEpochDay(20_801)
        assertEquals(20_801, DueDates.epochDayFromUtcMillis(millis))
        assertEquals(20_801, DueDates.epochDayFromUtcMillis(millis + 86_399_999))
        assertEquals(-1, DueDates.epochDayFromUtcMillis(-1))
    }

    @Test
    fun `dates are formatted with a short month name`() {
        assertEquals("Dec 14, 2026", DueDates.format(20_801))
        assertEquals("Jan 1, 1970", DueDates.format(0))
    }
}
