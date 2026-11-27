package com.powerbackup.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.powerbackup.app.PowerBackupApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Restores the next load-shedding reminder after a reboot. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        val app = context.applicationContext as PowerBackupApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.reschedule(app)
            } finally {
                pending.finish()
            }
        }
    }
}
