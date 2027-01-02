package com.pulkit.last

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.test.platform.app.InstrumentationRegistry
import com.pulkit.last.widget.*
import kotlinx.coroutines.runBlocking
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
