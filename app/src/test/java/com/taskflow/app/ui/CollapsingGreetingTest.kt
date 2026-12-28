package com.taskflow.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the collapsing-greeting math: progress is a clamped pure
 * function of scroll offset, every transform hits its exact end
 * values (so rest and collapsed states match the pre-change layout
 * and the top-bar slot), fades are monotonic, and reduced motion
 * removes all scale/translation while keeping the fades.
 */
class CollapsingGreetingTest {
    private val eps = 0.0001f

    @Test
    fun progressIsClampedScrollFraction() {
        assertEquals(0f, greetingCollapseProgress(0, 0, 112f), eps)
        assertEquals(0.5f, greetingCollapseProgress(0, 56, 112f), eps)
        assertEquals(1f, greetingCollapseProgress(0, 112, 112f), eps)
        assertEquals(1f, greetingCollapseProgress(0, 400, 112f), eps)
        assertEquals(0f, greetingCollapseProgress(0, -20, 112f), eps)
    }

    @Test
    fun progressPinsAtOneOnceHeaderScrollsOff() {
        assertEquals(1f, greetingCollapseProgress(1, 0, 112f), eps)
        assertEquals(1f, greetingCollapseProgress(7, 13, 112f), eps)
    }

    @Test
    fun progressWithZeroDistanceSnaps() {
        assertEquals(0f, greetingCollapseProgress(0, 0, 0f), eps)
        assertEquals(1f, greetingCollapseProgress(0, 1, 0f), eps)
        assertEquals(1f, greetingCollapseProgress(2, 0, 0f), eps)
    }

    @Test
    fun greetingForHourBoundaries() {
        assertEquals("Good evening", greetingForHour(4))
        assertEquals("Good morning", greetingForHour(5))
        assertEquals("Good morning", greetingForHour(11))
        assertEquals("Good afternoon", greetingForHour(12))
        assertEquals("Good afternoon", greetingForHour(16))
        assertEquals("Good evening", greetingForHour(17))
        assertEquals("Good evening", greetingForHour(0))
    }

    @Test
    fun restStateIsIdentity() {
        assertEquals(1f, greetingScale(0f, reducedMotion = false), eps)
        assertEquals(0f, greetingTranslationYDp(0f, reducedMotion = false), eps)
        assertEquals(1f, greetingAlpha(0f, reducedMotion = false), eps)
        assertEquals(1f, subtitleAlpha(0f), eps)
        assertEquals(0f, subtitleTranslationYDp(0f, reducedMotion = false), eps)
        assertEquals(1f, topBarLogoAlpha(0f, reducedMotion = false), eps)
        assertEquals(1f, topBarLogoScale(0f, reducedMotion = false), eps)
        assertEquals(0f, compactGreetingAlpha(0f, reducedMotion = false), eps)
    }

    @Test
    fun collapsedStateLandsInTopBarSlot() {
        // 28sp headlineMedium scaled to 20sp titleLarge, drifted up
        // 8dp so its centre matches the bar centre (see geometry
        // note in CollapsingGreeting.kt).
        assertEquals(20f / 28f, greetingScale(1f, reducedMotion = false), eps)
        assertEquals(-8f, greetingTranslationYDp(1f, reducedMotion = false), eps)
        assertEquals(0f, greetingAlpha(1f, reducedMotion = false), eps)
        assertEquals(0f, subtitleAlpha(1f), eps)
        assertEquals(0f, topBarLogoAlpha(1f, reducedMotion = false), eps)
        assertEquals(1f, compactGreetingAlpha(1f, reducedMotion = false), eps)
        assertEquals(0f, compactGreetingTranslationYDp(1f, reducedMotion = false), eps)
        assertEquals(1f, compactGreetingScale(1f, reducedMotion = false), eps)
    }

    @Test
    fun subtitleLeavesBeforeGreetingLands() {
        assertEquals(0f, subtitleAlpha(0.45f), eps)
        assertTrue(greetingAlpha(0.45f, reducedMotion = false) > 0.99f)
        assertTrue(compactGreetingAlpha(0.45f, reducedMotion = false) < 0.01f)
    }

    @Test
    fun logoLeavesBeforeCompactGreetingArrives() {
        assertEquals(0f, topBarLogoAlpha(0.5f, reducedMotion = false), eps)
        assertEquals(0f, compactGreetingAlpha(0.5f, reducedMotion = false), eps)
        assertTrue(topBarLogoAlpha(0.3f, reducedMotion = false) in 0.01f..0.99f)
        assertTrue(compactGreetingAlpha(0.75f, reducedMotion = false) in 0.01f..0.99f)
    }

    @Test
    fun transformsAreMonotonicAcrossScroll() {
        var previousScale = Float.MAX_VALUE
        var previousGreetingAlpha = Float.MAX_VALUE
        var previousSubtitleAlpha = Float.MAX_VALUE
        var previousCompactAlpha = -1f
        for (step in 0..20) {
            val progress = step / 20f
            val scale = greetingScale(progress, reducedMotion = false)
            val greetingAlpha = greetingAlpha(progress, reducedMotion = false)
            val subtitleAlpha = subtitleAlpha(progress)
            val compactAlpha = compactGreetingAlpha(progress, reducedMotion = false)
            assertTrue(scale <= previousScale + eps)
            assertTrue(greetingAlpha <= previousGreetingAlpha + eps)
            assertTrue(subtitleAlpha <= previousSubtitleAlpha + eps)
            assertTrue(compactAlpha >= previousCompactAlpha - eps)
            previousScale = scale
            previousGreetingAlpha = greetingAlpha
            previousSubtitleAlpha = subtitleAlpha
            previousCompactAlpha = compactAlpha
        }
    }

    @Test
    fun smoothStepHasZeroSlopeEndsAndMidpoint() {
        assertEquals(0f, collapseSmoothStep(0f), eps)
        assertEquals(0.5f, collapseSmoothStep(0.5f), eps)
        assertEquals(1f, collapseSmoothStep(1f), eps)
        assertEquals(0f, collapseSmoothStep(-1f), eps)
        assertEquals(1f, collapseSmoothStep(2f), eps)
    }

    @Test
    fun reducedMotionFadesWithoutScaleOrTranslation() {
        for (step in 0..10) {
            val progress = step / 10f
            assertEquals(1f, greetingScale(progress, reducedMotion = true), eps)
            assertEquals(0f, greetingTranslationYDp(progress, reducedMotion = true), eps)
            assertEquals(0f, subtitleTranslationYDp(progress, reducedMotion = true), eps)
            assertEquals(1f, topBarLogoScale(progress, reducedMotion = true), eps)
            assertEquals(0f, topBarLogoTranslationYDp(progress, reducedMotion = true), eps)
            assertEquals(0f, compactGreetingTranslationYDp(progress, reducedMotion = true), eps)
            assertEquals(1f, compactGreetingScale(progress, reducedMotion = true), eps)
        }
        // Fades still complete, earlier than the full-motion swap.
        assertEquals(1f, greetingAlpha(0f, reducedMotion = true), eps)
        assertEquals(0f, greetingAlpha(0.7f, reducedMotion = true), eps)
        assertEquals(0f, topBarLogoAlpha(0.6f, reducedMotion = true), eps)
        assertEquals(1f, compactGreetingAlpha(0.7f, reducedMotion = true), eps)
    }
}
