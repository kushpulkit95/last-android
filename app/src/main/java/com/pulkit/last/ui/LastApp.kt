package com.pulkit.last.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulkit.last.Appearance
import com.pulkit.last.ui.components.PixelGlyph
import com.pulkit.last.ui.home.Dashboard
import com.pulkit.last.ui.home.HomeViewModel
import com.pulkit.last.ui.log.LogSheets
import com.pulkit.last.ui.activity.ActivityEditorSheet
import com.pulkit.last.ui.activity.ArchivedActivities
import com.pulkit.last.ui.activity.ManagementMenu
import com.pulkit.last.ui.theme.ItemGap
import com.pulkit.last.ui.theme.ScreenPadding

private enum class Tab(val icon: String) {
    Home("home"), Calendar("calendar"), Settings("sliders")
}

@Composable
internal fun LastApp(model: HomeViewModel, appearance: Appearance, onAppearance: (Appearance) -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    val form by model.form.collectAsStateWithLifecycle()
    val menu by model.management.collectAsStateWithLifecycle()
    var showArchive by rememberSaveable { mutableStateOf(false) }
    form?.let { ActivityEditorSheet(it, model::change, model::cancel, model::save) }
    LogSheets(model.logs)
    menu?.let { ManagementMenu(it, model) }
    val host = remember { SnackbarHostState() }
    val notice by model.logNotice.collectAsStateWithLifecycle()
    LaunchedEffect(notice) {
        val shown = notice ?: return@LaunchedEffect
        val result = host.showSnackbar(
            message = shown.message,
            actionLabel = if (shown.logId != null) "Undo" else null,
            duration = SnackbarDuration.Short
        )
        model.finishNotice(shown, undo = result == SnackbarResult.ActionPerformed)
    }
    RefreshCalendarDate(model)
    val states = rememberSaveableStateHolder()
    BackHandler(tab != Tab.Home) {
        if (showArchive) showArchive = false else tab = Tab.Home
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                states.SaveableStateProvider(tab.name) {
                    when (tab) {
                        Tab.Home -> {
                            val state by model.home.collectAsStateWithLifecycle()
                            val today by model.today.collectAsStateWithLifecycle()
                            val activities = state.activities
                            when {
                                state.loadFailed -> Page("ACTIVITY.") {
                                    Text("Could not load activities.")
                                    Button(onClick = model::retry) { Text("Retry") }
                                }
                                activities == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                                else -> Dashboard(activities, onNewActivity = model::open,
                                    onManage = { model.manage(it, false) }, today = today, onLog = model::quickLog,
                                    onCustomLog = model.logs::open)
                            }
                        }
                        Tab.Calendar -> Page("CALENDAR.") {
                            Text("Calendar preview only. History is coming later.")
                        }
                        Tab.Settings -> if (showArchive) {
                            ArchivedActivities(model) { showArchive = false }
                        } else Page("SETTINGS.") {
                            Text("Appearance", style = MaterialTheme.typography.titleMedium)
                            Column(Modifier.selectableGroup()) {
                                Appearance.entries.forEach { option ->
                                    val selected = appearance == option
                                    Row(
                                        Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                            .selectable(selected, role = Role.RadioButton) {
                                                onAppearance(option)
                                            },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(selected, onClick = null)
                                        Spacer(Modifier.width(ItemGap))
                                        Text(option.label)
                                    }
                                }
                            }
                            Text("Applies to this session", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            OutlinedButton(onClick = { showArchive = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                Text("Archived Activities")
                            }
                        }
                    }
                }
                SnackbarHost(host, Modifier.align(Alignment.BottomCenter))
            }
            BottomTabs(tab) {
                showArchive = false
                tab = it
            }
        }
    }
}

@Composable
private fun Page(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(ItemGap)
    ) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
        content()
    }
}

@Composable
private fun BottomTabs(current: Tab, select: (Tab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    HorizontalDivider(color = colors.outlineVariant)
    Row(Modifier.fillMaxWidth().selectableGroup()) {
        Tab.entries.forEach { tab ->
            val selected = tab == current
            Column(
                Modifier.weight(1f).heightIn(min = 64.dp)
                    .selectable(selected, role = Role.Tab) { select(tab) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PixelGlyph(tab.icon)
                Text(tab.name.uppercase(), style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center)
                Spacer(Modifier.size(6.dp).background(
                    if (selected) colors.primary else Color.Transparent, CircleShape
                ))
            }
        }
    }
}

@Composable
private fun RefreshCalendarDate(model: HomeViewModel) {
    val context = LocalContext.current
    LifecycleResumeEffect(model) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = model.refreshDate()
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        model.refreshDate()
        onPauseOrDispose { context.unregisterReceiver(receiver) }
    }
}
