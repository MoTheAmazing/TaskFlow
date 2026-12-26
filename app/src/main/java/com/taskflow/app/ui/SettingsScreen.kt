package com.taskflow.app.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.taskflow.app.R
import com.taskflow.app.core.preferences.ColorTheme
import com.taskflow.app.core.preferences.ReminderLead
import com.taskflow.app.core.update.AppUpdate
import com.taskflow.app.core.update.UpdateCheckResult
import com.taskflow.app.core.update.PreviewCheckResult
import com.taskflow.app.core.update.UpdateInfo
import com.taskflow.app.core.update.UpdatePreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

enum class SettingsPage(val title: String) {
    ROOT("Settings"),
    APPEARANCE("Appearance"),
    NOTIFICATIONS("Notifications"),
    BACKUP("Backup & restore"),
    ABOUT("About"),
}

private const val GITHUB_REPO_URL = "https://github.com/MoTheAmazing/TaskFlow"
private val SETTINGS_HORIZONTAL_GUTTER = 22.dp

/**
 * Same gap under the top bar on every Settings page, root included:
 * the pre-blur 16dp margin below the bar (status inset + bar + 16dp),
 * resting exactly at the blur strip's end, fully sharp.
 */
@Composable
private fun settingsTopPadding(): Dp = topContentPadding(marginBelowBar = 10.dp)

@Composable
fun SettingsScreen(
    colorTheme: ColorTheme,
    onColorThemeChange: (ColorTheme) -> Unit,
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    floatingNavigation: Boolean,
    onFloatingNavigationChange: (Boolean) -> Unit,
    taskRemindersEnabled: Boolean,
    onTaskRemindersEnabledChange: (Boolean) -> Unit,
    dailyBriefEnabled: Boolean,
    onDailyBriefEnabledChange: (Boolean) -> Unit,
    reminderLead: ReminderLead,
    onReminderLeadChange: (ReminderLead) -> Unit,
    briefMorningMinutes: Int,
    onBriefMorningMinutesChange: (Int) -> Unit,
    briefAfternoonMinutes: Int,
    onBriefAfternoonMinutesChange: (Int) -> Unit,
    hapticsEnabled: Boolean,
    onHapticsEnabledChange: (Boolean) -> Unit,
    useSystemFont: Boolean = false,
    onUseSystemFontChange: (Boolean) -> Unit = {},
    currentPage: SettingsPage = SettingsPage.ROOT,
    onPageChange: (SettingsPage) -> Unit = {},
) {
    val view = LocalView.current

    AnimatedContent(
        targetState = currentPage,
        transitionSpec = {
            val openingSubPage = targetState != SettingsPage.ROOT
            (
                fadeIn(tween(240)) +
                    slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) {
                        if (openingSubPage) it / 4 else -it / 4
                    }
                ).togetherWith(
                fadeOut(tween(190)) +
                    slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) {
                        if (openingSubPage) -it / 4 else it / 4
                    },
            )
        },
        label = "settingsPage",
        modifier = Modifier.fillMaxSize(),
    ) { page ->
        when (page) {
            SettingsPage.ROOT -> SettingsRootPage(
                onOpenPage = { target ->
                    view.tickHaptic()
                    onPageChange(target)
                },
            )
            SettingsPage.APPEARANCE -> AppearanceSettingsPage(
                colorTheme = colorTheme,
                onColorThemeChange = onColorThemeChange,
                darkTheme = darkTheme,
                onDarkThemeChange = onDarkThemeChange,
                floatingNavigation = floatingNavigation,
                onFloatingNavigationChange = onFloatingNavigationChange,
                hapticsEnabled = hapticsEnabled,
                onHapticsEnabledChange = onHapticsEnabledChange,
                useSystemFont = useSystemFont,
                onUseSystemFontChange = onUseSystemFontChange,
            )
            SettingsPage.NOTIFICATIONS -> NotificationsSettingsPage(
                taskRemindersEnabled = taskRemindersEnabled,
                onTaskRemindersEnabledChange = onTaskRemindersEnabledChange,
                dailyBriefEnabled = dailyBriefEnabled,
                onDailyBriefEnabledChange = onDailyBriefEnabledChange,
                reminderLead = reminderLead,
                onReminderLeadChange = onReminderLeadChange,
                briefMorningMinutes = briefMorningMinutes,
                onBriefMorningMinutesChange = onBriefMorningMinutesChange,
                briefAfternoonMinutes = briefAfternoonMinutes,
                onBriefAfternoonMinutesChange = onBriefAfternoonMinutesChange,
            )
            SettingsPage.BACKUP -> BackupSettingsPage()
            SettingsPage.ABOUT -> AboutSettingsPage()
        }
    }
}

