package com.unideck.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.prefs.ThemeMode
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.notifications.ReminderScheduler
import com.unideck.app.ui.components.AnimalCompanionView
import com.unideck.app.ui.components.UniDeckDatePickerDialog
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.TABULAR_NUMS
import com.unideck.app.ui.theme.UniDeckFontOptions
import com.unideck.app.ui.theme.UniDeckPalettes
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private const val ONBOARDING_STAGE_COUNT = 7
private val OnboardingDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy")

private data class CompanionProfile(
    val species: String,
    val name: String,
    val role: String,
    val tagline: String,
    val namePrompt: String,
    val stageSubtitle: String
)

private val CompanionRoster: List<CompanionProfile> = listOf(
    CompanionProfile(
        species = "fox",
        name = "Kit",
        role = "Swift Strategist",
        tagline = "Sharp on attendance buffers and quick daily check-ins.",
        namePrompt = "Hey there! I'm Kit. What should I call you?",
        stageSubtitle = "Always one step ahead of your 75% mark."
    ),
    CompanionProfile(
        species = "owl",
        name = "Ollie",
        role = "Night Scholar",
        tagline = "Calm, wise, and focused on grades and exam targets.",
        namePrompt = "Hoo's ready to own this semester? What's your name?",
        stageSubtitle = "Sharp focus for lectures, labs, and finals."
    ),
    CompanionProfile(
        species = "cat",
        name = "Mochi",
        role = "Chill Planner",
        tagline = "Keeps your timetable tidy without any stress.",
        namePrompt = "Nice to meet you—what's your name?",
        stageSubtitle = "Effortless routines, zero missed classes."
    ),
    CompanionProfile(
        species = "bear",
        name = "Barnaby",
        role = "Steady Anchor",
        tagline = "Dependable support from day one to final results.",
        namePrompt = "Glad you're here! What should I call you?",
        stageSubtitle = "Strong habits, steady progress every week."
    ),
    CompanionProfile(
        species = "penguin",
        name = "Pip",
        role = "Timetable Ace",
        tagline = "Upbeat reminders and crisp offline-first organization.",
        namePrompt = "Waddling into a fresh term! What's your name?",
        stageSubtitle = "Cool under pressure, always on schedule."
    )
)

private data class WalkthroughFeature(
    val id: String,
    val title: String,
    val summary: String,
    val companionTip: String,
    val icon: ImageVector
)

private val CoreWalkthroughFeatures: List<WalkthroughFeature> = listOf(
    WalkthroughFeature(
        id = "attendance",
        title = "Attendance & 75% Buffer",
        summary = "See exactly how many classes you can miss—or need to attend—in real time.",
        companionTip = "One tap marks Present, Absent, or Cancelled, and your buffer updates instantly.",
        icon = Icons.Rounded.TrendingUp
    ),
    WalkthroughFeature(
        id = "grades",
        title = "Scores & Grade Targets",
        summary = "Track internals, labs, and GPA goals across every subject.",
        companionTip = "Set your target grade early so every quiz and assignment counts.",
        icon = Icons.Rounded.Grade
    ),
    WalkthroughFeature(
        id = "timetable",
        title = "Smart Timetable",
        summary = "Your daily class schedule, room numbers, and reminders in one place.",
        companionTip = "I'll nudge you before class starts so you never walk in late.",
        icon = Icons.Rounded.Schedule
    ),
    WalkthroughFeature(
        id = "offline",
        title = "Offline-First .unideck Storage",
        summary = "100% local data with portable .unideck backups you fully own.",
        companionTip = "No cloud lock-in—your academic history stays private on your device.",
        icon = Icons.Rounded.Security
    )
)

private fun companionProfileFor(species: String): CompanionProfile {
    val normalized = species.trim().lowercase()
    return CompanionRoster.firstOrNull { it.species == normalized } ?: CompanionRoster.first()
}

