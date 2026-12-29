package com.taskflow.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassEdgeLightTest {
    @Test
    fun runsOnlyWhenToggleAndSystemGatesPass() {
        assertTrue(glassEdgeLightGate(userEnabled = true, powerSaveMode = false, reducedMotion = false))
    }

    @Test
    fun toggleOffDisablesEdgeLight() {
        assertFalse(glassEdgeLightGate(userEnabled = false, powerSaveMode = false, reducedMotion = false))
    }

    @Test
    fun batterySaverDisablesEdgeLight() {
        assertFalse(glassEdgeLightGate(userEnabled = true, powerSaveMode = true, reducedMotion = false))
    }

    @Test
    fun reducedMotionDisablesEdgeLight() {
        assertFalse(glassEdgeLightGate(userEnabled = true, powerSaveMode = false, reducedMotion = true))
    }

    @Test
    fun amoledIsSubtlerThanStandardDark() {
        val amoled = glassEdgeLightSpec(isDark = true, isAmoled = true)
        val dark = glassEdgeLightSpec(isDark = true, isAmoled = false)
        assertTrue(amoled.topHighlightAlpha < dark.topHighlightAlpha)
        assertTrue(amoled.innerGlowAlpha < dark.innerGlowAlpha)
    }

    @Test
    fun lightThemeHasNoSideStroke() {
        val light = glassEdgeLightSpec(isDark = false, isAmoled = false)
        assertEquals(0f, light.sideEdgeAlpha, 0f)
        assertTrue(light.innerGlowAlpha <= 0.06f)
    }
}
