package com.pulkit.last

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import android.content.res.Configuration
import android.os.Process
import android.widget.FrameLayout
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.compose
import androidx.room.Room
import androidx.compose.ui.graphics.luminance
import androidx.test.platform.app.InstrumentationRegistry
import com.pulkit.last.data.local.LastDatabase
import com.pulkit.last.data.repository.ActivityInput
import com.pulkit.last.data.repository.ActivityRepository
import com.pulkit.last.domain.ActivityStats
import com.pulkit.last.ui.details.detailsState
import com.pulkit.last.ui.theme.ActivityColor
import com.pulkit.last.widget.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class WidgetDeviceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = (instrumentation.targetContext.applicationContext as LastApplication).also {
        check(it.packageName == "com.pulkit.last.isolated")
    }

    // Use the intent overload for synthetic state files. Never allocate or bind a launcher ID.
    private fun fake(number: Int) = requireNotNull(GlanceAppWidgetManager(app).getGlanceIdBy(
        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, number)))

    @Test fun registrationAndInvalidIds() {
        val info = AppWidgetManager.getInstance(app)
            .getInstalledProvidersForPackage(app.packageName, Process.myUserHandle()).single()
        assertEquals(ComponentName(app, ActivityWidgetReceiver::class.java), info.provider)
        assertEquals(ComponentName(app, WidgetConfigurationActivity::class.java), info.configure)
        assertEquals("LAST. Test", info.loadLabel(app.packageManager))
        assertTrue(info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE != 0)
        assertEquals(AppWidgetProviderInfo.RESIZE_BOTH, info.resizeMode)
        assertFalse(app.ownsWidget(0))
        assertFalse(app.ownsWidget(-1))
        assertFalse(app.ownsWidget(190000001))
    }

    @Test fun aggregatesAgreeWithHomeAndDetails() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(app, LastDatabase::class.java).build()
        try {
            val clock = Clock.fixed(Instant.parse("2027-01-04T12:00:00Z"), ZoneOffset.UTC)
            val repo = ActivityRepository(db.activities(), clock) { ZoneOffset.UTC }
            val input = ActivityInput("Very long activity ".repeat(10), "book", "purple")
            val id = repo.create(input)
            assertEquals(Notice.Empty, repo.resolveWidget(null))
            assertEquals("--", (repo.resolveWidget(id) as Tracked).digits)
            repo.log(id, Instant.parse("2027-01-03T23:59:00Z"))
            repo.log(id)
            repo.log(id)
            val row = repo.resolveWidget(id) as Tracked
            assertEquals(input.name.trim(), row.name)
            assertEquals("book", row.icon)
            assertEquals(ActivityColor.Purple, row.color)
            assertEquals("00", row.digits)
            assertEquals(2, row.stats.weekCount)
            assertEquals(repo.observeStats(flowOf(repo.today())).first()[id], row.stats)
            assertEquals(detailsState(repo.observeActivity(id).first(), repo.observeLogs(id).first(), repo.today()).stats, row.stats)
            repo.edit(id, input.copy(name = "Renamed"))
            assertEquals("Renamed", (repo.resolveWidget(id) as Tracked).name)
            repo.setArchived(id, true)
            assertEquals(Notice.Archived, repo.resolveWidget(id))
            repo.setArchived(id, false)
            assertEquals(row.stats, (repo.resolveWidget(id) as Tracked).stats)
            repo.delete(id)
            repo.create(input)
            assertEquals(Notice.Missing, repo.resolveWidget(id))
        } finally { db.close() }
    }

    @Test fun confirmationRevalidatesAndRollsBackFailedPublish() = runBlocking {
        val manager = app.backups
        manager.awaitStartup()
        val session = checkNotNull(manager.state.value.session)
        assertEquals(Notice.Recovering, manager.resolve(null, null))
        val repo = manager.activities(session)
        val a = repo.create(ActivityInput("A", "book", "blue"))
        val b = repo.create(ActivityInput("B", "drop", "green"))
        val first = fake(190000001)
        val second = fake(190000002)
        val widget = ActivityWidget()
        try {
            val row = manager.resolve(session, a) as Tracked
            val other = manager.resolve(session, b) as Tracked
            val choices = Choices(session, Binding(null), Settings(), listOf(row,other))
            assertTrue(runCatching { commitBinding(app, first, choices, row, { false }) {} }.isFailure)
            assertNull(Bindings.read(app, first))
            for (id in listOf(first,second)) commitBinding(app,id,choices,row,{ true }) {}
            val reconfigure = choices.copy(original = Bindings.current(app, first))
            assertTrue(runCatching { commitBinding(app, first, reconfigure, other, { true }) { error("Failed") } }.isFailure)
            assertEquals(a, Bindings.read(app,first))
            repo.setArchived(b,true)
            assertTrue(runCatching { commitBinding(app, first, reconfigure, other, { true }) {} }.isFailure)
            repo.setArchived(b,false)
            commitBinding(app,first,reconfigure,other,{ true }) {}
            assertEquals(b, Bindings.read(app,first))
            // A second configuration went A -> B -> A while the old A picker stayed open.
            Bindings.set(app, first, a)
            assertTrue("obsolete picker overwrote a newer binding", runCatching {
                commitBinding(app,first,reconfigure,other,{ true }) {}
            }.isFailure)
            assertEquals(a, Bindings.read(app, first))
            assertEquals(a, Bindings.read(app,second))
            widget.onDelete(app,first)
            assertNull(Bindings.read(app,first))
            assertEquals(a, Bindings.read(app,second))
            // Reuse the released synthetic ID for the same activity. Its old action must fail.
            commitBinding(app,first,choices,row,{ true }) {}
            val stale = com.pulkit.last.widget.Target(190000001, a, reconfigure.original.generation, session.epoch)
            check(runCatching { manager.quickLog(stale, session, { Bindings.current(app,first) }, { true }) }.isFailure)
            assertTrue(repo.observeLogs(a).first().isEmpty())
        } finally {
            widget.onDelete(app,first)
            widget.onDelete(app,second)
            repo.delete(a)
            repo.delete(b)
        }
    }

    @Test fun productionCompositionReadsIsolatedBinding() = runBlocking {
        val manager = app.backups
        manager.awaitStartup()
        val repo = manager.activities(checkNotNull(manager.state.value.session))
        val uuid = repo.create(ActivityInput("Widget fixture", "drop", "blue"))
        val id = fake(-190000005)
        val widget = ActivityWidget()
        try {
            Bindings.set(app, id, uuid)
            val size = WidgetLayout.Compact.minimum
            fun labels(view: android.view.View): List<String> = when (view) {
                is android.widget.TextView -> listOf(view.text.toString())
                is android.view.ViewGroup -> (0 until view.childCount).flatMap { labels(view.getChildAt(it)) }
                else -> emptyList()
            }
            suspend fun expect(label: String) {
                val views = widget.compose(app, id, size = size)
                instrumentation.runOnMainSync {
                    val view = views.apply(app, FrameLayout(app))
                    assertTrue(label, labels(view).contains(label))
                }
            }
            expect("Never logged")
            repo.setArchived(uuid, true)
            expect("Activity archived")
            repo.setArchived(uuid, false)
            repo.log(uuid)
            expect("DAYS AGO")
            repo.delete(uuid)
            expect("Activity unavailable")
        } finally {
            widget.onDelete(app, id)
            if (repo.observeActivity(uuid).first() != null) repo.delete(uuid)
        }
    }

    @Test fun bindingPersistence() = runBlocking {
        val id = fake(190000003)
        val phase = InstrumentationRegistry.getArguments().getString("binding")
        val uuid = "df5b9800-f2a1-4ad5-8ee1-08cb5f389843"
        if (phase != "read") {
            // Simulate storage written before binding generations existed.
            androidx.glance.appwidget.state.updateAppWidgetState(app, id) {
                it.clear()
                it[androidx.datastore.preferences.core.stringPreferencesKey("activity_uuid")] = uuid
            }
        }
        assertEquals(Binding(uuid, "legacy"), Bindings.current(app, id))
        assertEquals(uuid, Bindings.read(app,id))
        if (phase != "write") ActivityWidget().onDelete(app,id)
    }

    @Test fun glanceTranslatesEverySizeInBothSystemThemes() = runBlocking {
        val row = Tracked("test","Long name ".repeat(9),"shower", ActivityColor.Blue,
            ActivityStats(elapsedDays = 1001, latestRecordedDate = LocalDate.of(2022,1,2), weekCount = 23))
        for (night in listOf(false,true)) {
            val config = Configuration(app.resources.configuration)
            config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            val ctx = app.createConfigurationContext(config)
            assertEquals(if (night) 0xFF1B1B1B.toInt() else 0xFFFFFFFF.toInt(),ctx.getColor(R.color.widget_surface))
            val bg = androidx.compose.ui.graphics.Color(ctx.getColor(R.color.widget_surface)).luminance() + .05f
            for (color in ActivityColor.entries) {
                val fg = color.widgetTint(night).luminance() + .05f
                assertTrue(maxOf(bg,fg) / minOf(bg,fg) >= 3f)
            }
            val frame = Frame(row,row.art(ctx))
            check(frame.art!!.counter.width <= 384 && frame.art.counter.height <= 128)
            for (layout in WidgetLayout.entries) {
                for (checked in listOf(false, true)) {
                    val views = SnapshotWidget(frame.copy(checked = checked),190000004).compose(ctx, size = layout.minimum)
                    instrumentation.runOnMainSync {
                        val view = views.apply(ctx, FrameLayout(ctx))
                        assertNotNull(view)
                        val buttons = arrayListOf<android.view.View>()
                        view.findViewsWithText(buttons, if (checked) "Logged. Log again" else "Quick log",
                            android.view.View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION)
                        assertEquals(1, buttons.size)
                        // Glance can place the PendingIntent on a sizing/ripple wrapper.
                        val chain = generateSequence(buttons.single()) { it.parent as? android.view.View }.toList()
                        val target = chain.firstOrNull { it.hasOnClickListeners() }
                        assertNotNull("$layout " + chain.map { it.javaClass.simpleName }, target)
                        assertFalse(target === view)
                        fun hasSeparateBody(v: android.view.View): Boolean {
                            if (v === target) return false
                            if (v.hasOnClickListeners() && v !in chain) return true
                            return v is android.view.ViewGroup && (0 until v.childCount).any { hasSeparateBody(v.getChildAt(it)) }
                        }
                        assertTrue(hasSeparateBody(view))
                    }
                }
            }
        }
        for (notice in Notice.entries) {
            val views = SnapshotWidget(Frame(notice),190000004).compose(app, size = WidgetLayout.Compact.minimum)
            instrumentation.runOnMainSync {
                val root = views.apply(app, FrameLayout(app))
                for (label in listOf("Quick log", "Logged. Log again")) {
                    val actions = arrayListOf<android.view.View>()
                    root.findViewsWithText(actions, label, android.view.View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION)
                    assertTrue(actions.isEmpty())
                }
            }
        }
        val never = row.copy(stats = ActivityStats(), icon = "drop")
        SnapshotWidget(Frame(never,never.art(app)),190000004).compose(app)
        Unit
    }
}
