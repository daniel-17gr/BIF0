package com.example.bif0.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.bif0.domain.model.RateAnalytics
import com.example.bif0.domain.model.Timeframe
import com.example.bif0.ui.theme.BifPulseThemeExtras
import com.example.bif0.ui.theme.ExpressiveShapes

@Composable
fun AnalyticsBentoGrid(
    analytics: RateAnalytics?,
    timeframe: Timeframe,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = BifPulseThemeExtras.extendedColors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${timeframe.label} Analytics",
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface
            )
            if (analytics != null) {
                Surface(
                    shape = ExpressiveShapes.PillShape,
                    color = colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${analytics.snapshotCount} snapshots",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Row 1: Period High (Scalloped) & Period Low (Clover)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val highDelta = analytics?.let { it.currentRate - it.periodHigh }
            BentoMetricTile(
                title = "Period High",
                primaryValue = analytics?.let { RateFormatters.formatBif(it.periodHigh) } ?: "—",
                unitLabel = if (analytics != null) "BIF" else "",
                subtitle = highDelta?.let {
                    if (kotlin.math.abs(it) < 0.5) "At period peak" else "${RateFormatters.formatSignedBif(it)} from high"
                } ?: "Waiting for snapshots",
                icon = Icons.Rounded.TrendingUp,
                badgeShape = ExpressiveShapes.ScallopedBadgeShape,
                badgeContainerColor = extendedColors.positiveContainer,
                badgeContentColor = extendedColors.onPositiveContainer,
                cardColor = colorScheme.surfaceContainer,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            val lowDelta = analytics?.let { it.currentRate - it.periodLow }
            BentoMetricTile(
                title = "Period Low",
                primaryValue = analytics?.let { RateFormatters.formatBif(it.periodLow) } ?: "—",
                unitLabel = if (analytics != null) "BIF" else "",
                subtitle = lowDelta?.let {
                    if (kotlin.math.abs(it) < 0.5) "At period floor" else "${RateFormatters.formatSignedBif(it)} vs low"
                } ?: "Waiting for snapshots",
                icon = Icons.Rounded.TrendingDown,
                badgeShape = ExpressiveShapes.CloverBadgeShape,
                badgeContainerColor = colorScheme.tertiaryContainer,
                badgeContentColor = colorScheme.onTertiaryContainer,
                cardColor = colorScheme.surfaceContainer,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Row 2: Average Rate (Soft Arch) & Buy/Sell Spread (Pill)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val avgDiff = analytics?.let { it.currentRate - it.averageRate }
            BentoMetricTile(
                title = "Average Rate",
                primaryValue = analytics?.let { RateFormatters.formatBif(it.averageRate) } ?: "—",
                unitLabel = if (analytics != null) "BIF" else "",
                subtitle = avgDiff?.let {
                    "${RateFormatters.formatSignedBif(it)} vs avg"
                } ?: "Mean across ${timeframe.label}",
                icon = Icons.Rounded.ShowChart,
                badgeShape = ExpressiveShapes.SoftArchBadgeShape,
                badgeContainerColor = colorScheme.primaryContainer,
                badgeContentColor = colorScheme.onPrimaryContainer,
                cardColor = colorScheme.surfaceContainer,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            val spreadSubtitle = analytics?.let {
                "${RateFormatters.formatPercent(it.spreadPercent, signed = false)} spread · ${RateFormatters.formatPercent(it.changePercent)} ${timeframe.label}"
            } ?: "Buy vs Sell gap"
            BentoMetricTile(
                title = "Buy / Sell Spread",
                primaryValue = analytics?.let { RateFormatters.formatBif(it.spreadBif) } ?: "—",
                unitLabel = if (analytics != null) "BIF" else "",
                subtitle = spreadSubtitle,
                icon = Icons.Rounded.SwapHoriz,
                badgeShape = ExpressiveShapes.PillBadgeShape,
                badgeWidth = 48.dp,
                badgeHeight = 34.dp,
                badgeContainerColor = colorScheme.secondaryContainer,
                badgeContentColor = colorScheme.onSecondaryContainer,
                cardColor = colorScheme.surfaceContainer,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun BentoMetricTile(
    title: String,
    primaryValue: String,
    unitLabel: String,
    subtitle: String,
    icon: ImageVector,
    badgeShape: Shape,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    cardColor: Color,
    modifier: Modifier = Modifier,
    badgeWidth: Dp = 42.dp,
    badgeHeight: Dp = 42.dp
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = ExpressiveShapes.BentoCardShape,
        color = cardColor,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = badgeWidth, height = badgeHeight)
                        .clip(badgeShape)
                        .background(badgeContainerColor)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeContentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = primaryValue,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colorScheme.onSurface,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    if (unitLabel.isNotEmpty()) {
                        Text(
                            text = unitLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.primary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
