package com.unideck.app.ui.screens

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unideck.app.data.prefs.ThemeMode
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.ui.components.IconAnimationType
import com.unideck.app.ui.components.expressiveIconTap
import com.unideck.app.ui.components.rememberUniDeckHaptics
import java.text.DateFormat
import java.util.Date

private data class SettingsHubItem(
    val key: String,
    val icon: ImageVector,
    val iconAnimationType: IconAnimationType = IconAnimationType.CHECK_POP,
    val title: String,
    val subtitle: String,
    val statusText: String,
    val highlightStatus: Boolean = false,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenAcademic: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenBackup: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onSaveUserProfile: (String, Int?, Int?) -> Unit = { _, _, _ -> },
    onReplayTutorial: () -> Unit
) {
    val haptics = rememberUniDeckHaptics()

    val themeSummary = remember(preferences.themeMode, preferences.dynamicMonetEnabled) {
        when (preferences.themeMode) {
            ThemeMode.DARK -> "Dark"
            ThemeMode.LIGHT -> "Light"
            ThemeMode.SYSTEM -> "Auto"
        } + if (preferences.dynamicMonetEnabled) " · Dynamic" else ""
    }

    val academicSummary = remember(preferences.minAttendanceThreshold, preferences.completedSemesterIds) {
        buildString {
            append("${preferences.minAttendanceThreshold}% target")
            if (preferences.completedSemesterIds.isNotEmpty()) {
                append(" · ${preferences.completedSemesterIds.size} done")
            }
        }
    }

    val reminderStatus = remember(preferences.use24HourFormat, preferences.reminderLeadMinutes) {
        val clockLabel = if (preferences.use24HourFormat) "24h" else "12h"
        if (preferences.reminderLeadMinutes > 0) {
            "${preferences.reminderLeadMinutes}m · $clockLabel"
        } else {
            "Off · $clockLabel"
        }
    }

    val backupStatus = remember(preferences.autoBackupEnabled) {
        if (preferences.autoBackupEnabled) "Auto-save on" else "Manual"
    }

    val personalizationItems = remember(
        themeSummary,
        preferences.dynamicMonetEnabled,
        preferences.hasCompletedOnboarding,
        haptics,
        onOpenAppearance,
        onReplayTutorial
    ) {
        listOf(
            SettingsHubItem(
                key = "settings_row_appearance",
                icon = Icons.Filled.Palette,
                iconAnimationType = IconAnimationType.PALETTE_TILT,
                title = "Look & Feel",
                subtitle = "Theme colors, dark mode, font & app icon",
                statusText = themeSummary,
                highlightStatus = preferences.dynamicMonetEnabled,
                testTag = "settings_row_appearance",
                onClick = {
                    haptics.tick()
                    onOpenAppearance()
                }
            ),
            SettingsHubItem(
                key = "settings_row_replay_tutorial",
                icon = Icons.Filled.AutoAwesome,
                iconAnimationType = IconAnimationType.STAR_TWINKLE,
                title = "Setup Wizard",
                subtitle = "Revisit the interactive companion setup",
                statusText = if (preferences.hasCompletedOnboarding) "Completed" else "Ready",
                highlightStatus = !preferences.hasCompletedOnboarding,
                testTag = "settings_row_replay_tutorial",
                onClick = {
                    haptics.tick()
                    onReplayTutorial()
                }
            )
        )
    }

    val academicItems = remember(
        academicSummary,
        reminderStatus,
        preferences.reminderLeadMinutes,
        haptics,
        onOpenAcademic,
        onOpenReminders
    ) {
        listOf(
            SettingsHubItem(
                key = "settings_row_academic",
                icon = Icons.Filled.School,
                iconAnimationType = IconAnimationType.CAP_TOSS,
                title = "Academic & Semesters",
                subtitle = "Attendance target, semesters & profile",
                statusText = academicSummary,
                highlightStatus = true,
                testTag = "settings_row_academic",
                onClick = {
                    haptics.tick()
                    onOpenAcademic()
                }
            ),
            SettingsHubItem(
                key = "settings_row_reminders",
                icon = Icons.Filled.NotificationsActive,
                iconAnimationType = IconAnimationType.BELL_RING,
                title = "Reminders & Time",
                subtitle = "Class alerts, lead time & 24-hour clock",
                statusText = reminderStatus,
                highlightStatus = preferences.reminderLeadMinutes > 0,
                testTag = "settings_row_reminders",
                onClick = {
                    haptics.tick()
                    onOpenReminders()
                }
            )
        )
    }

    val storageItems = remember(
        backupStatus,
        preferences.autoBackupEnabled,
        haptics,
        onOpenBackup
    ) {
        listOf(
            SettingsHubItem(
                key = "settings_row_backup",
                icon = Icons.Filled.Backup,
                iconAnimationType = IconAnimationType.SHIELD_PULSE,
                title = "Backup & Restore",
                subtitle = "Local .unideck backups & auto-save",
                statusText = backupStatus,
                highlightStatus = preferences.autoBackupEnabled,
                testTag = "settings_row_backup",
                onClick = {
                    haptics.tick()
                    onOpenBackup()
                }
            )
        )
    }

    val lastBackupFormatted = remember(preferences.lastAutoBackupTimestamp) {
        preferences.lastAutoBackupTimestamp?.let { ts ->
            DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(ts))
        }
    }

    val storageReadinessBody = remember(
        preferences.autoBackupEnabled,
        preferences.autoBackupFolderName,
        lastBackupFormatted
    ) {
        when {
            preferences.autoBackupEnabled && lastBackupFormatted != null -> {
                val folderLabel = preferences.autoBackupFolderName?.takeIf { it.isNotBlank() }
                if (folderLabel != null) {
                    "Auto-save active in $folderLabel · Last saved $lastBackupFormatted."
                } else {
                    "Auto-save active on-device · Last saved $lastBackupFormatted."
                }
            }
            preferences.autoBackupEnabled -> {
                val folderLabel = preferences.autoBackupFolderName?.takeIf { it.isNotBlank() }
                if (folderLabel != null) {
                    "Auto-save enabled in $folderLabel · .unideck snapshots stay local."
                } else {
                    "Auto-save enabled · .unideck snapshots stay local on your device."
                }
            }
            else -> "Timetables, attendance & grades stay offline on-device. Export a .unideck snapshot anytime."
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                val backInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        haptics.tick()
                        onBack()
                    },
                    interactionSource = backInteraction,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.expressiveIconTap(
                            type = IconAnimationType.BACK_NUDGE,
                            interactionSource = backInteraction
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "settings_display_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tweak your experience",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            item(key = "settings_group_personalization") {
                SettingsGroupCard(
                    title = "Personalization",
                    items = personalizationItems
                )
            }

            item(key = "settings_group_academics") {
                SettingsGroupCard(
                    title = "Academics & Schedule",
                    items = academicItems
                )
            }

            item(key = "settings_group_storage") {
                SettingsGroupCard(
                    title = "Storage & Backups",
                    items = storageItems
                )
            }

            item(key = "settings_storage_readiness_card") {
                val readinessInteraction = remember { MutableInteractionSource() }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = readinessInteraction,
                            indication = LocalIndication.current
                        ) {
                            haptics.tick()
                            onOpenBackup()
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (preferences.autoBackupEnabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = if (preferences.autoBackupEnabled) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    modifier = Modifier
                                        .size(20.dp)
                                        .expressiveIconTap(interactionSource = readinessInteraction)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Offline .unideck Readiness",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                SettingsStatusPill(
                                    text = if (preferences.autoBackupEnabled) "Protected" else "On-device",
                                    highlighted = preferences.autoBackupEnabled
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = storageReadinessBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    items: List<SettingsHubItem>
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 10.dp, bottom = 8.dp)
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { index, item ->
                    val rowInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = rowInteraction,
                                indication = LocalIndication.current,
                                onClick = item.onClick
                            )
                            .testTag(item.testTag)
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(24.dp)
                                .expressiveIconTap(
                                    type = item.iconAnimationType,
                                    interactionSource = rowInteraction
                                )
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                SettingsStatusPill(
                                    text = item.statusText,
                                    highlighted = item.highlightStatus
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (index < items.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsStatusPill(
    text: String,
    highlighted: Boolean
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (highlighted) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
