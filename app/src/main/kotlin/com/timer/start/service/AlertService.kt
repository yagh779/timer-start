package com.timer.start.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.timer.start.platform.NotificationHelper

/**
 * Foreground service that posts the alert notification and plays the sound/vibration for a
 * bounded duration. Both the in-app path and the alarm receiver route through this service.
 */
class AlertService : Service() {

    companion object {
        const val ACTION_START = "com.timer.start.action.ALERT_START"
        const val ACTION_STOP = "com.timer.start.action.ALERT_STOP"
        const val EXTRA_TITLE = "title"
        const val EXTRA_TEXT = "text"
        const val EXTRA_SOUND = "sound"
        const val EXTRA_VIBRATION = "vibration"
        const val EXTRA_NOTIFICATION = "notification"
        const val EXTRA_DURATION_MS = "duration_ms"
        const val NOTIFICATION_ID = 1001
    }

    private val handler = Handler(Looper.getMainLooper())
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var latestStartId: Int = 0
    private var foregroundActive: Boolean = false
    private val stopRunnable = Runnable { finishPlayback(latestStartId) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            finishPlayback(-1)
            return START_NOT_STICKY
        }

        latestStartId = startId
        val title = intent?.getStringExtra(EXTRA_TITLE).orEmpty()
        val text = intent?.getStringExtra(EXTRA_TEXT).orEmpty()
        val sound = intent?.getBooleanExtra(EXTRA_SOUND, true) ?: true
        val vibration = intent?.getBooleanExtra(EXTRA_VIBRATION, false) ?: false
        val notification = intent?.getBooleanExtra(EXTRA_NOTIFICATION, true) ?: true
        val durationMs = (intent?.getLongExtra(EXTRA_DURATION_MS, 10_000L) ?: 10_000L)
            .coerceIn(1_000L, 60_000L)

        startForeground(
            NOTIFICATION_ID,
            NotificationHelper.buildAlertNotification(this, title, text, asAlert = notification),
        )
        foregroundActive = true

        beginPlayback(sound, vibration)
        handler.removeCallbacks(stopRunnable)
        handler.postDelayed(stopRunnable, durationMs)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(stopRunnable)
        finishPlayback(-1)
        super.onDestroy()
    }

    private fun beginPlayback(sound: Boolean, vibration: Boolean) {
        stopPlayback()
        if (sound) {
            ringtone = runCatching {
                RingtoneManager.getRingtone(
                    this,
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                )?.apply { play() }
            }.getOrNull()
        }
        if (vibration) {
            vibrator = obtainVibrator()?.apply {
                val pattern = longArrayOf(0L, 500L, 500L)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrate(pattern, 0)
                }
            }
        }
    }

    private fun stopPlayback() {
        runCatching { ringtone?.stop() }
        ringtone = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    private fun finishPlayback(ownerStartId: Int) {
        // Ignore stale auto-stop callbacks when a newer playback has already started.
        if (ownerStartId != -1 && ownerStartId != latestStartId) return
        handler.removeCallbacks(stopRunnable)
        stopPlayback()
        if (foregroundActive) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            foregroundActive = false
        }
        if (ownerStartId == -1) {
            stopSelf()
        } else {
            stopSelfResult(ownerStartId)
        }
    }

    private fun obtainVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
