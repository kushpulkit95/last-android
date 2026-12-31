package com.pulkit.last.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import java.time.temporal.TemporalAdjusters.previousOrSame

// One projection per activity and recorded date, without log IDs, notes or zones.
internal data class DailyLogs(
    val activityId: String,
    val recordedDate: String,
    val latestMillis: Long,
    val count: Int
)

internal data class ActivityStats(
    val latestMillis: Long? = null,
    val latestRecordedDate: LocalDate? = null,
    val elapsedDays: Long? = null,
    val weekCount: Int = 0,
    val monthCount: Int = 0,
    val totalCount: Int = 0,
    val averageDays: Double? = null
)

internal fun calculateStats(days: List<DailyLogs>, today: LocalDate): ActivityStats {
    if (days.isEmpty()) return ActivityStats()
    val monday = today.with(previousOrSame(DayOfWeek.MONDAY))
    val nextMonday = monday.plusWeeks(1)
    val month = today.withDayOfMonth(1)
    val nextMonth = month.plusMonths(1)
    var weekly = 0
    var monthly = 0
    var total = 0
    val dates = sortedSetOf<LocalDate>()
    var latest = days.first()
    for (day in days) {
        val date = LocalDate.parse(day.recordedDate)
        dates.add(date)
        total += day.count
        if (date >= monday && date < nextMonday) weekly += day.count
        if (date >= month && date < nextMonth) monthly += day.count
        if (day.latestMillis > latest.latestMillis ||
            (day.latestMillis == latest.latestMillis && day.recordedDate > latest.recordedDate)
        ) latest = day
    }
    val lastDate = LocalDate.parse(latest.recordedDate)
    // Consecutive gaps sum to the span between the first and last distinct dates.
    val average = if (dates.size < 2) null
        else DAYS.between(dates.first(), dates.last()).toDouble() / (dates.size - 1)
    return ActivityStats(
        latest.latestMillis, lastDate, DAYS.between(lastDate, today).coerceAtLeast(0),
        weekly, monthly, total, average
    )
}
