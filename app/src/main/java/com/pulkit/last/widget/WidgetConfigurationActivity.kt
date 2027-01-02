package com.pulkit.last.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pulkit.last.MainActivity
import com.pulkit.last.R
import com.pulkit.last.ui.components.PixelGlyph
import com.pulkit.last.ui.neutralText
import com.pulkit.last.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WidgetConfigurationActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val key = AppWidgetManager.EXTRA_APPWIDGET_ID
        val number = intent.getIntExtra(key, AppWidgetManager.INVALID_APPWIDGET_ID)
        val result = Intent().putExtra(key, number)
        setResult(RESULT_CANCELED, result)
        if (!ownsWidget(number)) {
            finish()
            return
        }
        val model by viewModels<WidgetConfiguration> {
            viewModelFactory { initializer { WidgetConfiguration(application, number) } }
        }
        enableEdgeToEdge()
        setContent {
            val options by model.choices.collectAsStateWithLifecycle()
            val state by model.save.collectAsStateWithLifecycle()
            val failed by model.failed.collectAsStateWithLifecycle()
            val recovery by backups.state.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val dark = options?.settings?.theme?.isDark(systemDark) ?: systemDark
            LaunchedEffect(dark) {
                val bars = androidx.activity.SystemBarStyle.auto(0, 0) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            val busy = state == Save.Writing || state == Save.Complete
            BackHandler(busy) {}
            LaunchedEffect(state) {
                if (state == Save.Complete) {
                    setResult(RESULT_OK, result)
                    finish()
                }
            }
            LASTTheme(dark) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = ScreenPadding)) {
                        TextButton({ finish() }, enabled = !busy, colors = neutralText()) { Text("‹ Back") }
                        val current = options
                        when {
                            failed || recovery.error -> Text("Data unavailable. Open LAST. and try again.")
                            current == null || recovery.session !== current.session -> CircularProgressIndicator()
                            else -> Picker(current, state, { model.confirm(current, it) }) {
                                startActivity(Intent(this@WidgetConfigurationActivity, MainActivity::class.java))
                                finish()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ColumnScope.Picker(options: Choices, save: Save, confirm: (Tracked) -> Unit, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var selection by rememberSaveable(options.original) { mutableStateOf(options.original.uuid) }
    val selected = preselect(options.rows, selection)
    val enabled = save == Save.Idle || save == Save.Error
    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ItemGap)) {
        item {
            Text("WIDGET.", style = MaterialTheme.typography.headlineLarge)
            Text("Choose what you want to remember.")
        }
        if (options.rows.isEmpty()) item {
            Text("No active activities yet.", style = MaterialTheme.typography.titleMedium)
            Text("Create an activity in LAST. before configuring a widget.")
            TextButton(open, colors = neutralText()) { Text("Open LAST.") }
        } else {
            if (selected != null) item { ModulePreview(selected) }
            items(options.rows, key = { it.id }) { row ->
                val checked = row.id == selected?.id
                Surface(shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, if (checked) colors.onSurface else colors.outlineVariant)) {
                    Row(Modifier.fillMaxWidth().selectable(checked, enabled, Role.RadioButton) { selection = row.id }
                        .padding(ScreenPadding), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ItemGap)) {
                        CompositionLocalProvider(LocalContentColor provides row.color.color) { PixelGlyph(row.icon) }
                        Column(Modifier.weight(1f)) {
                            Text(row.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(row.summary, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        }
                        RadioButton(checked, null, colors = RadioButtonDefaults.colors(
                            selectedColor = colors.onSurface, unselectedColor = colors.onSurfaceVariant))
                    }
                }
            }
        }
    }
    if (save == Save.Error) Text("Could not save. Check your selection and try again.")
    if (options.rows.isNotEmpty()) Button({ selected?.let(confirm) },
        Modifier.fillMaxWidth().padding(vertical = ItemGap).heightIn(min = 48.dp),
        enabled = enabled && selected != null, colors = ButtonDefaults.buttonColors(
            containerColor = colors.onSurface, contentColor = colors.surface)) {
        Text(if (options.original.uuid == null) "Add widget" else "Save widget")
    }
}

@Composable
private fun ModulePreview(row: Tracked) {
    val context = LocalContext.current
    val ink = colorResource(R.color.widget_ink)
    val counter by produceState<android.graphics.Bitmap?>(null, row.digits) {
        value = withContext(Dispatchers.Default) { counterBitmap(context, row.digits) }
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(Modifier.width(180.dp).background(colorResource(R.color.widget_surface), RoundedCornerShape(24.dp))
            .padding(ScreenPadding), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompositionLocalProvider(LocalContentColor provides row.color.widgetTint(isSystemInDarkTheme())) { PixelGlyph(row.icon) }
                Text(" " + row.name.uppercase(), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    counter?.let { Image(it.asImageBitmap(), row.summary, Modifier.height(40.dp),
                        colorFilter = ColorFilter.tint(ink)) }
                    Text(if (row.stats.elapsedDays == null) "NEVER" else "DAYS AGO", color = ink, style = MaterialTheme.typography.labelSmall)
                }
                Image(painterResource(R.drawable.widget_plus), "Quick log preview", Modifier.size(48.dp))
            }
            Text(row.last, color = ink, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
