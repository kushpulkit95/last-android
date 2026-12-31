package com.pulkit.last.domain

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

internal class InvalidLogTime(message: String) : IllegalArgumentException(message)

internal data class LogInput(
    val local: LocalDateTime,
    val zone: ZoneId,
    val note: String = "",
    val offset: ZoneOffset? = null
) {
    val offsets: List<ZoneOffset> get() = zone.rules.getValidOffsets(local)
    val trimmedNote: String? get() = note.trim().ifEmpty { null }

    fun resolve(now: Instant): ZonedDateTime {
        val choices = offsets
        val selected = when {
            choices.isEmpty() -> throw InvalidLogTime("This time does not exist in $zone. Choose another time.")
            choices.size == 1 -> choices.first()
            offset != null && offset in choices -> offset
            else -> throw InvalidLogTime("This time occurs twice. Choose a UTC offset.")
        }
        val occurrence = ZonedDateTime.ofStrict(local, selected, zone)
        if (local.toLocalDate() > now.atZone(zone).toLocalDate() || occurrence.toInstant() > now) {
            throw InvalidLogTime("Choose a date and time that is not in the future.")
        }
        return occurrence
    }
}
