package com.example.bif0

import com.example.bif0.domain.AnalyticsCalculator
import com.example.bif0.domain.SampleDataGenerator
import com.example.bif0.domain.VersionComparator
import com.example.bif0.domain.model.RateSnapshot
import com.example.bif0.domain.model.Timeframe
import com.example.bif0.domain.model.TradeSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsAndMedianTest {

    @Test
    fun computeMedianTopFive_oddCount_returnsMiddleElement() {
        val result = AnalyticsCalculator.computeMedianTopFive(
            listOf(7320.0, 7250.0, 7290.0),
        )
        assertNotNull(result)
        assertEquals(7290.0, result!!, 1e-6)
    }

    @Test
    fun computeMedianTopFive_evenCount_returnsMeanOfMiddleTwo() {
        val result = AnalyticsCalculator.computeMedianTopFive(
            listOf(7400.0, 7200.0, 7300.0, 7240.0),
        )
        // Sorted: [7200.0, 7240.0, 7300.0, 7400.0] -> (7240 + 7300) / 2 = 7270.0
        assertNotNull(result)
        assertEquals(7270.0, result!!, 1e-6)
    }

    @Test
    fun computeMedianTopFive_moreThanFiveElements_ignoresSixthAndBeyond() {
        val result = AnalyticsCalculator.computeMedianTopFive(
            listOf(7210.0, 7220.0, 7230.0, 7240.0, 7250.0, 99999.0, 120000.0),
        )
        // Only first 5 valid elements considered: [7210, 7220, 7230, 7240, 7250] -> 7230.0
        assertNotNull(result)
        assertEquals(7230.0, result!!, 1e-6)
    }

    @Test
    fun computeMedianTopFive_filtersNonPositiveAndNonFiniteValuesBeforeTakingFive() {
        val result = AnalyticsCalculator.computeMedianTopFive(
            listOf(
                -500.0,
                0.0,
                Double.NaN,
                Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY,
                7300.0,
                7100.0,
                7200.0,
                7500.0,
                7400.0,
                25000.0, // 6th valid value -> must be ignored
            ),
        )
        // Valid first 5: [7100, 7200, 7300, 7400, 7500] -> 7300.0
        assertNotNull(result)
        assertEquals(7300.0, result!!, 1e-6)
    }

    @Test
    fun computeMedianTopFive_emptyOrAllInvalid_returnsNull() {
        assertNull(AnalyticsCalculator.computeMedianTopFive(emptyList()))
        assertNull(
            AnalyticsCalculator.computeMedianTopFive(
                listOf(0.0, -10.0, Double.NaN, Double.POSITIVE_INFINITY),
            ),
        )
    }

    @Test
    fun computeSpread_computesBifAndPercentAccurately() {
        val (spreadBif, spreadPercent) = AnalyticsCalculator.computeSpread(
            buyRate = 7350.0,
            sellRate = 7200.0,
        )
        assertEquals(150.0, spreadBif, 1e-6)
        assertEquals((150.0 / 7200.0) * 100.0, spreadPercent, 1e-6)
    }

    @Test
    fun computeSpread_zeroOrNegativeSellRate_returnsZeroPercent() {
        val (spreadBif, spreadPercent) = AnalyticsCalculator.computeSpread(
            buyRate = 7300.0,
            sellRate = 0.0,
        )
        assertEquals(7300.0, spreadBif, 1e-6)
        assertEquals(0.0, spreadPercent, 1e-6)
    }

    @Test
    fun computeAnalytics_emptySnapshots_returnsNull() {
        assertNull(AnalyticsCalculator.computeAnalytics(emptyList(), TradeSide.BUY))
        assertNull(AnalyticsCalculator.computeAnalytics(emptyList(), TradeSide.SELL))
    }

    @Test
    fun computeAnalytics_sortsByTimestampAndComputesBuyVsSellCorrectly() {
        val snapshots = listOf(
            snapshot(ts = 3_000L, buy = 7350.0, sell = 7200.0),
            snapshot(ts = 1_000L, buy = 7250.0, sell = 7100.0),
            snapshot(ts = 2_000L, buy = 7400.0, sell = 7250.0),
        )

        val buyAnalytics = AnalyticsCalculator.computeAnalytics(snapshots, TradeSide.BUY)
        assertNotNull(buyAnalytics)
        buyAnalytics!!
        assertEquals(7350.0, buyAnalytics.currentRate, 1e-6)
        assertEquals(7250.0, buyAnalytics.periodStartRate, 1e-6)
        assertEquals(100.0, buyAnalytics.changeBif, 1e-6)
        assertEquals((100.0 / 7250.0) * 100.0, buyAnalytics.changePercent, 1e-6)
        assertEquals(7400.0, buyAnalytics.periodHigh, 1e-6)
        assertEquals(7250.0, buyAnalytics.periodLow, 1e-6)
        assertEquals((7250.0 + 7400.0 + 7350.0) / 3.0, buyAnalytics.averageRate, 1e-6)
        assertEquals(150.0, buyAnalytics.spreadBif, 1e-6)
        assertEquals((150.0 / 7200.0) * 100.0, buyAnalytics.spreadPercent, 1e-6)
        assertEquals(3, buyAnalytics.snapshotCount)

        val sellAnalytics = AnalyticsCalculator.computeAnalytics(snapshots, TradeSide.SELL)
        assertNotNull(sellAnalytics)
        sellAnalytics!!
        assertEquals(7200.0, sellAnalytics.currentRate, 1e-6)
        assertEquals(7100.0, sellAnalytics.periodStartRate, 1e-6)
        assertEquals(100.0, sellAnalytics.changeBif, 1e-6)
        assertEquals((100.0 / 7100.0) * 100.0, sellAnalytics.changePercent, 1e-6)
        assertEquals(7250.0, sellAnalytics.periodHigh, 1e-6)
        assertEquals(7100.0, sellAnalytics.periodLow, 1e-6)
        assertEquals((7100.0 + 7250.0 + 7200.0) / 3.0, sellAnalytics.averageRate, 1e-6)
    }

    @Test
    fun computeAnalytics_acrossTimeframes1D1W1M_hasConsistentBoundsAndCounts() {
        val fixedNow = 1_760_000_000_000L
        val allSnapshots = SampleDataGenerator.generateSeedSnapshots(fixedNow)

        val daySnapshots = allSnapshots.filter {
            it.timestampMillis >= fixedNow - Timeframe.DAY_1.durationMillis
        }
        val weekSnapshots = allSnapshots.filter {
            it.timestampMillis >= fixedNow - Timeframe.WEEK_1.durationMillis
        }
        val monthSnapshots = allSnapshots.filter {
            it.timestampMillis >= fixedNow - Timeframe.MONTH_1.durationMillis
        }

        assertTrue(daySnapshots.size >= 10)
        assertTrue(weekSnapshots.size > daySnapshots.size)
        assertTrue(monthSnapshots.size >= weekSnapshots.size)

        listOf(daySnapshots, weekSnapshots, monthSnapshots).forEach { slice ->
            for (side in TradeSide.entries) {
                val analytics = AnalyticsCalculator.computeAnalytics(slice, side)
                assertNotNull(analytics)
                analytics!!
                assertEquals(slice.size, analytics.snapshotCount)
                assertTrue(analytics.periodHigh >= analytics.periodLow)
                assertTrue(analytics.averageRate in analytics.periodLow..analytics.periodHigh)
                assertTrue(analytics.currentRate in analytics.periodLow..analytics.periodHigh)
                assertEquals(
                    analytics.currentRate - analytics.periodStartRate,
                    analytics.changeBif,
                    1e-6,
                )
            }
        }
    }

    @Test
    fun sampleDataGenerator_isDeterministicSortedAndWithinRealisticRange() {
        val fixedNow = 1_760_000_000_000L
        val firstRun = SampleDataGenerator.generateSeedSnapshots(fixedNow)
        val secondRun = SampleDataGenerator.generateSeedSnapshots(fixedNow)

        assertEquals(firstRun, secondRun)
        assertTrue("Expected at least 60 seed snapshots, got ${firstRun.size}", firstRun.size >= 60)

        var previousTimestamp = Long.MIN_VALUE
        firstRun.forEach { snap ->
            assertTrue("Snapshots must be sorted ascending", snap.timestampMillis > previousTimestamp)
            previousTimestamp = snap.timestampMillis

            assertTrue(snap.timestampMillis <= fixedNow)
            assertTrue(snap.timestampMillis >= fixedNow - Timeframe.MONTH_1.durationMillis)
            assertTrue(snap.isSeeded)
            assertTrue("buyRate=${snap.buyRate} out of range", snap.buyRate in 7_000.0..7_550.0)
            assertTrue("sellRate=${snap.sellRate} out of range", snap.sellRate in 6_800.0..7_500.0)
            assertTrue("Expected buyRate > sellRate", snap.buyRate > snap.sellRate)
            assertTrue(snap.buyAdCount in 6..10)
            assertTrue(snap.sellAdCount in 6..10)

            val (expectedSpreadBif, expectedSpreadPct) =
                AnalyticsCalculator.computeSpread(snap.buyRate, snap.sellRate)
            assertEquals(expectedSpreadBif, snap.spreadBif, 1e-6)
            assertEquals(expectedSpreadPct, snap.spreadPercent, 1e-6)
        }
    }

    @Test
    fun computePeriodBuckets_produces6For1D_7For1W_4For1M_andFlagsPeak() {
        val fixedNow = 1_760_000_000_000L
        val allSnapshots = SampleDataGenerator.generateSeedSnapshots(fixedNow)
        val zone = java.time.ZoneOffset.UTC

        val dayBuckets = AnalyticsCalculator.computePeriodBuckets(
            snapshots = allSnapshots,
            timeframe = Timeframe.DAY_1,
            side = TradeSide.BUY,
            nowMillis = fixedNow,
            zoneId = zone
        )
        assertEquals(6, dayBuckets.size)
        assertEquals(1, dayBuckets.count { it.isPeak })

        val weekBuckets = AnalyticsCalculator.computePeriodBuckets(
            snapshots = allSnapshots,
            timeframe = Timeframe.WEEK_1,
            side = TradeSide.BUY,
            nowMillis = fixedNow,
            zoneId = zone
        )
        assertEquals(7, weekBuckets.size)
        assertEquals(1, weekBuckets.count { it.isPeak })
        assertTrue(weekBuckets.all { it.snapshotCount > 0 })

        val monthBuckets = AnalyticsCalculator.computePeriodBuckets(
            snapshots = allSnapshots,
            timeframe = Timeframe.MONTH_1,
            side = TradeSide.SELL,
            nowMillis = fixedNow,
            zoneId = zone
        )
        assertEquals(4, monthBuckets.size)
        assertEquals(1, monthBuckets.count { it.isPeak })
        assertEquals(listOf("-3 week", "-2 week", "-1 week", "This week"), monthBuckets.map { it.shortLabel })
        assertNull(monthBuckets.first().changePercentVsPrev)
        assertNotNull(monthBuckets[1].changePercentVsPrev)
    }

    @Test
    fun versionComparator_handlesSemanticVersionsAndPrefixes() {
        assertTrue(VersionComparator.isNewer("v1.0.3", "1.0.2"))
        assertTrue(VersionComparator.isNewer("1.1.0", "1.0.9"))
        assertTrue(VersionComparator.isNewer("v2.0", "1.9.9"))
        assertFalse(VersionComparator.isNewer("v1.0.2", "1.0.2"))
        assertFalse(VersionComparator.isNewer("1.0.1", "1.0.2"))
        assertFalse(VersionComparator.isNewer("1.0.2-beta", "1.0.2"))
    }

    private fun snapshot(ts: Long, buy: Double, sell: Double): RateSnapshot {
        val (spreadBif, spreadPercent) = AnalyticsCalculator.computeSpread(buy, sell)
        return RateSnapshot(
            timestampMillis = ts,
            buyRate = buy,
            sellRate = sell,
            spreadBif = spreadBif,
            spreadPercent = spreadPercent,
            buyAdCount = 8,
            sellAdCount = 8,
            isSeeded = false,
        )
    }
}
