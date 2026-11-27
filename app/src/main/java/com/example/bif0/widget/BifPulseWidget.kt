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
import androidx.glance.appwidget.updateAll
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
import com.example.bif0.domain.model.RateAnalytics
import com.example.bif0.domain.model.RateSnapshot
import com.example.bif0.domain.model.Timeframe
import com.example.bif0.domain.model.TradeSide

/**
 * Widget 1: Pixel-style Material You Glance home screen widget showing BOTH Live Buy & Sell
 * USDT/BIF rates and a dual-curve 24h sparkline.
 */
class BifPulseWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, EXPANDED_SIZE),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = BifPulseApp.from(context).container.repository
        val now = System.currentTimeMillis()
        val latestSnapshot = repo.getLatestSnapshotOnce()
        val daySnapshots = repo.getSnapshotsSinceOnce(now - Timeframe.DAY_1.durationMillis)
            .sortedBy { it.timestampMillis }
        val analytics = AnalyticsCalculator.computeAnalytics(daySnapshots, TradeSide.BUY)

        val buyValues = daySnapshots.map { it.buyRate }.ifEmpty {
            listOfNotNull(latestSnapshot?.buyRate)
        }
        val sellValues = daySnapshots.map { it.sellRate }.ifEmpty {
            listOfNotNull(latestSnapshot?.sellRate)
        }

        provideContent {
            GlanceTheme {
                val size = LocalSize.current
                if (size.width >= EXPANDED_SIZE.width) {
                    ExpandedWidgetContent(
                        latestSnapshot = latestSnapshot,
                        analytics = analytics,
                        buyValues = buyValues,
                        sellValues = sellValues,
                    )
                } else {
                    CompactWidgetContent(
                        latestSnapshot = latestSnapshot,
                        analytics = analytics,
                    )
                }
            }
        }
    }

    @Composable
    private fun CompactWidgetContent(
        latestSnapshot: RateSnapshot?,
        analytics: RateAnalytics?,
    ) {
        val context = LocalContext.current
        val refreshTintArgb = GlanceTheme.colors.onSecondaryContainer.getColor(context).toArgb()
        val refreshIconBitmap = SparklineBitmapRenderer.renderRefreshIcon(
            sizePx = 48,
            tintColor = refreshTintArgb,
        )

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
                    PairPillHeader()
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    RefreshActionButton(
                        iconBitmap = refreshIconBitmap,
                        containerColor = GlanceTheme.colors.secondaryContainer,
                        buttonSizeDp = 28,
                    )
                }

                Spacer(modifier = GlanceModifier.defaultWeight())

                // BUY row
                CompactRateRow(
                    sideLabel = "BUY",
                    rateText = latestSnapshot?.let { WidgetFormatters.formatBifRate(it.buyRate) } ?: "--",
                    badgeContainer = GlanceTheme.colors.primaryContainer,
                    badgeContent = GlanceTheme.colors.onPrimaryContainer,
                )

                Spacer(modifier = GlanceModifier.height(4.dp))

                // SELL row
                CompactRateRow(
                    sideLabel = "SELL",
                    rateText = latestSnapshot?.let { WidgetFormatters.formatBifRate(it.sellRate) } ?: "--",
                    badgeContainer = GlanceTheme.colors.tertiaryContainer,
                    badgeContent = GlanceTheme.colors.onTertiaryContainer,
                )

                Spacer(modifier = GlanceModifier.height(6.dp))

                DeltaPill(analytics = analytics, hasSnapshot = latestSnapshot != null)
            }
        }
    }

    @Composable
    private fun CompactRateRow(
        sideLabel: String,
        rateText: String,
        badgeContainer: androidx.glance.unit.ColorProvider,
        badgeContent: androidx.glance.unit.ColorProvider,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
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
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = rateText,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun ExpandedWidgetContent(
        latestSnapshot: RateSnapshot?,
        analytics: RateAnalytics?,
        buyValues: List<Double>,
        sellValues: List<Double>,
    ) {
        val context = LocalContext.current
        val buyColorArgb = resolveMaterialYouAccent(context, tertiary = false)
        val sellColorArgb = resolveMaterialYouAccent(context, tertiary = true)
        val refreshTintArgb = GlanceTheme.colors.onPrimaryContainer.getColor(context).toArgb()

        val sparklineBitmap = SparklineBitmapRenderer.renderDualSparkline(
            buyValues = buyValues,
            sellValues = sellValues,
            widthPx = 360,
            heightPx = 156,
            buyColor = buyColorArgb,
            sellColor = sellColorArgb,
            strokeWidthPx = 5.5f,
        )
        val refreshIconBitmap = SparklineBitmapRenderer.renderRefreshIcon(
            sizePx = 52,
            tintColor = refreshTintArgb,
        )

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(GlanceTheme.colors.surface)
                .cornerRadius(28.dp)
                .clickable(actionStartActivity<MainActivity>())
                .padding(14.dp),
        ) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                    PairPillHeader()
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    DeltaPill(analytics = analytics, hasSnapshot = latestSnapshot != null)
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    RefreshActionButton(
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
                            .width(142.dp)
                            .fillMaxHeight(),
                        verticalAlignment = Alignment.Vertical.CenterVertically,
                    ) {
                        ExpandedSideRateBlock(
                            sideLabel = "BUY",
                            rateText = latestSnapshot?.let { WidgetFormatters.formatBifRate(it.buyRate) } ?: "--",
                            badgeContainer = GlanceTheme.colors.primaryContainer,
                            badgeContent = GlanceTheme.colors.onPrimaryContainer,
                        )

                        Spacer(modifier = GlanceModifier.height(5.dp))

                        ExpandedSideRateBlock(
                            sideLabel = "SELL",
                            rateText = latestSnapshot?.let { WidgetFormatters.formatBifRate(it.sellRate) } ?: "--",
                            badgeContainer = GlanceTheme.colors.tertiaryContainer,
                            badgeContent = GlanceTheme.colors.onTertiaryContainer,
                        )

                        Spacer(modifier = GlanceModifier.height(4.dp))

                        Text(
                            text = if (latestSnapshot != null) {
                                "Spread ${WidgetFormatters.formatCompactBif(latestSnapshot.spreadBif)} · ${WidgetFormatters.formatTimestamp(latestSnapshot.timestampMillis)}"
                            } else {
                                WidgetFormatters.formatTimestamp(null)
                            },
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
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            provider = ImageProvider(sparklineBitmap),
                            contentDescription = "24 hour Buy and Sell USDT/BIF sparkline",
                            contentScale = ContentScale.FillBounds,
                            modifier = GlanceModifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun ExpandedSideRateBlock(
        sideLabel: String,
        rateText: String,
        badgeContainer: androidx.glance.unit.ColorProvider,
        badgeContent: androidx.glance.unit.ColorProvider,
    ) {
        Row(
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Box(
                modifier = GlanceModifier
                    .background(badgeContainer)
                    .cornerRadius(9.dp)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = sideLabel,
                    style = TextStyle(
                        color = badgeContent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = rateText,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun PairPillHeader() {
        Box(
            modifier = GlanceModifier
                .background(GlanceTheme.colors.primaryContainer)
                .cornerRadius(14.dp)
                .padding(horizontal = 9.dp, vertical = 4.dp),
        ) {
            Text(
                text = "USDT/BIF",
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun DeltaPill(
        analytics: RateAnalytics?,
        hasSnapshot: Boolean,
    ) {
        val isPositive = (analytics?.changePercent ?: 0.0) >= 0.0
        val hasChange = analytics != null && analytics.snapshotCount >= 2

        val backgroundProvider = when {
            !hasSnapshot || !hasChange -> GlanceTheme.colors.secondaryContainer
            isPositive -> PositiveContainerColorProvider
            else -> NegativeContainerColorProvider
        }
        val textProvider = when {
            !hasSnapshot || !hasChange -> GlanceTheme.colors.onSecondaryContainer
            isPositive -> PositiveContentColorProvider
            else -> NegativeContentColorProvider
        }

        val label = when {
            !hasSnapshot -> "Tap to sync"
            else -> WidgetFormatters.formatDeltaLabel(analytics)
        }

        Box(
            modifier = GlanceModifier
                .background(backgroundProvider)
                .cornerRadius(12.dp)
                .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text(
                text = label,
                style = TextStyle(
                    color = textProvider,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun RefreshActionButton(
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
                contentDescription = "Refresh USDT/BIF rate",
                modifier = GlanceModifier.size((buttonSizeDp - 12).dp),
            )
        }
    }

    @Composable
    private fun resolveMaterialYouAccent(context: Context, tertiary: Boolean): Int {
        val themeColor = if (tertiary) {
            GlanceTheme.colors.tertiary.getColor(context).toArgb()
        } else {
            GlanceTheme.colors.primary.getColor(context).toArgb()
        }
        if (themeColor != 0) {
            return themeColor
        }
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

        private val PositiveContainerColorProvider = ColorProvider(
            day = Color(0xFFD3F4DF),
            night = Color(0xFF154E2E),
        )
        private val PositiveContentColorProvider = ColorProvider(
            day = Color(0xFF0A4D28),
            night = Color(0xFF9DF0B8),
        )
        private val NegativeContainerColorProvider = ColorProvider(
            day = Color(0xFFFFDAD6),
            night = Color(0xFF691E1C),
        )
        private val NegativeContentColorProvider = ColorProvider(
            day = Color(0xFF7B1C1B),
            night = Color(0xFFFFB4AB),
        )

        suspend fun updateAllWidgets(context: Context) {
            BifPulseWidget().updateAll(context)
            BifPulseWeeklyWidget().updateAll(context)
        }
    }
}
