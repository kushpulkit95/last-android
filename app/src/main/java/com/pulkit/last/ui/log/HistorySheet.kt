@file:OptIn(ExperimentalMaterial3Api::class)

package com.pulkit.last.ui.log

import android.text.format.DateFormat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulkit.last.ui.components.PixelGlyph
import com.pulkit.last.ui.home.ActivitySummary
import com.pulkit.last.ui.theme.ItemGap
import com.pulkit.last.ui.theme.ScreenPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*

@Composable
internal fun HistorySheet(activity: ActivitySummary, controller: LogController) {
    var failed by remember { mutableStateOf(false) }
    val flow = remember(activity.id) {
        controller.entries(activity.id).map(::groupHistory).flowOn(Dispatchers.Default).catch { failed = true }
    }
    val days by flow.collectAsStateWithLifecycle(initialValue = null)
    // Measure the populated list rather than opening an empty sheet first.
    if (days == null && !failed) return
    val use24 = DateFormat.is24HourFormat(LocalContext.current)
    var detailsId by rememberSaveable { mutableStateOf<String?>(null) }
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = controller::dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetGesturesEnabled = false, dragHandle = null,
        containerColor = colors.surface, contentColor = colors.onSurface) {
        val scroll = rememberLazyListState()
        var expanded by rememberSaveable { mutableStateOf(false) }
        // Constrain the actual list viewport. A partially translated full-height
        // sheet would leave the last rows below the screen with gestures disabled.
        BoxWithConstraints {
            val minimum = 220.dp + 110.dp * LocalDensity.current.fontScale
            val partial = maxOf(minimum, maxHeight * 0.55f).coerceAtMost(maxHeight)
            val limit by animateDpAsState(if (expanded) maxHeight else partial, tween(200))
            Column(Modifier.fillMaxWidth().heightIn(max = limit).padding(horizontal = ScreenPadding)) {
                val scrollable = scroll.canScrollForward || scroll.canScrollBackward
                HistoryHandle(expanded, partial < this@BoxWithConstraints.maxHeight && (expanded || scrollable)) {
                    expanded = it
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CompositionLocalProvider(LocalContentColor provides activity.color.color) {
                        PixelGlyph(activity.iconKey)
                    }
                    Spacer(Modifier.width(ItemGap))
                    Text(activity.name, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge)
                    IconButton(controller::dismiss, Modifier.size(48.dp).semantics { contentDescription = "Close history" }) {
                        Box(Modifier.rotate(45f)) { PixelGlyph("plus") }
                    }
                }
                if (failed) Text("Could not load history. Reopen to retry.")
                else ActivityHistory(days.orEmpty(), scroll, use24, controller::edit,
                    { detailsId = it.id }, controller::requestDelete)
            }
        }
    }
    val pending = controller.deleting
    val entry = pending ?: detailsId?.let { id ->
        days.orEmpty().asSequence().flatMap { it.entries }.firstOrNull { it.id == id }
    } ?: return
    EntryDialog(activity.name, entry, use24, controller) { detailsId = null }
}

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

@Composable
private fun HistoryHandle(expanded: Boolean, enabled: Boolean, resize: (Boolean) -> Unit) {
    val threshold = with(LocalDensity.current) { 16.dp.toPx() }
    var distance by remember { mutableFloatStateOf(0f) }
    val action = if (expanded) "Collapse history" else "Expand history"
    val controls = if (!enabled) Modifier else Modifier
        .semantics { contentDescription = action }
        .clickable(role = Role.Button) { resize(!expanded) }
        .draggable(rememberDraggableState { distance += it }, Orientation.Vertical,
            onDragStarted = { distance = 0f },
            onDragStopped = {
                if (distance < -threshold) resize(true)
                if (distance > threshold) resize(false)
            })
    Box(Modifier.fillMaxWidth().height(48.dp).then(controls), contentAlignment = Alignment.Center) {
        BottomSheetDefaults.DragHandle()
    }
}
