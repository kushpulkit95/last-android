package com.pulkit.last.ui

import androidx.compose.runtime.Composable
import com.pulkit.last.ui.home.sampleActivities

internal fun dashboardSamples(count: Int) = sampleActivities

@Composable
internal fun SampleControls(count: Int, select: (Int) -> Unit) = Unit
