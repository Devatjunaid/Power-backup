package com.powerbackup.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.powerbackup.app.PowerBackupApp
import com.powerbackup.app.R
import com.powerbackup.app.data.SystemKind
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.data.Outage
import com.powerbackup.app.data.OutageType
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.widget.OutageWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Snapshot of what every outage surface (notification, widget, alarm) needs. */
data class OutageState(
    val open: Outage?,
    val settings: AppSettings,
    val loadWatts: Int,
) {
    /** Realistic runtime of a full battery at the current backup load. */
    val fullHours: Double get() = if (settings.hasInverter) PowerCalc.realisticHours(settings, loadWatts) else 0.0

    /** Estimated wall-clock time the battery runs flat, or null when no outage is running. */
    val runOutAt: Long?
        get() = open?.let { if (fullHours > 0) it.startMillis + (fullHours * 3_600_000).toLong() else null }

    fun hoursLeft(now: Long = System.currentTimeMillis()): Double {
        val o = open ?: return fullHours
        return (fullHours - (now - o.startMillis) / 3_600_000.0).coerceAtLeast(0.0)
    }
}

/**
 * Single entry point for starting and stopping outages, so the database, the live notification,
 * the "backup running out" alarm and the home-screen widget always agree.
 */
object OutageController {
    const val ACTION_START = "com.powerbackup.app.action.OUTAGE_START"
    const val ACTION_STOP = "com.powerbackup.app.action.OUTAGE_STOP"
    const val ACTION_TOGGLE = "com.powerbackup.app.action.OUTAGE_TOGGLE"
    const val ACTION_RUN_OUT = "com.powerbackup.app.action.RUN_OUT"
    private const val EXTRA_OUTAGE_ID = "outage_id"

    private val lock = Mutex()

    suspend fun start(app: PowerBackupApp, type: Int = OutageType.UNSCHEDULED) {
        lock.withLock {
            val dao = app.database.outageDao()
            if (dao.findOpen() == null) dao.insert(Outage(startMillis = System.currentTimeMillis(), type = type))
        }
        refresh(app)
    }

    suspend fun stop(app: PowerBackupApp) {
        lock.withLock {
            val dao = app.database.outageDao()
            dao.findOpen()?.let { dao.update(it.copy(endMillis = System.currentTimeMillis())) }
        }
        refresh(app)
    }

    suspend fun toggle(app: PowerBackupApp) {
        if (app.database.outageDao().findOpen() == null) start(app) else stop(app)
    }

    suspend fun state(app: PowerBackupApp): OutageState {
        val settings = app.settings.current()
        val load = PowerCalc.summarize(app.database.applianceDao().getAll()).backupWatts
        return OutageState(app.database.outageDao().findOpen(), settings, load)
    }

    /** Re-draws every outage surface from the database. Safe to call any time. */
    suspend fun refresh(app: PowerBackupApp) {
        val st = state(app)
        updateNotification(app, st)
        scheduleRunOutAlarm(app, st)
        if (st.open == null) Notifications.cancel(app, Notifications.ID_RUN_OUT)
        OutageWidget.updateAll(app, st)
    }

    fun refreshAsync(context: Context) {
        val app = context.applicationContext as PowerBackupApp
        CoroutineScope(Dispatchers.IO).launch { refresh(app) }
    }

    private fun broadcast(context: Context, action: String, requestCode: Int, outageId: Long = 0): PendingIntent =
        PendingIntent.getBroadcast(
            context, requestCode,
            Intent(context, OutageActionReceiver::class.java).setAction(action).putExtra(EXTRA_OUTAGE_ID, outageId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    fun stopIntent(context: Context) = broadcast(context, ACTION_STOP, 101)
    fun toggleIntent(context: Context) = broadcast(context, ACTION_TOGGLE, 102)

    private fun updateNotification(app: PowerBackupApp, st: OutageState) {
        val open = st.open
        if (open == null || !st.settings.outageAlerts) {
            Notifications.cancel(app, Notifications.ID_OUTAGE)
            return
        }
        val runOut = st.runOutAt
        val text = when {
            st.loadWatts <= 0 -> app.getString(R.string.notif_no_loads)
            runOut == null -> app.getString(R.string.notif_timer)
            runOut <= System.currentTimeMillis() -> app.getString(R.string.notif_ran_out, st.loadWatts)
            else -> app.getString(R.string.notif_until, st.loadWatts, Fmt.time(runOut), Fmt.hours(st.hoursLeft()))
        }
        val n = Notifications.builder(app, Notifications.CHANNEL_OUTAGE, app.getString(R.string.notif_since, Fmt.time(open.startMillis)), text, Routes.OUTAGES)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(true)
            .setWhen(open.startMillis)
            .setUsesChronometer(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(R.drawable.ic_notification, app.getString(R.string.outages_power_back), stopIntent(app))
            .addAction(R.drawable.ic_notification, app.getString(R.string.notif_checklist), Notifications.openAppIntent(app, Routes.PREP))
            .build()
        Notifications.show(app, Notifications.ID_OUTAGE, n)
    }

    private fun scheduleRunOutAlarm(app: PowerBackupApp, st: OutageState) {
        val am = app.getSystemService(AlarmManager::class.java)
        val pending = broadcast(app, ACTION_RUN_OUT, 103, st.open?.id ?: 0)
        am.cancel(pending)
        val runOut = st.runOutAt ?: return
        val warnMin = st.settings.runOutWarnMinutes
        if (warnMin <= 0 || st.loadWatts <= 0) return
        val at = runOut - warnMin * 60_000L
        if (at <= System.currentTimeMillis()) return
        // Inexact is fine: a warning a few minutes off still gives time to switch loads off.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
    }

    internal suspend fun handleRunOut(app: PowerBackupApp, outageId: Long) {
        val st = state(app)
        val open = st.open ?: return
        if (open.id != outageId || st.settings.runOutWarnMinutes <= 0) return
        Notifications.show(
            app, Notifications.ID_RUN_OUT,
            Notifications.builder(
                app, Notifications.CHANNEL_ALERTS,
                app.getString(R.string.notif_left, Fmt.hours(st.hoursLeft())),
                if (st.settings.systemKind == SystemKind.GENERATOR) app.getString(R.string.notif_left_fuel, st.loadWatts)
                else app.getString(R.string.notif_left_battery, st.loadWatts),
                Routes.PLANNER,
            ).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_HIGH).build(),
        )
        updateNotification(app, st)
    }

    internal fun outageId(intent: Intent) = intent.getLongExtra(EXTRA_OUTAGE_ID, 0)
}

/** Handles the notification's "Power is back" button, the widget button and the run-out alarm. */
class OutageActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as PowerBackupApp
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    OutageController.ACTION_START -> OutageController.start(app)
                    OutageController.ACTION_STOP -> OutageController.stop(app)
                    OutageController.ACTION_TOGGLE -> OutageController.toggle(app)
                    OutageController.ACTION_RUN_OUT -> OutageController.handleRunOut(app, OutageController.outageId(intent))
                }
            } finally {
                pending.finish()
            }
        }
    }
}
