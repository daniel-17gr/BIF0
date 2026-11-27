package com.example.bif0.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.bif0.domain.model.RateSnapshot

/**
 * Room entity storing a single historical or live USDT/BIF P2P rate snapshot.
 */
@Entity(
    tableName = "rate_snapshots",
    indices = [Index(value = ["timestampMillis"])],
)
data class RateSnapshotEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val timestampMillis: Long,
    val buyRate: Double,
    val sellRate: Double,
    val spreadBif: Double,
    val spreadPercent: Double,
    val buyAdCount: Int,
    val sellAdCount: Int,
    val isSeeded: Boolean = false,
) {
    /** Converts this database entity into the domain [RateSnapshot] model. */
    fun toDomain(): RateSnapshot = RateSnapshot(
        id = id,
        timestampMillis = timestampMillis,
        buyRate = buyRate,
        sellRate = sellRate,
        spreadBif = spreadBif,
        spreadPercent = spreadPercent,
        buyAdCount = buyAdCount,
        sellAdCount = sellAdCount,
        isSeeded = isSeeded,
    )
}

/** Converts a domain [RateSnapshot] into a Room [RateSnapshotEntity]. */
fun RateSnapshot.toEntity(): RateSnapshotEntity = RateSnapshotEntity(
    id = id,
    timestampMillis = timestampMillis,
    buyRate = buyRate,
    sellRate = sellRate,
    spreadBif = spreadBif,
    spreadPercent = spreadPercent,
    buyAdCount = buyAdCount,
    sellAdCount = sellAdCount,
    isSeeded = isSeeded,
)
