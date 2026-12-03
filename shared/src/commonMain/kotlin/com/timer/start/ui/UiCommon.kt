package com.timer.start.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.timer.start.platform.nowMillis
import kotlinx.coroutines.delay
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

// ---------------------------------------------------------------- responsive spacing

/**
 * Spacing tokens derived from the available window width so the layout scales with the
 * device instead of relying on fixed values. All values are in density-independent pixels.
 */
data class AppDimens(
    val pagePadding: Dp,
    val itemGap: Dp,
    val cardPadding: Dp,
    val sectionTop: Dp,
    val sectionBottom: Dp,
    val progressHeight: Dp,
    val blockPadding: Dp,
    val emptyVertical: Dp,
)

private fun appDimens(scale: Float): AppDimens = AppDimens(
    pagePadding = (16f * scale).dp,
    itemGap = (14f * scale).dp,
    cardPadding = (16f * scale).dp,
    sectionTop = (22f * scale).dp,
    sectionBottom = (10f * scale).dp,
    progressHeight = (8f * scale).dp,
    blockPadding = (22f * scale).dp,
    emptyVertical = (36f * scale).dp,
)

val LocalAppDimens = staticCompositionLocalOf { appDimens(1f) }

@Composable
fun ProvideAppDimens(content: @Composable () -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val scale = (maxWidth.value / 412f).coerceIn(0.9f, 1.3f)
        val dimens = remember(scale) { appDimens(scale) }
        CompositionLocalProvider(LocalAppDimens provides dimens) { content() }
    }
}

// ---------------------------------------------------------------- formatting

fun pad2(value: Long): String = value.toString().padStart(2, '0')

fun formatClockDuration(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) + 500L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) "${hours}:${pad2(minutes)}:${pad2(seconds)}" else "${pad2(minutes)}:${pad2(seconds)}"
}

fun formatOffset(ms: Long): String = formatClockDuration(ms)

fun formatClockTime(epochMs: Long): String {
    val dateTime = Instant.fromEpochMilliseconds(epochMs)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    return "${pad2(dateTime.hour.toLong())}:${pad2(dateTime.minute.toLong())}:${pad2(dateTime.second.toLong())}"
}
/** Full local date and time with seconds, e.g. 2026/12/02 21:43:05. */
fun formatFullDateTime(epochMs: Long): String {
    val dateTime = Instant.fromEpochMilliseconds(epochMs)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    val month = pad2(dateTime.monthNumber.toLong())
    val day = pad2(dateTime.dayOfMonth.toLong())
    val hour = pad2(dateTime.hour.toLong())
    val minute = pad2(dateTime.minute.toLong())
    val second = pad2(dateTime.second.toLong())
    return "${dateTime.year}/$month/$day $hour:$minute:$second"
}

// ---------------------------------------------------------------- time ticker

@Composable
fun rememberCurrentTime(intervalMs: Long = 1000L): Long {
    var now by remember { mutableLongStateOf(nowMillis()) }
    LaunchedEffect(intervalMs) {
        while (true) {
            delay(intervalMs)
            now = nowMillis()
        }
    }
    return now
}

// ---------------------------------------------------------------- surfaces

@Composable
fun PreferenceCard(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val padding = horizontalPadding ?: LocalAppDimens.current.cardPadding
    top.yukonga.miuix.kmp.basic.Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = padding), content = content)
    }
}

/** One slice of a visual card split into independent lazy items. */
@Composable
fun CardSegmentContainer(
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val padding = horizontalPadding ?: LocalAppDimens.current.cardPadding
    val colors = CardDefaults.defaultColors()
    val topCorner = if (isFirst) CardDefaults.CornerRadius else 0.dp
    val bottomCorner = if (isLast) CardDefaults.CornerRadius else 0.dp
    val surfaceModifier = if (topCorner == 0.dp && bottomCorner == 0.dp) {
        Modifier.background(colors.color)
    } else {
        Modifier.squircleSurface(colors.color, topCorner, topCorner, bottomCorner, bottomCorner)
    }
    val isClickable = onClick != null || onLongClick != null
    val interactionSource = remember { MutableInteractionSource() }
    val clickModifier = if (isClickable) {
        Modifier
            .clip(
                RoundedCornerShape(
                    topStart = topCorner,
                    topEnd = topCorner,
                    bottomEnd = bottomCorner,
                    bottomStart = bottomCorner,
                ),
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = { onClick?.invoke() },
                onLongClick = onLongClick,
            )
    } else {
        Modifier
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalContentColor provides colors.contentColor) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .then(clickModifier)
                .then(surfaceModifier),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = padding), content = content)
        }
    }
}

// ---------------------------------------------------------------- small pieces

@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier, height: Dp? = null) {
    val barHeight = height ?: LocalAppDimens.current.progressHeight
    val track = MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)
    val bar = Brush.horizontalGradient(
        listOf(MiuixTheme.colorScheme.primary, MiuixTheme.colorScheme.primaryVariant),
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .clip(RoundedCornerShape(barHeight / 2))
            .background(track),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .background(bar),
        )
    }
}

@Composable
fun TagChip(text: String, onRemove: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text = text, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.primary)
        if (onRemove != null) {
            Spacer(Modifier.width(4.dp))
            Text(
                text = "×",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val dimens = LocalAppDimens.current
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = modifier.padding(
            start = dimens.pagePadding,
            top = dimens.sectionTop,
            bottom = dimens.sectionBottom,
        ),
    )
}

/**
 * Single-line text that scrolls horizontally when its content is wider than the
 * available space. Used for names and other user-provided values so a long string can
 * never stretch or overflow its container.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MarqueeText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth().clipToBounds()) {
        Text(
            text = text,
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
        )
    }
}

@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = LocalAppDimens.current.emptyVertical),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun StatusDot(color: androidx.compose.ui.graphics.Color, size: Dp = 8.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size / 2))
            .background(color),
    )
}

@Composable
fun KeyValueRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Text(text = value, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurface)
    }
}
