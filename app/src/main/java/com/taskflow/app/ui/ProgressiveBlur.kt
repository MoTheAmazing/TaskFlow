package com.taskflow.app.ui

import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalDensity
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

/** Height of the top bar row itself (12dp padding + 48dp buttons + 12dp). */
internal val TOP_BAR_HEIGHT = 72.dp

/** Short fade tail below the top bar so the cutoff never reads as a slice. */
internal val TOP_EDGE_TAIL = 16.dp

/**
 * Top content padding matching the pre-blur layout exactly: status-bar
 * inset + [TOP_BAR_HEIGHT] + [marginBelowBar] (16dp feeds, 10dp
 * Settings, 0dp Search field — a little tighter than the pre-blur
 * 24/16dp so content sits closer to the bar). The blur strip is
 * status + bar + [TOP_EDGE_TAIL] (16dp): feeds rest exactly at the
 * strip end (radius 0) and Settings 6dp inside the tail where radius
 * is under 1dp, so first content is sharp at rest and only melts
 * once scrolled under the bar.
 */
@Composable
internal fun topContentPadding(marginBelowBar: Dp): Dp {
    val density = LocalDensity.current
    val statusBarTop = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    return statusBarTop + TOP_BAR_HEIGHT + marginBelowBar
}

/**
 * One progressive-blur spec for both screen edges: content melts as it
 * scrolls under the top bar (radius ramps up toward the status bar,
 * confined to the status-bar + top-bar strip, [topStripFraction] of the
 * content height) and, when [bottomEnabled], under the floating nav.
 * Zone confinement is the point: at rest, screen content starts below
 * the strip (see [topContentPadding]), so nothing sits blurred at rest.
 *
 * The top ramp is a gentler cousin of the bottom nav blur: the strip
 * (~112dp) is much shorter than the bottom ramp zone (~170dp), so a
 * straight mirror read harsh/less progressive. Lower 24dp max and a
 * long, gradual curve with several intermediate stops spread over the
 * whole strip (24 -> 15 -> 9 -> 4 -> 1.5 -> 0) so the melt is spread
 * out instead of concentrated near the bar's bottom edge. Radius is
 * under 2dp in the last 10% of the strip, so content resting a few dp
 * inside the fade tail (Settings) still reads sharp.
 */
internal fun Modifier.edgeProgressiveBlur(
    enabled: Boolean,
    topStripFraction: Float,
    bottomEnabled: Boolean,
    topMaxRadius: Dp = 24.dp,
    bottomMaxRadius: Dp = 28.dp,
): Modifier {
    if (!enabled) return this
    val top = topStripFraction.coerceIn(0.02f, 0.4f)
    val stops = mutableListOf(
        BlurStop(fraction = 0.0f, radius = topMaxRadius),
        BlurStop(fraction = top * 0.25f, radius = topMaxRadius * 0.625f),
        BlurStop(fraction = top * 0.50f, radius = topMaxRadius * 0.375f),
        BlurStop(fraction = top * 0.75f, radius = topMaxRadius * 0.167f),
        BlurStop(fraction = top * 0.90f, radius = topMaxRadius * 0.0625f),
        BlurStop(fraction = top, radius = 0.dp),
    )
    if (bottomEnabled) {
        stops += BlurStop(fraction = 0.80f, radius = 0.dp)
        stops += BlurStop(fraction = 0.91f, radius = bottomMaxRadius * 0.45f)
        stops += BlurStop(fraction = 1.0f, radius = bottomMaxRadius)
    } else {
        stops += BlurStop(fraction = 1.0f, radius = 0.dp)
    }
    return this.blur {
        blurRadiusSpec = BlurRadiusSpec.verticalGradient(stops)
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
