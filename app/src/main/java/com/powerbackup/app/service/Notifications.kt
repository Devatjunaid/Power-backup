package com.powerbackup.app.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.powerbackup.app.MainActivity
import com.powerbackup.app.R

object Notifications {
    const val CHANNEL_REMINDERS = "reminders"
    /** Silent, ongoing "outage in progress" notification with a live timer. */
    const val CHANNEL_OUTAGE = "outage_live"
    /** Heads-up warning shortly before the backup runs out. */
    const val CHANNEL_ALERTS = "backup_alerts"

    const val ID_REMINDER = 3
    const val ID_OUTAGE = 10
    const val ID_RUN_OUT = 11

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_REMINDERS, context.getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(CHANNEL_OUTAGE, context.getString(R.string.channel_outage), NotificationManager.IMPORTANCE_LOW).apply {
                    description = context.getString(R.string.channel_outage_desc)
                    setShowBadge(false)
                },
                NotificationChannel(CHANNEL_ALERTS, context.getString(R.string.channel_alerts), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = context.getString(R.string.channel_alerts_desc)
                },
            )
        )
    }

    /** Opens the app, optionally on a given screen (see Routes.deepLinkable). */
    fun openAppIntent(context: Context, route: String? = null): PendingIntent = PendingIntent.getActivity(
        context, route?.hashCode() ?: 0,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .apply { if (route != null) putExtra(MainActivity.EXTRA_ROUTE, route) },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun builder(context: Context, channel: String, title: String, text: String, route: String? = null): NotificationCompat.Builder =
        NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.amber))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent(context, route))

    fun post(context: Context, id: Int, channel: String, title: String, text: String, route: String? = null) =
        show(context, id, builder(context, channel, title, text, route).setAutoCancel(true).build())

    fun show(context: Context, id: Int, notification: Notification) {
        if (!canPost(context)) return
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
        }
    }

    fun cancel(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)
}
