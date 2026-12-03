package com.timer.start.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.timer.start.domain.model.RingMode
import com.timer.start.domain.model.ThemeMode
import com.timer.start.domain.model.TimerSettings
import com.timer.start.resources.*
import com.timer.start.ui.CardSegmentContainer
import com.timer.start.ui.DetailScaffold
import com.timer.start.ui.LocalAppDimens
import com.timer.start.ui.SectionLabel
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: TimerSettings,
    onThemeChange: (ThemeMode) -> Unit,
    onDefaultRingChange: (RingMode) -> Unit,
    onDefaultRingDurationChange: (Long) -> Unit,
    onClearData: () -> Unit,
    onAbout: () -> Unit,
    onBack: () -> Unit,
) {
    val d = LocalAppDimens.current
    var showClearDialog by remember { mutableStateOf(false) }
    var ringSecondsText by remember(settings.defaultRingDurationMs) {
        mutableStateOf((settings.defaultRingDurationMs / 1000L).toString())
    }

    DetailScaffold(
        title = stringResource(Res.string.settings_title),
        onBack = onBack,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = d.pagePadding,
                end = d.pagePadding,
                top = innerPadding.calculateTopPadding() + d.itemGap * 1.4f,
                bottom = innerPadding.calculateBottomPadding() + d.sectionTop,
            ),
            verticalArrangement = Arrangement.spacedBy(d.itemGap * 1.5f),
        ) {
            item(key = "theme-label") { SectionLabel(stringResource(Res.string.settings_theme)) }
            item(key = "theme") {
                CardSegmentContainer(isFirst = true, isLast = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = d.itemGap),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ThemeOption(
                                label = stringResource(Res.string.settings_theme_system),
                                selected = settings.themeMode == ThemeMode.SYSTEM,
                                onClick = { onThemeChange(ThemeMode.SYSTEM) },
                                modifier = Modifier.weight(1f),
                            )
                            ThemeOption(
                                label = stringResource(Res.string.settings_theme_light),
                                selected = settings.themeMode == ThemeMode.LIGHT,
                                onClick = { onThemeChange(ThemeMode.LIGHT) },
                                modifier = Modifier.weight(1f),
                            )
                            ThemeOption(
                                label = stringResource(Res.string.settings_theme_dark),
                                selected = settings.themeMode == ThemeMode.DARK,
                                onClick = { onThemeChange(ThemeMode.DARK) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            item(key = "ring-label") { SectionLabel(stringResource(Res.string.settings_default_ring)) }
            item(key = "ring") {
                CardSegmentContainer(isFirst = true, isLast = true) {
                    SwitchPreference(
                        title = stringResource(Res.string.editor_ring_notification),
                        checked = settings.defaultRingMode.notification,
                        onCheckedChange = {
                            onDefaultRingChange(settings.defaultRingMode.copy(notification = it))
                        },
                    )
                    SwitchPreference(
                        title = stringResource(Res.string.editor_ring_sound),
                        checked = settings.defaultRingMode.sound,
                        onCheckedChange = {
                            onDefaultRingChange(settings.defaultRingMode.copy(sound = it))
                        },
                    )
                    SwitchPreference(
                        title = stringResource(Res.string.editor_ring_vibration),
                        checked = settings.defaultRingMode.vibration,
                        onCheckedChange = {
                            onDefaultRingChange(settings.defaultRingMode.copy(vibration = it))
                        },
                    )
                }
            }

            item(key = "ring-duration-label") {
                SectionLabel(stringResource(Res.string.settings_default_ring_duration))
            }
            item(key = "ring-duration") {
                CardSegmentContainer(isFirst = true, isLast = true) {
                    TextField(
                        value = ringSecondsText,
                        onValueChange = { newValue ->
                            if (newValue.all { it.isDigit() } && newValue.length <= 2) {
                                ringSecondsText = newValue
                                val seconds = newValue.toLongOrNull()
                                if (seconds != null && seconds in 1L..60L) {
                                    onDefaultRingDurationChange(seconds * 1000L)
                                }
                            }
                        },
                        label = stringResource(Res.string.editor_second),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(bottom = d.itemGap),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        listOf(5L, 10L, 15L, 20L, 30L, 60L).forEach { seconds ->
                            TextButton(
                                text = "${seconds}s",
                                onClick = {
                                    ringSecondsText = seconds.toString()
                                    onDefaultRingDurationChange(seconds * 1000L)
                                },
                            )
                        }
                    }
                }
            }

            item(key = "about-label") { SectionLabel(stringResource(Res.string.settings_about)) }
            item(key = "about") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    ArrowPreference(
                        title = stringResource(Res.string.settings_about),
                        summary = stringResource(Res.string.about_version, "1.0.0"),
                        onClick = onAbout,
                    )
                }
            }

            item(key = "clear") {
                Spacer(Modifier.height(d.itemGap))
                TextButton(
                    text = stringResource(Res.string.settings_data_clear),
                    onClick = { showClearDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showClearDialog) {
        WindowDialog(
            show = true,
            title = stringResource(Res.string.settings_data_clear),
            onDismissRequest = { showClearDialog = false },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.settings_data_clear_confirm),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    TextButton(
                        text = stringResource(Res.string.action_cancel),
                        onClick = { showClearDialog = false },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    TextButton(
                        text = stringResource(Res.string.common_clear),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        onClick = {
                            showClearDialog = false
                            onClearData()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        text = label,
        onClick = onClick,
        colors = if (selected) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
        modifier = modifier,
        insideMargin = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
    )
}
