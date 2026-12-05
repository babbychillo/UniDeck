package com.unideck.app

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import com.unideck.app.backup.BackupManager
import com.unideck.app.data.local.UniDeckDatabase
import com.unideck.app.data.prefs.UserPreferencesRepository
import com.unideck.app.data.repository.UniDeckRepository

class UniDeckApplication : Application(), Configuration.Provider {

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(Log.ERROR)
            .build()

    val database: UniDeckDatabase by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        UniDeckDatabase.getInstance(this)
    }

    val preferencesRepository: UserPreferencesRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        UserPreferencesRepository(this)
    }

    val backupManager: BackupManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        BackupManager(this, database.uniDeckDao(), preferencesRepository, database)
    }

    val repository: UniDeckRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        UniDeckRepository(this, database.uniDeckDao(), preferencesRepository, backupManager)
    }

    @Volatile
    var isBootstrapComplete: Boolean = false

    override fun onCreate() {
        super.onCreate()
        // Keep Application.onCreate() completely free of Room, DataStore, WorkManager,
        // BackupManager, or notification-channel I/O so cold-start frame 1 renders immediately.
    }
}
