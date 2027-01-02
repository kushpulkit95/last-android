package com.pulkit.last

import android.app.Application
import androidx.room.Room
import com.pulkit.last.data.local.LastDatabase
import com.pulkit.last.backup.BackupManager

class LastApplication : Application() {
    internal val container by lazy { AppContainer(this) }
}

internal class AppContainer(application: Application) {
    private val database = Room.databaseBuilder(application, LastDatabase::class.java, "last.db").build()
    val widgets = com.pulkit.last.widget.WidgetSync(application)
    val backups = BackupManager(application, database, StoredSettings(application), changed = widgets::changed)
}
