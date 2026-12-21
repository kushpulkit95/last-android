package com.pulkit.last

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class DashboardDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun selectSize(size: Int) {
        ui.onNodeWithText("SETTINGS").performClick()
        ui.onNodeWithText(size.toString()).performScrollTo().performClick()
        ui.onNodeWithText("HOME").performClick()
    }

    @Test fun emptyAndSingleActivity() {
        selectSize(0)
        ui.onNodeWithText("No activities yet").assertIsDisplayed()
        ui.onNodeWithText("NEW ACTIVITY").assertExists()
        selectSize(1)
        ui.onNodeWithText("1 ACTIVITY").assertIsDisplayed()
        ui.onNodeWithContentDescription("Never logged").assertExists()
    }

    @Test fun bothLayoutsReachTheEnd() {
        for (size in listOf(20, 50)) {
            selectSize(size)
            for (layout in listOf("Grid view", "List view")) {
                val grid = ui.onNode(hasScrollToIndexAction())
                grid.performScrollToIndex(0)
                ui.onNodeWithContentDescription(layout).performClick().assertIsSelected()
                grid.performScrollToIndex(size + 1)
                ui.onNodeWithText("NEW ACTIVITY").assertIsDisplayed()
            }
        }
    }
}
