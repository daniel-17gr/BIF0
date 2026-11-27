package com.example.bif0.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for querying and persisting [RateSnapshotEntity] records.
 */
@Dao
interface RateSnapshotDao {

    @Query("SELECT * FROM rate_snapshots ORDER BY timestampMillis DESC, id DESC LIMIT 1")
    fun observeLatestSnapshot(): Flow<RateSnapshotEntity?>

    @Query("SELECT * FROM rate_snapshots WHERE timestampMillis >= :sinceMillis ORDER BY timestampMillis ASC, id ASC")
    fun observeSnapshotsSince(sinceMillis: Long): Flow<List<RateSnapshotEntity>>

    @Query("SELECT * FROM rate_snapshots ORDER BY timestampMillis DESC, id DESC LIMIT :limit")
    fun observeRecentSnapshots(limit: Int): Flow<List<RateSnapshotEntity>>

    @Query("SELECT COUNT(*) FROM rate_snapshots WHERE isSeeded = 1")
    fun observeSeededCount(): Flow<Int>

    @Query("SELECT * FROM rate_snapshots ORDER BY timestampMillis DESC, id DESC LIMIT 1")
    suspend fun getLatestSnapshotOnce(): RateSnapshotEntity?

    @Query("SELECT * FROM rate_snapshots WHERE timestampMillis >= :sinceMillis ORDER BY timestampMillis ASC, id ASC")
    suspend fun getSnapshotsSinceOnce(sinceMillis: Long): List<RateSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RateSnapshotEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<RateSnapshotEntity>)

    @Query("UPDATE rate_snapshots SET timestampMillis = :timestampMillis, buyAdCount = :buyAdCount, sellAdCount = :sellAdCount WHERE id = :id")
    suspend fun touchLatestSnapshot(id: Long, timestampMillis: Long, buyAdCount: Int, sellAdCount: Int)

    @Query("DELETE FROM rate_snapshots WHERE timestampMillis < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM rate_snapshots WHERE id NOT IN (SELECT id FROM rate_snapshots ORDER BY timestampMillis DESC, id DESC LIMIT :maxRows)")
    suspend fun trimToMaxRows(maxRows: Int)

    @Query("DELETE FROM rate_snapshots WHERE isSeeded = 1")
    suspend fun deleteSeeded()
}
