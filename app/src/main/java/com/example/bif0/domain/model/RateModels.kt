package com.example.bif0.domain.model

enum class TradeSide {
    BUY,
    SELL
}

enum class Timeframe(val label: String, val durationMillis: Long) {
    DAY_1("1D", 86_400_000L),
    WEEK_1("1W", 604_800_000L),
    MONTH_1("1M", 2_592_000_000L)
}

data class RateSnapshot(
    val id: Long = 0L,
    val timestampMillis: Long,
    val buyRate: Double,
    val sellRate: Double,
    val spreadBif: Double,
    val spreadPercent: Double,
    val buyAdCount: Int,
    val sellAdCount: Int,
    val isSeeded: Boolean = false
) {
    fun rateFor(side: TradeSide): Double = when (side) {
        TradeSide.BUY -> buyRate
        TradeSide.SELL -> sellRate
    }

    val totalAdCount: Int get() = buyAdCount + sellAdCount
}

data class RateAnalytics(
    val currentRate: Double,
    val periodStartRate: Double,
    val changeBif: Double,
    val changePercent: Double,
    val periodHigh: Double,
    val periodLow: Double,
    val averageRate: Double,
    val spreadBif: Double,
    val spreadPercent: Double,
    val snapshotCount: Int
)

sealed interface RefreshResult {
    data class Success(val snapshot: RateSnapshot) : RefreshResult
    data class Error(val message: String, val cachedSnapshot: RateSnapshot?) : RefreshResult
}

data class PeriodBucket(
    val label: String,
    val shortLabel: String,
    val startMillis: Long,
    val endMillis: Long,
    val averageRate: Double?,
    val highRate: Double?,
    val lowRate: Double?,
    val changePercentVsPrev: Double?,
    val snapshotCount: Int,
    val isPeak: Boolean = false
)
