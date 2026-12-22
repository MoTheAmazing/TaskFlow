package com.taskflow.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taskflow.app.core.preferences.ColorTheme

@Composable
fun SettingsScreen(
    colorTheme: ColorTheme,
    onColorThemeChange: (ColorTheme) -> Unit,
    floatingNavigation: Boolean,
    onFloatingNavigationChange: (Boolean) -> Unit,
    dailyBriefEnabled: Boolean,
    onDailyBriefEnabledChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 4.dp)) {
                Text("Make it yours", fontSize = 25.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.8).sp)
                Text("A little more you, in every detail.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
        item {
            Text(
                "COLOUR THEME",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        item {
            ThemeChoice(
                title = "Forest",
                subtitle = "The original calm green",
                color = Color(0xFF476856),
                selected = colorTheme == ColorTheme.GREEN,
                onClick = { onColorThemeChange(ColorTheme.GREEN) },
            )
        }
        item {
            ThemeChoice(
                title = "Tide",
                subtitle = "A quiet, cool blue",
                color = Color(0xFF3E7189),
                selected = colorTheme == ColorTheme.BLUE,
                onClick = { onColorThemeChange(ColorTheme.BLUE) },
            )
        }
        item {
            ThemeChoice(
                title = "AMOLED black",
                subtitle = "True black surfaces, day or night",
                color = Color.Black,
                selected = colorTheme == ColorTheme.AMOLED_BLACK,
                onClick = { onColorThemeChange(ColorTheme.AMOLED_BLACK) },
                outlined = true,
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "DAILY BRIEFS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    "Get a summary of what’s left at 7 am and 4 pm.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        item {
            Card(
                onClick = { onDailyBriefEnabledChange(!dailyBriefEnabled) },
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = colors.surface),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text("Daily task briefs", style = MaterialTheme.typography.titleSmall)
                        Text("Two reminders each day", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal, color = colors.onSurfaceVariant)
                    }
                    Switch(
                        checked = dailyBriefEnabled,
                        onCheckedChange = onDailyBriefEnabledChange,
                    )
                }
            }
        }
        item {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = colors.outline.copy(alpha = 0.6f),
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "BOTTOM TOOLBAR",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    "Choose the navigation style that feels right.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        item {
            NavigationChoice(
                title = "Full-width",
                subtitle = "Keep the current bottom bar",
                floating = false,
                selected = !floatingNavigation,
                onClick = { onFloatingNavigationChange(false) },
            )
        }
        item {
            NavigationChoice(
                title = "Floating",
                subtitle = "A compact toolbar above the edge",
                floating = true,
                selected = floatingNavigation,
                onClick = { onFloatingNavigationChange(true) },
            )
        }
    }
}

@Composable
private fun ThemeChoice(
    title: String,
    subtitle: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    outlined: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer.copy(alpha = 0.42f) else colors.surface,
        animationSpec = tween(200),
        label = "themeChoiceContainer",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary.copy(alpha = 0.45f) else Color.Transparent,
        animationSpec = tween(200),
        label = "themeChoiceBorder",
    )
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(color, CircleShape)
                    .then(
                        if (outlined) Modifier.border(1.dp, colors.outline, CircleShape) else Modifier,
                    ),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal, color = colors.onSurfaceVariant)
            }
            AnimatedSelectionBadge(selected = selected)
        }
    }
}

@Composable
private fun NavigationChoice(
    title: String,
    subtitle: String,
    floating: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer.copy(alpha = 0.42f) else colors.surface,
        animationSpec = tween(200),
        label = "navChoiceContainer",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary.copy(alpha = 0.45f) else Color.Transparent,
        animationSpec = tween(200),
        label = "navChoiceBorder",
    )
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 58.dp, height = 42.dp)
                    .background(colors.surfaceVariant, MaterialTheme.shapes.small),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (floating) 0.72f else 1f)
                        .padding(bottom = 4.dp)
                        .height(8.dp)
                        .background(
                            colors.primary.copy(alpha = 0.85f),
                            RoundedCornerShape(if (floating) 8.dp else 0.dp),
                        ),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal, color = colors.onSurfaceVariant)
            }
            AnimatedSelectionBadge(selected = selected)
        }
    }
}

@Composable
private fun AnimatedSelectionBadge(selected: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier.size(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = selected,
            enter = scaleIn(
                initialScale = 0.6f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 460f),
            ) + fadeIn(tween(150)),
            exit = scaleOut(
                targetScale = 0.6f,
                animationSpec = tween(120),
            ) + fadeOut(tween(120)),
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(colors.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = "Selected",
                    tint = colors.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
