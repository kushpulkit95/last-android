package com.pulkit.last

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.runtime.mutableIntStateOf
import com.pulkit.last.ui.dashboardSamples
import com.pulkit.last.ui.home.Dashboard
import com.pulkit.last.ui.theme.LASTTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class DashboardDeviceTest {
    @get:Rule val ui = createComposeRule()
    private val count = mutableIntStateOf(0)

    @Before fun render() {
        ui.setContent { LASTTheme { Dashboard(dashboardSamples(count.intValue)) } }
    }

    private fun selectSize(size: Int) {
        ui.runOnIdle { count.intValue = size }
    }

    @Test fun emptyAndSingleActivity() {
        selectSize(0)
        ui.onNodeWithText("No activities yet").assertIsDisplayed()
        ui.onNodeWithText("New Activity").assertExists()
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
                val before = ui.onNodeWithText("New Activity").fetchSemanticsNode().boundsInRoot
                grid.performScrollToIndex(size)
                ui.onAllNodesWithText("New Activity").assertCountEquals(1)
                org.junit.Assert.assertEquals(before, ui.onNodeWithText("New Activity").fetchSemanticsNode().boundsInRoot)
                ui.onNodeWithText("New Activity").assertIsDisplayed()
            }
        }
    }
}
