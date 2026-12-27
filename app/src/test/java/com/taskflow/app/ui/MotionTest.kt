package com.taskflow.app.ui

import org.junit.Assert.assertEquals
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
        assertEquals(1f, Motion.morph<Float>().dampingRatio, 0f)
    }

    @Test
    fun spatialSpringsMayOvershootExceptPlacement() {
        assertTrue(Motion.standard<Float>().dampingRatio < 1f)
        assertTrue(Motion.snappy<Float>().dampingRatio < 1f)
        assertTrue(Motion.popIn<Float>().dampingRatio < 1f)
        assertTrue(Motion.leaveReturn<Float>().dampingRatio < 1f)
        assertTrue(Motion.pop<Float>().dampingRatio < 1f)
        assertEquals(1f, Motion.gentle<Float>().dampingRatio, 0f)
    }

    @Test
    fun popIsBouncierThanPopInIsBouncierThanSnappy() {
        assertTrue(Motion.pop<Float>().dampingRatio < Motion.popIn<Float>().dampingRatio)
        assertTrue(Motion.popIn<Float>().dampingRatio < Motion.snappy<Float>().dampingRatio)
    }
}
