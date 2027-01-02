package com.pulkit.last

import android.app.Application
import androidx.room.Room
import com.pulkit.last.data.local.LastDatabase
import com.pulkit.last.data.repository.ActivityRepository

class LastApplication : Application() {
    internal val container by lazy { AppContainer(this) }
}

internal class AppContainer(application: Application) {
    private val database = Room.databaseBuilder(application, LastDatabase::class.java, "last.db").build()
    val settings = StoredSettings(application)
    val activities = ActivityRepository(database.activities())
}
