package com.timer.start.domain.model

/** Global defaults used when creating a new timer. */
data class TimerSettings(
    val themeMode: ThemeMode,
    val defaultRingMode: RingMode,
    val defaultRingDurationMs: Long,
    val schemaVersion: Int = 1,
) {
    companion object {
        val Default = TimerSettings(
            themeMode = ThemeMode.SYSTEM,
            defaultRingMode = RingMode.Default,
            defaultRingDurationMs = 10_000L,
            schemaVersion = 1,
        )
    }
}
