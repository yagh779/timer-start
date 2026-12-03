package com.timer.start.domain.usecase

/** Validation errors for a timer configuration draft. */
sealed interface ConfigError {
    data object DurationOutOfRange : ConfigError
    data object TooManyAlerts : ConfigError
    data class AlertOutOfRange(val index: Int) : ConfigError
    data class AlertRingTooLong(val index: Int) : ConfigError
    data object AlertOverlap : ConfigError
    data object RingModeRequired : ConfigError
    data object NameTooLong : ConfigError
    data object TemplateNameExists : ConfigError
    data class TagTooLong(val index: Int) : ConfigError
    data object TooManyTags : ConfigError
}

/** Hard limits shared by UI and domain validation. */
object TimerLimits {
    const val MIN_DURATION_MS: Long = 1_000L
    const val MAX_DURATION_MS: Long = 23L * 3_600_000L + 59L * 60_000L + 59_000L
    const val MAX_ALERTS: Int = 10
    const val MAX_TAGS: Int = 1
    const val MAX_TAG_LENGTH: Int = 12
    const val MAX_NAME_LENGTH: Int = 30
    const val MIN_RING_MS: Long = 1_000L
    const val MAX_RING_MS: Long = 60_000L
    const val MAX_PARALLEL_INSTANCES: Int = 5
    const val MIN_ALERT_GAP_MS: Long = 1_000L
}

object TimerValidator {
    fun validate(
        name: String,
        tags: List<String>,
        totalDurationMs: Long,
        alerts: List<com.timer.start.domain.model.AlertPoint>,
        ringMode: com.timer.start.domain.model.RingMode,
    ): List<ConfigError> {
        val errors = mutableListOf<ConfigError>()

        if (totalDurationMs < TimerLimits.MIN_DURATION_MS || totalDurationMs > TimerLimits.MAX_DURATION_MS) {
            errors += ConfigError.DurationOutOfRange
        }
        if (name.length > TimerLimits.MAX_NAME_LENGTH) {
            errors += ConfigError.NameTooLong
        }
        if (tags.size > TimerLimits.MAX_TAGS) {
            errors += ConfigError.TooManyTags
        }
        tags.forEachIndexed { index, tag ->
            if (tag.length > TimerLimits.MAX_TAG_LENGTH) {
                errors += ConfigError.TagTooLong(index)
            }
        }
        if (alerts.size > TimerLimits.MAX_ALERTS) {
            errors += ConfigError.TooManyAlerts
        }
        alerts.forEachIndexed { index, alert ->
            if (alert.offsetMs <= 0L || alert.offsetMs >= totalDurationMs) {
                errors += ConfigError.AlertOutOfRange(index)
            }
            val remainingAtAlertMs = when (alert.triggerType) {
                com.timer.start.domain.model.AlertTriggerType.REMAINING -> alert.offsetMs
                com.timer.start.domain.model.AlertTriggerType.ELAPSED -> totalDurationMs - alert.offsetMs
            }
            if (alert.ringDurationMs < TimerLimits.MIN_RING_MS ||
                alert.ringDurationMs > TimerLimits.MAX_RING_MS ||
                alert.ringDurationMs > remainingAtAlertMs
            ) {
                errors += ConfigError.AlertRingTooLong(index)
            }
        }
        // Detect overlapping trigger instants (minimum gap) among alerts.
        val offsets = alerts
            .filter { it.offsetMs > 0L && it.offsetMs < totalDurationMs }
            .map { alert ->
                when (alert.triggerType) {
                    com.timer.start.domain.model.AlertTriggerType.REMAINING -> totalDurationMs - alert.offsetMs
                    com.timer.start.domain.model.AlertTriggerType.ELAPSED -> alert.offsetMs
                }
            }
            .sorted()
        for (i in 1 until offsets.size) {
            if (offsets[i] - offsets[i - 1] < TimerLimits.MIN_ALERT_GAP_MS) {
                errors += ConfigError.AlertOverlap
                break
            }
        }
        if (!ringMode.anyEnabled) {
            errors += ConfigError.RingModeRequired
        }
        return errors
    }
}
