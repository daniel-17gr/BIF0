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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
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

    private val tickerFlow: Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(30_000L)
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
        repository.observeRecentSnapshots(25),
        repository.observeSeedModeActive()
    ) { latest, timeframeSnapshots, recentSnapshots, seedActive ->
        RepoDataBundle(
            latestSnapshot = latest,
            timeframeSnapshots = timeframeSnapshots,
            recentSnapshots = recentSnapshots,
            isSeedModeActive = seedActive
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
            isSeedModeActive = repo.isSeedModeActive,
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
            val existing = repository.getLatestSnapshotOnce()
            refreshInternal(showSpinner = existing == null, surfaceErrorBanner = existing == null)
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

    fun toggleSeedData() {
        viewModelScope.launch {
            val nextEnabled = !uiState.value.isSeedModeActive
            repository.setSeedDataEnabled(nextEnabled)
            queryAnchorMillisFlow.value = System.currentTimeMillis()
            if (nextEnabled) {
                errorMessageFlow.value = null
                isOfflineOrCachedFlow.value = false
            }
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
        val recentSnapshots: List<RateSnapshot>,
        val isSeedModeActive: Boolean
    )

    private data class ControlBundle(
        val selectedSide: TradeSide,
        val selectedTimeframe: Timeframe,
        val isRefreshing: Boolean,
        val errorMessage: String?,
        val isOfflineOrCached: Boolean
    )

    companion object {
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
