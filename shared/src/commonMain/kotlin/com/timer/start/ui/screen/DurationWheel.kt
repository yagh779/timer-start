package com.timer.start.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.timer.start.resources.Res
import com.timer.start.resources.editor_hour
import com.timer.start.resources.editor_minute
import com.timer.start.resources.editor_second
import kotlin.math.abs
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val WheelItemHeight = 40.dp
private val WheelVisibleRows = 5

/**
 * Three-column duration wheel. Each column fades its entries in toward the selection band
 * and out toward the top and bottom edges.
 */
@Composable
fun DurationWheelPicker(
    hours: Int,
    minutes: Int,
    seconds: Int,
    onHoursChange: (Int) -> Unit,
    onMinutesChange: (Int) -> Unit,
    onSecondsChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hoursList = (0..23).toList()
    val minuteList = (0..59).toList()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        WheelColumn(
            label = stringResource(Res.string.editor_hour),
            items = hoursList,
            selected = hours,
            onSelected = onHoursChange,
            modifier = Modifier.weight(1f),
        )
        WheelColumn(
            label = stringResource(Res.string.editor_minute),
            items = minuteList,
            selected = minutes,
            onSelected = onMinutesChange,
            modifier = Modifier.weight(1f),
        )
        WheelColumn(
            label = stringResource(Res.string.editor_second),
            items = minuteList,
            selected = seconds,
            onSelected = onSecondsChange,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun WheelColumn(
    label: String,
    items: List<Int>,
    selected: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(
        initialPage = selected.coerceIn(0, items.lastIndex),
        pageCount = { items.size },
    )
    LaunchedEffect(selected) {
        val target = selected.coerceIn(0, items.lastIndex)
        if (!pagerState.isScrollInProgress && pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            onSelected(items[page.coerceIn(0, items.lastIndex)])
        }
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(WheelItemHeight * WheelVisibleRows),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WheelItemHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.10f)),
            )
            VerticalPager(
                state = pagerState,
                pageSize = PageSize.Fixed(WheelItemHeight),
                contentPadding = PaddingValues(vertical = WheelItemHeight * ((WheelVisibleRows - 1) / 2)),
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val offset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                val distance = abs(offset)
                val alpha = (1f - distance * 0.30f).coerceIn(0.20f, 1f)
                val scale = (1f - distance * 0.12f).coerceIn(0.80f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(WheelItemHeight)
                        .graphicsLayer {
                            this.alpha = alpha
                            scaleX = scale
                            scaleY = scale
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = items[page].toString(),
                        style = MiuixTheme.textStyles.title3,
                        color = if (page == pagerState.currentPage) {
                            MiuixTheme.colorScheme.primary
                        } else {
                            MiuixTheme.colorScheme.onSurface
                        },
                    )
                }
            }
        }
    }
}
