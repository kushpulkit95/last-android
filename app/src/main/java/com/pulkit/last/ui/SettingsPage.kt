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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.core.net.toUri
import android.content.Intent

@Composable
internal fun neutralText() = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)

private enum class Picker { Theme, Dashboard, Sort }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsPage(model: HomeViewModel, navigate: (String) -> Unit, archive: () -> Unit) {
    val state by model.settings.collectAsStateWithLifecycle()
    val prefs = state ?: return
    val rows by model.records.collectAsStateWithLifecycle()
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(ItemGap)) {
        Text("SETTINGS.", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
        Section("APPEARANCE") {
            Setting("sun", "Theme", prefs.theme.label) { picker = Picker.Theme }
            Rule()
            Setting("grid", "Dashboard layout", prefs.layout.label()) { picker = Picker.Dashboard }
        }
        Section("ACTIVITY ORGANISATION") {
            Setting("sliders", "Sort activities", prefs.sort.label) { picker = Picker.Sort }
            Rule()
            Setting("list", "Reorder activities") { navigate("reorder") }
        }
        Section("PREFERENCES") {
            Row(rowStyle.toggleable(prefs.haptics, role = Role.Switch) { enabled ->
                model.update { it.copy(haptics = enabled) }
            }.padding(horizontal = ItemGap), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ItemGap)) {
                PixelGlyph("heart")
                Text("Haptic feedback", Modifier.weight(1f))
                Switch(prefs.haptics, null, colors = SwitchDefaults.colors(
                    checkedTrackColor = MaterialTheme.colorScheme.onSurface,
                    checkedThumbColor = MaterialTheme.colorScheme.surface,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surface,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant))
            }
        }
        Section("DATA MANAGEMENT") {
            Setting("archive", "Archived Activities", rows?.count { it.archived }?.toString(), archive)
            Rule()
            Setting("folder", "Backup & restore") { navigate("backup") }
        }
        Section("ABOUT") { Setting("user", "About LAST.") { navigate("about") } }
    }
    picker?.let { mode ->
        ModalBottomSheet(onDismissRequest = { picker = null }, containerColor = MaterialTheme.colorScheme.background) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(ScreenPadding)) {
                when (mode) {
                    Picker.Theme -> Appearance.entries.forEach { option ->
                        Choice(option.label, prefs.theme == option, option.isDark(isSystemInDarkTheme()), true) {
                            model.update { it.copy(theme = option) }
                            picker = null
                        }
                    }
                    Picker.Dashboard -> Layout.entries.forEach { option ->
                        Choice(option.label(), prefs.layout == option,
                            prefs.theme.isDark(isSystemInDarkTheme()), option == Layout.GRID) {
                            model.update { it.copy(layout = option) }
                            picker = null
                        }
                    }
                    Picker.Sort -> Sort.entries.forEach { option ->
                        Choice(option.label, prefs.sort == option) {
                            model.update { it.copy(sort = option) }
                            picker = null
                        }
                    }
                }
            }
        }
    }
}

private fun Layout.label() = if (this == Layout.GRID) "Grid" else "List"
private val rowStyle = Modifier.fillMaxWidth().heightIn(min = 56.dp)

@Composable
private fun Choice(label: String, selected: Boolean, night: Boolean? = null, grid: Boolean = false, apply: () -> Unit) {
    Row(rowStyle.selectable(selected, role = Role.RadioButton, onClick = apply).padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(ItemGap), verticalAlignment = Alignment.CenterVertically) {
        if (night != null) {
            val scheme = if (night) dark else light
            Column(Modifier.width(76.dp).background(scheme.background, MaterialTheme.shapes.small)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small).padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Spacer(Modifier.size(24.dp, 4.dp).background(scheme.onSurface))
                repeat(2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(if (grid) 2 else 1) {
                            Spacer(Modifier.weight(1f).height(14.dp).background(scheme.onSurface.copy(alpha = .24f)))
                        }
                    }
                }
            }
        }
        Text(label, Modifier.weight(1f))
        RadioButton(selected, null, colors = RadioButtonDefaults.colors(
            selectedColor = MaterialTheme.colorScheme.onSurface,
            unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant))
    }
}

@Composable
internal fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(content = content)
    }
}

@Composable
private fun Rule() = HorizontalDivider(Modifier.padding(horizontal = ItemGap), color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun Setting(icon: String, title: String, value: String? = null, action: (() -> Unit)? = null) {
    Row(rowStyle.then(if (action != null) Modifier.clickable(onClick = action) else Modifier).padding(ItemGap),
        horizontalArrangement = Arrangement.spacedBy(ItemGap), verticalAlignment = Alignment.CenterVertically) {
        PixelGlyph(icon)
        Text(title, Modifier.weight(1.3f))
        if (value != null) Text(value, Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null) Text("›")
    }
}

@Composable
internal fun About(back: () -> Unit) {
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
    var license by rememberSaveable { mutableStateOf<String?>(null) }
    val url = "https://github.com/kushpulkit95/last-android"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(ItemGap)) {
        TextButton(back, colors = neutralText()) { Text("‹ Back") }
        Text("LAST.", style = MaterialTheme.typography.headlineLarge)
        Text("LIFE, REMEMBERED.", style = MaterialTheme.typography.labelMedium)
        Text("A little less to remember.", style = MaterialTheme.typography.titleLarge)
        Text("An offline-first activity tracker built for awareness, not pressure.")
        Text("Designed & developed by Pulkit Kush.")
        Text("Version $version")
        Setting("folder", "Source repository") {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
            } catch (_: android.content.ActivityNotFoundException) {
                android.widget.Toast.makeText(context, url, android.widget.Toast.LENGTH_LONG).show()
            }
        }
        Section("OPEN-SOURCE LICENCES") {
            Setting("grid", "Doto · SIL OFL 1.1") { license = "Doto-OFL.txt" }
            Rule()
            Setting("list", "Pixelarticons · MIT") { license = "Pixelarticons-LICENSE.txt" }
            Rule()
            Setting("sliders", "AndroidX, Kotlin and coroutines · Apache 2.0") { license = "Apache-2.0.txt" }
        }
    }
    license?.let { file ->
        val body by produceState("", file) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                context.assets.open(file).bufferedReader().use { it.readText() }
            }
        }
        AlertDialog(onDismissRequest = { license = null },
            text = { Text(body, Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton({ license = null }, colors = neutralText()) { Text("Close") } })
    }
}
