package com.example.bif0.widget

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bif0.domain.AnalyticsCalculator
import com.example.bif0.domain.SampleDataGenerator
import com.example.bif0.domain.model.PeriodBucket
import com.example.bif0.domain.model.RateAnalytics
import com.example.bif0.domain.model.RateSnapshot
import com.example.bif0.domain.model.Timeframe
import com.example.bif0.domain.model.TradeSide
import com.example.bif0.ui.theme.BifPulseTheme

private data class PreviewWidgetData(
    val latestSnapshot: RateSnapshot?,
    val analytics: RateAnalytics?,
    val buyValues: List<Double>,
    val sellValues: List<Double>,
    val weekBuckets: List<PeriodBucket>,
    val nowMillis: Long,
)

@Composable
private fun rememberPreviewWidgetData(): PreviewWidgetData {
    return remember {
        val now = 1_764_260_000_000L
        val allSeed = SampleDataGenerator.generateSeedSnapshots(nowMillis = now)
        val daySnapshots = allSeed
            .filter { it.timestampMillis >= now - Timeframe.DAY_1.durationMillis }
            .sortedBy { it.timestampMillis }
        val weekSnapshots = allSeed
            .filter { it.timestampMillis >= now - Timeframe.WEEK_1.durationMillis }
            .sortedBy { it.timestampMillis }
        PreviewWidgetData(
            latestSnapshot = daySnapshots.lastOrNull() ?: allSeed.lastOrNull(),
            analytics = AnalyticsCalculator.computeAnalytics(daySnapshots, TradeSide.BUY),
            buyValues = daySnapshots.map { it.buyRate },
            sellValues = daySnapshots.map { it.sellRate },
            weekBuckets = AnalyticsCalculator.computePeriodBuckets(
                snapshots = weekSnapshots,
                timeframe = Timeframe.WEEK_1,
                side = TradeSide.BUY,
                nowMillis = now,
            ),
            nowMillis = now,
        )
    }
}

