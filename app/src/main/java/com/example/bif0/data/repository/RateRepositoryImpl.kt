package com.example.bif0.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.bif0.data.local.BifPulseDatabase
import com.example.bif0.data.local.RateSnapshotDao
import com.example.bif0.data.local.RateSnapshotEntity
import com.example.bif0.data.local.toEntity
import com.example.bif0.data.remote.BinanceP2pApi
import com.example.bif0.data.remote.BinanceP2pSearchRequest
import com.example.bif0.data.remote.BinanceP2pSearchResponse
import com.example.bif0.domain.AnalyticsCalculator
import com.example.bif0.domain.RateRepository
import com.example.bif0.domain.SampleDataGenerator
import com.example.bif0.domain.model.RateSnapshot
import com.example.bif0.domain.model.RefreshResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.math.abs

/**
 * Default [RateRepository] backed by Binance P2P network calls and local Room persistence.
 */
class RateRepositoryImpl(
    private val api: BinanceP2pApi,
    private val database: BifPulseDatabase,
    private val dao: RateSnapshotDao,
    private val onWidgetUpdate: suspend () -> Unit,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
) : RateRepository {

    override fun observeLatestSnapshot(): Flow<RateSnapshot?> =
        dao.observeLatestSnapshot().map { it?.toDomain() }

    override fun observeSnapshotsSince(sinceMillis: Long): Flow<List<RateSnapshot>> =
        dao.observeSnapshotsSince(sinceMillis).map { list -> list.map { it.toDomain() } }

    override fun observeRecentSnapshots(limit: Int): Flow<List<RateSnapshot>> =
        dao.observeRecentSnapshots(limit).map { list -> list.map { it.toDomain() } }

    override fun observeSeedModeActive(): Flow<Boolean> =
        dao.observeSeededCount()
            .map { count -> count > 0 }
            .distinctUntilChanged()

    override suspend fun getLatestSnapshotOnce(): RateSnapshot? =
        withContext(Dispatchers.IO) {
            dao.getLatestSnapshotOnce()?.toDomain()
        }

    override suspend fun getSnapshotsSinceOnce(sinceMillis: Long): List<RateSnapshot> =
        withContext(Dispatchers.IO) {
            dao.getSnapshotsSinceOnce(sinceMillis).map { it.toDomain() }
        }

    override suspend fun refreshLiveRate(): RefreshResult = withContext(Dispatchers.IO) {
        try {
            val (buyResponse, sellResponse) = coroutineScope {
                val buyDeferred = async {
                    api.searchAds(BinanceP2pSearchRequest(tradeType = TRADE_TYPE_BUY))
                }
                val sellDeferred = async {
                    api.searchAds(BinanceP2pSearchRequest(tradeType = TRADE_TYPE_SELL))
                }
                buyDeferred.await() to sellDeferred.await()
            }

            val buyPrices = extractValidPrices(buyResponse, TRADE_TYPE_BUY)
            val sellPrices = extractValidPrices(sellResponse, TRADE_TYPE_SELL)

            val buyRate = AnalyticsCalculator.computeMedianTopFive(buyPrices)
                ?: throw IllegalStateException("No valid BUY USDT/BIF advertisements available.")
            val sellRate = AnalyticsCalculator.computeMedianTopFive(sellPrices)
                ?: throw IllegalStateException("No valid SELL USDT/BIF advertisements available.")

            val (spreadBif, spreadPercent) = AnalyticsCalculator.computeSpread(
                buyRate = buyRate,
                sellRate = sellRate,
            )

            val now = nowProvider()
            val latest = dao.getLatestSnapshotOnce()
            val isUnchangedRecent = latest != null &&
                !latest.isSeeded &&
                (now - latest.timestampMillis) < DEDUP_WINDOW_MILLIS &&
                abs(latest.buyRate - buyRate) < RATE_CHANGE_EPSILON &&
                abs(latest.sellRate - sellRate) < RATE_CHANGE_EPSILON

            val savedSnapshot = if (isUnchangedRecent && latest != null) {
                dao.touchLatestSnapshot(
                    id = latest.id,
                    timestampMillis = now,
                    buyAdCount = buyPrices.size,
                    sellAdCount = sellPrices.size,
                )
                latest.copy(
                    timestampMillis = now,
                    buyAdCount = buyPrices.size,
                    sellAdCount = sellPrices.size,
                ).toDomain()
            } else {
                val entity = RateSnapshotEntity(
                    timestampMillis = now,
                    buyRate = buyRate,
                    sellRate = sellRate,
                    spreadBif = spreadBif,
                    spreadPercent = spreadPercent,
                    buyAdCount = buyPrices.size,
                    sellAdCount = sellPrices.size,
                    isSeeded = false,
                )
                val insertedId = database.withTransaction {
                    val id = dao.insert(entity)
                    dao.deleteOlderThan(now - RETENTION_WINDOW_MILLIS)
                    dao.trimToMaxRows(MAX_STORED_ROWS)
                    id
                }
                notifyWidgetsSafely()
                entity.copy(id = insertedId).toDomain()
            }

            RefreshResult.Success(savedSnapshot)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            val cachedSnapshot = runCatching { dao.getLatestSnapshotOnce()?.toDomain() }.getOrNull()
            RefreshResult.Error(
                message = toFriendlyMessage(t),
                cachedSnapshot = cachedSnapshot,
            )
        }
    }

    override suspend fun setSeedDataEnabled(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            if (enabled) {
                val seedEntities = SampleDataGenerator.generateSeedSnapshots(nowProvider())
                    .map { it.toEntity() }
                database.withTransaction {
                    dao.deleteSeeded()
                    dao.insertAll(seedEntities)
                }
            } else {
                dao.deleteSeeded()
            }
            notifyWidgetsSafely()
        }
    }

    private fun extractValidPrices(
        response: BinanceP2pSearchResponse,
        sideLabel: String,
    ): List<Double> {
        if (!response.success && response.code != null && response.code != SUCCESS_CODE) {
            val detail = response.message ?: response.messageDetail ?: "code ${response.code}"
            throw IllegalStateException("Binance P2P $sideLabel request failed ($detail).")
        }
        return response.data
            .mapNotNull { it.adv?.price?.trim()?.toDoubleOrNull() }
            .filter { it > 0.0 && it.isFinite() }
    }

    private suspend fun notifyWidgetsSafely() {
        try {
            onWidgetUpdate()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            // Keep persisted Room updates intact even if the launcher widget host is unavailable.
        }
    }

    private fun toFriendlyMessage(error: Throwable): String = when (error) {
        is UnknownHostException -> "Offline: unable to reach Binance P2P."
        is SocketTimeoutException -> "Binance P2P request timed out."
        is IOException -> "Network error while fetching live USDT/BIF rate."
        is HttpException -> "Binance P2P returned HTTP ${error.code()}."
        is SerializationException -> "Unexpected response format from Binance P2P."
        is IllegalStateException -> error.message ?: "Unable to parse live P2P ads."
        else -> error.localizedMessage ?: "Failed to refresh live USDT/BIF rate."
    }

    companion object {
        private const val TRADE_TYPE_BUY = "BUY"
        private const val TRADE_TYPE_SELL = "SELL"
        private const val SUCCESS_CODE = "000000"
        private const val DEDUP_WINDOW_MILLIS = 10L * 60_000L
        private const val RATE_CHANGE_EPSILON = 0.5
        private const val RETENTION_WINDOW_MILLIS = 45L * 86_400_000L
        private const val MAX_STORED_ROWS = 1500

        /**
         * Builds the default [RateRepository] wired to Binance P2P Retrofit and Room.
         */
        fun create(
            context: Context,
            onWidgetUpdate: suspend () -> Unit,
        ): RateRepository {
            val appContext = context.applicationContext
            val database = BifPulseDatabase.getInstance(appContext)
            return RateRepositoryImpl(
                api = BinanceP2pApi.create(),
                database = database,
                dao = database.rateSnapshotDao(),
                onWidgetUpdate = onWidgetUpdate,
            )
        }
    }
}
