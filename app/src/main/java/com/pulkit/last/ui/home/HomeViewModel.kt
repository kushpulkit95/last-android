package com.pulkit.last.ui.home

import androidx.lifecycle.ViewModel
import com.pulkit.last.Settings
import com.pulkit.last.SettingsRepository
import kotlinx.coroutines.Dispatchers
import com.pulkit.last.ui.log.LogController
import androidx.lifecycle.viewModelScope
import com.pulkit.last.data.repository.ActivityRepository
import com.pulkit.last.data.repository.ActivityInput
import com.pulkit.last.domain.ActivityStats
import com.pulkit.last.ui.components.IconRegistry
import com.pulkit.last.ui.theme.ActivityColor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

internal class LogNotice(val message: String, val logId: String? = null)

internal data class HomeState(
    val activities: List<ActivitySummary>? = null,
    val loadFailed: Boolean = false
)

internal data class EditorState(
    val editingId: String? = null,
    val input: ActivityInput = ActivityInput("", "circle", ActivityColor.Blue.key),
    val submitted: Boolean = false,
    val saving: Boolean = false,
    val saveFailed: Boolean = false
)

internal data class Management(
    val activity: ActivitySummary,
    val archived: Boolean,
    val confirmingDelete: Boolean = false,
    val busy: Boolean = false,
    val failed: Boolean = false
)

internal class HomeViewModel(private val repository: ActivityRepository, private val preferences: SettingsRepository) : ViewModel() {
    private val reload = MutableStateFlow(0)
    private val draft = MutableStateFlow<EditorState?>(null)
    val form = draft.asStateFlow()

    private val selection = MutableStateFlow<Management?>(null)
    val management = selection.asStateFlow()
    private val currentDate = MutableStateFlow(repository.today())
    val today = currentDate.asStateFlow()
    private val notice = MutableStateFlow<LogNotice?>(null)
    val calendar = com.pulkit.last.ui.calendar.CalendarController(repository, today, viewModelScope)
    val logs = LogController(repository, viewModelScope) { activity, id, hidden ->
        refreshDate()
        notice.value = LogNotice(if (hidden) "Logged ${activity.name} (hidden by filters)" else "Logged ${activity.name}", id)
    }
    val logNotice = notice.asStateFlow()
    val preferenceError = MutableStateFlow<String?>(null)
    val settings = preferences.data.retryWhen { _, _ ->
        preferenceError.value = "Could not read settings. Retrying."
        emit(Settings())
        kotlinx.coroutines.delay(3000)
        true
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun update(change: (Settings) -> Settings) = writeSettings { preferences.update(change) }

    private fun writeSettings(block: suspend () -> Unit) = viewModelScope.launch {
        try {
            block()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            preferenceError.value = "Settings could not be saved. Please try again."
        }
    }

    val records = repository.calendarActivities().catch {
        preferenceError.value = "Could not load activity order."
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        records.filterNotNull().map { rows -> rows.map { it.id } }.distinctUntilChanged()
            .onEach { ids -> update { it.reconcile(ids) }.join() }.launchIn(viewModelScope)
    }

    fun saveOrder(draft: List<String>, done: () -> Unit) = writeSettings {
        val rows = repository.calendarActivities().first()
        val active = rows.filterNot { it.archived }.map { it.id }.toSet()
        preferences.update { it.reconcile(rows.map { row -> row.id }).mergeDraft(draft, active) }
        done()
    }

    val home = observe(false)
    val archived = observe(true)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun observe(archived: Boolean) = reload.flatMapLatest {
        val stats = if (archived) flowOf(emptyMap<String, ActivityStats>())
            else repository.observeStats(today)
        combine(repository.observe(archived), stats, settings.filterNotNull()) { rows, byActivity, prefs ->
            val ordered = if (archived) rows else prefs.sorted(rows, byActivity)
            HomeState(ordered.map { row ->
                val values = byActivity[row.id]
                ActivitySummary(row.name, IconRegistry.activityKey(row.iconKey),
                    ActivityColor.fromKey(row.colorKey), values?.elapsedDays,
                    values?.weekCount ?: 0, row.id, row.preferredIntervalDays, row.id in prefs.pins)
            })
        }.flowOn(Dispatchers.Default).catch { emit(HomeState(loadFailed = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeState())

    fun details(id: String) = com.pulkit.last.ui.details.observeDetails(repository, id, today)

    fun refreshDate() { currentDate.value = repository.today() }

    fun quickLog(activity: ActivitySummary) {
        viewModelScope.launch {
            notice.value = try {
                val id = repository.log(activity.id)
                refreshDate()
                LogNotice("Logged ${activity.name}", id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                LogNotice("Could not log ${activity.name}. Check that it is active and try again.")
            }
        }
    }

    // A replaced, expired or already handled snackbar cannot act on another tap.
    fun finishNotice(shown: LogNotice, undo: Boolean) {
        if (!notice.compareAndSet(shown, null) || !undo) return
        val id = shown.logId ?: return
        viewModelScope.launch {
            try {
                if (!repository.deleteLog(id)) notice.value = LogNotice("That entry no longer exists.")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                notice.value = LogNotice("Could not undo the log. Check the activity before retrying.")
            }
        }
    }

    fun retry() { reload.value++ }

    fun open() {
        if (draft.value == null) draft.value = EditorState()
    }

    fun manage(activity: ActivitySummary, archived: Boolean) {
        if (selection.value == null) selection.value = Management(activity, archived)
    }

    fun dismissMenu() {
        if (selection.value?.busy != true) selection.value = null
    }

    fun edit() {
        val menu = selection.value ?: return
        if (menu.busy) return
        val row = menu.activity
        selection.value = null
        draft.value = EditorState(row.id, ActivityInput(row.name, row.iconKey, row.color.key,
            row.preferredIntervalDays?.toString().orEmpty()))
    }

    fun requestDelete() {
        val menu = selection.value ?: return
        if (!menu.busy) selection.value = menu.copy(confirmingDelete = true, failed = false)
    }

    fun toggleArchive() = applyAction(delete = false)
    fun confirmDelete() = applyAction(delete = true)

    private fun applyAction(delete: Boolean) {
        val menu = selection.value ?: return
        if (menu.busy || menu.confirmingDelete != delete) return
        selection.value = menu.copy(busy = true, failed = false)
        viewModelScope.launch {
            try {
                if (delete) repository.delete(menu.activity.id)
                else repository.setArchived(menu.activity.id, !menu.archived)
                selection.value = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                selection.value = menu.copy(failed = true)
            }
        }
    }

    fun change(input: ActivityInput) {
        val current = draft.value ?: return
        if (!current.saving) draft.value = current.copy(input = input, saveFailed = false)
    }

    fun cancel() {
        if (draft.value?.saving != true) draft.value = null
    }

    fun save() {
        val current = draft.value ?: return
        if (current.saving) return
        if (current.input.invalidName || current.input.invalidInterval) {
            draft.value = current.copy(submitted = true)
            return
        }
        draft.value = current.copy(saving = true, saveFailed = false)
        viewModelScope.launch {
            try {
                if (current.editingId == null) repository.create(current.input)
                else repository.edit(current.editingId, current.input)
                draft.value = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                draft.value = current.copy(saveFailed = true)
            }
        }
    }
}
