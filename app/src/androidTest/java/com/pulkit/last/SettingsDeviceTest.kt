package com.pulkit.last

import androidx.compose.ui.test.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.pulkit.last.data.local.LastDatabase
import com.pulkit.last.data.repository.ActivityInput
import com.pulkit.last.data.repository.ActivityRepository
import com.pulkit.last.ui.LastApp
import com.pulkit.last.ui.home.HomeViewModel
import com.pulkit.last.ui.theme.LASTTheme
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*

class SettingsDeviceTest {
    @get:Rule val ui = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val db = Room.inMemoryDatabaseBuilder(context, LastDatabase::class.java).build()
    private val repo = ActivityRepository(db.activities())
    private val prefs = TestSettings()
    private val model = HomeViewModel(repo, prefs)

    @After fun close() = db.close()

    private fun show() {
        ui.setContent { LASTTheme { LastApp(model) } }
        ui.waitUntil(10000) { model.home.value.activities != null }
    }

    private fun tap(label: String) = ui.onNodeWithText(label).performClick()
    private fun row(label: String) = ui.onNodeWithText(label).performScrollTo().performClick()

    @Test fun selectorsSyncAndAboutUsesPackageVersion() {
        show()
        ui.onNodeWithContentDescription("List view").performClick()
        tap("SETTINGS")
        ui.onNodeWithText("List").assertExists()
        row("Theme")
        tap("Dark")
        assertEquals(Appearance.Dark, prefs.data.value.theme)
        row("Dashboard layout")
        tap("Grid")
        row("Haptic feedback")
        assertFalse(prefs.data.value.haptics)
        ui.onNodeWithText("Backup & restore").performScrollTo().assertHasClickAction()
        row("About LAST.")
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        ui.onNodeWithText("Version $version").performScrollTo().assertIsDisplayed()
        row("‹ Back")
        tap("HOME")
        ui.onNodeWithContentDescription("Grid view").assertIsSelected()
    }

    @Test fun settingsAtIncreasedFontScale() {
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) {
                LASTTheme(true) { LastApp(model) }
            }
        }
        tap("SETTINGS")
        row("Theme")
        ui.onNodeWithText("Light").performScrollTo().performClick()
        assertEquals(Appearance.Light, prefs.data.value.theme)
        row("Theme")
        ui.onNodeWithText("System default").performScrollTo().performClick()
        assertEquals(Appearance.System, prefs.data.value.theme)
        row("About LAST.")
        ui.onNodeWithText("Doto · SIL OFL 1.1").performScrollTo().assertIsDisplayed()
    }

    @Test fun moveDiscardResetAndSave() {
        val ids = runBlocking { listOf("Alpha","Beta").map { repo.create(ActivityInput(it, "book", "purple")) } }
        show()
        tap("SETTINGS")
        row("Reorder activities")
        fun up() = ui.onNodeWithContentDescription("Move Beta up").performScrollTo().performClick()
        up()
        ui.onNodeWithText("‹ Back").performClick()
        tap("Discard")
        assertEquals(ids, prefs.data.value.order)
        row("Reorder activities")
        up()
        row("Reset manual order")
        up()
        row("Save order")
        ui.waitUntil(5000) { prefs.data.value.sort == Sort.MANUAL_ORDER }
        assertEquals(ids.reversed(), prefs.data.value.order)
        tap("HOME")
        ui.waitUntil(5000) { model.home.value.activities?.firstOrNull()?.id == ids.last() }
    }

    @Test fun handleDragAndSortSwitchPreserveSavedOrder() {
        val ids = runBlocking { listOf("Alpha","Beta").map { repo.create(ActivityInput(it, "book", "purple")) } }
        show()
        tap("SETTINGS")
        row("Reorder activities")
        val start = ui.onNodeWithContentDescription("Drag Alpha")
        val end = ui.onNodeWithContentDescription("Drag Beta")
        val distance = end.fetchSemanticsNode().boundsInRoot.top - start.fetchSemanticsNode().boundsInRoot.top
        start.performTouchInput { swipe(center, center.copy(y = center.y + distance), 600) }
        ui.onNodeWithContentDescription("Move Alpha down").assertIsNotEnabled()
        row("Save order")
        ui.waitUntil(5000) { prefs.data.value.sort == Sort.MANUAL_ORDER }
        row("Sort activities")
        tap("Alphabetical")
        row("Sort activities")
        row("Manual order")
        assertEquals(ids.reversed(), prefs.data.value.order)
    }

    @Test fun pinArchiveRestoreAndReactiveSort() {
        val (a,b) = runBlocking { listOf("Alpha","Beta").map { repo.create(ActivityInput(it, "book", "purple")) } }
        show()
        fun pin(label: String) {
            ui.onNodeWithContentDescription("Manage Beta").performClick()
            tap(label)
        }
        fun first(id: String) = ui.waitUntil(5000) { model.home.value.activities?.firstOrNull()?.id == id }
        pin("Pin activity")
        first(b)
        runBlocking { repo.setArchived(b, true) }
        first(a)
        assertTrue(b in prefs.data.value.pins)
        runBlocking { repo.setArchived(b, false) }
        first(b)
        pin("Unpin activity")
        first(a)
        model.update { it.copy(sort = Sort.RECENTLY_LOGGED) }
        val log = runBlocking { repo.log(b) }
        first(b)
        runBlocking { repo.deleteLog(log) }
        first(a)
        runBlocking { repo.delete(b) }
        ui.waitUntil(5000) { prefs.data.value.order == listOf(a) }
    }
}
