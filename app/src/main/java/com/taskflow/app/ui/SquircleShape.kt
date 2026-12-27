package com.taskflow.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * Continuous-curvature ("squircle") corner shape, replacing
 * RoundedCornerShape for the app's card/sheet/dialog/segmented surfaces.
 *
 * A circular corner meets the straight edge with a curvature jump
 * (0 along the edge, 1/radius on the arc), which is the visible "kink"
 * where the arc starts. Here each corner is a superellipse quadrant
 * (|x|^n + |y|^n = 1, n > 2): curvature starts at 0 where it leaves the
 * edge and ramps up smoothly, so the corner reads as one continuous
 * sweep instead of a straight line glued to an arc. The corner also
 * spreads further along each edge than a circle of the same nominal
 * radius and sits fuller at the diagonal, the Apple/Figma look.
 *
 * [smoothing] 0 is exactly a circular corner of the given radius;
 * the default 0.6 gives exponent n = 4 and an extent of 1.45x the
 * radius along each edge. Extents are fitted per edge (see
 * [SquircleGeometry.fittedExtents]) so short/narrow surfaces shrink
 * their corners instead of overlapping them.
 *
 * Pills and circles stay CircleShape on purpose: search field, nav
 * pill, chips, icon discs and buttons are semicircles by design, and
 * a squircle there would only fight the geometry.
 */
class SquircleShape(
    val topStart: Dp,
    val topEnd: Dp,
    val bottomEnd: Dp,
    val bottomStart: Dp,
    val smoothing: Float = DEFAULT_SMOOTHING,
) : Shape {

    constructor(
        radius: Dp,
        smoothing: Float = DEFAULT_SMOOTHING,
    ) : this(radius, radius, radius, radius, smoothing)

    init {
        require(smoothing in 0f..1f) { "smoothing must be in 0..1, was $smoothing" }
        require(topStart >= 0.dp && topEnd >= 0.dp && bottomEnd >= 0.dp && bottomStart >= 0.dp) {
            "corner radii must not be negative"
        }
    }

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val ltr = layoutDirection == LayoutDirection.Ltr
        fun px(radius: Dp): Float = with(density) { radius.toPx() }
        val path = squirclePath(
            rect = Rect(Offset.Zero, size),
            topLeftRadiusPx = px(if (ltr) topStart else topEnd),
            topRightRadiusPx = px(if (ltr) topEnd else topStart),
            bottomRightRadiusPx = px(if (ltr) bottomEnd else bottomStart),
            bottomLeftRadiusPx = px(if (ltr) bottomStart else bottomEnd),
            smoothing = smoothing,
        )
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean =
        other is SquircleShape &&
            topStart == other.topStart &&
            topEnd == other.topEnd &&
            bottomEnd == other.bottomEnd &&
            bottomStart == other.bottomStart &&
            smoothing == other.smoothing

    override fun hashCode(): Int {
        var result = topStart.hashCode()
        result = 31 * result + topEnd.hashCode()
        result = 31 * result + bottomEnd.hashCode()
        result = 31 * result + bottomStart.hashCode()
        result = 31 * result + smoothing.hashCode()
        return result
    }

    override fun toString(): String =
        "SquircleShape(topStart=$topStart, topEnd=$topEnd, " +
            "bottomEnd=$bottomEnd, bottomStart=$bottomStart, smoothing=$smoothing)"

    companion object {
        const val DEFAULT_SMOOTHING = 0.6f
    }
}

/**
 * Concentric radius rule: a rounded surface nested inside another with
 * [padding] of inset on the corner axes keeps a constant gap to the
 * outer corner only when inner = outer - padding (floored at 0).
 * Applies where the inner surface actually sits in the outer corner
 * zone; pills/circles and elements far from the corners are exempt.
 */
fun concentricRadius(outer: Dp, padding: Dp): Dp =
    if (outer > padding) outer - padding else 0.dp

/** Pure squircle geometry, kept Android-free so unit tests can pin it. */
object SquircleGeometry {

    /** Polyline segments per corner; sagitta at 24dp radius is < 0.1dp. */
    const val SEGMENTS_PER_CORNER = 16

    /** Superellipse exponent: 2 (circle) at smoothing 0, 4 at the 0.6 default. */
    fun exponent(smoothing: Float): Float =
        2f + (10f / 3f) * smoothing.coerceIn(0f, 1f)

