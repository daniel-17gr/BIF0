package com.example.bif0.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import com.example.bif0.domain.model.PeriodBucket
import kotlin.math.max
import kotlin.math.min

/**
 * Offscreen Android Canvas/Bitmap renderer for the home screen widget's
 * smooth cubic Bézier sparkline and vector-crisp action icons.
 */
object SparklineBitmapRenderer {

    /**
     * Renders a smooth cubic Bézier sparkline with a soft vertical tonal gradient fill
     * and a glowing end-dot using resolved Material You ARGB colors.
     */
    fun renderSparkline(
        values: List<Double>,
        widthPx: Int,
        heightPx: Int,
        @ColorInt primaryColor: Int,
        @ColorInt tertiaryColor: Int,
        strokeWidthPx: Float = 6f,
    ): Bitmap {
        val safeWidth = widthPx.coerceAtLeast(1)
        val safeHeight = heightPx.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val padHorizontal = max(14f, strokeWidthPx * 2.2f)
        val padTop = max(14f, strokeWidthPx * 2.2f)
        val padBottom = max(12f, strokeWidthPx * 1.8f)

        val usableWidth = (safeWidth - padHorizontal * 2f).coerceAtLeast(1f)
        val usableHeight = (safeHeight - padTop - padBottom).coerceAtLeast(1f)

        if (values.isEmpty()) {
            val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(primaryColor, 72)
                style = Paint.Style.STROKE
                strokeWidth = max(2f, strokeWidthPx * 0.55f)
                strokeCap = Paint.Cap.ROUND
            }
            val midY = padTop + usableHeight * 0.5f
            canvas.drawLine(padHorizontal, midY, safeWidth - padHorizontal, midY, emptyPaint)
            return bitmap
        }

        val points = computePoints(
            values = values,
            padLeft = padHorizontal,
            padTop = padTop,
            usableWidth = usableWidth,
            usableHeight = usableHeight,
        )

        val linePath = buildSmoothBezierPath(points)

