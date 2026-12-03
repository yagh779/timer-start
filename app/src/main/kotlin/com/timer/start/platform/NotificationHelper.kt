package com.timer.start.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.timer.start.MainActivity
import com.timer.start.R
import com.timer.start.receiver.AlertStopReceiver
import com.timer.start.service.AlertService

object NotificationHelper {

    const val CHANNEL_ALERTS = "timer_alerts"
    const val CHANNEL_SERVICE = "timer_service"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        // Sound and vibration are driven by AlertService for the exact configured duration,
        // so the channels themselves stay silent to avoid playing twice.
        val alerts = NotificationChannel(
            CHANNEL_ALERTS,
            context.getString(R.string.notification_channel_alerts),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notification_channel_alerts_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(true)
        }
        val service = NotificationChannel(
            CHANNEL_SERVICE,
            context.getString(R.string.notification_channel_service),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        manager.createNotificationChannel(alerts)
        manager.createNotificationChannel(service)
    }

    fun buildAlertNotification(
        context: Context,
        title: String,
        text: String,
        asAlert: Boolean = true,
    ): Notification {
        val stopIntent = Intent(context, AlertStopReceiver::class.java).apply {
            action = AlertStopReceiver.ACTION_STOP_ALERT
        }
        val stopPending = PendingIntent.getBroadcast(
            context,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val contentIntent = Intent(context, MainActivity::class.java)
        val contentPending = PendingIntent.getActivity(
            context,
            2,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(
            context,
            if (asAlert) CHANNEL_ALERTS else CHANNEL_SERVICE,
        )
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title.ifEmpty { context.getString(R.string.app_name) })
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setOngoing(true)
            .setContentIntent(contentPending)
            .addAction(0, context.getString(R.string.notification_stop), stopPending)
        builder.setPriority(
            if (asAlert) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW,
        )
        return builder.build()
    }
}
