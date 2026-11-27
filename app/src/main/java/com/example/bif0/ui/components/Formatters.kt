package com.example.bif0.ui.components

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

internal object RateFormatters {
    private val integerFormat: NumberFormat = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
        isGroupingUsed = true
    }

    private val timeOnlyFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

    private val chartTooltipFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.getDefault())

    private val historyRowFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm · MMM d", Locale.getDefault())

    fun formatBif(value: Double): String = integerFormat.format(value)

    fun formatSignedBif(value: Double): String {
        val rounded = kotlin.math.round(value)
        val sign = when {
            rounded > 0 -> "+"
            rounded < 0 -> "-"
            else -> ""
        }
        return "$sign${integerFormat.format(abs(rounded))} BIF"
    }

    fun formatPercent(value: Double, signed: Boolean = true): String {
        val prefix = when {
            !signed -> ""
            value > 0.005 -> "+"
            value < -0.005 -> "-"
            else -> ""
        }
        return String.format(Locale.US, "%s%.2f%%", prefix, abs(value))
    }

    fun formatClock(timestampMillis: Long): String =
        Instant.ofEpochMilli(timestampMillis)
            .atZone(ZoneId.systemDefault())
            .format(timeOnlyFormatter)

    fun formatChartTooltipTime(timestampMillis: Long): String =
        Instant.ofEpochMilli(timestampMillis)
            .atZone(ZoneId.systemDefault())
            .format(chartTooltipFormatter)

    fun formatHistoryTimestamp(timestampMillis: Long): String =
        Instant.ofEpochMilli(timestampMillis)
            .atZone(ZoneId.systemDefault())
            .format(historyRowFormatter)
}