@Composable
private fun SettingsRootPage(
    onOpenPage: (SettingsPage) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        state = rememberSaveable("settings-list-1", saver = LazyListState.Saver) { LazyListState() },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = SETTINGS_HORIZONTAL_GUTTER, end = SETTINGS_HORIZONTAL_GUTTER, top = settingsTopPadding(), bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                Text("Make it yours", style = MaterialTheme.typography.headlineSmall)
                Text("A little more you, in every detail.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Palette,
                title = "Appearance",
                subtitle = "Theme and navigation style",
                onClick = { onOpenPage(SettingsPage.APPEARANCE) },
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Notifications,
                title = "Notifications",
                subtitle = "Daily briefs and reminders",
                onClick = { onOpenPage(SettingsPage.NOTIFICATIONS) },
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Info,
                title = "About",
                subtitle = "Version, updates and links",
                onClick = { onOpenPage(SettingsPage.ABOUT) },
            )
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surface),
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
                    .clip(MaterialTheme.shapes.small)
                    .background(colors.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Normal,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun AppearanceSettingsPage(
    colorTheme: ColorTheme,
    onColorThemeChange: (ColorTheme) -> Unit,
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    floatingNavigation: Boolean,
    onFloatingNavigationChange: (Boolean) -> Unit,
    hapticsEnabled: Boolean,
    onHapticsEnabledChange: (Boolean) -> Unit,
    useSystemFont: Boolean,
    onUseSystemFontChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        state = rememberSaveable("settings-list-2", saver = LazyListState.Saver) { LazyListState() },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = SETTINGS_HORIZONTAL_GUTTER, end = SETTINGS_HORIZONTAL_GUTTER, top = settingsTopPadding(), bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                "COLOUR THEME",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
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
            val amoled = colorTheme == ColorTheme.AMOLED_BLACK
            Card(
                onClick = { if (!amoled) onDarkThemeChange(!darkTheme) },
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = colors.surface),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Fixed height: the Switch loses its 48dp touch target when
                        // AMOLED makes it non-interactive, which used to shrink the
                        // card and shift everything below it up.
                        .height(72.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            "Dark mode",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface.copy(alpha = if (amoled) 0.45f else 1f),
                        )
                        Text(
                            if (amoled) "Always on with AMOLED black" else "Easier on the eyes at night",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Normal,
                            color = colors.onSurfaceVariant.copy(alpha = if (amoled) 0.55f else 1f),
                        )
                    }
                    Switch(
                        checked = darkTheme,
                        onCheckedChange = onDarkThemeChange,
                        enabled = !amoled,
                    )
                }
            }
        }
        item {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = colors.outlineVariant,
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
        item {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = colors.outlineVariant,
            )
        }
        item {
            Text(
                "FEEL",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = colors.onSurfaceVariant,
            )
        }
        item {
            ToggleCard(
                title = "System font",
                subtitle = "Use your phone's original system font instead of Google Sans",
                checked = useSystemFont,
                onCheckedChange = onUseSystemFontChange,
            )
        }
        item {
            ToggleCard(
                title = "Haptic feedback",
                subtitle = "Small vibrations when you complete, save or delete",
                checked = hapticsEnabled,
                onCheckedChange = onHapticsEnabledChange,
            )
        }
    }
}

