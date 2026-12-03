package com.powerbackup.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.powerbackup.app.PowerBackupApp
import com.powerbackup.app.R
import com.powerbackup.app.data.Outage
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * While an outage is being logged:
 *  - an ongoing notification shows a live timer and a "Power is back" button, so the user can stop
 *    the log from the notification shade without opening the app;
 *  - an alarm fires shortly before the estimated backup runs out and posts a high-priority warning.
 * Everything is cleared when the outage ends.
 */
object OutageCompanion {
    const val ACTION_STOP = "com.powerbackup.app.action.STOP_OUTAGE"
    const val ACTION_LOW_BACKUP = "com.powerbackup.app.action.LOW_BACKUP"

    private fun actionIntent(context: Context, action: String, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, requestCode,
            Intent(context, OutageActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    /** Shows or refreshes the companion for [outage]; clears it when there is no open outage. */
    suspend fun sync(context: Context) {
        val app = context.applicationContext as PowerBackupApp
        val open = app.database.outageDao().findOpen()
        if (open == null) clear(app) else show(app, open)
    }

    fun syncAsync(context: Context) {
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch { sync(app) }
    }

    private suspend fun show(app: PowerBackupApp, outage: Outage) {
        val s = app.settings.current()
        val load = PowerCalc.summarize(app.database.applianceDao().getAll()).backupWatts
        val backupMs = (PowerCalc.backupHours(s, load) * 3_600_000).toLong()
        val endsAt = outage.startMillis + backupMs

        if (s.outageNotify) {
            val text = if (backupMs > 0 && s.hasInverter)
                "Backup estimated until ${Fmt.time(endsAt)} at $load W"
            else "Tap to add a note or view your log"
            val n = NotificationCompat.Builder(app, Notifications.CHANNEL_OUTAGE)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Power outage · since ${Fmt.time(outage.startMillis)}")
                .setContentText(text)
                .setWhen(outage.startMillis)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setColor(0xFFD1410C.toInt())
                .setContentIntent(Notifications.openAppIntent(app))
                .addAction(0, "Power is back", actionIntent(app, ACTION_STOP, 7))
                .build()
            Notifications.notify(app, Notifications.ID_OUTAGE, n)
        } else {
            Notifications.cancel(app, Notifications.ID_OUTAGE)
        }

        val am = app.getSystemService(AlarmManager::class.java)
        val alarm = actionIntent(app, ACTION_LOW_BACKUP, 8)
        am.cancel(alarm)
        val warnAt = endsAt - s.lowBackupMinutes * 60_000L
        if (s.lowBackupAlert && s.hasInverter && backupMs > 0 && warnAt > System.currentTimeMillis()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, warnAt, alarm)
        }
    }

    fun clear(context: Context) {
        Notifications.cancel(context, Notifications.ID_OUTAGE)
        Notifications.cancel(context, Notifications.ID_LOW_BACKUP)
        context.getSystemService(AlarmManager::class.java).cancel(actionIntent(context, ACTION_LOW_BACKUP, 8))
    }

    internal suspend fun lowBackup(app: PowerBackupApp) {
        val open = app.database.outageDao().findOpen() ?: return
        val s = app.settings.current()
        if (!s.lowBackupAlert) return
        val summary = PowerCalc.summarize(app.database.applianceDao().getAll())
        val backupMs = (PowerCalc.backupHours(s, summary.backupWatts) * 3_600_000).toLong()
        val leftMin = ((open.startMillis + backupMs - System.currentTimeMillis()) / 60_000).coerceAtLeast(0)
        val heavy = app.database.applianceDao().getAll().filter { it.onBackup }.maxByOrNull { it.totalWatts }
        val tip = heavy?.let { " Switching off ${it.name} (${it.totalWatts} W) buys the most time." }.orEmpty()
        Notifications.post(
            app, Notifications.ID_LOW_BACKUP, Notifications.CHANNEL_ALERTS,
            "Backup running low · about $leftMin min left",
            "Save your work and charge phones now.$tip",
        )
    }

    internal suspend fun stop(app: PowerBackupApp) {
        val dao = app.database.outageDao()
        dao.findOpen()?.let { dao.update(it.copy(endMillis = System.currentTimeMillis())) }
        clear(app)
    }
}

class OutageActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as PowerBackupApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    OutageCompanion.ACTION_STOP -> OutageCompanion.stop(app)
                    OutageCompanion.ACTION_LOW_BACKUP -> OutageCompanion.lowBackup(app)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
