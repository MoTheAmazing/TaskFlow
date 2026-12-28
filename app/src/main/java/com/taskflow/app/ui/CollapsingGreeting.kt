package com.taskflow.app.ui

/**
 * Scroll-linked collapsing greeting for Today — ONE text, hero-style
 * (the Sameer weather-app principle: the huge temperature is a single
 * text that shrinks and travels as you scroll, never a duplicate
 * crossfading behind blur).
 *
 * The greeting is rendered once, in an overlay layer ABOVE the
 * progressive top blur, so it stays sharp at every scroll position —
 * the previous version kept a large copy inside the blurred list and
 * crossfaded to a compact copy in the top bar, which showed a blurry
 * large greeting behind a sharp small one when stopped mid-scroll.
 *
 * It also does NOT take the logo's slot: the logo + "TaskFlow" stay
 * put in the top bar at all times. The greeting shrinks in place and
 * pins as a smaller header directly BELOW the top bar, with a soft
 * backdrop strip fading in behind it so cards scrolling underneath
 * melt away instead of colliding with the text.
 *
 * Geometry (dp, status-bar inset excluded): at rest the greeting's
 * top is at 88 (72 top bar + 16 margin) at headlineMedium 28sp / 34
 * line height, left edge on the shared 22 gutter — identical to the
 * old in-list header, whose space TodayScreen still reserves. Over
 * [GREETING_COLLAPSE_DISTANCE_DP] of scroll it scales to titleLarge
 * size (20/28) toward its top-left corner and rises 12, pinning with
 * its top at 76 (4 below the bar) and bottom at ~100. It never
 * fades in full motion: the same object is simply smaller.
 *
 * Everything is a pure function of one progress value (0 at rest, 1
 * fully collapsed) read only inside `graphicsLayer`, so the motion
 * is perfectly reversible and scroll frames stay in the draw phase.
 *
 * Reduced motion (system animator scale 0, the same signal the blur
 * gate uses): no scale or translation — the greeting simply fades
 * out as the list scrolls and no backdrop strip appears.
 */

/** Scroll distance over which the greeting fully collapses. */
internal const val GREETING_COLLAPSE_DISTANCE_DP = 72f

/** headlineMedium (28sp) scaled to titleLarge (20sp). */
internal const val GREETING_COLLAPSED_SCALE = 20f / 28f

/** Resting greeting height (headlineMedium line height), reserved in the list. */
internal const val GREETING_REST_HEIGHT_DP = 34f

/** The greeting for an hour of day, without trailing punctuation. */
internal fun greetingForHour(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

/**
 * Collapse progress from the list's first visible item. The header
 * is item 0, so once any later item leads, the header has scrolled
 * past the collapse distance and progress is pinned at 1.
 */
internal fun greetingCollapseProgress(
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffsetPx: Int,
    collapseDistancePx: Float,
): Float {
    if (collapseDistancePx <= 0f) {
        return if (firstVisibleItemIndex > 0 || firstVisibleItemScrollOffsetPx > 0) 1f else 0f
    }
    if (firstVisibleItemIndex > 0) return 1f
    return (firstVisibleItemScrollOffsetPx / collapseDistancePx).coerceIn(0f, 1f)
}

/** Smoothstep easing: zero slope at both ends, so no pop on start/settle. */
internal fun collapseSmoothStep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

internal fun collapseLerp(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction.coerceIn(0f, 1f)

/** Eased 0..1 as progress crosses [start]..[end], clamped outside. */
private fun remap(progress: Float, start: Float, end: Float): Float =
    collapseSmoothStep((progress - start) / (end - start))

// ---- The single greeting (overlay, above the blur, always sharp) ----

internal fun greetingScale(progress: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) {
        1f
    } else {
        collapseLerp(1f, GREETING_COLLAPSED_SCALE, collapseSmoothStep(progress))
    }

/**
 * Rises 12dp so the shrunk greeting pins just below the top bar
 * (top 88 -> 76) instead of travelling into the logo's slot.
 */
internal fun greetingTranslationYDp(progress: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) 0f else -12f * collapseSmoothStep(progress)

/**
 * Full motion: always solid — one object shrinking, never a fade or
 * handover. Reduced motion: fades out instead of morphing.
 */
internal fun greetingAlpha(progress: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) 1f - remap(progress, 0.2f, 0.7f) else 1f

/**
 * Backdrop strip behind the pinned greeting, fading in as it
 * collapses so content scrolling underneath melts instead of
 * colliding with the text. Absent at rest and in reduced motion.
 */
internal fun greetingStripAlpha(progress: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) 0f else remap(progress, 0.1f, 0.85f)

// ---- Subtitle + date pill row (still in the list) ----

/** Gone by 45% of the collapse, before it reaches the greeting. */
internal fun subtitleAlpha(progress: Float): Float =
    1f - remap(progress, 0f, 0.45f)

/** Slight parallax drift up toward the greeting as it fades. */
internal fun subtitleTranslationYDp(progress: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) 0f else -6f * collapseSmoothStep(progress)
