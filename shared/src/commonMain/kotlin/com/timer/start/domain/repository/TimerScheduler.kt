package com.timer.start.domain.repository

import com.timer.start.domain.model.TimerInstance

/** Hands timer alert points to the platform alarm mechanism. */
interface TimerScheduler {
    fun schedule(instance: TimerInstance)
    fun cancel(instanceId: String)
    fun cancelAll()
}
