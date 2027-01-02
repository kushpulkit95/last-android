package com.pulkit.last

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.pulkit.last.data.local.LastDatabase
import com.pulkit.last.data.repository.ActivityInput
import com.pulkit.last.data.repository.ActivityRepository
import com.pulkit.last.ui.LastApp
import com.pulkit.last.ui.home.HomeViewModel
import com.pulkit.last.ui.theme.LASTTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class DetailsDeviceTest {
    @get:Rule val ui = createComposeRule()
    private val db = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext, LastDatabase::class.java
    ).build()
    private val clock = Clock.fixed(Instant.parse("2024-03-04T12:00:00Z"), ZoneOffset.UTC)
    private val repo = ActivityRepository(db.activities(), clock) { clock.zone }
    private val model = HomeViewModel(repo, TestSettings())

    @After fun close() = db.close()

    private fun show(vararg names: String): List<String> {
        val ids = runBlocking { names.map { repo.create(ActivityInput(it, "book", "purple")) } }
        ui.setContent { LASTTheme { LastApp(model) } }
        ui.waitUntil(10000) { model.home.value.activities?.size == names.size }
        return ids
    }

    private fun text(value: String) = ui.onNodeWithText(value)
    private fun icon(value: String) = ui.onNodeWithContentDescription(value)
    private fun awaitText(value: String) {
        ui.waitUntil(10000) { ui.onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty() }
        ui.waitForIdle()
    }
    private fun enter(name: String) {
        icon(name).performTouchInput { click() }
        awaitText("This Week")
    }

    @Test fun widgetRootsExitWithoutDashboardAndHistoryPopsFirst() {
        val first = runBlocking { repo.create(ActivityInput("Read", "book", "blue")) }
        val second = runBlocking { repo.create(ActivityInput("Walk", "book", "blue")) }
        val log = runBlocking { repo.log(second) }
        val incoming = androidx.compose.runtime.mutableStateOf(first)
        var exits = 0
        ui.setContent {
            LASTTheme {
                androidx.compose.runtime.key(incoming.value) {
                    LastApp(model, widgetDestination = incoming.value) { exits++ }
                }
            }
        }
        awaitText("This Week")
        text("Read").assertExists()
        ui.runOnIdle { incoming.value = second }
        awaitText("Walk")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("View All History"))
        text("View All History").performClick()
        awaitText("HISTORY.")
        androidx.test.espresso.Espresso.pressBack()
        awaitText("View All History")
        assertEquals(0, exits)
        icon("Back").performClick()
        ui.runOnIdle { assertEquals(1, exits) }
        androidx.test.espresso.Espresso.pressBack()
        ui.runOnIdle { assertEquals(2, exits) }
        icon("Manage Read").assertDoesNotExist()
        assertTrue(runBlocking { repo.observeLogs(first).first().isEmpty() })
        assertEquals(log, runBlocking { repo.observeLogs(second).first().single().id })
    }

    @Test fun widgetVisitRestoresHistoryAndNextVisitStartsAtDetails() {
        val id = runBlocking { repo.create(ActivityInput("Read", "book", "blue")).also { repo.log(it) } }
        val restoration = androidx.compose.ui.test.junit4.StateRestorationTester(ui)
        val visit = androidx.compose.runtime.mutableIntStateOf(0)
        var exits = 0
        restoration.setContent {
            LASTTheme {
                androidx.compose.runtime.key(visit.intValue) {
                    LastApp(model, widgetDestination = id) { exits++ }
                }
            }
        }
        awaitText("This Week")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("View All History"))
        text("View All History").performClick()
        awaitText("HISTORY.")
        restoration.emulateSavedInstanceStateRestore()
        awaitText("HISTORY.")
        ui.runOnIdle { visit.intValue++ }
        awaitText("This Week")
        text("HISTORY.").assertDoesNotExist()
        androidx.test.espresso.Espresso.pressBack()
        ui.runOnIdle { assertEquals(1, exits) }
    }

    @Test fun gridListBackAndNestedGestures() {
        show("Read", "Walk")
        for (layout in listOf("Grid view", "List view")) {
            icon(layout).performClick()
            enter("Walk")
            text("Walk").assertExists()
            text("Never logged").assertExists()
            icon("Back").performClick()
            icon(layout).assertIsSelected()
            icon("Manage Read").performClick()
            text("Archive").assertExists()
            ui.runOnIdle { model.dismissMenu() }
            icon("Quick log Read").performClick()
            awaitText("Undo")
            text("This Week").assertDoesNotExist()
            text("Undo").performClick()
        }
    }

    @Test fun floatingLogUndoCustomAndArchive() {
        val id = show("Read").single()
        enter("Read")
        icon("Quick log Read").performClick()
        awaitText("Today")
        val logId = model.logNotice.value!!.logId
        assertEquals(logId, runBlocking { repo.observeLogs(id).first().single().id })
        text("Undo").performClick()
        awaitText("Never logged")
        icon("Quick log Read").performTouchInput { longClick() }
        text("Yesterday").performClick()
        text("Log Activity").performScrollTo().performClick()
        awaitText("Day ago")
        runBlocking { repo.edit(id, ActivityInput("Books", "book", "blue", "2")) }
        awaitText("Books")
        text("1 day remaining").performScrollTo().assertIsDisplayed()
        icon("Activity options").performClick()
        text("Archive").performClick()
        awaitText("ARCHIVED")
        icon("Quick log Books").assertDoesNotExist()
        assertEquals(1, runBlocking { repo.observeLogs(id).first().size })
        icon("Activity options").performClick()
        text("Restore").performClick()
        awaitText("ACTIVITY.")
        icon("Quick log Books").assertExists()
        runBlocking { repo.delete(id) }
        awaitText("No activities yet")
        assertNull(runBlocking { model.details("invalid").first().activity })
    }

    @Test fun fullHistoryEditAndDeleteByIdentity() {
        val id = show("Read").single()
        val entries = runBlocking {
            repeat(16) { repo.log(id, clock.instant().minusSeconds(it * 86400L)) }
            repo.observeLogs(id).first()
        }
        enter("Read")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("View All History"))
        text("View All History").performClick()
        awaitText("16 LOGS")
        val list = ui.onNode(hasScrollToIndexAction())
        list.performScrollToIndex(31)
        ui.onNodeWithText("18 FEB 2024").assertIsDisplayed()
        list.performScrollToIndex(0)
        fun options() = ui.onNode(hasContentDescription("04 MAR 2024", substring = true)).performClick()
        options()
        text("Edit log").performClick()
        val note = "A long note ".repeat(32)
        ui.onNode(hasSetTextAction()).performTextReplacement(note)
        text("Save changes").performScrollTo().performClick()
        awaitText("Show more")
        text("Show more").performClick()
        text("Show less").performScrollTo().performClick()
        assertEquals(entries.first().copy(note = note.trim()), runBlocking { repo.observeLogs(id).first().first() })
        list.performScrollToIndex(0)
        options()
        text("Delete log").performClick()
        text("Delete").performClick()
        awaitText("15 LOGS")
        assertEquals(entries.drop(1), runBlocking { repo.observeLogs(id).first() })
        icon("Back").performClick()
        awaitText("This Week")
        text("Day ago").performScrollTo().assertExists()
    }

    @Test fun fiveRecordedDatesStopAtThirdInDetails() {
        val id = show("Read").single()
        runBlocking { repeat(5) { repo.log(id, clock.instant().minusSeconds(it * 86400L)) } }
        enter("Read")
        val list = ui.onNode(hasScrollToIndexAction())
        list.performScrollToIndex(4)
        text("02 MAR 2024").assertIsDisplayed()
        text("01 MAR 2024").assertDoesNotExist()
        text("29 FEB 2024").assertDoesNotExist()
        list.performScrollToIndex(1)
        text("View All History").performClick()
        awaitText("05 LOGS")
        ui.onNode(hasScrollToIndexAction()).performScrollToIndex(9)
        text("29 FEB 2024").assertIsDisplayed()
    }

    @Test fun independentRecentGroupsPreserveDatesAndEntryActions() {
        val id = show("Read").single()
        runBlocking {
            repeat(4) { repo.log(id, clock.instant().minusSeconds(it * 86400L)) }
            repo.log(id)
        }
        enter("Read")
        val list = ui.onNode(hasScrollToIndexAction())
        fun group(date: String) = ui.onNode(hasContentDescription(date, substring = true) and hasClickAction() and !hasContentDescription("Log options", substring = true))
        fun options(date: String) = ui.onAllNodes(hasContentDescription("Log options, $date", substring = true))
        list.performScrollToIndex(4)
        options("04 MAR").assertCountEquals(0)
        group("04 MAR 2024").performClick()
        options("04 MAR").assertCountEquals(2)
        group("03 MAR 2024").performScrollTo().performClick()
        options("03 MAR").assertCountEquals(1)
        runBlocking { repo.edit(id, ActivityInput("Books", "book", "blue")) }
        ui.waitUntil(10000) { ui.onAllNodesWithContentDescription("Quick log Books").fetchSemanticsNodes().isNotEmpty() }
        options("04 MAR").assertCountEquals(2)
        group("04 MAR 2024").performScrollTo().performClick()
        options("04 MAR").assertCountEquals(0)
        options("03 MAR")[0].performScrollTo().performClick()
        text("Delete log").performClick()
        text("Delete").performClick()
        ui.waitUntil(10000) { runBlocking { repo.observeLogs(id).first().none { it.recordedDate == "2024-03-03" } } }
        list.performScrollToIndex(4)
        awaitText("01 MAR 2024")
        text("03 MAR 2024").assertDoesNotExist()
    }

    @Test fun archivedManagementOpensFullHistoryAndReturnsToArchive() {
        val id = show("Read").single()
        runBlocking { repo.log(id); repo.setArchived(id, true) }
        text("SETTINGS").performClick()
        text("Archived Activities").performScrollTo().performClick()
        awaitText("Manage")
        text("Manage").performClick()
        text("History").performClick()
        awaitText("01 LOG")
        icon("Quick log Read").assertDoesNotExist()
        icon("Back").performClick()
        text("ARCHIVED.").assertExists()
    }
}
