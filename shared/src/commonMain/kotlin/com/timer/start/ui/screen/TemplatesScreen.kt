package com.timer.start.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.timer.start.domain.model.TimerTemplate
import com.timer.start.resources.*
import com.timer.start.ui.CardSegmentContainer
import com.timer.start.ui.DeleteConfirmDialog
import com.timer.start.ui.DetailScaffold
import com.timer.start.ui.EmptyHint
import com.timer.start.ui.LocalAppDimens
import com.timer.start.ui.MarqueeText
import com.timer.start.ui.formatClockDuration
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun TemplatesScreen(
    templates: List<TimerTemplate>,
    onOpenTemplate: (String) -> Unit,
    onNewTemplate: () -> Unit,
    onStartTemplate: (TimerTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onBack: () -> Unit,
) {
    val d = LocalAppDimens.current
    DetailScaffold(
        title = stringResource(Res.string.templates_title),
        onBack = onBack,
    ) { innerPadding ->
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
            item(key = "new") {
                Button(
                    onClick = onNewTemplate,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(stringResource(Res.string.template_new))
                }
            }

            if (templates.isEmpty()) {
                item(key = "empty") {
                    EmptyHint(text = stringResource(Res.string.templates_empty))
                }
            } else {
                items(templates, key = { it.id }) { template ->
                    TemplateRow(
                        template = template,
                        onOpen = { onOpenTemplate(template.id) },
                        onStart = { onStartTemplate(template) },
                        onDelete = { onDeleteTemplate(template.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateRow(
    template: TimerTemplate,
    onOpen: () -> Unit,
    onStart: () -> Unit,
    onDelete: () -> Unit,
) {
    var confirmDelete by remember(template.id) { mutableStateOf(false) }

    CardSegmentContainer(
        isFirst = true,
        isLast = true,
        onClick = onOpen,
        onLongClick = { confirmDelete = true },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    MarqueeText(
                        text = template.name,
                        style = MiuixTheme.textStyles.title3,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = formatClockDuration(template.totalDurationMs),
                        style = MiuixTheme.textStyles.title3,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        text = stringResource(Res.string.template_use),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        onClick = onStart,
                    )
                    TextButton(
                        text = stringResource(Res.string.action_delete),
                        colors = ButtonDefaults.textButtonColors(),
                        onClick = { confirmDelete = true },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.templates_alert_count, template.alerts.size),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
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
