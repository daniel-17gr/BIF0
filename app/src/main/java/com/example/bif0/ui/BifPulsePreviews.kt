package com.example.bif0.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.bif0.domain.AnalyticsCalculator
import com.example.bif0.domain.SampleDataGenerator
import com.example.bif0.domain.model.Timeframe
import com.example.bif0.domain.model.TradeSide
import com.example.bif0.ui.theme.BifPulseTheme

private fun previewUiState(
    side: TradeSide = TradeSide.BUY,
    timeframe: Timeframe = Timeframe.DAY_1,
    isOfflineOrCached: Boolean = false
): BifPulseUiState {
    val nowMillis = 1_764_260_000_000L
    val allSeeded = SampleDataGenerator.generateSeedSnapshots(nowMillis = nowMillis)
        .sortedBy { it.timestampMillis }
    val cutoff = nowMillis - timeframe.durationMillis
    val timeframeSnapshots = allSeeded.filter { it.timestampMillis >= cutoff }
    val latest = allSeeded.lastOrNull()
    val recent = allSeeded.sortedByDescending { it.timestampMillis }.take(25)
    val analytics = AnalyticsCalculator.computeAnalytics(timeframeSnapshots, side)
    val periodBuckets = AnalyticsCalculator.computePeriodBuckets(
        snapshots = timeframeSnapshots,
        timeframe = timeframe,
        side = side,
        nowMillis = nowMillis
    )

    return BifPulseUiState(
        latestSnapshot = latest,
        timeframeSnapshots = timeframeSnapshots,
        periodBuckets = periodBuckets,
        recentSnapshots = recent,
        selectedSide = side,
        selectedTimeframe = timeframe,
        analytics = analytics,
        isRefreshing = false,
        errorMessage = null,
        isOfflineOrCached = isOfflineOrCached,
        lastUpdatedRelativeText = if (isOfflineOrCached) "12m ago" else "Just now"
    )
}

@Preview(
    name = "BIF Pulse - Light Mode",
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
fun BifPulseScreenLightPreview() {
    BifPulseTheme(darkTheme = false, dynamicColor = false) {
        BifPulseScreen(
            uiState = previewUiState(side = TradeSide.BUY, timeframe = Timeframe.DAY_1),
            onSelectTradeSide = {},
            onSelectTimeframe = {},
            onRefresh = {},
            onDismissError = {},
            onCheckForUpdate = {},
            onDownloadUpdate = {},
            onInstallUpdate = {},
            onDismissUpdate = {}
        )
    }
}

@Preview(
    name = "BIF Pulse - Dark Mode",
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun BifPulseScreenDarkPreview() {
    BifPulseTheme(darkTheme = true, dynamicColor = false) {
        BifPulseScreen(
            uiState = previewUiState(
                side = TradeSide.SELL,
                timeframe = Timeframe.WEEK_1,
                isOfflineOrCached = true
            ),
            onSelectTradeSide = {},
            onSelectTimeframe = {},
            onRefresh = {},
            onDismissError = {},
            onCheckForUpdate = {},
            onDownloadUpdate = {},
            onInstallUpdate = {},
            onDismissUpdate = {}
        )
    }
}
