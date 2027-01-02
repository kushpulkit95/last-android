package com.pulkit.last

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.test.platform.app.InstrumentationRegistry
import com.pulkit.last.widget.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import java.security.MessageDigest
import org.junit.Test

class WidgetUpgradeTest {
    @Test fun installedBindings() = runBlocking {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        check(app.packageName == "com.pulkit.last.isolated")
        val ids = AppWidgetManager.getInstance(app)
            .getAppWidgetIds(ComponentName(app, ActivityWidgetReceiver::class.java)).sorted()
        val snapshot = ids.map { number ->
            val uuid = Bindings.read(app, app.glanceId(number))
            if (uuid != null) check(java.util.UUID.fromString(uuid).toString() == uuid)
            "$number=$uuid"
        }
        val phase = InstrumentationRegistry.getArguments().getString("upgrade")
        if (phase == "capture" || phase == "compare") {
            check(ids.isNotEmpty())
            val manager = app.backups
            manager.awaitStartup()
            val session = checkNotNull(manager.state.value.session)
            val repo = manager.activities(session)
            val digest = MessageDigest.getInstance("SHA-256")
            for (number in ids) {
                check(app.ownsWidget(number))
                val binding = Bindings.current(app, app.glanceId(number))
                val id = checkNotNull(binding.uuid)
                val row = checkNotNull(repo.observeActivity(id).first())
                val logs = repo.observeLogs(id).first()
                val tracked = manager.resolve(session, id) as Tracked
                check(tracked.stats.totalCount == logs.size && tracked.stats == repo.statsFor(id, repo.today()))
                digest.update("$number|$binding|$row|$logs".encodeToByteArray())
                InstrumentationRegistry.getInstrumentation().sendStatus(0,android.os.Bundle().apply {
                    putString("stream", "id=$number water=${row.name == "Water Plants"} count=${logs.size} days=${tracked.stats.elapsedDays} weekly=${tracked.stats.weekCount}")
                })
            }
            val comparison = java.io.File(app.cacheDir, "upgrade-history-digest")
            if (phase == "capture") comparison.writeBytes(digest.digest()) else {
                check(comparison.readBytes().contentEquals(digest.digest()))
                check(comparison.delete())
            }
        }
        val file = java.io.File(app.cacheDir, "regression-widget-comparison")
        if (phase == "before") file.writeText(snapshot.joinToString())
        if (phase == "after") {
            check(file.readText() == snapshot.joinToString())
            check(file.delete())
        }
        InstrumentationRegistry.getInstrumentation().sendStatus(0,android.os.Bundle().apply {
            putString("stream", "Installed isolated instances: "+ids.size)
        })
    }
}
