package com.example.bif0.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Room database holding cached live and demo USDT/BIF rate snapshots.
 */
@Database(
    entities = [RateSnapshotEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class BifPulseDatabase : RoomDatabase() {

    abstract fun rateSnapshotDao(): RateSnapshotDao

    companion object {
        private const val DATABASE_NAME = "bif_pulse.db"

        @Volatile
        private var instance: BifPulseDatabase? = null

        /** Returns the process-wide singleton [BifPulseDatabase] instance. */
        fun getInstance(context: Context): BifPulseDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BifPulseDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { instance = it }
            }
        }
    }
}
