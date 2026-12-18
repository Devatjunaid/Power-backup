package com.powerbackup.app.service

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.powerbackup.app.PowerBackupApp
import com.powerbackup.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Automatic power-cut detection. Since Android 8 the charger plug/unplug broadcasts only reach
 * receivers registered at runtime, so a small foreground service keeps one registered while the
 * feature is on. It works when the phone charges from a wall socket that is NOT on the inverter:
 * when the grid fails, charging stops.
 */
object PowerWatch {
    fun apply(context: Context, enabled: Boolean) {
        val intent = Intent(context, PowerWatchService::class.java)
        if (enabled) {
            runCatching { ContextCompat.startForegroundService(context, intent) }
        } else {
            context.stopService(intent)
        }
    }

    /** Re-starts the watcher if the user turned it on (app start, boot, update). */
    suspend fun restore(context: Context) {
        val app = context.applicationContext as PowerBackupApp
        if (app.settings.current().autoDetect) apply(app, true)
    }

    fun isCharging(context: Context): Boolean {
        val i = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return false
        return i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
    }

    /** Charger unplugged: either start the timer or ask, depending on the user's choice. */
    internal suspend fun onUnplugged(app: PowerBackupApp) {
        val s = app.settings.current()
        if (!s.autoDetect || app.database.outageDao().findOpen() != null) return
        if (s.autoStart) {
            OutageCompanion.start(app, auto = true)
        } else {
            Notifications.post(
                app, Notifications.ID_DETECT, Notifications.CHANNEL_ALERTS,
                "Charger unplugged · did the power go out?",
                "Tap Start to log the outage and track your backup.",
                listOf("Start outage timer" to OutageCompanion.startIntent(app)),
            )
        }
    }

    /** Charging again: the grid is probably back. */
    internal suspend fun onPlugged(app: PowerBackupApp) {
        Notifications.cancel(app, Notifications.ID_DETECT)
        val s = app.settings.current()
        val open = app.database.outageDao().findOpen() ?: return
        if (!s.autoDetect) return
        if (s.autoStart && open.autoDetected) {
            OutageCompanion.stop(app)
        } else {
            Notifications.post(
                app, Notifications.ID_DETECT, Notifications.CHANNEL_ALERTS,
                "Charging again · is the power back?",
                "Tap Power is back to end the outage log.",
                listOf("Power is back" to OutageCompanion.stopIntent(app)),
            )
        }
    }
}

class PowerWatchService : Service() {
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val app = context.applicationContext as PowerBackupApp
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    when (intent.action) {
                        Intent.ACTION_POWER_DISCONNECTED -> PowerWatch.onUnplugged(app)
                        Intent.ACTION_POWER_CONNECTED -> PowerWatch.onPlugged(app)
                    }
                } finally {
                    pending.finish()
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val n = NotificationCompat.Builder(this, Notifications.CHANNEL_WATCH)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Watching for power cuts")
            .setContentText("Keep your phone on a charger that is not on the inverter")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(Notifications.openAppIntent(this))
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        try {
            ServiceCompat.startForeground(this, Notifications.ID_WATCH, n, type)
        } catch (_: Exception) {
            // Not allowed to start from the background right now: try again next time the app opens.
            stopSelf()
            return START_NOT_STICKY
        }
        if (!registered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
            }
            ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            registered = true
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (registered) runCatching { unregisterReceiver(receiver) }
        registered = false
        super.onDestroy()
    }
}
