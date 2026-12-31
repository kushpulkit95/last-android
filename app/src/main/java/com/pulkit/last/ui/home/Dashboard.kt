package com.pulkit.last.ui.home

import com.pulkit.last.ui.components.PixelGlyph
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pulkit.last.ui.theme.ItemGap
import com.pulkit.last.ui.theme.LASTTheme
import com.pulkit.last.ui.theme.ScreenPadding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun Dashboard(
    activities: List<ActivitySummary>,
    onNewActivity: () -> Unit = {},
    onManage: (ActivitySummary) -> Unit = {},
    initiallyGrid: Boolean = true,
    today: LocalDate = LocalDate.now(),
    onLog: (ActivitySummary) -> Unit = {},
    onCustomLog: (ActivitySummary) -> Unit = {}
) {
    var grid by rememberSaveable { mutableStateOf(initiallyGrid) }
    val largeText = LocalDensity.current.fontScale > 1.3f
    Surface(color = MaterialTheme.colorScheme.background) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (grid && !largeText) 2 else 1),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(ItemGap),
            verticalArrangement = Arrangement.spacedBy(ItemGap)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                DashboardHeader(activities.size, grid, today) { grid = it }
            }
            if (activities.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.padding(vertical = ItemGap)) {
                        Text("No activities yet", style = MaterialTheme.typography.titleMedium)
                        Text("Your activities will appear here.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(activities, key = { it.id }) { activity ->
                ActivityCard(activity, compact = !grid, onManage = { onManage(activity) },
                    onLog = { onLog(activity) }, onCustomLog = { onCustomLog(activity) })
            }
            item(span = { GridItemSpan(maxLineSpan) }) { NewActivityButton(onNewActivity) }
        }
    }
}

@Composable
private fun DashboardHeader(count: Int, grid: Boolean, today: LocalDate, onLayout: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val date = today.format(DateTimeFormatter.ofPattern("EEE, dd MMM", Locale.ENGLISH))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("LAST.", style = type.titleLarge)
                Spacer(Modifier.width(8.dp))
                Text("Life, remembered.", style = type.bodySmall, color = colors.onSurfaceVariant)
            }
            Text(date.uppercase(), style = type.labelMedium, color = colors.onSurfaceVariant)
        }
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Row(Modifier.semantics { heading() }, verticalAlignment = Alignment.Bottom) {
                Text("ACTIVITY", style = type.headlineLarge)
                Spacer(Modifier.padding(start = 4.dp, bottom = 7.dp)
                    .size(8.dp).background(colors.primary, CircleShape))
            }
            LayoutSwitch(grid, onLayout)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (count == 1) "1 ACTIVITY" else "$count ACTIVITIES", style = type.labelMedium)
            if (count > 1) Text("SORT \u2195", Modifier.semantics { disabled() },
                style = type.labelMedium, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun LayoutSwitch(grid: Boolean, onLayout: (Boolean) -> Unit) {
    val shape = MaterialTheme.shapes.medium
    val colors = MaterialTheme.colorScheme
    Row(Modifier.selectableGroup().clip(shape).border(1.dp, colors.outlineVariant, shape)) {
        for (isGrid in listOf(true, false)) {
            val selected = grid == isGrid
            Box(
                Modifier.size(48.dp).clip(shape)
                    .background(if (selected) colors.outlineVariant else Color.Transparent)
                    .selectable(selected, role = Role.RadioButton) { onLayout(isGrid) }
                    .semantics { contentDescription = if (isGrid) "Grid view" else "List view" },
                contentAlignment = Alignment.Center
            ) {
                PixelGlyph(if (isGrid) "grid" else "list")
            }
        }
    }
}

@Composable
private fun NewActivityButton(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(ItemGap),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PixelGlyph("plus")
        Spacer(Modifier.width(ItemGap))
        Text("NEW ACTIVITY", style = MaterialTheme.typography.titleSmall)
    }
}

@Preview(name = "Grid light", widthDp = 390, heightDp = 860)
@Composable
private fun GridLight() = LASTTheme(false) { Dashboard(sampleActivities) }

@Preview(name = "Grid dark", widthDp = 390, heightDp = 860)
@Composable
private fun GridDark() = LASTTheme(true) { Dashboard(sampleActivities) }

@Preview(name = "List light", widthDp = 390, heightDp = 860)
@Composable
private fun ListLight() = LASTTheme(false) { Dashboard(sampleActivities, initiallyGrid = false) }

@Preview(name = "List dark", widthDp = 390, heightDp = 860)
@Composable
private fun ListDark() = LASTTheme(true) { Dashboard(sampleActivities, initiallyGrid = false) }