        // Vertical tonal gradient fill beneath the smooth curve.
        if (points.size >= 2) {
            val fillPath = Path(linePath).apply {
                lineTo(points.last().x, safeHeight - padBottom * 0.4f)
                lineTo(points.first().x, safeHeight - padBottom * 0.4f)
                close()
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    0f,
                    padTop,
                    0f,
                    safeHeight - padBottom * 0.4f,
                    ColorUtils.setAlphaComponent(primaryColor, 88),
                    ColorUtils.setAlphaComponent(primaryColor, 0),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawPath(fillPath, fillPaint)
        }

        // Crisp cubic Bézier stroke.
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = strokeWidthPx
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(linePath, strokePaint)

        // Glowing end-dot at the latest rate point.
        val endPoint = points.last()
        val glowRadius = max(14f, strokeWidthPx * 2.6f)
        val dotRadius = max(5.5f, strokeWidthPx * 0.95f)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = RadialGradient(
                endPoint.x,
                endPoint.y,
                glowRadius,
                intArrayOf(
                    ColorUtils.setAlphaComponent(tertiaryColor, 145),
                    ColorUtils.setAlphaComponent(tertiaryColor, 48),
                    ColorUtils.setAlphaComponent(tertiaryColor, 0),
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(endPoint.x, endPoint.y, glowRadius, glowPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tertiaryColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(endPoint.x, endPoint.y, dotRadius, dotPaint)

        val coreHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.blendARGB(tertiaryColor, Color.WHITE, 0.55f)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(endPoint.x, endPoint.y, dotRadius * 0.44f, coreHighlightPaint)

        return bitmap
    }

    /**
     * Renders BOTH Buy and Sell smooth cubic Bézier curves on a shared Y scale so
     * users can compare Buy vs Sell movement in the Live Buy & Sell widget.
     */
    fun renderDualSparkline(
        buyValues: List<Double>,
        sellValues: List<Double>,
        widthPx: Int,
        heightPx: Int,
        @ColorInt buyColor: Int,
        @ColorInt sellColor: Int,
        strokeWidthPx: Float = 5.5f,
    ): Bitmap {
        val safeWidth = widthPx.coerceAtLeast(1)
        val safeHeight = heightPx.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val padHorizontal = max(14f, strokeWidthPx * 2.2f)
        val padTop = max(14f, strokeWidthPx * 2.2f)
        val padBottom = max(12f, strokeWidthPx * 1.8f)
        val usableWidth = (safeWidth - padHorizontal * 2f).coerceAtLeast(1f)
        val usableHeight = (safeHeight - padTop - padBottom).coerceAtLeast(1f)

        val combined = (buyValues + sellValues).filter { it.isFinite() }
        if (combined.isEmpty()) {
            val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(buyColor, 72)
                style = Paint.Style.STROKE
                strokeWidth = max(2f, strokeWidthPx * 0.55f)
                strokeCap = Paint.Cap.ROUND
            }
            val midY = padTop + usableHeight * 0.5f
            canvas.drawLine(padHorizontal, midY, safeWidth - padHorizontal, midY, emptyPaint)
            return bitmap
        }

        val minVal = combined.min()
        val maxVal = combined.max()
        val range = (maxVal - minVal).coerceAtLeast(1e-6)

        fun mapSeries(series: List<Double>): List<PointF> {
            if (series.isEmpty()) return emptyList()
            if (series.size == 1) {
                val norm = ((series.first() - minVal) / range).toFloat().coerceIn(0f, 1f)
                val y = padTop + (1f - norm) * usableHeight
                return listOf(PointF(padHorizontal, y), PointF(padHorizontal + usableWidth, y))
            }
            val lastIdx = (series.size - 1).coerceAtLeast(1)
            return series.mapIndexed { idx, value ->
                val x = padHorizontal + (idx.toFloat() / lastIdx.toFloat()) * usableWidth
                val norm = ((value - minVal) / range).toFloat().coerceIn(0f, 1f)
                val y = padTop + (1f - norm) * usableHeight
                PointF(x, y)
            }
        }

        val buyPoints = mapSeries(buyValues)
        val sellPoints = mapSeries(sellValues)

        if (buyPoints.isNotEmpty()) {
            val buyPath = buildSmoothBezierPath(buyPoints)
            if (buyPoints.size >= 2) {
                val fillPath = Path(buyPath).apply {
                    lineTo(buyPoints.last().x, safeHeight - padBottom * 0.4f)
                    lineTo(buyPoints.first().x, safeHeight - padBottom * 0.4f)
                    close()
                }
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    shader = LinearGradient(
                        0f,
                        padTop,
                        0f,
                        safeHeight - padBottom * 0.4f,
                        ColorUtils.setAlphaComponent(buyColor, 76),
                        ColorUtils.setAlphaComponent(buyColor, 0),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawPath(fillPath, fillPaint)
            }
            val buyStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = buyColor
                style = Paint.Style.STROKE
                strokeWidth = strokeWidthPx
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(buyPath, buyStrokePaint)
        }

        if (sellPoints.isNotEmpty()) {
            val sellPath = buildSmoothBezierPath(sellPoints)
            val sellStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = sellColor
                style = Paint.Style.STROKE
                strokeWidth = strokeWidthPx * 0.88f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
            }
            canvas.drawPath(sellPath, sellStrokePaint)
        }

        fun drawEndDot(point: PointF, @ColorInt color: Int) {
            val dotRadius = max(4.5f, strokeWidthPx * 0.85f)
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = ColorUtils.setAlphaComponent(color, 72)
                style = Paint.Style.FILL
            }
            canvas.drawCircle(point.x, point.y, dotRadius * 1.9f, haloPaint)
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                style = Paint.Style.FILL
            }
            canvas.drawCircle(point.x, point.y, dotRadius, dotPaint)
        }

        buyPoints.lastOrNull()?.let { drawEndDot(it, buyColor) }
        sellPoints.lastOrNull()?.let { drawEndDot(it, sellColor) }

        return bitmap
    }

