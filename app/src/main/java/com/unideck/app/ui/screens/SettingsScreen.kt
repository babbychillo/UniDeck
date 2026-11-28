package com.unideck.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.notifications.BirthdayNotificationScheduler
import com.unideck.app.ui.components.rememberUniDeckHaptics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenAcademic: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenBackup: () -> Unit,
    onSaveUserProfile: (String, Int?, Int?) -> Unit,
    onReplayTutorial: () -> Unit
) {
    var showProfileDialog by remember { mutableStateOf(false) }
    val haptics = rememberUniDeckHaptics()

    if (showProfileDialog) {
        ProfileEditorDialog(
            initialName = preferences.userName,
            initialBirthMonth = preferences.birthMonth,
            initialBirthDay = preferences.birthDay,
            onDismiss = { showProfileDialog = false },
            onSave = { name, month, day ->
                haptics.confirm()
                onSaveUserProfile(name, month, day)
                showProfileDialog = false
            }
        )
    }

    val formattedBirthdate = remember(preferences.birthMonth, preferences.birthDay) {
        BirthdayNotificationScheduler.formatBirthdateDisplay(preferences.birthMonth, preferences.birthDay)
    }
    val profileSubtitle = remember(preferences.userName, formattedBirthdate) {
        val namePart = preferences.userName.trim().takeIf { it.isNotEmpty() }
        when {
            namePart != null && formattedBirthdate != null -> "$namePart • Birthday: $formattedBirthdate"
            namePart != null -> "$namePart • Add birthday for a 12:01 AM wish"
            formattedBirthdate != null -> "Birthday: $formattedBirthdate • Add your name"
            else -> "Add your name & optional birthday (100% on-device)"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp)
        ) {
            item(key = "settings_header_profile") {
                FlatSettingsSectionHeader("Profile")
            }

            item(key = "settings_row_profile") {
                FlatSettingsRow(
                    icon = Icons.Filled.Person,
                    title = "Your Profile",
                    subtitle = profileSubtitle,
                    onClick = { showProfileDialog = true },
                    modifier = Modifier.testTag("settings_row_profile"),
                    trailing = {
                        Text(
                            text = if (preferences.userName.isNotBlank() || formattedBirthdate != null) "Edit" else "Set up",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }

            item(key = "settings_header_preferences") {
                FlatSettingsSectionHeader("App & Academics")
            }

            item(key = "settings_row_appearance") {
                FlatSettingsRow(
                    icon = Icons.Filled.Palette,
                    title = "Appearance",
                    subtitle = "Theme, pure black, accent color, buddy, app icon, and font",
                    onClick = onOpenAppearance,
                    modifier = Modifier.testTag("settings_row_appearance")
                )
            }

            item(key = "settings_row_academic") {
                FlatSettingsRow(
                    icon = Icons.Filled.School,
                    title = "Academic & Semesters",
                    subtitle = "Attendance target, grade cutoffs, and semester dates",
                    onClick = onOpenAcademic,
                    modifier = Modifier.testTag("settings_row_academic")
                )
            }

            item(key = "settings_row_reminders") {
                FlatSettingsRow(
                    icon = Icons.Filled.NotificationsActive,
                    title = "Reminders & Time",
                    subtitle = "Class alerts, deadline reminders, and 12h/24h format",
                    onClick = onOpenReminders,
                    modifier = Modifier.testTag("settings_row_reminders")
                )
            }

            item(key = "settings_row_backup") {
                FlatSettingsRow(
                    icon = Icons.Filled.Backup,
                    title = "Backup & Restore",
                    subtitle = "Manual .unideck/.json export/import and auto daily backup",
                    onClick = onOpenBackup,
                    modifier = Modifier.testTag("settings_row_backup")
                )
            }

            item(key = "settings_header_about") {
                FlatSettingsSectionHeader("About")
            }

            item(key = "settings_row_replay_tutorial") {
                FlatSettingsRow(
                    icon = Icons.Filled.AutoAwesome,
                    title = "Replay Tutorial",
                    subtitle = "Revisit the interactive buddy guide & setup wizard anytime",
                    onClick = {
                        haptics.tick()
                        onReplayTutorial()
                    },
                    modifier = Modifier.testTag("settings_row_replay_tutorial")
                )
            }
        }
    }
}

@Composable
private fun ProfileEditorDialog(
    initialName: String,
    initialBirthMonth: Int?,
    initialBirthDay: Int?,
    onDismiss: () -> Unit,
    onSave: (String, Int?, Int?) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var birthMonth by remember { mutableStateOf(initialBirthMonth) }
    var birthDay by remember { mutableStateOf(initialBirthDay) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text("Your Profile", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Name or nickname (optional)") },
                    placeholder = { Text("e.g., Rahul") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_dialog_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Cake,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Birthdate (optional)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    if (birthMonth != null && birthDay != null) {
                        TextButton(
                            onClick = {
                                birthMonth = null
                                birthDay = null
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("profile_dialog_clear_birthdate")
                        ) {
                            Text("Clear", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                BirthdateMonthDayPickerRow(
                    birthMonth = birthMonth,
                    birthDay = birthDay,
                    onBirthdateChange = { m, d ->
                        birthMonth = m
                        birthDay = d
                    }
                )

                Text(
                    text = "Stored 100% locally for daily greetings and a 12:01 AM birthday wish from your buddy.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), birthMonth, birthDay) },
                modifier = Modifier.testTag("profile_dialog_save")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (name.isNotBlank() || birthMonth != null) {
                    TextButton(
                        onClick = { onSave("", null, null) },
                        modifier = Modifier.testTag("profile_dialog_clear_all")
                    ) {
                        Text("Clear All")
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("profile_dialog_cancel")
                ) {
                    Text("Cancel")
                }
            }
        }
    )
}
