package com.taskflow.app.ui

import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Small, tasteful haptic vocabulary for the app. The platform APIs respect
 * the system haptic-feedback setting, and [HapticsSettings.enabled] mirrors
 * the in-app toggle in Settings > Appearance.
 * CONFIRM / REJECT are API 30+ constants; on older versions the calls
 * simply fall back to the platform's default handling.
 */

object HapticsSettings {
    @Volatile
    var enabled: Boolean = true
}

/** Satisfying confirm: completing a task, saving in the composer. */
internal fun View.confirmHaptic() {
    if (HapticsSettings.enabled) performHapticFeedback(HapticFeedbackConstants.CONFIRM)
}

/** Firmer negative thud: deleting a task or project. */
internal fun View.rejectHaptic() {
    if (HapticsSettings.enabled) performHapticFeedback(HapticFeedbackConstants.REJECT)
}

/** Light tick: tab switches and picking a composer chip option. */
internal fun View.tickHaptic() {
    if (HapticsSettings.enabled) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
}
