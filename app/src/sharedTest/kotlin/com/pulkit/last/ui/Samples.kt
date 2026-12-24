package com.pulkit.last.ui

import com.pulkit.last.ui.home.sampleActivities
import com.pulkit.last.ui.components.IconRegistry

internal fun dashboardSamples(count: Int) = if (count == sampleActivities.size) sampleActivities else {
    val icons = IconRegistry.categories.values.flatten()
    List(count) { index ->
        val sample = sampleActivities[index % sampleActivities.size]
        if (index == 0) sample.copy(
            name = "Evening walk around the neighbourhood and stretching",
            daysAgo = null, thisWeek = 0
        ) else sample.copy(id = index.toString(), name = "${sample.name} ${index + 1}", iconKey = icons[index % icons.size])
    }
}