@Composable
fun OnboardingScreen(
    preferences: UserPreferences,
    initialSemester: SemesterEntity?,
    isReplay: Boolean = false,
    detectedBackupUri: Uri? = null,
    onRestoreDetectedBackup: (Uri) -> Unit = {},
    onSelectCompanion: (String) -> Unit = {},
    onSaveName: (String) -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit = {},
    onSetAccentKey: (String) -> Unit = {},
    onSetFontFamily: (String) -> Unit = {},
    onSetReminderLeadMinutes: (Int) -> Unit = {},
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
    onFinish: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val context = LocalContext.current

    var currentStage by rememberSaveable { mutableIntStateOf(0) }

    // Stage 1 & 2 state
    var selectedSpecies by rememberSaveable {
        mutableStateOf(preferences.selectedCompanion.ifBlank { "fox" })
    }
    var draftName by rememberSaveable { mutableStateOf(preferences.userName) }

    // Stage 3 & 4 state
    var selectedThemeModeName by rememberSaveable {
        mutableStateOf(
            if (preferences.themeMode == ThemeMode.SYSTEM) ThemeMode.DARK.name
            else preferences.themeMode.name
        )
    }
    var selectedAccentKey by rememberSaveable { mutableStateOf(preferences.accentKey) }
    var selectedFontKey by rememberSaveable { mutableStateOf(preferences.fontFamily) }

    // Stage 5 state
    var selectedFeatureIndex by rememberSaveable { mutableIntStateOf(0) }

    // Stage 6 state
    var selectedLeadMinutes by rememberSaveable { mutableIntStateOf(preferences.reminderLeadMinutes) }
    var hasNotificationPermission by remember {
        mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
    }

    // Stage 7 state
    var semesterSeeded by rememberSaveable { mutableStateOf(initialSemester != null) }
    var draftSemesterName by rememberSaveable {
        mutableStateOf(initialSemester?.name?.ifBlank { "Sem 1" } ?: "Sem 1")
    }
    var draftStartEpochDay by rememberSaveable { mutableStateOf(initialSemester?.startDateEpochDay) }
    var draftEndEpochDay by rememberSaveable { mutableStateOf(initialSemester?.endDateEpochDay) }
    var draftMinAttendance by rememberSaveable {
        mutableIntStateOf(preferences.minAttendanceThreshold.coerceIn(60, 90))
    }
    var draftCourseName by rememberSaveable { mutableStateOf("") }
    var draftCourseCode by rememberSaveable { mutableStateOf("") }
    var draftInitialStatus by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(initialSemester?.id) {
        if (!semesterSeeded && initialSemester != null) {
            draftSemesterName = initialSemester.name.ifBlank { "Sem 1" }
            draftStartEpochDay = initialSemester.startDateEpochDay
            draftEndEpochDay = initialSemester.endDateEpochDay
            semesterSeeded = true
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || ReminderScheduler.hasNotificationPermission(context)
        if (granted && selectedLeadMinutes == 0) {
            selectedLeadMinutes = 15
            onSetReminderLeadMinutes(15)
        }
    }

    val backupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            onAutoBackupFolderSelected(uri)
        }
    }

    val activeProfile = remember(selectedSpecies) { companionProfileFor(selectedSpecies) }
    val progressFraction by animateFloatAsState(
        targetValue = (currentStage + 1) / ONBOARDING_STAGE_COUNT.toFloat(),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "onboarding_progress"
    )

    BackHandler(enabled = currentStage > 0 || isReplay) {
        if (currentStage > 0) {
            haptics.tick()
            currentStage -= 1
        } else if (isReplay) {
            onFinish()
        }
    }

    val canAdvance = when (currentStage) {
        1 -> draftName.trim().isNotEmpty()
        else -> true
    }

    val advanceStage: () -> Unit = {
        haptics.tick()
        when (currentStage) {
            0 -> {
                onSelectCompanion(selectedSpecies)
                currentStage = 1
            }
            1 -> {
                val cleaned = draftName.trim()
                if (cleaned.isNotEmpty()) {
                    onSaveName(cleaned)
                    currentStage = 2
                }
            }
            in 2..5 -> {
                currentStage += 1
            }
            6 -> {
                val cleanedSemName = draftSemesterName.trim().ifEmpty { "Sem 1" }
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
                    cleanedSemName,
                    draftStartEpochDay,
                    normalizedEnd,
                    draftMinAttendance.coerceIn(60, 90),
                    draftCourseName.trim(),
                    draftCourseCode.trim(),
                    draftInitialStatus
                )
                onFinish()
            }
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
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                // Top Bar: Back button (stages 2..7), Stage badge, and conditional .unideck restore
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (currentStage > 0) {
                            FilledTonalIconButton(
                                onClick = {
                                    haptics.tick()
                                    currentStage -= 1
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("onboarding_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.primaryContainer
                        ) {
                            Text(
                                text = "Step ${currentStage + 1} of $ONBOARDING_STAGE_COUNT",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = cs.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (detectedBackupUri != null) {
                        TextButton(
                            onClick = {
                                haptics.tick()
                                onRestoreDetectedBackup(detectedBackupUri)
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("onboarding_restore_button")
                        ) {
                            Text(
                                text = "Restore .unideck",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = cs.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .testTag("onboarding_progress_bar"),
                    color = cs.primary,
                    trackColor = cs.surfaceContainerHigh,
                    strokeCap = StrokeCap.Round
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Stage Content
                AnimatedContent(
                    targetState = currentStage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (slideInHorizontally(
                            animationSpec = tween(260),
                            initialOffsetX = { fullWidth -> if (forward) fullWidth / 4 else -fullWidth / 4 }
                        ) + fadeIn(animationSpec = tween(220))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(200),
                                targetOffsetX = { fullWidth -> if (forward) -fullWidth / 4 else fullWidth / 4 }
                            ) + fadeOut(animationSpec = tween(180)))
                    },
                    label = "onboarding_stage_transition"
                ) { stage ->
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (stage) {
                            0 -> StageOneCompanionSelect(
                                selectedSpecies = selectedSpecies,
                                activeProfile = activeProfile,
                                hapticsEnabled = preferences.hapticsEnabled,
                                onSelect = { species ->
                                    haptics.tick()
                                    selectedSpecies = species
                                    onSelectCompanion(species)
                                }
                            )
                            1 -> StageTwoPersonalName(
                                activeProfile = activeProfile,
                                draftName = draftName,
                                hapticsEnabled = preferences.hapticsEnabled,
                                onNameChange = { draftName = it },
                                onSubmit = {
                                    if (draftName.trim().isNotEmpty()) {
                                        advanceStage()
                                    }
                                }
                            )
                            2 -> StageThreeThemeAndAccent(
                                activeProfile = activeProfile,
                                userName = draftName.trim(),
                                selectedThemeMode = ThemeMode.entries.firstOrNull {
                                    it.name == selectedThemeModeName
                                } ?: ThemeMode.DARK,
                                selectedAccentKey = selectedAccentKey,
                                hapticsEnabled = preferences.hapticsEnabled,
                                onSelectThemeMode = { mode ->
                                    haptics.tick()
                                    selectedThemeModeName = mode.name
                                    onSetThemeMode(mode)
                                },
                                onSelectAccentKey = { key ->
                                    haptics.tick()
                                    selectedAccentKey = key
                                    onSetAccentKey(key)
                                }
                            )
                            3 -> StageFourFontSelection(
                                activeProfile = activeProfile,
                                selectedFontKey = selectedFontKey,
                                hapticsEnabled = preferences.hapticsEnabled,
                                onSelectFont = { key ->
                                    haptics.tick()
                                    selectedFontKey = key
                                    onSetFontFamily(key)
                                }
                            )
                            4 -> StageFiveWalkthrough(
                                activeProfile = activeProfile,
                                userName = draftName.trim(),
                                selectedIndex = selectedFeatureIndex,
                                hapticsEnabled = preferences.hapticsEnabled,
                                onSelectFeature = { index ->
                                    haptics.tick()
                                    selectedFeatureIndex = index
                                }
                            )
                            5 -> StageSixBackupAndNotifications(
                                activeProfile = activeProfile,
                                folderName = preferences.autoBackupFolderName,
                                autoBackupEnabled = preferences.autoBackupEnabled,
                                hasNotificationPermission = hasNotificationPermission,
                                selectedLeadMinutes = selectedLeadMinutes,
                                hapticsEnabled = preferences.hapticsEnabled,
                                onPickBackupFolder = {
                                    haptics.tick()
                                    backupFolderLauncher.launch(null)
                                },
                                onRequestNotificationPermission = {
                                    haptics.tick()
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onSelectLeadMinutes = { minutes ->
                                    haptics.tick()
                                    selectedLeadMinutes = minutes
                                    onSetReminderLeadMinutes(minutes)
                                    if (minutes > 0 &&
                                        !hasNotificationPermission &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            )
                            6 -> StageSevenSemesterAndClass(
                                activeProfile = activeProfile,
                                semesterName = draftSemesterName,
                                startEpochDay = draftStartEpochDay,
                                endEpochDay = draftEndEpochDay,
                                minAttendancePercent = draftMinAttendance,
                                courseName = draftCourseName,
                                courseCode = draftCourseCode,
                                initialStatus = draftInitialStatus,
                                hapticsEnabled = preferences.hapticsEnabled,
                                onSemesterNameChange = { draftSemesterName = it },
                                onStartEpochDayChange = { draftStartEpochDay = it },
                                onEndEpochDayChange = { draftEndEpochDay = it },
                                onMinAttendanceChange = { draftMinAttendance = it.coerceIn(60, 90) },
                                onCourseNameChange = { draftCourseName = it },
                                onCourseCodeChange = { draftCourseCode = it },
                                onInitialStatusChange = { status ->
                                    haptics.tick()
                                    draftInitialStatus = if (draftInitialStatus == status) null else status
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Primary CTA (No Skip buttons anywhere)
                Button(
                    onClick = advanceStage,
                    enabled = canAdvance,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag(
                            if (currentStage == ONBOARDING_STAGE_COUNT - 1) {
                                "onboarding_finish_button"
                            } else {
                                "onboarding_next_button"
                            }
                        )
                ) {
                    if (currentStage == ONBOARDING_STAGE_COUNT - 1) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Finish Setup",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    } else {
                        Text(
                            text = "Continue",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StageOneCompanionSelect(
    selectedSpecies: String,
    activeProfile: CompanionProfile,
    hapticsEnabled: Boolean,
    onSelect: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Choose your study companion",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = cs.onSurface
        )
        Text(
            text = "Pick a partner to guide your attendance, grades, and daily classes.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant
        )
    }

    // Featured Game-Style Character Stage
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.5.dp, cs.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = cs.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.size(144.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimalCompanionView(
                        species = selectedSpecies,
                        modifier = Modifier.size(124.dp),
                        interactive = true,
                        hapticsEnabled = hapticsEnabled
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = cs.secondaryContainer
            ) {
                Text(
                    text = activeProfile.role,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Text(
                text = activeProfile.name,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = cs.onSurface
            )

            Text(
                text = activeProfile.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Tap ${activeProfile.name} to say hi",
                style = MaterialTheme.typography.labelSmall,
                color = cs.primary
            )
        }
    }

    // 5-Tile Character Roster
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompanionRoster.forEach { companion ->
            val isSelected = companion.species == activeProfile.species
            val tileContainer by animateColorAsState(
                targetValue = if (isSelected) cs.primaryContainer else cs.surfaceContainer,
                animationSpec = tween(180),
                label = "roster_tile_bg"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.5f),
                animationSpec = tween(180),
                label = "roster_tile_border"
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = tileContainer,
                border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelect(companion.species) }
                    .testTag("companion_tile_${companion.species}")
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnimalCompanionView(
                        species = companion.species,
                        modifier = Modifier.size(48.dp),
                        interactive = false,
                        hapticsEnabled = hapticsEnabled
                    )
                    Text(
                        text = companion.name,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StageTwoPersonalName(
    activeProfile: CompanionProfile,
    draftName: String,
    hapticsEnabled: Boolean,
    onNameChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val keyboardController = LocalSoftwareKeyboardController.current

    CompanionSpeechHeader(
        species = activeProfile.species,
        speakerName = activeProfile.name,
        message = activeProfile.namePrompt,
        hapticsEnabled = hapticsEnabled
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Your Name",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface
            )

            OutlinedTextField(
                value = draftName,
                onValueChange = onNameChange,
                singleLine = true,
                label = { Text("First name or nickname") },
                placeholder = { Text("e.g., Alex") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null
                    )
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        keyboardController?.hide()
                        onSubmit()
                    }
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_name_input")
            )

            Text(
                text = if (draftName.trim().isEmpty()) {
                    "Enter your name to continue."
                } else {
                    "Nice! ${activeProfile.name} will greet you as ${draftName.trim()}."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (draftName.trim().isEmpty()) cs.onSurfaceVariant else cs.primary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageThreeThemeAndAccent(
    activeProfile: CompanionProfile,
    userName: String,
    selectedThemeMode: ThemeMode,
    selectedAccentKey: String,
    hapticsEnabled: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectAccentKey: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val greetingPrefix = if (userName.isNotEmpty()) "$userName, let's" else "Let's"

    CompanionSpeechHeader(
        species = activeProfile.species,
        speakerName = activeProfile.name,
        message = "$greetingPrefix pick your vibe! Choose a surface mode and accent color.",
        hapticsEnabled = hapticsEnabled
    )

    // Dark / Light Mode Cards
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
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
                    text = "Appearance Mode",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemeModeCard(
                    title = "Dark mode",
                    badge = "Recommended",
                    subtitle = "Crisp contrast, easy on eyes",
                    icon = Icons.Rounded.DarkMode,
                    selected = selectedThemeMode == ThemeMode.DARK,
                    onClick = { onSelectThemeMode(ThemeMode.DARK) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_mode_dark")
                )
                ThemeModeCard(
                    title = "Light mode",
                    badge = null,
                    subtitle = "Clean daylight surfaces",
                    icon = Icons.Rounded.LightMode,
                    selected = selectedThemeMode == ThemeMode.LIGHT,
                    onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_mode_light")
                )
            }
        }
    }

    // Accent Swatches
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Accent Color",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UniDeckPalettes.forEach { palette ->
                    val isSelected = palette.key == selectedAccentKey
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) cs.primaryContainer else cs.surfaceContainerHigh,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectAccentKey(palette.key) }
                            .testTag("accent_swatch_${palette.key}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(palette.swatchColor),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = cs.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = palette.name,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) cs.onPrimaryContainer else cs.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeModeCard(
    title: String,
    badge: String?,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) cs.onPrimaryContainer else cs.onSurface
                )
                if (badge != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = cs.tertiaryContainer
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) cs.onPrimaryContainer.copy(alpha = 0.85f) else cs.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StageFourFontSelection(
    activeProfile: CompanionProfile,
    selectedFontKey: String,
    hapticsEnabled: Boolean,
    onSelectFont: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme

    CompanionSpeechHeader(
        species = activeProfile.species,
        speakerName = activeProfile.name,
        message = "Pick a typeface that feels great to read every day.",
        hapticsEnabled = hapticsEnabled
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        UniDeckFontOptions.forEach { option ->
            val isSelected = option.key == selectedFontKey
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isSelected) cs.primaryContainer else cs.surfaceContainer,
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectFont(option.key) }
                    .testTag("font_option_${option.key}")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TextFields,
                                contentDescription = null,
                                tint = if (isSelected) cs.onPrimaryContainer else cs.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = option.family,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isSelected) cs.onPrimaryContainer else cs.onSurface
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

                    Text(
                        text = "75% attendance, +3 buffer — UniDeck keeps every class on track.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = option.family
                        ),
                        color = if (isSelected) {
                            cs.onPrimaryContainer.copy(alpha = 0.9f)
                        } else {
                            cs.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StageFiveWalkthrough(
    activeProfile: CompanionProfile,
    userName: String,
    selectedIndex: Int,
    hapticsEnabled: Boolean,
    onSelectFeature: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val safeIndex = selectedIndex.coerceIn(0, CoreWalkthroughFeatures.lastIndex)
    val activeFeature = CoreWalkthroughFeatures[safeIndex]
    val namePrefix = if (userName.isNotEmpty()) "$userName, " else ""

    CompanionSpeechHeader(
        species = activeProfile.species,
        speakerName = activeProfile.name,
        message = "${namePrefix}${activeFeature.companionTip}",
        hapticsEnabled = hapticsEnabled
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CoreWalkthroughFeatures.forEachIndexed { index, feature ->
            val isSelected = index == safeIndex
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isSelected) cs.primaryContainer else cs.surfaceContainer,
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectFeature(index) }
                    .testTag("walkthrough_card_${feature.id}")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) cs.primary else cs.surfaceContainerHigh,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = feature.icon,
                                contentDescription = null,
                                tint = if (isSelected) cs.onPrimary else cs.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = feature.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) cs.onPrimaryContainer else cs.onSurface
                        )
                        Text(
                            text = feature.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSelected) {
                                cs.onPrimaryContainer.copy(alpha = 0.9f)
                            } else {
                                cs.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageSixBackupAndNotifications(
    activeProfile: CompanionProfile,
    folderName: String?,
    autoBackupEnabled: Boolean,
    hasNotificationPermission: Boolean,
    selectedLeadMinutes: Int,
    hapticsEnabled: Boolean,
    onPickBackupFolder: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSelectLeadMinutes: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme

    CompanionSpeechHeader(
        species = activeProfile.species,
        speakerName = activeProfile.name,
        message = "Let's safeguard your data and set up timely class reminders.",
        hapticsEnabled = hapticsEnabled
    )

    // Auto-Backup Card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Backup,
                            contentDescription = null,
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Local Auto-Backup",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Text(
                        text = "Automatically save .unideck snapshots to a folder you choose.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            if (autoBackupEnabled && !folderName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Folder: $folderName",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            FilledTonalButton(
                onClick = onPickBackupFolder,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_backup_folder_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (autoBackupEnabled && !folderName.isNullOrBlank()) {
                        "Change Backup Folder"
                    } else {
                        "Choose Backup Folder"
                    }
                )
            }
        }
    }

    // Class Notifications & Lead Minutes Card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.tertiaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = cs.onTertiaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Class Reminders",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Text(
                        text = "Get a heads-up before your next lecture or lab starts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                OutlinedButton(
                    onClick = onRequestNotificationPermission,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_notification_permission_button")
                ) {
                    Text("Allow Notifications")
                }
            }

            val leadOptions = listOf(
                10 to "10 min before",
                15 to "15 min before",
                30 to "30 min before",
                0 to "Off"
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                leadOptions.forEach { (minutes, label) ->
                    val selected = selectedLeadMinutes == minutes
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectLeadMinutes(minutes) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cs.primaryContainer,
                            selectedLabelColor = cs.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("reminder_lead_$minutes")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageSevenSemesterAndClass(
    activeProfile: CompanionProfile,
    semesterName: String,
    startEpochDay: Long?,
    endEpochDay: Long?,
    minAttendancePercent: Int,
    courseName: String,
    courseCode: String,
    initialStatus: String?,
    hapticsEnabled: Boolean,
    onSemesterNameChange: (String) -> Unit,
    onStartEpochDayChange: (Long?) -> Unit,
    onEndEpochDayChange: (Long?) -> Unit,
    onMinAttendanceChange: (Int) -> Unit,
    onCourseNameChange: (String) -> Unit,
    onCourseCodeChange: (String) -> Unit,
    onInitialStatusChange: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    if (showStartPicker) {
        UniDeckDatePickerDialog(
            initialEpochDay = startEpochDay,
            onDismiss = { showStartPicker = false },
            onDateSelected = { picked ->
                onStartEpochDayChange(picked)
                if (endEpochDay != null && endEpochDay < picked) {
                    onEndEpochDayChange(picked)
                }
            }
        )
    }

    if (showEndPicker) {
        UniDeckDatePickerDialog(
            initialEpochDay = endEpochDay ?: startEpochDay,
            onDismiss = { showEndPicker = false },
            onDateSelected = { picked ->
                val clamped = if (startEpochDay != null && picked < startEpochDay) startEpochDay else picked
                onEndEpochDayChange(clamped)
            }
        )
    }

    CompanionSpeechHeader(
        species = activeProfile.species,
        speakerName = activeProfile.name,
        message = "Last step! Set up your semester, attendance goal, and first class.",
        hapticsEnabled = hapticsEnabled
    )

    // Semester & Attendance Target Card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Semester & Target",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
            }

            OutlinedTextField(
                value = semesterName,
                onValueChange = onSemesterNameChange,
                singleLine = true,
                label = { Text("Semester name") },
                placeholder = { Text("Sem 1") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_semester_name")
            )

            // Attendance Target (default 75%, adjustable 60%–90%)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Minimum Attendance Target",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = cs.primaryContainer
                    ) {
                        Text(
                            text = "$minAttendancePercent%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { onMinAttendanceChange(minAttendancePercent - 5) },
                        enabled = minAttendancePercent > 60,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease target", modifier = Modifier.size(18.dp))
                    }

                    Slider(
                        value = minAttendancePercent.toFloat(),
                        onValueChange = { onMinAttendanceChange(it.roundToInt()) },
                        valueRange = 60f..90f,
                        steps = 5,
                        modifier = Modifier.weight(1f)
                    )

                    FilledTonalIconButton(
                        onClick = { onMinAttendanceChange(minAttendancePercent + 5) },
                        enabled = minAttendancePercent < 90,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase target", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Optional Start & End Dates
            Text(
                text = "Semester Dates (Optional)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OptionalDateField(
                    label = "Start (Optional)",
                    epochDay = startEpochDay,
                    onPick = { showStartPicker = true },
                    onClear = { onStartEpochDayChange(null) },
                    modifier = Modifier.weight(1f)
                )
                OptionalDateField(
                    label = "End (Optional)",
                    epochDay = endEpochDay,
                    onPick = { showEndPicker = true },
                    onClear = { onEndEpochDayChange(null) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // First Class & 1-Tap Initial Attendance Card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "First Class (Optional)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = courseName,
                    onValueChange = onCourseNameChange,
                    singleLine = true,
                    label = { Text("Class name") },
                    placeholder = { Text("e.g., Algorithms") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("onboarding_course_name")
                )
                OutlinedTextField(
                    value = courseCode,
                    onValueChange = onCourseCodeChange,
                    singleLine = true,
                    label = { Text("Code (Opt)") },
                    placeholder = { Text("CS201") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("onboarding_course_code")
                )
            }

            Text(
                text = "1-Tap Initial Attendance",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onSurfaceVariant
            )

            val statusChips = listOf(
                AttendanceStatus.PRESENT to "Pre",
                AttendanceStatus.ABSENT to "Abs",
                AttendanceStatus.CANCELLED to "Can"
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                statusChips.forEach { (statusValue, shortLabel) ->
                    val selected = initialStatus == statusValue
                    FilterChip(
                        selected = selected,
                        onClick = { onInitialStatusChange(statusValue) },
                        label = {
                            Text(
                                text = shortLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cs.primaryContainer,
                            selectedLabelColor = cs.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("initial_status_$shortLabel")
                    )
                }
            }
        }
    }

    // Live Summary Preview Card
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        val displaySem = semesterName.trim().ifEmpty { "Sem 1" }
        val displayCourse = courseName.trim()
        val displayCode = courseCode.trim()
        val statusLabel = when (initialStatus) {
            AttendanceStatus.PRESENT -> "Present"
            AttendanceStatus.ABSENT -> "Absent"
            AttendanceStatus.CANCELLED -> "Cancelled"
            else -> "Not marked yet"
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Live Setup Preview",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.primary
            )
            Text(
                text = "$displaySem • $minAttendancePercent% attendance target",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = TABULAR_NUMS
                ),
                color = cs.onSurface
            )
            if (startEpochDay != null || endEpochDay != null) {
                val startStr = startEpochDay?.let { LocalDate.ofEpochDay(it).format(OnboardingDateFormatter) } ?: "Open"
                val endStr = endEpochDay?.let { LocalDate.ofEpochDay(it).format(OnboardingDateFormatter) } ?: "Open"
                Text(
                    text = "Dates: $startStr – $endStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            if (displayCourse.isNotEmpty()) {
                val codePart = if (displayCode.isNotEmpty()) " ($displayCode)" else ""
                Text(
                    text = "First class: $displayCourse$codePart • Status: $statusLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurface
                )
            } else {
                Text(
                    text = "First class: You can add subjects now or right after setup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OptionalDateField(
    label: String,
    epochDay: Long?,
    onPick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val dateText = epochDay?.let {
        LocalDate.ofEpochDay(it).format(OnboardingDateFormatter)
    } ?: "Not set"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (epochDay != null) cs.onSurface else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (epochDay != null) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear date",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CompanionSpeechHeader(
    species: String,
    speakerName: String,
    message: String,
    hapticsEnabled: Boolean
) {
    val cs = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = cs.primaryContainer.copy(alpha = 0.6f),
            modifier = Modifier.size(80.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimalCompanionView(
                    species = species,
                    modifier = Modifier.size(68.dp),
                    interactive = true,
                    hapticsEnabled = hapticsEnabled
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = 6.dp,
                topEnd = 20.dp,
                bottomStart = 20.dp,
                bottomEnd = 20.dp
            ),
            color = cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.weight(1f)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = speakerName,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.primary
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurface
                )
            }
        }
    }
}