@Composable
private fun ToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = { onCheckedChange(!checked) },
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
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Normal,
                    color = colors.onSurfaceVariant,
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun NotificationsSettingsPage(
    taskRemindersEnabled: Boolean,
    onTaskRemindersEnabledChange: (Boolean) -> Unit,
    dailyBriefEnabled: Boolean,
    onDailyBriefEnabledChange: (Boolean) -> Unit,
    reminderLead: ReminderLead,
    onReminderLeadChange: (ReminderLead) -> Unit,
    briefMorningMinutes: Int,
    onBriefMorningMinutesChange: (Int) -> Unit,
    briefAfternoonMinutes: Int,
    onBriefAfternoonMinutesChange: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var notificationsGranted by remember { mutableStateOf(areNotificationsGranted(context)) }
    var rationaleBeforeRequest by remember { mutableStateOf(false) }

    LifecycleResumeEffect(context) {
        notificationsGranted = areNotificationsGranted(context)
        onPauseOrDispose { }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsGranted = granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (granted && !notificationsGranted) {
            // Permission granted but notifications switched off in system settings.
            openNotificationSettings(context)
        }
        if (!granted) {
            val rationaleAfterRequest = activity != null &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS,
                )
            if (!rationaleBeforeRequest && !rationaleAfterRequest) {
                openNotificationSettings(context)
            }
        }
    }

    LazyColumn(
        state = rememberSaveable("settings-list-3", saver = LazyListState.Saver) { LazyListState() },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = SETTINGS_HORIZONTAL_GUTTER, end = SETTINGS_HORIZONTAL_GUTTER, top = settingsTopPadding(), bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                AnimatedVisibility(
                    visible = !notificationsGranted,
                    enter = fadeIn(tween(130)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(100)) + shrinkVertically(tween(170)),
                ) {
                    Column {
                        NotificationPermissionWarningCard(
                            onAllowClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && activity != null &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    rationaleBeforeRequest = ActivityCompat.shouldShowRequestPermissionRationale(
                                        activity,
                                        Manifest.permission.POST_NOTIFICATIONS,
                                    )
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    openNotificationSettings(context)
                                }
                            },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 20.dp, bottom = 12.dp),
                            color = colors.outlineVariant,
                        )
                    }
                }
                SettingsSectionHeader("TASK REMINDERS")
            }
        }
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = colors.surface),
            ) {
                Column {
                    SettingsToggleRow(
                        title = "Task reminders",
                        subtitle = "Notify before a task is due",
                        checked = taskRemindersEnabled,
                        onCheckedChange = onTaskRemindersEnabledChange,
                    )
                    SettingsCardDivider()
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "Remind me",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface.copy(alpha = if (taskRemindersEnabled) 1f else 0.45f),
                        )
                        ReminderLead.entries.chunked(2).forEach { rowLeads ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowLeads.forEach { lead ->
                                    LeadChoicePill(
                                        label = lead.label,
                                        selected = lead == reminderLead,
                                        enabled = taskRemindersEnabled,
                                        onClick = { onReminderLeadChange(lead) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                        Text(
                            "Plus an early heads-up two days before, for tasks due further out.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant.copy(alpha = if (taskRemindersEnabled) 1f else 0.55f),
                        )
                    }
                }
            }
        }
        item {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = colors.outlineVariant,
            )
        }
        item {
            SettingsSectionHeader(
                title = "DAILY BRIEFS",
                subtitle = "Get a summary of what’s left, morning and afternoon.",
            )
        }
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = colors.surface),
            ) {
                Column {
                    SettingsToggleRow(
                        title = "Daily task briefs",
                        subtitle = "Two reminders each day",
                        checked = dailyBriefEnabled,
                        onCheckedChange = onDailyBriefEnabledChange,
                    )
                    SettingsCardDivider()
                    BriefTimeRow(
                        title = "Morning brief",
                        minutes = briefMorningMinutes,
                        enabled = dailyBriefEnabled,
                        onMinutesChange = onBriefMorningMinutesChange,
                    )
                    SettingsCardDivider()
                    BriefTimeRow(
                        title = "Afternoon brief",
                        minutes = briefAfternoonMinutes,
                        enabled = dailyBriefEnabled,
                        onMinutesChange = onBriefAfternoonMinutesChange,
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationPermissionWarningCard(
    onAllowClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = colors.errorContainer,
            contentColor = colors.onErrorContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = colors.onErrorContainer,
                    modifier = Modifier.size(22.dp),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        "Notifications are off",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onErrorContainer,
                    )
                    Text(
                        "Reminders and daily briefs won't be delivered until you allow notifications.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onErrorContainer.copy(alpha = 0.9f),
                    )
                }
            }
            Button(
                onClick = onAllowClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.onErrorContainer,
                    contentColor = colors.errorContainer,
                ),
            ) {
                Text("Allow notifications")
            }
        }
    }
}

