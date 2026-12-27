package com.taskflow.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlurGateTest {
    @Test
    fun blurRunsOnlyWhenEveryGatePasses() {
        assertTrue(blurGate(userEnabled = true, sdkInt = 31, powerSaveMode = false, reducedMotion = false))
        assertTrue(blurGate(userEnabled = true, sdkInt = 36, powerSaveMode = false, reducedMotion = false))
    }

    @Test
    fun toggleOffDisablesBlur() {
        assertFalse(blurGate(userEnabled = false, sdkInt = 36, powerSaveMode = false, reducedMotion = false))
    }

    @Test
    fun preApi31DisablesBlur() {
        assertFalse(blurGate(userEnabled = true, sdkInt = 30, powerSaveMode = false, reducedMotion = false))
        assertFalse(blurGate(userEnabled = true, sdkInt = 26, powerSaveMode = false, reducedMotion = false))
    }

    @Test
    fun batterySaverDisablesBlur() {
        assertFalse(blurGate(userEnabled = true, sdkInt = 36, powerSaveMode = true, reducedMotion = false))
    }

    @Test
    fun reducedMotionDisablesBlur() {
        assertFalse(blurGate(userEnabled = true, sdkInt = 36, powerSaveMode = false, reducedMotion = true))
    }
}
