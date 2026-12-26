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

/** Extra fade tail below the top bar so the cutoff never reads as a slice. */
internal val TOP_EDGE_TAIL = 32.dp

/**
 * Top content padding so the first item rests fully below the blur strip:
 * status-bar inset + [TOP_BAR_HEIGHT] + [TOP_EDGE_TAIL] fade tail +
 * [extra] breathing room. The strip height in TaskflowApp is exactly
 * status + bar + tail, so rest content is never inside the blur (the
 * previous padding omitted the status inset and tail, leaving the
 * greeting half-blurred). Search passes includeTail = false because its
 * strip has no tail over the field.
 */
@Composable
internal fun topContentPadding(extra: Dp, includeTail: Boolean = true): Dp {
    val density = LocalDensity.current
    val statusBarTop = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    return statusBarTop + TOP_BAR_HEIGHT + (if (includeTail) TOP_EDGE_TAIL else 0.dp) + extra
}

/**
 * One progressive-blur spec for both screen edges: content melts as it
 * scrolls under the top bar (radius ramps up toward the status bar,
 * confined to the status-bar + top-bar strip, [topStripFraction] of the
 * content height) and, when [bottomEnabled], under the floating nav.
 * Zone confinement is the point: at rest, screen content starts below
 * the strip (see [topContentPadding]), so nothing sits blurred at rest.
 *
 * The top ramp mirrors the bottom nav blur exactly, scaled into the
 * strip: bottom is 0 until 80% height, 0.45x max at 91%, max at the
 * edge — i.e. within its 20% zone, 0.45x at 55% through the zone.
 * Mirrored: max at the status bar, 0.45x at 45% through the strip,
 * 0 at the strip end, same 28dp max, continuous interpolation between
 * stops (no stepped plateaus).
 */
internal fun Modifier.edgeProgressiveBlur(
    enabled: Boolean,
    topStripFraction: Float,
    bottomEnabled: Boolean,
    topMaxRadius: Dp = 28.dp,
    bottomMaxRadius: Dp = 28.dp,
): Modifier {
    if (!enabled) return this
    val top = topStripFraction.coerceIn(0.02f, 0.4f)
    val stops = mutableListOf(
        BlurStop(fraction = 0.0f, radius = topMaxRadius),
        BlurStop(fraction = top * 0.45f, radius = topMaxRadius * 0.45f),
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
