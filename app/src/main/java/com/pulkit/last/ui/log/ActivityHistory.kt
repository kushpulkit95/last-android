package com.pulkit.last.ui.log

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulkit.last.data.local.ActivityLogEntity
import com.pulkit.last.ui.theme.ItemGap
import com.pulkit.last.ui.theme.ScreenPadding

@Composable
internal fun ActivityHistory(
    days: List<HistoryDay>,
    scroll: LazyListState,
    use24: Boolean,
    edit: (ActivityLogEntity) -> Unit,
    details: (ActivityLogEntity) -> Unit,
    delete: (ActivityLogEntity) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tile = colors.onSurface.copy(alpha = 0.055f).compositeOver(colors.surface)
    Row(Modifier.fillMaxWidth().padding(vertical = ItemGap), verticalAlignment = Alignment.CenterVertically) {
        Text("HISTORY.", Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleSmall)
        Text(logCount(days.sumOf { it.entries.size }), style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant)
    }
    LazyColumn(state = scroll, contentPadding = PaddingValues(bottom = ScreenPadding)) {
        if (days.isEmpty()) item { Text("No logs yet for this activity.", Modifier.padding(vertical = ItemGap)) }
        days.forEach { day ->
            stickyHeader(key = "day-${day.date}") { DateHeading(day) }
            itemsIndexed(day.entries, key = { _, entry -> entry.id }) { index, entry ->
                // Flush lazy rows share the same fill and round only the outside corners.
                val top = if (index == 0) 16.dp else 0.dp
                val bottom = if (index == day.entries.lastIndex) 16.dp else 0.dp
                Column(Modifier.fillMaxWidth().animateItem(tween(180), tween(200), tween(180))
                    .background(tile, RoundedCornerShape(top, top, bottom, bottom))
                    .padding(start = ScreenPadding, end = 4.dp)) {
                    if (index != 0) HorizontalDivider(Modifier.padding(end = ItemGap),
                        color = colors.onSurface.copy(alpha = 0.09f))
                    Row(Modifier.padding(vertical = 4.dp)) {
                        val time = entry.historyTime(use24)
                        Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                            Text(time, style = MaterialTheme.typography.titleMedium)
                            entry.note?.let { Note(it) }
                        }
                        EntryMenu("${day.label}, $time, entry ${index + 1}",
                            { edit(entry) }, { details(entry) }, { delete(entry) })
                    }
                }
            }
        }
    }
}

@Composable
private fun DateHeading(day: HistoryDay) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().background(colors.surface).padding(vertical = ItemGap)
        .semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ItemGap)) {
        Box(Modifier.width(46.dp * LocalDensity.current.fontScale)
            .background(colors.onSurface, RoundedCornerShape(6.dp)).padding(vertical = 5.dp),
            contentAlignment = Alignment.Center) {
            Text(day.weekday, color = colors.surface, style = MaterialTheme.typography.labelMedium)
        }
        Text(day.label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        Text("${day.entries.size}\u00D7", style = MaterialTheme.typography.titleSmall,
            color = colors.onSurfaceVariant)
    }
}

@Composable
internal fun Note(note: String) {
    var expanded by rememberSaveable(note) { mutableStateOf(false) }
    var overflows by remember(note) { mutableStateOf(false) }
    Column(Modifier.animateContentSize(tween(180))) {
        Text(note, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (expanded) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow })
        if (expanded || overflows) TextButton({ expanded = !expanded },
            contentPadding = PaddingValues(0.dp)) {
            Text(if (expanded) "Show less" else "Show more", color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
internal fun EntryMenu(label: String, edit: () -> Unit, details: () -> Unit, delete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton({ open = true }, Modifier.size(48.dp).semantics { contentDescription = "Log options, $label" }) {
            Text("\u2022\u2022\u2022", style = MaterialTheme.typography.titleMedium)
        }
        DropdownMenu(open, { open = false }, containerColor = MaterialTheme.colorScheme.surface) {
            DropdownMenuItem({ Text("Edit log") }, { open = false; edit() })
            DropdownMenuItem({ Text("Entry details") }, { open = false; details() })
            DropdownMenuItem({ Text("Delete log", color = MaterialTheme.colorScheme.primary) },
                { open = false; delete() })
        }
    }
}
