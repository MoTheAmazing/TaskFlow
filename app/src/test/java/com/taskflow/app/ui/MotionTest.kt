package com.taskflow.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the M3 Expressive split documented in [Motion]: effects springs
 * (colour/alpha/progress) are critically damped and never overshoot;
 * spatial springs may overshoot, except placement ([Motion.gentle]).
 */
class MotionTest {
    @Test
    fun effectsSpringsNeverOvershoot() {
        assertEquals(1f, Motion.effects<Float>().dampingRatio, 0f)
        assertEquals(1f, Motion.effects<Float>(leaving = true).dampingRatio, 0f)
        assertEquals(1f, Motion.effects<Float>(leaving = false).dampingRatio, 0f)
        assertEquals(1f, Motion.morph<Float>().dampingRatio, 0f)
    }

    @Test
    fun spatialSpringsMayOvershootExceptPlacement() {
        assertTrue(Motion.standard<Float>().dampingRatio < 1f)
        assertTrue(Motion.snappy<Float>().dampingRatio < 1f)
        assertTrue(Motion.popIn<Float>().dampingRatio < 1f)
        assertTrue(Motion.leaveReturn<Float>(leaving = true).dampingRatio < 1f)
        assertTrue(Motion.leaveReturn<Float>(leaving = false).dampingRatio < 1f)
        assertTrue(Motion.pop<Float>().dampingRatio < 1f)
        assertEquals(1f, Motion.gentle<Float>().dampingRatio, 0f)
    }

    @Test
    fun popIsBouncierThanPopInIsBouncierThanSnappy() {
        assertTrue(Motion.pop<Float>().dampingRatio < Motion.popIn<Float>().dampingRatio)
        assertTrue(Motion.popIn<Float>().dampingRatio < Motion.snappy<Float>().dampingRatio)
    }

    // ---- Gesture projection (offset + velocity * 0.15s) ----

    @Test
    fun projectedLandingExtendsOffsetByVelocity() {
        assertEquals(100f, Motion.projectedLanding(100f, 0f), 0.001f)
        // 1000px/s for 0.15s carries another 150px.
        assertEquals(250f, Motion.projectedLanding(100f, 1000f), 0.001f)
        assertEquals(-50f, Motion.projectedLanding(100f, -1000f), 0.001f)
        assertEquals(0.15f, Motion.PROJECTION_SECONDS, 0f)
    }

    @Test
    fun sheetDismissesOnProjectedLandingNotOffsetAlone() {
        val threshold = 216f // 72dp at 3x
        // Slow drag past the threshold dismisses, short of it settles.
        assertTrue(Motion.sheetShouldDismiss(220f, 0f, threshold))
        assertFalse(Motion.sheetShouldDismiss(100f, 0f, threshold))
        // Short fast flick: projected 60 + 1200*0.15 = 240 > threshold.
        assertTrue(Motion.sheetShouldDismiss(60f, 1200f, threshold))
        // Long drag flicked back up: projected 260 - 600*0.15 = 170.
        assertFalse(Motion.sheetShouldDismiss(260f, -600f, threshold))
        // Exactly at the projected threshold settles (strictly past).
        assertFalse(Motion.sheetShouldDismiss(216f, 0f, threshold))
    }

    @Test
    fun weekSwipeDirectionUsesProjectedLanding() {
        // Slow drags past 72px change week, direction by drag sign.
        assertEquals(1, Motion.weekSwipeDirection(-80f, 0f))
        assertEquals(-1, Motion.weekSwipeDirection(80f, 0f))
        assertEquals(0, Motion.weekSwipeDirection(-40f, 0f))
        // Short flick left: projected -30 - 400*0.15 = -90.
        assertEquals(1, Motion.weekSwipeDirection(-30f, -400f))
        // Long drag left flicked back right: projected -100 + 45 = -55.
        assertEquals(0, Motion.weekSwipeDirection(-100f, 300f))
        // Cancelled swipe (no velocity, small drag) stays.
        assertEquals(0, Motion.weekSwipeDirection(10f, 0f))
    }

    // ---- Settle threshold ----

