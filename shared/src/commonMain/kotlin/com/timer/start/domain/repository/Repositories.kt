package com.timer.start.domain.repository

import com.timer.start.domain.model.TimerInstance
import com.timer.start.domain.model.TimerSettings
import com.timer.start.domain.model.TimerTemplate
import kotlinx.coroutines.flow.Flow

interface TimerRepository {
    val templates: Flow<List<TimerTemplate>>
    val instances: Flow<List<TimerInstance>>

    suspend fun upsertTemplate(template: TimerTemplate)
    suspend fun deleteTemplate(id: String)
    suspend fun saveInstance(instance: TimerInstance)
    suspend fun deleteInstance(id: String)
    suspend fun clearAll()
}

interface SettingsRepository {
    val settings: Flow<TimerSettings>
    suspend fun update(transform: (TimerSettings) -> TimerSettings)
}
