package com.example.bif0.domain

import com.example.bif0.domain.model.PeriodBucket
import com.example.bif0.domain.model.RateAnalytics
import com.example.bif0.domain.model.RateSnapshot
import com.example.bif0.domain.model.Timeframe
import com.example.bif0.domain.model.TradeSide
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object AnalyticsCalculator {

    private val dayShortFormatter = DateTimeFormatter.ofPattern("EEE", Locale.US)
    private val dayLongFormatter = DateTimeFormatter.ofPattern("EEE · MMM d", Locale.US)
    private val hourFormatter = DateTimeFormatter.ofPattern("HH", Locale.US)
    private val hourMinuteFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    /**
     * Filters positive finite prices, takes up to the first 5 listings, sorts ascending,
     * and returns the median (or null if no valid prices exist).
     */
    fun computeMedianTopFive(prices: List<Double>): Double? {
        val validTopFive = prices
            .filter { it > 0.0 && it.isFinite() }
            .take(5)
            .sorted()
        if (validTopFive.isEmpty()) return null
        val mid = validTopFive.size / 2
        return if (validTopFive.size % 2 == 1) {
            validTopFive[mid]
        } else {
            (validTopFive[mid - 1] + validTopFive[mid]) / 2.0
        }
    }

    /**
     * Computes absolute BIF spread and percentage spread relative to the sell rate.
     */
    fun computeSpread(buyRate: Double, sellRate: Double): Pair<Double, Double> {
        val spreadBif = buyRate - sellRate
        val spreadPercent = if (sellRate > 0.0) {
            ((buyRate - sellRate) / sellRate) * 100.0
        } else {
            0.0
        }
        return spreadBif to spreadPercent
    }

    /**
     * Computes summary analytics for [snapshots] ordered chronologically on [side].
     */
    fun computeAnalytics(snapshots: List<RateSnapshot>, side: TradeSide): RateAnalytics? {
        if (snapshots.isEmpty()) return null
        val sorted = snapshots.sortedBy { it.timestampMillis }
        val rates = sorted.map { it.rateFor(side) }
        val latest = sorted.last()
        val periodStartRate = rates.first()
        val currentRate = rates.last()
        val changeBif = currentRate - periodStartRate
        val changePercent = if (periodStartRate > 0.0) {
            ((currentRate - periodStartRate) / periodStartRate) * 100.0
        } else {
            0.0
        }
        return RateAnalytics(
            currentRate = currentRate,
            periodStartRate = periodStartRate,
            changeBif = changeBif,
            changePercent = changePercent,
            periodHigh = rates.max(),
            periodLow = rates.min(),
            averageRate = rates.average(),
            spreadBif = latest.spreadBif,
            spreadPercent = latest.spreadPercent,
            snapshotCount = sorted.size
        )
    }

    /**
     * Aggregates [snapshots] into comparative period buckets so users can spot which
     * 4-hour block in a day (1D), weekday in a week (1W), or week in the last 4 weeks (1M) is up.
     */
    fun computePeriodBuckets(
        snapshots: List<RateSnapshot>,
        timeframe: Timeframe,
        side: TradeSide,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<PeriodBucket> {
        val rawRanges: List<BucketSpec> = when (timeframe) {
            Timeframe.DAY_1 -> {
                val blockMillis = 4L * 3_600_000L
                val startOfWindow = nowMillis - 6L * blockMillis
                (0 until 6).map { idx ->
                    val start = startOfWindow + idx * blockMillis
                    val end = start + blockMillis
                    val startZoned = Instant.ofEpochMilli(start).atZone(zoneId)
                    val endZoned = Instant.ofEpochMilli(end).atZone(zoneId)
                    BucketSpec(
                        label = "${hourMinuteFormatter.format(startZoned)}–${hourMinuteFormatter.format(endZoned)}",
                        shortLabel = "${hourFormatter.format(startZoned)}h",
                        startMillis = start,
                        endMillis = end
                    )
                }
            }
            Timeframe.WEEK_1 -> {
                val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
                (6 downTo 0).map { daysBack ->
                    val date = today.minusDays(daysBack.toLong())
                    val start = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
                    val end = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
                    BucketSpec(
                        label = dayLongFormatter.format(date),
                        shortLabel = dayShortFormatter.format(date),
                        startMillis = start,
                        endMillis = end
                    )
                }
            }
            Timeframe.MONTH_1 -> {
                val weekMillis = 7L * 86_400_000L
                val startOfWindow = nowMillis - 4L * weekMillis
                (0 until 4).map { idx ->
                    val start = startOfWindow + idx * weekMillis
                    val end = start + weekMillis
                    val weeksAgo = 3 - idx
                    val weekLabel = if (weeksAgo == 0) "This week" else "-$weeksAgo week"
                    BucketSpec(
                        label = weekLabel,
                        shortLabel = weekLabel,
                        startMillis = start,
                        endMillis = end
                    )
                }
            }
        }

        val lastIdx = rawRanges.lastIndex
        var prevNonEmptyAvg: Double? = null
        val preliminary = rawRanges.mapIndexed { idx, spec ->
            val bucketSnapshots = snapshots.filter { snap ->
                val ts = snap.timestampMillis
                if (idx == lastIdx) {
                    ts in spec.startMillis..spec.endMillis
                } else {
                    ts >= spec.startMillis && ts < spec.endMillis
                }
            }
            if (bucketSnapshots.isEmpty()) {
                PeriodBucket(
                    label = spec.label,
                    shortLabel = spec.shortLabel,
                    startMillis = spec.startMillis,
                    endMillis = spec.endMillis,
                    averageRate = null,
                    highRate = null,
                    lowRate = null,
                    changePercentVsPrev = null,
                    snapshotCount = 0,
                    isPeak = false
                )
            } else {
                val rates = bucketSnapshots.map { it.rateFor(side) }
                val avg = rates.average()
                val changeVsPrev = prevNonEmptyAvg?.let { prev ->
                    if (prev > 0.0) ((avg - prev) / prev) * 100.0 else 0.0
                }
                prevNonEmptyAvg = avg
                PeriodBucket(
                    label = spec.label,
                    shortLabel = spec.shortLabel,
                    startMillis = spec.startMillis,
                    endMillis = spec.endMillis,
                    averageRate = avg,
                    highRate = rates.max(),
                    lowRate = rates.min(),
                    changePercentVsPrev = changeVsPrev,
                    snapshotCount = bucketSnapshots.size,
                    isPeak = false
                )
            }
        }

        val maxAvg = preliminary.mapNotNull { it.averageRate }.maxOrNull()
        val peakIndex = if (maxAvg != null) {
            preliminary.indexOfLast { it.averageRate == maxAvg }
        } else {
            -1
        }
        return preliminary.mapIndexed { index, bucket ->
            if (index == peakIndex) bucket.copy(isPeak = true) else bucket
        }
    }

    private data class BucketSpec(
        val label: String,
        val shortLabel: String,
        val startMillis: Long,
        val endMillis: Long
    )
}
