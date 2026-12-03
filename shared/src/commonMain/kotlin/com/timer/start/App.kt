package com.timer.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.timer.start.di.AppContainer
import com.timer.start.domain.model.AlertPoint
import com.timer.start.domain.model.TimerInstance
import com.timer.start.domain.model.TimerSettings
import com.timer.start.domain.model.TimerTemplate
import com.timer.start.domain.usecase.StartResult
import com.timer.start.platform.PlatformBackHandler
import com.timer.start.platform.nowMillis
import com.timer.start.resources.*
import com.timer.start.ui.ProvideAppDimens
import com.timer.start.ui.timerDarkColors
import com.timer.start.ui.timerLightColors
import com.timer.start.ui.rememberCurrentTime
import com.timer.start.ui.screen.AboutScreen
import com.timer.start.ui.screen.EditorScreen
import com.timer.start.ui.screen.HomeScreen
import com.timer.start.ui.screen.SettingsScreen
import com.timer.start.ui.screen.TemplatesScreen
import com.timer.start.ui.screen.TimerDetailScreen
import com.timer.start.ui.screen.TimerDraft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.window.WindowDialog

private sealed interface Screen {
    data object Home : Screen
    data object Templates : Screen
    data class Editor(val templateId: String?) : Screen
    data class Detail(val instanceId: String) : Screen
    data object Settings : Screen
    data object About : Screen
}

private sealed interface OverlayEvent {
    data class Finished(val name: String, val durationMs: Long) : OverlayEvent
    data class Reminder(val name: String, val alert: AlertPoint, val durationMs: Long) : OverlayEvent
}

