package com.taskflow.app.ui

import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SquircleShapeTest {

    @Test
    fun smoothingZeroIsACircle() {
        // Exponent 2 and extent == radius: every point sits on the
        // circle of that radius centred in the corner square.
        assertEquals(2f, SquircleGeometry.exponent(0f), 0.001f)
        assertEquals(24f, SquircleGeometry.cornerExtent(24f, 0f), 0.001f)
        SquircleGeometry.cornerPoints(extent = 24f, smoothing = 0f).forEach { p ->
            assertEquals(24f, hypot(p.x - 24f, p.y - 24f), 0.01f)
        }
    }

    @Test
    fun defaultSmoothingIsFullerAndSpreadsFurtherThanACircle() {
        val smoothing = SquircleShape.DEFAULT_SMOOTHING
        assertEquals(4f, SquircleGeometry.exponent(smoothing), 0.001f)
        // 24dp nominal radius reaches 1.45x as far along each edge.
        val extent = SquircleGeometry.cornerExtent(24f, smoothing)
        assertEquals(34.8f, extent, 0.01f)

        val points = SquircleGeometry.cornerPoints(extent, smoothing)
        assertEquals(0f, points.first().x, 0.01f)
        assertEquals(extent, points.first().y, 0.01f)
        assertEquals(extent, points.last().x, 0.01f)
        assertEquals(0f, points.last().y, 0.01f)
        // Diagonal point sits closer to the corner than a 24dp
        // circle's (24 - 24/sqrt(2) = 7.03 from each edge): fuller.
        val diagonal = points[points.size / 2]
        assertEquals(diagonal.x, diagonal.y, 0.01f)
        assertTrue("diagonal ${diagonal.x} should be fuller than circle", diagonal.x < 7.03f)
        assertTrue("diagonal ${diagonal.x} should not collapse to the corner", diagonal.x > 4f)
    }

    @Test
    fun cornerPointsStayInBoundsAndMonotonic() {
        val extent = SquircleGeometry.cornerExtent(32f, SquircleShape.DEFAULT_SMOOTHING)
        val points = SquircleGeometry.cornerPoints(extent, SquircleShape.DEFAULT_SMOOTHING)
        points.forEach { p ->
            assertTrue(p.x in 0f..extent && p.y in 0f..extent)
        }
        points.zipWithNext().forEach { (a, b) ->
            assertTrue(b.x >= a.x && b.y <= a.y)
        }
    }

    @Test
    fun fittedExtentsNeverOverlapAlongAnEdge() {
        // FAB-sized square wearing the large (24dp) token: raw extents
        // would be 34.8 a side, so they shrink to meet at the middle.
        val fab = SquircleGeometry.fittedExtents(
            width = 56f,
            height = 56f,
            radiiPx = listOf(24f, 24f, 24f, 24f),
            smoothing = SquircleShape.DEFAULT_SMOOTHING,
        )
        fab.forEach { assertEquals(28f, it, 0.01f) }

        // Segmented row: 24dp top corners, 4dp bottom, wide and short.
        // Only the vertical edges are tight (34.8 + 5.8 > 68? no), so
        // extents pass through unshrunk.
        val segment = SquircleGeometry.fittedExtents(
            width = 360f,
            height = 68f,
            radiiPx = listOf(24f, 24f, 4f, 4f),
            smoothing = SquircleShape.DEFAULT_SMOOTHING,
        )
        assertEquals(34.8f, segment[0], 0.01f)
        assertEquals(5.8f, segment[2], 0.01f)

        // Degenerate sizes stay finite and non-negative.
        val zero = SquircleGeometry.fittedExtents(
            width = 0f,
            height = 0f,
            radiiPx = listOf(24f, 24f, 24f, 24f),
            smoothing = SquircleShape.DEFAULT_SMOOTHING,
        )
        zero.forEach { assertEquals(0f, it, 0.001f) }
    }

    @Test
    fun concentricRadiusSubtractsPaddingAndFloorsAtZero() {
        // The audited nestings: dialog, momentum, composer, widget.
        assertEquals(20.dp, concentricRadius(32.dp, 12.dp))
        assertEquals(12.dp, concentricRadius(32.dp, 20.dp))
        assertEquals(10.dp, concentricRadius(24.dp, 14.dp))
        assertEquals(0.dp, concentricRadius(12.dp, 20.dp))
    }

    @Test
    fun copyPreservesSmoothingAndSmoothingBreaksEquality() {
        // CornerSize has no value equality in Compose, so shape
        // equality is instance-based for corners (same as
        // RoundedCornerShape); what we pin is that copy() — which
        // shape interpolation goes through — keeps the smoothing,
        // and that smoothing participates in equality.
        val shape = SquircleShape(24.dp)
        assertEquals(shape, shape.copy())
        assertEquals(shape.hashCode(), shape.copy().hashCode())
        assertEquals(
            SquircleShape.DEFAULT_SMOOTHING,
            shape.copy().smoothing,
            0.001f,
        )
        assertTrue(shape != SquircleShape(24.dp, smoothing = 0f))
    }
}
