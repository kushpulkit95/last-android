package com.pulkit.last

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.pulkit.last.data.local.LastDatabase
import com.pulkit.last.data.repository.ActivityRepository
import com.pulkit.last.ui.LastApp
import com.pulkit.last.ui.home.HomeViewModel
import com.pulkit.last.ui.theme.LASTTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CreateActivityDeviceTest {
    @get:Rule val ui = createComposeRule()
    private val db = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext, LastDatabase::class.java
    ).build()

    @After fun close() = db.close()

    @Test fun gridManagement() = manageFromEmptyDashboard(grid = true)
    @Test fun listManagement() = manageFromEmptyDashboard(grid = false)

    private fun manageFromEmptyDashboard(grid: Boolean) {
        val repository = ActivityRepository(db.activities())
        val model = HomeViewModel(repository)
        ui.setContent { LASTTheme { LastApp(model, Appearance.System) {} } }
        ui.waitUntil(10000) { model.home.value.activities != null }
        if (!grid) ui.onNodeWithContentDescription("List view").performClick()
        ui.onNodeWithText("NEW ACTIVITY").performScrollTo().performClick()
        ui.onNodeWithText("CREATE").performScrollTo().performClick()
        ui.onNodeWithText("Enter an activity name.").assertExists()
        ui.onAllNodes(hasSetTextAction())[0].performScrollTo().performTextInput("  Read  ")
        ui.onNodeWithContentDescription("book").performScrollTo().performClick()
        ui.onNodeWithContentDescription("Purple").performScrollTo().performClick()
        ui.onAllNodes(hasSetTextAction())[1].performScrollTo().performTextInput("7")
        ui.onNodeWithText("CREATE").performScrollTo().performClick()
        ui.waitUntil(10000) { model.home.value.activities?.size == 1 && model.form.value == null }
        ui.onNodeWithContentDescription("Read").assertExists()
        ui.onNodeWithContentDescription("Never logged").assertExists()
        ui.onNodeWithText("0 THIS WEEK").assertExists()
        ui.onNodeWithContentDescription("Quick log Read").assertIsNotEnabled()
        val row = runBlocking { repository.observe().first().single() }
        assertEquals("purple", row.colorKey)
        assertEquals("book", row.iconKey)
        assertEquals(7, row.preferredIntervalDays)

        ui.onNodeWithContentDescription("Read").performTouchInput { longClick() }
        ui.onNodeWithText("Edit").performClick()
        val fields = ui.onAllNodes(hasSetTextAction())
        fields[0].assertTextContains("Read")
        fields[1].assertTextContains("7")
        ui.onNodeWithContentDescription("book").assertIsSelected()
        ui.onNodeWithContentDescription("Purple").assertIsSelected()
        fields[0].performScrollTo().performTextReplacement("Books")
        fields[1].performScrollTo().performTextClearance()
        ui.onNodeWithText("SAVE").performScrollTo().performClick()
        ui.waitUntil(10000) { model.home.value.activities?.singleOrNull()?.name == "Books" }
        assertEquals(row.copy(name = "Books", preferredIntervalDays = null),
            runBlocking { repository.observe().first().single() })

        fun manage() = ui.onNodeWithContentDescription("Manage Books").performClick()
        manage()
        ui.onNodeWithText("Archive").performClick()
        ui.waitUntil(10000) { model.home.value.activities?.isEmpty() == true }
        ui.onNodeWithText("No activities yet").assertIsDisplayed()
        ui.onNodeWithText("SETTINGS").performClick()
        ui.onNodeWithText("Archived Activities").performScrollTo().performClick()
        ui.waitUntil(10000) { model.archived.value.activities?.size == 1 }
        ui.onNodeWithText("Books").performClick()
        ui.onNodeWithText("Restore").performClick()
        ui.waitUntil(10000) { model.archived.value.activities?.isEmpty() == true }
        ui.onNodeWithText("No archived activities").assertIsDisplayed()
        ui.onNodeWithText("HOME").performClick()
        ui.waitUntil(10000) { model.home.value.activities?.size == 1 }
        ui.onNodeWithContentDescription(if (grid) "Grid view" else "List view").assertIsSelected()
        manage()
        ui.onNodeWithText("Delete").performClick()
        ui.onNodeWithText("all its history", substring = true).assertExists()
        ui.onNodeWithText("Cancel").performClick()
        assertEquals(row.id, runBlocking { repository.observe().first().single().id })
        manage()
        ui.onNodeWithText("Delete").performClick()
        ui.onNodeWithText("Delete permanently").performClick()
        ui.waitUntil(10000) { model.home.value.activities?.isEmpty() == true }
        ui.onNodeWithText("No activities yet").assertIsDisplayed()
    }
}
