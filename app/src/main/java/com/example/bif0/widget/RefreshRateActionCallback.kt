package com.example.bif0.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.example.bif0.BifPulseApp

/**
 * Glance action callback triggered by tapping the refresh button on the home screen widget.
 * Fetches the latest Binance P2P USDT/BIF snapshot and updates all placed widgets.
 */
class RefreshRateActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        try {
            BifPulseApp.from(context).container.repository.refreshLiveRate()
        } finally {
            BifPulseWidget.updateAllWidgets(context)
        }
    }
}
