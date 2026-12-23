package com.unideck.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unideck.app.BuildConfig
import com.unideck.app.data.prefs.ThemeMode
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.SyllabusProgressMode
import com.unideck.app.system.ReleaseInfo
import com.unideck.app.system.UpdateCheckResult
import com.unideck.app.system.UpdateChecker
import com.unideck.app.ui.components.IconAnimationType
import com.unideck.app.ui.components.expressiveIconTap
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.TABULAR_NUMS
import kotlinx.coroutines.launch

private data class SettingsHubItem(
    val key: String,
    val icon: ImageVector,
    val iconAnimationType: IconAnimationType = IconAnimationType.CHECK_POP,
    val title: String,
    val subtitle: String,
    val statusText: String,
    val highlightStatus: Boolean = false,
    val testTag: String,
    val onStatusPillClick: (() -> Unit)? = null,
    val onClick: () -> Unit
)

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    semesterCount: Int = 1,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenAcademic: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenShareTimetable: () -> Unit = {},
    onOpenBackup: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onSaveUserProfile: (String, Int?, Int?) -> Unit = { _, _, _ -> },
    onReplayTutorial: () -> Unit,
    onResetTutorials: () -> Unit = {},
    onUnlockSecretIcon: () -> Unit = {},
    onSetSyllabusProgressMode: (SyllabusProgressMode) -> Unit = {}
) {
    val haptics = rememberUniDeckHaptics()

    val themeSummary = remember(
        preferences.themeMode,
        preferences.dynamicMonetEnabled
    ) {
        val modeLabel = when (preferences.themeMode) {
            ThemeMode.DARK -> "Dark"
            ThemeMode.LIGHT -> "Light"
            ThemeMode.SYSTEM -> "Auto"
        }
        buildString {
            append(modeLabel)
            if (preferences.dynamicMonetEnabled) append(" · Dynamic")
        }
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
        haptics,
        onOpenAppearance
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

    val shareTimetableItems = remember(semesterCount, haptics, onOpenShareTimetable) {
        val badgeText = if (semesterCount > 1) "$semesterCount Sem" else "Multi-Sem"
        listOf(
            SettingsHubItem(
                key = "settings_row_share_timetable",
                icon = Icons.Filled.CalendarMonth,
                iconAnimationType = IconAnimationType.FOLDER_OPEN,
                title = "Share Timetable",
                subtitle = "Share separate, all, or selected semesters",
                statusText = badgeText,
                highlightStatus = true,
                testTag = "settings_row_share_timetable",
                onClick = {
                    haptics.tick()
                    onOpenShareTimetable()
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

    val setupItems = remember(preferences.hasCompletedOnboarding, haptics, onReplayTutorial) {
        listOf(
            SettingsHubItem(
                key = "settings_row_replay_tutorial",
                icon = Icons.Filled.AutoAwesome,
                iconAnimationType = IconAnimationType.STAR_TWINKLE,
                title = "Setup Wizard",
                subtitle = "Revisit the interactive companion setup",
                statusText = if (preferences.hasCompletedOnboarding) "Completed" else "Pending",
                highlightStatus = !preferences.hasCompletedOnboarding,
                testTag = "settings_row_replay_tutorial",
                onClick = {
                    haptics.tick()
                    onReplayTutorial()
                }
            )
        )
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentVersionName = BuildConfig.VERSION_NAME
    var isCheckingUpdates by remember { mutableStateOf(false) }
    var updateStatusText by remember { mutableStateOf("v$currentVersionName") }
    var updateHighlight by remember { mutableStateOf(false) }
    var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var updateSubtitle by remember { mutableStateOf("Current version v$currentVersionName") }
    var versionTapCount by remember { mutableIntStateOf(0) }
    var lastVersionTapAtMs by remember { mutableLongStateOf(0L) }

    val handleVersionTap: () -> Unit = {
        if (!preferences.hasUnlockedSecretIcon) {
            val nowMs = System.currentTimeMillis()
            val nextCount = if (nowMs - lastVersionTapAtMs <= 2000L) versionTapCount + 1 else 1
            lastVersionTapAtMs = nowMs
            if (nextCount >= 7) {
                versionTapCount = 0
                onUnlockSecretIcon()
                haptics.confirm()
                Toast.makeText(
                    context,
                    "You found it! Secret icon unlocked.",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                versionTapCount = nextCount
            }
        }
    }

    availableRelease?.let { release ->
        val cs = MaterialTheme.colorScheme
        AlertDialog(
            onDismissRequest = { availableRelease = null },
            containerColor = cs.surfaceContainerHigh,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = cs.primary
                )
            },
            title = {
                Text(
                    text = "Update Available",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = cs.primaryContainer
                        ) {
                            Text(
                                text = release.tagName,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = cs.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "Installed: v$currentVersionName",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainer,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                    ) {
                        Text(
                            text = release.releaseNotes.ifBlank { "View release notes and download on GitHub." },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        availableRelease = null
                        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(release.htmlUrl))
                        try {
                            context.startActivity(viewIntent)
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(
                                context,
                                "No browser app found to open the release page",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier.testTag("update_dialog_open_release")
                ) {
                    Text("Open Release")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { availableRelease = null },
                    modifier = Modifier.testTag("update_dialog_later")
                ) {
                    Text("Later")
                }
            }
        )
    }

    val aboutItems = remember(
        isCheckingUpdates,
        updateStatusText,
        updateHighlight,
        updateSubtitle,
        onResetTutorials,
        haptics
    ) {
        listOf(
            SettingsHubItem(
                key = "settings_row_check_updates",
                icon = Icons.Rounded.SystemUpdate,
                iconAnimationType = IconAnimationType.SHIELD_PULSE,
                title = "Check for Updates",
                subtitle = updateSubtitle,
                statusText = updateStatusText,
                highlightStatus = updateHighlight,
                testTag = "settings_row_check_updates",
                onStatusPillClick = handleVersionTap,
                onClick = {
                    if (isCheckingUpdates) return@SettingsHubItem
                    haptics.tick()
                    isCheckingUpdates = true
                    updateStatusText = "Checking…"
                    updateSubtitle = "Checking GitHub Releases…"
                    updateHighlight = false
                    scope.launch {
                        when (val result = UpdateChecker.checkLatestRelease(currentVersionName)) {
                            is UpdateCheckResult.UpdateAvailable -> {
                                updateStatusText = result.release.tagName
                                updateSubtitle = "New version available on GitHub"
                                updateHighlight = true
                                availableRelease = result.release
                            }
                            is UpdateCheckResult.UpToDate -> {
                                updateStatusText = "Up to date"
                                updateSubtitle = "Current version v${result.currentVersion} (latest)"
                                updateHighlight = false
                                Toast.makeText(
                                    context,
                                    "You're up to date (v${result.currentVersion})",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            is UpdateCheckResult.Error -> {
                                updateStatusText = "Offline"
                                updateSubtitle = result.message
                                updateHighlight = false
                                Toast.makeText(
                                    context,
                                    result.message,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        isCheckingUpdates = false
                    }
                }
            ),
            SettingsHubItem(
                key = "settings_row_reset_tutorials",
                icon = Icons.Rounded.Replay,
                iconAnimationType = IconAnimationType.SHIELD_PULSE,
                title = "Reset Tutorials",
                subtitle = "Replay Syllabus, Cram Mode, Auto-Parse & AI Import guides",
                statusText = "Reset",
                testTag = "settings_row_reset_tutorials",
                onClick = {
                    haptics.confirm()
                    onResetTutorials()
                }
            )
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp)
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
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                )
            }
        }
    ) { innerPadding ->
        val listState = rememberLazyListState()
        val hasCompanion = preferences.companionEnabled && preferences.selectedCompanion.isNotBlank()
        val isInspectionMode = LocalInspectionMode.current
        val isAtBottom by remember(listState) {
            derivedStateOf {
                !listState.canScrollForward && listState.layoutInfo.totalItemsCount > 0
            }
        }
        var hasTickedForBottom by remember { mutableStateOf(false) }
        LaunchedEffect(isAtBottom, hasCompanion, isInspectionMode) {
            if (isAtBottom && hasCompanion && !isInspectionMode) {
                if (!hasTickedForBottom) {
                    haptics.tick()
                    hasTickedForBottom = true
                }
            } else if (!isAtBottom) {
                hasTickedForBottom = false
            }
        }
        val peekProgress by animateFloatAsState(
            targetValue = if (hasCompanion && (isAtBottom || isInspectionMode)) 1f else 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow
            ),
            label = "settingsCompanionPeekProgress"
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L
            val lastBackupTs = preferences.lastAutoBackupTimestamp
            val isBackupMissing = lastBackupTs == null || lastBackupTs <= 0L
            val isBackupStale = !isBackupMissing && (System.currentTimeMillis() - lastBackupTs) > sevenDaysMs
            if (isBackupMissing || isBackupStale) {
                item(key = "settings_backup_warning_banner") {
                    val cs = MaterialTheme.colorScheme
                    val bannerTitle = if (isBackupMissing) {
                        "No backup saved yet"
                    } else {
                        "Backup is over 7 days old"
                    }
                    val bannerSubtitle = if (isBackupMissing) {
                        "Tap to pick a folder and enable daily offline backups."
                    } else {
                        "Tap to open Backup & Restore and save a fresh offline backup."
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cs.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                haptics.tick()
                                onOpenBackup()
                            }
                            .testTag("settings_backup_warning_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = "Backup warning",
                                tint = cs.onErrorContainer,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bannerTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onErrorContainer
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = bannerSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onErrorContainer.copy(alpha = 0.9f)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = cs.onErrorContainer
                            )
                        }
                    }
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
                    items = academicItems,
                    footerContent = {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                        SyllabusProgressModeSelector(
                            selectedMode = preferences.syllabusProgressMode,
                            onSelectMode = { mode ->
                                haptics.tick()
                                onSetSyllabusProgressMode(mode)
                            }
                        )
                    }
                )
            }

            item(key = "settings_group_share_timetable") {
                SettingsGroupCard(
                    title = "Share Timetable",
                    items = shareTimetableItems
                )
            }

            item(key = "settings_group_storage") {
                SettingsGroupCard(
                    title = "Storage & Backups",
                    items = storageItems
                )
            }

            item(key = "settings_group_setup") {
                SettingsGroupCard(
                    title = "Setup & Companion",
                    items = setupItems
                )
            }

            item(key = "settings_group_about") {
                SettingsGroupCard(
                    title = "About",
                    items = aboutItems
                )
            }

            item(key = "settings_version_footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "UniDeck v$currentVersionName",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = handleVersionTap
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("settings_version_footer")
                    )
                    if (hasCompanion) {
                        // Fixed-height clipped container prevents layout/scroll oscillation when revealing.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .height(56.dp)
                                .clipToBounds()
                                .testTag("settings_companion_peek"),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            com.unideck.app.ui.components.AnimalCompanionView(
                                species = preferences.selectedCompanion,
                                interactive = false,
                                showBackdrop = false,
                                enableIdleMotion = false,
                                hapticsEnabled = false,
                                modifier = Modifier
                                    .size(64.dp)
                                    .graphicsLayer {
                                        val hiddenOffsetPx = 56.dp.toPx()
                                        val peekingOffsetPx = 10.dp.toPx()
                                        translationY = hiddenOffsetPx + (peekingOffsetPx - hiddenOffsetPx) * peekProgress
                                        alpha = peekProgress.coerceIn(0f, 1f)
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsGroupCard(
    title: String,
    items: List<SettingsHubItem>,
    footerContent: (@Composable () -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 10.dp, bottom = 6.dp)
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
                            .padding(horizontal = 18.dp, vertical = 14.dp),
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
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                SettingsStatusPill(
                                    text = item.statusText,
                                    highlighted = item.highlightStatus,
                                    onClick = item.onStatusPillClick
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
                footerContent?.invoke()
            }
        }
    }
}

@Composable
private fun SyllabusProgressModeSelector(
    selectedMode: SyllabusProgressMode,
    onSelectMode: (SyllabusProgressMode) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val options = listOf(
        Triple(
            SyllabusProgressMode.EQUAL_MODULE,
            "Equal per module",
            "Each module carries equal weight regardless of topic count"
        ),
        Triple(
            SyllabusProgressMode.TOPIC_COUNT,
            "By topic count",
            "Every topic counts equally across modules"
        )
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("settings_syllabus_progress_mode"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Syllabus progress weighting",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = cs.onSurface
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (mode, title, description) ->
                val isSelected = selectedMode == mode
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) cs.primaryContainer.copy(alpha = 0.72f) else cs.surfaceContainerHigh.copy(alpha = 0.55f),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectMode(mode) }
                        .testTag("syllabus_mode_${mode.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                ),
                                color = if (isSelected) cs.onPrimaryContainer else cs.onSurface
                            )
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) {
                                    cs.onPrimaryContainer.copy(alpha = 0.85f)
                                } else {
                                    cs.onSurfaceVariant
                                }
                            )
                        }
                        if (isSelected) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = cs.primary
                            ) {
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
private fun SettingsStatusPill(
    text: String,
    highlighted: Boolean,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        modifier = if (onClick != null) {
            Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
        } else {
            Modifier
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
