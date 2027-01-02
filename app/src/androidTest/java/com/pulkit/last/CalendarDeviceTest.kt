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

class CalendarDeviceTest {
    @get:Rule val ui = createComposeRule()
    private val db = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext, LastDatabase::class.java
    ).build()
    private val clock = Clock.fixed(Instant.parse("2024-03-04T12:00:00Z"), ZoneOffset.UTC)
    private val repo = ActivityRepository(db.activities(), clock) { clock.zone }
    private val model = HomeViewModel(repo)

    @After fun close() = db.close()

    private fun calendar() {
        ui.setContent { LASTTheme { LastApp(model, Appearance.System) {} } }
        ui.onNodeWithText("CALENDAR").performClick()
        await { it.date == repo.today() }
    }

    private fun await(check: (com.pulkit.last.ui.calendar.CalendarState) -> Boolean) {
        ui.waitUntil(10000) { model.calendar.state.value?.let(check) == true }
        ui.waitForIdle()
    }

    private fun click(text: String) = ui.onNodeWithText(text).performClick()

    @Test fun navigationAndEmptyStates() {
        calendar()
        ui.onNodeWithText("Create an activity on Home to start logging.").assertExists()
        ui.onNodeWithContentDescription("Previous month").performClick()
        await { it.date.monthValue == 2 }
        ui.onNodeWithText("29").performClick()
        await { it.date.dayOfMonth == 29 }
        click("HOME")
        click("CALENDAR")
        ui.onNodeWithText("THU, 29 FEB 2024").assertExists()
        ui.onNodeWithContentDescription("Next month").performClick()
        await { it.date.monthValue == 3 }
        ui.onNodeWithText("Add Log").assertDoesNotExist()
        click("Today")
        await { it.date == it.today }
    }

    @Test fun filteredHistoricalInsertAndUndo() {
        val id = runBlocking { repo.create(ActivityInput("Read", "book", "blue")) }
        calendar()
        ui.onNodeWithContentDescription("Filter activities").performClick()
        ui.onNode(hasText("All activities") and isToggleable()).performClick()
        click("Done")
        await { it.filter.ids == emptySet<String>() }
        click("3")
        await { it.date.dayOfMonth == 3 }
        ui.onNodeWithText("Add Log").assertIsDisplayed().performClick()
        click("Read")
        ui.onNodeWithText("2024-03-03").assertExists()
        ui.onNodeWithText("Log Activity").performScrollTo().performClick()
        await { it.hidden && it.entries.isEmpty() }
        ui.onNodeWithText("Logged Read (hidden by filters)").assertExists()
        val undo = ui.onNodeWithText("Undo").assertIsDisplayed()
        assertTrue(undo.fetchSemanticsNode().boundsInRoot.bottom <
            ui.onNodeWithText("Add Log").fetchSemanticsNode().boundsInRoot.top)
        click("Undo")
        await { !it.hidden }
        assertTrue(runBlocking { repo.observeLogs(id).first().isEmpty() })
    }

    @Test fun liveTimelineArchiveMoveAndDelete() {
        val id = runBlocking { repo.create(ActivityInput("Read", "book", "blue")) }
        calendar()
        val ids = runBlocking {
            listOf(repo.log(id), repo.log(id), repo.log(id, clock.instant().minusSeconds(60)))
        }
        await { it.entries.size == 3 && it.dots[it.today]?.ids == listOf(id) }
        val state = model.calendar.state.value!!
        assertEquals(ids.take(2).sorted() + ids.last(), state.entries.map { it.id })
        runBlocking { repo.setArchived(id, true) }
        await { it.hidden && it.entries.isEmpty() && it.dots.isEmpty() }
        ui.onNodeWithContentDescription("Filter activities").performClick()
        click("Include archived")
        click("Done")
        await { it.entries.size == 3 }
        ui.onNode(hasContentDescription("entry 1", substring = true)).performScrollTo().performClick()
        click("Edit log")
        click("Yesterday")
        ui.onNodeWithText("Save changes").performScrollTo().performClick()
        await { it.entries.size == 2 && it.dots.size == 2 }
        click("3")
        await { it.entries.singleOrNull()?.id == state.entries.first().id }
        ui.onNode(hasContentDescription("entry 1", substring = true)).performScrollTo().performClick()
        click("Delete log")
        click("Delete")
        await { it.entries.isEmpty() && it.dots.size == 1 }
    }

    @Test fun recordedDateWinsOverDeviceZone() {
        val id = runBlocking { repo.create(ActivityInput("Read", "book", "blue")) }
        val other = ActivityRepository(db.activities(), clock) { java.time.ZoneId.of("Pacific/Honolulu") }
        runBlocking { other.log(id, Instant.parse("2024-03-04T02:00:00Z")) }
        calendar()
        await { it.entries.isEmpty() && it.dots.containsKey(it.today.minusDays(1)) }
        click("3")
        await { it.entries.singleOrNull()?.recordedZoneId == "Pacific/Honolulu" }
    }

    @Test fun swipeClampFilterAndReset() {
        runBlocking {
            for (name in listOf("Read", "Run", "Walk", "Write")) {
                repo.log(repo.create(ActivityInput(name, "book", "blue")))
            }
        }
        calendar()
        await { it.dots[it.today]?.extra == 1 }
        ui.onNodeWithContentDescription("Filter activities").performClick()
        ui.onNode(hasText("Read") and isToggleable()).performClick()
        ui.onNode(hasText("Run") and isToggleable()).performClick()
        click("Done")
        await { it.entries.size == 2 && it.dots[it.today]?.ids?.size == 2 }
        click("31")
        await { it.date.dayOfMonth == 31 }
        ui.onNodeWithText("Add Log").assertDoesNotExist()
        ui.onNodeWithText("15").performTouchInput { swipeRight(startX = center.x, endX = center.x + 400f) }
        await { it.date.toString() == "2024-02-29" }
        click("Today")
        await { it.date == it.today && it.entries.size == 2 }
        ui.onNodeWithContentDescription("Filter activities").performClick()
        click("Reset")
        click("Done")
        await { it.entries.size == 4 }
    }

    @Test fun floatingActionStaysFixedAboveNavigationAndClearOfLastEntry() {
        val id = runBlocking { repo.create(ActivityInput("Read", "book", "blue")) }
        val dark = androidx.compose.runtime.mutableStateOf(false)
        ui.setContent { LASTTheme(dark.value) { LastApp(model, Appearance.System) {} } }
        click("CALENDAR")
        await { it.activities.containsKey(id) }
        val action = ui.onNodeWithText("Add Log")
        val initial = action.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(initial.bottom < ui.onNodeWithText("CALENDAR").fetchSemanticsNode().boundsInRoot.top)
        runBlocking { repeat(40) { repo.log(id) } }
        await { it.entries.size == 40 }
        ui.runOnIdle { dark.value = true }
        ui.onNode(hasScrollToIndexAction()).performScrollToIndex(40)
        val last = ui.onNode(hasContentDescription("entry 40", substring = true))
        assertTrue(last.assertIsDisplayed().fetchSemanticsNode().boundsInRoot.bottom < initial.top)
        ui.onAllNodesWithText("Add Log").assertCountEquals(1)
        assertEquals(initial, action.fetchSemanticsNode().boundsInRoot)
        action.performClick()
        ui.onNodeWithText("ADD LOG.").assertIsDisplayed()
    }

    @Test fun calendarLogSurvivesDetailsQuickLogAndUndoAcrossTabs() {
        val id = runBlocking { repo.create(ActivityInput("Read", "book", "blue")) }
        calendar()
        click("Add Log")
        click("Read")
        ui.onNodeWithText("Log Activity").performScrollTo().performClick()
        await { it.entries.size == 1 }
        val original = model.calendar.state.value!!.entries.single()
        assertEquals(id, original.activityId)

        click("HOME")
        ui.waitUntil(10000) { model.home.value.activities?.singleOrNull()?.thisWeek == 1 }
        ui.onNodeWithContentDescription("Today").assertExists()
        ui.onNodeWithContentDescription("Read").performTouchInput { click() }
        ui.waitUntil(10000) { ui.onAllNodesWithText("This Week").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Today").assertExists()
        ui.onNodeWithContentDescription("Quick log Read").performClick()
        ui.waitUntil(10000) { model.logNotice.value?.logId?.let { it != original.id } == true }
        val stats = runBlocking { model.details(id).first().stats }
        assertEquals(2, stats.weekCount)
        assertEquals(2, stats.monthCount)
        assertEquals(2, stats.totalCount)
        assertNull(stats.averageDays)
        click("Undo")
        ui.onNodeWithContentDescription("Back").performClick()
        click("CALENDAR")
        await { it.entries == listOf(original) && it.dots[it.today]?.ids == listOf(id) }
        assertEquals(listOf(original), runBlocking { repo.observeLogs(id).first() })
    }
}
