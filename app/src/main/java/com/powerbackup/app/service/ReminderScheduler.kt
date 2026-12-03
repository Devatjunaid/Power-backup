package com.powerbackup.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.powerbackup.app.PowerBackupApp
import com.powerbackup.app.R
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.data.ScheduledCut
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

data class UpcomingCut(val cut: ScheduledCut, val startMillis: Long)

object ReminderScheduler {
    private const val EXTRA_START = "start"
    private const val EXTRA_LENGTH = "length"

    /** Next occurrence of any weekly cut that starts after [afterMillis]. */
    fun nextCut(cuts: List<ScheduledCut>, afterMillis: Long = System.currentTimeMillis()): UpcomingCut? {
        if (cuts.isEmpty()) return null
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        var best: UpcomingCut? = null
        for (offset in 0..7) {
            val date = today.plusDays(offset.toLong())
            for (cut in cuts.filter { it.dayOfWeek == date.dayOfWeek.value }) {
                val start = LocalDateTime.of(date, java.time.LocalTime.MIDNIGHT)
                    .plusMinutes(cut.startMinute.toLong()).atZone(zone).toInstant().toEpochMilli()
                if (start > afterMillis && (best == null || start < best.startMillis)) best = UpcomingCut(cut, start)
            }
            if (best != null) return best
        }
        return best
    }

    private fun pendingIntent(context: Context, start: Long = 0, length: Int = 0): PendingIntent =
        PendingIntent.getBroadcast(
            context, 42,
            Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_START, start).putExtra(EXTRA_LENGTH, length),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    suspend fun reschedule(context: Context) {
        val app = context.applicationContext as PowerBackupApp
        val settings = app.settings.current()
        val am = context.getSystemService(AlarmManager::class.java)
        am.cancel(pendingIntent(context))
        if (!settings.notifications) return
        val lead = settings.reminderMinutes * 60_000L
        val next = nextCut(app.database.scheduleDao().getAll(), System.currentTimeMillis() + lead) ?: return
        // Inexact alarm: no special permission needed and a few minutes of drift is fine for a reminder.
        am.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            next.startMillis - lead,
            pendingIntent(context, next.startMillis, next.cut.lengthMinutes),
        )
    }

    fun rescheduleAsync(context: Context) {
        CoroutineScope(Dispatchers.IO).launch { reschedule(context) }
    }

    internal fun extras(intent: Intent) = intent.getLongExtra(EXTRA_START, 0) to intent.getIntExtra(EXTRA_LENGTH, 0)
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as PowerBackupApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val (start, length) = ReminderScheduler.extras(intent)
                val s = app.settings.current()
                if (start > 0 && s.notifications) {
                    val load = PowerCalc.summarize(app.database.applianceDao().getAll()).backupWatts
                    // Realistic (Peukert-adjusted) runtime, so the reminder doesn't promise more than the battery gives.
                    val backup = PowerCalc.realisticHours(s, load)
                    val cutHours = length / 60.0
                    val verdict = when {
                        !s.hasInverter || load <= 0 -> ""
                        s.warnBackupShort && backup < cutHours -> app.getString(R.string.notif_reminder_short, Fmt.hours(backup))
                        else -> app.getString(R.string.notif_reminder_ok, Fmt.hours(backup))
                    }
                    Notifications.post(
                        app, Notifications.ID_REMINDER, Notifications.CHANNEL_REMINDERS,
                        app.getString(R.string.notif_reminder_title, Fmt.time(start)),
                        app.getString(R.string.notif_reminder_body, Fmt.hours(cutHours), verdict).trim(),
                        if (s.warnBackupShort && backup < cutHours) Routes.PLANNER else Routes.PREP,
                    )
                }
                ReminderScheduler.reschedule(app)
            } finally {
                pending.finish()
            }
        }
    }
}
