package com.pulkit.last.ui.home

import com.pulkit.last.ui.components.PixelGlyph
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulkit.last.ui.theme.ItemGap

@Composable
internal fun ActivityCard(activity: ActivitySummary, compact: Boolean, onManage: () -> Unit, onLog: () -> Unit, onCustomLog: () -> Unit, onDetails: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val largeText = LocalDensity.current.fontScale > 1.3f
    Surface(
        modifier = Modifier.fillMaxWidth()
            .pointerInput(activity) { detectTapGestures(onTap = { onDetails() }, onLongPress = { onManage() }) }
            .semantics {
                stateDescription = if (activity.pinned) "Pinned" else "Unpinned"
                onClick("Open activity details") { onDetails(); true }
                customActions = listOf(CustomAccessibilityAction("Manage activity") {
                    onManage()
                    true
                })
            },
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        if (compact && largeText) {
            Column(Modifier.padding(ItemGap)) {
                ActivityHeading(activity, onManage, singleLine = !compact)
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColorBar(activity)
                    Column(Modifier.weight(1f)) {
                        ElapsedCounter(activity.daysAgo, compact = true)
                        WeeklyCount(activity.thisWeek)
                    }
                    QuickLogButton(activity.name, onLog, onCustomLog)
                }
            }
        } else if (compact) {
            Row(
                Modifier.padding(horizontal = ItemGap, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ColorBar(activity)
                ManageIcon(activity, onManage)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ActivityName(activity.name)
                    WeeklyCount(activity.thisWeek)
                }
                Box(Modifier.widthIn(max = 84.dp)) {
                    ElapsedCounter(activity.daysAgo, compact = true)
                }
                QuickLogButton(activity.name, onLog, onCustomLog)
            }
        } else {
            Column(Modifier.padding(ItemGap)) {
                ActivityHeading(activity, onManage, singleLine = !compact)
                Row(
                    Modifier.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ColorBar(activity)
                    Spacer(Modifier.width(10.dp))
                    ElapsedCounter(activity.daysAgo, compact = false)
                }
                HorizontalDivider(color = colors.outlineVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { WeeklyCount(activity.thisWeek) }
                    QuickLogButton(activity.name, onLog, onCustomLog)
                }
            }
        }
    }
}

@Composable
private fun ManageIcon(activity: ActivitySummary, onManage: () -> Unit) {
    // Compose expands a small clickable glyph to the minimum touch target.
    Box(Modifier.clickable(role = Role.Button, onClick = onManage)
        .semantics { contentDescription = "Manage ${activity.name}" }) {
        PixelGlyph(activity.iconKey)
        if (activity.pinned) {
            Box(Modifier.align(Alignment.TopEnd).offset(6.dp, (-5).dp)
                .size(13.dp).background(MaterialTheme.colorScheme.surface, CircleShape)) {
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                    PixelGlyph("pin")
                }
            }
        }
    }
}

@Composable
private fun ActivityHeading(activity: ActivitySummary, onManage: () -> Unit, singleLine: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ManageIcon(activity, onManage)
        Spacer(Modifier.width(8.dp))
        ActivityName(activity.name, Modifier.weight(1f), singleLine)
    }
}

@Composable
private fun ColorBar(activity: ActivitySummary) {
    Spacer(Modifier.size(4.dp, 48.dp).background(activity.color.color, CircleShape))
}

@Composable
private fun ActivityName(name: String, modifier: Modifier = Modifier, singleLine: Boolean = false) {
    Text(
        name.uppercase(),
        modifier.clearAndSetSemantics { contentDescription = name },
        style = MaterialTheme.typography.titleSmall,
        maxLines = if (singleLine) 1 else 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun WeeklyCount(count: Int) {
    Text("$count THIS WEEK", style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ElapsedCounter(days: Long?, compact: Boolean) {
    val label = when (days) {
        null -> "Never logged"
        0L -> "Today"
        1L -> "Day ago"
        else -> "Days ago"
    }
    Column(
        Modifier.clearAndSetSemantics {
            contentDescription = if (days == null || days == 0L) label else "$days $label"
        },
        horizontalAlignment = if (compact) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Text(
            days?.toString()?.padStart(2, '0') ?: "--",
            style = if (compact) MaterialTheme.typography.headlineLarge
                else MaterialTheme.typography.displayMedium,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp,
                maxFontSize = if (compact) 32.sp else 42.sp)
        )
        Text(
            label.uppercase(),
            maxLines = if (compact) Int.MAX_VALUE else 1,
            autoSize = if (compact) null else TextAutoSize.StepBased(8.sp, 12.sp),
            style = MaterialTheme.typography.labelMedium,
            color = if (days == 0L) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QuickLogButton(name: String, onLog: () -> Unit, onCustomLog: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .combinedClickable(role = Role.Button, onClick = onLog,
                onLongClickLabel = "Log with date, time and note", onLongClick = onCustomLog)
            .semantics { contentDescription = "Quick log $name" }
            .padding(5.dp).background(colors.onSurface, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.surface) {
            PixelGlyph("plus")
        }
    }
}
