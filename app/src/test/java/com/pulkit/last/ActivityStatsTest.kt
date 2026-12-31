package com.pulkit.last

import com.pulkit.last.domain.DailyLogs
import com.pulkit.last.domain.calculateStats
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ActivityStatsTest {
    private fun day(iso: String, count: Int = 1, millis: Long = LocalDate.parse(iso).toEpochDay() * 86400000) =
        DailyLogs("a", iso, millis, count)

    private fun stats(today: String, vararg days: DailyLogs) =
        calculateStats(days.toList(), LocalDate.parse(today))

    @Test fun neverLoggedHasNoCounterOrAverage() {
        val s = stats("2024-01-01")
        assertNull(s.latestMillis)
        assertNull(s.latestRecordedDate)
        assertNull(s.elapsedDays)
        assertNull(s.averageDays)
        assertEquals(0, s.totalCount)
        assertEquals(0, s.weekCount)
        assertEquals(0, s.monthCount)
    }

    @Test fun calendarMidnightChangesZeroToOneWithoutWaiting24Hours() {
        val before = day("2024-02-29", millis = 1709251199999L)
        assertEquals(0L, stats("2024-02-29", before).elapsedDays)
        val after = stats("2024-03-01", before)
        assertEquals(1L, after.elapsedDays)
        assertEquals(0, after.monthCount)
        assertEquals(1, after.weekCount)
        assertEquals(1709251199999L, after.latestMillis)
    }

    @Test fun leapYearAndLongIntervals() {
        assertEquals(2L, stats("2024-03-01", day("2024-02-28")).elapsedDays)
        assertEquals(366L, stats("2025-01-01", day("2024-01-01")).elapsedDays)
        assertEquals(100L, stats("2024-04-10", day("2024-01-01")).elapsedDays)
    }

    @Test fun sundayAndMondayCrossTheYearWithoutSplittingAWeek() {
        val rows = arrayOf(day("2024-12-29", 5), day("2024-12-30", 2),
            day("2024-12-31"), day("2025-01-01", 3), day("2025-01-05"))
        val sunday = stats("2025-01-05", *rows)
        assertEquals(7, sunday.weekCount)
        assertEquals(4, sunday.monthCount)
        assertEquals(12, sunday.totalCount)
        assertEquals(0, stats("2025-01-06", *rows).weekCount)
    }

    @Test fun distinctDatesGiveAnUnroundedMean() {
        val s = stats("2024-03-10", day("2024-03-04", 4), day("2024-03-01", 2),
            day("2024-03-06"), day("2024-03-04"))
        assertEquals(2.5, s.averageDays!!, 0.0)
        assertEquals(8, s.monthCount)
        assertEquals(6, s.weekCount)
        assertNull(stats("2024-03-10", day("2024-03-10", 12)).averageDays)
    }

    @Test fun travelUsesDateOfLatestInstantAndClampsNegativeElapsed() {
        val east = day("2024-04-02", millis = 1000L)
        val west = day("2024-04-01", millis = 2000L)
        assertEquals(0L, stats("2024-04-01", east).elapsedDays)
        val s = stats("2024-04-02", west, east)
        assertEquals(2000L, s.latestMillis)
        assertEquals(LocalDate.parse("2024-04-01"), s.latestRecordedDate)
        assertEquals(1L, s.elapsedDays)
    }
}
