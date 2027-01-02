package com.pulkit.last.ui.home

import com.pulkit.last.ui.theme.ActivityColor

internal data class ActivitySummary(
    val name: String,
    val iconKey: String,
    val color: ActivityColor,
    val daysAgo: Long?,
    val thisWeek: Int,
    val id: String = name,
    val preferredIntervalDays: Int? = null,
    val pinned: Boolean = false
)

internal val sampleActivities = listOf(
    ActivitySummary("Shampoo", "shower", ActivityColor.Blue, 2, 3),
    ActivitySummary("Vitamin D", "capsule", ActivityColor.Orange, 6, 1),
    ActivitySummary("Diary", "book", ActivityColor.Purple, 1, 4),
    ActivitySummary("Workout", "weights", ActivityColor.Green, 0, 4),
    ActivitySummary("Haircut", "scissors", ActivityColor.Red, 19, 0),
    ActivitySummary("Laundry", "washer", ActivityColor.Pink, null, 0)
)
