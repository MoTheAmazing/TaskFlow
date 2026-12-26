package com.taskflow.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@Composable
internal fun TaskflowNavigation(
    selected: Destination,
    floating: Boolean,
    onSelect: (Destination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val blurEnabled = isBlurEnabled(LocalContext.current)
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
                    .height(68.dp),
                color = if (blurEnabled) colors.surface.copy(alpha = 0.72f) else colors.surface,
                shape = RoundedCornerShape(34.dp),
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
                shape = RoundedCornerShape(0.dp),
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
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Destination.values().filter {
            it == Destination.TODAY || it == Destination.UPCOMING ||
                it == Destination.PROJECTS || it == Destination.COMPLETED
        }.forEach { destination ->
            val active = selected == destination
            val pillColor by animateColorAsState(
                targetValue = if (active) colors.primaryContainer.copy(alpha = 0.72f) else Color.Transparent,
                animationSpec = tween(200, easing = FastOutSlowInEasing),
                label = "navPillColor",
            )
            val contentTint by animateColorAsState(
                targetValue = if (active) colors.primary else colors.onSurfaceVariant,
                animationSpec = tween(200, easing = FastOutSlowInEasing),
                label = "navContentTint",
            )
            val icon = when (destination) {
                Destination.TODAY -> Icons.Outlined.WbSunny
                Destination.UPCOMING -> Icons.Outlined.CalendarMonth
                Destination.PROJECTS -> Icons.Outlined.FolderOpen
                Destination.PROJECT_TASKS -> Icons.Outlined.FolderOpen
                Destination.COMPLETED -> Icons.Outlined.CheckCircle
                Destination.SETTINGS -> Icons.Outlined.Settings
                Destination.SEARCH -> Icons.Outlined.Search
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
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        if (destination != selected) view.tickHaptic()
                        onSelect(destination)
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top,
            ) {
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(pillColor)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = destination.label,
                        tint = contentTint,
                        modifier = Modifier.size(22.dp),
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
                )
            }
        }
    }
}
