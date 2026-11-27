package com.example.bif0

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bif0.ui.BifPulseScreen
import com.example.bif0.ui.BifPulseViewModel
import com.example.bif0.ui.theme.BifPulseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BifPulseTheme {
                val context = LocalContext.current
                val viewModel: BifPulseViewModel = viewModel(
                    factory = BifPulseViewModel.factory(application)
                )
                val lifecycleOwner = LocalLifecycleOwner.current
                LaunchedEffect(lifecycleOwner, viewModel) {
                    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        viewModel.runWhileVisibleAutoRefresh()
                    }
                }

                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                BifPulseScreen(
                    uiState = uiState,
                    onSelectTradeSide = viewModel::selectTradeSide,
                    onSelectTimeframe = viewModel::selectTimeframe,
                    onRefresh = viewModel::refresh,
                    onDismissError = viewModel::dismissError,
                    onCheckForUpdate = { viewModel.checkForUpdate(force = true) },
                    onDownloadUpdate = { viewModel.downloadAndInstallUpdate(context) },
                    onInstallUpdate = { viewModel.installDownloadedUpdate(context) },
                    onDismissUpdate = viewModel::dismissUpdateBanner
                )
            }
        }
    }
}
