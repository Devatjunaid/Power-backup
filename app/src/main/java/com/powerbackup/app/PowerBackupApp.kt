package com.powerbackup.app

import android.app.Application
import com.powerbackup.app.data.AppDatabase
import com.powerbackup.app.data.SettingsRepository
import com.powerbackup.app.service.Notifications

class PowerBackupApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.get(this) }
    val settings: SettingsRepository by lazy { SettingsRepository(this) }

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)
    }
}
