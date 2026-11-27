package com.example.bif0.domain

import com.example.bif0.domain.model.RateSnapshot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin

object SampleDataGenerator {

    private const val HOUR_MILLIS = 3_600_000L
    private const val TOTAL_HOURS = 720.0

    /**
     * Generates a deterministic 30-day USDT/BIF history (~96 snapshots) with dense hourly
     * coverage for the last 24h, 6-hour intervals across days 2-7, and 12-hour intervals
     * across days 8-30.
     */
    fun generateSeedSnapshots(nowMillis: Long = System.currentTimeMillis()): List<RateSnapshot> {
        val hoursAgoSchedule = buildList {
            for (h in 720 downTo 180 step 12) add(h)
            for (h in 174 downTo 30 step 6) add(h)
            for (h in 24 downTo 0 step 1) add(h)
        }

        return hoursAgoSchedule.mapIndexed { index, hoursAgo ->
            val progress = (TOTAL_HOURS - hoursAgo) / TOTAL_HOURS
            val rawSell = 7180.0 +
                62.0 * sin(progress * 2.0 * PI * 1.35 + 0.4) +
                26.0 * cos(progress * 2.0 * PI * 4.2) +
                14.0 * sin(progress * 2.0 * PI * 11.0)
            val spreadRatio = 0.0210 +
                0.0040 * sin(progress * 2.0 * PI * 3.1 + 1.1) +
                0.0012 * cos(progress * 2.0 * PI * 8.5)

            val sellRate = roundToOneDecimal(rawSell)
            val buyRate = roundToOneDecimal(rawSell * (1.0 + spreadRatio))
            val (spreadBif, spreadPercent) = AnalyticsCalculator.computeSpread(buyRate, sellRate)

            RateSnapshot(
                id = 0L,
                timestampMillis = nowMillis - hoursAgo * HOUR_MILLIS,
                buyRate = buyRate,
                sellRate = sellRate,
                spreadBif = roundToOneDecimal(spreadBif),
                spreadPercent = spreadPercent,
                buyAdCount = 6 + ((index * 3 + 1) % 5),
                sellAdCount = 6 + ((index * 7 + 2) % 5),
                isSeeded = true
            )
        }
    }

    private fun roundToOneDecimal(value: Double): Double =
        (value * 10.0).roundToLong() / 10.0
}
