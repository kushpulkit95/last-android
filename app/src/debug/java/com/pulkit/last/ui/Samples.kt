package com.pulkit.last.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pulkit.last.ui.home.sampleActivities
import com.pulkit.last.ui.components.IconRegistry

internal fun dashboardSamples(count: Int) = if (count == sampleActivities.size) sampleActivities else {
    val icons = IconRegistry.categories.values.flatten()
    List(count) { index ->
        val sample = sampleActivities[index % sampleActivities.size]
        if (index == 0) sample.copy(
            name = "Evening walk around the neighbourhood and stretching",
            daysAgo = null, thisWeek = 0
        ) else sample.copy(name = "${sample.name} ${index + 1}", iconKey = icons[index % icons.size])
    }
}

@Composable
internal fun SampleControls(count: Int, select: (Int) -> Unit) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Text("Debug sample size", style = MaterialTheme.typography.titleMedium)
    FlowRow(Modifier.selectableGroup()) {
        listOf(0, 1, 6, 20, 50).forEach { size ->
            val selected = count == size
            Row(
                Modifier.heightIn(min = 48.dp).widthIn(min = 56.dp)
                    .selectable(selected, role = Role.RadioButton) { select(size) }
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected, onClick = null)
                Text(size.toString())
            }
        }
    }
}
