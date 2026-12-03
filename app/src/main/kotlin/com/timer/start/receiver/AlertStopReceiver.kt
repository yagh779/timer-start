package com.timer.start.receiver

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.timer.start.service.AlertService

/** Stops the currently playing alert without issuing a start command to the service. */
class AlertStopReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_STOP_ALERT = "com.timer.start.action.STOP_ALERT"
    }

    override fun onReceive(context: Context, intent: Intent) {
        context.stopService(Intent(context, AlertService::class.java))
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(AlertService.NOTIFICATION_ID)
    }
}
