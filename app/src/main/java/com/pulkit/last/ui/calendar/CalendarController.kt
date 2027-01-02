package com.pulkit.last.ui.calendar

import com.pulkit.last.data.local.*
import com.pulkit.last.data.repository.ActivityRepository
import com.pulkit.last.ui.components.IconRegistry
import com.pulkit.last.ui.home.ActivitySummary
import com.pulkit.last.ui.theme.ActivityColor
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.time.LocalDate
import java.time.YearMonth

internal data class CalendarFilter(val ids: Set<String>? = null, val archived: Boolean = false) {
    fun matches(row: ActivityEntity) = (archived || !row.archived) && (ids == null || row.id in ids)
    fun reconcile(rows: List<ActivityEntity>) = copy(ids = ids?.intersect(rows.map { it.id }.toSet()))
    fun toggle(id: String): CalendarFilter {
        val current = ids.orEmpty()
        return copy(ids = if (id in current) current - id else current + id)
    }
}

internal fun monthCells(month: YearMonth): List<LocalDate?> {
    val offset = month.atDay(1).dayOfWeek.value - 1
    return List((offset + month.lengthOfMonth() + 6) / 7 * 7) { index ->
        (index - offset + 1).takeIf { it in 1..month.lengthOfMonth() }?.let(month::atDay)
    }
}

internal fun ActivityEntity.summary() = ActivitySummary(name, IconRegistry.activityKey(iconKey),
    ActivityColor.fromKey(colorKey), null, 0, id, preferredIntervalDays)

internal data class Indicators(val ids: List<String>) {
    val visible = ids.take(3)
    val extra = ids.size - visible.size
}

internal fun indicators(marks: List<CalendarMark>, eligible: Set<String>) =
    marks.filter { it.activityId in eligible }.groupBy({ LocalDate.parse(it.recordedDate) }, { it.activityId })
        .mapValues { Indicators(it.value.distinct().sorted()) }

internal data class CalendarState(
    val date: LocalDate,
    val today: LocalDate,
    val filter: CalendarFilter,
    val activities: Map<String, ActivityEntity>,
    val dots: Map<LocalDate, Indicators>,
    val entries: List<ActivityLogEntity>,
    val hidden: Boolean,
    val failed: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
internal class CalendarController(
    repository: ActivityRepository,
    private val today: StateFlow<LocalDate>,
    scope: CoroutineScope
) {
    private val selection = MutableStateFlow<LocalDate?>(null)
    private val filters = MutableStateFlow(CalendarFilter())
    private val retry = MutableStateFlow(0)
    private val dates = combine(selection, today) { selected, now -> selected ?: now }.distinctUntilChanged()

    val state = retry.flatMapLatest {
        val activities = repository.calendarActivities().onEach { rows ->
            filters.update { it.reconcile(rows) }
        }
        dates.map { YearMonth.from(it) }.distinctUntilChanged().flatMapLatest { month ->
            val day = dates.filter { YearMonth.from(it) == month }.flatMapLatest { date ->
                repository.calendarEntries(date).map { date to it }
            }
            combine(activities, repository.calendarMarks(month), day, filters, today) {
                    rows, marks, (date, logs), filter, now ->
                val eligible = rows.filter(filter::matches).mapTo(hashSetOf()) { it.id }
                val visible = logs.filter { it.activityId in eligible }
                CalendarState(date, now, filter, rows.associateBy { it.id },
                    indicators(marks, eligible), visible, visible.size < logs.size)
            }
        }.catch {
            emit(CalendarState(today.value, today.value, filters.value, emptyMap(), emptyMap(), emptyList(), false, true))
        }
    }.flowOn(Dispatchers.Default).stateIn(scope, SharingStarted.WhileSubscribed(5000), null)

    fun select(date: LocalDate?) { selection.value = date }
    fun move(months: Long) = selection.update { (it ?: today.value).plusMonths(months) }
    fun filter(value: CalendarFilter) { filters.value = value }
    fun reload() { retry.value++ }
}