private fun areNotificationsGranted(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()
    } else {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    context.startActivity(intent)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun SettingsSectionHeader(title: String, subtitle: String? = null) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = colors.onSurfaceVariant,
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsCardDivider() {
    val colors = MaterialTheme.colorScheme
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = colors.outlineVariant,
    )
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Normal,
                color = colors.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LeadChoicePill(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = when {
            selected && enabled -> colors.primaryContainer
            selected -> colors.primaryContainer
            else -> colors.surfaceVariant
        },
        animationSpec = tween(200),
        label = "leadPillContainer",
    )
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(
                1.dp,
                if (selected) colors.primary.copy(alpha = if (enabled) 0.6f else 0.3f) else colors.outlineVariant,
                CircleShape,
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurface.copy(alpha = if (enabled) 1f else 0.45f),
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BriefTimeRow(
    title: String,
    minutes: Int,
    enabled: Boolean,
    onMinutesChange: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var showPicker by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { showPicker = true }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.onSurface.copy(alpha = if (enabled) 1f else 0.45f),
            modifier = Modifier.weight(1f),
        )
        Text(
            formatMinutesOfDay(minutes),
            style = MaterialTheme.typography.titleSmall,
            color = colors.primary.copy(alpha = if (enabled) 1f else 0.4f),
        )
    }
    if (showPicker) {
        val pickerState = rememberTimePickerState(
            initialHour = minutes / 60,
            initialMinute = minutes % 60,
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(title) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onMinutesChange(pickerState.hour * 60 + pickerState.minute)
                        showPicker = false
                    },
                ) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            },
        )
    }
}

private fun formatMinutesOfDay(minutes: Int): String {
    val hour24 = minutes / 60
    val minute = minutes % 60
    val suffix = if (hour24 < 12) "am" else "pm"
    val hour12 = when (val h = hour24 % 12) {
        0 -> 12
        else -> h
    }
    return "%d:%02d %s".format(hour12, minute, suffix)
}

@Composable
private fun BackupSettingsPage() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = SETTINGS_HORIZONTAL_GUTTER),
        contentAlignment = Alignment.Center,
    ) {
        EmptyState(
            icon = Icons.Rounded.Backup,
            title = "Coming soon",
            message = "Export and import for your tasks is on the way.",
        )
    }
}

