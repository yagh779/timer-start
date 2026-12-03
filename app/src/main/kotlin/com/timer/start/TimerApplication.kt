package com.timer.start

import android.app.Application
import com.timer.start.di.AppContainer
import com.timer.start.di.AppContainerImpl
import com.timer.start.platform.NotificationHelper

class TimerApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainerImpl(this)
        NotificationHelper.ensureChannels(this)
    }
}
