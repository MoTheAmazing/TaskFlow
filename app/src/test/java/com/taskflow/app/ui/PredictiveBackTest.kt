package com.taskflow.app.ui

import androidx.activity.BackEventCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PredictiveBackTest {
    @Test
    fun easedEndpointsAndBoost() {
        assertEquals(0f, predictiveEased(0f), 0.001f)
        assertEquals(1f, predictiveEased(1f), 0.001f)
        // Threshold boost: movement is visible immediately.
        assertTrue(predictiveEased(0.01f) > 0.05f)
        // Monotonic and clamped.
        var previous = 0f
        for (step in 0..20) {
            val value = predictiveEased(step / 20f)
            assertTrue(value >= previous)
            previous = value
        }
        assertEquals(1f, predictiveEased(2f), 0.001f)
        assertEquals(0f, predictiveEased(-1f), 0.001f)
    }

    @Test
    fun translationFlipsWithEdge() {
        val left = predictiveTranslationFraction(1f, BackEventCompat.EDGE_LEFT, false)
        val right = predictiveTranslationFraction(1f, BackEventCompat.EDGE_RIGHT, false)
        assertEquals(0.20f, left, 0.001f)
        assertEquals(-0.20f, right, 0.001f)
        assertEquals(
            0f,
            predictiveTranslationFraction(1f, BackEventCompat.EDGE_LEFT, true),
            0.001f,
        )
    }

    @Test
    fun scaleAndCornerEndpoints() {
        assertEquals(1f, predictiveScale(0f, false), 0.001f)
        assertEquals(0.92f, predictiveScale(1f, false), 0.001f)
        assertEquals(1f, predictiveScale(1f, true), 0.001f)
        assertEquals(0f, predictiveCornerDp(0f, false), 0.001f)
        assertEquals(32f, predictiveCornerDp(1f, false), 0.001f)
        assertEquals(0f, predictiveCornerDp(1f, true), 0.001f)
    }

    @Test
    fun underlayClearsWithProgress() {
        assertEquals(0.25f, predictiveUnderlayDim(0f), 0.001f)
        assertEquals(0f, predictiveUnderlayDim(1f), 0.001f)
        assertEquals(12f, predictiveUnderlayBlurDp(0f), 0.001f)
        assertEquals(0f, predictiveUnderlayBlurDp(1f), 0.001f)
        assertEquals(0.96f, predictiveUnderlayScale(0f), 0.001f)
        assertEquals(1f, predictiveUnderlayScale(1f), 0.001f)
    }

    @Test
    fun foregroundStaysOpaqueExceptReducedMotion() {
        // Fading over the underlay ghosted both pages' text.
        assertEquals(1f, predictiveForegroundAlpha(0f, false), 0.001f)
        assertEquals(1f, predictiveForegroundAlpha(0.85f, false), 0.001f)
        assertEquals(1f, predictiveForegroundAlpha(1f, false), 0.001f)
        assertEquals(1f, predictiveForegroundAlpha(0.65f, true), 0.001f)
        assertTrue(predictiveForegroundAlpha(0.85f, true) in 0.3f..0.4f)
        assertEquals(0f, predictiveForegroundAlpha(1f, true), 0.001f)
    }

    @Test
    fun commitSlidesFullyOffScreenFromScrubPosition() {
        val start = 0.4f
        // Continuous with the scrub at release.
        assertEquals(
            predictiveTranslationFraction(start, BackEventCompat.EDGE_LEFT, false),
            predictiveCommitTranslationFraction(start, start, BackEventCompat.EDGE_LEFT, false),
            0.001f,
        )
        // Fully off screen at the swap, both edges.
        assertEquals(
            1.08f,
            predictiveCommitTranslationFraction(1f, start, BackEventCompat.EDGE_LEFT, false),
            0.001f,
        )
        assertEquals(
            -1.08f,
            predictiveCommitTranslationFraction(1f, start, BackEventCompat.EDGE_RIGHT, false),
            0.001f,
        )
        // Monotonic through the exit; reduced motion never slides.
        var previous = 0f
        for (step in 0..20) {
            val value = predictiveCommitTranslationFraction(
                start + (1f - start) * step / 20f, start,
                BackEventCompat.EDGE_LEFT, false,
            )
            assertTrue(value >= previous)
            previous = value
        }
        assertEquals(
            0f,
            predictiveCommitTranslationFraction(1f, start, BackEventCompat.EDGE_LEFT, true),
            0.001f,
        )
    }
}
