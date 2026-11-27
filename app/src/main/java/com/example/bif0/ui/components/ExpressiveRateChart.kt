package com.example.bif0.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.TrendingFlat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bif0.domain.model.PeriodBucket
import com.example.bif0.domain.model.RateSnapshot
import com.example.bif0.domain.model.Timeframe
import com.example.bif0.domain.model.TradeSide
import com.example.bif0.ui.theme.BifPulseThemeExtras
import com.example.bif0.ui.theme.ExpressiveShapes
import java.util.Locale
import kotlin.math.abs

@Composable
fun ExpressiveRateChart(
    snapshots: List<RateSnapshot>,
    periodBuckets: List<PeriodBucket>,
    selectedSide: TradeSide,
    selectedTimeframe: Timeframe,
    onSelectTimeframe: (Timeframe) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val nonEmptyBuckets = remember(periodBuckets) { periodBuckets.filter { it.averageRate != null } }

    val subtitle = when (selectedTimeframe) {
        Timeframe.DAY_1 -> "4-hour blocks · growth to current"
        Timeframe.WEEK_1 -> "7 days in week · growth to current"
        Timeframe.MONTH_1 -> "Last 4 weeks · growth to current"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveShapes.ChartCardShape,
        color = colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Morphing 1D / 1W / 1M Timeframe Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Period Growth",
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                TimeframeSegmentedPill(
                    selectedTimeframe = selectedTimeframe,
                    onSelectTimeframe = { tf ->
                        if (tf != selectedTimeframe) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTimeframe(tf)
                        }
                    }
                )
            }

            if (snapshots.isEmpty() || nonEmptyBuckets.isEmpty()) {
                EmptyChartState(onRefresh = onRefresh)
            } else {
                GrowthToCurrentSummaryBanner(buckets = periodBuckets)
                InteractivePeriodGrowthChart(
                    buckets = periodBuckets,
                    selectedSide = selectedSide
                )
            }
        }
    }
}

