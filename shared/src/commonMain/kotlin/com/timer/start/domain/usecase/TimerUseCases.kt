package com.timer.start.domain.usecase

import com.timer.start.domain.model.AlertPoint
import com.timer.start.domain.model.RingMode
import com.timer.start.domain.model.TimerInstance
import com.timer.start.domain.model.TimerStatus
import com.timer.start.domain.model.TimerTemplate
import com.timer.start.domain.repository.TimerRepository
import com.timer.start.domain.repository.TimerScheduler
import com.timer.start.platform.nowMillis
import com.timer.start.platform.randomId
import kotlinx.coroutines.flow.first

sealed interface StartResult {
    data class Success(val instance: TimerInstance) : StartResult
    data class Invalid(val errors: List<ConfigError>) : StartResult
    data object LimitReached : StartResult
}

/** Coordinates validation, persistence and platform scheduling. */
class TimerUseCases(
    private val timerRepository: TimerRepository,
    private val timerScheduler: TimerScheduler,
) {

    suspend fun createAndStart(
        name: String,
        tags: List<String>,
        totalDurationMs: Long,
        alerts: List<AlertPoint>,
        ringMode: RingMode,
        ringDurationMs: Long,
        templateId: String? = null,
    ): StartResult {
        val errors = TimerValidator.validate(name, tags, totalDurationMs, alerts, ringMode)
        if (errors.isNotEmpty()) return StartResult.Invalid(errors)

        val activeCount = timerRepository.instances.first().count { it.isActive }
        if (activeCount >= TimerLimits.MAX_PARALLEL_INSTANCES) return StartResult.LimitReached

        val now = nowMillis()
        val instance = TimerInstance(
            id = randomId(),
            templateId = templateId,
            name = name,
            tags = tags,
            totalDurationMs = totalDurationMs,
            alerts = alerts,
            ringMode = ringMode,
            ringDurationMs = ringDurationMs,
            startedAtEpochMs = now,
            pausedTotalMs = 0L,
            pausedAtEpochMs = null,
            status = TimerStatus.RUNNING,
            firedAlertIds = emptyList(),
            finishedAtEpochMs = null,
            createdAtEpochMs = now,
        )
        timerRepository.saveInstance(instance)
        timerScheduler.schedule(instance)
        return StartResult.Success(instance)
    }

    suspend fun startFromTemplate(template: TimerTemplate): StartResult = createAndStart(
        name = template.name,
        tags = emptyList(),
        totalDurationMs = template.totalDurationMs,
        alerts = template.alerts,
        ringMode = template.ringMode,
        ringDurationMs = template.ringDurationMs,
        templateId = template.id,
    )

    suspend fun pause(instance: TimerInstance) {
        if (instance.status != TimerStatus.RUNNING) return
        val now = nowMillis()
        val updated = instance.copy(status = TimerStatus.PAUSED, pausedAtEpochMs = now)
        timerRepository.saveInstance(updated)
        timerScheduler.cancel(instance.id)
    }

    suspend fun resume(instance: TimerInstance) {
        if (instance.status != TimerStatus.PAUSED) return
        val now = nowMillis()
        val extraPause = instance.pausedAtEpochMs?.let { now - it } ?: 0L
        val updated = instance.copy(
            status = TimerStatus.RUNNING,
            pausedTotalMs = instance.pausedTotalMs + extraPause,
            pausedAtEpochMs = null,
        )
        timerRepository.saveInstance(updated)
        timerScheduler.schedule(updated)
    }

    suspend fun stop(instance: TimerInstance) {
        if (!instance.isActive) return
        timerScheduler.cancel(instance.id)
        timerRepository.saveInstance(
            instance.copy(
                status = TimerStatus.CANCELLED,
                pausedAtEpochMs = null,
                finishedAtEpochMs = nowMillis(),
            ),
        )
    }

    suspend fun finish(instance: TimerInstance) {
        if (!instance.isActive) return
        timerScheduler.cancel(instance.id)
        timerRepository.saveInstance(
            instance.copy(
                status = TimerStatus.FINISHED,
                pausedAtEpochMs = null,
                finishedAtEpochMs = nowMillis(),
            ),
        )
    }

    suspend fun markAlertFired(instance: TimerInstance, alertId: String) {
        if (alertId in instance.firedAlertIds) return
        timerRepository.saveInstance(
            instance.copy(firedAlertIds = instance.firedAlertIds + alertId),
        )
    }

    suspend fun deleteInstance(instanceId: String) {
        timerScheduler.cancel(instanceId)
        timerRepository.deleteInstance(instanceId)
    }

    suspend fun saveTemplate(
        templateId: String?,
        name: String,
        tags: List<String>,
        totalDurationMs: Long,
        alerts: List<AlertPoint>,
        ringMode: RingMode,
        ringDurationMs: Long,
    ): List<ConfigError> {
        val errors = TimerValidator.validate(name, tags, totalDurationMs, alerts, ringMode)
        if (errors.isNotEmpty()) return errors
        val duplicated = timerRepository.templates.first().any { existing ->
            existing.id != (templateId ?: "") && existing.name.trim().equals(name.trim(), ignoreCase = true)
        }
        if (duplicated) return listOf(ConfigError.TemplateNameExists)
        val now = nowMillis()
        val existingCreatedAt = templateId?.let { id ->
            timerRepository.templates.first().firstOrNull { it.id == id }?.createdAtEpochMs
        } ?: now
        timerRepository.upsertTemplate(
            TimerTemplate(
                id = templateId ?: randomId(),
                name = name,
                tags = tags,
                totalDurationMs = totalDurationMs,
                alerts = alerts,
                ringMode = ringMode,
                ringDurationMs = ringDurationMs,
                createdAtEpochMs = existingCreatedAt,
                updatedAtEpochMs = now,
            ),
        )
        return emptyList()
    }
}
