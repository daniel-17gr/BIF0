package com.example.bif0.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Schedules periodic and on-demand background syncs for live USDT/BIF rates via WorkManager.
 */
class RateSyncScheduler(
    private val context: Context,
) {

    /**
     * Enqueues a unique 15-minute periodic sync constrained to an active network connection.
     */
    fun schedulePeriodicSync() {
        val constraints = connectedConstraints()
        val request = PeriodicWorkRequestBuilder<RateSyncWorker>(
            REPEAT_INTERVAL_MINUTES,
            TimeUnit.MINUTES,
        )
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                BACKOFF_SECONDS,
                TimeUnit.SECONDS,
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    /**
     * Enqueues an immediate unique one-time sync constrained to an active network connection.
     */
    fun enqueueImmediateSync() {
        val request = OneTimeWorkRequestBuilder<RateSyncWorker>()
            .setConstraints(connectedConstraints())
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    private fun connectedConstraints(): Constraints =
        Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

    private companion object {
        const val PERIODIC_WORK_NAME = "bif_pulse_periodic_rate_sync"
        const val IMMEDIATE_WORK_NAME = "bif_pulse_immediate_rate_sync"
        const val REPEAT_INTERVAL_MINUTES = 15L
        const val BACKOFF_SECONDS = 30L
    }
}
