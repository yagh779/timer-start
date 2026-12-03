package com.timer.start.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.timer.start.TimerApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Re-schedules alarms for active timers after the device reboots. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = (context.applicationContext as TimerApplication).container
                container.timerRepository.instances.first()
                    .filter { it.isActive }
                    .forEach { container.timerScheduler.schedule(it) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
