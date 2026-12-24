package com.pulkit.last

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.pulkit.last.data.repository.ActivityInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RestartDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    // Run once with -e restart write, then in a fresh instrumentation process with -e restart read.
    @Test fun savedIntervalSurvivesRelaunch() {
        val app = ui.activity.application as LastApplication
        check(app.packageName == "com.pulkit.last.isolated")
        val repository = app.container.activities
        val phase = InstrumentationRegistry.getArguments().getString("restart")
        val input = ActivityInput("Restart fixture", "book", "purple", "13")
        if (phase != "read") {
            runBlocking { repository.create(input) }
            if (phase == "write") return
            ui.activityRule.scenario.recreate()
        }
        val row = runBlocking { repository.observe().first().single { it.name == input.name } }
        assertEquals(13, row.preferredIntervalDays)
        ui.waitUntil(10000) {
            ui.onAllNodesWithContentDescription("Manage Restart fixture").fetchSemanticsNodes().isNotEmpty()
        }
        ui.onNodeWithContentDescription("Manage Restart fixture").performClick()
        ui.onNodeWithText("Edit").performClick()
        ui.onAllNodes(hasSetTextAction())[1].assertTextContains("13")
        runBlocking { repository.delete(row.id) }
    }
}
