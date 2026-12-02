package com.unideck.app.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.prefs.ThemeMode
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.notifications.ReminderScheduler
import com.unideck.app.ui.components.AnimalCompanionSpecies
import com.unideck.app.ui.components.AnimalCompanionView
import com.unideck.app.ui.components.AttendancePillOrder
import com.unideck.app.ui.components.CompanionMood
import com.unideck.app.ui.components.UniDeckDatePickerDialog
import com.unideck.app.ui.components.attendanceActiveColors
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import com.unideck.app.ui.theme.UniDeckFontOptions
import com.unideck.app.ui.theme.UniDeckPalettes
import com.unideck.app.ui.theme.resolveUniDeckFontOption
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val ONBOARDING_STAGE_COUNT = 7
private val OnboardingDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy")

@Composable
fun OnboardingScreen(
    preferences: UserPreferences,
    initialSemester: SemesterEntity?,
    isReplay: Boolean = false,
    detectedBackupUri: Uri? = null,
    onRestoreDetectedBackup: (Uri) -> Unit = {},
    onSaveUserName: (String) -> Unit = {},
    onSelectCompanion: (String) -> Unit = {},
    onSetCompanionEnabled: (Boolean) -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit = {},
    onSetAccentKey: (String) -> Unit = {},
    onSetDynamicMonet: (Boolean) -> Unit = {},
    onSetFontFamily: (String) -> Unit = {},
    onSetReminderLeadMinutes: (Int) -> Unit = {},
    onSetLiveClassNotificationEnabled: (Boolean) -> Unit = {},
    onAutoBackupFolderSelected: (Uri) -> Unit = {},
    onCompleteSetup: (
        semesterName: String,
        startEpochDay: Long?,
        endEpochDay: Long?,
        minAttendancePercent: Int,
        courseName: String,
        courseCode: String,
        initialStatus: String?
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onFinishReplay: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { ONBOARDING_STAGE_COUNT })

    var hasChosenCompanion by rememberSaveable(isReplay) { mutableStateOf(isReplay) }
    var selectedCompanionKey by rememberSaveable(preferences.selectedCompanion) {
        mutableStateOf(AnimalCompanionSpecies.fromKey(preferences.selectedCompanion).key)
    }
    var draftName by rememberSaveable { mutableStateOf(preferences.userName) }

    var draftSemesterName by rememberSaveable { mutableStateOf(initialSemester?.name ?: "Sem 1") }
    var draftStartEpochDay by rememberSaveable { mutableStateOf(initialSemester?.startDateEpochDay) }
    var draftEndEpochDay by rememberSaveable { mutableStateOf(initialSemester?.endDateEpochDay) }
    var draftMinAttendance by rememberSaveable { mutableIntStateOf(75) }
    var draftCourseName by rememberSaveable { mutableStateOf("") }
    var draftCourseCode by rememberSaveable { mutableStateOf("") }
    var draftInitialStatus by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = isReplay || pagerState.currentPage > 0) {
        if (pagerState.currentPage > 0) {
            haptics.tick()
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else if (isReplay) {
            haptics.tick()
            onFinishReplay()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                // Top Bar: Stage indicator + conditional top-right .unideck Restore action (no Skip button)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = cs.primaryContainer
                    ) {
                        Text(
                            text = "Stage ${pagerState.currentPage + 1} of $ONBOARDING_STAGE_COUNT",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    if (detectedBackupUri != null) {
                        Surface(
                            shape = CircleShape,
                            color = cs.secondaryContainer,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    haptics.tick()
                                    onRestoreDetectedBackup(detectedBackupUri)
                                }
                                .testTag("onboarding_restore_detected_backup")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = "Restore .unideck backup",
                                    tint = cs.onSecondaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Restore .unideck",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onSecondaryContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = pagerState.currentPage > 0 || hasChosenCompanion,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (page) {
                            0 -> StageCompanionSelect(
                                selectedKey = selectedCompanionKey,
                                hasSelected = hasChosenCompanion,
                                onSelect = { speciesKey ->
                                    selectedCompanionKey = speciesKey
                                    hasChosenCompanion = true
                                    onSetCompanionEnabled(true)
                                    onSelectCompanion(speciesKey)
                                }
                            )

                            1 -> StageCharacterName(
                                speciesKey = selectedCompanionKey,
                                name = draftName,
                                onNameChange = { draftName = it }
                            )

                            2 -> StageThemeAndAccent(
                                preferences = preferences,
                                onSetThemeMode = onSetThemeMode,
                                onSetAccentKey = onSetAccentKey,
                                onSetDynamicMonet = onSetDynamicMonet
                            )

                            3 -> StageFontSelection(
                                preferences = preferences,
                                onSetFontFamily = onSetFontFamily
                            )

                            4 -> StageCompanionWalkthrough(
                                speciesKey = selectedCompanionKey,
                                userName = draftName.trim(),
                                hapticsEnabled = preferences.hapticsEnabled
                            )

                            5 -> StageBackupAndNotifications(
                                preferences = preferences,
                                onAutoBackupFolderSelected = onAutoBackupFolderSelected,
                                onSetReminderLeadMinutes = onSetReminderLeadMinutes,
                                onSetLiveClassNotificationEnabled = onSetLiveClassNotificationEnabled
                            )

                            else -> StageInteractiveSemesterSetup(
                                speciesKey = selectedCompanionKey,
                                semesterName = draftSemesterName,
                                onSemesterNameChange = { draftSemesterName = it },
                                startEpochDay = draftStartEpochDay,
                                onStartEpochDayChange = { draftStartEpochDay = it },
                                endEpochDay = draftEndEpochDay,
                                onEndEpochDayChange = { draftEndEpochDay = it },
                                minAttendance = draftMinAttendance,
                                onMinAttendanceChange = { draftMinAttendance = it },
                                courseName = draftCourseName,
                                onCourseNameChange = { draftCourseName = it },
                                courseCode = draftCourseCode,
                                onCourseCodeChange = { draftCourseCode = it },
                                initialStatus = draftInitialStatus,
                                onInitialStatusChange = { draftInitialStatus = it }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Bottom Navigation: Back, Animated Dots, Next / Finish Setup (zero Skip button)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pagerState.currentPage > 0) {
                        OutlinedButton(
                            onClick = {
                                haptics.tick()
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Previous stage",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Back", fontWeight = FontWeight.SemiBold)
                        }
                    } else if (isReplay) {
                        OutlinedButton(
                            onClick = {
                                haptics.tick()
                                onFinishReplay()
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("onboarding_close_replay_button")
                        ) {
                            Text("Close", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(84.dp))
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(ONBOARDING_STAGE_COUNT) { idx ->
                            val isSelected = idx == pagerState.currentPage
                            val width by animateDpAsState(
                                targetValue = if (isSelected) 20.dp else 7.dp,
                                animationSpec = tween(durationMillis = 160),
                                label = "stageDotWidth_$idx"
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (isSelected) cs.primary else cs.outlineVariant,
                                animationSpec = tween(durationMillis = 160),
                                label = "stageDotColor_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .height(7.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }

                    val isLastStage = pagerState.currentPage == ONBOARDING_STAGE_COUNT - 1
                    val canAdvance = pagerState.currentPage != 0 || hasChosenCompanion
                    Button(
                        enabled = canAdvance,
                        onClick = {
                            if (pagerState.currentPage == 1) {
                                onSaveUserName(draftName.trim())
                            }
                            if (isLastStage) {
                                haptics.confirm()
                                onSaveUserName(draftName.trim())
                                val normalizedEnd = if (
                                    draftStartEpochDay != null &&
                                    draftEndEpochDay != null &&
                                    draftEndEpochDay!! < draftStartEpochDay!!
                                ) {
                                    draftStartEpochDay
                                } else {
                                    draftEndEpochDay
                                }
                                onCompleteSetup(
                                    draftSemesterName.trim().ifBlank { "Sem 1" },
                                    draftStartEpochDay,
                                    normalizedEnd,
                                    draftMinAttendance,
                                    draftCourseName.trim(),
                                    draftCourseCode.trim(),
                                    draftInitialStatus
                                )
                            } else {
                                haptics.tick()
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag(
                            if (isLastStage) "onboarding_get_started_button" else "onboarding_next_button"
                        )
                    ) {
                        Text(
                            text = if (isLastStage) "Finish Setup" else "Next",
                            fontWeight = FontWeight.Bold
                        )
                        if (!isLastStage) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Next stage",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StageHeader(
    title: String,
    subtitle: String
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = cs.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant
        )
    }
}

@Composable
private fun StageCompanionSelect(
    selectedKey: String,
    hasSelected: Boolean,
    onSelect: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val companions = AnimalCompanionSpecies.entries

    StageHeader(
        title = "Choose Your Study Buddy",
        subtitle = "Pick a companion to guide your setup and cheer you on during breaks."
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        companions.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { companion ->
                    val isSelected = hasSelected && selectedKey == companion.key
                    val cardBg = if (isSelected) cs.primaryContainer else cs.surfaceContainer
                    val borderColor = if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.5f)
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cardBg,
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable {
                                haptics.confirm()
                                onSelect(companion.key)
                            }
                            .testTag("onboarding_character_${companion.key}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .aspectRatio(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                AnimalCompanionView(
                                    species = companion.key,
                                    modifier = Modifier.fillMaxSize(),
                                    interactive = false,
                                    showBackdrop = true
                                )
                            }
                            Text(
                                text = companion.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) cs.primary else cs.surfaceContainerHigh
                            ) {
                                Text(
                                    text = companion.propLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isSelected) cs.onPrimary else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (!hasSelected) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cs.secondaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Tap any character card above to lock in your buddy and continue.",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = cs.onSecondaryContainer,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun StageCharacterName(
    speciesKey: String,
    name: String,
    onNameChange: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val species = remember(speciesKey) { AnimalCompanionSpecies.fromKey(speciesKey) }
    val greetingPrompt = remember(species, name) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) {
            when (species) {
                AnimalCompanionSpecies.RABBIT -> "Hop-hop, $trimmed! Ready to keep your semester hopping smoothly!"
                AnimalCompanionSpecies.BEE -> "Bzzz, $trimmed! Sweet name—let's make this term golden!"
                AnimalCompanionSpecies.PENGUIN -> "Nice to meet you, $trimmed! We'll glide right through classes!"
                AnimalCompanionSpecies.CAT -> "Mrrrow, $trimmed! Cozy vibes ahead—let's get started!"
            }
        } else {
            when (species) {
                AnimalCompanionSpecies.RABBIT -> "Hop-hop! Nice to meet you—what should I call you?"
                AnimalCompanionSpecies.BEE -> "Bzzz! I'm buzzing to meet you—what's your name?"
                AnimalCompanionSpecies.PENGUIN -> "Waddle-hey! What should I call you, friend?"
                AnimalCompanionSpecies.CAT -> "Mrrrow~ Nice to meet you—what's your name?"
            }
        }
    }

    StageHeader(
        title = "Introduce Yourself",
        subtitle = "${species.label} wants to know who they're cheering for."
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimalCompanionView(
                species = species.key,
                modifier = Modifier.size(124.dp),
                interactive = true,
                showBackdrop = true
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = greetingPrompt,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 32) onNameChange(it) },
                label = { Text("Your name") },
                placeholder = { Text("e.g., Rahul") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_name_input")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageThemeAndAccent(
    preferences: UserPreferences,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentKey: (String) -> Unit,
    onSetDynamicMonet: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val isDark = preferences.themeMode != ThemeMode.LIGHT

    StageHeader(
        title = "Pick Your Style",
        subtitle = "Choose Dark or Light mode and your Material You accent palette."
    )

    // Dark / Light Mode Card (Dark explicitly recommended)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Appearance Mode",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
            }
            Text(
                text = "Dark mode is recommended for crisp contrast and battery efficiency.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    Triple(ThemeMode.DARK, "Dark", true),
                    Triple(ThemeMode.LIGHT, "Light", false)
                ).forEach { (mode, label, recommended) ->
                    val selected = if (mode == ThemeMode.DARK) isDark else !isDark
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                haptics.tick()
                                onSetThemeMode(mode)
                            }
                            .testTag("onboarding_theme_${label.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) cs.onPrimaryContainer else cs.onSurface
                            )
                            if (recommended) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) cs.primary else cs.secondaryContainer
                                ) {
                                    Text(
                                        text = "Recommended",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) cs.onPrimary else cs.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = "Daylight",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Prebuilt Accent Swatches Card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Accent Swatch",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dynamic Wallpaper Colors",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSurface
                            )
                            Text(
                                text = "Match your Android Material You theme",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.dynamicMonetEnabled,
                            onCheckedChange = {
                                haptics.tick()
                                onSetDynamicMonet(it)
                            }
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UniDeckPalettes.forEach { palette ->
                    val isSelected = !preferences.dynamicMonetEnabled && preferences.accentKey == palette.key
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.swatchColor)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) cs.onSurface else cs.outlineVariant.copy(alpha = 0.6f),
                                shape = CircleShape
                            )
                            .clickable {
                                haptics.confirm()
                                onSetAccentKey(palette.key)
                            }
                            .testTag("onboarding_swatch_${palette.key}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = palette.name,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StageFontSelection(
    preferences: UserPreferences,
    onSetFontFamily: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val activeOption = remember(preferences.fontFamily) {
        resolveUniDeckFontOption(preferences.fontFamily)
    }

    StageHeader(
        title = "Choose Your Font",
        subtitle = "Pick a typography style with instant live preview."
    )

    // Live Font Preview Card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "LIVE PREVIEW • ${activeOption.label.uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = activeOption.family
                ),
                color = cs.onPrimaryContainer.copy(alpha = 0.8f)
            )
            Text(
                text = "CS 204 • Data Structures",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = activeOption.family
                ),
                color = cs.onPrimaryContainer
            )
            Text(
                text = "84.5% Attendance • 3 safe skips ahead",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = activeOption.family
                ),
                color = cs.onPrimaryContainer
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UniDeckFontOptions.forEach { option ->
                val isSelected = option.key == activeOption.key
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) cs.secondaryContainer else cs.surfaceContainerHigh,
                    border = if (isSelected) BorderStroke(1.5.dp, cs.primary) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            haptics.tick()
                            onSetFontFamily(option.key)
                        }
                        .testTag("onboarding_font_${option.key}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FontDownload,
                                contentDescription = null,
                                tint = if (isSelected) cs.onSecondaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontFamily = option.family
                                ),
                                color = if (isSelected) cs.onSecondaryContainer else cs.onSurface
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = cs.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class WalkthroughFeature(
    val key: String,
    val title: String,
    val icon: ImageVector,
    val description: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageCompanionWalkthrough(
    speciesKey: String,
    userName: String,
    hapticsEnabled: Boolean
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val species = remember(speciesKey) { AnimalCompanionSpecies.fromKey(speciesKey) }
    val namePrefix = if (userName.isNotBlank()) "$userName, " else ""

    val features = remember(namePrefix, species) {
        listOf(
            WalkthroughFeature(
                key = "attendance",
                title = "Attendance",
                icon = Icons.Rounded.DoneAll,
                description = "${namePrefix}tap Can, Abs, or Pre on any class card to log attendance in a split second!"
            ),
            WalkthroughFeature(
                key = "targets",
                title = "Buffer & Targets",
                icon = Icons.Rounded.TrendingUp,
                description = "See how many classes you can safely skip—or need to attend—to stay above your target."
            ),
            WalkthroughFeature(
                key = "scores",
                title = "Scores & SGPA",
                icon = Icons.Rounded.School,
                description = "Track quizzes, mid-sems, assignments, and what-if SGPA across every semester."
            ),
            WalkthroughFeature(
                key = "timetable",
                title = "Timetable",
                icon = Icons.Rounded.Schedule,
                description = "Your weekly classes, class notes, campus holidays, and exam days stay neatly organized."
            ),
            WalkthroughFeature(
                key = "offline",
                title = "Offline-First",
                icon = Icons.Rounded.Security,
                description = "Zero cloud accounts or tracking—your entire academic deck lives safely on your device."
            )
        )
    }

    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    val currentFeature = features[selectedIndex.coerceIn(0, features.lastIndex)]
    var buddyMood by remember { mutableStateOf(CompanionMood.IDLE) }

    StageHeader(
        title = "Your UniDeck Tour",
        subtitle = "${species.label} walks you through what's inside."
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimalCompanionView(
                species = species.key,
                modifier = Modifier.size(124.dp),
                interactive = true,
                showBackdrop = true,
                hapticsEnabled = hapticsEnabled,
                onTap = {
                    selectedIndex = (selectedIndex + 1) % features.size
                },
                onMoodChange = { buddyMood = it }
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (buddyMood == CompanionMood.ANGRY) cs.errorContainer else cs.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = currentFeature,
                    transitionSpec = { fadeIn(tween(130)) togetherWith fadeOut(tween(90)) },
                    label = "walkthrough_feature_card"
                ) { feature ->
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = feature.icon,
                                contentDescription = null,
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = feature.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer
                            )
                        }
                        Text(
                            text = feature.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onPrimaryContainer
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                features.forEachIndexed { idx, feature ->
                    val isSelected = idx == selectedIndex
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) cs.primary else cs.surfaceContainerHigh,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                haptics.tick()
                                selectedIndex = idx
                            }
                    ) {
                        Text(
                            text = feature.title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) cs.onPrimary else cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageBackupAndNotifications(
    preferences: UserPreferences,
    onAutoBackupFolderSelected: (Uri) -> Unit,
    onSetReminderLeadMinutes: (Int) -> Unit,
    onSetLiveClassNotificationEnabled: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val context = LocalContext.current

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onAutoBackupFolderSelected(uri)
        }
    }

    var pendingLeadMinutes by remember { mutableIntStateOf(preferences.reminderLeadMinutes) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetReminderLeadMinutes(pendingLeadMinutes)
        }
    }

    StageHeader(
        title = "Backups & Reminders",
        subtitle = "Keep automatic local .unideck snapshots and timely class alerts."
    )

    // Auto-Backup Card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = cs.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Local .unideck Auto-Backup",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Text(
                        text = if (preferences.autoBackupEnabled && !preferences.autoBackupFolderName.isNullOrBlank()) {
                            "Saving to ${preferences.autoBackupFolderName}"
                        } else {
                            "Choose a local folder for rolling .unideck backups"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
            FilledTonalButton(
                onClick = {
                    haptics.tick()
                    folderPickerLauncher.launch(null)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (preferences.autoBackupEnabled) "Change Backup Folder" else "Choose Backup Folder",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    // Class Notifications & Reminders Card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = cs.primary
                    )
                    Column {
                        Text(
                            text = "Live Class Notification",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        Text(
                            text = "Show ongoing class status during lectures",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = preferences.liveClassNotificationEnabled,
                    onCheckedChange = {
                        haptics.tick()
                        onSetLiveClassNotificationEnabled(it)
                    }
                )
            }

            Text(
                text = "Class Reminder Lead Time",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onSurface
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0 to "Off", 5 to "5m", 10 to "10m", 15 to "15m", 30 to "30m").forEach { (mins, label) ->
                    val selected = preferences.reminderLeadMinutes == mins
                    Surface(
                        shape = CircleShape,
                        color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                        border = if (selected) BorderStroke(1.5.dp, cs.primary) else null,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                haptics.tick()
                                if (mins > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ReminderScheduler.hasNotificationPermission(context)
                                ) {
                                    pendingLeadMinutes = mins
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSetReminderLeadMinutes(mins)
                                }
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StageInteractiveSemesterSetup(
    speciesKey: String,
    semesterName: String,
    onSemesterNameChange: (String) -> Unit,
    startEpochDay: Long?,
    onStartEpochDayChange: (Long?) -> Unit,
    endEpochDay: Long?,
    onEndEpochDayChange: (Long?) -> Unit,
    minAttendance: Int,
    onMinAttendanceChange: (Int) -> Unit,
    courseName: String,
    onCourseNameChange: (String) -> Unit,
    courseCode: String,
    onCourseCodeChange: (String) -> Unit,
    initialStatus: String?,
    onInitialStatusChange: (String?) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()
    val species = remember(speciesKey) { AnimalCompanionSpecies.fromKey(speciesKey) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    if (showStartPicker) {
        UniDeckDatePickerDialog(
            initialEpochDay = startEpochDay ?: LocalDate.now().toEpochDay(),
            onDismiss = { showStartPicker = false },
            onDateSelected = { picked ->
                onStartEpochDayChange(picked)
                showStartPicker = false
            }
        )
    }
    if (showEndPicker) {
        UniDeckDatePickerDialog(
            initialEpochDay = endEpochDay ?: startEpochDay ?: LocalDate.now().plusMonths(4).toEpochDay(),
            onDismiss = { showEndPicker = false },
            onDateSelected = { picked ->
                onEndEpochDayChange(picked)
                showEndPicker = false
            }
        )
    }

    StageHeader(
        title = "First Semester & Class",
        subtitle = "${species.label} is ready—set your target (75% default) and log your first class."
    )

    // Semester & Optional Dates + 75% Default Target Card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = semesterName,
                onValueChange = { if (it.length <= 28) onSemesterNameChange(it) },
                label = { Text("Semester Name") },
                placeholder = { Text("Sem 1") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_semester_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Attendance Target",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Text(
                        text = "Default 75%",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (minAttendance > 50) {
                                haptics.tick()
                                onMinAttendanceChange((minAttendance - 5).coerceAtLeast(50))
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease target")
                    }
                    Surface(
                        shape = CircleShape,
                        color = cs.primaryContainer
                    ) {
                        Text(
                            text = "$minAttendance%",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (minAttendance < 95) {
                                haptics.tick()
                                onMinAttendanceChange((minAttendance + 5).coerceAtMost(95))
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase target")
                    }
                }
            }

            Text(
                text = "Semester Dates (Optional)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.tick()
                        showStartPicker = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = startEpochDay?.let { LocalDate.ofEpochDay(it).format(OnboardingDateFormatter) } ?: "Start (Optional)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                OutlinedButton(
                    onClick = {
                        haptics.tick()
                        showEndPicker = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = endEpochDay?.let { LocalDate.ofEpochDay(it).format(OnboardingDateFormatter) } ?: "End (Optional)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            if (startEpochDay != null || endEpochDay != null) {
                TextButton(
                    onClick = {
                        haptics.tick()
                        onStartEpochDayChange(null)
                        onEndEpochDayChange(null)
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear dates")
                }
            }
        }
    }

    // Add First Class & Initial Can / Abs / Pre Attendance Card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Add First Class (Optional)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
            }

            OutlinedTextField(
                value = courseName,
                onValueChange = { if (it.length <= 48) onCourseNameChange(it) },
                label = { Text("Course Name") },
                placeholder = { Text("e.g., Data Structures") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_course_name_input")
            )

            OutlinedTextField(
                value = courseCode,
                onValueChange = { if (it.length <= 16) onCourseCodeChange(it) },
                label = { Text("Course Code (Optional)") },
                placeholder = { Text("e.g., CS 204") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_course_code_input")
            )

            if (courseName.isNotBlank()) {
                Text(
                    text = "Log Today's First Attendance",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AttendancePillOrder.forEach { (statusKey, label) ->
                        val isSelected = initialStatus == statusKey
                        val (activeBg, activeFg) = ext.attendanceActiveColors(statusKey)
                        Surface(
                            shape = RoundedCornerShape(if (isSelected) 18.dp else 14.dp),
                            color = if (isSelected) activeBg else cs.surfaceContainerHigh,
                            border = if (!isSelected) BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(if (isSelected) 18.dp else 14.dp))
                                .clickable {
                                    haptics.forAttendanceStatus(statusKey)
                                    onInitialStatusChange(if (isSelected) null else statusKey)
                                }
                                .testTag("onboarding_first_status_${label.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                    ),
                                    color = if (isSelected) activeFg else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
