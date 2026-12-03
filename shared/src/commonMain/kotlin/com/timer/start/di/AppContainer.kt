package com.timer.start.di

import com.timer.start.domain.repository.SettingsRepository
import com.timer.start.domain.repository.TimerRepository
import com.timer.start.domain.repository.TimerScheduler
import com.timer.start.domain.usecase.TimerUseCases
import com.timer.start.platform.AlertFeedback

/** Manual dependency container shared with the platform layer. */
interface AppContainer {
    val timerRepository: TimerRepository
    val settingsRepository: SettingsRepository
    val timerScheduler: TimerScheduler
    val timerUseCases: TimerUseCases
    val alertFeedback: AlertFeedback
    val notificationsAllowed: Boolean
    fun openNotificationSettings()
    fun openUrl(url: String)
}
