package com.taskflow.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the collapsing-greeting math: ONE greeting text, always
 * solid in full motion (no duplicate, no crossfade), shrinking
 * 28sp -> 20sp and pinning below the top bar — never into the
 * logo's slot. Progress is a clamped pure function of scroll
 * offset, transforms are monotonic, and reduced motion removes
 * scale/translation/strip while keeping the fade-out.
 */
class CollapsingGreetingTest {
    private val eps = 0.0001f

    @Test
    fun progressIsClampedScrollFraction() {
        assertEquals(0f, greetingCollapseProgress(0, 0, 144f), eps)
        assertEquals(0.5f, greetingCollapseProgress(0, 72, 144f), eps)
        assertEquals(1f, greetingCollapseProgress(0, 144, 144f), eps)
        assertEquals(1f, greetingCollapseProgress(0, 400, 144f), eps)
        assertEquals(0f, greetingCollapseProgress(0, -20, 144f), eps)
    }

    @Test
    fun progressPinsAtOneOnceHeaderScrollsOff() {
        assertEquals(1f, greetingCollapseProgress(1, 0, 144f), eps)
        assertEquals(1f, greetingCollapseProgress(7, 13, 144f), eps)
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
        assertEquals(0f, greetingStripAlpha(0f, reducedMotion = false), eps)
        assertEquals(1f, subtitleAlpha(0f), eps)
        assertEquals(0f, subtitleTranslationYDp(0f, reducedMotion = false), eps)
    }

    @Test
    fun collapsedStatePinsBelowTopBarStillSolid() {
        // 28sp headlineMedium scaled to 20sp titleLarge, risen
        // 12dp: top 88 -> 76, just below the 72dp top bar. The
        // logo slot is never touched and the single greeting
        // never fades — it is the same object, smaller.
        assertEquals(20f / 28f, greetingScale(1f, reducedMotion = false), eps)
        assertEquals(-12f, greetingTranslationYDp(1f, reducedMotion = false), eps)
        assertEquals(1f, greetingAlpha(1f, reducedMotion = false), eps)
        assertEquals(1f, greetingStripAlpha(1f, reducedMotion = false), eps)
        assertEquals(0f, subtitleAlpha(1f), eps)
    }

    @Test
    fun greetingNeverFadesMidCollapse() {
        // The mid-scroll screenshot bug was two greetings, one
        // blurry and one sharp. There is now exactly one text and
        // it stays fully opaque at every progress value.
        for (step in 0..20) {
            assertEquals(1f, greetingAlpha(step / 20f, reducedMotion = false), eps)
        }
    }

    @Test
    fun subtitleLeavesBeforeGreetingPins() {
        assertEquals(0f, subtitleAlpha(0.45f), eps)
        assertTrue(greetingScale(0.45f, reducedMotion = false) > GREETING_COLLAPSED_SCALE)
    }

    @Test
    fun transformsAreMonotonicAcrossScroll() {
        var previousScale = Float.MAX_VALUE
        var previousTranslation = Float.MAX_VALUE
        var previousSubtitleAlpha = Float.MAX_VALUE
        var previousStripAlpha = -1f
        for (step in 0..20) {
            val progress = step / 20f
            val scale = greetingScale(progress, reducedMotion = false)
            val translation = greetingTranslationYDp(progress, reducedMotion = false)
            val subtitle = subtitleAlpha(progress)
            val strip = greetingStripAlpha(progress, reducedMotion = false)
            assertTrue(scale <= previousScale + eps)
            assertTrue(translation <= previousTranslation + eps)
            assertTrue(subtitle <= previousSubtitleAlpha + eps)
            assertTrue(strip >= previousStripAlpha - eps)
            previousScale = scale
            previousTranslation = translation
            previousSubtitleAlpha = subtitle
            previousStripAlpha = strip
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
    fun reducedMotionFadesWithoutScaleTranslationOrStrip() {
        for (step in 0..10) {
            val progress = step / 10f
            assertEquals(1f, greetingScale(progress, reducedMotion = true), eps)
            assertEquals(0f, greetingTranslationYDp(progress, reducedMotion = true), eps)
            assertEquals(0f, greetingStripAlpha(progress, reducedMotion = true), eps)
            assertEquals(0f, subtitleTranslationYDp(progress, reducedMotion = true), eps)
        }
        assertEquals(1f, greetingAlpha(0f, reducedMotion = true), eps)
        assertEquals(0f, greetingAlpha(0.7f, reducedMotion = true), eps)
        assertEquals(0f, greetingAlpha(1f, reducedMotion = true), eps)
    }
}
