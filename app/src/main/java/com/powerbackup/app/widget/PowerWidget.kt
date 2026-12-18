package com.powerbackup.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.powerbackup.app.PowerBackupApp
import com.powerbackup.app.R
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.service.Notifications
import com.powerbackup.app.service.OutageCompanion
import com.powerbackup.app.service.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Home-screen widget: grid status, live outage timer, backup left, next scheduled cut and a
 * one-tap "Power went out" / "Power is back" button.
 */
object PowerWidget {
    fun ids(context: Context): IntArray =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, PowerWidgetProvider::class.java))

    fun isPlaced(context: Context): Boolean = runCatching { ids(context).isNotEmpty() }.getOrDefault(false)

    /** Asks the launcher to pin the widget. Returns false when the launcher doesn't support it. */
    fun requestPin(context: Context): Boolean {
        val mgr = AppWidgetManager.getInstance(context)
        if (!mgr.isRequestPinAppWidgetSupported) return false
        return mgr.requestPinAppWidget(ComponentName(context, PowerWidgetProvider::class.java), null, null)
    }

    fun updateAll(context: Context) {
        val ids = ids(context)
        if (ids.isEmpty()) return
        val app = context.applicationContext as PowerBackupApp
        CoroutineScope(Dispatchers.IO).launch { render(app, ids) }
    }

    internal suspend fun render(app: PowerBackupApp, ids: IntArray) {
        val s = app.settings.current()
        val open = app.database.outageDao().findOpen()
        val load = PowerCalc.summarize(app.database.applianceDao().getAll()).backupWatts
        val backupH = PowerCalc.backupHours(s, load)
        val now = System.currentTimeMillis()
        val next = ReminderScheduler.nextCut(app.database.scheduleDao().getAll(), now)

        val v = RemoteViews(app.packageName, R.layout.widget_power)
        v.setOnClickPendingIntent(R.id.w_root, Notifications.openAppIntent(app))
        val nextText = next?.let { "Next cut ${dayLabel(it.startMillis)} ${Fmt.time(it.startMillis)}" } ?: "No cuts scheduled"

        if (open != null) {
            v.setInt(R.id.w_root, "setBackgroundResource", R.drawable.widget_bg_outage)
            v.setImageViewResource(R.id.w_dot, R.drawable.widget_dot_off)
            v.setTextViewText(R.id.w_status, "Power out · since ${Fmt.time(open.startMillis)}")
            v.setViewVisibility(R.id.w_big, View.GONE)
            v.setViewVisibility(R.id.w_timer, View.VISIBLE)
            v.setChronometer(R.id.w_timer, SystemClock.elapsedRealtime() - (now - open.startMillis), null, true)
            val endsAt = open.startMillis + (backupH * 3_600_000).toLong()
            v.setTextViewText(
                R.id.w_line1,
                when {
                    !s.hasInverter || backupH <= 0 -> "Outage timer running"
                    endsAt > now -> "Backup until about ${Fmt.time(endsAt)}"
                    else -> "Estimated backup has run out"
                },
            )
            v.setTextViewText(R.id.w_line2, nextText)
            v.setTextViewText(R.id.w_action, "Power is back")
            v.setInt(R.id.w_action, "setBackgroundResource", R.drawable.widget_btn_white)
            v.setTextColor(R.id.w_action, 0xFFB8360A.toInt())
            v.setOnClickPendingIntent(R.id.w_action, OutageCompanion.stopIntent(app))
        } else {
            v.setInt(R.id.w_root, "setBackgroundResource", R.drawable.widget_bg)
            v.setImageViewResource(R.id.w_dot, R.drawable.widget_dot_on)
            v.setTextViewText(R.id.w_status, "Grid on")
            v.setViewVisibility(R.id.w_timer, View.GONE)
            v.setChronometer(R.id.w_timer, SystemClock.elapsedRealtime(), null, false)
            v.setViewVisibility(R.id.w_big, View.VISIBLE)
            v.setTextViewText(R.id.w_big, if (s.hasInverter && backupH > 0) Fmt.hours(backupH) else "—")
            v.setTextViewText(R.id.w_line1, if (s.hasInverter) "backup at $load W" else "Set up your inverter in the app")
            v.setTextViewText(R.id.w_line2, nextText)
            v.setTextViewText(R.id.w_action, "Power went out")
            v.setInt(R.id.w_action, "setBackgroundResource", R.drawable.widget_btn_amber)
            v.setTextColor(R.id.w_action, 0xFF1A1200.toInt())
            v.setOnClickPendingIntent(R.id.w_action, OutageCompanion.startIntent(app))
        }
        AppWidgetManager.getInstance(app).updateAppWidget(ids, v)
    }

    private fun dayLabel(ms: Long): String {
        val d = Fmt.dateOf(ms)
        val today = LocalDate.now()
        return when (d) {
            today -> "today"
            today.plusDays(1) -> "tomorrow"
            else -> d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        }
    }
}

class PowerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        // goAsync() is null when onUpdate is called directly instead of from a broadcast.
        val pending: PendingResult? = goAsync()
        val app = context.applicationContext as PowerBackupApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                PowerWidget.render(app, appWidgetIds)
            } finally {
                pending?.finish()
            }
        }
    }
}
