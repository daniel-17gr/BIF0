package com.example.bif0.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.bif0.BifPulseApp
import com.example.bif0.domain.model.RefreshResult

/**
 * Background WorkManager worker that fetches the latest USDT/BIF P2P rate and persists it.
 */
class RateSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = BifPulseApp.from(applicationContext).container.repository
        return when (repository.refreshLiveRate()) {
            is RefreshResult.Success -> Result.success()
            is RefreshResult.Error -> {
                if (runAttemptCount < MAX_RETRY_ATTEMPTS) {
                    Result.retry()
                } else {
                    Result.failure()
                }
            }
        }
    }

    private companion object {
        const val MAX_RETRY_ATTEMPTS = 3
    }
}
