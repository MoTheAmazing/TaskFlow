package com.taskflow.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the leave/return visuals and ghost ordering: a leaving card
 * shrinks, sinks and fades as its height collapses; a returning card
 * expands back (spatial overshoot allowed, alpha never overshoots);
 * ghosts hold their old slot while siblings spring around them.
 */
class LeaveReturnTest {
    @Test
    fun atRestCardIsUntransformed() {
        val visuals = leaveReturnVisuals(spatialProgress = 1f, alphaProgress = 1f)
        assertEquals(1f, visuals.heightFraction, 0f)
        assertEquals(1f, visuals.scale, 0f)
        assertEquals(0f, visuals.translationYDp, 0f)
        assertEquals(1f, visuals.alpha, 0f)
    }

    @Test
    fun fullyLeftCardIsCollapsedShrunkSunkAndInvisible() {
        val visuals = leaveReturnVisuals(spatialProgress = 0f, alphaProgress = 0f)
        assertEquals(0f, visuals.heightFraction, 0f)
        assertEquals(0.94f, visuals.scale, 0.0001f)
        assertEquals(10f, visuals.translationYDp, 0f)
        assertEquals(0f, visuals.alpha, 0f)
    }

    @Test
    fun midLeaveIsBetweenRestAndGone() {
        val visuals = leaveReturnVisuals(spatialProgress = 0.5f, alphaProgress = 0.5f)
        assertEquals(0.5f, visuals.heightFraction, 0f)
        assertTrue(visuals.scale in 0.94f..1f)
        assertEquals(5f, visuals.translationYDp, 0f)
        assertEquals(0.5f, visuals.alpha, 0f)
    }

    @Test
    fun spatialOvershootExpandsHeightButAlphaNeverOvershoots() {
        // Return spring overshooting past 1: height/scale may pass
        // their targets, alpha (effects) clamps at 1.
        val visuals = leaveReturnVisuals(spatialProgress = 1.04f, alphaProgress = 1.04f)
        assertEquals(1.04f, visuals.heightFraction, 0.0001f)
        assertTrue(visuals.scale > 1f)
        assertEquals(0f, visuals.translationYDp, 0f)
        assertEquals(1f, visuals.alpha, 0f)
    }

    @Test
    fun spatialUndershootNeverReportsNegativeHeightOrAlpha() {
        val visuals = leaveReturnVisuals(spatialProgress = -0.03f, alphaProgress = -0.03f)
        assertEquals(0f, visuals.heightFraction, 0f)
        assertEquals(0f, visuals.alpha, 0f)
        assertEquals(10f, visuals.translationYDp, 0f)
    }

    @Test
    fun ghostHoldsItsOldSlot() {
        // b completed: displayed order keeps b between a and c while
        // it collapses, so siblings glide rather than jump.
        val displayed = mergeDisplayedKeys(
            itemKeys = listOf("a", "c"),
            leaving = listOf("b" to 1),
        )
        assertEquals(listOf("a", "b", "c"), displayed)
    }

    @Test
    fun multipleGhostsKeepTheirRelativeSlots() {
        val displayed = mergeDisplayedKeys(
            itemKeys = listOf("a", "d"),
            leaving = listOf("c" to 2, "b" to 1),
        )
        assertEquals(listOf("a", "b", "c", "d"), displayed)
    }

    @Test
    fun ghostIndexClampsWhenListShrinksPastIt() {
        val displayed = mergeDisplayedKeys(
            itemKeys = listOf("a"),
            leaving = listOf("z" to 9),
        )
        assertEquals(listOf("a", "z"), displayed)
    }

    @Test
    fun noGhostsMeansDataOrder() {
        val displayed = mergeDisplayedKeys(
            itemKeys = listOf("b", "a"),
            leaving = emptyList(),
        )
        assertEquals(listOf("b", "a"), displayed)
    }
}
