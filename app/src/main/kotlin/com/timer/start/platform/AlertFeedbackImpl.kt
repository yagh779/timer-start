package com.timer.start.platform

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import com.timer.start.R
import com.timer.start.domain.model.RingMode
import com.timer.start.service.AlertService

/**
 * Bridges alert requests to the foreground [AlertService], which is the single place that
 * posts the notification and plays the sound/vibration for the configured duration. This keeps
 * foreground (in-app) and background (alarm receiver) behaviour identical.
 */
class AlertFeedbackImpl(context: Context) : AlertFeedback {

    private val appContext = context.applicationContext

    override fun play(mode: RingMode, durationMs: Long, title: String?, text: String?) {
        val intent = Intent(appContext, AlertService::class.java).apply {
            action = AlertService.ACTION_START
            putExtra(AlertService.EXTRA_TITLE, title ?: appContext.getString(R.string.app_name))
            putExtra(
                AlertService.EXTRA_TEXT,
                text ?: appContext.getString(R.string.notification_alert_text),
            )
            putExtra(AlertService.EXTRA_SOUND, mode.sound)
            putExtra(AlertService.EXTRA_VIBRATION, mode.vibration)
            putExtra(AlertService.EXTRA_NOTIFICATION, mode.notification)
            putExtra(AlertService.EXTRA_DURATION_MS, durationMs)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appContext.startForegroundService(intent)
            } else {
                appContext.startService(intent)
            }
        }
    }

    override fun stop() {
        runCatching { appContext.stopService(Intent(appContext, AlertService::class.java)) }
        runCatching {
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.cancel(AlertService.NOTIFICATION_ID)
        }
    }
}
