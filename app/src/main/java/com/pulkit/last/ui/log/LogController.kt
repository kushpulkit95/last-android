package com.pulkit.last.ui.log

import androidx.compose.runtime.*
import com.pulkit.last.data.local.ActivityLogEntity
import com.pulkit.last.data.repository.ActivityRepository
import com.pulkit.last.data.repository.asInput
import com.pulkit.last.domain.InvalidLogTime
import com.pulkit.last.domain.LogInput
import com.pulkit.last.ui.home.ActivitySummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal data class LogDraft(
    val activity: ActivitySummary,
    val input: LogInput,
    val original: ActivityLogEntity? = null
)

// Owned by HomeViewModel. Only the active sheet can start a write.
internal class LogController(
    private val repository: ActivityRepository,
    private val scope: CoroutineScope,
    private val logged: (ActivitySummary, String) -> Unit
) {
    var selected by mutableStateOf<ActivitySummary?>(null)
        private set
    var draft by mutableStateOf<LogDraft?>(null)
        private set
    var deleting by mutableStateOf<ActivityLogEntity?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun entries(id: String) = repository.observeLogs(id)
    fun today(input: LogInput) = repository.today(input.zone)

    fun history(activity: ActivitySummary) { selected = activity }
    fun open(activity: ActivitySummary) { draft = LogDraft(activity, repository.newLogInput()) }
    fun edit(entry: ActivityLogEntity) {
        draft = LogDraft(requireNotNull(selected), entry.asInput(), entry)
    }
    fun change(input: LogInput) {
        if (busy) return
        draft = draft?.copy(input = input)
        error = null
    }

    fun dismiss() {
        if (busy) return
        error = null
        when {
            deleting != null -> deleting = null
            draft != null -> draft = null
            else -> selected = null
        }
    }

    fun save() {
        val form = draft ?: return
        write {
            if (form.original == null) {
                val id = repository.log(form.activity.id, form.input)
                logged(form.activity, id)
            } else if (!repository.editLog(form.original, form.input)) {
                error = "This entry no longer exists."
                return@write
            }
            draft = null
        }
    }

    fun requestDelete(entry: ActivityLogEntity) { deleting = entry }
    fun confirmDelete() {
        val entry = deleting ?: return
        write {
            if (!repository.deleteLog(entry.id)) error = "This entry was already removed."
            else deleting = null
        }
    }

    private fun write(operation: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                operation()
            } catch (e: CancellationException) {
                throw e
            } catch (e: InvalidLogTime) {
                error = e.message
            } catch (_: Exception) {
                error = "Could not save changes. Please try again."
            } finally {
                busy = false
            }
        }
    }
}
