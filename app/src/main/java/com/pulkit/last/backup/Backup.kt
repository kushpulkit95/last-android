package com.pulkit.last.backup

import com.pulkit.last.Settings
import com.pulkit.last.data.local.ActivityEntity
import com.pulkit.last.data.local.ActivityLogEntity
import com.pulkit.last.ui.components.IconRegistry
import com.pulkit.last.ui.theme.ActivityColor
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

internal const val LIMIT = 8 * 1024 * 1024
internal const val MAX_ROWS = 40000
internal const val SIZE_ERROR = "Backup exceeds 8 MiB of indented UTF-8 JSON. Use a smaller backup or shorten large notes."
internal const val COUNT_ERROR = "Backup exceeds 40,000 activities and logs combined. A smaller dataset is required."

internal fun checkCapacity(records: Long, bytes: Long = 0) {
    valid(records <= MAX_ROWS, COUNT_ERROR)
    valid(bytes <= LIMIT, SIZE_ERROR)
}

internal class InvalidBackup(val reason: String) : Exception(reason)
internal fun valid(ok: Boolean, message: String) {
    if (!ok) throw InvalidBackup(message)
}

internal data class Item(val id: String, val name: String, val icon: String, val color: String,
    val interval: Int?, val createdAt: Long, val archived: Boolean) {
    fun entity() = ActivityEntity(id, name, icon, color, interval, createdAt, archived)
}

internal data class Entry(val id: String, val activityId: String, val occurredAt: Long,
    val recordedDate: String, val zone: String, val note: String?) {
    fun entity() = ActivityLogEntity(id, activityId, occurredAt, recordedDate, zone, note)
}

internal data class Backup(val createdAt: Long, val appVersion: String, val activities: List<Item>,
    val logs: List<Entry>, val preferences: Settings) {

    fun validate(now: Long = System.currentTimeMillis()): Backup {
        valid(createdAt >= 0 && appVersion.isNotBlank(), "Missing or invalid backup metadata.")
        checkCapacity(activities.size.toLong() + logs.size)
        val ids = mutableSetOf<String>()
        fun unique(id: String) = id.length == 36 &&
            runCatching { UUID.fromString(id).toString() == id }.getOrDefault(false) && ids.add(id)
        activities.forEach {
            valid(unique(it.id), "Invalid or duplicate activity UUID.")
            valid(it.name.isNotBlank() && it.name == it.name.trim(), "Invalid activity name.")
            valid(IconRegistry.activityKey(it.icon) == it.icon && ActivityColor.entries.any { c -> c.key == it.color },
                "Unknown activity icon or colour.")
            valid(it.interval == null || it.interval > 0, "Invalid preferred interval.")
        }
        valid(preferences.order.size == ids.size && preferences.order.toSet() == ids,
            "Manual order must list every activity exactly once.")
        valid(ids.containsAll(preferences.pins), "Unknown pinned activity.")
        val parents = ids.toSet()
        ids.clear()
        logs.forEach {
            valid(unique(it.id), "Invalid or duplicate log UUID.")
            valid(it.activityId in parents, "A log has no parent activity.")
            valid(it.occurredAt <= now, "Future log detected. Check your device clock and retry.")
            val date = runCatching { Instant.ofEpochMilli(it.occurredAt).atZone(ZoneId.of(it.zone)).toLocalDate() }
                .getOrNull()
            valid(date != null && date.toString() == it.recordedDate, "Check log dates, times and time zones.")
            valid(it.note == null || (it.note.isNotBlank() && it.note == it.note.trim()), "Invalid log note.")
        }
        return this
    }
}
