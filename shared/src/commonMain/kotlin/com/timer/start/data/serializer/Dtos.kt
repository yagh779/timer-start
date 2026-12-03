package com.timer.start.data.serializer

import kotlinx.serialization.Serializable

@Serializable
data class RingModeDto(
    val notification: Boolean = true,
    val sound: Boolean = true,
    val vibration: Boolean = false,
)

@Serializable
data class AlertPointDto(
    val id: String,
    val triggerType: String,
    val offsetMs: Long,
    val ringDurationMs: Long,
    val label: String? = null,
)

@Serializable
data class TimerTemplateDto(
    val id: String,
    val name: String,
    val tags: List<String> = emptyList(),
    val totalDurationMs: Long,
    val alerts: List<AlertPointDto> = emptyList(),
    val ringMode: RingModeDto = RingModeDto(),
    val ringDurationMs: Long,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Serializable
data class TimerInstanceDto(
    val id: String,
    val templateId: String? = null,
    val name: String,
    val tags: List<String> = emptyList(),
    val totalDurationMs: Long,
    val alerts: List<AlertPointDto> = emptyList(),
    val ringMode: RingModeDto = RingModeDto(),
    val ringDurationMs: Long,
    val startedAtEpochMs: Long,
    val pausedTotalMs: Long = 0L,
    val pausedAtEpochMs: Long? = null,
    val status: String,
    val firedAlertIds: List<String> = emptyList(),
    val finishedAtEpochMs: Long? = null,
    val createdAtEpochMs: Long,
)

@Serializable
data class TimerSettingsDto(
    val themeMode: String = "SYSTEM",
    val defaultRingMode: RingModeDto = RingModeDto(),
    val defaultRingDurationMs: Long = 10_000L,
    val schemaVersion: Int = 1,
)
