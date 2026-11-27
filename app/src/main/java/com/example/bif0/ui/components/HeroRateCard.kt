package com.example.bif0.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TrendingFlat
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bif0.domain.model.RateAnalytics
import com.example.bif0.domain.model.RateSnapshot
import com.example.bif0.domain.model.TradeSide
import com.example.bif0.ui.theme.BifPulseThemeExtras
import com.example.bif0.ui.theme.ExpressiveShapes

@Composable
fun HeroRateCard(
    latestSnapshot: RateSnapshot?,
    analytics: RateAnalytics?,
    selectedSide: TradeSide,
    isRefreshing: Boolean,
    isOfflineOrCached: Boolean,
    isSeedModeActive: Boolean,
    lastUpdatedRelativeText: String,
    onSelectSide: (TradeSide) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val extendedColors = BifPulseThemeExtras.extendedColors
    val colorScheme = MaterialTheme.colorScheme

    var refreshSpinTarget by remember { mutableFloatStateOf(0f) }
    val refreshRotation by animateFloatAsState(
        targetValue = refreshSpinTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "RefreshRotation"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveShapes.HeroCardShape,
        color = colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            colorScheme.primaryContainer.copy(alpha = 0.55f),
                            colorScheme.surfaceContainerHigh,
                            colorScheme.tertiaryContainer.copy(alpha = 0.30f)
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Top Status Row: Live/Cached pill + Retry + Bouncy Refresh Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        StatusPillBadge(
                            isOfflineOrCached = isOfflineOrCached,
                            isSeedModeActive = isSeedModeActive,
                            lastUpdatedRelativeText = lastUpdatedRelativeText
                        )

                        AnimatedVisibility(visible = isOfflineOrCached && latestSnapshot != null) {
                            Surface(
                                shape = ExpressiveShapes.PillShape,
                                color = colorScheme.tertiaryContainer,
                                modifier = Modifier
                                    .clip(ExpressiveShapes.PillShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        refreshSpinTarget += 360f
                                        onRefresh()
                                    }
                            ) {
                                Text(
                                    text = "Retry",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Tactile spring refresh button
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primary,
                        contentColor = colorScheme.onPrimary,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isRefreshing) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                refreshSpinTarget += 360f
                                onRefresh()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = colorScheme.onPrimary,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh live rate",
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer { rotationZ = refreshRotation }
                                )
                            }
                        }
                    }
                }

                // Morphing BUY / SELL segmented pill toggle
                TradeSideSegmentedPill(
                    selectedSide = selectedSide,
                    onSelectSide = { side ->
                        if (side != selectedSide) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectSide(side)
                        }
                    }
                )

                // Hero Live Rate + Scalloped % Change Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (selectedSide == TradeSide.BUY) {
                                "USDT / BIF · BUY MEDIAN"
                            } else {
                                "USDT / BIF · SELL MEDIAN"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        val rate = latestSnapshot?.rateFor(selectedSide)
                        AnimatedContent(
                            targetState = rate,
                            transitionSpec = {
                                (slideInVertically(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) { height -> height / 3 } + fadeIn()) togetherWith
                                    (slideOutVertically { height -> -height / 3 } + fadeOut())
                            },
                            label = "HeroRateAnimation"
                        ) { targetRate ->
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = targetRate?.let { RateFormatters.formatBif(it) } ?: "— —",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "BIF",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                        }
                    }

                    // Scalloped / Clover % Change Badge
                    if (analytics != null) {
                        val isPositive = analytics.changeBif > 0.5
                        val isNegative = analytics.changeBif < -0.5
                        val badgeContainer = when {
                            isPositive -> extendedColors.positiveContainer
                            isNegative -> extendedColors.negativeContainer
                            else -> colorScheme.secondaryContainer
                        }
                        val badgeContent = when {
                            isPositive -> extendedColors.onPositiveContainer
                            isNegative -> extendedColors.onNegativeContainer
                            else -> colorScheme.onSecondaryContainer
                        }
                        val deltaIcon = when {
                            isPositive -> Icons.Rounded.ArrowUpward
                            isNegative -> Icons.Rounded.ArrowDownward
                            else -> Icons.Rounded.TrendingFlat
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(ExpressiveShapes.ScallopedBadgeShape)
                                    .background(badgeContainer)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = deltaIcon,
                                        contentDescription = null,
                                        tint = badgeContent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = RateFormatters.formatPercent(analytics.changePercent),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = badgeContent,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Text(
                                text = RateFormatters.formatSignedBif(analytics.changeBif),
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Bottom Comparison Pill Strip: Opposite side rate + Spread + Active P2P Ads
                if (latestSnapshot != null) {
                    val oppositeSide = if (selectedSide == TradeSide.BUY) TradeSide.SELL else TradeSide.BUY
                    val oppositeLabel = if (oppositeSide == TradeSide.BUY) "Buy" else "Sell"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniInfoPill(
                            text = "$oppositeLabel ${RateFormatters.formatBif(latestSnapshot.rateFor(oppositeSide))}",
                            modifier = Modifier.weight(1f)
                        )
                        MiniInfoPill(
                            text = "Spread ${RateFormatters.formatBif(latestSnapshot.spreadBif)} BIF",
                            modifier = Modifier.weight(1f)
                        )
                        MiniInfoPill(
                            text = "${latestSnapshot.totalAdCount} ads"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPillBadge(
    isOfflineOrCached: Boolean,
    isSeedModeActive: Boolean,
    lastUpdatedRelativeText: String
) {
    val extendedColors = BifPulseThemeExtras.extendedColors
    val colorScheme = MaterialTheme.colorScheme

    val containerColor = when {
        isOfflineOrCached -> extendedColors.cachedWarningContainer
        isSeedModeActive -> colorScheme.secondaryContainer
        else -> extendedColors.positiveContainer
    }
    val contentColor = when {
        isOfflineOrCached -> extendedColors.onCachedWarningContainer
        isSeedModeActive -> colorScheme.onSecondaryContainer
        else -> extendedColors.onPositiveContainer
    }
    val label = when {
        isOfflineOrCached -> "Cached · $lastUpdatedRelativeText"
        isSeedModeActive -> "Demo · $lastUpdatedRelativeText"
        else -> "Live · $lastUpdatedRelativeText"
    }

    Surface(
        shape = ExpressiveShapes.PillShape,
        color = containerColor
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = if (isOfflineOrCached) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TradeSideSegmentedPill(
    selectedSide: TradeSide,
    onSelectSide: (TradeSide) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = ExpressiveShapes.PillShape,
        color = colorScheme.surfaceContainerLowest.copy(alpha = 0.72f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TradeSide.entries.forEach { side ->
                val isSelected = side == selectedSide
                val cornerRadius by animateDpAsState(
                    targetValue = if (isSelected) 24.dp else 12.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "SideCorner"
                )
                val containerColor by animateColorAsState(
                    targetValue = when {
                        isSelected && side == TradeSide.BUY -> colorScheme.primary
                        isSelected && side == TradeSide.SELL -> colorScheme.tertiary
                        else -> colorScheme.surfaceContainer.copy(alpha = 0.0f)
                    },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "SideColor"
                )
                val contentColor by animateColorAsState(
                    targetValue = when {
                        isSelected && side == TradeSide.BUY -> colorScheme.onPrimary
                        isSelected && side == TradeSide.SELL -> colorScheme.onTertiary
                        else -> colorScheme.onSurfaceVariant
                    },
                    label = "SideContentColor"
                )

                Surface(
                    shape = RoundedCornerShape(cornerRadius),
                    color = containerColor,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(cornerRadius))
                        .clickable { onSelectSide(side) }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = if (side == TradeSide.BUY) "BUY USDT" else "SELL USDT",
                            style = MaterialTheme.typography.labelLarge,
                            color = contentColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniInfoPill(
    text: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceContainerLowest.copy(alpha = 0.75f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}
