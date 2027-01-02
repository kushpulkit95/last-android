package com.pulkit.last

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.runner.lifecycle.ActivityLifecycleCallback
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.pulkit.last.widget.Target
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class WidgetTaskTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    // A missing binding must finish the private task, leaving the caller's actual tab intact.
    @Test fun unavailableWidgetVisitsSeparateTaskAndReturnsToExistingSettings() {
        val caller = ui.activity
        check(caller.packageName == "com.pulkit.last.isolated")
        ui.waitUntil(10000) { ui.onAllNodesWithText("SETTINGS").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("SETTINGS").performClick()
        ui.onNodeWithText("Theme").assertExists()
        val monitor = ActivityLifecycleMonitorRegistry.getInstance()
        val widgetTask = AtomicInteger(-1)
        val destroyed = AtomicBoolean()
        val root = java.util.concurrent.atomic.AtomicReference<WidgetDetailsActivity>()
        val callback = ActivityLifecycleCallback { activity, stage ->
            if (activity is WidgetDetailsActivity) {
                if (stage == Stage.CREATED) {
                    widgetTask.set(activity.taskId)
                    root.set(activity)
                }
                if (stage == Stage.DESTROYED) destroyed.set(true)
            }
        }
        monitor.addLifecycleCallback(callback)
        try {
            val target = Target(0, "invalid", "missing", "initial")
            // Hold the real recovery gate until both intents have reached the same widget task.
            val manager = (caller.application as LastApplication).container.backups
            kotlinx.coroutines.runBlocking {
                checkNotNull(manager.state.value.session).write {
                    ui.runOnIdle { caller.startActivity(target.intent(caller, false)) }
                    ui.waitUntil(5000) { root.get() != null }
                    val first = root.get()
                    val second = target.copy(uuid = "also-invalid")
                    ui.runOnIdle { caller.startActivity(second.intent(caller, false)) }
                    ui.waitUntil(5000) { first.visit == 1 }
                    assertSame(first, root.get())
                    assertEquals(second, Target.from(checkNotNull(first.widgetRequest)))
                }
            }
            ui.waitUntil(10000) { destroyed.get() && caller.lifecycle.currentState == Lifecycle.State.RESUMED }
            assertTrue(widgetTask.get() >= 0)
            assertNotEquals(caller.taskId, widgetTask.get())
            ui.onNodeWithText("Theme").assertExists()
            assertSame(caller, ui.activity)
        } finally {
            monitor.removeLifecycleCallback(callback)
        }
    }
}
