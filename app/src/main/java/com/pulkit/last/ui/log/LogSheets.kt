@file:OptIn(ExperimentalMaterial3Api::class)

package com.pulkit.last.ui.log

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulkit.last.ui.components.PixelGlyph
import java.time.Instant
import java.time.LocalDateTime
import android.text.format.DateFormat
import androidx.compose.ui.platform.LocalContext
import java.time.ZoneOffset.UTC

@Composable
internal fun LogSheets(controller: LogController) {
    val draft = controller.draft
    val historyState = rememberSaveableStateHolder()
    if (draft == null) {
        controller.selected?.let { activity ->
            historyState.SaveableStateProvider(activity.id) { HistorySheet(activity, controller) }
        }
        return
    }
    val activity = draft.activity
    ModalBottomSheet(
        onDismissRequest = controller::dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true,
            confirmValueChange = { it != SheetValue.Hidden || !controller.busy }),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompositionLocalProvider(LocalContentColor provides activity.color.color) {
                    PixelGlyph(activity.iconKey)
                }
                Spacer(Modifier.width(12.dp))
                Text(activity.name, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleLarge)
            }
            LogForm(draft, controller)
        }
    }
}

@Composable
private fun LogForm(form: LogDraft, controller: LogController) {
    val input = form.input
    val date = input.local.toLocalDate()
    val time = input.local.toLocalTime()
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }
    fun select(local: LocalDateTime) {
        if (local != input.local) controller.change(input.copy(local = local, offset = null))
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Date and time in ${input.zone}", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ pickingDate = true }, Modifier.weight(1.5f)) { Text(date.toString()) }
            OutlinedButton({ pickingTime = true }, Modifier.weight(1f)) { Text(time.toString()) }
        }
        Row {
            TextButton({ select(controller.today(input).atTime(time)) }) { Text("Today") }
            TextButton({ select(controller.today(input).minusDays(1).atTime(time)) }) { Text("Yesterday") }
        }
        if (input.offsets.size > 1) {
            Text("This time occurs twice. Choose an offset.")
            input.offsets.forEach { offset ->
                FilterChip(input.offset == offset, { controller.change(input.copy(offset = offset)) },
                    label = { Text("UTC$offset") })
            }
        }
        OutlinedTextField(input.note, { controller.change(input.copy(note = it)) },
            Modifier.fillMaxWidth(), enabled = !controller.busy, minLines = 2, maxLines = 5,
            label = { Text("Note (optional)") })
        controller.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(controller::save, Modifier.fillMaxWidth(), enabled = !controller.busy) {
            Text(if (form.original == null) "Log Activity" else "Save changes")
        }
        TextButton(controller::dismiss, Modifier.fillMaxWidth(), enabled = !controller.busy) { Text("Cancel") }
    }
    if (pickingDate) {
        // Material represents calendar selections at UTC midnight, independent of the log zone.
        val picker = rememberDatePickerState(date.atStartOfDay(UTC).toInstant().toEpochMilli())
        DatePickerDialog(onDismissRequest = { pickingDate = false }, confirmButton = {
            TextButton({
                picker.selectedDateMillis?.let {
                    select(Instant.ofEpochMilli(it).atZone(UTC).toLocalDate().atTime(time))
                }
                pickingDate = false
            }, enabled = picker.selectedDateMillis != null) { Text("OK") }
        }, dismissButton = { TextButton({ pickingDate = false }) { Text("Cancel") } }) {
            // Keep selection and month, but start the new mode without overlapping
            // Material's outgoing input and incoming calendar size transitions.
            key(picker.displayMode) { DatePicker(picker) }
        }
    }
    if (pickingTime) {
        TimeDialog(time, DateFormat.is24HourFormat(LocalContext.current),
            dismiss = { pickingTime = false },
            confirm = {
                select(date.atTime(it))
                pickingTime = false
            })
    }
}
