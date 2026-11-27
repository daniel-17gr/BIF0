package com.example.bif0

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
                val viewModel: BifPulseViewModel = viewModel(
                    factory = BifPulseViewModel.factory(application)
                )
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                BifPulseScreen(
                    uiState = uiState,
                    onSelectTradeSide = viewModel::selectTradeSide,
                    onSelectTimeframe = viewModel::selectTimeframe,
                    onRefresh = viewModel::refresh,
                    onToggleSeedData = viewModel::toggleSeedData,
                    onDismissError = viewModel::dismissError
                )
            }
        }
    }
}
