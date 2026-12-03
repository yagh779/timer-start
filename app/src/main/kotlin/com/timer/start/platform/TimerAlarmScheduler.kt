package com.timer.start.platform

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.timer.start.domain.model.AlertPoint
import com.timer.start.domain.model.TimerInstance
import com.timer.start.domain.repository.TimerScheduler
import com.timer.start.receiver.TimerAlarmReceiver

/** Schedules exact alarms for each alert point and the timer end. */
class TimerAlarmScheduler(context: Context) : TimerScheduler {

    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val scheduled = mutableMapOf<String, MutableList<PendingIntent>>()

    override fun schedule(instance: TimerInstance) {
        cancel(instance.id)
        if (!instance.isActive) return

        val intents = mutableListOf<PendingIntent>()
        intents += scheduleAlarm(instance, null, instance.endAtEpochMs(), isEnd = true)

        val now = System.currentTimeMillis()
        instance.alerts.forEach { alert ->
            if (alert.id !in instance.firedAlertIds) {
                val at = instance.alertTriggerAtEpochMs(alert)
                if (at > now) {
                    intents += scheduleAlarm(instance, alert, at, isEnd = false)
                }
            }
        }
        scheduled[instance.id] = intents
    }

    override fun cancel(instanceId: String) {
        scheduled.remove(instanceId)?.forEach { alarmManager.cancel(it) }
    }

    override fun cancelAll() {
        scheduled.values.flatten().forEach { alarmManager.cancel(it) }
        scheduled.clear()
    }

    private fun scheduleAlarm(
        instance: TimerInstance,
        alert: AlertPoint?,
        atEpochMs: Long,
        isEnd: Boolean,
    ): PendingIntent {
        val intent = Intent(appContext, TimerAlarmReceiver::class.java).apply {
            action = TimerAlarmReceiver.ACTION_ALARM
            data = Uri.parse("timer://${instance.id}/${alert?.id ?: "end"}")
            putExtra(TimerAlarmReceiver.EXTRA_INSTANCE_ID, instance.id)
            putExtra(TimerAlarmReceiver.EXTRA_IS_END, isEnd)
            if (alert != null) putExtra(TimerAlarmReceiver.EXTRA_ALERT_ID, alert.id)
        }
        val pending = PendingIntent.getBroadcast(
            appContext,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()
        if (exactAllowed) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atEpochMs, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atEpochMs, pending)
        }
        return pending
    }
}
