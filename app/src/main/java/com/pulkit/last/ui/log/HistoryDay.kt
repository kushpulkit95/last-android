package com.pulkit.last.ui.log

import com.pulkit.last.data.local.ActivityLogEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun format(pattern: String) = DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)
private val dateFormat = format("dd MMM uuuu")
private val weekdayFormat = format("EEE")
private val fullDate = format("EEEE, d MMMM uuuu")
private val short12 = format("h:mm a")
private val short24 = format("HH:mm")
private val long12 = format("h:mm:ss a")
private val long24 = format("HH:mm:ss")

internal class HistoryDay(val date: LocalDate, val entries: List<ActivityLogEntity>) {
    val weekday = date.format(weekdayFormat).uppercase(Locale.ENGLISH)
    val label = date.format(dateFormat).uppercase(Locale.ENGLISH)
}

internal fun groupHistory(entries: List<ActivityLogEntity>) =
    entries.groupBy { LocalDate.parse(it.recordedDate) }.toSortedMap(reverseOrder())
        .map { (date, rows) ->
            HistoryDay(date, rows.sortedWith(compareByDescending<ActivityLogEntity> { it.occurredAt }
                .thenBy { it.id }))
        }

internal fun logCount(size: Int) =
    size.toString().padStart(2, '0') + if (size == 1) " LOG" else " LOGS"

internal fun ActivityLogEntity.exactTime(use24: Boolean): String =
    Instant.ofEpochMilli(occurredAt).atZone(ZoneId.of(recordedZoneId))
        .format(if (use24) long24 else long12)

internal fun ActivityLogEntity.historyTime(use24: Boolean, details: Boolean = false): String {
    val local = Instant.ofEpochMilli(occurredAt).atZone(ZoneId.of(recordedZoneId))
    if (!details) return local.format(if (use24) short24 else short12)
    val offset = local.offset.id.replace("Z", "+00:00")
    return LocalDate.parse(recordedDate).format(fullDate) + "\n" +
        exactTime(use24) + "\n$recordedZoneId (UTC$offset)"
}
