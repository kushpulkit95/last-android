package com.pulkit.last

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.*
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import android.text.format.DateFormat
import com.pulkit.last.ui.log.TimeDialog
import java.time.LocalTime
import androidx.test.espresso.Espresso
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

class QuickLogDeviceTest {
    @get:Rule val ui = createComposeRule()
    private val db = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext, LastDatabase::class.java
    ).build()
    private val clock = Clock.fixed(Instant.parse("2024-03-04T12:00:00Z"), ZoneOffset.UTC)
    private val repo = ActivityRepository(db.activities(), clock) { clock.zone }
    private val model = HomeViewModel(repo)

    @After fun close() = db.close()

    private fun show(vararg names: String): List<String> {
        val ids = runBlocking { names.map { repo.create(ActivityInput(it, "book", "purple")) } }
        ui.setContent { LASTTheme { LastApp(model, Appearance.System) {} } }
        ui.waitUntil(10000) { model.home.value.activities?.size == names.size }
        return ids
    }

    private fun awaitCount(name: String, count: Int) {
        ui.waitUntil(10000) {
            model.home.value.activities?.find { it.name == name }?.thisWeek == count
        }
    }

    @Test fun gridAndListLogAndUndo() {
        val id = show("Read").single()
        for (layout in listOf("Grid view", "List view")) {
            ui.onNodeWithContentDescription(layout).performClick()
            ui.onNodeWithContentDescription("Quick log Read").performClick()
            awaitCount("Read", 1)
            ui.onNodeWithContentDescription("Today").assertExists()
            ui.onNodeWithText("1 THIS WEEK").assertExists()
            ui.onNodeWithText("Undo").performClick()
            awaitCount("Read", 0)
            ui.onNodeWithContentDescription("Never logged").assertExists()
            assertTrue(runBlocking { repo.observeLogs(id).first().isEmpty() })
        }
    }

    @Test fun replacementAndExpiredActionsNeverDeleteOtherEntries() {
        val (read, walk) = show("Read", "Walk")
        ui.onNodeWithContentDescription("Quick log Read").performClick()
        awaitCount("Read", 1)
        val old = checkNotNull(model.logNotice.value)
        ui.onNodeWithContentDescription("Quick log Read").performClick()
        ui.onNodeWithContentDescription("Quick log Walk").performClick()
        awaitCount("Read", 2)
        awaitCount("Walk", 1)
        val latest = checkNotNull(model.logNotice.value)
        ui.runOnIdle { model.finishNotice(old, undo = true) }
        assertSame(latest, model.logNotice.value)
        val before = runBlocking { (repo.observeLogs(read).first() + repo.observeLogs(walk).first()).map { it.id } }
        assertEquals(3, before.size)
        ui.onNodeWithText("Undo").performClick()
        ui.waitUntil(10000) { model.home.value.activities?.sumOf { it.thisWeek } == 2 }
        val after = runBlocking { (repo.observeLogs(read).first() + repo.observeLogs(walk).first()).map { it.id } }
        assertEquals(before.toSet() - checkNotNull(latest.logId), after.toSet())
    }

    @Test fun fourDigitCounterFitsBothLayoutsAndSurvivesManagement() {
        val id = show("Read").single()
        val entry = runBlocking { repo.log(id, clock.instant().minusSeconds(1234L * 86400)) }
        ui.waitUntil(10000) { model.home.value.activities?.singleOrNull()?.daysAgo == 1234L }
        for (layout in listOf("Grid view", "List view")) {
            ui.onNodeWithContentDescription(layout).performClick()
            val results = mutableListOf<TextLayoutResult>()
            ui.onNodeWithText("1234", useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            assertFalse(results.single().hasVisualOverflow)
        }
        runBlocking {
            repo.edit(id, ActivityInput("Books", "heart", "pink"))
            repo.setArchived(id, true)
        }
        ui.waitUntil(10000) { model.home.value.activities?.isEmpty() == true }
        runBlocking { repo.setArchived(id, false) }
        awaitCount("Books", 0)
        assertEquals(1234L, model.home.value.activities!!.single().daysAgo)
        assertEquals(entry, runBlocking { repo.observeLogs(id).first().single().id })
    }

    @Test fun expiredUndoAndFailedInsertLeaveOtherLogsAlone() {
        val id = show("Read").single()
        val card = model.home.value.activities!!.single()
        ui.onNodeWithContentDescription("Quick log Read").performClick()
        awaitCount("Read", 1)
        val shown = checkNotNull(model.logNotice.value)
        ui.runOnIdle {
            model.finishNotice(shown, undo = false)
            model.finishNotice(shown, undo = true)
        }
        runBlocking { repo.setArchived(id, true) }
        ui.runOnIdle { model.quickLog(card) }
        ui.waitUntil(10000) { model.logNotice.value != null }
        assertNull(model.logNotice.value?.logId)
        assertEquals(shown.logId, runBlocking { repo.observeLogs(id).first().single().id })
    }

    @Test fun missingLogDoesNotReportSuccessfulUndo() {
        val id = show("Read").single()
        ui.onNodeWithContentDescription("Quick log Read").performClick()
        awaitCount("Read", 1)
        runBlocking { repo.delete(id) }
        ui.onNodeWithText("Undo").performClick()
        ui.waitUntil(10000) { model.logNotice.value?.message == "That entry no longer exists." }
        ui.onNodeWithText("That entry no longer exists.").assertExists()
    }

    @Test fun longPressCancelSaveEditAndConfirmedDeletion() {
        val id = show("Read").single()
        val plus = ui.onNodeWithContentDescription("Quick log Read")
        fun click(label: String) = ui.onNodeWithText(label).performClick()
        fun manage(label: String) {
            ui.onNodeWithContentDescription("Manage Read").performClick()
            click(label)
        }
        plus.performTouchInput { longClick() }
        ui.onNodeWithText("Archive").assertDoesNotExist()
        click("Cancel")
        assertTrue(runBlocking { repo.observeLogs(id).first().isEmpty() })
        manage("Log activity")
        click("Yesterday")
        ui.onNode(hasSetTextAction()).performTextInput("Sunday")
        ui.runOnIdle {
            model.logs.save()
            model.logs.save()
        }
        ui.waitUntil(10000) { model.home.value.activities?.singleOrNull()?.daysAgo == 1L }
        assertEquals("Sunday", runBlocking { repo.observeLogs(id).first().single().note })
        manage("History")
        ui.waitUntil(10000) { ui.onAllNodesWithText("Sunday").fetchSemanticsNodes().isNotEmpty() }
        fun options() = ui.onNode(hasContentDescription("Log options", substring = true)).performClick()
        options()
        click("Edit log")
        ui.onNode(hasSetTextAction()).assertTextContains("Sunday").performTextReplacement("Updated")
        click("Today")
        click("Save changes")
        assertEquals(1, runBlocking { repo.observeStats(kotlinx.coroutines.flow.flowOf(repo.today())).first()[id]?.weekCount })
        ui.waitUntil(10000) { ui.onAllNodesWithText("Updated").fetchSemanticsNodes().isNotEmpty() }
        options()
        click("Delete log")
        click("Cancel")
        ui.onNodeWithText("Updated").assertExists()
        options()
        click("Delete log")
        click("Delete")
        ui.waitUntil(10000) { ui.onAllNodesWithText("No logs yet for this activity.").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithContentDescription("Never logged").assertExists()
    }

    @Test fun monochromePlusInBothThemesAndLayouts() {
        runBlocking { repo.create(ActivityInput("Read", "book", "purple")) }
        val dark = mutableStateOf(false)
        ui.setContent { LASTTheme(dark.value) { LastApp(model, Appearance.System) {} } }
        ui.waitUntil(10000) { model.home.value.activities?.size == 1 }
        for (night in listOf(false, true)) {
            ui.runOnIdle { dark.value = night }
            for (layout in listOf("Grid view", "List view")) {
                ui.onNodeWithContentDescription(layout).performClick()
                val action = ui.onNodeWithContentDescription("Quick log Read")
                action.assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
                val pixels = action.captureToImage().toPixelMap()
                val surface = pixels[pixels.width / 4, pixels.height / 4]
                val glyph = pixels[pixels.width / 2, pixels.height / 2]
                assertEquals(pixels.width, pixels.height)
                val corner = pixels[pixels.width / 5, pixels.height / 5]
                assertTrue(kotlin.math.abs(corner.luminance() - surface.luminance()) > 0.4f)
                assertEquals(night, surface.luminance() > 0.7f)
                assertEquals(!night, glyph.luminance() > 0.7f)
                assertEquals(surface.red, surface.blue, 0.04f)
            }
        }
    }

    @Test fun sameMinuteDetailsExpansionAndExactDeletion() {
        val id = show("Read").single()
        val note = "A very long note ".repeat(20)
        val (first, second) = runBlocking {
            repo.log(id, repo.newLogInput().copy(note = "Short", local = repo.newLogInput().local.minusSeconds(1))) to
                repo.log(id, repo.newLogInput().copy(note = note, local = repo.newLogInput().local.minusMinutes(1).plusSeconds(5)))
        }
        ui.onNodeWithContentDescription("Manage Read").performClick()
        ui.onNodeWithText("History").performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("02 LOGS").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Show more").performScrollTo().performClick()
        ui.onNodeWithText("Show less").performScrollTo().performClick()
        fun options() = ui.onNode(hasContentDescription("entry 2", substring = true)).performScrollTo().performClick()
        options()
        ui.onNodeWithText("Entry details").performClick()
        ui.onNodeWithText("UTC+00:00", substring = true).assertExists()
        ui.onNodeWithText("Close").performClick()
        options()
        ui.onNodeWithText("Delete log").performClick()
        ui.onNodeWithText("Delete").performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("01 LOG").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(first, runBlocking { repo.observeLogs(id).first().single().id })
        assertNotEquals(first, second)
        ui.onNodeWithText("Show more").assertDoesNotExist()
    }

    @Test fun longFullHistorySupportsStickyDates() {
        val name = "Long activity name ".repeat(5).trim()
        val id = runBlocking { repo.create(ActivityInput(name, "book", "purple")) }
        runBlocking {
            repeat(101) { repo.log(id, clock.instant().minusSeconds(it * 60L)) }
            repo.log(id, clock.instant().minusSeconds(86400))
        }
        val dark = mutableStateOf(true)
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.4f)) {
                LASTTheme(dark.value) { LastApp(model, Appearance.System) {} }
            }
        }
        ui.waitUntil(10000) { model.home.value.activities?.size == 1 }
        ui.onNodeWithContentDescription("Manage $name").performClick()
        ui.onNodeWithText("History").performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("102 LOGS").fetchSemanticsNodes().isNotEmpty() }
        val close = ui.onNodeWithContentDescription("Back")
        val list = ui.onNode(hasScrollToIndexAction())
        val use24 = DateFormat.is24HourFormat(InstrumentationRegistry.getInstrumentation().targetContext)
        ui.onNodeWithText(if (use24) "12:00" else "12:00 PM").assertExists()
        list.performScrollToIndex(50)
        ui.onNodeWithText("04 MAR 2024").assertIsDisplayed()
        ui.runOnIdle { dark.value = false }
        list.performScrollToIndex(102)
        ui.onNodeWithText("03 MAR 2024").assertIsDisplayed()
        close.assertIsDisplayed()
    }
    @Test fun directHistoryKeepsFixedHeaderAndReturnsHome() {
        val id = show("Read").single()
        runBlocking { repeat(12) { repo.log(id, clock.instant().minusSeconds(60L * it + 86400L * (it / 6))) } }
        ui.onNodeWithContentDescription("Read").performTouchInput { longClick() }
        ui.onNodeWithText("History").performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("12 LOGS").fetchSemanticsNodes().isNotEmpty() }
        val close = ui.onNodeWithContentDescription("Back")
        val list = ui.onNode(hasScrollToIndexAction() and hasAnyAncestor(hasAnyDescendant(hasText("HISTORY."))))
        fun boundaries() {
            val before = close.fetchSemanticsNode().boundsInRoot.top
            list.performScrollToIndex(13)
            ui.onNodeWithText("03 MAR 2024").assertIsDisplayed()
            list.performTouchInput { swipeUp() }
            ui.waitForIdle()
            assertEquals(before, close.fetchSemanticsNode().boundsInRoot.top, 2f)
            list.performScrollToIndex(0)
            list.performTouchInput { swipeDown() }
            ui.waitForIdle()
            assertEquals(before, close.fetchSemanticsNode().boundsInRoot.top, 2f)
            ui.onNodeWithText("04 MAR 2024").assertIsDisplayed()
        }
        boundaries()
        close.performClick()
        ui.onNodeWithText("New Activity").assertIsDisplayed()
        ui.onNodeWithText("This Week").assertDoesNotExist()
    }

    @Test fun repeatedPickerSwitchesAndCancel() {
        show("Read")
        ui.onNodeWithContentDescription("Quick log Read").performTouchInput { longClick() }
        ui.onNodeWithText("2024-03-04").performClick()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val leap = DateFormat.getDateFormatOrder(context).joinToString("") {
            when (it) { 'd' -> "29"; 'M' -> "02"; else -> "2024" }
        }
        repeat(3) { round ->
            ui.onNodeWithContentDescription("Switch to text input mode").performClick()
            val field = ui.onNode(hasSetTextAction() and hasAnyAncestor(hasAnyDescendant(hasText("OK"))))
            field.performTextReplacement(listOf("1", "99999999", leap)[round])
            if (round == 1) Espresso.closeSoftKeyboard()
            ui.onNodeWithContentDescription("Switch to calendar input mode").performClick()
            ui.waitForIdle()
            if (round < 2) ui.onNodeWithText("OK").assertIsNotEnabled()
        }
        ui.onNodeWithText("OK").performClick()
        ui.onNodeWithText("2024-02-29").assertExists()
        ui.onNodeWithText("12:00").performClick()
        ui.onNodeWithText("SET TIME").assertExists()
    }

    @Test fun numericTimeBothFormatsAndThemes() {
        val use24 = mutableStateOf(false)
        var result: LocalTime? = null
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.4f)) {
                LASTTheme(use24.value) {
                    TimeDialog(LocalTime.of(17, 44), use24.value, {}) { result = it }
                }
            }
        }
        val input = ui.onNodeWithContentDescription("Hour")
        input.assertTextContains("05").performTextReplacement("5")
        ui.onNodeWithContentDescription("Minute").performClick()
        input.assertTextContains("05")
        ui.onNodeWithText("PM").assertIsSelected()
        ui.onNodeWithText("AM").performClick()
        ui.onNodeWithText("Confirm").performClick()
        assertEquals(LocalTime.of(5, 44), result)
        ui.runOnIdle { use24.value = true }
        ui.onNodeWithText("PM").assertDoesNotExist()
        val hour = ui.onNodeWithContentDescription("Hour")
        hour.assertTextContains("17").performTextReplacement("24")
        ui.onNodeWithText("Confirm").assertIsNotEnabled()
        hour.performTextReplacement("00")
        ui.onNodeWithContentDescription("Minute").performTextReplacement("60")
        ui.onNodeWithText("Confirm").assertIsNotEnabled()
    }

    @Test fun shortHistoryEditingPickersCancelWithoutWriting() {
        val id = show("Read").single()
        val original = runBlocking {
            repo.log(id, clock.instant().minusSeconds(17))
            repo.observeLogs(id).first().single()
        }
        ui.onNodeWithContentDescription("Manage Read").performClick()
        ui.onNodeWithText("History").performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("01 LOG").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("HISTORY.").assertIsDisplayed()
        ui.onNode(hasContentDescription("Log options", substring = true)).performClick()
        ui.onNodeWithText("Edit log").performClick()
        ui.onNodeWithText("2024-03-04").performClick()
        ui.onNode(hasText("Cancel") and hasAnyAncestor(hasAnyDescendant(hasText("OK")))).performClick()
        ui.onNodeWithText("11:59").performClick()
        val use24 = DateFormat.is24HourFormat(InstrumentationRegistry.getInstrumentation().targetContext)
        if (use24) ui.onNodeWithText("AM").assertDoesNotExist() else ui.onNodeWithText("AM").assertIsSelected()
        ui.onNode(hasText("Cancel") and hasAnyAncestor(hasAnyDescendant(hasText("Confirm")))).performClick()
        ui.onNodeWithText("Cancel").performScrollTo().performClick()
        assertEquals(original, runBlocking { repo.observeLogs(id).first().single() })
    }

    @Test fun floatingCreationActionClearsUndoAndOpensSheetAfterScroll() {
        val names = List(30) { "Book $it" }
        show(*names.toTypedArray())
        val action = ui.onNodeWithText("New Activity")
        ui.onNode(hasScrollToIndexAction()).performScrollToIndex(names.size)
        val last = model.home.value.activities!!.last().name
        val plus = ui.onNodeWithContentDescription("Quick log $last")
        val top = action.assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top
        assertTrue(plus.assertIsDisplayed().fetchSemanticsNode().boundsInRoot.bottom < top)
        plus.performClick()
        awaitCount(last, 1)
        val undo = ui.onNodeWithText("Undo").assertIsDisplayed()
        assertTrue(undo.fetchSemanticsNode().boundsInRoot.bottom < top)
        undo.performClick()
        awaitCount(last, 0)
        action.performClick()
        ui.waitUntil(10000) { model.form.value != null }
        ui.onAllNodes(hasSetTextAction())[0].assertIsDisplayed()
    }

    @Test fun gridLongNameAlignsWithNeverLoggedAndPreservesName() {
        val name = "A very long activity name ".repeat(3).trim()
        val ids = show("Read", name)
        runBlocking { repo.log(ids.last()) }
        awaitCount(name, 1)
        fun bounds(label: String) = ui.onNodeWithContentDescription(label).fetchSemanticsNode().boundsInRoot
        assertEquals(bounds("Read").height, bounds(name).height, 1f)
        assertEquals(bounds("Quick log Read").top, bounds("Quick log $name").top, 1f)
        ui.onNodeWithContentDescription(name).performTouchInput { click() }
        ui.onNodeWithText(name).assertExists()
        ui.onNodeWithContentDescription("Activity options").performClick()
        ui.onNodeWithText("Edit").performClick()
        ui.onAllNodes(hasSetTextAction())[0].assertTextContains(name)
    }
}
