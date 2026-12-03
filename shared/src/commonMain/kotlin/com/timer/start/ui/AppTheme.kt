package com.timer.start.ui

import androidx.compose.ui.graphics.Color
import com.timer.start.domain.model.TimerStatus
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * Accent colors used across the app in addition to the Miuix color scheme.
 */
object TimerAccent {
    val Running = Color(0xFF4C6FFF)
    val Paused = Color(0xFFFF9F1C)
    val Finished = Color(0xFF19B36B)
    val Cancelled = Color(0xFF8C97AB)
    val Violet = Color(0xFF7C5CFF)
    val Teal = Color(0xFF12B5A5)
}

fun timerStatusColor(status: TimerStatus): Color = when (status) {
    TimerStatus.RUNNING -> TimerAccent.Running
    TimerStatus.PAUSED -> TimerAccent.Paused
    TimerStatus.FINISHED -> TimerAccent.Finished
    TimerStatus.CANCELLED -> TimerAccent.Cancelled
}

fun timerLightColors(): Colors = lightColorScheme(
    primary = Color(0xFF4C6FFF),
    primaryVariant = Color(0xFF7C5CFF),
    primaryContainer = Color(0xFF6D8BFF),
    onPrimaryContainer = Color.White,
    tertiaryContainer = Color(0xFFEEF1FF),
    onTertiaryContainer = Color(0xFF4453C4),
    tertiaryContainerVariant = Color(0xFFE6EBFF),
    background = Color(0xFFF4F6FF),
    surface = Color(0xFFF4F6FF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE7ECFB),
    onSurfaceContainerVariant = Color(0xFF8A92AE),
    outline = Color(0xFFD4DBEF),
    dividerLine = Color(0xFFE2E7F5),
    sliderKeyPointForeground = Color(0xFF7C5CFF),
)

fun timerDarkColors(): Colors = darkColorScheme(
    primary = Color(0xFF8FB0FF),
    primaryVariant = Color(0xFFB59BFF),
    primaryContainer = Color(0xFF3A56D4),
    onPrimaryContainer = Color.White,
    tertiaryContainer = Color(0xFF1D2338),
    onTertiaryContainer = Color(0xFFB7C6FF),
    tertiaryContainerVariant = Color(0xFF20263C),
    background = Color(0xFF0D1018),
    surface = Color(0xFF0D1018),
    surfaceContainer = Color(0xFF161B27),
    surfaceContainerHigh = Color(0xFF242C40),
    onSurfaceContainerVariant = Color(0xFF9AA3BA),
    outline = Color(0xFF2C3344),
    dividerLine = Color(0xFF262E3F),
    sliderKeyPointForeground = Color(0xFFB59BFF),
)
