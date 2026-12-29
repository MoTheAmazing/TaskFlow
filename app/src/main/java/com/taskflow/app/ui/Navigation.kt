package com.taskflow.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth as FilledCalendarMonth
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle as FilledCheckCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen as FilledFolderOpen
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.filled.WbSunny as FilledWbSunny
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
internal fun TaskflowNavigation(
    selected: Destination,
    floating: Boolean,
    onSelect: (Destination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val blurEnabled = rememberBlurEnabled()
    val glassEdgeLightEnabled = rememberGlassEdgeLightEnabled()
    val isAmoled = colors.background == Color.Black
    val isDark = colors.background.luminance() < 0.5f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (floating) Modifier else Modifier.background(colors.surface))
            .windowInsetsPadding(WindowInsets.navigationBars),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (floating) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
                    .height(68.dp)
                    .glassEdgeLight(
                        enabled = glassEdgeLightEnabled,
                        shape = CircleShape,
                        isDark = isDark,
                        isAmoled = isAmoled,
                    ),
                color = if (blurEnabled) colors.surface.copy(alpha = 0.72f) else colors.surface,
                shape = CircleShape, // intentional: half the 68dp bar height
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, colors.outline.copy(alpha = if (blurEnabled) 0.4f else 0.25f)),
            ) {
                NavigationItems(selected, floating, onSelect)
            }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                color = colors.surface,
                shape = RoundedCornerShape(0.dp), // intentional: full-width bar flush to edges
                shadowElevation = 0.dp,
            ) {
                NavigationItems(selected, floating, onSelect)
            }
        }
    }
}

@Composable
private fun NavigationItems(selected: Destination, floating: Boolean, onSelect: (Destination) -> Unit) {
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val destinations = Destination.values().filter {
        it == Destination.TODAY || it == Destination.UPCOMING ||
            it == Destination.PROJECTS || it == Destination.COMPLETED
    }
    // Measured icon-pill bounds (x, y, width in px) relative to the row
    // container, so the sliding pill matches the old per-item pill exactly
    // regardless of item widths or nav mode.
    val pillBounds = remember { mutableStateMapOf<Destination, Triple<Float, Float, Float>>() }
    var containerX by remember { mutableStateOf(0f) }
    var containerY by remember { mutableStateOf(0f) }
    val pillX = remember { Animatable(0f) }
    val pillWidth = remember { Animatable(0f) }
    var pillPlaced by remember { mutableStateOf(false) }
    var hadSelection by remember { mutableStateOf(false) }
    val target = pillBounds[selected]
    LaunchedEffect(selected, target) {
        if (target != null) {
            if (!pillPlaced || !hadSelection) {
                // First composition / return from a no-selection page:
                // appear in place, never slide in from zero or a stale tab.
                pillX.snapTo(target.first)
                pillWidth.snapTo(target.third)
                pillPlaced = true
            } else {
                // Rapid taps retarget the same springs; nothing queues
                // and the running velocity carries into the reversal.
                // Pixel token settles within 0.5px instead of trailing
                // through hundredths of a pixel; the first-frame seed
                // means the pill is already moving on the tap frame.
                // (Press/icon scales are animateFloatAsState springs,
                // which likewise retarget with velocity preserved,
                // including press-cancel springing back.)
                launch {
                    pillX.animatePxTo(
                        target.first,
                        Motion.standardPx(),
                        seedFirstFrame = true,
                    )
                }
                pillWidth.animatePxTo(
                    target.third,
                    Motion.standardPx(),
                    seedFirstFrame = true,
                )
            }
            hadSelection = true
        } else if (selected !in destinations) {
            hadSelection = false
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp)
            .onGloballyPositioned {
                val pos = it.positionInRoot()
                containerX = pos.x
                containerY = pos.y
            },
    ) {
        if (pillPlaced && selected in destinations) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            pillX.value.roundToInt(),
                            (target?.second ?: 0f).roundToInt(),
                        )
                    }
                    .width(with(density) { pillWidth.value.toDp() })
                    .height(32.dp)
                    .clip(CircleShape)
                    .background(colors.primaryContainer),
            )
        }
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEach { destination ->
                val active = selected == destination
                val contentTint by animateColorAsState(
                    targetValue = if (active) colors.primary else colors.onSurfaceVariant,
                    animationSpec = Motion.fade(200),
                    label = "navContentTint",
                )
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                // Press feedback is motion, not a grey highlight: the item
                // dips to 0.90 while held and springs back on release.
                val pressScale by animateFloatAsState(
                    targetValue = if (pressed) 0.90f else 1f,
                    animationSpec = Motion.standard(),
                    label = "navPressScale",
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (active) 1.12f else 1f,
                    animationSpec = Motion.standard(),
                    label = "navIconScale",
                )
                // Filled glyph for the selected tab, rounded outline otherwise;
                // geometry, pill and press motion are unchanged.
                val icon = when (destination) {
                    Destination.TODAY -> if (active) Icons.Filled.FilledWbSunny else Icons.Rounded.WbSunny
                    Destination.UPCOMING -> if (active) Icons.Filled.FilledCalendarMonth else Icons.Rounded.CalendarMonth
                    Destination.PROJECTS -> if (active) Icons.Filled.FilledFolderOpen else Icons.Rounded.FolderOpen
                    Destination.PROJECT_TASKS -> Icons.Rounded.FolderOpen
                    Destination.COMPLETED -> if (active) Icons.Filled.FilledCheckCircle else Icons.Rounded.CheckCircle
                    Destination.SETTINGS -> Icons.Rounded.Settings
                    Destination.SEARCH -> Icons.Rounded.Search
                }
                // Optical alignment by measurement, not centring + nudges:
                // pill 32dp (22dp icon, 5dp inset) + 3dp spacer + 12sp label line
                // box = 47dp content. Top padding places it so the gap above the
                // icon equals the gap under the label glyphs:
                // floating (68dp): top 8 -> icon top 13dp, glyph bottom gap ~14dp
                // standard (64dp): top 6 -> icon top 11dp, glyph bottom gap ~12dp
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 6.dp, end = 6.dp, top = if (floating) 8.dp else 6.dp, bottom = 6.dp)
                        .clip(MaterialTheme.shapes.medium)
                        // selectable (not clickable) so TalkBack announces
                        // the tab role and selected state; the label text
                        // below names the tab, so the icon stays decorative.
                        .selectable(
                            selected = active,
                            indication = null,
                            interactionSource = interactionSource,
                            role = Role.Tab,
                        ) {
                            if (destination != selected) view.tickHaptic()
                            onSelect(destination)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(CircleShape)
                            .onGloballyPositioned {
                                val pos = it.positionInRoot()
                                val bounds = Triple(
                                    pos.x - containerX,
                                    pos.y - containerY,
                                    it.size.width.toFloat(),
                                )
                                if (pillBounds[destination] != bounds) {
                                    pillBounds[destination] = bounds
                                }
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    // Selected pop and press dip multiply so
                                    // the two springs never fight.
                                    scaleX = iconScale * pressScale
                                    scaleY = iconScale * pressScale
                                },
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        destination.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = contentTint,
                        modifier = Modifier.graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        },
                    )
                }
            }
        }
    }
}
