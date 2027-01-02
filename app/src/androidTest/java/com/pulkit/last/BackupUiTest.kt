package com.pulkit.last

import android.net.Uri
import android.appwidget.AppWidgetManager
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.pulkit.last.data.repository.ActivityInput
import com.pulkit.last.widget.*
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.core.content.FileProvider
import androidx.core.app.ActivityOptionsCompat
import androidx.test.platform.app.InstrumentationRegistry
import com.pulkit.last.backup.*
import com.pulkit.last.ui.LastApp
import com.pulkit.last.ui.home.HomeViewModel
import com.pulkit.last.ui.theme.LASTTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import java.io.File

class BackupUiTest {
    @get:Rule val ui = createComposeRule()
    private val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as LastApplication
    private val db = androidx.room.Room.inMemoryDatabaseBuilder(app, com.pulkit.last.data.local.LastDatabase::class.java).build()
    private val manager = BackupManager(app, db, StoredSettings(app, app.regressionStore),
        File(app.noBackupFilesDir, "regression-restore"))

    @After fun close() = db.close()
    private var result: Uri? = null
    private val picker = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>,
                input: I, options: ActivityOptionsCompat?) {
                dispatchResult(requestCode, result)
            }
        }
    }

    private fun node(text: String) = ui.onNodeWithText(text)
    private fun waitFor(text: String) = ui.waitUntil(10000) {
        ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }
    private fun tap(text: String) {
        waitFor(text)
        node(text).performScrollTo().performClick()
    }

    @Test fun validationCancellationExportAndConfirmedSwap() {
        check(app.packageName == "com.pulkit.last.isolated")
        val session = runBlocking { manager.state.first { it.session != null }.session!! }
        val widget = checkNotNull(GlanceAppWidgetManager(app).getGlanceIdBy(
            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -190000009)))
        val activity = runBlocking {
            manager.activities(session).create(ActivityInput("Binding fixture", "book", "blue"))
                .also { Bindings.set(app, widget, it) }
        }
        val model = HomeViewModel(manager.activities(session), manager.preferences(session))
        val folder = File(app.cacheDir, "fixtures").apply { mkdirs() }
        val file = File(folder, "synthetic.json")
        val uri = FileProvider.getUriForFile(app, "com.pulkit.last.isolated.fixtures", file)
        ui.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides picker) {
                LASTTheme { LastApp(model, manager) }
            }
        }
        node("SETTINGS").performClick()
        tap("Backup & restore")
        waitFor("Estimated size")
        val before = runBlocking { manager.summary.first() }
        tap("Export backup")
        tap("Import backup")
        check(runBlocking { manager.summary.first().exported } == before.exported)
        result = uri
        file.writeText("{}")
        tap("Import backup")
        waitFor("OK")
        node("OK").performClick()
        val incoming = Backup(1000, "test", emptyList(), emptyList(), Settings(Appearance.Dark, Layout.LIST))
        file.writeBytes(incoming.encode())
        tap("Import backup")
        waitFor("VALIDATED")
        tap("Cancel")
        check(manager.state.value.session === session)
        tap("Import backup")
        tap("Export current data first")
        waitFor("OK")
        node("OK").performClick()
        waitFor("VALIDATED")
        val exported = decodeBackup(file.readBytes())
        check(listOf("activity_uuid", "-190000009").none { file.readText().contains(it) })
        check(runBlocking { manager.summary.first().exported } != null)
        check(manager.state.value.session === session)
        ui.onNode(hasText("Restore backup") and hasClickAction()).performScrollTo().performClick()
        ui.waitUntil(10000) { manager.state.value.session?.let { it !== session } == true }
        val restored = manager.state.value.session!!
        runBlocking {
            check(manager.preferences(restored).data.first() == incoming.preferences)
            check(runCatching { manager.preferences(session).update { Settings() } }.isFailure)
            check(Bindings.read(app, widget) == activity)
            check(manager.resolve(restored, activity) == Notice.Missing)
            check(manager.resolve(session, activity) == Notice.Recovering)
            manager.export(uri, true)
            check(decodeBackup(file.readBytes()).preferences == exported.preferences)
            manager.restore(manager.inspect(null))
            val recovered = manager.state.first { it.session != null && it.session !== restored }.session!!
            check((manager.resolve(recovered, Bindings.read(app, widget)) as Tracked).id == activity)
            ActivityWidget().onDelete(app, widget)
            manager.activities(recovered).delete(activity)
            manager.deleteCopy()
            check(manager.summary.first().previous == null)
            manager.acknowledge()
        }
    }
}