    /** How far along each edge the corner starts, for a nominal [radius]. */
    fun cornerExtent(radius: Float, smoothing: Float): Float =
        radius.coerceAtLeast(0f) * (1f + 0.75f * smoothing.coerceIn(0f, 1f))

    /**
     * Points of one corner in its local square, from (0, extent) on one
     * edge to (extent, 0) on the other, for a corner whose square's
     * outer vertex is the origin. Monotonic in both axes and inside
     * the square, so transforms of it never leave the surface bounds.
     */
    fun cornerPoints(
        extent: Float,
        smoothing: Float,
        segments: Int = SEGMENTS_PER_CORNER,
    ): List<Offset> {
        if (extent <= 0f) return listOf(Offset.Zero, Offset.Zero)
        val power = 2f / exponent(smoothing)
        return (0..segments).map { i ->
            val theta = PI + (PI / 2.0) * i / segments
            val c = cos(theta)
            val s = sin(theta)
            Offset(
                x = (extent + extent * sign(c) * abs(c).pow(power.toDouble()))
                    .toFloat().coerceIn(0f, extent),
                y = (extent + extent * sign(s) * abs(s).pow(power.toDouble()))
                    .toFloat().coerceIn(0f, extent),
            )
        }
    }

    /**
     * Corner extents (top-left, top-right, bottom-right, bottom-left)
     * for [radiiPx] on a width x height surface, shrunk per corner so
     * the two extents sharing any edge never overlap along that edge.
     */
    fun fittedExtents(
        width: Float,
        height: Float,
        radiiPx: List<Float>,
        smoothing: Float,
    ): List<Float> {
        require(radiiPx.size == 4) { "expected 4 corner radii, got ${radiiPx.size}" }
        val extents = radiiPx.map { cornerExtent(it, smoothing) }
        fun edgeScale(a: Float, b: Float, length: Float): Float =
            if (a + b > length && a + b > 0f) (length / (a + b)).coerceAtLeast(0f) else 1f
        val top = edgeScale(extents[0], extents[1], width)
        val right = edgeScale(extents[1], extents[2], height)
        val bottom = edgeScale(extents[2], extents[3], width)
        val left = edgeScale(extents[3], extents[0], height)
        val scales = listOf(
            minOf(top, left),
            minOf(top, right),
            minOf(right, bottom),
            minOf(bottom, left),
        )
        return extents.mapIndexed { index, extent -> extent * scales[index] }
    }
}

/**
 * Squircle outline of [rect] with per-corner nominal radii in px.
 * Shared by [SquircleShape] and the composer morph clip, so the sheet
 * morphs between exactly the corner language of the FAB/card it came
 * from and the 32dp sheet it becomes.
 */
fun squirclePath(
    rect: Rect,
    topLeftRadiusPx: Float,
    topRightRadiusPx: Float,
    bottomRightRadiusPx: Float,
    bottomLeftRadiusPx: Float,
    smoothing: Float = SquircleShape.DEFAULT_SMOOTHING,
): Path {
    val extents = SquircleGeometry.fittedExtents(
        width = rect.width,
        height = rect.height,
        radiiPx = listOf(
            topLeftRadiusPx,
            topRightRadiusPx,
            bottomRightRadiusPx,
            bottomLeftRadiusPx,
        ),
        smoothing = smoothing,
    )
    val (topLeft, topRight, bottomRight, bottomLeft) = extents
    fun corner(extent: Float) = SquircleGeometry.cornerPoints(extent, smoothing)

    return Path().apply {
        // Clockwise from the end of the top-left corner.
        moveTo(rect.left + topLeft, rect.top)
        lineTo(rect.right - topRight, rect.top)
        corner(topRight).forEach { p -> lineTo(rect.right - p.y, rect.top + p.x) }
        lineTo(rect.right, rect.bottom - bottomRight)
        corner(bottomRight).forEach { p -> lineTo(rect.right - p.x, rect.bottom - p.y) }
        lineTo(rect.left + bottomLeft, rect.bottom)
        corner(bottomLeft).forEach { p -> lineTo(rect.left + p.y, rect.bottom - p.x) }
        lineTo(rect.left, rect.top + topLeft)
        corner(topLeft).forEach { p -> lineTo(rect.left + p.x, rect.top + p.y) }
        close()
    }
}