@Composable
private fun CompactWidgetPreviewCard(
    data: PreviewWidgetData,
    darkTheme: Boolean,
) {
    val latest = data.latestSnapshot
    val isPositive = (data.analytics?.changePercent ?: 0.0) >= 0.0
    val deltaContainer = when {
        darkTheme && isPositive -> Color(0xFF154E2E)
        !darkTheme && isPositive -> Color(0xFFD3F4DF)
        darkTheme -> Color(0xFF691E1C)
        else -> Color(0xFFFFDAD6)
    }
    val deltaContent = when {
        darkTheme && isPositive -> Color(0xFF9DF0B8)
        !darkTheme && isPositive -> Color(0xFF0A4D28)
        darkTheme -> Color(0xFFFFB4AB)
        else -> Color(0xFF7B1C1B)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "USDT/BIF",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PreviewRateRow(
                    sideLabel = "BUY",
                    rateText = latest?.let { WidgetFormatters.formatBifRate(it.buyRate) } ?: "--",
                    badgeContainer = MaterialTheme.colorScheme.primaryContainer,
                    badgeContent = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                PreviewRateRow(
                    sideLabel = "SELL",
                    rateText = latest?.let { WidgetFormatters.formatBifRate(it.sellRate) } ?: "--",
                    badgeContainer = MaterialTheme.colorScheme.tertiaryContainer,
                    badgeContent = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(deltaContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = WidgetFormatters.formatDeltaLabel(data.analytics),
                        color = deltaContent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewRateRow(
    sideLabel: String,
    rateText: String,
    badgeContainer: Color,
    badgeContent: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(badgeContainer)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            Text(
                text = sideLabel,
                color = badgeContent,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = rateText,
            style = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun ExpandedWidgetPreviewCard(
    data: PreviewWidgetData,
    darkTheme: Boolean,
) {
    val latest = data.latestSnapshot
    val isPositive = (data.analytics?.changePercent ?: 0.0) >= 0.0
    val deltaContainer = when {
        darkTheme && isPositive -> Color(0xFF154E2E)
        !darkTheme && isPositive -> Color(0xFFD3F4DF)
        darkTheme -> Color(0xFF691E1C)
        else -> Color(0xFFFFDAD6)
    }
    val deltaContent = when {
        darkTheme && isPositive -> Color(0xFF9DF0B8)
        !darkTheme && isPositive -> Color(0xFF0A4D28)
        darkTheme -> Color(0xFFFFB4AB)
        else -> Color(0xFF7B1C1B)
    }

    val primaryArgb = MaterialTheme.colorScheme.primary.toArgb()
    val tertiaryArgb = MaterialTheme.colorScheme.tertiary.toArgb()
    val sparklineImage = remember(data.buyValues, data.sellValues, primaryArgb, tertiaryArgb) {
        SparklineBitmapRenderer.renderDualSparkline(
            buyValues = data.buyValues,
            sellValues = data.sellValues,
            widthPx = 360,
            heightPx = 156,
            buyColor = primaryArgb,
            sellColor = tertiaryArgb,
            strokeWidthPx = 5.5f,
        ).asImageBitmap()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "USDT/BIF",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(deltaContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = WidgetFormatters.formatDeltaLabel(data.analytics),
                        color = deltaContent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(
                    modifier = Modifier
                        .width(142.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    PreviewRateRow(
                        sideLabel = "BUY",
                        rateText = latest?.let { WidgetFormatters.formatBifRate(it.buyRate) } ?: "--",
                        badgeContainer = MaterialTheme.colorScheme.primaryContainer,
                        badgeContent = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    PreviewRateRow(
                        sideLabel = "SELL",
                        rateText = latest?.let { WidgetFormatters.formatBifRate(it.sellRate) } ?: "--",
                        badgeContainer = MaterialTheme.colorScheme.tertiaryContainer,
                        badgeContent = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (latest != null) {
                            "Spread ${WidgetFormatters.formatCompactBif(latest.spreadBif)} · ${WidgetFormatters.formatTimestamp(latest.timestampMillis, data.nowMillis)}"
                        } else {
                            "--"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = sparklineImage,
                        contentDescription = "24 hour Buy and Sell sparkline",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyWidgetPreviewCard(
    data: PreviewWidgetData,
    darkTheme: Boolean,
) {
    val latest = data.latestSnapshot
    val peak = data.weekBuckets.firstOrNull { it.isPeak && it.averageRate != null }
    val peakBg = if (darkTheme) Color(0xFF154E2E) else Color(0xFFD3F4DF)
    val peakFg = if (darkTheme) Color(0xFF9DF0B8) else Color(0xFF0A4D28)

    val primaryArgb = MaterialTheme.colorScheme.primary.toArgb()
    val tertiaryArgb = MaterialTheme.colorScheme.tertiary.toArgb()
    val labelArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val emptyArgb = MaterialTheme.colorScheme.secondaryContainer.toArgb()
    val barsImage = remember(data.weekBuckets, primaryArgb, tertiaryArgb, labelArgb) {
        SparklineBitmapRenderer.renderPeriodBarsBitmap(
            buckets = data.weekBuckets,
            widthPx = 380,
            heightPx = 158,
            positiveColor = 0xFF0E7A4B.toInt(),
            negativeColor = tertiaryArgb,
            peakColor = primaryArgb,
            labelColor = labelArgb,
            emptyBarColor = emptyArgb,
        ).asImageBitmap()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "7D BUY & SELL",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(peakBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = peak?.let { "Peak ${it.shortLabel} ↑" } ?: "7d",
                        color = peakFg,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(
                    modifier = Modifier
                        .width(126.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    PreviewRateRow(
                        sideLabel = "BUY",
                        rateText = latest?.let { WidgetFormatters.formatBifRate(it.buyRate) } ?: "--",
                        badgeContainer = MaterialTheme.colorScheme.primaryContainer,
                        badgeContent = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    PreviewRateRow(
                        sideLabel = "SELL",
                        rateText = latest?.let { WidgetFormatters.formatBifRate(it.sellRate) } ?: "--",
                        badgeContainer = MaterialTheme.colorScheme.tertiaryContainer,
                        badgeContent = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = WidgetFormatters.formatTimestamp(latest?.timestampMillis, data.nowMillis),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = barsImage,
                        contentDescription = "7 day comparison bars",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Preview(name = "Live Buy & Sell 2x2 - Light", showBackground = true, widthDp = 160, heightDp = 160)
@Composable
fun BifPulseCompactWidgetLightPreview() {
    BifPulseTheme(darkTheme = false, dynamicColor = false) {
        val data = rememberPreviewWidgetData()
        Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            CompactWidgetPreviewCard(data = data, darkTheme = false)
        }
    }
}

@Preview(
    name = "Live Buy & Sell 2x2 - Dark",
    showBackground = true,
    widthDp = 160,
    heightDp = 160,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun BifPulseCompactWidgetDarkPreview() {
    BifPulseTheme(darkTheme = true, dynamicColor = false) {
        val data = rememberPreviewWidgetData()
        Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            CompactWidgetPreviewCard(data = data, darkTheme = true)
        }
    }
}

@Preview(name = "Live Buy & Sell 4x2 - Light", showBackground = true, widthDp = 320, heightDp = 160)
@Composable
fun BifPulseExpandedWidgetLightPreview() {
    BifPulseTheme(darkTheme = false, dynamicColor = false) {
        val data = rememberPreviewWidgetData()
        Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            ExpandedWidgetPreviewCard(data = data, darkTheme = false)
        }
    }
}

@Preview(
    name = "Live Buy & Sell 4x2 - Dark",
    showBackground = true,
    widthDp = 320,
    heightDp = 160,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun BifPulseExpandedWidgetDarkPreview() {
    BifPulseTheme(darkTheme = true, dynamicColor = false) {
        val data = rememberPreviewWidgetData()
        Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            ExpandedWidgetPreviewCard(data = data, darkTheme = true)
        }
    }
}

@Preview(name = "7-Day Buy & Sell 4x2 - Light", showBackground = true, widthDp = 320, heightDp = 160)
@Composable
fun BifPulseWeeklyWidgetLightPreview() {
    BifPulseTheme(darkTheme = false, dynamicColor = false) {
        val data = rememberPreviewWidgetData()
        Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            WeeklyWidgetPreviewCard(data = data, darkTheme = false)
        }
    }
}

@Preview(
    name = "7-Day Buy & Sell 4x2 - Dark",
    showBackground = true,
    widthDp = 320,
    heightDp = 160,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun BifPulseWeeklyWidgetDarkPreview() {
    BifPulseTheme(darkTheme = true, dynamicColor = false) {
        val data = rememberPreviewWidgetData()
        Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            WeeklyWidgetPreviewCard(data = data, darkTheme = true)
        }
    }
}
