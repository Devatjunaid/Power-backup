package com.powerbackup.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.powerbackup.app.PowerBackupApp
import com.powerbackup.app.R
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.service.Notifications
import com.powerbackup.app.service.OutageController
import com.powerbackup.app.service.OutageState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Home-screen widget: shows grid status and estimated backup, and logs an outage with one tap.
 * During an outage it shows a live timer and the time the battery should last until.
 */
object OutageWidget {

    fun updateAll(context: Context, st: OutageState) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, OutageWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val views = build(context, st)
        ids.forEach { mgr.updateAppWidget(it, views) }
    }

    private fun build(context: Context, st: OutageState): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_outage)
        val open = st.open
        v.setOnClickPendingIntent(R.id.widget_root, Notifications.openAppIntent(context))
        v.setOnClickPendingIntent(R.id.widget_action, OutageController.toggleIntent(context))

        if (open == null) {
            v.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_bg)
            v.setTextViewText(R.id.widget_status, context.getString(R.string.status_grid_on))
            v.setTextColor(R.id.widget_status, ContextCompat.getColor(context, R.color.widget_good))
            v.setViewVisibility(R.id.widget_timer, View.GONE)
            v.setViewVisibility(R.id.widget_big, View.VISIBLE)
            v.setTextViewText(R.id.widget_big, if (st.settings.hasInverter && st.loadWatts > 0) Fmt.hours(st.fullHours) else "–")
            v.setTextColor(R.id.widget_big, ContextCompat.getColor(context, R.color.widget_accent))
            v.setTextViewText(R.id.widget_sub, if (st.loadWatts > 0) context.getString(R.string.widget_backup_at, st.loadWatts) else context.getString(R.string.widget_add_loads))
            v.setTextColor(R.id.widget_sub, ContextCompat.getColor(context, R.color.widget_muted))
            v.setTextViewText(R.id.widget_action, context.getString(R.string.outages_start))
            v.setInt(R.id.widget_action, "setBackgroundResource", R.drawable.widget_button_outage)
            v.setTextColor(R.id.widget_action, ContextCompat.getColor(context, android.R.color.white))
        } else {
            val now = System.currentTimeMillis()
            v.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_bg_outage)
            v.setTextViewText(R.id.widget_status, context.getString(R.string.outages_since, Fmt.time(open.startMillis)))
            v.setTextColor(R.id.widget_status, ContextCompat.getColor(context, R.color.widget_on_outage_muted))
            v.setViewVisibility(R.id.widget_big, View.GONE)
            v.setViewVisibility(R.id.widget_timer, View.VISIBLE)
            v.setChronometer(R.id.widget_timer, SystemClock.elapsedRealtime() - (now - open.startMillis), null, true)
            val runOut = st.runOutAt
            v.setTextViewText(
                R.id.widget_sub,
                when {
                    st.loadWatts <= 0 -> context.getString(R.string.widget_no_loads)
                    runOut == null || runOut <= now -> context.getString(R.string.widget_used_up)
                    else -> context.getString(R.string.widget_until, Fmt.time(runOut))
                },
            )
            v.setTextColor(R.id.widget_sub, ContextCompat.getColor(context, R.color.widget_on_outage_muted))
            v.setTextViewText(R.id.widget_action, context.getString(R.string.outages_power_back))
            v.setInt(R.id.widget_action, "setBackgroundResource", R.drawable.widget_button_light)
            v.setTextColor(R.id.widget_action, ContextCompat.getColor(context, R.color.widget_outage_ink))
        }
        return v
    }
}

class OutageWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext as PowerBackupApp
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                OutageWidget.updateAll(app, OutageController.state(app))
            } finally {
                pending.finish()
            }
        }
    }
}
