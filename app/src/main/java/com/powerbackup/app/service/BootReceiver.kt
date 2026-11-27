package com.powerbackup.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.powerbackup.app.PowerBackupApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Alarms are wiped on reboot and app updates, and a time or time-zone change moves when the next
 * cut falls, so all of these re-schedule the reminder and restore the live outage notification.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED) return
        val pending = goAsync()
        val app = context.applicationContext as PowerBackupApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.reschedule(app)
                OutageController.refresh(app)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val HANDLED = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
        )
    }
}
