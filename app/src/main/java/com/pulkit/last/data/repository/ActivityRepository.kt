package com.pulkit.last.data.repository

import com.pulkit.last.data.local.ActivityDao
import com.pulkit.last.data.local.ActivityEntity
import java.time.Clock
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

internal class ActivityRepository(
    private val dao: ActivityDao,
    private val clock: Clock = Clock.systemUTC()
) {
    fun observe(archived: Boolean = false) = dao.observe(archived)

    suspend fun create(input: ActivityInput): String {
        input.validate()
        val id = UUID.randomUUID().toString()
        dao.insert(ActivityEntity(id, input.name.trim(), input.iconKey, input.colorKey,
            input.days, clock.millis()))
        return id
    }

    suspend fun edit(id: String, input: ActivityInput) {
        input.validate()
        check(dao.edit(id, input.name.trim(), input.iconKey, input.colorKey, input.days) == 1)
    }

    suspend fun setArchived(id: String, archived: Boolean) {
        check(dao.setArchived(id, archived) == 1)
    }

    suspend fun delete(id: String) {
        check(dao.delete(id) == 1)
    }
}
