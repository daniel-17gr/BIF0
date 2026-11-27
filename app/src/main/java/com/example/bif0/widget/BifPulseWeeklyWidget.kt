package com.example.bif0.widget

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.bif0.BifPulseApp
import com.example.bif0.MainActivity
import com.example.bif0.domain.AnalyticsCalculator
import com.example.bif0.domain.model.PeriodBucket
import com.example.bif0.domain.model.RateSnapshot
import com.example.bif0.domain.model.Timeframe
import com.example.bif0.domain.model.TradeSide

/**
 * Widget 2: 7-Day Buy & Sell Period Comparison Glance widget.
 * Highlights which day of the week is up/peak alongside live Buy & Sell rates.
 */
class BifPulseWeeklyWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, EXPANDED_SIZE),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = BifPulseApp.from(context).container.repository
        val now = System.currentTimeMillis()
        val latestSnapshot = repo.getLatestSnapshotOnce()
        val weekSnapshots = repo.getSnapshotsSinceOnce(now - Timeframe.WEEK_1.durationMillis)
            .sortedBy { it.timestampMillis }
        val weekBuckets = AnalyticsCalculator.computePeriodBuckets(
            snapshots = weekSnapshots,
            timeframe = Timeframe.WEEK_1,
            side = TradeSide.BUY,
            nowMillis = now,
        )

        provideContent {
            GlanceTheme {
                val size = LocalSize.current
                if (size.width >= EXPANDED_SIZE.width) {
                    ExpandedWeeklyContent(
                        latestSnapshot = latestSnapshot,
                        weekBuckets = weekBuckets,
                    )
                } else {
                    CompactWeeklyContent(
                        latestSnapshot = latestSnapshot,
                        weekBuckets = weekBuckets,
                    )
                }
            }
        }
    }

    @Composable
    private fun CompactWeeklyContent(
        latestSnapshot: RateSnapshot?,
        weekBuckets: List<PeriodBucket>,
    ) {
        val context = LocalContext.current
        val refreshTintArgb = GlanceTheme.colors.onSecondaryContainer.getColor(context).toArgb()
        val refreshIconBitmap = SparklineBitmapRenderer.renderRefreshIcon(
            sizePx = 48,
            tintColor = refreshTintArgb,
        )
        val peakBucket = weekBuckets.firstOrNull { it.isPeak && it.averageRate != null }

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(GlanceTheme.colors.surface)
                .cornerRadius(28.dp)
                .clickable(actionStartActivity<MainActivity>())
                .padding(12.dp),
        ) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.Vertical.Top,
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                    Box(
                        modifier = GlanceModifier
                            .background(GlanceTheme.colors.secondaryContainer)
                            .cornerRadius(14.dp)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "7D PULSE",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSecondaryContainer,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    RefreshButton(
                        iconBitmap = refreshIconBitmap,
                        containerColor = GlanceTheme.colors.secondaryContainer,
                        buttonSizeDp = 28,
                    )
                }

                Spacer(modifier = GlanceModifier.defaultWeight())

                WeeklySideRow(
                    sideLabel = "BUY",
                    rateText = latestSnapshot?.let { WidgetFormatters.formatBifRate(it.buyRate) } ?: "--",
                    badgeContainer = GlanceTheme.colors.primaryContainer,
                    badgeContent = GlanceTheme.colors.onPrimaryContainer,
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                WeeklySideRow(
                    sideLabel = "SELL",
                    rateText = latestSnapshot?.let { WidgetFormatters.formatBifRate(it.sellRate) } ?: "--",
                    badgeContainer = GlanceTheme.colors.tertiaryContainer,
                    badgeContent = GlanceTheme.colors.onTertiaryContainer,
                )

                Spacer(modifier = GlanceModifier.height(6.dp))

                PeakDayPill(peakBucket = peakBucket)
            }
        }
    }

    @Composable
    private fun ExpandedWeeklyContent(
        latestSnapshot: RateSnapshot?,
        weekBuckets: List<PeriodBucket>,
    ) {
        val context = LocalContext.current
        val peakColorArgb = resolveAccent(context, tertiary = false)
        val negativeColorArgb = resolveAccent(context, tertiary = true)
        val positiveColorArgb = 0xFF0E7A4B.toInt()
        val labelColorArgb = GlanceTheme.colors.onSurfaceVariant.getColor(context).toArgb()
        val emptyBarArgb = GlanceTheme.colors.secondaryContainer.getColor(context).toArgb()
        val refreshTintArgb = GlanceTheme.colors.onPrimaryContainer.getColor(context).toArgb()

        val barsBitmap = SparklineBitmapRenderer.renderPeriodBarsBitmap(
            buckets = weekBuckets,
            widthPx = 380,
            heightPx = 158,
            positiveColor = positiveColorArgb,
            negativeColor = negativeColorArgb,
            peakColor = peakColorArgb,
            labelColor = labelColorArgb,
            emptyBarColor = emptyBarArgb,
        )
        val refreshIconBitmap = SparklineBitmapRenderer.renderRefreshIcon(
            sizePx = 52,
            tintColor = refreshTintArgb,
        )
        val peakBucket = weekBuckets.firstOrNull { it.isPeak && it.averageRate != null }

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(GlanceTheme.colors.surface)
                .cornerRadius(28.dp)
                .clickable(actionStartActivity<MainActivity>())
                .padding(14.dp),
        ) {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                    Box(
                        modifier = GlanceModifier
                            .background(GlanceTheme.colors.primaryContainer)
                            .cornerRadius(14.dp)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "7D BUY & SELL",
                            style = TextStyle(
                                color = GlanceTheme.colors.onPrimaryContainer,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    PeakDayPill(peakBucket = peakBucket)
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    RefreshButton(
                        iconBitmap = refreshIconBitmap,
                        containerColor = GlanceTheme.colors.primaryContainer,
                        buttonSizeDp = 30,
                    )
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight(),
                    verticalAlignment = Alignment.Vertical.Bottom,
                ) {
                    Column(
                        modifier = GlanceModifier
                            .width(126.dp)
                            .fillMaxHeight(),
                        verticalAlignment = Alignment.Vertical.CenterVertically,
                    ) {
                        WeeklySideRow(
                            sideLabel = "BUY",
                            rateText = latestSnapshot?.let { WidgetFormatters.formatBifRate(it.buyRate) } ?: "--",
                            badgeContainer = GlanceTheme.colors.primaryContainer,
                            badgeContent = GlanceTheme.colors.onPrimaryContainer,
                        )
                        Spacer(modifier = GlanceModifier.height(5.dp))
                        WeeklySideRow(
                            sideLabel = "SELL",
                            rateText = latestSnapshot?.let { WidgetFormatters.formatBifRate(it.sellRate) } ?: "--",
                            badgeContainer = GlanceTheme.colors.tertiaryContainer,
                            badgeContent = GlanceTheme.colors.onTertiaryContainer,
                        )
                        Spacer(modifier = GlanceModifier.height(5.dp))
                        Text(
                            text = WidgetFormatters.formatTimestamp(latestSnapshot?.timestampMillis),
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    }

                    Spacer(modifier = GlanceModifier.width(8.dp))

                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight()
                            .background(GlanceTheme.colors.surfaceVariant)
                            .cornerRadius(18.dp)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            provider = ImageProvider(barsBitmap),
                            contentDescription = "7 day USDT/BIF comparison bars",
                            contentScale = ContentScale.FillBounds,
                            modifier = GlanceModifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun WeeklySideRow(
        sideLabel: String,
        rateText: String,
        badgeContainer: androidx.glance.unit.ColorProvider,
        badgeContent: androidx.glance.unit.ColorProvider,
    ) {
        Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
            Box(
                modifier = GlanceModifier
                    .background(badgeContainer)
                    .cornerRadius(8.dp)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = sideLabel,
                    style = TextStyle(
                        color = badgeContent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
            Spacer(modifier = GlanceModifier.width(5.dp))
            Text(
                text = rateText,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun PeakDayPill(peakBucket: PeriodBucket?) {
        val text = if (peakBucket != null && peakBucket.averageRate != null) {
            val delta = peakBucket.changePercentVsPrev?.let {
                val sign = if (it >= 0.0) "+" else ""
                " $sign${String.format(java.util.Locale.US, "%.1f", it)}%"
            } ?: ""
            "Peak ${peakBucket.shortLabel} ↑$delta"
        } else {
            "No 7d history"
        }
        val bg = if (peakBucket != null) PeakBgProvider else GlanceTheme.colors.secondaryContainer
        val fg = if (peakBucket != null) PeakFgProvider else GlanceTheme.colors.onSecondaryContainer

        Box(
            modifier = GlanceModifier
                .background(bg)
                .cornerRadius(12.dp)
                .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text(
                text = text,
                style = TextStyle(
                    color = fg,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun RefreshButton(
        iconBitmap: android.graphics.Bitmap,
        containerColor: androidx.glance.unit.ColorProvider,
        buttonSizeDp: Int,
    ) {
        Box(
            modifier = GlanceModifier
                .size(buttonSizeDp.dp)
                .background(containerColor)
                .cornerRadius((buttonSizeDp / 2).dp)
                .clickable(actionRunCallback<RefreshRateActionCallback>()),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(iconBitmap),
                contentDescription = "Refresh 7-day rate",
                modifier = GlanceModifier.size((buttonSizeDp - 12).dp),
            )
        }
    }

    @Composable
    private fun resolveAccent(context: Context, tertiary: Boolean): Int {
        val themeColor = if (tertiary) {
            GlanceTheme.colors.tertiary.getColor(context).toArgb()
        } else {
            GlanceTheme.colors.primary.getColor(context).toArgb()
        }
        if (themeColor != 0) return themeColor
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val resId = if (tertiary) {
                android.R.color.system_accent3_500
            } else {
                android.R.color.system_accent1_600
            }
            return ContextCompat.getColor(context, resId)
        }
        return if (tertiary) 0xFFB74238.toInt() else 0xFF4236C8.toInt()
    }

    companion object {
        val COMPACT_SIZE = DpSize(130.dp, 120.dp)
        val EXPANDED_SIZE = DpSize(260.dp, 120.dp)

        private val PeakBgProvider = ColorProvider(
            day = Color(0xFFD3F4DF),
            night = Color(0xFF154E2E),
        )
        private val PeakFgProvider = ColorProvider(
            day = Color(0xFF0A4D28),
            night = Color(0xFF9DF0B8),
        )
    }
}
