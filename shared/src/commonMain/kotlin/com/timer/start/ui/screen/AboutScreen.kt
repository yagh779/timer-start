package com.timer.start.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.timer.start.resources.*
import com.timer.start.ui.CardSegmentContainer
import com.timer.start.ui.DetailScaffold
import com.timer.start.ui.LocalAppDimens
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AboutScreen(
    versionName: String,
    onOpenDesign: () -> Unit,
    onBack: () -> Unit,
) {
    val d = LocalAppDimens.current
    DetailScaffold(
        title = stringResource(Res.string.about_title),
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
            item(key = "hero") {
                CardSegmentContainer(isFirst = true, isLast = true) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = d.blockPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(d.itemGap * 0.6f),
                    ) {
                        Text(
                            text = stringResource(Res.string.app_name),
                            style = MiuixTheme.textStyles.title1,
                            color = MiuixTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(Res.string.about_version, versionName),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Spacer(Modifier.height(d.itemGap * 0.4f))
                        Text(
                            text = stringResource(Res.string.about_description),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp,
                        )
                    }
                }
            }

            item(key = "privacy") {
                CardSegmentContainer(isFirst = true, isLast = true) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = d.blockPadding),
                        verticalArrangement = Arrangement.spacedBy(d.itemGap * 0.5f),
                    ) {
                        Text(
                            text = stringResource(Res.string.about_privacy_title),
                            style = MiuixTheme.textStyles.body1,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(Res.string.about_privacy),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            lineHeight = 22.sp,
                        )
                    }
                }
            }

            item(key = "design") {
                CardSegmentContainer(isFirst = true, isLast = true, onClick = onOpenDesign) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = d.blockPadding),
                        verticalArrangement = Arrangement.spacedBy(d.itemGap * 0.5f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(Res.string.about_design),
                                style = MiuixTheme.textStyles.body1,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "›",
                                style = MiuixTheme.textStyles.title3,
                                color = MiuixTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            text = stringResource(Res.string.about_design_value),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            lineHeight = 22.sp,
                        )
                        Text(
                            text = "github.com/compose-miuix-ui/miuix",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.primary,
                        )
                    }
                }
            }

            item(key = "licenses") {
                CardSegmentContainer(isFirst = true, isLast = true) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = d.blockPadding),
                        verticalArrangement = Arrangement.spacedBy(d.itemGap * 0.5f),
                    ) {
                        Text(
                            text = stringResource(Res.string.about_licenses),
                            style = MiuixTheme.textStyles.body1,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(Res.string.about_license_body),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            lineHeight = 22.sp,
                        )
                    }
                }
            }
        }
    }
}
