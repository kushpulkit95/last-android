package com.pulkit.last.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.compose
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pulkit.last.Settings
import com.pulkit.last.data.local.ActivityEntity
import com.pulkit.last.domain.ActivityStats
import com.pulkit.last.backup.Session
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal data class Choices(val session: Session, val original: String?, val settings: Settings,
    val rows: List<Tracked>)

internal fun sortedChoices(settings: Settings, rows: List<ActivityEntity>,
    stats: Map<String, ActivityStats>) =
    settings.sorted(rows.filterNot { it.archived }, stats).map {
        it.tracked(stats[it.id] ?: ActivityStats())
    }

internal enum class Save { Idle, Writing, Complete, Error }

internal class WidgetConfiguration(private val app: Application, private val number: Int) : ViewModel() {
    private val manager = app.backups
    private val system = AppWidgetManager.getInstance(app)
    private val id = requireNotNull(GlanceAppWidgetManager(app).getGlanceIdBy(
        android.content.Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, number)))
    val save = MutableStateFlow(Save.Idle)
    val failed = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val choices = manager.state.map { it.session }.distinctUntilChanged().flatMapLatest { session ->
        flow {
            emit(null)
            if (session == null) return@flow
            val original = Bindings.read(app, id)
            val repo = manager.activities(session)
            emitAll(combine(repo.observe(), repo.observeStats(flowOf(repo.today())),
                manager.preferences(session).data) { rows, stats, settings ->
                if (manager.state.value.session !== session) null
                else Choices(session, original, settings, sortedChoices(settings, rows, stats))
            })
        }
    }.flowOn(Dispatchers.IO).catch { failed.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun confirm(options: Choices, selected: Tracked) {
        if (save.value == Save.Writing || save.value == Save.Complete) return
        save.value = Save.Writing
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    check(app.ownsWidget(number))
                    val frame = Frame(selected, selected.art(app))
                    val views = SnapshotWidget(frame, number).compose(app, id, system.getAppWidgetOptions(number))
                    commitBinding(app, id, options, selected, { app.ownsWidget(number) }) {
                        system.updateAppWidget(number, views)
                    }
                    refreshSession(number)
                }
                save.value = Save.Complete
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                save.value = Save.Error
            }
        }
    }
}

// Rendering happens outside the gate. Validate again immediately before the two side effects.
internal suspend fun commitBinding(app: Application, id: androidx.glance.GlanceId, options: Choices,
    selected: Tracked, owned: () -> Boolean, publish: () -> Unit) {
    val manager = app.backups
    val session = options.session
    session.write {
        check(manager.state.value.session === session && owned())
        check(manager.activities(session).resolveWidget(selected.id) == selected)
        check(Bindings.read(app, id) == options.original)
        Bindings.set(app, id, selected.id)
        try {
            check(owned())
            publish()
        } catch (failure: Exception) {
            Bindings.set(app, id, if (owned()) options.original else null)
            throw failure
        }
    }
}
