package com.example.bif0.ui.components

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.bif0.domain.model.PeriodBucket
import com.example.bif0.domain.model.RateSnapshot
import com.example.bif0.domain.model.Timeframe
import com.example.bif0.domain.model.TradeSide
import com.example.bif0.ui.theme.BifPulseThemeExtras
import com.example.bif0.ui.theme.ExpressiveShapes
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ExpressiveRateChart(
    snapshots: List<RateSnapshot>,
    periodBuckets: List<PeriodBucket>,
    selectedSide: TradeSide,
    selectedTimeframe: Timeframe,
    onSelectTimeframe: (Timeframe) -> Unit,
    onEnableDemoData: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = BifPulseThemeExtras.extendedColors
    val haptic = LocalHapticFeedback.current
    val nonEmptyBuckets = remember(periodBuckets) { periodBuckets.filter { it.averageRate != null } }
    val peakBucket = remember(periodBuckets) { periodBuckets.firstOrNull { it.isPeak && it.averageRate != null } }

    val subtitle = when (selectedTimeframe) {
        Timeframe.DAY_1 -> "Compare 4h hour groups in day"
        Timeframe.WEEK_1 -> "Compare 7 days in week"
        Timeframe.MONTH_1 -> "Compare last 4 weeks"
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
                        text = "Period Comparison",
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

            if (peakBucket != null && peakBucket.averageRate != null) {
                val deltaText = peakBucket.changePercentVsPrev?.let {
                    " (${RateFormatters.formatPercent(it, signed = true)})"
                } ?: ""
                Surface(
                    shape = ExpressiveShapes.PillShape,
                    color = extendedColors.positiveContainer
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TrendingUp,
                            contentDescription = null,
                            tint = extendedColors.onPositiveContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Peak: ${peakBucket.shortLabel} · ${RateFormatters.formatBif(peakBucket.averageRate)} BIF$deltaText",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = extendedColors.onPositiveContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (snapshots.isEmpty() || nonEmptyBuckets.isEmpty()) {
                EmptyOrSinglePointChartState(
                    snapshot = snapshots.firstOrNull(),
                    selectedSide = selectedSide,
                    onEnableDemoData = onEnableDemoData,
                    onRefresh = onRefresh
                )
            } else {
                InteractivePeriodComparisonChart(
                    buckets = periodBuckets,
                    selectedSide = selectedSide
                )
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
private fun InteractivePeriodComparisonChart(
    buckets: List<PeriodBucket>,
    selectedSide: TradeSide
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = BifPulseThemeExtras.extendedColors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var scrubbedIndex by remember(buckets, selectedSide) { mutableStateOf<Int?>(null) }
    var lastHapticIndex by remember(buckets, selectedSide) { mutableIntStateOf(-1) }

    val lineColor = if (selectedSide == TradeSide.BUY) colorScheme.primary else colorScheme.tertiary
    val positiveColor = extendedColors.positive
    val negativeColor = extendedColors.negative
    val emptyBarColor = colorScheme.surfaceContainerHighest

    val nonEmptyRates = remember(buckets) { buckets.mapNotNull { it.averageRate } }
    val rawMin = remember(nonEmptyRates) { nonEmptyRates.minOrNull() ?: 0.0 }
    val rawMax = remember(nonEmptyRates) { nonEmptyRates.maxOrNull() ?: 0.0 }
    val paddingRange = if (abs(rawMax - rawMin) < 1.0) 12.0 else (rawMax - rawMin) * 0.25
    val minRate = rawMin - paddingRange
    val maxRate = rawMax + paddingRange * 0.45
    val rateSpan = (maxRate - minRate).coerceAtLeast(1.0)

    val pulseTransition = rememberInfiniteTransition(label = "PeakDotPulse")
    val pulseRadiusMultiplier by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PeakPulseScale"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
        ) {
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val topPadPx = with(density) { 46.dp.toPx() }
            val bottomPadPx = with(density) { 12.dp.toPx() }
            val horizontalPadPx = with(density) { 6.dp.toPx() }
            val usableWidth = (widthPx - horizontalPadPx * 2f).coerceAtLeast(1f)
            val usableHeight = (heightPx - topPadPx - bottomPadPx).coerceAtLeast(1f)
            val baselineY = heightPx - bottomPadPx

            val slotWidth = usableWidth / buckets.size.coerceAtLeast(1).toFloat()
            val barWidthPx = (slotWidth * 0.54f).coerceIn(
                with(density) { 18.dp.toPx() },
                with(density) { 46.dp.toPx() }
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

            fun updateScrubFromX(touchX: Float) {
                if (bucketCentersX.isEmpty()) return
                val closestIdx = bucketCentersX.indices.minByOrNull { abs(bucketCentersX[it] - touchX) } ?: 0
                if (closestIdx != lastHapticIndex) {
                    lastHapticIndex = closestIdx
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                scrubbedIndex = closestIdx
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(bucketCentersX) {
                        detectTapGestures(
                            onPress = { offset ->
                                updateScrubFromX(offset.x)
                                tryAwaitRelease()
                                scrubbedIndex = null
                                lastHapticIndex = -1
                            }
                        )
                    }
                    .pointerInput(bucketCentersX) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset -> updateScrubFromX(offset.x) },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                updateScrubFromX(change.position.x)
                            },
                            onDragEnd = {
                                scrubbedIndex = null
                                lastHapticIndex = -1
                            },
                            onDragCancel = {
                                scrubbedIndex = null
                                lastHapticIndex = -1
                            }
                        )
                    }
            ) {
                // Reference dashed grid lines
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

                // Rounded expressive comparison bars for each period bucket
                val cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                buckets.forEachIndexed { idx, bucket ->
                    val centerX = bucketCentersX[idx]
                    val leftX = centerX - barWidthPx / 2f
                    val avg = bucket.averageRate
                    val isScrubbed = scrubbedIndex == idx

                    if (avg == null) {
                        val placeholderHeight = 14.dp.toPx()
                        drawRoundRect(
                            color = emptyBarColor.copy(alpha = 0.7f),
                            topLeft = Offset(leftX, baselineY - placeholderHeight),
                            size = Size(barWidthPx, placeholderHeight),
                            cornerRadius = cornerRadius
                        )
                    } else {
                        val yRatio = ((avg - minRate) / rateSpan).toFloat().coerceIn(0.08f, 1f)
                        val barTopY = topPadPx + (1f - yRatio) * usableHeight
                        val barHeight = (baselineY - barTopY).coerceAtLeast(10.dp.toPx())
                        val isUp = (bucket.changePercentVsPrev ?: 0.0) >= 0.0
                        val baseBarColor = when {
                            bucket.isPeak -> lineColor
                            isUp -> positiveColor
                            else -> negativeColor
                        }
                        val fillAlpha = when {
                            isScrubbed -> 0.58f
                            bucket.isPeak -> 0.42f
                            else -> 0.24f
                        }

                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    baseBarColor.copy(alpha = fillAlpha),
                                    baseBarColor.copy(alpha = 0.06f)
                                ),
                                startY = barTopY,
                                endY = baselineY
                            ),
                            topLeft = Offset(leftX, barTopY),
                            size = Size(barWidthPx, barHeight),
                            cornerRadius = cornerRadius
                        )

                        if (bucket.isPeak || isScrubbed) {
                            drawRoundRect(
                                color = baseBarColor.copy(alpha = if (isScrubbed) 0.9f else 0.65f),
                                topLeft = Offset(leftX, barTopY),
                                size = Size(barWidthPx, barHeight),
                                cornerRadius = cornerRadius,
                                style = Stroke(width = if (isScrubbed) 2.dp.toPx() else 1.4.dp.toPx())
                            )
                        }
                    }
                }

                // Smooth cubic Bézier curve connecting non-empty period averages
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
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // Highlight dots on curve points
                val peakBucketIdx = buckets.indexOfFirst { it.isPeak }
                val activeBucketIdx = scrubbedIndex ?: peakBucketIdx
                curvePoints.forEach { (bucketIdx, pt) ->
                    val isActive = bucketIdx == activeBucketIdx
                    val bucket = buckets[bucketIdx]
                    val dotColor = when {
                        bucket.isPeak -> lineColor
                        (bucket.changePercentVsPrev ?: 0.0) >= 0.0 -> positiveColor
                        else -> negativeColor
                    }
                    if (isActive) {
                        if (scrubbedIndex != null) {
                            drawLine(
                                color = lineColor.copy(alpha = 0.55f),
                                start = Offset(pt.x, topPadPx - 6.dp.toPx()),
                                end = Offset(pt.x, baselineY),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )
                        }
                        val baseRadius = 5.5.dp.toPx()
                        drawCircle(
                            color = dotColor.copy(alpha = 0.24f),
                            radius = baseRadius * pulseRadiusMultiplier * 1.45f,
                            center = pt
                        )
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
                            radius = 4.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = dotColor,
                            radius = 2.6.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }

            // Floating expressive pill tooltip when scrubbing any period bucket
            val activeIdx = scrubbedIndex
            if (activeIdx != null && activeIdx in buckets.indices) {
                val activeBucket = buckets[activeIdx]
                val centerX = bucketCentersX[activeIdx]
                val approxWidthPx = with(density) { 196.dp.toPx() }
                val clampedX = (centerX - approxWidthPx / 2f)
                    .coerceIn(0f, (widthPx - approxWidthPx).coerceAtLeast(0f))

                val rateLabel = activeBucket.averageRate?.let {
                    "Avg ${RateFormatters.formatBif(it)} BIF"
                } ?: "No data"
                val deltaLabel = activeBucket.changePercentVsPrev?.let {
                    " · ${RateFormatters.formatPercent(it, signed = true)}"
                } ?: ""

                Surface(
                    shape = ExpressiveShapes.PillShape,
                    color = colorScheme.inverseSurface,
                    contentColor = colorScheme.inverseOnSurface,
                    shadowElevation = 4.dp,
                    modifier = Modifier.offset { IntOffset(clampedX.roundToInt(), 0) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = activeBucket.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.inverseOnSurface.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "$rateLabel$deltaLabel",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // X-axis labels aligned below each bucket bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            buckets.forEachIndexed { idx, bucket ->
                val isHighlighted = scrubbedIndex == idx || (scrubbedIndex == null && bucket.isPeak)
                Text(
                    text = bucket.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                    color = when {
                        isHighlighted -> lineColor
                        bucket.averageRate == null -> colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        else -> colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Bottom Range Summary
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Green = Up vs prev · Coral = Down",
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant
            )
            Text(
                text = "L ${RateFormatters.formatBif(rawMin)} · H ${RateFormatters.formatBif(rawMax)}",
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyOrSinglePointChartState(
    snapshot: RateSnapshot?,
    selectedSide: TradeSide,
    onEnableDemoData: () -> Unit,
    onRefresh: () -> Unit
) {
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
                imageVector = Icons.Rounded.ShowChart,
                contentDescription = null,
                tint = colorScheme.onPrimaryContainer,
                modifier = Modifier.size(26.dp)
            )
        }

        Text(
            text = if (snapshot == null) {
                "No rate history yet"
            } else {
                "1 snapshot recorded (${RateFormatters.formatBif(snapshot.rateFor(selectedSide))} BIF)"
            },
            style = MaterialTheme.typography.titleSmall,
            color = colorScheme.onSurface
        )

        Text(
            text = "Fetch another live point or toggle Demo Data to compare hour groups, 7 days, and 4 weeks.",
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(2.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

            Surface(
                shape = ExpressiveShapes.PillShape,
                color = colorScheme.secondaryContainer,
                modifier = Modifier
                    .clip(ExpressiveShapes.PillShape)
                    .clickable(onClick = onEnableDemoData)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Try Demo Data",
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}