@Composable
fun App(container: AppContainer) {
    val instances by container.timerRepository.instances.collectAsState(initial = emptyList())
    val templates by container.timerRepository.templates.collectAsState(initial = emptyList())
    val settings by container.settingsRepository.settings.collectAsState(initial = TimerSettings.Default)

    val controller = remember(settings.themeMode) {
        ThemeController(
            lightColors = timerLightColors(),
            darkColors = timerDarkColors(),
            colorSchemeMode = when (settings.themeMode) {
                com.timer.start.domain.model.ThemeMode.SYSTEM -> ColorSchemeMode.System
                com.timer.start.domain.model.ThemeMode.LIGHT -> ColorSchemeMode.Light
                com.timer.start.domain.model.ThemeMode.DARK -> ColorSchemeMode.Dark
            },
        )
    }

    MiuixTheme(controller = controller) {
        ProvideAppDimens {
        val stack = remember { mutableStateListOf<Screen>() }
        if (stack.isEmpty()) stack.add(Screen.Home)

        val scope = rememberCoroutineScope()
        val now = rememberCurrentTime(1000L)
        var overlay by remember { mutableStateOf<OverlayEvent?>(null) }

        val latestInstances by rememberUpdatedState(instances)
        val finishedAlertTitle = stringResource(Res.string.alert_finished_title)
        val reminderAlertTitle = stringResource(Res.string.alert_reminder_title)

        LaunchedEffect(Unit) {
            while (true) {
                delay(1000L)
                val tick = nowMillis()
                val running = latestInstances.filter { it.status == com.timer.start.domain.model.TimerStatus.RUNNING }
                val finished = running.firstOrNull { it.remainingMs(tick) <= 0L }
                if (finished != null) {
                    container.timerUseCases.finish(finished)
                    container.alertFeedback.play(
                        finished.ringMode,
                        finished.ringDurationMs,
                        finished.name,
                        finishedAlertTitle,
                    )
                    if (overlay == null) overlay = OverlayEvent.Finished(finished.name, finished.ringDurationMs)
                    continue
                }
                val pending = running.firstNotNullOfOrNull { instance ->
                    instance.alerts
                        .filter { it.id !in instance.firedAlertIds && instance.alertTriggerAtEpochMs(it) <= tick }
                        .minByOrNull { instance.alertStartOffsetMs(it) }
                        ?.let { instance to it }
                }
                if (pending != null) {
                    val (instance, alert) = pending
                    container.timerUseCases.markAlertFired(instance, alert.id)
                    container.alertFeedback.play(
                        instance.ringMode,
                        instance.ringDurationMs,
                        instance.name,
                        reminderAlertTitle,
                    )
                    if (overlay == null) overlay = OverlayEvent.Reminder(instance.name, alert, instance.ringDurationMs)
                }
            }
        }

        LaunchedEffect(overlay) {
            val event = overlay ?: return@LaunchedEffect
            val durationMs = when (event) {
                is OverlayEvent.Finished -> event.durationMs
                is OverlayEvent.Reminder -> event.durationMs
            }
            delay(durationMs)
            if (overlay == event) {
                container.alertFeedback.stop()
                overlay = null
            }
        }

        // Show the in-app dialog from observed state transitions as well: the alarm
        // receiver may finalize the instance first (e.g. when lifecycle visibility is
        // uncertain), in which case a "still RUNNING" check alone would miss the event.
        val shownFinishedIds = remember { mutableSetOf<String>() }
        val shownAlertKeys = remember { mutableSetOf<String>() }
        LaunchedEffect(instances) {
            val nowMs = nowMillis()
            val windowStart = nowMs - 15_000L
            instances.forEach { instance ->
                if (instance.status == com.timer.start.domain.model.TimerStatus.FINISHED) {
                    val finishedAt = instance.finishedAtEpochMs ?: 0L
                    if (finishedAt >= windowStart && instance.id !in shownFinishedIds) {
                        shownFinishedIds.add(instance.id)
                        if (overlay == null) {
                            overlay = OverlayEvent.Finished(instance.name, instance.ringDurationMs)
                        }
                    }
                }
                instance.alerts.forEach { alert ->
                    val key = instance.id + "/" + alert.id
                    if (alert.id in instance.firedAlertIds && key !in shownAlertKeys) {
                        val triggeredAt = instance.alertTriggerAtEpochMs(alert)
                        if (triggeredAt in windowStart..nowMs) {
                            shownAlertKeys.add(key)
                            if (overlay == null) {
                                overlay = OverlayEvent.Reminder(instance.name, alert, instance.ringDurationMs)
                            }
                        }
                    }
                }
            }
        }

        fun pop() {
            if (stack.size > 1) stack.removeAt(stack.lastIndex)
        }

        fun push(screen: Screen) {
            stack.add(screen)
        }

        PlatformBackHandler(enabled = stack.size > 1) { pop() }

        val current = stack.last()

        when (current) {
            Screen.Home -> HomeScreen(
                instances = instances,
                templates = templates,
                now = now,
                onOpenTimer = { push(Screen.Detail(it)) },
                onNewTimer = { push(Screen.Editor(null)) },
                onTemplates = { push(Screen.Templates) },
                onSettings = { push(Screen.Settings) },
                notificationsAllowed = container.notificationsAllowed,
                onOpenNotificationSettings = { container.openNotificationSettings() },
                onDeleteFinished = { id ->
                    scope.launch { container.timerUseCases.deleteInstance(id) }
                },
            )

            Screen.Templates -> TemplatesScreen(
                templates = templates,
                onOpenTemplate = { push(Screen.Editor(it)) },
                onNewTemplate = { push(Screen.Editor(null)) },
                onStartTemplate = { template ->
                    scope.launch {
                        when (val result = container.timerUseCases.startFromTemplate(template)) {
                            is StartResult.Success -> {
                                stack.clear()
                                stack.add(Screen.Home)
                                stack.add(Screen.Detail(result.instance.id))
                            }
                            else -> Unit
                        }
                    }
                },
                onDeleteTemplate = { id ->
                    scope.launch { container.timerRepository.deleteTemplate(id) }
                },
                onBack = { pop() },
            )

            is Screen.Editor -> {
                val template: TimerTemplate? = current.templateId?.let { id ->
                    templates.firstOrNull { it.id == id }
                }
                EditorScreen(
                    templateId = current.templateId,
                    template = template,
                    settings = settings,
                    startTimer = { draft: TimerDraft ->
                        container.timerUseCases.createAndStart(
                            name = draft.name,
                            tags = emptyList(),
                            totalDurationMs = draft.totalDurationMs,
                            alerts = draft.alerts,
                            ringMode = draft.ringMode,
                            ringDurationMs = draft.ringDurationMs,
                            templateId = current.templateId,
                        )
                    },
                    saveTemplate = { draft: TimerDraft, templateId: String? ->
                        container.timerUseCases.saveTemplate(
                            templateId = templateId,
                            name = draft.name,
                            tags = emptyList(),
                            totalDurationMs = draft.totalDurationMs,
                            alerts = draft.alerts,
                            ringMode = draft.ringMode,
                            ringDurationMs = draft.ringDurationMs,
                        )
                    },
                    onDeleteTemplate = { id ->
                        scope.launch {
                            container.timerRepository.deleteTemplate(id)
                            pop()
                        }
                    },
                    onStarted = { instanceId: String ->
                        stack.clear()
                        stack.add(Screen.Home)
                        stack.add(Screen.Detail(instanceId))
                    },
                    onSaved = { pop() },
                    onBack = { pop() },
                )
            }

            is Screen.Detail -> {
                val instance: TimerInstance? = instances.firstOrNull { it.id == current.instanceId }
                TimerDetailScreen(
                    instance = instance,
                    now = now,
                    onBack = { pop() },
                    onPause = { target -> scope.launch { container.timerUseCases.pause(target) } },
                    onResume = { target -> scope.launch { container.timerUseCases.resume(target) } },
                    onStop = { target -> scope.launch { container.timerUseCases.stop(target) } },
                )
            }

            Screen.Settings -> SettingsScreen(
                settings = settings,
                onThemeChange = { mode ->
                    scope.launch { container.settingsRepository.update { it.copy(themeMode = mode) } }
                },
                onDefaultRingChange = { ring ->
                    scope.launch { container.settingsRepository.update { it.copy(defaultRingMode = ring) } }
                },
                onDefaultRingDurationChange = { ms ->
                    scope.launch { container.settingsRepository.update { it.copy(defaultRingDurationMs = ms) } }
                },
                onClearData = {
                    scope.launch { container.timerRepository.clearAll() }
                },
                onAbout = { push(Screen.About) },
                onBack = { pop() },
            )

            Screen.About -> AboutScreen(
                versionName = "1.0.0",
                onOpenDesign = { container.openUrl("https://github.com/compose-miuix-ui/miuix") },
                onBack = { pop() },
            )
        }

        overlay?.let { event ->
            val title = when (event) {
                is OverlayEvent.Finished -> stringResource(Res.string.alert_finished_title)
                is OverlayEvent.Reminder -> stringResource(Res.string.alert_reminder_title)
            }
            val message = when (event) {
                is OverlayEvent.Finished -> event.name
                is OverlayEvent.Reminder -> {
                    val basis = stringResource(
                        if (event.alert.triggerType == com.timer.start.domain.model.AlertTriggerType.REMAINING) {
                            Res.string.editor_basis_remaining
                        } else {
                            Res.string.editor_basis_elapsed
                        },
                    )
                    if (event.name.isBlank()) basis else event.name + " · " + basis
                }
            }
            WindowDialog(
                show = true,
                title = title,
                summary = message.ifBlank { null },
                onDismissRequest = { },
            ) {
                TextButton(
                    text = stringResource(Res.string.alert_stop),
                    onClick = {
                        container.alertFeedback.stop()
                        overlay = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        }
    }
}
