package com.pulkit.last.backup

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pulkit.last.ui.Section
import com.pulkit.last.ui.neutralText
import com.pulkit.last.ui.theme.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.catch
import java.text.DateFormat
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

private fun stamp(time: Long) = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(time))

@Composable
internal fun BackupScreen(manager: BackupManager, back: () -> Unit) {
    val scope = rememberCoroutineScope()
    var preview by remember { mutableStateOf<Preview?>(null) }
    var deleting by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    val busy = picking || working
    val summary by produceState<Summary?>(null, manager) {
        manager.summary.catch { message = "Could not read local data. Reopen Backup to retry." }.collect { value = it }
    }

    fun runTask(failure: String, block: suspend () -> Unit) {
        if (working) return
        working = true
        scope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: InvalidBackup) { message = e.reason }
            catch (_: Exception) { message = failure }
            finally { working = false }
        }
    }
    fun pick(action: () -> Unit) {
        if (busy) return
        picking = true
        try { action() } catch (_: Exception) {
            picking = false
            message = "No document provider available. Check your file manager."
        }
    }
    var copy by rememberSaveable { mutableStateOf(false) }
    val create = rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
        picking = false
        if (uri != null) runTask("Export failed. A partial file may remain at the chosen destination.") {
            manager.export(uri, copy)
            message = "Backup written to the selected provider."
        }
    }
    fun export(previous: Boolean = false) = pick {
        copy = previous
        val kind = if (previous) "previous" else "backup"
        val time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm", Locale.ROOT))
        create.launch("LAST-$kind-$time.json")
    }
    val open = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        picking = false
        if (uri != null) runTask("Could not read the selected backup. Check the file and access permissions.") {
            preview = manager.inspect(uri)
        }
    }

    BackHandler(busy || preview != null) { if (!busy) preview = null }
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(ItemGap)) {
        TextButton({ if (preview == null) back() else preview = null }, enabled = !busy, colors = neutralText()) {
            Text(if (preview == null) "‹ Back" else "Cancel")
        }
        val selected = preview
        if (selected != null) {
            RestorePreview(selected, !busy, { export() }, { manager.restore(selected) })
        } else {
            Text("BACKUP.", style = MaterialTheme.typography.headlineLarge)
            Text("Your history belongs to you.")
            val info = summary
            if (info == null) {
                Text("Local data unavailable or loading…")
            } else {
                Section("LOCAL DATA") {
                    Row {
                        Metric("Active activities", info.active.toString())
                        Metric("Archived activities", info.archived.toString())
                    }
                    Row {
                        Metric("Log entries", info.logs.toString())
                        Metric("Estimated size", info.bytes?.let { "${(it + 1023) / 1024} KiB" } ?: "Over limit")
                    }
                }
                Section("BACKUP & RESTORE") {
                    Column(Modifier.fillMaxWidth().padding(ItemGap), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Last exported · " + (info.exported?.let(::stamp) ?: "Never"))
                        Pill("Export backup", !busy) { export() }
                        OutlinedButton({ pick { open.launch(arrayOf("*/*")) } }, enabled = !busy,
                            shape = CircleShape, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                            border = BorderStroke(1.dp, colors.outline)) { Text("Import backup") }
                    }
                }
                Section("RECOVERY") {
                    Column(Modifier.fillMaxWidth().padding(ItemGap)) {
                        Text("Previous local backup", style = MaterialTheme.typography.titleMedium)
                        val old = info.previous
                        if (old == null) {
                            Text(if (info.unreadable) "Recovery copy unreadable. Keep it until you have another backup."
                                else "After a restore, your previous data will appear here.")
                        } else {
                            Text(stamp(old.createdAt))
                            Text("${old.activities.size} activities · ${old.logs.size} logs")
                            TextButton({ runTask("Could not read previous backup.") { preview = manager.inspect(null) } },
                                enabled = !busy, colors = neutralText()) { Text("Restore previous data") }
                            TextButton({ export(true) }, enabled = !busy, colors = neutralText()) { Text("Export copy") }
                            TextButton({ deleting = true }, enabled = !busy) { Text("Delete copy") }
                        }
                    }
                }
                Text("LAST. does not upload data. You choose the destination. JSON backups are not encrypted. " +
                    "The private recovery copy is lost if you uninstall LAST. or lose this device.",
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
    }
    if (working) AlertDialog(onDismissRequest = {}, text = { Text("Processing backup…") },
        confirmButton = { CircularProgressIndicator() })
    if (deleting) AlertDialog(onDismissRequest = { deleting = false },
        title = { Text("Delete previous backup?") },
        text = { Text("This permanently removes your local recovery option. Your current data stays unchanged.") },
        dismissButton = { TextButton({ deleting = false }, colors = neutralText()) { Text("Cancel") } },
        confirmButton = { TextButton({
            deleting = false
            runTask("Could not delete the recovery copy.") { manager.deleteCopy() }
        }) { Text("Delete copy") } })
    message?.let { text -> AlertDialog(onDismissRequest = { message = null },
        text = { Text(text) }, confirmButton = { TextButton({ message = null }, colors = neutralText()) { Text("OK") } }) }
}

@Composable
private fun RowScope.Metric(label: String, count: String) {
    Column(Modifier.weight(1f).padding(ItemGap)) {
        Text(count, style = MaterialTheme.typography.headlineLarge)
        Text(label)
    }
}

@Composable
private fun Pill(label: String, enabled: Boolean, destructive: Boolean = false, action: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Button(action, enabled = enabled, shape = CircleShape, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (destructive) colors.primary else colors.onSurface,
            contentColor = if (destructive) colors.onPrimary else colors.surface)) {
        Text(label, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun RestorePreview(selected: Preview, enabled: Boolean, export: () -> Unit, confirm: () -> Unit) {
    val data = selected.value
    val archived = data.activities.count { it.archived }
    Text("Restore backup", style = MaterialTheme.typography.titleLarge)
    Text(selected.name)
    Text(stamp(data.createdAt))
    Section("VALIDATED") {
        Column(Modifier.fillMaxWidth().padding(ItemGap)) {
            Text("${data.activities.size - archived} active · $archived archived")
            Text("${data.logs.size} log entries")
            Text("Persistent preferences included")
        }
    }
    Text("This replaces all current activities, logs and preferences. Only one previous local copy is retained.",
        color = MaterialTheme.colorScheme.primary)
    if (data.activities.isEmpty()) Text("Empty backup. All current activities and logs will be removed.")
    TextButton(export, enabled = enabled, colors = neutralText()) { Text("Export current data first") }
    Pill("Restore backup", enabled, true, confirm)
}
