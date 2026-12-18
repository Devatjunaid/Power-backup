package com.powerbackup.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.powerbackup.app.PowerBackupApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Alarms are wiped on reboot and when the app is updated, and a clock or time-zone change moves
 * every "next cut" time. Re-arm the schedule reminder and the outage companion in all these cases.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED) return
        val pending = goAsync()
        val app = context.applicationContext as PowerBackupApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.reschedule(app)
                OutageCompanion.sync(app)
                PowerWatch.restore(app)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val HANDLED = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
