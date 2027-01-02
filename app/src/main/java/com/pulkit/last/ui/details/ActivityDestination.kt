package com.pulkit.last.ui.details

import android.text.format.DateFormat
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulkit.last.ui.calendar.summary
import com.pulkit.last.ui.components.PixelGlyph
import com.pulkit.last.ui.home.*
import com.pulkit.last.ui.log.*
import com.pulkit.last.ui.theme.*
import kotlinx.coroutines.flow.catch
import java.text.DecimalFormat

@Composable
internal fun ActivityDestination(
    id: String, full: Boolean, model: HomeViewModel, host: SnackbarHostState,
    back: () -> Unit, missing: () -> Unit, viewAll: () -> Unit
) {
    var failed by remember(id) { mutableStateOf(false) }
    val source = remember(id, model) { model.details(id).catch { failed = true } }
    val current by source.collectAsStateWithLifecycle(initialValue = null)
    if (failed) {
        TextButton(back) { Text("Could not load activity. Go back") }
        return
    }
    val state = current ?: return
    val row = state.activity
    if (row == null) {
        LaunchedEffect(id) { missing() }
        return
    }
    val activity = row.summary()
    val use24 = DateFormat.is24HourFormat(LocalContext.current)
    val colors = MaterialTheme.colorScheme
    val logs = model.logs
    var inspecting by rememberSaveable(id) { mutableStateOf<String?>(null) }
    val visibleDays = if (full) state.days else state.recent
    val previewKeys = state.recent.map { it.date.toString() }
    var expanded by rememberSaveable(id) { mutableStateOf(listOf<String>()) }
    LaunchedEffect(previewKeys) {
        expanded = expanded.filter { it in previewKeys }
    }
    val density = LocalDensity.current
    var clearance by remember { mutableStateOf(0.dp) }
    Column(Modifier.fillMaxSize().padding(horizontal = ScreenPadding)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(back, Modifier.semantics { contentDescription = "Back" }) {
                Text("\u2039", fontSize = 30.sp)
            }
            if (full) {
                CompositionLocalProvider(LocalContentColor provides activity.color.color) {
                    PixelGlyph(activity.iconKey)
                }
            }
            Text(if (full) activity.name else if (row.archived) "ARCHIVED" else "ACTIVITY.",
                Modifier.weight(1f).padding(horizontal = 8.dp).semantics { heading() },
                style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!full) IconButton({ model.manage(activity, row.archived) },
                Modifier.semantics { contentDescription = "Activity options" }) {
                Text("\u2022\u2022\u2022")
            }
        }
        if (full) Row(Modifier.fillMaxWidth().padding(vertical = ItemGap),
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text("HISTORY.", style = MaterialTheme.typography.titleSmall)
            Text(logCount(state.stats.totalCount), style = MaterialTheme.typography.labelMedium)
        }
        Box(Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = clearance + ScreenPadding)) {
                if (!full) {
                    item { Overview(activity, state, use24) }
                    item {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("RECENT HISTORY", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                            if (state.days.isNotEmpty()) TextButton(viewAll) {
                                Text("View All History", color = colors.onSurface)
                            }
                        }
                    }
                }
                historyRows(visibleDays, colors.surface, use24,
                    expanded = if (full) null else expanded,
                    toggle = { key -> expanded = if (key in expanded) expanded - key else expanded + key },
                    edit = { logs.edit(activity, it) }, details = { inspecting = it.id },
                    delete = logs::requestDelete)
            }
            Column(Modifier.align(Alignment.BottomEnd)
                .onSizeChanged { clearance = with(density) { it.height.toDp() } },
                horizontalAlignment = Alignment.End) {
                SnackbarHost(host)
                if (!full && !row.archived) {
                    Box(Modifier.padding(bottom = ScreenPadding).size(56.dp)
                        .shadow(3.dp, CircleShape).clip(CircleShape).background(colors.onSurface)
                        .combinedClickable(role = Role.Button, onClick = { model.quickLog(activity) },
                            onLongClickLabel = "Log with date, time and note",
                            onLongClick = { logs.open(activity) })
                        .semantics { contentDescription = "Quick log ${activity.name}" },
                        contentAlignment = Alignment.Center) {
                        CompositionLocalProvider(LocalContentColor provides colors.surface) { PixelGlyph("plus") }
                    }
                }
            }
        }
    }
    val entry = logs.deleting ?: inspecting?.let { key ->
        state.days.asSequence().flatMap { it.entries }.find { it.id == key }
    }
    if (entry != null) EntryDialog(activity.name, entry, use24, logs) { inspecting = null }
}

@Composable
private fun Overview(activity: ActivitySummary, state: DetailsState, use24: Boolean) {
    val colors = MaterialTheme.colorScheme
    val stats = state.stats
    val days = stats.elapsedDays
    Column(Modifier.fillMaxWidth().padding(vertical = ScreenPadding),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(68.dp), contentAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides activity.color.color) {
                Box(Modifier.scale(2.6f)) { PixelGlyph(activity.iconKey) }
            }
        }
        Text(activity.name, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(days?.toString()?.padStart(2, '0') ?: "--",
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 84.sp, lineHeight = 92.sp),
            maxLines = 1, autoSize = TextAutoSize.StepBased(14.sp, 84.sp))
        Text(when (days) {
            null -> "Never logged"
            0L -> "Today"
            1L -> "Day ago"
            else -> "Days ago"
        }, style = MaterialTheme.typography.titleSmall)
        state.last?.let {
            Text("${it.recordedDate}  \u00b7  ${it.exactTime(use24)}",
                color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(ItemGap)) {
            Metric("This Week", stats.weekCount.toString())
            Metric("This Month", stats.monthCount.toString())
        }
        Spacer(Modifier.height(ItemGap))
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(ItemGap)) {
            Metric("Average Interval", stats.averageDays?.let { DecimalFormat("0.##").format(it) } ?: "--",
                stats.averageDays?.let { if (it == 1.0) "day" else "days" })
            Metric("Total Logs", stats.totalCount.toString())
        }
        val interval = activity.preferredIntervalDays
        if (interval != null) {
            Spacer(Modifier.height(ItemGap))
            Column(Modifier.fillMaxWidth().background(colors.surface, MaterialTheme.shapes.medium)
                .padding(ScreenPadding)) {
                Text("Preferred interval: ${duration(interval.toLong())}", style = MaterialTheme.typography.titleSmall)
                Text(intervalStatus(interval, days).orEmpty(), color =
                    if (days != null && days > interval) colors.primary else colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RowScope.Metric(label: String, value: String, unit: String? = null) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.weight(1f).fillMaxHeight().background(colors.surface, MaterialTheme.shapes.medium)
        .padding(ItemGap).semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = colors.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.headlineLarge,
                maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, 32.sp))
            if (unit != null) Text(" $unit", style = MaterialTheme.typography.bodySmall)
        }
    }
}
