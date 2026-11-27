package com.example.bif0.widget

import com.example.bif0.domain.model.RateAnalytics
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Shared formatting utilities for both the Glance widget and its Compose previews.
 */
internal object WidgetFormatters {

    fun formatBifRate(rate: Double): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        return formatter.format(kotlin.math.round(rate).toLong())
    }

    fun formatCompactBif(rate: Double): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        return formatter.format(kotlin.math.round(rate).toLong())
    }

    fun formatPercentDelta(changePercent: Double): String {
        val sign = when {
            changePercent > 0.005 -> "+"
            changePercent < -0.005 -> "-"
            else -> ""
        }
        return String.format(Locale.US, "%s%.2f%%", sign, abs(changePercent))
    }

    fun formatDeltaLabel(analytics: RateAnalytics?): String {
        if (analytics == null || analytics.snapshotCount < 2) {
            return "1D · Live"
        }
        val arrow = when {
            analytics.changePercent > 0.005 -> "▲ "
            analytics.changePercent < -0.005 -> "▼ "
            else -> "• "
        }
        return "$arrow${formatPercentDelta(analytics.changePercent)}"
    }

    fun formatTimestamp(timestampMillis: Long?, nowMillis: Long = System.currentTimeMillis()): String {
        if (timestampMillis == null || timestampMillis <= 0L) {
            return "Tap refresh"
        }
        val elapsedMinutes = ((nowMillis - timestampMillis) / 60_000L).coerceAtLeast(0L)
        return when {
            elapsedMinutes < 1L -> "Updated just now"
            elapsedMinutes < 60L -> "Updated ${elapsedMinutes}m ago"
            else -> {
                val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
                "Updated ${timeFormat.format(Date(timestampMillis))}"
            }
        }
    }
}
