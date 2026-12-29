package com.taskflow.app.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.text.format.DateFormat
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.taskflow.app.R
import com.taskflow.app.ui.theme.DisabledAlpha
import com.taskflow.app.ui.theme.projectColors
import com.taskflow.app.core.backup.BACKUP_MIME_TYPE
import com.taskflow.app.core.backup.BackupParseResult
import com.taskflow.app.core.backup.ImportMode
import com.taskflow.app.core.backup.ImportPlan
import com.taskflow.app.core.backup.TaskBackup
import com.taskflow.app.core.backup.TaskBackupCodec
import com.taskflow.app.core.backup.defaultBackupFileName
import com.taskflow.app.core.backup.AUTO_BACKUP_FILE_NAME
import com.taskflow.app.core.backup.AutoBackupState
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Sync
import com.taskflow.app.core.calendar.CalendarEventReader
import com.taskflow.app.core.calendar.DeviceCalendar
import com.taskflow.app.core.preferences.ColorTheme
import com.taskflow.app.core.preferences.ReminderLead
import com.taskflow.app.core.update.AppUpdate
import com.taskflow.app.core.update.UpdateCheckResult
import com.taskflow.app.core.update.PreviewCheckResult
import com.taskflow.app.core.update.UpdateInfo
import com.taskflow.app.core.update.UpdatePreferences
import com.taskflow.app.notifications.NotificationHealth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SettingsPage(val title: String) {
    ROOT("Settings"),
    APPEARANCE("Appearance"),
    NOTIFICATIONS("Notifications"),
    CALENDAR("Calendar"),
    BACKUP_RESTORE("Backup & restore"),
    ABOUT("About"),
}

private const val GITHUB_REPO_URL = "https://github.com/MoTheAmazing/TaskFlow"
private val SETTINGS_HORIZONTAL_GUTTER = 22.dp

// Inner horizontal padding of every settings card/row. Section
// headers deliberately do NOT add this on top of the page gutter:
// header text aligns with the card edge (22dp from the screen edge
// on both sides), not with the text inside the cards. Adding it
// only on the start side pushed headers to 38dp left / 22dp right
// while cards sat at 22dp both sides.
private val SETTINGS_CARD_CONTENT_PADDING = 16.dp

/** Position of a row inside a segmented group (Sameer: 24dp outer corners,
 * 4dp inner corners, 2dp gaps between surfaceBright rows, no dividers). */
private enum class SegmentPosition { SINGLE, FIRST, MIDDLE, LAST }

// Normal rounded outer corners to match the card scale; the 4dp inner
// corners stay near-square so stacked rows read as one group. No
// outer shell or padding wraps a group, so there is no concentric
// inset to subtract here.
private fun segmentShape(position: SegmentPosition) = when (position) {
    SegmentPosition.SINGLE -> RoundedCornerShape(24.dp)
    SegmentPosition.FIRST -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    SegmentPosition.MIDDLE -> RoundedCornerShape(4.dp)
    SegmentPosition.LAST -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
}

@Composable
private fun SegmentedGroup(content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { content() }
}

