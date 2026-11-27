package com.example.bif0.ui.theme

import android.graphics.Matrix
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.pill
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath

/**
 * Adapts a normalized [RoundedPolygon] (bounds [0..1] x [0..1]) into a Compose [Shape].
 */
class RoundedPolygonShape(
    private val polygon: RoundedPolygon,
    private val rotationDegrees: Float = 0f
) : Shape {
    private val androidPath = AndroidPath()
    private val matrix = Matrix()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        androidPath.reset()
        polygon.toPath(androidPath)
        matrix.reset()
        if (rotationDegrees != 0f) {
            matrix.postRotate(rotationDegrees, 0.5f, 0.5f)
        }
        matrix.postScale(size.width, size.height)
        androidPath.transform(matrix)
        return Outline.Generic(androidPath.asComposePath())
    }
}

/**
 * Adapts a [Morph] between two normalized [RoundedPolygon]s into an animatable Compose [Shape].
 */
class MorphPolygonShape(
    private val morph: Morph,
    private val percentage: Float,
    private val rotationDegrees: Float = 0f
) : Shape {
    private val androidPath = AndroidPath()
    private val matrix = Matrix()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        androidPath.reset()
        morph.toPath(progress = percentage.coerceIn(0f, 1f), path = androidPath)
        matrix.reset()
        if (rotationDegrees != 0f) {
            matrix.postRotate(rotationDegrees, 0.5f, 0.5f)
        }
        matrix.postScale(size.width, size.height)
        androidPath.transform(matrix)
        return Outline.Generic(androidPath.asComposePath())
    }
}

object ExpressiveShapes {
    // Scalloped cookie badge (Pixel Weather / M3 Expressive style)
    val ScallopedCookiePolygon: RoundedPolygon = RoundedPolygon.star(
        numVerticesPerRadius = 10,
        innerRadius = 0.84f,
        rounding = CornerRounding(0.24f),
        innerRounding = CornerRounding(0.24f)
    ).normalized()

    // 4-leaf clover polygon
    val FourLeafCloverPolygon: RoundedPolygon = RoundedPolygon.star(
        numVerticesPerRadius = 4,
        innerRadius = 0.54f,
        rounding = CornerRounding(0.42f),
        innerRounding = CornerRounding(0.28f)
    ).normalized()

    // Soft arch / dome polygon
    val SoftArchPolygon: RoundedPolygon = RoundedPolygon.rectangle(
        width = 1f,
        height = 1f,
        perVertexRounding = listOf(
            CornerRounding(0.50f),
            CornerRounding(0.50f),
            CornerRounding(0.18f),
            CornerRounding(0.18f)
        )
    ).normalized()

    // Super-rounded pill polygon
    val SuperRoundedPillPolygon: RoundedPolygon = RoundedPolygon.pill(
        width = 1.6f,
        height = 1f
    ).normalized()

    // Soft squircle polygon
    val SoftSquirclePolygon: RoundedPolygon = RoundedPolygon.rectangle(
        width = 1f,
        height = 1f,
        rounding = CornerRounding(0.36f, smoothing = 0.6f)
    ).normalized()

    // Circle polygon for morphing targets
    val CirclePolygon: RoundedPolygon = RoundedPolygon.circle(
        numVertices = 10
    ).normalized()

    val ScallopedBadgeShape: Shape = RoundedPolygonShape(ScallopedCookiePolygon)
    val CloverBadgeShape: Shape = RoundedPolygonShape(FourLeafCloverPolygon, rotationDegrees = 45f)
    val SoftArchBadgeShape: Shape = RoundedPolygonShape(SoftArchPolygon)
    val PillBadgeShape: Shape = RoundedPolygonShape(SuperRoundedPillPolygon)
    val SquircleBadgeShape: Shape = RoundedPolygonShape(SoftSquirclePolygon)

    // Hero & Bento container shapes
    val HeroCardShape = RoundedCornerShape(32.dp)
    val ChartCardShape = RoundedCornerShape(32.dp)
    val BentoCardShape = RoundedCornerShape(28.dp)
    val PillShape = RoundedCornerShape(50)

    // Grouped history row shapes (Pixel Now Playing style: 24.dp outer, 6.dp inner)
    val HistorySingleShape = RoundedCornerShape(24.dp)
    val HistoryTopShape = RoundedCornerShape(
        topStart = 24.dp,
        topEnd = 24.dp,
        bottomStart = 6.dp,
        bottomEnd = 6.dp
    )
    val HistoryMiddleShape = RoundedCornerShape(6.dp)
    val HistoryBottomShape = RoundedCornerShape(
        topStart = 6.dp,
        topEnd = 6.dp,
        bottomStart = 24.dp,
        bottomEnd = 24.dp
    )

    fun historyItemShape(index: Int, totalCount: Int): RoundedCornerShape = when {
        totalCount <= 1 -> HistorySingleShape
        index == 0 -> HistoryTopShape
        index == totalCount - 1 -> HistoryBottomShape
        else -> HistoryMiddleShape
    }
}