@Composable
private fun AboutSettingsPage() {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val view = LocalView.current
    val versionName = remember(context) {
        runCatching {
            val pm = context.packageManager
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            packageInfo.versionName ?: "Unknown"
        }.getOrDefault("Unknown")
    }
    val scope = rememberCoroutineScope()
    val updatePreferences = remember(context) { UpdatePreferences(context) }
    val lastCheckMs by updatePreferences.lastCheckMs.collectAsState(initial = 0L)
    val previewBuildsEnabled by updatePreferences.previewBuildsEnabled
        .collectAsState(initial = false)
    var checkingForUpdate by remember { mutableStateOf(false) }
    var updateDialog by remember { mutableStateOf<Pair<UpdateInfo, Boolean>?>(null) }
    var dialogPreview by remember { mutableStateOf<UpdateInfo?>(null) }
    var dialogPreviewError by remember { mutableStateOf<String?>(null) }
    var updateError by remember { mutableStateOf<String?>(null) }
    val lastCheckedText = if (lastCheckMs > 0L) {
        "Last checked " + SimpleDateFormat("d MMM, h:mm a", Locale.getDefault())
            .format(Date(lastCheckMs))
    } else {
        "Not checked yet"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = SETTINGS_HORIZONTAL_GUTTER, end = SETTINGS_HORIZONTAL_GUTTER, top = settingsTopPadding(), bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(colorResource(R.color.ic_launcher_background)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = "Taskflow icon",
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Taskflow",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onBackground,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Version $versionName",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "A calm, native Android task app",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        SettingsRow(
            icon = Icons.Rounded.Download,
            title = "Check for updates",
            subtitle = if (checkingForUpdate) {
                "Checking…"
            } else {
                "Version $versionName · $lastCheckedText"
            },
            onClick = {
                if (!checkingForUpdate) {
                    view.tickHaptic()
                    checkingForUpdate = true
                    scope.launch {
                        // Dev option: fetch the latest preview alongside the
                        // official check; either can fail without blocking
                        // the other.
                        dialogPreview = null
                        dialogPreviewError = null
                        if (previewBuildsEnabled) {
                            when (val preview = AppUpdate.checkPreview(context)) {
                                is PreviewCheckResult.Found -> dialogPreview = preview.info
                                is PreviewCheckResult.Failed ->
                                    dialogPreviewError = preview.message
                            }
                        }
                        when (val result = AppUpdate.check(context)) {
                            is UpdateCheckResult.Available ->
                                updateDialog = result.info to false
                            is UpdateCheckResult.UpToDate ->
                                updateDialog = result.info to true
                            is UpdateCheckResult.Failed -> updateError = result.message
                        }
                        checkingForUpdate = false
                    }
                }
            },
        )
        Spacer(Modifier.height(12.dp))
        SettingsRow(
            icon = Icons.Rounded.Code,
            title = "Source code",
            subtitle = "github.com/MoTheAmazing/TaskFlow",
            onClick = {
                view.tickHaptic()
                uriHandler.openUri(GITHUB_REPO_URL)
            },
        )
        Spacer(Modifier.height(12.dp))
        SettingsRow(
            icon = Icons.Rounded.Info,
            title = "Open-source licences",
            subtitle = "Google Sans Flex · SIL Open Font License 1.1",
            onClick = {
                view.tickHaptic()
                uriHandler.openUri("https://openfontlicense.org")
            },
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Developer options",
            style = MaterialTheme.typography.titleSmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, bottom = 8.dp),
        )
        ToggleCard(
            title = "Preview builds",
            subtitle = "Also check for preview (pre-release) builds",
            checked = previewBuildsEnabled,
            onCheckedChange = { enabled ->
                view.tickHaptic()
                scope.launch { updatePreferences.setPreviewBuildsEnabled(enabled) }
            },
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = "GPL-3.0 licensed · Made by Muhammad Soliman",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }

    updateDialog?.let { (info, isReinstall) ->
        UpdateDialog(
            info = info,
            currentVersion = versionName,
            isReinstall = isReinstall,
            onDismiss = { updateDialog = null },
            previewInfo = dialogPreview,
            previewError = dialogPreviewError,
            devPreviewEnabled = previewBuildsEnabled,
            lastCheckedLabel = lastCheckedText,
        )
    }
    updateError?.let { message ->
        AlertDialog(
            onDismissRequest = { updateError = null },
            title = { Text("Check for updates") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { updateError = null }) { Text("OK") }
            },
        )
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
        targetValue = if (selected) colors.primaryContainer else colors.surface,
        animationSpec = tween(200),
        label = "themeChoiceContainer",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else Color.Transparent,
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
        targetValue = if (selected) colors.primaryContainer else colors.surface,
        animationSpec = tween(200),
        label = "navChoiceContainer",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else Color.Transparent,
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
                    .clip(MaterialTheme.shapes.small)
                    .background(colors.surfaceVariant),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (floating) 0.78f else 1f)
                        .padding(bottom = if (floating) 5.dp else 0.dp)
                        .height(14.dp)
                        .background(
                            colors.primary,
                            if (floating) {
                                CircleShape
                            } else {
                                RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .background(colors.onPrimary.copy(alpha = 0.9f), CircleShape),
                            )
                        }
                    }
                }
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
                    Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = colors.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