/** Same shared page top margin as every main page ([PAGE_TOP_MARGIN]). */
@Composable
private fun settingsTopPadding(): Dp = pageTopPadding()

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
    blurEnabled: Boolean = true,
    onBlurEnabledChange: (Boolean) -> Unit = {},
    currentPage: SettingsPage = SettingsPage.ROOT,
    onPageChange: (SettingsPage) -> Unit = {},
    calendarEventsEnabled: Boolean = false,
    calendarPermissionPermanentlyDenied: Boolean = false,
    onCalendarEventsEnabledChange: (Boolean) -> Unit = {},
    hiddenCalendarIds: Set<Long> = emptySet(),
    onCalendarHiddenChange: (Long, Boolean) -> Unit = { _, _ -> },
    expandedCalendarAccounts: Set<String> = emptySet(),
    collapsedCalendarAccounts: Set<String> = emptySet(),
    onCalendarAccountExpandedChange: (String, Boolean) -> Unit = { _, _ -> },
    onExportBackup: suspend () -> String = { "" },
    onImportBackup: suspend (TaskBackup, ImportMode) -> ImportPlan = { _, mode ->
        ImportPlan(mode, emptyList(), 0, 0, emptyList(), mode == ImportMode.REPLACE)
    },
    autoBackup: AutoBackupState = AutoBackupState(),
    onAutoBackupEnabledChange: (Boolean) -> Unit = {},
    onAutoBackupFolderPicked: (Uri) -> Unit = {},
    onBackupNow: suspend () -> String? = { null },
) {
    val view = LocalView.current

    AnimatedContent(
        targetState = currentPage,
        transitionSpec = {
            val openingSubPage = targetState != SettingsPage.ROOT
            (
                fadeIn(Motion.fade(240)) +
                    slideInHorizontally(Motion.standard()) {
                        if (openingSubPage) it / 4 else -it / 4
                    }
                ).togetherWith(
                fadeOut(Motion.fade(190)) +
                    slideOutHorizontally(Motion.standard()) {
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
                blurEnabled = blurEnabled,
                onBlurEnabledChange = onBlurEnabledChange,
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
            SettingsPage.CALENDAR -> CalendarSettingsPage(
                calendarEventsEnabled = calendarEventsEnabled,
                calendarPermissionPermanentlyDenied =
                    calendarPermissionPermanentlyDenied,
                onCalendarEventsEnabledChange = onCalendarEventsEnabledChange,
                hiddenCalendarIds = hiddenCalendarIds,
                onCalendarHiddenChange = onCalendarHiddenChange,
                expandedCalendarAccounts = expandedCalendarAccounts,
                collapsedCalendarAccounts = collapsedCalendarAccounts,
                onCalendarAccountExpandedChange = onCalendarAccountExpandedChange,
            )
            SettingsPage.BACKUP_RESTORE -> BackupRestoreSettingsPage(
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                autoBackup = autoBackup,
                onAutoBackupEnabledChange = onAutoBackupEnabledChange,
                onAutoBackupFolderPicked = onAutoBackupFolderPicked,
                onBackupNow = onBackupNow,
            )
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
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
                Text("Make it yours", style = MaterialTheme.typography.headlineMedium)
                Text("A little more you, in every detail.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Palette,
                title = "Appearance",
                subtitle = "Theme and navigation style",
                onClick = { onOpenPage(SettingsPage.APPEARANCE) }, position = SegmentPosition.FIRST, pastelIcon = true,
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Notifications,
                title = "Notifications",
                subtitle = "Daily briefs and reminders",
                onClick = { onOpenPage(SettingsPage.NOTIFICATIONS) }, position = SegmentPosition.MIDDLE, pastelIcon = true,
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.CalendarMonth,
                title = "Calendar",
                subtitle = "Show events from this device",
                onClick = { onOpenPage(SettingsPage.CALENDAR) }, position = SegmentPosition.MIDDLE, pastelIcon = true,
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Backup,
                title = "Backup & restore",
                subtitle = "Export or import your tasks and projects",
                onClick = { onOpenPage(SettingsPage.BACKUP_RESTORE) }, position = SegmentPosition.MIDDLE, pastelIcon = true,
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Info,
                title = "About",
                subtitle = "Version, updates and links",
                onClick = { onOpenPage(SettingsPage.ABOUT) }, position = SegmentPosition.LAST, pastelIcon = true,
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
    position: SegmentPosition = SegmentPosition.SINGLE,
    pastelIcon: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val pastel = if (pastelIcon) projectColors(title, colors.background) else null
    Card(
        onClick = onClick,
        shape = segmentShape(position),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceBright),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SETTINGS_CARD_CONTENT_PADDING, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(pastel?.container ?: colors.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = pastel?.content ?: colors.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                // No maxLines: at large font scales the subtitle wraps
                // onto a second line instead of truncating.
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Normal,
                    color = colors.onSurfaceVariant,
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
    blurEnabled: Boolean,
    onBlurEnabledChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    LazyColumn(
        state = rememberSaveable("settings-list-2", saver = LazyListState.Saver) { LazyListState() },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = SETTINGS_HORIZONTAL_GUTTER, end = SETTINGS_HORIZONTAL_GUTTER, top = settingsTopPadding(), bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item { SettingsSectionHeader("Colour theme", firstOnPage = true) }
        item {
            ThemeChoice(
                title = "Tide",
                subtitle = "The default — a quiet, cool blue",
                color = Color(0xFF335C78),
                selected = colorTheme == ColorTheme.BLUE,
                onClick = { onColorThemeChange(ColorTheme.BLUE) }, position = SegmentPosition.FIRST,
            )
        }
        item {
            ThemeChoice(
                title = "Forest",
                subtitle = "A calm, deep green",
                color = Color(0xFF476856),
                selected = colorTheme == ColorTheme.GREEN,
                onClick = { onColorThemeChange(ColorTheme.GREEN) }, position = SegmentPosition.MIDDLE,
            )
        }
        item {
            ThemeChoice(
                title = "AMOLED black",
                subtitle = "True black surfaces, day or night",
                color = Color.Black,
                selected = colorTheme == ColorTheme.AMOLED_BLACK,
                onClick = { onColorThemeChange(ColorTheme.AMOLED_BLACK) },
                outlined = true, position = SegmentPosition.MIDDLE,
            )
        }
        item {
            val amoled = colorTheme == ColorTheme.AMOLED_BLACK
            Card(
                onClick = { if (!amoled) onDarkThemeChange(!darkTheme) },
                shape = segmentShape(SegmentPosition.LAST),
                colors = CardDefaults.cardColors(containerColor = colors.surfaceBright),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Fixed height: the Switch loses its 48dp touch target when
                        // AMOLED makes it non-interactive, which used to shrink the
                        // card and shift everything below it up.
                        .height(72.dp)
                        .padding(horizontal = SETTINGS_CARD_CONTENT_PADDING),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            "Dark mode",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface.copy(alpha = if (amoled) DisabledAlpha.Content else 1f),
                        )
                        Text(
                            if (amoled) "Always on with AMOLED black" else "Easier on the eyes at night",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Normal,
                            color = colors.onSurfaceVariant.copy(alpha = if (amoled) DisabledAlpha.Supporting else 1f),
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
        item { SettingsSectionHeader("Bottom toolbar", "Choose the navigation style that feels right.") }
        item {
            NavigationChoice(
                title = "Full-width",
                subtitle = "A classic bottom bar, edge to edge",
                floating = false,
                selected = !floatingNavigation,
                onClick = { onFloatingNavigationChange(false) }, position = SegmentPosition.FIRST,
            )
        }
        item {
            NavigationChoice(
                title = "Floating",
                subtitle = "The default — a compact toolbar above the edge",
                floating = true,
                selected = floatingNavigation,
                onClick = { onFloatingNavigationChange(true) }, position = SegmentPosition.LAST,
            )
        }
        item { SettingsSectionHeader("Feel") }
        item {
            ToggleCard(
                title = "System font",
                subtitle = "Use your phone's original system font instead of Google Sans",
                checked = useSystemFont,
                onCheckedChange = onUseSystemFontChange, position = SegmentPosition.FIRST,
            )
        }
        item {
            ToggleCard(
                title = "Blur effects",
                subtitle = blurUnavailableReason(context)
                    ?: "Soft blur behind the toolbar, composer and top bar",
                checked = blurEnabled,
                onCheckedChange = onBlurEnabledChange, position = SegmentPosition.MIDDLE,
            )
        }
        item {
            ToggleCard(
                title = "Haptic feedback",
                subtitle = "Small vibrations when you complete, save or delete",
                checked = hapticsEnabled,
                onCheckedChange = onHapticsEnabledChange, position = SegmentPosition.LAST,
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
    position: SegmentPosition = SegmentPosition.SINGLE,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = { onCheckedChange(!checked) },
        shape = segmentShape(position),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceBright),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SETTINGS_CARD_CONTENT_PADDING, vertical = 12.dp),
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
    var exactAlarmsGranted by remember {
        mutableStateOf(NotificationHealth.canScheduleExactAlarms(context))
    }
    var rationaleBeforeRequest by remember { mutableStateOf(false) }

    LifecycleResumeEffect(context) {
        notificationsGranted = areNotificationsGranted(context)
        exactAlarmsGranted = NotificationHealth.canScheduleExactAlarms(context)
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
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item {
            Column {
                AnimatedVisibility(
                    visible = !notificationsGranted,
                    enter = fadeIn(Motion.fade(130)) + expandVertically(Motion.standard()),
                    exit = fadeOut(Motion.fade(100)) + shrinkVertically(Motion.standard()),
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
                                    // Permission is granted but a channel is
                                    // switched off (or app notifications are):
                                    // deep-link to the offending channel.
                                    val disabledChannel = NotificationHealth.disabledChannelId(context)
                                    if (disabledChannel != null) {
                                        openChannelSettings(context, disabledChannel)
                                    } else {
                                        openNotificationSettings(context)
                                    }
                                }
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
                AnimatedVisibility(
                    visible = notificationsGranted && !exactAlarmsGranted &&
                        (taskRemindersEnabled || dailyBriefEnabled),
                    enter = fadeIn(Motion.fade(130)) + expandVertically(Motion.standard()),
                    exit = fadeOut(Motion.fade(100)) + shrinkVertically(Motion.standard()),
                ) {
                    Column {
                        NotificationPermissionWarningCard(
                            title = "Reminders may arrive late",
                            body = "Android is batching TaskFlow's alarms. Allow exact alarms so reminders land on time.",
                            buttonLabel = "Allow exact alarms",
                            onAllowClick = { openExactAlarmSettings(context) },
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
                SettingsSectionHeader("Task reminders", firstOnPage = true)
            }
        }
        item {
            SegmentedGroup {
                Surface(shape = segmentShape(SegmentPosition.FIRST), color = colors.surfaceBright) {
                    SettingsToggleRow(
                        title = "Task reminders",
                        subtitle = "Notify before a task is due",
                        checked = taskRemindersEnabled,
                        onCheckedChange = onTaskRemindersEnabledChange,
                    )
                }
                Surface(shape = segmentShape(SegmentPosition.LAST), color = colors.surfaceBright) {
                    Column(
                        modifier = Modifier.padding(horizontal = SETTINGS_CARD_CONTENT_PADDING, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "Remind me",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface.copy(alpha = if (taskRemindersEnabled) 1f else DisabledAlpha.Content),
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
                            color = colors.onSurfaceVariant.copy(alpha = if (taskRemindersEnabled) 1f else DisabledAlpha.Supporting),
                        )
                    }
                }
            }
        }
        item {
            SettingsSectionHeader(
                title = "Daily briefs",
                subtitle = "Get a summary of what’s left, morning and afternoon.",
            )
        }
        item {
            SegmentedGroup {
                Surface(shape = segmentShape(SegmentPosition.FIRST), color = colors.surfaceBright) {
                    SettingsToggleRow(
                        title = "Daily task briefs",
                        subtitle = "Two reminders each day",
                        checked = dailyBriefEnabled,
                        onCheckedChange = onDailyBriefEnabledChange,
                    )
                }
                Surface(shape = segmentShape(SegmentPosition.MIDDLE), color = colors.surfaceBright) {
                    BriefTimeRow(
                        title = "Morning brief",
                        minutes = briefMorningMinutes,
                        enabled = dailyBriefEnabled,
                        onMinutesChange = onBriefMorningMinutesChange,
                    )
                }
                Surface(shape = segmentShape(SegmentPosition.LAST), color = colors.surfaceBright) {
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
private fun CalendarSettingsPage(
    calendarEventsEnabled: Boolean,
    calendarPermissionPermanentlyDenied: Boolean = false,
    onCalendarEventsEnabledChange: (Boolean) -> Unit,
    hiddenCalendarIds: Set<Long> = emptySet(),
    onCalendarHiddenChange: (Long, Boolean) -> Unit = { _, _ -> },
    expandedCalendarAccounts: Set<String> = emptySet(),
    collapsedCalendarAccounts: Set<String> = emptySet(),
    onCalendarAccountExpandedChange: (String, Boolean) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    // Device calendars for the show/hide filter; only readable once
    // calendar access is on. Null while loading, so the page doesn't
    // flash an empty state; re-read on resume in case calendars were
    // added/removed in the calendar app meanwhile.
    var resumeTick by remember { mutableStateOf(0) }
    var resumedOnce by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        if (resumedOnce) resumeTick++ else resumedOnce = true
        onPauseOrDispose { }
    }
    val deviceCalendars by produceState<List<DeviceCalendar>?>(
        initialValue = if (calendarEventsEnabled) null else emptyList(),
        calendarEventsEnabled,
        resumeTick,
    ) {
        value = if (calendarEventsEnabled) {
            withContext(Dispatchers.IO) { CalendarEventReader(context).readCalendars() }
        } else {
            emptyList()
        }
    }
    // Calendars grouped by account (school accounts can carry dozens);
    // large groups start collapsed so they don't clutter the page.
    // Explicit expand/collapse choices persist in DataStore, so leaving
    // and returning (or restarting) keeps each group as the user left it.
    val expandedOverrides = remember(expandedCalendarAccounts, collapsedCalendarAccounts) {
        expandedCalendarAccounts.associateWith { true } +
            collapsedCalendarAccounts.associateWith { false }
    }
    val calendarGroups = remember(deviceCalendars) {
        deviceCalendars.orEmpty()
            .groupBy { it.accountName?.takeIf { name -> name.isNotBlank() } ?: "On this device" }
            .entries.sortedBy { it.key.lowercase() }
    }
    LazyColumn(
        state = rememberSaveable("settings-list-4", saver = LazyListState.Saver) { LazyListState() },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = SETTINGS_HORIZONTAL_GUTTER, end = SETTINGS_HORIZONTAL_GUTTER, top = settingsTopPadding(), bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item {
            SettingsSectionHeader(
                title = "Calendar events",
                subtitle = "Optional, read-only events from this device.",
                firstOnPage = true,
            )
        }
        item {
            ToggleCard(
                title = "Show calendar events",
                subtitle = if (calendarPermissionPermanentlyDenied) {
                    "Calendar access is off in system Settings. Tap to open Settings."
                } else {
                    "Read-only access. TaskFlow never changes events."
                },
                checked = calendarEventsEnabled,
                onCheckedChange = onCalendarEventsEnabledChange,
                position = SegmentPosition.SINGLE,
            )
        }
        if (calendarEventsEnabled && deviceCalendars?.isEmpty() == true) {
            item {
                Text(
                    "No calendars found on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                )
            }
        }
        if (calendarEventsEnabled && !deviceCalendars.isNullOrEmpty()) {
            item {
                SettingsSectionHeader(
                    title = "Calendars",
                    subtitle = "Choose which calendars appear in Today and Upcoming.",
                )
            }
            calendarGroups.forEachIndexed { groupIndex, (account, calendars) ->
                val expanded = expandedOverrides[account] ?: (calendars.size <= 8)
                if (groupIndex > 0) {
                    // Clear breathing room between account groups so it
                    // is obvious where one email's calendars end and
                    // the next begins (rows inside a group stay 2dp).
                    item(key = "account-gap-$account") {
                        Spacer(Modifier.height(20.dp))
                    }
                }
                item(key = "account-$account") {
                    val shownCount = calendars.count { it.id !in hiddenCalendarIds }
                    Card(
                        onClick = { onCalendarAccountExpandedChange(account, !expanded) },
                        modifier = Modifier.semantics(mergeDescendants = true) {
                            contentDescription = "$account, $shownCount of " +
                                "${calendars.size} shown, " +
                                if (expanded) "expanded" else "collapsed"
                        },
                        shape = segmentShape(
                            if (expanded && calendars.isNotEmpty()) SegmentPosition.FIRST
                            else SegmentPosition.SINGLE,
                        ),
                        colors = CardDefaults.cardColors(containerColor = colors.surfaceBright),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .padding(horizontal = SETTINGS_CARD_CONTENT_PADDING, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                        account,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    )
                                Text(
                                    "$shownCount of ${calendars.size} shown",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Normal,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            val chevronRotation by animateFloatAsState(
                                targetValue = if (expanded) 180f else 0f,
                                animationSpec = Motion.standard(),
                                label = "calendarGroupChevron",
                            )
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp).rotate(chevronRotation),
                                tint = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (expanded) {
                    items(calendars.size, key = { "calendar-${calendars[it].id}" }) { index ->
                        val calendar = calendars[index]
                        val shown = calendar.id !in hiddenCalendarIds
                        val position = if (index == calendars.lastIndex) {
                            SegmentPosition.LAST
                        } else {
                            SegmentPosition.MIDDLE
                        }
                        Card(
                            onClick = { onCalendarHiddenChange(calendar.id, shown) },
                            shape = segmentShape(position),
                            colors = CardDefaults.cardColors(containerColor = colors.surfaceBright),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .padding(horizontal = SETTINGS_CARD_CONTENT_PADDING, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier.size(14.dp).clip(CircleShape)
                                        .background(calendar.color?.let { Color(it) } ?: colors.tertiary),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        calendar.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    )
                                }
                                Switch(
                                    checked = shown,
                                    onCheckedChange = { show ->
                                        onCalendarHiddenChange(calendar.id, !show)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupRestoreSettingsPage(
    onExportBackup: suspend () -> String,
    onImportBackup: suspend (TaskBackup, ImportMode) -> ImportPlan,
    autoBackup: AutoBackupState = AutoBackupState(),
    onAutoBackupEnabledChange: (Boolean) -> Unit = {},
    onAutoBackupFolderPicked: (Uri) -> Unit = {},
    onBackupNow: suspend () -> String? = { null },
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var busy by remember { mutableStateOf(false) }
    var pendingBackup by remember { mutableStateOf<TaskBackup?>(null) }
    var confirmReplaceBackup by remember { mutableStateOf<TaskBackup?>(null) }
    var statusDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE),
    ) { uri ->
        if (uri == null || busy) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            try {
                val json = withContext(Dispatchers.IO) { onExportBackup() }
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri)
                        ?: error("Could not open the selected file for writing.")
                    output.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    }
                }
                val parsed = TaskBackupCodec.decode(json)
                val summary = if (parsed is BackupParseResult.Valid) {
                    "Saved ${pluralize(parsed.backup.tasks.size, "task")} and ${pluralize(parsed.backup.projects.size, "project")}."
                } else {
                    "Your backup file was saved."
                }
                statusDialog = "Backup exported" to summary
            } catch (e: Exception) {
                statusDialog = "Export failed" to (e.message ?: "Could not save the backup file.")
            } finally {
                busy = false
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null || busy) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: error("Could not open the selected file.")
                    input.use { stream ->
                        // Cap import size so a huge file can't OOM the app.
                        val reader = stream.bufferedReader(Charsets.UTF_8)
                        val out = StringBuilder()
                        val buffer = CharArray(8192)
                        while (true) {
                            val read = reader.read(buffer)
                            if (read < 0) break
                            out.append(buffer, 0, read)
                            if (out.length > 10_000_000) {
                                error("That backup file is too large to import.")
                            }
                        }
                        out.toString()
                    }
                }
                when (val result = TaskBackupCodec.decode(json)) {
                    is BackupParseResult.Valid -> pendingBackup = result.backup
                    is BackupParseResult.Invalid -> {
                        statusDialog = "Invalid backup" to result.message
                    }
                }
            } catch (e: Exception) {
                statusDialog = "Import failed" to (e.message ?: "Could not read the selected file.")
            } finally {
                busy = false
            }
        }
    }

    fun runImport(backup: TaskBackup, mode: ImportMode) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val plan = withContext(Dispatchers.IO) { onImportBackup(backup, mode) }
                val message = when (plan.mode) {
                    ImportMode.MERGE -> buildString {
                        append("Added ${pluralize(plan.tasksToInsert.size, "task")}")
                        if (plan.skippedDuplicates > 0) {
                            append(", skipped ${pluralize(plan.skippedDuplicates, "exact duplicate")}")
                        }
                        if (plan.remappedIds > 0) {
                            append(", remapped ${pluralize(plan.remappedIds, "conflicting ID")}")
                        }
                        append(".")
                    }
                    ImportMode.REPLACE ->
                        "Restored ${pluralize(plan.tasksToInsert.size, "task")} and ${pluralize(plan.projectsToSave.size, "project")}."
                }
                statusDialog = "Import complete" to message
            } catch (e: Exception) {
                statusDialog = "Import failed" to
                    "The import did not finish, so your existing data was kept where possible. ${e.message ?: "Could not restore the backup."}"
            } finally {
                busy = false
            }
        }
    }

    val folderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        // Persist read+write so auto-backup survives restarts/reboots.
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        onAutoBackupFolderPicked(uri)
    }

    fun runBackupNow() {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val error = withContext(Dispatchers.IO) { onBackupNow() }
                statusDialog = if (error == null) {
                    "Backup saved" to "Wrote $AUTO_BACKUP_FILE_NAME to " +
                        (autoBackup.folderName ?: "the picked folder") + "."
                } else {
                    "Backup failed" to error
                }
            } finally {
                busy = false
            }
        }
    }

    LazyColumn(
        state = rememberSaveable("settings-list-5", saver = LazyListState.Saver) { LazyListState() },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = SETTINGS_HORIZONTAL_GUTTER,
            end = SETTINGS_HORIZONTAL_GUTTER,
            top = settingsTopPadding(),
            bottom = 40.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item {
            SettingsSectionHeader(
                title = "Backup & restore",
                subtitle = "Save your tasks and projects to a JSON file, or restore one later.",
                firstOnPage = true,
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Upload,
                title = "Export backup",
                subtitle = if (busy) "Working…" else "Save tasks and projects to a JSON file",
                onClick = {
                    if (!busy) {
                        view.tickHaptic()
                        exportLauncher.launch(defaultBackupFileName())
                    }
                },
                position = SegmentPosition.FIRST,
                pastelIcon = true,
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Download,
                title = "Import backup",
                subtitle = "Validate and merge or replace from a JSON file",
                onClick = {
                    if (!busy) {
                        view.tickHaptic()
                        importLauncher.launch(arrayOf(BACKUP_MIME_TYPE, "text/plain", "*/*"))
                    }
                },
                position = SegmentPosition.LAST,
                pastelIcon = true,
            )
        }
        item {
            SettingsSectionHeader(
                title = "Auto-backup",
                subtitle = "Keep $AUTO_BACKUP_FILE_NAME updated in a folder " +
                    "(e.g. one Drive syncs) whenever tasks or projects change.",
            )
        }
        item {
            ToggleCard(
                title = "Auto-backup",
                subtitle = when {
                    autoBackup.folderUri == null -> "Pick a folder below first"
                    autoBackup.lastError != null -> "Last backup failed — see below"
                    autoBackup.lastBackupAt != null ->
                        "Last backed up " + SimpleDateFormat(
                            "d MMM, h:mm a", Locale.getDefault(),
                        ).format(Date(autoBackup.lastBackupAt))
                    else -> "Writes a few seconds after each change"
                },
                checked = autoBackup.enabled,
                onCheckedChange = { enabled ->
                    view.tickHaptic()
                    onAutoBackupEnabledChange(enabled)
                },
                position = SegmentPosition.FIRST,
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.FolderOpen,
                title = "Backup folder",
                subtitle = autoBackup.folderName
                    ?: if (autoBackup.folderUri != null) "Folder picked"
                    else "Not picked yet — tap to choose",
                onClick = {
                    view.tickHaptic()
                    folderLauncher.launch(null)
                },
                position = SegmentPosition.MIDDLE,
                pastelIcon = true,
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Sync,
                title = "Back up now",
                subtitle = if (busy) "Working…"
                    else "Write $AUTO_BACKUP_FILE_NAME to the folder straight away",
                onClick = {
                    if (!busy && autoBackup.folderUri != null) {
                        view.tickHaptic()
                        runBackupNow()
                    }
                },
                position = SegmentPosition.LAST,
                pastelIcon = true,
            )
        }
        if (autoBackup.lastError != null) {
            item {
                Spacer(Modifier.height(12.dp))
                NotificationPermissionWarningCard(
                    title = "Auto-backup failed",
                    body = autoBackup.lastError,
                    buttonLabel = "Pick folder again",
                    onAllowClick = { folderLauncher.launch(null) },
                )
            }
        }
    }

    pendingBackup?.let { backup ->
        TaskflowDialog(
            onDismissRequest = { pendingBackup = null },
            title = "Import backup?",
            dismissLabel = "Cancel",
            onDismiss = { pendingBackup = null },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Found ${pluralize(backup.tasks.size, "task")} and ${pluralize(backup.projects.size, "project")} " +
                        "(app v${backup.appVersion}). Choose how to import:",
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Surface(
                        onClick = {
                            view.tickHaptic()
                            pendingBackup = null
                            runImport(backup, ImportMode.MERGE)
                        },
                        // Nested in the 20dp dialog segment across 20dp padding:
                        // 12dp outer / 4dp inner (was segmentShape 24dp,
                        // rounder than the dialog holding it).
                        shape = RoundedCornerShape(
                            topStart = nestedSurfaceRadius(20.dp, 20.dp),
                            topEnd = nestedSurfaceRadius(20.dp, 20.dp),
                            bottomStart = 4.dp,
                            bottomEnd = 4.dp,
                        ),
                        color = colors.primaryContainer,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SETTINGS_CARD_CONTENT_PADDING, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                "Merge",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onPrimaryContainer,
                            )
                            Text(
                                "Keep existing items, skip exact duplicates, and remap colliding IDs.",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Normal,
                                color = colors.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            view.tickHaptic()
                            pendingBackup = null
                            confirmReplaceBackup = backup
                        },
                        shape = RoundedCornerShape(
                            topStart = 4.dp,
                            topEnd = 4.dp,
                            bottomStart = nestedSurfaceRadius(20.dp, 20.dp),
                            bottomEnd = nestedSurfaceRadius(20.dp, 20.dp),
                        ),
                        color = colors.errorContainer,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SETTINGS_CARD_CONTENT_PADDING, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                "Replace",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onErrorContainer,
                            )
                            Text(
                                "Wipe current tasks and projects, then restore this backup.",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Normal,
                                color = colors.onErrorContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }
    }

    confirmReplaceBackup?.let { backup ->
        TaskflowDialog(
            onDismissRequest = { confirmReplaceBackup = null },
            title = "Replace all data?",
            confirmLabel = "Replace all",
            confirmDestructive = true,
            onConfirm = {
                confirmReplaceBackup = null
                runImport(backup, ImportMode.REPLACE)
            },
            dismissLabel = "Cancel",
            onDismiss = { confirmReplaceBackup = null },
        ) {
            Text(
                "This deletes all current tasks and replaces your saved projects with " +
                    "${pluralize(backup.tasks.size, "task")} and ${pluralize(backup.projects.size, "project")} " +
                    "from this backup.",
            )
        }
    }

    statusDialog?.let { (title, message) ->
        TaskflowDialog(
            onDismissRequest = { statusDialog = null },
            title = title,
            confirmLabel = "OK",
            onConfirm = { statusDialog = null },
        ) {
            Text(message)
        }
    }
}

private fun pluralize(count: Int, singular: String): String =
    "$count $singular${if (count == 1) "" else "s"}"

@Composable
private fun NotificationPermissionWarningCard(
    title: String = "Notifications are off",
    body: String = "Reminders and daily briefs won't be delivered until you allow notifications.",
    buttonLabel: String = "Allow notifications",
    onAllowClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = colors.errorContainer,
            contentColor = colors.onErrorContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SETTINGS_CARD_CONTENT_PADDING),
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
                        title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onErrorContainer,
                    )
                    Text(
                        body,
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
                Text(buttonLabel)
            }
        }
    }
}

private fun areNotificationsGranted(context: Context): Boolean {
    // Includes per-channel importance: a switched-off channel silently
    // drops notifications even when the app-level permission is granted.
    val channelOk = NotificationHealth.disabledChannelId(context) == null
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED &&
            NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            channelOk
    } else {
        NotificationManagerCompat.from(context).areNotificationsEnabled() && channelOk
    }
}

private fun openChannelSettings(context: Context, channelId: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
        }
        context.startActivity(intent)
    } else {
        openNotificationSettings(context)
    }
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val intent = Intent(
            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
            Uri.parse("package:${context.packageName}"),
        )
        context.startActivity(intent)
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
private fun SettingsSectionHeader(
    title: String,
    subtitle: String? = null,
    firstOnPage: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        // Sameer section label: titleMedium, 16dp above / 8dp below.
        // No horizontal padding of its own: the page gutter already
        // insets it, so the header aligns with the card edge below
        // it on both sides. The first header on a page drops its
        // top padding: the page already rests PAGE_TOP_MARGIN below
        // the top bar, and the extra 16dp made Settings sub-pages
        // start 32dp down while every main page heading starts at
        // 16dp.
        // Explicit zero start/end: the page gutter (22dp) is the
        // only horizontal inset, exactly like the cards below, so
        // header and description align with the card edges on
        // BOTH sides (22dp from each screen edge). No extra inset
        // on either side.
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 0.dp,
                end = 0.dp,
                top = if (firstOnPage) 0.dp else 16.dp,
                bottom = 8.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
            modifier = Modifier.fillMaxWidth(),
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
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
            .padding(horizontal = SETTINGS_CARD_CONTENT_PADDING, vertical = 12.dp),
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
        animationSpec = Motion.fade(200),
        label = "leadPillContainer",
    )
    // 48dp touch target around the unchanged 40dp visual pill;
    // selectable gives TalkBack the radio role and selected state.
    Box(
        modifier = modifier
            .height(48.dp)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(CircleShape)
                .background(containerColor)
                .border(
                    1.dp,
                    if (selected) colors.primary.copy(alpha = if (enabled) 0.6f else DisabledAlpha.Border) else colors.outlineVariant,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurface.copy(alpha = if (enabled) 1f else DisabledAlpha.Content),
                maxLines = 1,
            )
        }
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
    val context = LocalContext.current
    var showPicker by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { showPicker = true }
            .padding(horizontal = SETTINGS_CARD_CONTENT_PADDING, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.onSurface.copy(alpha = if (enabled) 1f else DisabledAlpha.Content),
            modifier = Modifier.weight(1f),
        )
        Text(
            formatMinutesOfDay(minutes, DateFormat.is24HourFormat(context)),
            style = MaterialTheme.typography.titleSmall,
            color = colors.primary.copy(alpha = if (enabled) 1f else DisabledAlpha.Accent),
        )
    }
    if (showPicker) {
        val pickerState = rememberTimePickerState(
            initialHour = minutes / 60,
            initialMinute = minutes % 60,
            is24Hour = DateFormat.is24HourFormat(context),
        )
        TaskflowDialog(
            onDismissRequest = { showPicker = false },
            title = title,
            confirmLabel = "Set",
            onConfirm = {
                onMinutesChange(pickerState.hour * 60 + pickerState.minute)
                showPicker = false
            },
            dismissLabel = "Cancel",
        ) {
            DialogCenteredContent {
                TimePicker(state = pickerState)
            }
        }
    }
}

private fun formatMinutesOfDay(minutes: Int, is24Hour: Boolean): String {
    val hour24 = minutes / 60
    val minute = minutes % 60
    if (is24Hour) return "%d:%02d".format(hour24, minute)
    val suffix = if (hour24 < 12) "am" else "pm"
    val hour12 = when (val h = hour24 % 12) {
        0 -> 12
        else -> h
    }
    return "%d:%02d %s".format(hour12, minute, suffix)
}

@OptIn(ExperimentalFoundationApi::class)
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
    val developerModeEnabled by updatePreferences.developerModeEnabled
        .collectAsState(initial = false)
    val autoCheckEnabled by updatePreferences.autoCheckEnabled
        .collectAsState(initial = true)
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

    // Scrollable: at large font scales (or short windows) the rows and
    // footer used to overflow/clip instead of scrolling into reach.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = SETTINGS_HORIZONTAL_GUTTER, end = SETTINGS_HORIZONTAL_GUTTER, top = settingsTopPadding(), bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(colorResource(R.color.ic_launcher_background))
                .combinedClickable(
                    onClick = {},
                    onLongClick = {
                        val enabled = !developerModeEnabled
                        view.tickHaptic()
                        scope.launch {
                            updatePreferences.setDeveloperModeEnabled(enabled)
                        }
                        Toast.makeText(
                            context,
                            if (enabled) {
                                "Developer options enabled"
                            } else {
                                "Developer options disabled"
                            },
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    onLongClickLabel = "Toggle developer options",
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = "TaskFlow icon",
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "TaskFlow",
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
            position = SegmentPosition.FIRST,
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
        Spacer(Modifier.height(2.dp))
        ToggleCard(
            title = "Automatic update checks",
            subtitle = "Check for a new version when the app opens",
            checked = autoCheckEnabled,
            onCheckedChange = { enabled ->
                view.tickHaptic()
                scope.launch { updatePreferences.setAutoCheckEnabled(enabled) }
            },
            position = SegmentPosition.MIDDLE,
        )
        Spacer(Modifier.height(2.dp))
        SettingsRow(
            position = SegmentPosition.MIDDLE,
            icon = Icons.Rounded.Code,
            title = "Source code",
            subtitle = "github.com/MoTheAmazing/TaskFlow",
            onClick = {
                view.tickHaptic()
                uriHandler.openUri(GITHUB_REPO_URL)
            },
        )
        Spacer(Modifier.height(2.dp))
        SettingsRow(
            position = SegmentPosition.LAST,
            icon = Icons.Rounded.Info,
            title = "Open-source licences",
            subtitle = "Google Sans Flex · SIL Open Font License 1.1",
            onClick = {
                view.tickHaptic()
                uriHandler.openUri("https://openfontlicense.org")
            },
        )
        AnimatedVisibility(
            visible = developerModeEnabled,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column {
                Spacer(Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader("Developer options")
                }
                ToggleCard(
                    title = "Preview builds",
                    subtitle = "Also check for preview (pre-release) builds",
                    checked = previewBuildsEnabled,
                    onCheckedChange = { enabled ->
                        view.tickHaptic()
                        scope.launch { updatePreferences.setPreviewBuildsEnabled(enabled) }
                    },
                )
            }
        }
        Spacer(Modifier.height(40.dp))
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
        TaskflowDialog(
            onDismissRequest = { updateError = null },
            title = "Check for updates",
            confirmLabel = "OK",
            onConfirm = { updateError = null },
        ) {
            Text(message)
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
    position: SegmentPosition = SegmentPosition.SINGLE,
) {
    val colors = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceBright,
        animationSpec = Motion.fade(200),
        label = "themeChoiceContainer",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else Color.Transparent,
        animationSpec = Motion.fade(200),
        label = "themeChoiceBorder",
    )
    Card(
        onClick = onClick,
        shape = segmentShape(position),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SETTINGS_CARD_CONTENT_PADDING, vertical = 14.dp),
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
    position: SegmentPosition = SegmentPosition.SINGLE,
) {
    val colors = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceBright,
        animationSpec = Motion.fade(200),
        label = "navChoiceContainer",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else Color.Transparent,
        animationSpec = Motion.fade(200),
        label = "navChoiceBorder",
    )
    Card(
        onClick = onClick,
        shape = segmentShape(position),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SETTINGS_CARD_CONTENT_PADDING, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 58.dp, height = 42.dp)
                    // Concentric in the 24dp segment across 16dp row
                    // padding: 24 - 16 = 8 (was small/16).
                    .clip(RoundedCornerShape(concentricRadius(24.dp, 16.dp)))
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
                                RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp) // intentional: mini nav-bar preview geometry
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
                animationSpec = Motion.popIn(),
            ) + fadeIn(Motion.fade(150)),
            exit = scaleOut(
                targetScale = 0.6f,
                animationSpec = Motion.snappy(),
            ) + fadeOut(Motion.fade(120)),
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

