package com.unideck.app.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.ui.components.rememberUniDeckHaptics

private data class SettingsHubItem(
    val key: String,
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun SettingsScreen(
    @Suppress("UNUSED_PARAMETER") preferences: UserPreferences,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenAcademic: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenBackup: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onSaveUserProfile: (String, Int?, Int?) -> Unit = { _, _, _ -> },
    onReplayTutorial: () -> Unit
) {
    var showAboutDialog by remember { mutableStateOf(false) }
    val haptics = rememberUniDeckHaptics()

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text("About UniDeck", style = MaterialTheme.typography.headlineSmall)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "UniDeck v2.0.0",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "100% offline-first academic companion. Your timetable, attendance logs, exam scores, and .unideck backups stay strictly on your device with zero tracking or cloud lock-in.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    val hubItems = listOf(
        SettingsHubItem(
            key = "settings_row_appearance",
            icon = Icons.Filled.Palette,
            title = "Look & Feel",
            subtitle = "Theme colors, dark mode, font & app icon",
            testTag = "settings_row_appearance",
            onClick = {
                haptics.tick()
                onOpenAppearance()
            }
        ),
        SettingsHubItem(
            key = "settings_row_academic",
            icon = Icons.Filled.School,
            title = "Academic & Semesters",
            subtitle = "Attendance target, semesters & profile",
            testTag = "settings_row_academic",
            onClick = {
                haptics.tick()
                onOpenAcademic()
            }
        ),
        SettingsHubItem(
            key = "settings_row_reminders",
            icon = Icons.Filled.NotificationsActive,
            title = "Reminders & Time",
            subtitle = "Class alerts, lead time & 24-hour clock",
            testTag = "settings_row_reminders",
            onClick = {
                haptics.tick()
                onOpenReminders()
            }
        ),
        SettingsHubItem(
            key = "settings_row_backup",
            icon = Icons.Filled.Backup,
            title = "Backup & Restore",
            subtitle = "Local .unideck backups & auto-save",
            testTag = "settings_row_backup",
            onClick = {
                haptics.tick()
                onOpenBackup()
            }
        ),
        SettingsHubItem(
            key = "settings_row_replay_tutorial",
            icon = Icons.Filled.AutoAwesome,
            title = "Setup Wizard",
            subtitle = "Revisit the 3-step quick setup",
            testTag = "settings_row_replay_tutorial",
            onClick = {
                haptics.tick()
                onReplayTutorial()
            }
        ),
        SettingsHubItem(
            key = "settings_row_about",
            icon = Icons.Filled.Info,
            title = "About UniDeck",
            subtitle = "Version 2.0.0 & offline-first info",
            testTag = "settings_row_about",
            onClick = {
                haptics.tick()
                showAboutDialog = true
            }
        )
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                IconButton(
                    onClick = {
                        haptics.tick()
                        onBack()
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .testTag("settings_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item(key = "settings_display_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 20.dp),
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

            itemsIndexed(
                items = hubItems,
                key = { _, item -> item.key }
            ) { index, item ->
                val topRadius = if (index == 0) 24.dp else 6.dp
                val bottomRadius = if (index == hubItems.lastIndex) 24.dp else 6.dp
                val shape = RoundedCornerShape(
                    topStart = topRadius,
                    topEnd = topRadius,
                    bottomStart = bottomRadius,
                    bottomEnd = bottomRadius
                )
                Surface(
                    shape = shape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .clickable(onClick = item.onClick)
                        .testTag(item.testTag)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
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
                }
            }
        }
    }
}