    @Test
    fun settledWithinHalfPixelAtLowSpeedOnly() {
        assertTrue(Motion.isSettledPx(0.5f, 0f))
        assertTrue(Motion.isSettledPx(-0.4f, 40f))
        assertFalse(Motion.isSettledPx(0.6f, 0f))
        // Close but moving fast is not settled: it will pass through.
        assertFalse(Motion.isSettledPx(0.2f, 500f))
        assertTrue(Motion.isSettledProgress(0.001f, 0.01f))
        assertFalse(Motion.isSettledProgress(0.01f, 0f))
        assertFalse(Motion.isSettledProgress(0f, 1f))
    }

    @Test
    fun pixelAndProgressTokensCarrySettleThresholds() {
        assertTrue(Motion.standardPx().visibilityThreshold == Motion.SETTLE_DISTANCE_PX)
        assertTrue(Motion.sheetSettle().visibilityThreshold == Motion.SETTLE_DISTANCE_PX)
        assertEquals(1f, Motion.sheetSettle().dampingRatio, 0f)
        assertTrue(
            Motion.leaveReturnProgress(leaving = true).visibilityThreshold ==
                Motion.SETTLE_DISTANCE_PROGRESS
        )
        assertTrue(
            Motion.effectsProgress(leaving = false).visibilityThreshold ==
                Motion.SETTLE_DISTANCE_PROGRESS
        )
        assertEquals(1f, Motion.effectsProgress(leaving = true).dampingRatio, 0f)
    }

    // ---- Velocity continuity ----

    @Test
    fun continuityPreservesVelocityThroughReversal() {
        // Moving down (+300) retargeted up to 0: velocity kept exactly,
        // the spring decelerates and returns instead of resetting.
        assertEquals(
            300f,
            Motion.continuityVelocity(
                current = 100f, target = 0f, currentVelocity = 300f, stiffness = 500f,
            ),
            0.001f,
        )
        // Same with the first-frame seed on: a reversal is never seeded over.
        assertEquals(
            300f,
            Motion.continuityVelocity(
                current = 100f, target = 0f, currentVelocity = 300f,
                stiffness = 500f, seedFirstFrame = true,
            ),
            0.001f,
        )
    }

    @Test
    fun continuityKeepsReleaseVelocityTowardTarget() {
        // Finger flicking up at -800 into the settle: handed over as-is.
        assertEquals(
            -800f,
            Motion.continuityVelocity(
                current = 100f, target = 0f, currentVelocity = -800f, stiffness = 500f,
            ),
            0.001f,
        )
    }

    @Test
    fun continuitySeedsFirstFrameFromRest() {
        val seeded = Motion.continuityVelocity(
            current = 0f, target = 90f, currentVelocity = 0f,
            stiffness = 500f, seedFirstFrame = true,
        )
        // 6% of sqrt(500) * 90 ~= 121px/s toward the target.
        assertTrue(seeded > 100f)
        assertTrue(seeded < 150f)
        // Without the seed, rest stays rest.
        assertEquals(
            0f,
            Motion.continuityVelocity(
                current = 0f, target = 90f, currentVelocity = 0f, stiffness = 500f,
            ),
            0.001f,
        )
        // A velocity already above the seed is not slowed to it.
        assertEquals(
            400f,
            Motion.continuityVelocity(
                current = 0f, target = 90f, currentVelocity = 400f,
                stiffness = 500f, seedFirstFrame = true,
            ),
            0.001f,
        )
    }

    @Test
    fun continuityCapsTowardVelocitySoSheetCannotCrossTarget() {
        // 100px out, flicked up at -5000: capped at sqrt(500)*100,
        // the most a critically damped spring takes without crossing.
        val capped = Motion.continuityVelocity(
            current = 100f, target = 0f, currentVelocity = -5000f,
            stiffness = 500f, capTowardVelocity = true,
        )
        assertEquals(-2236.07f, capped, 1f)
        // Uncapped (nav pill overshoot is welcome) keeps the fling.
        assertEquals(
            -5000f,
            Motion.continuityVelocity(
                current = 100f, target = 0f, currentVelocity = -5000f, stiffness = 500f,
            ),
            0.001f,
        )
    }

    @Test
    fun leavingIsFasterThanReturning() {
        assertTrue(
            Motion.leaveReturn<Float>(leaving = true).stiffness >
                Motion.leaveReturn<Float>(leaving = false).stiffness
        )
        assertTrue(
            Motion.effects<Float>(leaving = true).stiffness >
                Motion.effects<Float>(leaving = false).stiffness
        )
    }
}
