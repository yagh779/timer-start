package com.timer.start.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.timer.start.domain.model.AlertPoint
import com.timer.start.domain.model.AlertTriggerType
import com.timer.start.domain.model.RingMode
import com.timer.start.domain.model.TimerSettings
import com.timer.start.domain.model.TimerTemplate
import com.timer.start.domain.usecase.ConfigError
import com.timer.start.domain.usecase.StartResult
import com.timer.start.resources.*
import com.timer.start.ui.CardSegmentContainer
import com.timer.start.ui.DetailScaffold
import com.timer.start.ui.LocalAppDimens
import com.timer.start.ui.PreferenceCard
import com.timer.start.ui.SectionLabel
import com.timer.start.ui.formatClockDuration
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

data class TimerDraft(
    val name: String,
    val totalDurationMs: Long,
    val alerts: List<AlertPoint>,
    val ringMode: RingMode,
    val ringDurationMs: Long,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    templateId: String?,
    template: TimerTemplate?,
    settings: TimerSettings,
    startTimer: suspend (TimerDraft) -> StartResult,
    saveTemplate: suspend (TimerDraft, String?) -> List<ConfigError>,
    onDeleteTemplate: (String) -> Unit,
    onStarted: (String) -> Unit,
    onSaved: () -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val d = LocalAppDimens.current

    var name by remember(templateId) { mutableStateOf(template?.name ?: "") }
    var hoursText by remember(templateId) { mutableStateOf(durationPart(template?.totalDurationMs ?: 0L).first) }
    var minutesText by remember(templateId) { mutableStateOf(durationPart(template?.totalDurationMs ?: 0L).second) }
    var secondsText by remember(templateId) { mutableStateOf(durationPart(template?.totalDurationMs ?: 0L).third) }
    val alerts = remember(templateId) {
        mutableStateListOf<AlertPoint>().apply { addAll(template?.alerts ?: emptyList()) }
    }
    var ringMode by remember(templateId) { mutableStateOf(template?.ringMode ?: settings.defaultRingMode) }
    var ringDurationText by remember(templateId) {
        mutableStateOf(((template?.ringDurationMs ?: settings.defaultRingDurationMs) / 1000L).toString())
    }

    var showAlertDialog by remember { mutableStateOf(false) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var errorList by remember { mutableStateOf<List<ConfigError>>(emptyList()) }
    var errorIsLimit by remember { mutableStateOf(false) }

    fun totalMs(): Long {
        val h = hoursText.toLongOrNull() ?: 0L
        val m = minutesText.toLongOrNull() ?: 0L
        val s = secondsText.toLongOrNull() ?: 0L
        return ((h * 3600L) + (m * 60L) + s) * 1000L
    }

    fun draft(): TimerDraft = TimerDraft(
        name = name.trim(),
        totalDurationMs = totalMs(),
        alerts = alerts.toList(),
        ringMode = ringMode,
        ringDurationMs = (ringDurationText.toLongOrNull() ?: 0L) * 1000L,
    )

    DetailScaffold(
        title = stringResource(
            if (templateId == null) Res.string.editor_title_new else Res.string.editor_title_edit,
        ),
        onBack = onBack,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = d.pagePadding,
                end = d.pagePadding,
                top = innerPadding.calculateTopPadding() + d.itemGap * 1.4f,
                bottom = innerPadding.calculateBottomPadding() + d.sectionTop,
            ),
            verticalArrangement = Arrangement.spacedBy(d.itemGap * 1.5f),
        ) {
            item(key = "name") {
                PreferenceCard {
                    TextField(
                        value = name,
                        onValueChange = { if (it.length <= 30) name = it },
                        label = stringResource(Res.string.editor_name_label),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    )
                }
            }

            item(key = "duration") {
                SectionLabel(stringResource(Res.string.editor_duration_label))
                PreferenceCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = d.itemGap),
                        verticalArrangement = Arrangement.spacedBy(d.itemGap),
                    ) {
                        Text(
                            text = formatClockDuration(totalMs()),
                            style = MiuixTheme.textStyles.title2,
                            color = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                        DurationWheelPicker(
                            hours = hoursText.toIntOrNull() ?: 0,
                            minutes = minutesText.toIntOrNull() ?: 0,
                            seconds = secondsText.toIntOrNull() ?: 0,
                            onHoursChange = { hoursText = it.toString() },
                            onMinutesChange = { minutesText = it.toString() },
                            onSecondsChange = { secondsText = it.toString() },
                        )
                    }
                }
            }

            item(key = "alerts") {
                SectionLabel(stringResource(Res.string.editor_alerts_label))
                PreferenceCard {
                    if (alerts.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.editor_no_alerts),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    } else {
                        alerts.forEachIndexed { index, alert ->
                            AlertRow(
                                alert = alert,
                                onRemove = { alerts.removeAt(index) },
                            )
                        }
                    }
                    TextButton(
                        text = stringResource(Res.string.editor_add_alert),
                        onClick = { showAlertDialog = true },
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }

            item(key = "ring-mode") {
                SectionLabel(stringResource(Res.string.editor_ring_mode_label))
                PreferenceCard {
                    SwitchPreference(
                        title = stringResource(Res.string.editor_ring_notification),
                        checked = ringMode.notification,
                        onCheckedChange = { ringMode = ringMode.copy(notification = it) },
                    )
                    SwitchPreference(
                        title = stringResource(Res.string.editor_ring_sound),
                        checked = ringMode.sound,
                        onCheckedChange = { ringMode = ringMode.copy(sound = it) },
                    )
                    SwitchPreference(
                        title = stringResource(Res.string.editor_ring_vibration),
                        checked = ringMode.vibration,
                        onCheckedChange = { ringMode = ringMode.copy(vibration = it) },
                    )
                }
            }

            item(key = "ring-duration") {
                PreferenceCard {
                    TextField(
                        value = ringDurationText,
                        onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 2) ringDurationText = it },
                        label = stringResource(Res.string.editor_ring_duration_label),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    )
                }
            }

            item(key = "actions") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(d.itemGap),
                ) {
                    Spacer(Modifier.height(d.itemGap))
                    Button(
                        onClick = {
                            scope.launch {
                                when (val result = startTimer(draft())) {
                                    is StartResult.Success -> onStarted(result.instance.id)
                                    is StartResult.Invalid -> {
                                        errorList = result.errors
                                        errorIsLimit = false
                                        showErrorDialog = true
                                    }
                                    StartResult.LimitReached -> {
                                        errorList = emptyList()
                                        errorIsLimit = true
                                        showErrorDialog = true
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(Res.string.editor_start_now))
                    }
                    TextButton(
                        text = stringResource(Res.string.action_save_template),
                        onClick = {
                            scope.launch {
                                val errors = saveTemplate(draft(), templateId)
                                if (errors.isEmpty()) {
                                    onSaved()
                                } else {
                                    errorList = errors
                                    errorIsLimit = false
                                    showErrorDialog = true
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (templateId != null) {
                        TextButton(
                            text = stringResource(Res.string.action_delete),
                            onClick = { onDeleteTemplate(templateId) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    if (showAlertDialog) {
        AddAlertDialog(
            remainingMs = totalMs(),
            existing = alerts.toList(),
            defaultRingSeconds = (settings.defaultRingDurationMs / 1000L).toInt().coerceAtLeast(1),
            onDismiss = { showAlertDialog = false },
            onAdd = { alert ->
                alerts.add(alert)
                showAlertDialog = false
            },
        )
    }

    if (showErrorDialog) {
        WindowDialog(
            show = true,
            title = stringResource(Res.string.app_name),
            onDismissRequest = { showErrorDialog = false },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (errorIsLimit) {
                    Text(
                        text = stringResource(Res.string.error_parallel_limit),
                        color = MiuixTheme.colorScheme.error,
                    )
                }
                errorList.forEach { error ->
                    Text(text = errorText(error), color = MiuixTheme.colorScheme.error)
                }
                TextButton(
                    text = stringResource(Res.string.action_confirm),
                    onClick = { showErrorDialog = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    TextField(
        value = value,
        onValueChange = { newValue ->
            if (newValue.all { it.isDigit() } && newValue.length <= 2) onValueChange(newValue)
        },
        label = label,
        modifier = modifier,
    )
}

@Composable
private fun AlertRow(alert: AlertPoint, onRemove: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    if (alert.triggerType == AlertTriggerType.REMAINING) {
                        Res.string.editor_basis_remaining
                    } else {
                        Res.string.editor_basis_elapsed
                    },
                ) + " " + formatClockDuration(alert.offsetMs),
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(Res.string.editor_alert_ring) + " " + (alert.ringDurationMs / 1000L) + "s",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        TextButton(text = stringResource(Res.string.action_delete), onClick = onRemove)
    }
}

@Composable
private fun AddAlertDialog(
    remainingMs: Long,
    existing: List<AlertPoint>,
    defaultRingSeconds: Int,
    onDismiss: () -> Unit,
    onAdd: (AlertPoint) -> Unit,
) {
    var basis by remember { mutableStateOf(AlertTriggerType.REMAINING) }
    var minutesText by remember { mutableStateOf("") }
    var secondsText by remember { mutableStateOf("") }
    var ringText by remember { mutableStateOf(defaultRingSeconds.toString()) }
    var labelText by remember { mutableStateOf("") }

    WindowDialog(
        show = true,
        title = stringResource(Res.string.editor_add_alert),
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    text = stringResource(Res.string.editor_basis_remaining),
                    onClick = { basis = AlertTriggerType.REMAINING },
                    colors = if (basis == AlertTriggerType.REMAINING) {
                        ButtonDefaults.textButtonColorsPrimary()
                    } else {
                        ButtonDefaults.textButtonColors()
                    },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = stringResource(Res.string.editor_basis_elapsed),
                    onClick = { basis = AlertTriggerType.ELAPSED },
                    colors = if (basis == AlertTriggerType.ELAPSED) {
                        ButtonDefaults.textButtonColorsPrimary()
                    } else {
                        ButtonDefaults.textButtonColors()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(minutesText, { minutesText = it }, stringResource(Res.string.editor_minute), Modifier.weight(1f))
                NumberField(secondsText, { secondsText = it }, stringResource(Res.string.editor_second), Modifier.weight(1f))
            }
            TextField(
                value = ringText,
                onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 2) ringText = it },
                label = stringResource(Res.string.editor_alert_ring),
                modifier = Modifier.fillMaxWidth(),
            )
            val previewOffsetMs = ((minutesText.toLongOrNull() ?: 0L) * 60L + (secondsText.toLongOrNull() ?: 0L)) * 1000L
            val previewRingMs = (ringText.toLongOrNull() ?: 0L) * 1000L
            val remainingAtAlertMs = when (basis) {
                AlertTriggerType.REMAINING -> previewOffsetMs
                AlertTriggerType.ELAPSED -> remainingMs - previewOffsetMs
            }
            if (previewRingMs > 0L && remainingAtAlertMs > 0L && previewRingMs > remainingAtAlertMs) {
                Text(
                    text = stringResource(Res.string.error_alert_ring_exceeds),
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            TextField(
                value = labelText,
                onValueChange = { if (it.length <= 20) labelText = it },
                label = stringResource(Res.string.editor_alert_label),
                modifier = Modifier.fillMaxWidth(),
            )
            val offsetMs = ((minutesText.toLongOrNull() ?: 0L) * 60L + (secondsText.toLongOrNull() ?: 0L)) * 1000L
            val ringMs = (ringText.toLongOrNull() ?: 0L) * 1000L
            val ringLimitMs = when (basis) {
                AlertTriggerType.REMAINING -> offsetMs
                AlertTriggerType.ELAPSED -> remainingMs - offsetMs
            }
            val valid = offsetMs > 0L && offsetMs < remainingMs && ringMs in 1000L..60000L && ringMs <= ringLimitMs
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    text = stringResource(Res.string.action_cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                TextButton(
                    text = stringResource(Res.string.action_add),
                    enabled = valid,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    onClick = {
                        onAdd(
                            AlertPoint(
                                id = com.timer.start.platform.randomId(),
                                triggerType = basis,
                                offsetMs = offsetMs,
                                ringDurationMs = ringMs,
                                label = labelText.trim().ifEmpty { null },
                            ),
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun durationPart(totalMs: Long): Triple<String, String, String> {
    val totalSeconds = totalMs / 1000L
    return Triple(
        (totalSeconds / 3600L).toString(),
        ((totalSeconds % 3600L) / 60L).toString(),
        (totalSeconds % 60L).toString(),
    )
}

@Composable
private fun errorText(error: ConfigError): String = stringResource(
    when (error) {
        is ConfigError.DurationOutOfRange -> Res.string.error_duration_out_of_range
        is ConfigError.TooManyAlerts -> Res.string.error_too_many_alerts
        is ConfigError.AlertOutOfRange -> Res.string.error_alert_out_of_range
        is ConfigError.AlertOverlap -> Res.string.error_alert_overlap
        is ConfigError.AlertRingTooLong -> Res.string.error_alert_ring_exceeds
        is ConfigError.RingModeRequired -> Res.string.error_ring_mode_required
        is ConfigError.NameTooLong -> Res.string.error_name_too_long
        is ConfigError.TemplateNameExists -> Res.string.error_template_name_exists
        is ConfigError.TagTooLong -> Res.string.error_tag_too_long
        is ConfigError.TooManyTags -> Res.string.error_too_many_tags
    },
)
