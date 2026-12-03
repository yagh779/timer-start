package com.timer.start.di

import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import com.timer.start.R
import com.timer.start.data.repository.DataStoreSettingsRepository
import com.timer.start.data.repository.DataStoreTimerRepository
import com.timer.start.domain.repository.SettingsRepository
import com.timer.start.domain.repository.TimerRepository
import com.timer.start.domain.repository.TimerScheduler
import com.timer.start.domain.usecase.TimerUseCases
import com.timer.start.platform.AlertFeedback
import com.timer.start.platform.AlertFeedbackImpl
import com.timer.start.platform.TimerAlarmScheduler

/** Android implementation of the manual dependency container. */
class AppContainerImpl(context: Context) : AppContainer {

    private val appContext = context.applicationContext

    override val timerRepository: TimerRepository = DataStoreTimerRepository(appContext)

    override val settingsRepository: SettingsRepository = DataStoreSettingsRepository(appContext)

    override val timerScheduler: TimerScheduler = TimerAlarmScheduler(appContext)

    override val timerUseCases: TimerUseCases = TimerUseCases(timerRepository, timerScheduler)

    override val alertFeedback: AlertFeedback = AlertFeedbackImpl(appContext)

    override val notificationsAllowed: Boolean
        get() = (appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .areNotificationsEnabled()

    override fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, appContext.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(intent)
    }

    override fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent.resolveActivity(appContext.packageManager) != null) {
            appContext.startActivity(intent)
        } else {
            val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("link", url))
            Toast.makeText(appContext, appContext.getString(R.string.url_copied), Toast.LENGTH_SHORT).show()
        }
    }
}
