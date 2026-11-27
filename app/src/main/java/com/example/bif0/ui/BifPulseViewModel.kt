package com.example.bif0.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bif0.BifPulseApp
import com.example.bif0.domain.AnalyticsCalculator
import com.example.bif0.domain.RateRepository
import com.example.bif0.domain.model.RateAnalytics
import com.example.bif0.domain.model.RateSnapshot
import com.example.bif0.domain.model.RefreshResult
import com.example.bif0.domain.model.Timeframe
import com.example.bif0.domain.model.TradeSide
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class BifPulseViewModel(
    private val repository: RateRepository
) : ViewModel() {

    private val selectedSideFlow = MutableStateFlow(TradeSide.BUY)
    private val selectedTimeframeFlow = MutableStateFlow(Timeframe.DAY_1)
    private val queryAnchorMillisFlow = MutableStateFlow(System.currentTimeMillis())
    private val isRefreshingFlow = MutableStateFlow(false)
    private val errorMessageFlow = MutableStateFlow<String?>(null)
    private val isOfflineOrCachedFlow = MutableStateFlow(false)

    // Ticks once a minute only while the UI is actively subscribed (SharingStarted.WhileSubscribed).
    private val tickerFlow: Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(60_000L)
        }
    }

    private val timeframeSnapshotsFlow: Flow<List<RateSnapshot>> = combine(
        selectedTimeframeFlow,
        queryAnchorMillisFlow
    ) { timeframe, anchorMillis ->
        anchorMillis - timeframe.durationMillis
    }.flatMapLatest { sinceMillis ->
        repository.observeSnapshotsSince(sinceMillis)
    }

    private val repoBundleFlow = combine(
        repository.observeLatestSnapshot(),
        timeframeSnapshotsFlow,
        repository.observeRecentSnapshots(25)
    ) { latest, timeframeSnapshots, recentSnapshots ->
        RepoDataBundle(
            latestSnapshot = latest,
            timeframeSnapshots = timeframeSnapshots,
            recentSnapshots = recentSnapshots
        )
    }

    private val controlBundleFlow = combine(
        selectedSideFlow,
        selectedTimeframeFlow,
        isRefreshingFlow,
        errorMessageFlow,
        isOfflineOrCachedFlow
    ) { side, timeframe, refreshing, error, offline ->
        ControlBundle(
            selectedSide = side,
            selectedTimeframe = timeframe,
            isRefreshing = refreshing,
            errorMessage = error,
            isOfflineOrCached = offline
        )
    }

    val uiState: StateFlow<BifPulseUiState> = combine(
        repoBundleFlow,
        controlBundleFlow,
        tickerFlow
    ) { repo, controls, nowMillis ->
        val sortedTimeframe = repo.timeframeSnapshots.sortedBy { it.timestampMillis }
        val analytics: RateAnalytics? = AnalyticsCalculator.computeAnalytics(
            snapshots = sortedTimeframe,
            side = controls.selectedSide
        )
        val periodBuckets = AnalyticsCalculator.computePeriodBuckets(
            snapshots = sortedTimeframe,
            timeframe = controls.selectedTimeframe,
            side = controls.selectedSide,
            nowMillis = nowMillis
        )
        BifPulseUiState(
            latestSnapshot = repo.latestSnapshot,
            timeframeSnapshots = sortedTimeframe,
            periodBuckets = periodBuckets,
            recentSnapshots = repo.recentSnapshots,
            selectedSide = controls.selectedSide,
            selectedTimeframe = controls.selectedTimeframe,
            analytics = analytics,
            isRefreshing = controls.isRefreshing,
            errorMessage = controls.errorMessage,
            isOfflineOrCached = controls.isOfflineOrCached,
            lastUpdatedRelativeText = formatRelativeTime(
                timestampMillis = repo.latestSnapshot?.timestampMillis,
                nowMillis = nowMillis
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = BifPulseUiState()
    )

    init {
        viewModelScope.launch {
            repository.setSeedDataEnabled(false)
        }
    }

    /**
     * Runs only while the Activity is in STARTED state (stopped automatically in background)
     * to avoid wasting battery when the app is not visible.
     */
    suspend fun runWhileVisibleAutoRefresh() {
        val existing = repository.getLatestSnapshotOnce()
        val now = System.currentTimeMillis()
        if (existing == null || (now - existing.timestampMillis) >= STALE_THRESHOLD_MS) {
            refreshInternal(showSpinner = existing == null, surfaceErrorBanner = existing == null)
        }
        while (currentCoroutineContext().isActive) {
            delay(VISIBLE_AUTO_REFRESH_INTERVAL_MS)
            if (!isRefreshingFlow.value) {
                refreshInternal(showSpinner = false, surfaceErrorBanner = false)
            }
        }
    }

    fun selectTimeframe(timeframe: Timeframe) {
        selectedTimeframeFlow.value = timeframe
        queryAnchorMillisFlow.value = System.currentTimeMillis()
    }

    fun selectTradeSide(side: TradeSide) {
        selectedSideFlow.value = side
    }

    fun refresh() {
        if (isRefreshingFlow.value) return
        viewModelScope.launch {
            refreshInternal(showSpinner = true, surfaceErrorBanner = true)
        }
    }

    fun dismissError() {
        errorMessageFlow.value = null
    }

    private suspend fun refreshInternal(showSpinner: Boolean, surfaceErrorBanner: Boolean) {
        if (showSpinner) {
            isRefreshingFlow.value = true
        }
        try {
            when (val result = repository.refreshLiveRate()) {
                is RefreshResult.Success -> {
                    queryAnchorMillisFlow.value = System.currentTimeMillis()
                    errorMessageFlow.value = null
                    isOfflineOrCachedFlow.value = false
                }
                is RefreshResult.Error -> {
                    isOfflineOrCachedFlow.value = result.cachedSnapshot != null
                    if (surfaceErrorBanner || result.cachedSnapshot == null) {
                        errorMessageFlow.value = result.message
                    }
                }
            }
        } finally {
            if (showSpinner) {
                isRefreshingFlow.value = false
            }
        }
    }

    private data class RepoDataBundle(
        val latestSnapshot: RateSnapshot?,
        val timeframeSnapshots: List<RateSnapshot>,
        val recentSnapshots: List<RateSnapshot>
    )

    private data class ControlBundle(
        val selectedSide: TradeSide,
        val selectedTimeframe: Timeframe,
        val isRefreshing: Boolean,
        val errorMessage: String?,
        val isOfflineOrCached: Boolean
    )

    companion object {
        private const val STALE_THRESHOLD_MS = 60_000L
        private const val VISIBLE_AUTO_REFRESH_INTERVAL_MS = 180_000L

        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(BifPulseViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    val repository = BifPulseApp.from(application).container.repository
                    return BifPulseViewModel(repository) as T
                }
            }
    }
}
