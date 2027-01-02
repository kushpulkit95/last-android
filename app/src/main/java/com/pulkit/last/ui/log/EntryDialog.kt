package com.pulkit.last.ui.log

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.pulkit.last.ui.theme.ItemGap

@Composable
internal fun EntryDialog(
    name: String,
    entry: com.pulkit.last.data.local.ActivityLogEntity,
    use24: Boolean,
    controller: LogController,
    closeDetails: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val pending = controller.deleting
    fun dismiss() {
        if (pending != null) controller.dismiss() else closeDetails()
    }
    AlertDialog(onDismissRequest = ::dismiss, containerColor = colors.surface,
        title = { Text(if (pending == null) "Entry details" else "Delete this log?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(ItemGap)) {
                Text(name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(entry.historyTime(use24, details = true))
                entry.note?.let { Text(it) }
                if (pending != null) {
                    Text("This entry will be permanently removed.")
                    controller.error?.let { Text(it, color = colors.error) }
                }
            }
        },
        confirmButton = {
            if (pending != null) TextButton(controller::confirmDelete, enabled = !controller.busy) {
                Text("Delete", color = colors.primary)
            } else TextButton(::dismiss) { Text("Close", color = colors.onSurface) }
        },
        dismissButton = {
            if (pending != null) TextButton(::dismiss, enabled = !controller.busy) {
                Text("Cancel", color = colors.onSurface)
            }
        })
}
