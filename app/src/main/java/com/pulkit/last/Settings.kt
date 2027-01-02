package com.pulkit.last

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.pulkit.last.data.local.ActivityEntity
import com.pulkit.last.domain.ActivityStats
import kotlinx.coroutines.flow.*

internal val Context.settingsStore by preferencesDataStore("settings")

internal enum class Layout { GRID, LIST }
internal enum class Sort(val label: String) {
    CREATION_ORDER("Creation order"), RECENTLY_ADDED("Recently added"),
    RECENTLY_LOGGED("Recently logged"), LEAST_RECENTLY_LOGGED("Least recently logged"),
    ALPHABETICAL("Alphabetical"), MOST_FREQUENTLY_LOGGED("Most frequently logged"),
    MANUAL_ORDER("Manual order")
}

internal data class Settings(
    val theme: Appearance = Appearance.System,
    val layout: Layout = Layout.GRID,
    val sort: Sort = Sort.CREATION_ORDER,
    val haptics: Boolean = true,
    val pins: Set<String> = emptySet(),
    val order: List<String> = emptyList()
) {
    // IDs come from Room in creation order, including archived rows.
    fun reconcile(ids: List<String>): Settings {
        val valid = ids.toSet()
        return copy(pins = pins.intersect(valid), order = (order.filter { it in valid } + ids).distinct())
    }

    fun mergeDraft(draft: List<String>, active: Set<String>): Settings {
        val eligible = order.filter { it in active }.toSet()
        val sequence = (draft.filter { it in eligible } + eligible).distinct()
        val queues = sequence.groupBy { it in pins }.mapValues { it.value.iterator() }
        return copy(order = order.map {
            if (it in eligible) queues.getValue(it in pins).next() else it
        }, sort = Sort.MANUAL_ORDER)
    }

    fun sorted(rows: List<ActivityEntity>, stats: Map<String, ActivityStats>): List<ActivityEntity> {
        val creation = compareBy<ActivityEntity>({ it.createdAt }, { it.id })
        val byMode: Comparator<ActivityEntity> = when (sort) {
            Sort.CREATION_ORDER -> creation
            Sort.RECENTLY_ADDED -> compareByDescending { it.createdAt }
            Sort.RECENTLY_LOGGED -> compareByDescending { stats[it.id]?.latestMillis }
            Sort.LEAST_RECENTLY_LOGGED -> compareBy { stats[it.id]?.latestMillis }
            Sort.ALPHABETICAL -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            Sort.MOST_FREQUENTLY_LOGGED -> compareByDescending { stats[it.id]?.weekCount ?: 0 }
            Sort.MANUAL_ORDER -> {
                val rank = order.withIndex().associate { it.value to it.index }
                compareBy { rank[it.id] ?: Int.MAX_VALUE }
            }
        }
        return rows.sortedWith(compareBy<ActivityEntity> { it.id !in pins }.then(byMode).then(creation))
    }
}

internal interface SettingsRepository {
    val data: Flow<Settings>
    suspend fun update(change: (Settings) -> Settings)
}

internal class StoredSettings(context: Context, internal val store: androidx.datastore.core.DataStore<Preferences> =
    context.applicationContext.settingsStore) : SettingsRepository {
    override val data = store.data.map(::decode).distinctUntilChanged()

    override suspend fun update(change: (Settings) -> Settings) {
        store.edit { values ->
            val old = decode(values)
            val next = change(old)
            if (old.theme != next.theme) values[theme] = next.theme.name.uppercase()
            if (old.layout != next.layout) values[layout] = next.layout.name
            if (old.sort != next.sort) values[sort] = next.sort.name
            if (old.haptics != next.haptics) values[haptics] = next.haptics
            if (old.pins != next.pins) values[pins] = next.pins
            if (old.order != next.order) values[order] = next.order.joinToString(",")
        }
    }

    // Used only under the recovery lock. Leave operational keys alone.
    suspend fun replace(next: Settings) {
        store.edit { values ->
            values[theme] = next.theme.name.uppercase()
            values[layout] = next.layout.name
            values[sort] = next.sort.name
            values[haptics] = next.haptics
            values[pins] = next.pins
            values[order] = next.order.joinToString(",")
        }
    }

    companion object {
        private val theme = stringPreferencesKey("theme")
        private val layout = stringPreferencesKey("layout")
        private val sort = stringPreferencesKey("sort")
        private val haptics = booleanPreferencesKey("haptics")
        private val pins = stringSetPreferencesKey("pins")
        private val order = stringPreferencesKey("order")

        fun decode(values: Preferences) = Settings(
            Appearance.entries.find { it.name.uppercase() == values[theme] } ?: Appearance.System,
            Layout.entries.find { it.name == values[layout] } ?: Layout.GRID,
            Sort.entries.find { it.name == values[sort] } ?: Sort.CREATION_ORDER,
            values[haptics] ?: true, values[pins].orEmpty(),
            values[order].orEmpty().split(',').filter(String::isNotBlank)
        )
    }
}
