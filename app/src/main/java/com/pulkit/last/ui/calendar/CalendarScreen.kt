package com.pulkit.last.ui.calendar

import android.text.format.DateFormat
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.pulkit.last.ui.components.FloatingPillLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulkit.last.ui.components.PixelGlyph
import com.pulkit.last.ui.log.*
import com.pulkit.last.ui.theme.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFormat = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.ENGLISH)
private val dayFormat = DateTimeFormatter.ofPattern("EEE, dd MMM uuuu", Locale.ENGLISH)

@Composable
internal fun CalendarScreen(model: CalendarController, logs: LogController, host: SnackbarHostState) {
    val current by model.state.collectAsStateWithLifecycle()
    val state = current ?: return
    if (state.failed) {
        TextButton(model::reload) { Text("Could not load calendar. Retry") }
        return
    }
    var panel by rememberSaveable { mutableStateOf<String?>(null) }
    var details by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingName by rememberSaveable { mutableStateOf("") }
    val use24 = DateFormat.is24HourFormat(LocalContext.current)
    val colors = MaterialTheme.colorScheme
    val future = state.date > state.today
    val eligible = state.activities.values.any { !it.archived }
    FloatingPillLayout("Add Log", host, { panel = "add" }, visible = !future, enabled = eligible) { padding ->
        LazyColumn(contentPadding = padding) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("CALENDAR.", Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
                    IconButton({ panel = "filter" }, Modifier.semantics { contentDescription = "Filter activities" }) {
                        PixelGlyph("sliders")
                    }
                }
                MonthGrid(state, model)
                Row(Modifier.padding(vertical = ItemGap), verticalAlignment = Alignment.CenterVertically) {
                    Text(state.date.format(dayFormat).uppercase(Locale.ENGLISH),
                        Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall)
                    Text(logCount(state.entries.size), style = MaterialTheme.typography.labelMedium)
                }
            }
            if (state.entries.isEmpty()) item {
                Text(when {
                    state.activities.isEmpty() -> "Create an activity on Home to start logging."
                    state.hidden -> "Logs on this date are hidden by filters."
                    else -> "No logs on this date."
                }, color = colors.onSurfaceVariant)
            }
            itemsIndexed(state.entries, key = { _, entry -> entry.id }) { index, entry ->
                val activity = state.activities.getValue(entry.activityId)
                TimelineRow(activity, entry, use24, index, state.entries.lastIndex,
                    edit = { logs.edit(activity.summary(), entry) },
                    details = { details = entry.id },
                    delete = { deletingName = activity.name; logs.requestDelete(entry) })
            }
            item {
                if (future || !eligible) Text(if (future) "Future occurrences cannot be recorded."
                    else "No active activities available.", Modifier.padding(top = ItemGap))
            }
        }
    }
    panel?.let {
        ActivityPanel(state, it == "filter", model::filter, { panel = null }) { activity ->
            panel = null
            if (!future) logs.openOn(activity.summary(), state.date, !state.filter.matches(activity))
        }
    }
    val pending = logs.deleting
    val entry = pending ?: details?.let { id -> state.entries.find { it.id == id } }
    if (entry != null) EntryDialog(state.activities[entry.activityId]?.name ?: deletingName,
        entry, use24, logs) { details = null }
}

@Composable
private fun MonthGrid(state: CalendarState, model: CalendarController) {
    val colors = MaterialTheme.colorScheme
    val month = YearMonth.from(state.date)
    val filter = state.filter
    val count = state.activities.values.count(filter::matches)
    val summary = when {
        filter.ids == null -> "All activities"
        count == 0 -> "No activities selected"
        else -> "$count selected"
    } + if (filter.archived) " (incl. archived)" else ""
    val threshold = with(LocalDensity.current) { 48.dp.toPx() }
    var distance by remember { mutableFloatStateOf(0f) }
    Column(Modifier.fillMaxWidth().background(colors.surface, MaterialTheme.shapes.large)
        .padding(horizontal = 6.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton({ model.move(-1) }, Modifier.semantics { contentDescription = "Previous month" }) {
                Text("\u2039", fontSize = 28.sp)
            }
            Text(state.date.format(monthFormat).uppercase(Locale.ENGLISH), Modifier.weight(1f),
                textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
            IconButton({ model.move(1) }, Modifier.semantics { contentDescription = "Next month" }) {
                Text("\u203A", fontSize = 28.sp)
            }
        }
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(summary, Modifier.weight(1f), color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall)
            TextButton({ model.select(null) }) { Text("Today", color = colors.onSurface) }
        }
        Row {
            for (day in listOf("MO","TU","WE","TH","FR","SA","SU")) {
                Text(day, Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            }
        }
        Crossfade(month, Modifier.draggable(rememberDraggableState { distance += it },
            Orientation.Horizontal, onDragStarted = { distance = 0f }, onDragStopped = {
                if (distance > threshold) model.move(-1)
                if (distance < -threshold) model.move(1)
            }), animationSpec = tween(160)) { displayed ->
            Column {
                for (week in monthCells(displayed).chunked(7)) Row {
                    for (date in week) Box(Modifier.weight(1f)) {
                        if (date != null) DayCell(date, state) { model.select(date) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, state: CalendarState, select: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val chosen = date == state.date
    val today = date == state.today
    val marks = state.dots[date]
    val label = date.format(dayFormat) + (if (today) ", today" else "") +
        ", ${marks?.ids?.size ?: 0} activities"
    Column(Modifier.fillMaxWidth().heightIn(min = 48.dp)
        .clickable(role = Role.Button, onClick = select)
        .semantics { contentDescription = label; selected = chosen },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.sizeIn(minWidth = 30.dp, minHeight = 30.dp)
            .then(if (chosen) Modifier.background(colors.onSurface, CircleShape) else Modifier)
            .then(if (today) Modifier.border(1.dp, colors.onSurfaceVariant, CircleShape) else Modifier),
            contentAlignment = Alignment.Center) {
            Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleSmall,
                color = if (chosen) colors.surface else colors.onSurface)
        }
        Row(Modifier.height(14.dp), horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically) {
            marks?.visible?.forEach { id ->
                val color = ActivityColor.fromKey(state.activities.getValue(id).colorKey)
                Spacer(Modifier.size(5.dp).background(color.color, CircleShape))
            }
            if (marks != null && marks.extra > 0) Text(if (marks.extra < 10) "+${marks.extra}" else "+", fontSize = 9.sp,
                lineHeight = 11.sp, maxLines = 1)
        }
    }
}
