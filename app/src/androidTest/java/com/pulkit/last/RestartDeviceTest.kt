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
import java.time.Instant
import java.time.ZoneOffset
import com.pulkit.last.domain.LogInput

class RestartDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    // Run once with -e restart write, then in a fresh instrumentation process with -e restart read.
    @Test fun savedIntervalAndLogSurviveRelaunch() {
        val app = ui.activity.application as LastApplication
        check(app.packageName == "com.pulkit.last.isolated")
        val manager = app.container.backups
        val session = runBlocking { manager.state.first { it.session != null }.session!! }
        val repository = manager.activities(session)
        val prior = runBlocking { manager.preferences(session).data.first() }
        val phase = InstrumentationRegistry.getArguments().getString("restart")
        val input = ActivityInput("Restart fixture", "book", "purple", "13")
        val occurrence = Instant.parse("2024-02-29T12:00:00Z")
        // The isolated installation can already contain active and archived acceptance fixtures.
        suspend fun expected(id: String): Settings {
            val existing = repository.calendarActivities().first().map { it.id }.filterNot { it == id }
            return Settings(Appearance.Dark, Layout.LIST, Sort.MANUAL_ORDER, false,
                setOf(id), listOf(id) + existing)
        }
        if (phase != "read") {
            runBlocking { repository.log(repository.create(input),
                LogInput(occurrence.atOffset(ZoneOffset.UTC).toLocalDateTime(), ZoneOffset.UTC, " Leap day ")) }
            runBlocking {
                val id = repository.observe().first().single { it.name == input.name }.id
                val complete = expected(id)
                manager.preferences(session).update { complete }
            }
            if (phase == "write") return
            ui.activityRule.scenario.recreate()
        }
        val row = runBlocking { repository.observe().first().single { it.name == input.name } }
        assertEquals(runBlocking { expected(row.id) },
            runBlocking { StoredSettings(app).data.first() })
        assertEquals(13, row.preferredIntervalDays)
        val log = runBlocking { repository.observeLogs(row.id).first().single() }
        assertEquals(occurrence.toEpochMilli(), log.occurredAt)
        assertEquals("Leap day", log.note)
        assertEquals("2024-02-29", log.recordedDate)
        ui.waitUntil(10000) {
            ui.onAllNodesWithContentDescription("Manage Restart fixture").fetchSemanticsNodes().isNotEmpty()
        }
        ui.onNodeWithContentDescription("Manage Restart fixture").performClick()
        ui.onNodeWithText("Edit").performClick()
        ui.onAllNodes(hasSetTextAction())[1].assertTextContains("13")
        runBlocking {
            repository.delete(row.id)
            manager.preferences(session).update { if (phase == null) prior else Settings() }
        }
    }
}
