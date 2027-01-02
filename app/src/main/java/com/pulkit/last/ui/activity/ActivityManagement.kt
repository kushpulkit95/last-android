package com.pulkit.last.ui.activity

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.pulkit.last.ui.components.PixelGlyph
import com.pulkit.last.ui.home.HomeViewModel
import com.pulkit.last.ui.home.Management
import com.pulkit.last.ui.theme.ItemGap
import com.pulkit.last.ui.theme.ScreenPadding

@Composable
internal fun ManagementMenu(menu: Management, model: HomeViewModel, history: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = model::dismissMenu,
        containerColor = colors.surface,
        title = {
            Text(if (menu.confirmingDelete) "Delete activity?" else menu.activity.name,
                maxLines = 3, overflow = TextOverflow.Ellipsis)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (menu.confirmingDelete) {
                    Text("This permanently deletes the activity and all its history. This cannot be undone.")
                    Text(menu.activity.name, maxLines = 3, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium)
                } else {
                    if (!menu.archived) MenuAction("Log activity", !menu.busy, {
                        model.dismissMenu()
                        model.logs.open(menu.activity)
                    })
                    if (!menu.archived) {
                        val pinned = menu.activity.id in model.settings.collectAsStateWithLifecycle().value?.pins.orEmpty()
                        MenuAction(if (pinned) "Unpin activity" else "Pin activity", !menu.busy, {
                            model.update { it.copy(pins = if (pinned) it.pins - menu.activity.id else it.pins + menu.activity.id) }
                            model.dismissMenu()
                        })
                    }
                    MenuAction("History", !menu.busy, {
                        model.dismissMenu()
                        history(menu.activity.id)
                    })
                    MenuAction("Edit", !menu.busy, model::edit)
                    MenuAction(if (menu.archived) "Restore" else "Archive", !menu.busy, model::toggleArchive)
                    MenuAction("Delete", !menu.busy, model::requestDelete, destructive = true)
                }
                if (menu.failed) Text("Could not save changes. Please try again.", color = colors.error)
            }
        },
        dismissButton = {
            TextButton(onClick = model::dismissMenu, enabled = !menu.busy) { Text("Cancel") }
        },
        confirmButton = {
            if (menu.confirmingDelete) {
                Button(onClick = model::confirmDelete, enabled = !menu.busy,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error)) {
                    Text("Delete permanently")
                }
            }
        }
    )
}

@Composable
private fun MenuAction(label: String, enabled: Boolean, action: () -> Unit, destructive: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp)
        .clickable(enabled = enabled, role = Role.Button, onClick = action),
        contentAlignment = Alignment.CenterStart) {
        Text(label, color = if (destructive) colors.error else colors.onSurface)
    }
}

@Composable
internal fun ArchivedActivities(model: HomeViewModel, back: () -> Unit) {
    val state by model.archived.collectAsStateWithLifecycle()
    val rows = state.activities
    Column(Modifier.fillMaxSize().padding(horizontal = ScreenPadding)) {
        TextButton(onClick = back) { Text("Back to Settings") }
        Text("ARCHIVED.", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(ItemGap))
        when {
            state.loadFailed -> {
                Text("Could not load archived activities.")
                Button(onClick = model::retry) { Text("Retry") }
            }
            rows == null -> CircularProgressIndicator()
            rows.isEmpty() -> {
                Text("No archived activities", style = MaterialTheme.typography.titleMedium)
                Text("Activities you archive will appear here. Restore them to show them on Home again.")
            }
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(ItemGap)) {
                items(rows, key = { it.id }) { row ->
                    Surface(onClick = { model.manage(row, true) }, shape = MaterialTheme.shapes.medium) {
                        Row(Modifier.fillMaxWidth().padding(ScreenPadding),
                            horizontalArrangement = Arrangement.spacedBy(ItemGap),
                            verticalAlignment = Alignment.CenterVertically) {
                            CompositionLocalProvider(LocalContentColor provides row.color.color) {
                                PixelGlyph(row.iconKey)
                            }
                            Text(row.name, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("Manage", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
