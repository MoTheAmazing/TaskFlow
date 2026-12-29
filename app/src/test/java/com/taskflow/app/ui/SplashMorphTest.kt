package com.taskflow.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplashMorphTest {
    @Test
    fun endpointsMatchExpectedScaleAndCornerShape() {
        assertEquals(SplashMorph.INITIAL_SCALE, SplashMorph.scaleFor(0f), 0.001f)
        assertEquals(SplashMorph.FINAL_SCALE, SplashMorph.scaleFor(1f), 0.001f)
        assertEquals(SplashMorph.INITIAL_CORNER_DP, SplashMorph.cornerRadiusDpFor(0f), 0.001f)
        assertEquals(SplashMorph.FINAL_CORNER_DP, SplashMorph.cornerRadiusDpFor(1f), 0.001f)
    }

    @Test
    fun cornerRadiusStaysClampedDuringSpringOvershoot() {
        assertEquals(SplashMorph.INITIAL_CORNER_DP, SplashMorph.cornerRadiusDpFor(-0.2f), 0.001f)
        assertTrue(SplashMorph.cornerRadiusDpFor(1.1f) >= 0f)
    }

    @Test
    fun usesStandardSpatialSpringToken() {
        val spec = Motion.standard<Float>()
        assertEquals(0.9f, spec.dampingRatio, 0f)
        assertEquals(500f, spec.stiffness, 0f)
    }
}
