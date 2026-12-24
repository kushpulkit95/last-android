package com.pulkit.last.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pulkit.last.data.repository.ActivityRepository
import com.pulkit.last.data.repository.ActivityInput
import com.pulkit.last.ui.components.IconRegistry
import com.pulkit.last.ui.theme.ActivityColor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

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

internal class HomeViewModel(private val repository: ActivityRepository) : ViewModel() {
    private val reload = MutableStateFlow(0)
    private val draft = MutableStateFlow<EditorState?>(null)
    val form = draft.asStateFlow()

    private val selection = MutableStateFlow<Management?>(null)
    val management = selection.asStateFlow()
    val home = observe(false)
    val archived = observe(true)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun observe(archived: Boolean) = reload.flatMapLatest {
        repository.observe(archived).map { rows ->
            HomeState(rows.map { row ->
                ActivitySummary(row.name, IconRegistry.activityKey(row.iconKey),
                    ActivityColor.fromKey(row.colorKey), null, 0, row.id, row.preferredIntervalDays)
            })
        }.catch { emit(HomeState(loadFailed = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeState())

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