    /**
     * Renders 7-day period comparison rounded vertical bars with peak highlighting and
     * crisp weekday labels below each bar for the 7-Day Buy & Sell widget.
     */
    fun renderPeriodBarsBitmap(
        buckets: List<PeriodBucket>,
        widthPx: Int,
        heightPx: Int,
        @ColorInt positiveColor: Int,
        @ColorInt negativeColor: Int,
        @ColorInt peakColor: Int,
        @ColorInt labelColor: Int,
        @ColorInt emptyBarColor: Int,
    ): Bitmap {
        val safeWidth = widthPx.coerceAtLeast(1)
        val safeHeight = heightPx.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        if (buckets.isEmpty()) return bitmap

        val padX = 14f
        val padTop = 14f
        val labelHeight = 26f
        val padBottom = 6f
        val usableWidth = (safeWidth - padX * 2f).coerceAtLeast(1f)
        val chartHeight = (safeHeight - padTop - labelHeight - padBottom).coerceAtLeast(1f)
        val baselineY = padTop + chartHeight

        val nonEmpty = buckets.mapNotNull { it.averageRate }
        val minVal = nonEmpty.minOrNull() ?: 0.0
        val maxVal = nonEmpty.maxOrNull() ?: 1.0
        val range = (maxVal - minVal).coerceAtLeast(1.0)
        val paddedMin = minVal - range * 0.28

        val slotW = usableWidth / buckets.size.toFloat()
        val barW = (slotW * 0.56f).coerceIn(14f, 34f)
        val corner = barW * 0.42f

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor
            textSize = 18f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        buckets.forEachIndexed { index, bucket ->
            val centerX = padX + slotW * (index + 0.5f)
            val left = centerX - barW / 2f
            val right = centerX + barW / 2f
            val avg = bucket.averageRate

            if (avg == null) {
                barPaint.color = ColorUtils.setAlphaComponent(emptyBarColor, 140)
                val rect = RectF(left, baselineY - 10f, right, baselineY)
                canvas.drawRoundRect(rect, corner, corner, barPaint)
            } else {
                val ratio = ((avg - paddedMin) / ((maxVal - paddedMin).coerceAtLeast(1.0)))
                    .toFloat()
                    .coerceIn(0.18f, 1f)
                val topY = padTop + (1f - ratio) * chartHeight
                val isUp = (bucket.changePercentVsPrev ?: 0.0) >= 0.0
                barPaint.color = when {
                    bucket.isPeak -> peakColor
                    isUp -> positiveColor
                    else -> negativeColor
                }
                val rect = RectF(left, topY, right, baselineY)
                canvas.drawRoundRect(rect, corner, corner, barPaint)
            }

            textPaint.color = if (bucket.isPeak) peakColor else labelColor
            val short = bucket.shortLabel.take(3)
            canvas.drawText(short, centerX, safeHeight - 6f, textPaint)
        }

        return bitmap
    }

    /**
     * Renders a crisp circular refresh arrow icon into a Bitmap so Glance widgets
     * can display a Material-tinted refresh action without external drawable resources.
     */
    fun renderRefreshIcon(
        sizePx: Int,
        @ColorInt tintColor: Int,
    ): Bitmap {
        val size = sizePx.coerceAtLeast(24)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val strokeWidth = max(3f, size * 0.11f)
        val inset = size * 0.23f
        val arcBounds = RectF(inset, inset, size - inset, size - inset)

        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintColor
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Sweep 280 degrees clockwise starting from -40 deg.
        canvas.drawArc(arcBounds, -38f, 282f, false, arcPaint)

        // Triangular arrowhead positioned at the -38 deg tip (top-right).
        val tipX = size - inset * 0.92f
        val tipY = inset * 1.48f
        val arrowSize = size * 0.17f

        val arrowPath = Path().apply {
            moveTo(tipX, tipY)
            lineTo(tipX - arrowSize * 1.15f, tipY + arrowSize * 0.12f)
            lineTo(tipX - arrowSize * 0.12f, tipY - arrowSize * 1.15f)
            close()
        }
        val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintColor
            style = Paint.Style.FILL
        }
        canvas.drawPath(arrowPath, arrowPaint)

        return bitmap
    }

    private fun computePoints(
        values: List<Double>,
        padLeft: Float,
        padTop: Float,
        usableWidth: Float,
        usableHeight: Float,
    ): List<PointF> {
        if (values.size == 1) {
            val midY = padTop + usableHeight * 0.5f
            return listOf(
                PointF(padLeft, midY),
                PointF(padLeft + usableWidth, midY),
            )
        }

        var minVal = Double.POSITIVE_INFINITY
        var maxVal = Double.NEGATIVE_INFINITY
        for (value in values) {
            if (value.isFinite()) {
                minVal = min(minVal, value)
                maxVal = max(maxVal, value)
            }
        }
        if (!minVal.isFinite() || !maxVal.isFinite()) {
            val midY = padTop + usableHeight * 0.5f
            return listOf(PointF(padLeft, midY), PointF(padLeft + usableWidth, midY))
        }

        val range = maxVal - minVal
        val lastIndex = (values.size - 1).coerceAtLeast(1)

        return values.mapIndexed { index, raw ->
            val x = padLeft + (index.toFloat() / lastIndex.toFloat()) * usableWidth
            val normalizedY = if (range <= 1e-6) {
                0.5f
            } else {
                ((raw - minVal) / range).toFloat().coerceIn(0f, 1f)
            }
            val y = padTop + (1f - normalizedY) * usableHeight
            PointF(x, y)
        }
    }

    private fun buildSmoothBezierPath(points: List<PointF>): Path {
        val path = Path()
        if (points.isEmpty()) return path

        path.moveTo(points.first().x, points.first().y)
        for (i in 0 until points.lastIndex) {
            val current = points[i]
            val next = points[i + 1]
            val controlX = (current.x + next.x) * 0.5f
            path.cubicTo(
                controlX,
                current.y,
                controlX,
                next.y,
                next.x,
                next.y,
            )
        }
        return path
    }
}