@Composable
private fun GrowthToCurrentSummaryBanner(buckets: List<PeriodBucket>) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = BifPulseThemeExtras.extendedColors
    val firstBucket = buckets.firstOrNull { it.averageRate != null } ?: return
    val currentBucket = buckets.lastOrNull { it.averageRate != null } ?: return
    val firstAvg = firstBucket.averageRate ?: return
    val currAvg = currentBucket.averageRate ?: return

    if (firstBucket === currentBucket) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Current (${currentBucket.shortLabel}): ${RateFormatters.formatBif(currAvg)} BIF",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                Text(
                    text = "Auto-syncs every 45s",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val diffBif = currAvg - firstAvg
    val diffPercent = if (firstAvg > 0.0) (diffBif / firstAvg) * 100.0 else 0.0
    val isUp = diffBif > 0.5
    val isDown = diffBif < -0.5

    val badgeBg = when {
        isUp -> extendedColors.positiveContainer
        isDown -> extendedColors.negativeContainer
        else -> colorScheme.secondaryContainer
    }
    val badgeFg = when {
        isUp -> extendedColors.onPositiveContainer
        isDown -> extendedColors.onNegativeContainer
        else -> colorScheme.onSecondaryContainer
    }
    val arrowIcon = when {
        isUp -> Icons.Rounded.ArrowUpward
        isDown -> Icons.Rounded.ArrowDownward
        else -> Icons.Rounded.TrendingFlat
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${firstBucket.shortLabel} (${RateFormatters.formatBif(firstAvg)}) → Now (${currentBucket.shortLabel})",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${RateFormatters.formatBif(currAvg)} BIF",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
            }

            Surface(
                shape = ExpressiveShapes.PillShape,
                color = badgeBg
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = arrowIcon,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${RateFormatters.formatSignedBif(diffBif)} (${RateFormatters.formatPercent(diffPercent)})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeframeSegmentedPill(
    selectedTimeframe: Timeframe,
    onSelectTimeframe: (Timeframe) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = ExpressiveShapes.PillShape,
        color = colorScheme.surfaceContainerHighest
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Timeframe.entries.forEach { timeframe ->
                val isSelected = timeframe == selectedTimeframe
                val corner by animateDpAsState(
                    targetValue = if (isSelected) 20.dp else 10.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "TimeframeCorner"
                )
                val bg by animateColorAsState(
                    targetValue = if (isSelected) colorScheme.primary else Color.Transparent,
                    label = "TimeframeBg"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                    label = "TimeframeFg"
                )

                Surface(
                    shape = RoundedCornerShape(corner),
                    color = bg,
                    modifier = Modifier
                        .clip(RoundedCornerShape(corner))
                        .clickable { onSelectTimeframe(timeframe) }
                ) {
                    Text(
                        text = timeframe.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = fg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InteractivePeriodGrowthChart(
    buckets: List<PeriodBucket>,
    selectedSide: TradeSide
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = BifPulseThemeExtras.extendedColors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val currentBucketIdx = remember(buckets) {
        buckets.indexOfLast { it.averageRate != null }.let { if (it >= 0) it else buckets.lastIndex.coerceAtLeast(0) }
    }
    var focusedIndex by remember(buckets, selectedSide) { mutableIntStateOf(currentBucketIdx) }
    val safeFocusedIdx = focusedIndex.coerceIn(0, (buckets.lastIndex).coerceAtLeast(0))

    val lineColor = if (selectedSide == TradeSide.BUY) colorScheme.primary else colorScheme.tertiary
    val positiveColor = extendedColors.positive
    val negativeColor = extendedColors.negative
    val emptyBarColor = colorScheme.surfaceContainerHighest
    val onSurfaceColor = colorScheme.onSurface

    val nonEmptyRates = remember(buckets) { buckets.mapNotNull { it.averageRate } }
    val rawMin = remember(nonEmptyRates) { nonEmptyRates.minOrNull() ?: 0.0 }
    val rawMax = remember(nonEmptyRates) { nonEmptyRates.maxOrNull() ?: 0.0 }
    val paddingRange = if (abs(rawMax - rawMin) < 1.0) 14.0 else (rawMax - rawMin) * 0.28
    val minRate = rawMin - paddingRange
    val maxRate = rawMax + paddingRange * 0.5
    val midRate = (minRate + maxRate) * 0.5
    val rateSpan = (maxRate - minRate).coerceAtLeast(1.0)

    val pulseTransition = rememberInfiniteTransition(label = "CurrentDotPulse")
    val pulseRadiusMultiplier by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "CurrentPulseScale"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Sticky Focused Period Inspector (never overlaps bars, never disappears on lift)
        FocusedBucketInspectorCard(
            bucket = buckets[safeFocusedIdx],
            isCurrent = safeFocusedIdx == currentBucketIdx,
            showResetToCurrent = safeFocusedIdx != currentBucketIdx,
            onResetToCurrent = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                focusedIndex = currentBucketIdx
            }
        )

        // Chart Area with Left Y-Axis Price Ticks + Bar/Curve Canvas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(214.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .width(46.dp)
                    .fillMaxHeight()
                    .padding(top = 22.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = RateFormatters.formatBif(maxRate),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = colorScheme.onSurfaceVariant
                )
                Text(
                    text = RateFormatters.formatBif(midRate),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = colorScheme.onSurfaceVariant
                )
                Text(
                    text = RateFormatters.formatBif(minRate),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val widthPx = with(density) { maxWidth.toPx() }
                val heightPx = with(density) { maxHeight.toPx() }
                val topPadPx = with(density) { 28.dp.toPx() }
                val bottomPadPx = with(density) { 10.dp.toPx() }
                val horizontalPadPx = with(density) { 4.dp.toPx() }
                val usableWidth = (widthPx - horizontalPadPx * 2f).coerceAtLeast(1f)
                val usableHeight = (heightPx - topPadPx - bottomPadPx).coerceAtLeast(1f)
                val baselineY = heightPx - bottomPadPx

                val slotWidth = usableWidth / buckets.size.coerceAtLeast(1).toFloat()
                val barWidthPx = (slotWidth * 0.56f).coerceIn(
                    with(density) { 18.dp.toPx() },
                    with(density) { 44.dp.toPx() }
                )

                val bucketCentersX = remember(buckets, widthPx) {
                    buckets.indices.map { idx ->
                        horizontalPadPx + slotWidth * (idx + 0.5f)
                    }
                }

                val curvePoints = remember(buckets, widthPx, heightPx) {
                    buckets.mapIndexedNotNull { idx, bucket ->
                        val avg = bucket.averageRate ?: return@mapIndexedNotNull null
                        val yRatio = ((avg - minRate) / rateSpan).toFloat().coerceIn(0.08f, 1f)
                        val topY = topPadPx + (1f - yRatio) * usableHeight
                        idx to Offset(bucketCentersX[idx], topY)
                    }
                }

                val labelTextPaint = remember(density) {
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textAlign = Paint.Align.CENTER
                        textSize = with(density) { 10.sp.toPx() }
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                }

                fun selectIndexFromX(touchX: Float) {
                    if (bucketCentersX.isEmpty()) return
                    val closestIdx = bucketCentersX.indices.minByOrNull { abs(bucketCentersX[it] - touchX) } ?: 0
                    if (closestIdx != focusedIndex) {
                        focusedIndex = closestIdx
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(bucketCentersX) {
                            detectTapGestures(
                                onTap = { offset -> selectIndexFromX(offset.x) }
                            )
                        }
                        .pointerInput(bucketCentersX) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset -> selectIndexFromX(offset.x) },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    selectIndexFromX(change.position.x)
                                }
                            )
                        }
                ) {
                    // Horizontal dashed reference lines aligned with Y-axis ticks
                    val gridStroke = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    val gridColor = colorScheme.outlineVariant.copy(alpha = 0.45f)
                    listOf(0f, 0.5f, 1f).forEach { fraction ->
                        val y = topPadPx + fraction * usableHeight
                        drawLine(
                            color = gridColor,
                            start = Offset(horizontalPadPx, y),
                            end = Offset(size.width - horizontalPadPx, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = gridStroke
                        )
                    }

                    // Rounded expressive comparison bars
                    val cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    buckets.forEachIndexed { idx, bucket ->
                        val centerX = bucketCentersX[idx]
                        val leftX = centerX - barWidthPx / 2f
                        val avg = bucket.averageRate
                        val isFocused = idx == safeFocusedIdx

                        if (isFocused) {
                            drawRoundRect(
                                color = lineColor.copy(alpha = 0.08f),
                                topLeft = Offset(centerX - slotWidth * 0.44f, 4.dp.toPx()),
                                size = Size(slotWidth * 0.88f, baselineY - 4.dp.toPx()),
                                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                            )
                        }

                        if (avg == null) {
                            val placeholderHeight = 14.dp.toPx()
                            drawRoundRect(
                                color = emptyBarColor.copy(alpha = if (isFocused) 0.95f else 0.55f),
                                topLeft = Offset(leftX, baselineY - placeholderHeight),
                                size = Size(barWidthPx, placeholderHeight),
                                cornerRadius = cornerRadius
                            )
                        } else {
                            val yRatio = ((avg - minRate) / rateSpan).toFloat().coerceIn(0.08f, 1f)
                            val barTopY = topPadPx + (1f - yRatio) * usableHeight
                            val barHeight = (baselineY - barTopY).coerceAtLeast(10.dp.toPx())
                            val changePct = bucket.changePercentVsPrev
                            val baseBarColor = when {
                                changePct == null -> lineColor
                                changePct >= 0.0 -> positiveColor
                                else -> negativeColor
                            }
                            val topAlpha = if (isFocused) 0.88f else 0.34f
                            val bottomAlpha = if (isFocused) 0.24f else 0.08f

                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        baseBarColor.copy(alpha = topAlpha),
                                        baseBarColor.copy(alpha = bottomAlpha)
                                    ),
                                    startY = barTopY,
                                    endY = baselineY
                                ),
                                topLeft = Offset(leftX, barTopY),
                                size = Size(barWidthPx, barHeight),
                                cornerRadius = cornerRadius
                            )

                            if (isFocused) {
                                drawRoundRect(
                                    color = baseBarColor,
                                    topLeft = Offset(leftX, barTopY),
                                    size = Size(barWidthPx, barHeight),
                                    cornerRadius = cornerRadius,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }

                            // Per-bar growth % label directly above bar so growth is immediately legible
                            val topLabel = when {
                                changePct == null -> "Base"
                                abs(changePct) < 0.005 -> "0.0%"
                                else -> {
                                    val sign = if (changePct > 0.0) "+" else ""
                                    "$sign${String.format(Locale.US, "%.1f", changePct)}%"
                                }
                            }
                            labelTextPaint.color = when {
                                isFocused -> onSurfaceColor.toArgb()
                                changePct == null -> colorScheme.onSurfaceVariant.toArgb()
                                changePct >= 0.0 -> positiveColor.toArgb()
                                else -> negativeColor.toArgb()
                            }
                            drawContext.canvas.nativeCanvas.drawText(
                                topLabel,
                                centerX,
                                (barTopY - 8.dp.toPx()).coerceAtLeast(12.dp.toPx()),
                                labelTextPaint
                            )
                        }
                    }

                    // Smooth directional cubic Bézier trend line from older periods to current
                    if (curvePoints.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(curvePoints.first().second.x, curvePoints.first().second.y)
                            for (i in 0 until curvePoints.lastIndex) {
                                val p0 = curvePoints[i].second
                                val p1 = curvePoints[i + 1].second
                                val midX = (p0.x + p1.x) / 2f
                                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                            }
                        }
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(
                                width = 2.8.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Dots on curve points (pulsing dot on focused/current)
                    curvePoints.forEach { (bucketIdx, pt) ->
                        val isFocused = bucketIdx == safeFocusedIdx
                        val isCurrent = bucketIdx == currentBucketIdx
                        val changePct = buckets[bucketIdx].changePercentVsPrev
                        val dotColor = when {
                            changePct == null -> lineColor
                            changePct >= 0.0 -> positiveColor
                            else -> negativeColor
                        }
                        if (isFocused || isCurrent) {
                            val baseRadius = if (isFocused) 5.5.dp.toPx() else 4.dp.toPx()
                            if (isCurrent) {
                                drawCircle(
                                    color = dotColor.copy(alpha = 0.24f),
                                    radius = baseRadius * pulseRadiusMultiplier * 1.45f,
                                    center = pt
                                )
                            }
                            drawCircle(
                                color = colorScheme.surfaceContainerLow,
                                radius = baseRadius + 2.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = dotColor,
                                radius = baseRadius,
                                center = pt
                            )
                        } else {
                            drawCircle(
                                color = colorScheme.surfaceContainerLow,
                                radius = 3.6.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = dotColor,
                                radius = 2.4.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }
            }
        }

        // Tactile X-Axis Period Chips (tap any period chip to lock focus cleanly)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 52.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            buckets.forEachIndexed { idx, bucket ->
                val isFocused = idx == safeFocusedIdx
                val chipBg by animateColorAsState(
                    targetValue = if (isFocused) lineColor else Color.Transparent,
                    label = "AxisChipBg"
                )
                val chipFg by animateColorAsState(
                    targetValue = when {
                        isFocused -> colorScheme.onPrimary
                        bucket.averageRate == null -> colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        else -> colorScheme.onSurfaceVariant
                    },
                    label = "AxisChipFg"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(ExpressiveShapes.PillShape)
                        .background(chipBg)
                        .clickable {
                            if (focusedIndex != idx) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                focusedIndex = idx
                            }
                        }
                        .padding(vertical = 5.dp)
                ) {
                    Text(
                        text = bucket.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                        color = chipFg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusedBucketInspectorCard(
    bucket: PeriodBucket,
    isCurrent: Boolean,
    showResetToCurrent: Boolean,
    onResetToCurrent: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = BifPulseThemeExtras.extendedColors
    val avg = bucket.averageRate

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = bucket.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                    if (isCurrent) {
                        MiniStatusTag(
                            text = "CURRENT",
                            container = colorScheme.primaryContainer,
                            content = colorScheme.onPrimaryContainer
                        )
                    } else if (bucket.isPeak && avg != null) {
                        MiniStatusTag(
                            text = "PEAK",
                            container = extendedColors.positiveContainer,
                            content = extendedColors.onPositiveContainer
                        )
                    }
                }

                if (avg == null) {
                    Text(
                        text = "No snapshots recorded in this window",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )
                } else {
                    val rangeText = if (bucket.lowRate != null && bucket.highRate != null) {
                        " · L ${RateFormatters.formatBif(bucket.lowRate)} / H ${RateFormatters.formatBif(bucket.highRate)}"
                    } else {
                        ""
                    }
                    Text(
                        text = "Avg ${RateFormatters.formatBif(avg)} BIF$rangeText",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (avg != null) {
                    val delta = bucket.changePercentVsPrev
                    val tagText = when {
                        delta == null -> "Baseline"
                        delta > 0.005 -> "▲ ${RateFormatters.formatPercent(delta, signed = true)}"
                        delta < -0.005 -> "▼ ${RateFormatters.formatPercent(delta, signed = true)}"
                        else -> "0.00%"
                    }
                    val tagBg = when {
                        delta == null -> colorScheme.secondaryContainer
                        delta > 0.005 -> extendedColors.positiveContainer
                        delta < -0.005 -> extendedColors.negativeContainer
                        else -> colorScheme.secondaryContainer
                    }
                    val tagFg = when {
                        delta == null -> colorScheme.onSecondaryContainer
                        delta > 0.005 -> extendedColors.onPositiveContainer
                        delta < -0.005 -> extendedColors.onNegativeContainer
                        else -> colorScheme.onSecondaryContainer
                    }
                    MiniStatusTag(text = tagText, container = tagBg, content = tagFg)
                }

                if (showResetToCurrent) {
                    Surface(
                        shape = ExpressiveShapes.PillShape,
                        color = colorScheme.primary,
                        modifier = Modifier
                            .clip(ExpressiveShapes.PillShape)
                            .clickable(onClick = onResetToCurrent)
                    ) {
                        Text(
                            text = "Now",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatusTag(
    text: String,
    container: Color,
    content: Color
) {
    Surface(
        shape = ExpressiveShapes.PillShape,
        color = container
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = content,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun EmptyChartState(onRefresh: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 22.dp, horizontal = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(ExpressiveShapes.CloverBadgeShape)
                .background(colorScheme.primaryContainer)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                contentDescription = null,
                tint = colorScheme.onPrimaryContainer,
                modifier = Modifier.size(26.dp)
            )
        }

        Text(
            text = "Collecting live P2P rates…",
            style = MaterialTheme.typography.titleSmall,
            color = colorScheme.onSurface
        )

        Text(
            text = "BIF Pulse refreshes automatically every 45 seconds to build period-by-period growth comparisons.",
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(2.dp))

        Surface(
            shape = ExpressiveShapes.PillShape,
            color = colorScheme.primary,
            modifier = Modifier
                .clip(ExpressiveShapes.PillShape)
                .clickable(onClick = onRefresh)
        ) {
            Text(
                text = "Refresh Now",
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
            )
        }
    }
}
