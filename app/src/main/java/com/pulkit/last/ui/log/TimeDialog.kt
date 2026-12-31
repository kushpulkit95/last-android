package com.pulkit.last.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.window.Dialog
import com.pulkit.last.ui.components.PixelGlyph
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalTime

internal fun clockTime(hour: String, minute: String, use24: Boolean, pm: Boolean): LocalTime? {
    val h = hour.toIntOrNull() ?: return null
    val m = minute.toIntOrNull() ?: return null
    if (m !in 0..59 || h !in (if (use24) 0..23 else 1..12)) return null
    val localHour = if (use24) h else h % 12 + (if (pm) 12 else 0)
    return LocalTime.of(localHour, m)
}

@Composable
internal fun TimeDialog(initial: LocalTime, use24: Boolean, dismiss: () -> Unit, confirm: (LocalTime) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var hour by rememberSaveable(use24) {
        mutableStateOf(if (use24) initial.hour.toString().padStart(2, '0')
            else ((initial.hour + 11) % 12 + 1).toString().padStart(2, '0'))
    }
    var minute by rememberSaveable { mutableStateOf(initial.minute.toString().padStart(2, '0')) }
    var pm by rememberSaveable { mutableStateOf(initial.hour >= 12) }
    val value = clockTime(hour, minute, use24, pm)
    val first = remember(use24) { FocusRequester() }
    Dialog(onDismissRequest = dismiss) {
        Surface(shape = MaterialTheme.shapes.large, color = colors.surface) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("SET TIME", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    PixelGlyph("clock")
                }
                val tile = colors.onSurface.copy(alpha = 0.06f).compositeOver(colors.surface)
                BoxWithConstraints(Modifier.fillMaxWidth().background(tile, MaterialTheme.shapes.medium)
                    .padding(12.dp)) {
                    val scale = LocalDensity.current.fontScale
                    val stack = !use24 && maxWidth < 190.dp * scale
                    val side = !use24 && !stack
                    val fieldWidth = (maxWidth - 20.dp - if (side) 68.dp else 0.dp) / 2
                    // Leave room for both Doto glyphs even with enlarged system text.
                    val digits = minOf(44f, fieldWidth.value / (1.55f * scale))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    key(use24) {
                                        NumberBlock("Hour", hour, digits, Modifier.weight(1f).focusRequester(first),
                                            ImeAction.Next) { hour = it }
                                    }
                                    Text(":", Modifier.width(20.dp), textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = digits.sp))
                                    NumberBlock("Minute", minute, digits, Modifier.weight(1f), ImeAction.Done) { minute = it }
                                }
                                Row {
                                    TimeLabel("HOUR", Modifier.weight(1f))
                                    Spacer(Modifier.width(20.dp))
                                    TimeLabel("MINUTE", Modifier.weight(1f))
                                }
                            }
                            if (side) {
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.width(60.dp).selectableGroup()) {
                                    Period("AM", !pm, Modifier.fillMaxWidth()) { pm = false }
                                    Period("PM", pm, Modifier.fillMaxWidth()) { pm = true }
                                }
                            }
                        }
                        if (stack) Row(Modifier.selectableGroup()) {
                            Period("AM", !pm, Modifier.weight(1f)) { pm = false }
                            Period("PM", pm, Modifier.weight(1f)) { pm = true }
                        }
                    }
                }
                if (value == null) Text("Hour ${if (use24) "0-23" else "1-12"}, minute 0-59")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically) {
                    TextButton(dismiss) { Text("Cancel", color = colors.onSurface) }
                    Spacer(Modifier.width(12.dp))
                    Button({ value?.let(confirm) }, enabled = value != null,
                        modifier = Modifier.heightIn(min = 48.dp), shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.onSurface,
                            contentColor = colors.surface)) { Text("Confirm") }
                }
            }
        }
        LaunchedEffect(first) { first.requestFocus() }
    }
}

@Composable
private fun TimeLabel(text: String, modifier: Modifier) {
    Text(text, modifier.padding(top = 4.dp), textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
}

@Composable
private fun Period(label: String, selected: Boolean, modifier: Modifier, choose: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.heightIn(min = 48.dp)
        .background(if (selected) colors.onSurface else colors.surface, MaterialTheme.shapes.small)
        .selectable(selected, role = Role.RadioButton, onClick = choose),
        contentAlignment = Alignment.Center) {
        Text(label, style = MaterialTheme.typography.titleSmall,
            color = if (selected) colors.surface else colors.onSurfaceVariant)
    }
}

@Composable
private fun NumberBlock(label: String, number: String, digits: Float, modifier: Modifier, ime: ImeAction, change: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    var field by remember { mutableStateOf(TextFieldValue(number)) }
    val ink = colors.onSurface
    CompositionLocalProvider(LocalTextSelectionColors provides TextSelectionColors(ink, ink.copy(alpha = 0.10f))) {
        BasicTextField(field, { next ->
            if (next.text.length <= 2 && next.text.all { it in '0'..'9' }) {
                field = next
                change(next.text)
            }
        }, modifier.heightIn(min = 64.dp)
            .semantics { contentDescription = label }
            .onFocusChanged {
                // Pad only after editing, never move the cursor while typing.
                if (focused && !it.isFocused && field.text.length == 1) {
                    field = TextFieldValue("0" + field.text)
                    change(field.text)
                }
                focused = it.isFocused
                if (focused) field = field.copy(selection = TextRange(0, field.text.length))
            },
            singleLine = true, cursorBrush = SolidColor(ink),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ime),
            textStyle = MaterialTheme.typography.displayMedium.copy(color = ink, textAlign = TextAlign.Center,
                fontSize = digits.sp, lineHeight = (digits * 1.2f).sp),
            decorationBox = { inner ->
                Box(Modifier.padding(bottom = 6.dp), contentAlignment = Alignment.Center) {
                    inner()
                    if (focused) Spacer(Modifier.align(Alignment.BottomCenter).width(32.dp)
                        .height(2.dp).background(ink))
                }
            })
    }
}
