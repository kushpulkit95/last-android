@file:OptIn(ExperimentalMaterial3Api::class)

package com.pulkit.last.ui.calendar

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pulkit.last.data.local.*
import com.pulkit.last.ui.components.PixelGlyph
import com.pulkit.last.ui.log.*
import com.pulkit.last.ui.theme.*

@Composable
private fun ActivityIcon(activity: ActivityEntity) {
    CompositionLocalProvider(LocalContentColor provides ActivityColor.fromKey(activity.colorKey).color) {
        PixelGlyph(activity.iconKey)
    }
}

@Composable
internal fun TimelineRow(activity: ActivityEntity, entry: ActivityLogEntity, use24: Boolean,
    index: Int, last: Int, edit: () -> Unit, details: () -> Unit, delete: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val time = entry.historyTime(use24)
    val marker = ActivityColor.fromKey(activity.colorKey).color
    Row(Modifier.fillMaxWidth()) {
        Text(time, Modifier.width(74.dp).padding(top = 16.dp), style = MaterialTheme.typography.bodySmall)
        Box(Modifier.weight(1f).drawBehind {
            val x = 6.dp.toPx()
            val y = 24.dp.toPx()
            drawLine(colors.outlineVariant, Offset(x, if (index == 0) y else 0f),
                Offset(x, if (index == last) y else size.height), 1.dp.toPx())
            drawCircle(marker, 4.dp.toPx(), Offset(x, y))
        }.padding(start = 24.dp, bottom = 8.dp)) {
            Column(Modifier.fillMaxWidth().background(colors.surface, MaterialTheme.shapes.medium)
                .padding(start = ItemGap)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ActivityIcon(activity)
                    Text(activity.name, Modifier.weight(1f).padding(8.dp), style = MaterialTheme.typography.titleSmall)
                    EntryMenu("${activity.name}, $time, entry ${index + 1}", edit, details, delete)
                }
                entry.note?.let { Box(Modifier.padding(end = ItemGap, bottom = ItemGap)) { Note(it) } }
            }
        }
    }
}

@Composable
internal fun ActivityPanel(state: CalendarState, filtering: Boolean, change: (CalendarFilter) -> Unit,
    close: () -> Unit, choose: (ActivityEntity) -> Unit) {
    val filter = state.filter
    val colors = MaterialTheme.colorScheme
    val rows = state.activities.values.filter { !it.archived || filtering && filter.archived }
    ModalBottomSheet(close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (filtering) "FILTER." else "ADD LOG.", Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge)
                if (filtering) TextButton({ change(CalendarFilter()) }) { Text("Reset", color = colors.onSurface) }
                TextButton(close) { Text("Done", color = colors.onSurface) }
            }
            LazyColumn(contentPadding = PaddingValues(bottom = ScreenPadding)) {
                if (filtering) item {
                    Choice("Include archived", filter.archived) { change(filter.copy(archived = !filter.archived)) }
                    Choice("All activities", filter.ids == null) {
                        change(filter.copy(ids = if (filter.ids == null) emptySet() else null))
                    }
                    HorizontalDivider()
                }
                if (rows.isEmpty()) item { Text("No eligible activities.") }
                items(rows, key = { it.id }) { row ->
                    val name = row.name + if (row.archived) " (archived)" else ""
                    if (filtering) Choice(name, filter.matches(row), row) {
                        val selected = filter.ids ?: rows.mapTo(mutableSetOf()) { it.id }
                        change(filter.copy(ids = selected).toggle(row.id))
                    } else Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { choose(row) }
                        .heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                        ActivityIcon(row)
                        Text(name, Modifier.padding(start = ItemGap))
                    }
                }
            }
        }
    }
}

@Composable
private fun Choice(name: String, checked: Boolean, row: ActivityEntity? = null, toggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox) { toggle() }
        .heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        if (row != null) ActivityIcon(row)
        Text(name, Modifier.weight(1f).padding(10.dp))
        Checkbox(checked, null, colors = CheckboxDefaults.colors(checkedColor = colors.onSurface,
            checkmarkColor = colors.surface))
    }
}
