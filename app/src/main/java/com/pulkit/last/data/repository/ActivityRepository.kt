package com.pulkit.last.data.repository

import com.pulkit.last.data.local.ActivityDao
import com.pulkit.last.data.local.ActivityEntity
import com.pulkit.last.data.local.ActivityLogEntity
import com.pulkit.last.domain.InvalidLogTime
import com.pulkit.last.domain.LogInput
import com.pulkit.last.domain.calculateStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit.MINUTES
import java.util.UUID

internal data class ActivityInput(
    val name: String,
    val iconKey: String,
    val colorKey: String,
    val interval: String = ""
) {
    val invalidName get() = name.isBlank()
    val days get() = interval.trim().takeIf { it.all { c -> c in '0'..'9' } }
        ?.toIntOrNull()?.takeIf { it > 0 }
    val invalidInterval get() = interval.isNotBlank() && days == null

    fun validate() {
        require(!invalidName && !invalidInterval)
    }
}

internal fun ActivityLogEntity.asInput(): LogInput {
    val time = Instant.ofEpochMilli(occurredAt).atZone(ZoneId.of(recordedZoneId))
    val local = LocalDate.parse(recordedDate).atTime(time.toLocalTime().truncatedTo(MINUTES))
    return LogInput(local, time.zone, note.orEmpty(), time.offset)
}

internal class ActivityRepository(
    private val dao: ActivityDao,
    private val clock: Clock = Clock.systemUTC(),
    private val mutations: com.pulkit.last.backup.Session = com.pulkit.last.backup.Session(),
    private val changed: (String) -> Unit = {},
    private val zone: () -> ZoneId = { ZoneId.systemDefault() }
) {
    // Presentation failure must never turn a committed write into a retry.
    private fun committed(id: String) { runCatching { changed(id) } }

    fun observe(archived: Boolean = false) = dao.observe(archived)

    fun today(inZone: ZoneId = zone()): LocalDate = clock.instant().atZone(inZone).toLocalDate()

    fun newLogInput(): LogInput {
        val now = clock.instant().atZone(zone())
        return LogInput(now.toLocalDateTime().truncatedTo(MINUTES), now.zone, offset = now.offset)
    }

    fun calendarActivities() = dao.calendarActivities()
    fun calendarMarks(month: java.time.YearMonth) =
        dao.calendarMarks(month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString())
    fun calendarEntries(date: LocalDate) = dao.calendarEntries(date.toString())

    fun observeActivity(id: String) = dao.observeActivity(id)
    fun observeLogs(activityId: String) = dao.observeLogs(activityId)

    suspend fun statsFor(id: String, date: LocalDate) = calculateStats(dao.daysFor(id), date)

    fun observeStats(today: Flow<LocalDate>) = combine(dao.observeDays(), today) { rows, date ->
        rows.groupBy { it.activityId }.mapValues { calculateStats(it.value, date) }
    }.flowOn(Dispatchers.Default)

    suspend fun log(activityId: String, occurrence: Instant = clock.instant()): String {
        require(!occurrence.isAfter(clock.instant())) { "Future log time" }
        return insertLog(activityId, occurrence.atZone(zone()), null)
    }

    suspend fun log(activityId: String, input: LogInput): String =
        insertLog(activityId, input.resolve(clock.instant()), input.trimmedNote)

    internal suspend fun guardedQuickLog(activityId: String, feedback: () -> Unit,
        stillValid: () -> Boolean, validate: suspend () -> Unit) =
        insertLog(activityId, clock.instant().atZone(zone()), null, validate, feedback, stillValid)

    private suspend fun insertLog(activityId: String, local: ZonedDateTime, note: String?,
        validate: suspend () -> Unit = {}, feedback: () -> Unit = {}, stillValid: () -> Boolean = { true }): String {
        val log = ActivityLogEntity(
            id = UUID.randomUUID().toString(),
            activityId = activityId,
            occurredAt = local.toInstant().toEpochMilli(),
            recordedDate = local.toLocalDate().toString(),
            recordedZoneId = local.zone.id,
            note = note
        )
        mutations.write {
            validate()
            require(log.occurredAt <= clock.millis())
            dao.logIfActive(log, stillValid)
            runCatching(feedback)
            committed(activityId)
        }
        return log.id
    }

    suspend fun editLog(original: ActivityLogEntity, input: LogInput): Boolean {
        require(input.zone.id == original.recordedZoneId)
        val now = clock.instant()
        val resolved = input.resolve(now)
        val previous = original.asInput()
        // Do not lose sub-minute precision when editing only a note.
        val millis = if (input.local == previous.local && resolved.offset == previous.offset) {
            original.occurredAt
        } else resolved.toInstant().toEpochMilli()
        if (millis > now.toEpochMilli()) throw InvalidLogTime("Future log time")
        return mutations.write { dao.editLog(original.id, original.activityId, original.recordedZoneId,
            millis, resolved.toLocalDate().toString(), input.trimmedNote) == 1 }.also { if (it) committed(original.activityId) }
    }

    suspend fun deleteLog(logId: String): Boolean = mutations.write {
        val owner = dao.owner(logId) ?: return@write false
        (dao.deleteLog(logId) == 1).also { if (it) committed(owner) }
    }

    suspend fun create(input: ActivityInput): String {
        input.validate()
        val id = UUID.randomUUID().toString()
        mutations.write { dao.insert(ActivityEntity(id, input.name.trim(), input.iconKey, input.colorKey,
            input.days, clock.millis())) }
        committed(id)
        return id
    }

    suspend fun edit(id: String, input: ActivityInput) {
        input.validate()
        mutations.write { check(dao.edit(id, input.name.trim(), input.iconKey, input.colorKey, input.days) == 1) }
        committed(id)
    }

    suspend fun setArchived(id: String, archived: Boolean) {
        mutations.write { check(dao.setArchived(id, archived) == 1) }
        committed(id)
    }

    suspend fun delete(id: String) {
        mutations.write { check(dao.delete(id) == 1) }
        committed(id)
    }
}
