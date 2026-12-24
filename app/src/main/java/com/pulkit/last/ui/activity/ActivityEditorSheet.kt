package com.pulkit.last.ui.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pulkit.last.data.repository.ActivityInput
import com.pulkit.last.ui.components.IconRegistry
import com.pulkit.last.ui.components.PixelGlyph
import com.pulkit.last.ui.home.EditorState
import com.pulkit.last.ui.theme.ActivityColor
import com.pulkit.last.ui.theme.ItemGap
import com.pulkit.last.ui.theme.ScreenPadding

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ActivityEditorSheet(
    state: EditorState,
    change: (ActivityInput) -> Unit,
    cancel: () -> Unit,
    save: () -> Unit
) {
    val saving by rememberUpdatedState(state.saving)
    val sheet = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { !saving || it != SheetValue.Hidden }
    )
    val input = state.input
    val colors = MaterialTheme.colorScheme
    val nameError = state.submitted && input.invalidName
    ModalBottomSheet(
        onDismissRequest = cancel,
        sheetState = sheet,
        containerColor = colors.surface
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding).padding(bottom = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(ItemGap)
        ) {
            Text(if (state.editingId == null) "NEW ACTIVITY." else "EDIT ACTIVITY.", style = MaterialTheme.typography.headlineLarge)
            OutlinedTextField(
                value = input.name,
                onValueChange = { change(input.copy(name = it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Name") },
                leadingIcon = {
                    CompositionLocalProvider(LocalContentColor provides ActivityColor.fromKey(input.colorKey).color) {
                        PixelGlyph(input.iconKey)
                    }
                },
                singleLine = true,
                enabled = !saving,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.medium,
                isError = nameError,
                supportingText = if (nameError) ({ Text("Enter an activity name.") }) else null
            )
            IconPicker(input.iconKey, !saving) { change(input.copy(iconKey = it)) }
            ColorPicker(input.colorKey, !saving) { change(input.copy(colorKey = it)) }
            OutlinedTextField(
                value = input.interval,
                onValueChange = { change(input.copy(interval = it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Preferred interval (optional)") },
                suffix = { Text("days") },
                singleLine = true,
                enabled = !saving,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = MaterialTheme.shapes.medium,
                isError = input.invalidInterval,
                supportingText = if (input.invalidInterval) ({
                    Text("Enter a positive whole number of days or leave blank.")
                }) else null
            )
            if (state.saveFailed) {
                Text("Could not save this activity. Your entries are still here. Try again.",
                    color = colors.error)
            }
            Button(
                onClick = save, enabled = !saving,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = colors.onSurface, contentColor = colors.surface)
            ) { Text(if (saving) "SAVING..." else if (state.editingId == null) "CREATE" else "SAVE") }
            TextButton(onClick = cancel, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel")
            }
        }
    }
}

@Composable
private fun IconPicker(key: String, enabled: Boolean, select: (String) -> Unit) {
    val groups = IconRegistry.categories
    var group by rememberSaveable {
        mutableStateOf(groups.entries.firstOrNull { key in it.value }?.key ?: groups.keys.first())
    }
    val colors = MaterialTheme.colorScheme
    Column {
        Text("ICON", style = MaterialTheme.typography.labelMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            groups.keys.forEach { name ->
                FilterChip(
                    selected = group == name, onClick = { group = name }, enabled = enabled,
                    label = { Text(name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.onSurface, selectedLabelColor = colors.surface
                    )
                )
            }
        }
        FlowRow(Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            groups.getValue(group).forEach { icon ->
                val chosen = icon == key
                Box(
                    Modifier.size(48.dp).clip(MaterialTheme.shapes.medium)
                        .border(if (chosen) 3.dp else 1.dp,
                            if (chosen) colors.primary else colors.outlineVariant, MaterialTheme.shapes.medium)
                        .selectable(chosen, enabled, Role.RadioButton) { select(icon) }
                        .semantics { contentDescription = icon.replace('-', ' ') },
                    contentAlignment = Alignment.Center
                ) { PixelGlyph(icon) }
            }
        }
    }
}

@Composable
private fun ColorPicker(key: String, enabled: Boolean, select: (String) -> Unit) {
    Column {
        Text("COLOUR", style = MaterialTheme.typography.labelMedium)
        FlowRow(Modifier.fillMaxWidth().selectableGroup()) {
            ActivityColor.entries.forEach { option ->
                val chosen = option.key == key
                Box(
                    Modifier.size(48.dp).clip(CircleShape)
                        .selectable(chosen, enabled, Role.RadioButton) { select(option.key) }
                        .semantics { contentDescription = option.name }
                        .padding(4.dp)
                        .border(2.dp, if (chosen) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                        .padding(4.dp).background(option.color, CircleShape)
                )
            }
        }
    }
}
