package com.example.bif0.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bif0.domain.model.RateSnapshot
import com.example.bif0.domain.model.TradeSide
import com.example.bif0.ui.theme.BifPulseThemeExtras
import com.example.bif0.ui.theme.ExpressiveShapes

/**
 * Emits the grouped Pixel Now Playing-style snapshot log rows into a [LazyListScope]
 * using distinct color schemes for BUY (Indigo/Primary) and SELL (Warm Coral/Tertiary).
 */
fun LazyListScope.snapshotHistorySection(
    snapshots: List<RateSnapshot>,
    selectedSide: TradeSide
) {
    item(key = "history_header") {
        val colorScheme = MaterialTheme.colorScheme
        val headerTint = if (selectedSide == TradeSide.BUY) colorScheme.primary else colorScheme.tertiary
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = headerTint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Logs",
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface
                )
            }

            Surface(
                shape = ExpressiveShapes.PillShape,
                color = if (selectedSide == TradeSide.BUY) {
                    colorScheme.primaryContainer
                } else {
                    colorScheme.tertiaryContainer
                }
            ) {
                Text(
                    text = "${snapshots.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selectedSide == TradeSide.BUY) {
                        colorScheme.onPrimaryContainer
                    } else {
                        colorScheme.onTertiaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }

    if (snapshots.isEmpty()) {
        item(key = "history_empty") {
            val colorScheme = MaterialTheme.colorScheme
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = ExpressiveShapes.HistorySingleShape,
                color = colorScheme.surfaceContainerLow
            ) {
                Text(
                    text = "No saved rates yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp)
                )
            }
        }
    } else {
        itemsIndexed(
            items = snapshots,
            key = { index, item -> "${item.id}_${item.timestampMillis}_$index" }
        ) { index, snapshot ->
            val previousOlderSnapshot = snapshots.getOrNull(index + 1)
            val deltaBif = previousOlderSnapshot?.let {
                snapshot.rateFor(selectedSide) - it.rateFor(selectedSide)
            }
            SnapshotHistoryRow(
                snapshot = snapshot,
                selectedSide = selectedSide,
                deltaBif = deltaBif,
                shape = ExpressiveShapes.historyItemShape(index, snapshots.size),
                modifier = Modifier.padding(
                    bottom = if (index == snapshots.lastIndex) 0.dp else 3.dp
                )
            )
        }
    }
}

@Composable
private fun SnapshotHistoryRow(
    snapshot: RateSnapshot,
    selectedSide: TradeSide,
    deltaBif: Double?,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = BifPulseThemeExtras.extendedColors

    val isUp = (deltaBif ?: 0.0) > 0.5
    val isDown = (deltaBif ?: 0.0) < -0.5

    val rowContainerColor = if (selectedSide == TradeSide.BUY) {
        colorScheme.surfaceContainer
    } else {
        colorScheme.tertiaryContainer.copy(alpha = 0.22f)
    }

    val badgeContainer = when {
        isUp -> extendedColors.positiveContainer
        isDown -> extendedColors.negativeContainer
        selectedSide == TradeSide.BUY -> colorScheme.primaryContainer
        else -> colorScheme.tertiaryContainer
    }
    val badgeContent = when {
        isUp -> extendedColors.onPositiveContainer
        isDown -> extendedColors.onNegativeContainer
        selectedSide == TradeSide.BUY -> colorScheme.onPrimaryContainer
        else -> colorScheme.onTertiaryContainer
    }
    val deltaIcon = when {
        isUp -> Icons.Rounded.ArrowUpward
        isDown -> Icons.Rounded.ArrowDownward
        else -> Icons.AutoMirrored.Rounded.TrendingFlat
    }

    val activeRateColor = if (selectedSide == TradeSide.BUY) {
        colorScheme.primary
    } else {
        colorScheme.tertiary
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = rowContainerColor,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(ExpressiveShapes.SquircleBadgeShape)
                    .background(badgeContainer)
            ) {
                Icon(
                    imageVector = deltaIcon,
                    contentDescription = null,
                    tint = badgeContent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = RateFormatters.formatHistoryTimestamp(snapshot.timestampMillis),
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Distinct color schemes: BUY uses Primary (Indigo/Violet), SELL uses Tertiary (Coral/Peach)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BuySideLogPill(
                        rate = RateFormatters.formatBif(snapshot.buyRate),
                        active = selectedSide == TradeSide.BUY
                    )
                    SellSideLogPill(
                        rate = RateFormatters.formatBif(snapshot.sellRate),
                        active = selectedSide == TradeSide.SELL
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${RateFormatters.formatBif(snapshot.rateFor(selectedSide))} BIF",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = activeRateColor
                )
                if (deltaBif != null) {
                    Surface(
                        shape = ExpressiveShapes.PillShape,
                        color = badgeContainer
                    ) {
                        Text(
                            text = if (!isUp && !isDown) "0 BIF" else RateFormatters.formatSignedBif(deltaBif),
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeContent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BuySideLogPill(
    rate: String,
    active: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) colorScheme.primary else colorScheme.primaryContainer.copy(alpha = 0.65f)
    ) {
        Text(
            text = "BUY $rate",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) colorScheme.onPrimary else colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun SellSideLogPill(
    rate: String,
    active: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) colorScheme.tertiary else colorScheme.tertiaryContainer.copy(alpha = 0.72f)
    ) {
        Text(
            text = "SELL $rate",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) colorScheme.onTertiary else colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
