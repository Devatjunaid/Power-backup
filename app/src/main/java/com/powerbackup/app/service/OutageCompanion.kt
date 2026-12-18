package com.powerbackup.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.service.quicksettings.TileService
import androidx.core.app.NotificationCompat
import com.powerbackup.app.PowerBackupApp
import com.powerbackup.app.R
import com.powerbackup.app.data.Outage
import com.powerbackup.app.data.OutageType
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.FoodSafety
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.widget.PowerWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * While an outage is being logged:
 *  - an ongoing notification shows a live timer and a "Power is back" button, so the user can stop
 *    the log from the notification shade without opening the app;
 *  - an alarm fires shortly before the estimated backup runs out and posts a high-priority warning;
 *  - an alarm fires when fridge food is no longer safe (4 hours without power).
 * Everything is cleared when the outage ends. The home-screen widget and the Quick Settings tile
 * are refreshed on every change.
 */
object OutageCompanion {
    const val ACTION_STOP = "com.powerbackup.app.action.STOP_OUTAGE"
    const val ACTION_START = "com.powerbackup.app.action.START_OUTAGE"
    const val ACTION_LOW_BACKUP = "com.powerbackup.app.action.LOW_BACKUP"
    const val ACTION_FOOD = "com.powerbackup.app.action.FOOD_SAFETY"

    fun actionIntent(context: Context, action: String, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, requestCode,
            Intent(context, OutageActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    fun startIntent(context: Context) = actionIntent(context, ACTION_START, 6)
    fun stopIntent(context: Context) = actionIntent(context, ACTION_STOP, 7)

    /** Shows or refreshes the companion for the open outage; clears it when there is none. */
    suspend fun sync(context: Context) {
        val app = context.applicationContext as PowerBackupApp
        val open = app.database.outageDao().findOpen()
        if (open == null) clear(app) else show(app, open)
        refreshSurfaces(app)
    }

    fun syncAsync(context: Context) {
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch { sync(app) }
    }

    /** Starts logging an outage now (no-op if one is already running). */
    suspend fun start(context: Context, auto: Boolean = false) {
        val app = context.applicationContext as PowerBackupApp
        val dao = app.database.outageDao()
        if (dao.findOpen() == null) {
            dao.insert(Outage(startMillis = System.currentTimeMillis(), type = OutageType.UNSCHEDULED, autoDetected = auto))
        }
        Notifications.cancel(app, Notifications.ID_DETECT)
        sync(app)
    }

    /** Ends the running outage, if any. */
    suspend fun stop(context: Context) {
        val app = context.applicationContext as PowerBackupApp
        val dao = app.database.outageDao()
        dao.findOpen()?.let { dao.update(it.copy(endMillis = System.currentTimeMillis())) }
        Notifications.cancel(app, Notifications.ID_DETECT)
        sync(app)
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
                .addAction(0, "Power is back", stopIntent(app))
                .build()
            Notifications.notify(app, Notifications.ID_OUTAGE, n)
        } else {
            Notifications.cancel(app, Notifications.ID_OUTAGE)
        }

        val am = app.getSystemService(AlarmManager::class.java)
        val now = System.currentTimeMillis()
        val alarm = actionIntent(app, ACTION_LOW_BACKUP, 8)
        am.cancel(alarm)
        val warnAt = endsAt - s.lowBackupMinutes * 60_000L
        if (s.lowBackupAlert && s.hasInverter && backupMs > 0 && warnAt > now) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, warnAt, alarm)
        }

        val food = actionIntent(app, ACTION_FOOD, 9)
        am.cancel(food)
        val foodAt = outage.startMillis + FoodSafety.FRIDGE_SAFE_MS
        if (s.foodAlert && foodAt > now) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, foodAt, food)
        }
    }

    fun clear(context: Context) {
        Notifications.cancel(context, Notifications.ID_OUTAGE)
        Notifications.cancel(context, Notifications.ID_LOW_BACKUP)
        Notifications.cancel(context, Notifications.ID_FOOD)
        val am = context.getSystemService(AlarmManager::class.java)
        am.cancel(actionIntent(context, ACTION_LOW_BACKUP, 8))
        am.cancel(actionIntent(context, ACTION_FOOD, 9))
    }

    /** Widget and Quick Settings tile mirror the outage state. */
    fun refreshSurfaces(context: Context) {
        runCatching { PowerWidget.updateAll(context) }
        runCatching { TileService.requestListeningState(context, ComponentName(context, OutageTileService::class.java)) }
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

    internal suspend fun foodAlert(app: PowerBackupApp) {
        app.database.outageDao().findOpen() ?: return
        if (!app.settings.current().foodAlert) return
        Notifications.post(
            app, Notifications.ID_FOOD, Notifications.CHANNEL_ALERTS,
            "4 hours without power · check your fridge",
            "Perishable fridge food (meat, milk, leftovers) is no longer safe after 4 hours above 4 °C. " +
                "A full freezer stays safe for about 48 hours if you keep the door closed.",
        )
    }
}

class OutageActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as PowerBackupApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    OutageCompanion.ACTION_START -> OutageCompanion.start(app)
                    OutageCompanion.ACTION_STOP -> OutageCompanion.stop(app)
                    OutageCompanion.ACTION_LOW_BACKUP -> OutageCompanion.lowBackup(app)
                    OutageCompanion.ACTION_FOOD -> OutageCompanion.foodAlert(app)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
