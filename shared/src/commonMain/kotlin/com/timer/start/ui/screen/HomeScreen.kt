package com.timer.start.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.timer.start.domain.model.TimerInstance
import com.timer.start.domain.model.TimerStatus
import com.timer.start.domain.model.TimerTemplate
import com.timer.start.resources.*
import com.timer.start.ui.CardSegmentContainer
import com.timer.start.ui.DeleteConfirmDialog
import com.timer.start.ui.EmptyHint
import com.timer.start.ui.LocalAppDimens
import com.timer.start.ui.MarqueeText
import com.timer.start.ui.ProgressBar
import com.timer.start.ui.RootScaffold
import com.timer.start.ui.SectionLabel
import com.timer.start.ui.StatusDot
import com.timer.start.ui.timerStatusColor
import com.timer.start.ui.formatClockDuration
import com.timer.start.ui.formatClockTime
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun HomeScreen(
    instances: List<TimerInstance>,
    templates: List<TimerTemplate>,
    now: Long,
    onOpenTimer: (String) -> Unit,
    onNewTimer: () -> Unit,
    onTemplates: () -> Unit,
    onSettings: () -> Unit,
    notificationsAllowed: Boolean,
    onOpenNotificationSettings: () -> Unit,
    onDeleteFinished: (String) -> Unit,
) {
    val active = instances.filter { it.isActive }.sortedBy { it.startedAtEpochMs }
    val finished = instances.filter { !it.isActive }.sortedByDescending { it.finishedAtEpochMs ?: 0L }
    val d = LocalAppDimens.current

    RootScaffold(
        title = stringResource(Res.string.app_name),
        actions = {
            top.yukonga.miuix.kmp.basic.IconButton(onClick = onSettings) {
                top.yukonga.miuix.kmp.basic.Icon(
                    imageVector = MiuixIcons.Settings,
                    contentDescription = stringResource(Res.string.settings_title),
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = d.pagePadding,
                end = d.pagePadding,
                top = innerPadding.calculateTopPadding() + d.itemGap,
                bottom = innerPadding.calculateBottomPadding() + d.sectionTop,
            ),
            verticalArrangement = Arrangement.spacedBy(d.itemGap),
        ) {
            if (!notificationsAllowed) {
                item(key = "notification-banner") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(d.cardPadding),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.notification_disabled_title),
                                style = MiuixTheme.textStyles.body1,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(Res.string.notification_disabled_message),
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                            TextButton(
                                text = stringResource(Res.string.notification_open_settings),
                                onClick = onOpenNotificationSettings,
                            )
                        }
                    }
                }
            }

            item(key = "header-running") { SectionLabel(stringResource(Res.string.home_running)) }

            if (active.isEmpty()) {
                item(key = "empty-running") {
                    EmptyHint(
                        text = stringResource(Res.string.home_empty_running),
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            } else {
                items(active, key = { it.id }) { instance ->
                    ActiveTimerCard(instance = instance, now = now, onClick = { onOpenTimer(instance.id) })
                }
            }

            item(key = "new-timer") {
                Button(
                    onClick = onNewTimer,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(stringResource(Res.string.home_new_timer))
                }
            }

            item(key = "templates-entry") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    ArrowPreference(
                        title = stringResource(Res.string.tab_templates),
                        summary = if (templates.isEmpty()) {
                            stringResource(Res.string.home_no_templates)
                        } else {
                            stringResource(Res.string.home_template_count, templates.size)
                        },
                        onClick = onTemplates,
                    )
                }
            }

            if (finished.isNotEmpty()) {
                item(key = "header-finished") { SectionLabel(stringResource(Res.string.home_recent_finished)) }
                items(finished.take(5), key = { "f-${it.id}" }) { instance ->
                    FinishedTimerRow(
                        instance = instance,
                        onClick = { onOpenTimer(instance.id) },
                        onDelete = { onDeleteFinished(instance.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveTimerCard(instance: TimerInstance, now: Long, onClick: () -> Unit) {
    val d = LocalAppDimens.current
    val remaining = instance.remainingMs(now)
    val elapsed = instance.elapsedMs(now)
    val fraction = if (instance.totalDurationMs > 0) {
        (elapsed.toFloat() / instance.totalDurationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
    val paused = instance.status == TimerStatus.PAUSED

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.tertiaryContainer),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(d.cardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MarqueeText(
                    text = instance.name,
                    style = MiuixTheme.textStyles.title3,
                    color = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusDot(color = timerStatusColor(instance.status))
                    Spacer(Modifier.padding(horizontal = 3.dp))
                    Text(
                        text = stringResource(
                            if (paused) Res.string.timer_status_paused else Res.string.timer_status_running,
                        ),
                        style = MiuixTheme.textStyles.footnote1,
                        color = timerStatusColor(instance.status),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = formatClockDuration(remaining),
                style = MiuixTheme.textStyles.title1,
                color = MiuixTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(12.dp))
            ProgressBar(fraction = fraction)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(
                        Res.string.home_end_at,
                        formatClockTime(instance.endAtEpochMs()),
                    ),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun FinishedTimerRow(instance: TimerInstance, onClick: () -> Unit, onDelete: () -> Unit) {
    val d = LocalAppDimens.current
    var confirmDelete by remember { mutableStateOf(false) }
    val hasName = instance.name.isNotBlank()
    CardSegmentContainer(
        isFirst = true,
        isLast = true,
        onClick = onClick,
        onLongClick = { confirmDelete = true },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = d.itemGap),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasName) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    MarqueeText(
                        text = instance.name,
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    instance.finishedAtEpochMs?.let {
                        Text(
                            text = formatClockTime(it),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            } else {
                instance.finishedAtEpochMs?.let {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = formatClockTime(it),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
            Text(
                text = stringResource(
                    when (instance.status) {
                        TimerStatus.FINISHED -> Res.string.timer_status_finished
                        TimerStatus.CANCELLED -> Res.string.timer_status_cancelled
                        else -> Res.string.common_none
                    },
                ),
                style = MiuixTheme.textStyles.footnote1,
                color = timerStatusColor(instance.status),
            )
            Spacer(Modifier.width(8.dp))
            TextButton(
                text = stringResource(Res.string.action_delete),
                onClick = { confirmDelete = true },
                colors = ButtonDefaults.textButtonColors(),
            )
        }
    }
    DeleteConfirmDialog(
        show = confirmDelete,
        onDismiss = { confirmDelete = false },
        onConfirm = {
            confirmDelete = false
            onDelete()
        },
    )
}
