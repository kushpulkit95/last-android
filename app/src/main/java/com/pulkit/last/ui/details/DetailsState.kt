package com.pulkit.last.ui.details

import com.pulkit.last.data.local.ActivityEntity
import com.pulkit.last.data.local.ActivityLogEntity
import com.pulkit.last.data.repository.ActivityRepository
import com.pulkit.last.domain.*
import com.pulkit.last.ui.log.HistoryDay
import com.pulkit.last.ui.log.groupHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import java.time.LocalDate

internal data class DetailsState(
    val activity: ActivityEntity?,
    val days: List<HistoryDay>,
    val stats: ActivityStats,
    val last: ActivityLogEntity?
) {
    val recent = days.take(3)
}

internal fun detailsState(row: ActivityEntity?, entries: List<ActivityLogEntity>, today: LocalDate): DetailsState {
    val days = groupHistory(entries)
    val counts = days.map { day ->
        val latest = day.entries.first()
        DailyLogs(latest.activityId, day.date.toString(), latest.occurredAt, day.entries.size)
    }
    val stats = calculateStats(counts, today)
    val last = days.find { it.date == stats.latestRecordedDate }?.entries?.first()
    return DetailsState(row, days, stats, last)
}

internal fun observeDetails(repository: ActivityRepository, id: String, today: Flow<LocalDate>) =
    combine(repository.observeActivity(id), repository.observeLogs(id), today, ::detailsState)
        .flowOn(Dispatchers.Default)

internal fun duration(days: Long) = "$days " + if (days == 1L) "day" else "days"

internal fun intervalStatus(interval: Int?, elapsed: Long?): String? = when {
    interval == null -> null
    elapsed == null -> "Starts with your first log"
    elapsed < interval -> "${duration(interval - elapsed)} remaining"
    elapsed == interval.toLong() -> "Due today"
    else -> "Overdue by ${duration(elapsed - interval)}"
}
