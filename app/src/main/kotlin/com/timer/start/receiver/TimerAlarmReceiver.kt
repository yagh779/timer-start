package com.timer.start.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.timer.start.TimerApplication
import com.timer.start.platform.AppVisibility
import com.timer.start.service.AlertService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Receives exact-alarm broadcasts and either finishes the timer or fires an alert point. */
class TimerAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_ALARM = "com.timer.start.action.ALARM"
        const val EXTRA_INSTANCE_ID = "instance_id"
        const val EXTRA_ALERT_ID = "alert_id"
        const val EXTRA_IS_END = "is_end"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val instanceId = intent.getStringExtra(EXTRA_INSTANCE_ID) ?: return
        val alertId = intent.getStringExtra(EXTRA_ALERT_ID)
        val isEnd = intent.getBooleanExtra(EXTRA_IS_END, false)
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = (context.applicationContext as TimerApplication).container
                val instance = container.timerRepository.instances.first()
                    .firstOrNull { it.id == instanceId } ?: return@launch
                if (!instance.isActive) return@launch
                // While the app is in the foreground the UI loop owns detection so it can show
                // the in-app dialog and route feedback exactly once; avoid a duplicate service.
                if (AppVisibility.isForeground) return@launch

                if (isEnd) {
                    val now = System.currentTimeMillis()
                    if (instance.remainingMs(now) > 0L) return@launch
                    container.timerUseCases.finish(instance)
                    if (!AppVisibility.isForeground) {
                        startAlertService(
                            context = context,
                            title = instance.name,
                            text = context.getString(com.timer.start.R.string.notification_end_text),
                            sound = instance.ringMode.sound,
                            vibration = instance.ringMode.vibration,
                            notification = instance.ringMode.notification,
                            durationMs = instance.ringDurationMs,
                        )
                    }
                } else if (alertId != null) {
                    val alert = instance.alerts.firstOrNull { it.id == alertId } ?: return@launch
                    if (alertId in instance.firedAlertIds) return@launch
                    container.timerUseCases.markAlertFired(instance, alertId)
                    if (!AppVisibility.isForeground) {
                        startAlertService(
                            context = context,
                            title = instance.name,
                            text = alert.label
                                ?: context.getString(com.timer.start.R.string.notification_alert_text),
                            sound = instance.ringMode.sound,
                            vibration = instance.ringMode.vibration,
                            notification = instance.ringMode.notification,
                            durationMs = alert.ringDurationMs,
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun startAlertService(
        context: Context,
        title: String,
        text: String,
        sound: Boolean,
        vibration: Boolean,
        notification: Boolean,
        durationMs: Long,
    ) {
        val serviceIntent = Intent(context, AlertService::class.java).apply {
            action = AlertService.ACTION_START
            putExtra(AlertService.EXTRA_TITLE, title)
            putExtra(AlertService.EXTRA_TEXT, text)
            putExtra(AlertService.EXTRA_SOUND, sound)
            putExtra(AlertService.EXTRA_VIBRATION, vibration)
            putExtra(AlertService.EXTRA_NOTIFICATION, notification)
            putExtra(AlertService.EXTRA_DURATION_MS, durationMs)
        }
        runCatching { context.startForegroundService(serviceIntent) }
    }
}
