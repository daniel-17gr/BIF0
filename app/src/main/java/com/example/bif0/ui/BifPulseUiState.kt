package com.example.bif0.ui

import androidx.compose.runtime.Immutable
import com.example.bif0.data.update.AppUpdateUiState
import com.example.bif0.domain.model.PeriodBucket
import com.example.bif0.domain.model.RateAnalytics
import com.example.bif0.domain.model.RateSnapshot
import com.example.bif0.domain.model.Timeframe
import com.example.bif0.domain.model.TradeSide

@Immutable
data class BifPulseUiState(
    val latestSnapshot: RateSnapshot? = null,
    val timeframeSnapshots: List<RateSnapshot> = emptyList(),
    val periodBuckets: List<PeriodBucket> = emptyList(),
    val recentSnapshots: List<RateSnapshot> = emptyList(),
    val selectedSide: TradeSide = TradeSide.BUY,
    val selectedTimeframe: Timeframe = Timeframe.DAY_1,
    val analytics: RateAnalytics? = null,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val isOfflineOrCached: Boolean = false,
    val lastUpdatedRelativeText: String = "Waiting for data",
    val installedVersion: String = "1.0.3",
    val updateState: AppUpdateUiState = AppUpdateUiState.Idle
) {
    val activeRate: Double?
        get() = latestSnapshot?.rateFor(selectedSide)
}

fun formatRelativeTime(timestampMillis: Long?, nowMillis: Long = System.currentTimeMillis()): String {
    if (timestampMillis == null || timestampMillis <= 0L) return "No data yet"
    val diffMillis = (nowMillis - timestampMillis).coerceAtLeast(0L)
    val seconds = diffMillis / 1_000L
    val minutes = seconds / 60L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        seconds < 45L -> "Just now"
        minutes < 60L -> "${minutes}m ago"
        hours < 24L -> "${hours}h ago"
        else -> "${days}d ago"
    }
}
