package com.taskflow.app.ui

import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Native progressive blur (Compose 1.13 Modifier.blur builder API).
 * Uniform blur needs API 31+; progressive (spatially-varying) blur needs API 33+ and renders unblurred below that. Skipped in battery saver.
 */
internal fun isBlurEnabled(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    return powerManager?.isPowerSaveMode != true
}

/**
 * Progressive blur that ramps up toward the bottom edge, so content
 * softens as it scrolls under the floating navigation pill.
 */
internal fun Modifier.bottomProgressiveBlur(enabled: Boolean, maxRadius: Dp = 28.dp): Modifier {
    if (!enabled) return this
    return this.blur {
        blurRadiusSpec = BlurRadiusSpec.verticalGradient(
            listOf(
                BlurStop(fraction = 0.0f, radius = 0.dp),
                BlurStop(fraction = 0.80f, radius = 0.dp),
                BlurStop(fraction = 0.91f, radius = maxRadius * 0.45f),
                BlurStop(fraction = 1.0f, radius = maxRadius),
            ),
        )
    }
}

/**
 * Bottom content padding for scrolling feeds, so the last item can scroll
 * fully clear of everything overlaid at the bottom edge:
 * floating nav top edge = nav-bar inset + 16dp margin + 68dp pill;
 * FAB top edge = 16dp Scaffold margin + 100dp bottom padding + 56dp FAB
 * = 172dp from the bottom; the progressive blur ramps over the bottom
 * 20% of the content height (~170dp on a tall phone), so 112dp left the
 * last item inside the blur. 192dp clears the FAB with 20dp breathing
 * room and sits above the blur ramp. Full-width nav needs less (content
 * is already padded by the bottom bar, blur off) but shares the constant
 * so every feed scrolls the same.
 */
internal val FEED_BOTTOM_CLEARANCE = 192.dp

/** Uniform blur for the page behind the composer sheet. */
internal fun Modifier.uniformBlur(enabled: Boolean, radius: Dp): Modifier {
    if (!enabled || radius <= 0.dp) return this
    return this.blur(radius)
}
