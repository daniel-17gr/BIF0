package com.example.bif0.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bif0.domain.model.Timeframe
import com.example.bif0.domain.model.TradeSide
import com.example.bif0.ui.components.AboutBifPulseDialog
import com.example.bif0.ui.components.AboutFooterCard
import com.example.bif0.ui.components.AnalyticsBentoGrid
import com.example.bif0.ui.components.ExpressiveRateChart
import com.example.bif0.ui.components.HeroRateCard
import com.example.bif0.ui.components.snapshotHistorySection
import com.example.bif0.ui.theme.BifPulseThemeExtras
import com.example.bif0.ui.theme.ExpressiveShapes

@Composable
fun BifPulseScreen(
    uiState: BifPulseUiState,
    onSelectTradeSide: (TradeSide) -> Unit,
    onSelectTimeframe: (Timeframe) -> Unit,
    onRefresh: () -> Unit,
    onToggleSeedData: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var showAboutDialog by remember { mutableStateOf(false) }

    if (showAboutDialog) {
        AboutBifPulseDialog(onDismiss = { showAboutDialog = false })
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "top_header") {
                ExpressiveTopHeader(
                    isLive = !uiState.isOfflineOrCached && !uiState.isSeedModeActive && uiState.latestSnapshot != null,
                    isSeedModeActive = uiState.isSeedModeActive,
                    onToggleSeedData = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleSeedData()
                    },
                    onOpenAbout = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showAboutDialog = true
                    }
                )
            }

            if (uiState.errorMessage != null) {
                item(key = "error_banner") {
                    AnimatedVisibility(visible = true) {
                        ErrorBannerPill(
                            message = uiState.errorMessage,
                            onRetry = onRefresh,
                            onDismiss = onDismissError
                        )
                    }
                }
            }

            item(key = "hero_rate_card") {
                HeroRateCard(
                    latestSnapshot = uiState.latestSnapshot,
                    analytics = uiState.analytics,
                    selectedSide = uiState.selectedSide,
                    isRefreshing = uiState.isRefreshing,
                    isOfflineOrCached = uiState.isOfflineOrCached,
                    isSeedModeActive = uiState.isSeedModeActive,
                    lastUpdatedRelativeText = uiState.lastUpdatedRelativeText,
                    onSelectSide = onSelectTradeSide,
                    onRefresh = onRefresh
                )
            }

            item(key = "expressive_chart") {
                ExpressiveRateChart(
                    snapshots = uiState.timeframeSnapshots,
                    periodBuckets = uiState.periodBuckets,
                    selectedSide = uiState.selectedSide,
                    selectedTimeframe = uiState.selectedTimeframe,
                    onSelectTimeframe = onSelectTimeframe,
                    onEnableDemoData = {
                        if (!uiState.isSeedModeActive) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleSeedData()
                        }
                    },
                    onRefresh = onRefresh
                )
            }

            item(key = "bento_grid") {
                AnalyticsBentoGrid(
                    analytics = uiState.analytics,
                    timeframe = uiState.selectedTimeframe
                )
            }

            snapshotHistorySection(
                snapshots = uiState.recentSnapshots,
                selectedSide = uiState.selectedSide
            )

            item(key = "about_footer") {
                AboutFooterCard(onOpenAbout = { showAboutDialog = true })
            }
        }
    }
}

@Composable
private fun ExpressiveTopHeader(
    isLive: Boolean,
    isSeedModeActive: Boolean,
    onToggleSeedData: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = BifPulseThemeExtras.extendedColors

    val pulseTransition = rememberInfiniteTransition(label = "LiveStatusPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "LiveDotScale"
    )

    val demoBg by animateColorAsState(
        targetValue = if (isSeedModeActive) colorScheme.primary else colorScheme.surfaceContainerHigh,
        label = "DemoToggleBg"
    )
    val demoFg by animateColorAsState(
        targetValue = if (isSeedModeActive) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
        label = "DemoToggleFg"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "BIF Pulse",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colorScheme.onSurface
                )

                val dotColor = when {
                    isLive -> extendedColors.livePulse
                    isSeedModeActive -> colorScheme.secondary
                    else -> extendedColors.cachedWarning
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(16.dp)
                ) {
                    if (isLive) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .graphicsLayer {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                }
                                .clip(CircleShape)
                                .background(dotColor.copy(alpha = 0.28f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
            Text(
                text = "Binance P2P · Burundi Franc",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenAbout)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "About BIF Pulse",
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Surface(
                shape = ExpressiveShapes.PillShape,
                color = demoBg,
                modifier = Modifier
                    .clip(ExpressiveShapes.PillShape)
                    .clickable(onClick = onToggleSeedData)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = demoFg,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isSeedModeActive) "Demo On" else "Demo Data",
                        style = MaterialTheme.typography.labelLarge,
                        color = demoFg
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorBannerPill(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colorScheme.errorContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = colorScheme.onErrorContainer,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onErrorContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = ExpressiveShapes.PillShape,
                color = colorScheme.error,
                modifier = Modifier
                    .clip(ExpressiveShapes.PillShape)
                    .clickable(onClick = onRetry)
            ) {
                Text(
                    text = "Retry",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onError,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.width(2.dp))
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss error",
                    tint = colorScheme.onErrorContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
