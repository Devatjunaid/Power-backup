package com.powerbackup.app

import android.app.Application
import com.powerbackup.app.data.AppDatabase
import com.powerbackup.app.data.SettingsRepository
import com.powerbackup.app.service.Notifications
import com.powerbackup.app.service.OutageCompanion
import com.powerbackup.app.service.PowerWatch
import com.powerbackup.app.service.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PowerBackupApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.get(this) }
    val settings: SettingsRepository by lazy { SettingsRepository(this) }

    /** App-wide scope for short background jobs that must outlive a screen. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)
        // Safety net: re-arm alarms on every start in case they were cleared (update, force-stop, clock change).
        appScope.launch {
            runCatching { ReminderScheduler.reschedule(this@PowerBackupApp) }
            runCatching { OutageCompanion.sync(this@PowerBackupApp) }
            runCatching { PowerWatch.restore(this@PowerBackupApp) }
        }
    }
}
