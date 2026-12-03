package com.timer.start.data.serializer

import com.timer.start.domain.model.AlertPoint
import com.timer.start.domain.model.AlertTriggerType
import com.timer.start.domain.model.RingMode
import com.timer.start.domain.model.ThemeMode
import com.timer.start.domain.model.TimerInstance
import com.timer.start.domain.model.TimerSettings
import com.timer.start.domain.model.TimerStatus
import com.timer.start.domain.model.TimerTemplate

fun RingMode.toDto(): RingModeDto = RingModeDto(notification, sound, vibration)

fun RingModeDto.toDomain(): RingMode = RingMode(notification, sound, vibration)

fun AlertPoint.toDto(): AlertPointDto =
    AlertPointDto(id, triggerType.name, offsetMs, ringDurationMs, label)

fun AlertPointDto.toDomain(): AlertPoint = AlertPoint(
    id = id,
    triggerType = runCatching { AlertTriggerType.valueOf(triggerType) }.getOrDefault(AlertTriggerType.REMAINING),
    offsetMs = offsetMs,
    ringDurationMs = ringDurationMs,
    label = label,
)

fun TimerTemplate.toDto(): TimerTemplateDto = TimerTemplateDto(
    id = id,
    name = name,
    tags = tags,
    totalDurationMs = totalDurationMs,
    alerts = alerts.map { it.toDto() },
    ringMode = ringMode.toDto(),
    ringDurationMs = ringDurationMs,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun TimerTemplateDto.toDomain(): TimerTemplate = TimerTemplate(
    id = id,
    name = name,
    tags = tags,
    totalDurationMs = totalDurationMs,
    alerts = alerts.map { it.toDomain() },
    ringMode = ringMode.toDomain(),
    ringDurationMs = ringDurationMs,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun TimerInstance.toDto(): TimerInstanceDto = TimerInstanceDto(
    id = id,
    templateId = templateId,
    name = name,
    tags = tags,
    totalDurationMs = totalDurationMs,
    alerts = alerts.map { it.toDto() },
    ringMode = ringMode.toDto(),
    ringDurationMs = ringDurationMs,
    startedAtEpochMs = startedAtEpochMs,
    pausedTotalMs = pausedTotalMs,
    pausedAtEpochMs = pausedAtEpochMs,
    status = status.name,
    firedAlertIds = firedAlertIds,
    finishedAtEpochMs = finishedAtEpochMs,
    createdAtEpochMs = createdAtEpochMs,
)

fun TimerInstanceDto.toDomain(): TimerInstance = TimerInstance(
    id = id,
    templateId = templateId,
    name = name,
    tags = tags,
    totalDurationMs = totalDurationMs,
    alerts = alerts.map { it.toDomain() },
    ringMode = ringMode.toDomain(),
    ringDurationMs = ringDurationMs,
    startedAtEpochMs = startedAtEpochMs,
    pausedTotalMs = pausedTotalMs,
    pausedAtEpochMs = pausedAtEpochMs,
    status = runCatching { TimerStatus.valueOf(status) }.getOrDefault(TimerStatus.CANCELLED),
    firedAlertIds = firedAlertIds,
    finishedAtEpochMs = finishedAtEpochMs,
    createdAtEpochMs = createdAtEpochMs,
)

fun TimerSettings.toDto(): TimerSettingsDto = TimerSettingsDto(
    themeMode = themeMode.name,
    defaultRingMode = defaultRingMode.toDto(),
    defaultRingDurationMs = defaultRingDurationMs,
    schemaVersion = schemaVersion,
)

fun TimerSettingsDto.toDomain(): TimerSettings = TimerSettings(
    themeMode = runCatching { ThemeMode.valueOf(themeMode) }.getOrDefault(ThemeMode.SYSTEM),
    defaultRingMode = defaultRingMode.toDomain(),
    defaultRingDurationMs = defaultRingDurationMs,
    schemaVersion = schemaVersion,
)
