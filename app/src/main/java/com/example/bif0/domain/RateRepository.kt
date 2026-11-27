package com.example.bif0.domain

import com.example.bif0.domain.model.RateSnapshot
import com.example.bif0.domain.model.RefreshResult
import kotlinx.coroutines.flow.Flow

interface RateRepository {
    fun observeLatestSnapshot(): Flow<RateSnapshot?>
    fun observeSnapshotsSince(sinceMillis: Long): Flow<List<RateSnapshot>>
    fun observeRecentSnapshots(limit: Int = 25): Flow<List<RateSnapshot>>
    fun observeSeedModeActive(): Flow<Boolean>
    suspend fun refreshLiveRate(): RefreshResult
    suspend fun getLatestSnapshotOnce(): RateSnapshot?
    suspend fun getSnapshotsSinceOnce(sinceMillis: Long): List<RateSnapshot>
    suspend fun setSeedDataEnabled(enabled: Boolean)
}
