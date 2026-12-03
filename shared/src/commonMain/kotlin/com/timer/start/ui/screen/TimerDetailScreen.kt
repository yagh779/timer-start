package com.timer.start.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.timer.start.domain.model.AlertTriggerType
import com.timer.start.domain.model.TimerInstance
import com.timer.start.domain.model.TimerStatus
import com.timer.start.resources.*
import com.timer.start.ui.CardSegmentContainer
import com.timer.start.ui.DetailScaffold
import com.timer.start.ui.EmptyHint
import com.timer.start.ui.KeyValueRow
import com.timer.start.ui.LocalAppDimens
import com.timer.start.ui.ProgressBar
import com.timer.start.ui.SectionLabel
import com.timer.start.ui.StatusDot
import com.timer.start.ui.timerStatusColor
import com.timer.start.ui.formatClockDuration
import com.timer.start.ui.formatClockTime
import com.timer.start.ui.formatFullDateTime
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun TimerDetailScreen(
    instance: TimerInstance?,
    now: Long,
    onBack: () -> Unit,
    onPause: (TimerInstance) -> Unit,
    onResume: (TimerInstance) -> Unit,
    onStop: (TimerInstance) -> Unit,
) {
    val d = LocalAppDimens.current
    DetailScaffold(
        title = instance?.name ?: stringResource(Res.string.timer_title),
        onBack = onBack,
    ) { innerPadding ->
        if (instance == null) {
            EmptyHint(text = stringResource(Res.string.common_none))
            return@DetailScaffold
        }
        val remaining = instance.remainingMs(now)
        val elapsed = instance.elapsedMs(now)
        val fraction = if (instance.totalDurationMs > 0) {
            (elapsed.toFloat() / instance.totalDurationMs).coerceIn(0f, 1f)
        } else {
            0f
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = d.pagePadding,
                end = d.pagePadding,
                top = innerPadding.calculateTopPadding() + d.itemGap,
                bottom = innerPadding.calculateBottomPadding() + d.sectionTop,
            ),
            verticalArrangement = Arrangement.spacedBy(d.itemGap),
        ) {
            item(key = "clock") {
                CardSegmentContainer(isFirst = true, isLast = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = d.blockPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusDot(color = timerStatusColor(instance.status))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = statusText(instance.status),
                                style = MiuixTheme.textStyles.footnote1,
                                color = timerStatusColor(instance.status),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = formatClockDuration(remaining),
                            style = MiuixTheme.textStyles.title1,
                            color = MiuixTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(16.dp))
                        ProgressBar(fraction = fraction)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(Res.string.timer_progress, (fraction * 100).toInt()) + "%",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }

            item(key = "meta") {
                CardSegmentContainer(isFirst = true, isLast = true) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = d.itemGap)) {
                        KeyValueRow(stringResource(Res.string.timer_total_duration), formatClockDuration(instance.totalDurationMs))
                        KeyValueRow(stringResource(Res.string.timer_started_at), formatFullDateTime(instance.startedAtEpochMs))
                        instance.finishedAtEpochMs?.let {
                            KeyValueRow(stringResource(Res.string.timer_ended_at), formatFullDateTime(it))
                        }
                    }
                }
            }

            item(key = "alerts-header") { SectionLabel(stringResource(Res.string.timer_alerts_title)) }
            if (instance.alerts.isEmpty()) {
                item(key = "alerts-empty") { EmptyHint(text = stringResource(Res.string.timer_no_alerts)) }
            } else {
                item(key = "alerts") {
                    CardSegmentContainer(isFirst = true, isLast = true) {
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = d.itemGap)) {
                            instance.alerts.sortedBy { instance.alertStartOffsetMs(it) }.forEach { alert ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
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
                                        alert.label?.let {
                                            Text(
                                                text = it,
                                                style = MiuixTheme.textStyles.footnote1,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatClockTime(instance.alertTriggerAtEpochMs(alert)),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = if (alert.id in instance.firedAlertIds) {
                                            MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        } else {
                                            MiuixTheme.colorScheme.primary
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (instance.isActive) {
                item(key = "actions") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (instance.status == TimerStatus.RUNNING) {
                            TextButton(
                                text = stringResource(Res.string.action_pause),
                                onClick = { onPause(instance) },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Button(
                                onClick = { onResume(instance) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColorsPrimary(),
                            ) {
                                Text(stringResource(Res.string.action_resume))
                            }
                        }
                        TextButton(
                            text = stringResource(Res.string.action_stop),
                            onClick = { onStop(instance) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun statusText(status: TimerStatus): String = stringResource(
    when (status) {
        TimerStatus.RUNNING -> Res.string.timer_status_running
        TimerStatus.PAUSED -> Res.string.timer_status_paused
        TimerStatus.FINISHED -> Res.string.timer_status_finished
        TimerStatus.CANCELLED -> Res.string.timer_status_cancelled
    },
)
