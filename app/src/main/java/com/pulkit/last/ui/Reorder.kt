package com.pulkit.last.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulkit.last.*
import com.pulkit.last.ui.components.PixelGlyph
import com.pulkit.last.ui.home.HomeViewModel
import com.pulkit.last.ui.theme.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.semantics.*
import kotlinx.coroutines.delay

@Composable
internal fun Reorder(model: HomeViewModel, back: () -> Unit) {
    val records by model.records.collectAsStateWithLifecycle()
    val settings by model.settings.collectAsStateWithLifecycle()
    val rows = records ?: return
    val prefs = settings ?: return
    val active = remember(rows) { rows.filterNot { it.archived }.associateBy { it.id } }
    val original = remember(active, prefs.order) {
        (prefs.order.filter { it in active } + active.keys).distinct()
    }
    var draft by rememberSaveable { mutableStateOf<List<String>?>(null) }
    var discard by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val order = remember(draft, original) {
        draft?.let { (it.filter(active::containsKey) + active.keys).distinct() } ?: original
    }
    val groups = remember(order, prefs.pins) { order.groupBy { it in prefs.pins } }
    fun exit() {
        if (!saving) {
            if (order == original) back() else discard = true
        }
    }
    BackHandler { exit() }
    if (discard) AlertDialog(onDismissRequest = { discard = false },
        title = { Text("Discard changes?") },
        confirmButton = { TextButton(back, colors = neutralText()) { Text("Discard") } },
        dismissButton = { TextButton({ discard = false }, colors = neutralText()) { Text("Keep editing") } })

    val list = rememberLazyListState()
    var dragging by remember { mutableStateOf<String?>(null) }
    var target by remember { mutableStateOf<String?>(null) }
    var y by remember { mutableFloatStateOf(0f) }
    val edge = with(LocalDensity.current) { 44.dp.toPx() }
    fun locate() {
        val info = list.layoutInfo
        val group = groups[dragging in prefs.pins].orEmpty()
        target = info.visibleItemsInfo.firstOrNull {
            y >= it.offset && y < it.offset + it.size && (it.key as? String) in group
        }?.key as? String
    }
    LaunchedEffect(dragging) {
        while (dragging != null) {
            val limit = list.layoutInfo.viewportEndOffset
            val delta = when {
                y < edge -> -edge / 7
                y > limit - edge -> edge / 7
                else -> 0f
            }
            if (delta != 0f) list.scrollBy(delta)
            locate()
            delay(16)
        }
    }

    fun move(id: String, to: String) {
        val group = groups[id in prefs.pins].orEmpty()
        if (to !in group || id == to) return
        val changed = group.toMutableList().apply {
            remove(id)
            add(group.indexOf(to), id)
        }.iterator()
        draft = order.map { if ((it in prefs.pins) == (id in prefs.pins)) changed.next() else it }
    }

    Column(Modifier.fillMaxSize().padding(ScreenPadding)) {
        TextButton(::exit, colors = neutralText()) { Text("‹ Back") }
        LazyColumn(Modifier.weight(1f), state = list, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                Text("REORDER.", style = MaterialTheme.typography.headlineLarge)
                Text("Drag a handle or use the arrows within each group. Saving switches to manual order.")
            }
            if (active.isEmpty()) item { Text("No active activities to reorder.") }
            for (pinned in listOf(true, false)) {
                val group = groups[pinned].orEmpty()
                item { Text(if (pinned) "PINNED" else "OTHER ACTIVITIES",
                    Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.labelMedium) }
                itemsIndexed(group, key = { _, id -> id }) { index, id ->
                    val row = active.getValue(id)
                    val container = LocalPinnableContainer.current
                    if (dragging == id) DisposableEffect(container) {
                        val handle = container?.pin()
                        onDispose { handle?.release() }
                    }
                    Surface(shape = MaterialTheme.shapes.medium,
                        border = if (target == id) BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface) else null) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(48.dp).semantics { contentDescription = "Drag ${row.name}" }
                                .pointerInput(id, order, prefs.pins) {
                                    fun stop() { dragging = null; target = null }
                                    detectDragGestures(
                                        onDragStart = { point ->
                                            val item = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }
                                            if (item != null) {
                                                dragging = id
                                                y = item.offset + item.size / 2f + point.y - size.height / 2f
                                            }
                                        },
                                        onDragEnd = {
                                            locate()
                                            target?.let { move(id, it) }
                                            stop()
                                        },
                                        onDragCancel = { stop() }
                                    ) { change, amount ->
                                        change.consume()
                                        y += amount.y
                                        locate()
                                    }
                                }, contentAlignment = Alignment.Center) { Text("≡") }
                            CompositionLocalProvider(LocalContentColor provides ActivityColor.fromKey(row.colorKey).color) {
                                PixelGlyph(row.iconKey)
                            }
                            Text(row.name, Modifier.weight(1f).padding(6.dp))
                            for (step in listOf(-1, 1)) {
                                val next = group.getOrNull(index + step)
                                val up = step < 0
                                IconButton({ next?.let { move(id, it) } }, enabled = next != null,
                                    modifier = Modifier.semantics {
                                        contentDescription = "Move ${row.name} " + if (up) "up" else "down"
                                    }) { Text(if (up) "↑" else "↓") }
                            }
                        }
                    }
                }
            }
            if (active.isNotEmpty()) item {
                TextButton({ draft = active.keys.toList() }, enabled = !saving, colors = neutralText()) { Text("Reset manual order") }
                Button({
                    saving = true
                    model.saveOrder(order, back).invokeOnCompletion { saving = false }
                }, enabled = !saving, colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onSurface,
                    contentColor = MaterialTheme.colorScheme.surface)) { Text("Save order") }
            }
        }
    }
}
