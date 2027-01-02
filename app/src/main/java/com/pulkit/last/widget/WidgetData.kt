package com.pulkit.last.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.pulkit.last.LastApplication
import com.pulkit.last.backup.BackupManager
import com.pulkit.last.backup.Session
import com.pulkit.last.data.local.ActivityEntity
import com.pulkit.last.data.repository.ActivityRepository
import com.pulkit.last.domain.ActivityStats
import com.pulkit.last.ui.components.IconRegistry
import com.pulkit.last.ui.theme.ActivityColor
import kotlinx.coroutines.flow.first
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val Context.backups: BackupManager
    get() = (applicationContext as LastApplication).container.backups

internal fun Context.ownsWidget(id: Int): Boolean = id > 0 &&
    AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?.provider ==
    ComponentName(this, ActivityWidgetReceiver::class.java)

internal data class Binding(val uuid: String?, val generation: String = "legacy")

internal object Bindings {
    private val key = stringPreferencesKey("activity_uuid")
    private val version = stringPreferencesKey("binding_generation")

    suspend fun current(context: Context, id: GlanceId): Binding {
        val data = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)
        return Binding(data[key], data[version] ?: "legacy")
    }

    suspend fun read(context: Context, id: GlanceId) = current(context, id).uuid

    suspend fun set(context: Context, id: GlanceId, uuid: String?,
        generation: String = java.util.UUID.randomUUID().toString()) {
        updateAppWidgetState(context, id) {
            if (uuid == null) {
                it.remove(key)
                it.remove(version)
            } else {
                it[key] = uuid
                it[version] = generation
            }
        }
    }
}

internal sealed interface WidgetData
internal enum class Notice(val text: String, val configure: Boolean = false) : WidgetData {
    Empty("Select activity", true),
    Missing("Activity unavailable", true),
    Archived("Activity archived", true),
    Busy("Data unavailable"),
    Recovering("Restoring data"),
    RecoveryRequired("Recovery required")
}

internal data class Tracked(
    val id: String, val name: String, val icon: String, val color: ActivityColor, val stats: ActivityStats
) : WidgetData {
    val digits get() = stats.elapsedDays?.toString()?.padStart(2, '0') ?: "--"
    val last get() = stats.latestRecordedDate?.format(dateFormat) ?: "Never logged"
    val summary get() = when (val n = stats.elapsedDays) {
        null -> "Never logged"
        0L -> "Today"
        1L -> "1 day ago"
        else -> "$n days ago"
    }
    companion object {
        private val dateFormat = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    }
}

// Keep the chosen hue, adjusting only colours below 3:1 against the widget surface.
internal fun ActivityColor.widgetTint(night: Boolean): Color {
    val surface = if (night) Color(0xFF1B1B1B) else Color.White
    val target = if (night) Color.White else Color.Black
    val background = surface.luminance() + .05f
    for (step in 0..10) {
        val tint = lerp(color, target, step / 10f)
        val ink = tint.luminance() + .05f
        if (maxOf(ink, background) / minOf(ink, background) >= 3f) return tint
    }
    return target
}

internal fun ActivityEntity.tracked(stats: ActivityStats) = Tracked(
    id, name, IconRegistry.activityKey(iconKey), ActivityColor.fromKey(colorKey), stats
)

// Called under the current application session gate.
internal suspend fun ActivityRepository.resolveWidget(uuid: String?): WidgetData {
    if (uuid == null) return Notice.Empty
    val activity = observeActivity(uuid).first() ?: return Notice.Missing
    if (activity.archived) return Notice.Archived
    return activity.tracked(statsFor(uuid, today()))
}

internal suspend fun BackupManager.resolve(session: Session?, uuid: String?): WidgetData {
    if (session == null || state.value.session !== session) {
        return if (state.value.error) Notice.RecoveryRequired else Notice.Recovering
    }
    return session.write { activities(session).resolveWidget(uuid) }
}

internal fun preselect(rows: List<Tracked>, uuid: String?) = rows.find { it.id == uuid }
