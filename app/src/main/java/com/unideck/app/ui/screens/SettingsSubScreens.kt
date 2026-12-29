package com.unideck.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.ExamType
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.examsForEpochDay
import com.unideck.app.data.local.formatDateRange
import com.unideck.app.data.local.resolveLiveSemester
import com.unideck.app.data.prefs.AssessmentComponent
import com.unideck.app.data.prefs.GradeCutoffs
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.SemesterRecapCalculator
import com.unideck.app.domain.SyllabusProgressMode
import com.unideck.app.notifications.BirthdayNotificationScheduler
import com.unideck.app.notifications.ReminderScheduler
import com.unideck.app.ui.UniDeckViewModel
import com.unideck.app.ui.components.ExamDateBottomSheet
import com.unideck.app.ui.components.ExpressiveBentoMetricTile
import com.unideck.app.ui.components.ExpressiveSegmentedPillGroup
import com.unideck.app.ui.components.excludeFromDragBack
import com.unideck.app.ui.components.ExpressiveTimeBlockTile
import com.unideck.app.ui.components.IconAnimationType
import com.unideck.app.ui.components.MarkingSchemeBottomSheet
import com.unideck.app.ui.components.SemesterEditorDialog
import com.unideck.app.ui.components.SemesterRecapBottomSheet
import com.unideck.app.ui.components.SemesterRecapIcon
import com.unideck.app.ui.components.bringIntoViewOnFocusWithMargin
import com.unideck.app.ui.components.expressiveIconTap
import com.unideck.app.ui.components.formatSchemeBadgeLabel
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.TABULAR_NUMS
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

private val BACKUP_TIME_24H_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, HH:mm")
private val BACKUP_TIME_12H_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, h:mm a")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicSettingsScreen(
    preferences: UserPreferences,
    semesters: List<SemesterEntity>,
    allExamDates: List<ExamDateEntity> = emptyList(),
    allCourses: List<CourseEntity> = emptyList(),
    onBack: () -> Unit,
    onSetMinAttendance: (Int) -> Unit,
    onSetGradeCutoffs: (GradeCutoffs) -> Unit,
    onAddSemester: (String, Long?, Long?) -> Unit,
    onUpdateSemester: (SemesterEntity) -> Unit,
    onSwitchSemester: (Long) -> Unit,
    onToggleSemesterCompleted: (Long) -> Unit,
    onDeleteSemester: (SemesterEntity) -> Unit,
    onSaveExamDate: (ExamDateEntity) -> Unit = {},
    onDeleteExamDate: (ExamDateEntity) -> Unit = {},
    onSaveUserProfile: (String, Int?, Int?) -> Unit = { _, _, _ -> },
    onSetTheoryComponents: (List<AssessmentComponent>) -> Unit = {},
    onSetLabComponents: (List<AssessmentComponent>) -> Unit = {},
    onSetSyllabusProgressMode: (SyllabusProgressMode) -> Unit = {},
    onOpenManageSemesters: () -> Unit = {}
) {
    var showAttendanceDialog by remember { mutableStateOf(false) }
    var showCutoffsDialog by remember { mutableStateOf(false) }
    var showMarkingSchemeSheet by remember { mutableStateOf(false) }
    var showSyllabusWeightingDialog by remember { mutableStateOf(false) }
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
            namePart != null -> "$namePart • Add birthday for an in-app birthday banner"
            formattedBirthdate != null -> "Birthday: $formattedBirthdate • Add your name"
            else -> "Add your name & optional birthday (100% on-device)"
        }
    }

    if (showAttendanceDialog) {
        MinAttendanceTargetDialog(
            initialThreshold = preferences.minAttendanceThreshold,
            onDismiss = { showAttendanceDialog = false },
            onSave = {
                onSetMinAttendance(it)
                showAttendanceDialog = false
            }
        )
    }

    if (showCutoffsDialog) {
        GradeCutoffsDialog(
            initial = preferences.gradeCutoffs,
            onDismiss = { showCutoffsDialog = false },
            onSave = {
                onSetGradeCutoffs(it)
                showCutoffsDialog = false
            }
        )
    }

    if (showMarkingSchemeSheet) {
        MarkingSchemeBottomSheet(
            initialTheoryComponents = preferences.theoryComponents,
            initialLabComponents = preferences.labComponents,
            onDismiss = { showMarkingSchemeSheet = false },
            onSaveTheory = onSetTheoryComponents,
            onSaveLab = onSetLabComponents
        )
    }

    if (showSyllabusWeightingDialog) {
        SyllabusProgressWeightingDialog(
            selectedMode = preferences.syllabusProgressMode,
            onDismiss = { showSyllabusWeightingDialog = false },
            onSelectMode = { mode ->
                haptics.tick()
                onSetSyllabusProgressMode(mode)
                showSyllabusWeightingDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Academic & Semesters", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    val backInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onBack,
                        interactionSource = backInteraction,
                        modifier = Modifier.testTag("academic_settings_back")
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
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 56.dp)
        ) {
            item(key = "academic_bento_summary") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExpressiveBentoMetricTile(
                        label = "Min Target",
                        value = "${preferences.minAttendanceThreshold}%",
                        subtitle = "Attendance goal",
                        emphasized = true,
                        onClick = { showAttendanceDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveBentoMetricTile(
                        label = "Semesters",
                        value = "${semesters.size}",
                        subtitle = "${allExamDates.size} exam ${if (allExamDates.size == 1) "entry" else "entries"}",
                        onClick = onOpenManageSemesters,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "academic_header") {
                FlatSettingsSectionHeader("Academic")
            }

            item(key = "row_min_attendance") {
                FlatSettingsRow(
                    icon = Icons.Filled.Percent,
                    title = "Minimum attendance target",
                    subtitle = "${preferences.minAttendanceThreshold}% • Used for safe-bunk and recovery math",
                    onClick = { showAttendanceDialog = true },
                    modifier = Modifier.testTag("open_min_attendance_dialog"),
                    trailing = {
                        Text(
                            text = "${preferences.minAttendanceThreshold}%",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }

            item(key = "row_grade_cutoffs") {
                val c = preferences.gradeCutoffs
                FlatSettingsRow(
                    icon = Icons.Filled.Grade,
                    title = "10-point grade cutoffs",
                    subtitle = "A+:${c.aPlusMin}+ • A:${c.aMin}+ • B:${c.bMin}+ • C:${c.cMin}+ • D:${c.dMin}+ • E:${c.eMin}+",
                    onClick = { showCutoffsDialog = true },
                    iconAnimationType = IconAnimationType.STAR_TWINKLE,
                    modifier = Modifier.testTag("open_grade_cutoffs_dialog")
                )
            }

            item(key = "row_marking_scheme") {
                val theorySummary = formatSchemeBadgeLabel("Theory", preferences.theoryComponents)
                val labSummary = formatSchemeBadgeLabel("Lab", preferences.labComponents)
                FlatSettingsRow(
                    icon = Icons.Filled.Tune,
                    title = "Customize Marking Scheme",
                    subtitle = "$theorySummary • $labSummary",
                    onClick = { showMarkingSchemeSheet = true },
                    iconAnimationType = IconAnimationType.SLIDERS_NUDGE,
                    modifier = Modifier.testTag("open_marking_scheme_sheet")
                )
            }

            item(key = "row_syllabus_weighting") {
                val isEqualModule = preferences.syllabusProgressMode == SyllabusProgressMode.EQUAL_MODULE
                FlatSettingsRow(
                    icon = Icons.Rounded.MenuBook,
                    title = "Syllabus progress weighting",
                    subtitle = if (isEqualModule) {
                        "Equal per module - Each module weighs the same"
                    } else {
                        "By topic count - Every topic weighs the same"
                    },
                    onClick = { showSyllabusWeightingDialog = true },
                    modifier = Modifier.testTag("open_syllabus_weighting_dialog"),
                    trailing = {
                        Text(
                            text = if (isEqualModule) "Module" else "Topics",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }

            item(key = "semesters_header") {
                FlatSettingsSectionHeader("Semesters")
            }

            item(key = "row_manage_semesters") {
                FlatSettingsRow(
                    icon = Icons.Filled.FolderCopy,
                    title = "Manage semesters",
                    subtitle = "${semesters.size} ${if (semesters.size == 1) "semester" else "semesters"} • Start new, edit dates, or archive",
                    onClick = onOpenManageSemesters,
                    iconAnimationType = IconAnimationType.FOLDER_OPEN,
                    modifier = Modifier.testTag("open_manage_semesters")
                )
            }

            item(key = "profile_header") {
                FlatSettingsSectionHeader("Profile")
            }

            item(key = "row_user_profile") {
                FlatSettingsRow(
                    icon = Icons.Filled.Person,
                    title = "Your Profile",
                    subtitle = profileSubtitle,
                    onClick = {
                        haptics.tick()
                        showProfileDialog = true
                    },
                    iconAnimationType = IconAnimationType.PERSON_NOD,
                    modifier = Modifier.testTag("settings_row_profile"),
                    trailing = {
                        Text(
                            text = if (preferences.userName.isNotBlank() || formattedBirthdate != null) "Edit" else "Set up",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersSettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onSetReminderLeadMinutes: (Int) -> Unit,
    onSetUse24Hour: (Boolean) -> Unit,
    @Suppress("UNUSED_PARAMETER") onSetLiveClassNotificationEnabled: (Boolean) -> Unit = {},
    onSetSkipTomorrowAlertEnabled: (Boolean) -> Unit = {},
    onSetSkipTomorrowAlertMinutes: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showSkipTomorrowTimePicker by remember { mutableStateOf(false) }
    var pendingLeadMinutes by remember { mutableStateOf<Int?>(null) }
    var pendingEnableSkipTomorrow by remember { mutableStateOf(false) }
    var hasNotifications by remember { mutableStateOf(ReminderScheduler.hasNotificationPermission(context)) }
    var hasExactAlarms by remember { mutableStateOf(ReminderScheduler.canScheduleExactAlarms(context)) }
    var isBatteryUnrestricted by remember { mutableStateOf(ReminderScheduler.isIgnoringBatteryOptimizations(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifications = ReminderScheduler.hasNotificationPermission(context)
                hasExactAlarms = ReminderScheduler.canScheduleExactAlarms(context)
                isBatteryUnrestricted = ReminderScheduler.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifications = ReminderScheduler.hasNotificationPermission(context)
        val minutes = pendingLeadMinutes
        pendingLeadMinutes = null
        if (granted && minutes != null) {
            onSetReminderLeadMinutes(minutes)
        } else if (!granted && minutes != null) {
            onSetReminderLeadMinutes(0)
        }
        if (pendingEnableSkipTomorrow) {
            pendingEnableSkipTomorrow = false
            onSetSkipTomorrowAlertEnabled(granted)
        }
    }

    if (showSkipTomorrowTimePicker) {
        val initialHour = (preferences.skipTomorrowAlertMinutes.coerceIn(0, 1439)) / 60
        val initialMinute = (preferences.skipTomorrowAlertMinutes.coerceIn(0, 1439)) % 60
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = preferences.use24HourFormat
        )
        AlertDialog(
            onDismissRequest = { showSkipTomorrowTimePicker = false },
            title = { Text("Alert time", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSetSkipTomorrowAlertMinutes(timePickerState.hour * 60 + timePickerState.minute)
                        showSkipTomorrowTimePicker = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSkipTomorrowTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showReminderDialog) {
        val options = listOf(
            0 to "Off",
            5 to "5 minutes before",
            10 to "10 minutes before",
            15 to "15 minutes before",
            30 to "30 minutes before"
        )
        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            title = { Text("Class reminders", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column {
                    options.forEach { (mins, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showReminderDialog = false
                                    if (mins == 0) {
                                        onSetReminderLeadMinutes(0)
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !ReminderScheduler.hasNotificationPermission(context)
                                    ) {
                                        pendingLeadMinutes = mins
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSetReminderLeadMinutes(mins)
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 10.dp)
                                .testTag("reminder_lead_$mins"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = preferences.reminderLeadMinutes == mins,
                                onClick = {
                                    showReminderDialog = false
                                    if (mins == 0) {
                                        onSetReminderLeadMinutes(0)
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !ReminderScheduler.hasNotificationPermission(context)
                                    ) {
                                        pendingLeadMinutes = mins
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSetReminderLeadMinutes(mins)
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReminderDialog = false }) { Text("Close") }
            }
        )
    }

    val applyLeadMinutes: (Int) -> Unit = { mins ->
        if (mins == 0) {
            onSetReminderLeadMinutes(0)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ReminderScheduler.hasNotificationPermission(context)
        ) {
            pendingLeadMinutes = mins
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onSetReminderLeadMinutes(mins)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Reminders & Time", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    val backInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onBack,
                        interactionSource = backInteraction,
                        modifier = Modifier.testTag("reminders_settings_back")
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
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            // Skip tomorrow? evening alert card at top of Reminders & Time
            item(key = "skip_tomorrow_evening_alert_card") {
                val formattedAlertTime = remember(
                    preferences.skipTomorrowAlertMinutes,
                    preferences.use24HourFormat
                ) {
                    AcademicCalculator.formatMinutes(
                        preferences.skipTomorrowAlertMinutes.coerceIn(0, 1439),
                        preferences.use24HourFormat
                    )
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("skip_tomorrow_alert_card")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Skip tomorrow? evening alert",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Warn only if skipping tomorrow pushes a course below its target",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = preferences.skipTomorrowAlertEnabled,
                                onCheckedChange = { enabled ->
                                    if (!enabled) {
                                        onSetSkipTomorrowAlertEnabled(false)
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !ReminderScheduler.hasNotificationPermission(context)
                                    ) {
                                        pendingEnableSkipTomorrow = true
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSetSkipTomorrowAlertEnabled(true)
                                    }
                                },
                                modifier = Modifier.testTag("skip_tomorrow_alert_switch")
                            )
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showSkipTomorrowTimePicker = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("skip_tomorrow_alert_time_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Alert time",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = formattedAlertTime,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Expressive Time & Reminder Quick Block Grid
            item(key = "expressive_time_tiles") {
                val remindersOn = preferences.reminderLeadMinutes > 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExpressiveTimeBlockTile(
                        title = "Class Alert",
                        timeMain = if (remindersOn) String.format("%02d", preferences.reminderLeadMinutes) else "OFF",
                        meridiem = if (remindersOn) "MIN" else "",
                        subtitle = if (remindersOn) "Before each class" else "Alerts paused",
                        checked = remindersOn,
                        onCheckedChange = { enabled ->
                            applyLeadMinutes(if (enabled) 10 else 0)
                        },
                        onClick = { showReminderDialog = true },
                        switchTestTag = "reminder_quick_tile_switch",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reminder_quick_tile")
                    )

                    ExpressiveTimeBlockTile(
                        title = "Clock Style",
                        timeMain = if (preferences.use24HourFormat) "14:30" else "02:30",
                        meridiem = if (preferences.use24HourFormat) "24H" else "PM",
                        subtitle = if (preferences.use24HourFormat) "24-hour numerals" else "12-hour AM / PM",
                        checked = preferences.use24HourFormat,
                        onCheckedChange = onSetUse24Hour,
                        onClick = { onSetUse24Hour(!preferences.use24HourFormat) },
                        switchTestTag = "time_format_quick_tile_switch",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("time_format_quick_tile")
                    )
                }
            }

            item(key = "reminders_header") {
                FlatSettingsSectionHeader("Reminder Lead Time")
            }

            item(key = "reminder_lead_segmented") {
                val leadOptions = listOf(0 to "Off", 5 to "5m", 10 to "10m", 15 to "15m", 30 to "30m")
                val selectedLeadIdx = leadOptions.indexOfFirst { it.first == preferences.reminderLeadMinutes }
                    .coerceAtLeast(0)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpressiveSegmentedPillGroup(
                        items = leadOptions.map { it.second },
                        selectedIndex = selectedLeadIdx,
                        onSelect = { idx -> applyLeadMinutes(leadOptions[idx].first) },
                        testTags = leadOptions.map { "reminder_segment_${it.first}" },
                        showCheckmarkOnSelected = false,
                        modifier = Modifier.excludeFromDragBack("reminders_lead_time_pills")
                    )
                }
            }

            if (!hasNotifications || !hasExactAlarms || !isBatteryUnrestricted) {
                item(key = "reminder_permission_diagnostics") {
                    ReminderPermissionDiagnosticsCard(
                        hasNotifications = hasNotifications,
                        hasExactAlarms = hasExactAlarms,
                        isBatteryUnrestricted = isBatteryUnrestricted,
                        onGrantNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                openAppNotificationSettings(context)
                            }
                        },
                        onGrantExactAlarms = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                runCatching { context.startActivity(intent) }.onFailure {
                                    openAppDetailsSettings(context)
                                }
                            }
                        },
                        onFixBatteryOptimization = {
                            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            runCatching { context.startActivity(intent) }.onFailure {
                                openAppDetailsSettings(context)
                            }
                        }
                    )
                }
            }

            if (!hasExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item(key = "live_widget_exact_alarm_helper") {
                    FlatSettingsRow(
                        icon = Icons.Filled.Schedule,
                        title = "Live widget minute updates",
                        subtitle = "Allow exact alarms so the 4×1 Live Class widget ticks every minute on time",
                        onClick = {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            runCatching { context.startActivity(intent) }.onFailure {
                                openAppDetailsSettings(context)
                            }
                        },
                        iconAnimationType = IconAnimationType.CLOCK_TICK,
                        modifier = Modifier.testTag("live_widget_exact_alarm_row"),
                        trailing = {
                            Text(
                                text = "Allow",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    )
                }
            }

            item(key = "test_reminder_button") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val testReminderInteraction = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !ReminderScheduler.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                ReminderScheduler.scheduleTestReminderIn10Seconds(context)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Test reminder scheduled in 10 seconds")
                                }
                            }
                        },
                        interactionSource = testReminderInteraction,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_reminder_10s_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier
                                .size(18.dp)
                                .expressiveIconTap(
                                    type = IconAnimationType.BELL_RING,
                                    interactionSource = testReminderInteraction
                                )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Test Reminder (10s)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

        }
    }
}

@Composable
private fun ReminderPermissionDiagnosticsCard(
    hasNotifications: Boolean,
    hasExactAlarms: Boolean,
    isBatteryUnrestricted: Boolean,
    onGrantNotifications: () -> Unit,
    onGrantExactAlarms: () -> Unit,
    onFixBatteryOptimization: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("reminder_permission_diagnostics_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Reminder Reliability Check",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!hasNotifications) {
                PermissionFixRow(
                    title = "Notifications disabled",
                    actionLabel = "Allow",
                    onClick = onGrantNotifications
                )
            }
            if (!hasExactAlarms) {
                PermissionFixRow(
                    title = "Exact alarms restricted",
                    actionLabel = "Enable",
                    onClick = onGrantExactAlarms
                )
            }
            if (!isBatteryUnrestricted) {
                PermissionFixRow(
                    title = "Battery optimization may delay alerts",
                    actionLabel = "Unrestrict",
                    onClick = onFixBatteryOptimization
                )
            }
        }
    }
}

@Composable
private fun PermissionFixRow(
    title: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        TextButton(onClick = onClick) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

private fun openAppNotificationSettings(context: android.content.Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        openAppDetailsSettings(context)
    }
}

private fun openAppDetailsSettings(context: android.content.Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.parse("package:${context.packageName}")
    }
    runCatching { context.startActivity(intent) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupSettingsScreen(
    preferences: UserPreferences,
    isBackingUpNow: Boolean,
    vaultSizeBytes: Long = 0L,
    @Suppress("UNUSED_PARAMETER") activeSemesterName: String? = null,
    @Suppress("UNUSED_PARAMETER") isSharingSemester: Boolean = false,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onSetAutoBackupEnabled: (Boolean) -> Unit,
    onSetAutoBackupIncludeMedia: (Boolean) -> Unit = {},
    onAutoBackupFolderSelected: (Uri) -> Unit,
    onRunAutoBackupNow: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onShareCurrentSemester: () -> Unit = {},
    onExportUniDeck: (Boolean) -> Unit,
    onExportJson: () -> Unit,
    onImportBackup: () -> Unit
) {
    val hasFolder = !preferences.autoBackupFolderUri.isNullOrBlank()
    val hasVaultFiles = vaultSizeBytes > 0L
    val formattedVaultSize = remember(vaultSizeBytes) {
        com.unideck.app.backup.BackupManager.formatSizeLabel(vaultSizeBytes)
    }
    var manualIncludeMedia by remember { mutableStateOf(false) }
    val effectiveManualIncludeMedia = manualIncludeMedia && hasVaultFiles
    val lastBackupText = remember(preferences.lastAutoBackupTimestamp, preferences.use24HourFormat) {
        val ts = preferences.lastAutoBackupTimestamp
        if (ts == null) {
            "Never"
        } else {
            val formatter = if (preferences.use24HourFormat) BACKUP_TIME_24H_FMT else BACKUP_TIME_12H_FMT
            Instant.ofEpochMilli(ts)
                .atZone(ZoneId.systemDefault())
                .format(formatter)
        }
    }

    val backupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            onAutoBackupFolderSelected(treeUri)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Backup & Restore", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    val backInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onBack,
                        interactionSource = backInteraction,
                        modifier = Modifier.testTag("backup_settings_back")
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
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 56.dp)
        ) {
            item(key = "backup_bento_summary") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExpressiveBentoMetricTile(
                        label = "Auto Backup",
                        value = if (preferences.autoBackupEnabled) "ON" else "OFF",
                        subtitle = if (hasFolder) (preferences.autoBackupFolderName ?: "Folder linked") else "No folder chosen",
                        emphasized = preferences.autoBackupEnabled,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveBentoMetricTile(
                        label = "Last Saved",
                        value = if (preferences.lastAutoBackupTimestamp == null) "--" else "Saved",
                        subtitle = lastBackupText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "auto_backup_header") {
                FlatSettingsSectionHeader("Automatic Local Backup")
            }

            item(key = "row_auto_backup_switch") {
                FlatSettingsSwitchRow(
                    icon = Icons.Filled.Schedule,
                    title = "Auto daily backup",
                    subtitle = "Rolling 3-day offline .unideck backup every 24 hours",
                    checked = preferences.autoBackupEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && !hasFolder) {
                            backupFolderLauncher.launch(null)
                        } else {
                            onSetAutoBackupEnabled(enabled)
                        }
                    },
                    switchTestTag = "auto_backup_switch",
                    iconAnimationType = IconAnimationType.CLOCK_TICK
                )
            }

            item(key = "row_auto_backup_include_media") {
                FlatSettingsSwitchRow(
                    icon = Icons.Filled.Folder,
                    title = "Include PDFs & images",
                    subtitle = if (hasVaultFiles) {
                        "Adds Official Timetables & PYQs (~$formattedVaultSize) - makes 3-day rolling backups much larger"
                    } else {
                        "No local files to include"
                    },
                    checked = preferences.autoBackupIncludeMedia && hasVaultFiles,
                    onCheckedChange = onSetAutoBackupIncludeMedia,
                    enabled = hasVaultFiles,
                    switchTestTag = "auto_backup_include_media_switch",
                    iconAnimationType = IconAnimationType.FOLDER_OPEN
                )
            }

            item(key = "row_backup_folder") {
                FlatSettingsRow(
                    icon = Icons.Filled.Folder,
                    title = "Backup folder",
                    subtitle = preferences.autoBackupFolderName ?: "Tap to choose a local folder",
                    onClick = { backupFolderLauncher.launch(null) },
                    iconAnimationType = IconAnimationType.FOLDER_OPEN,
                    modifier = Modifier.testTag("auto_backup_folder_row"),
                    trailing = {
                        Text(
                            text = if (hasFolder) "Change" else "Choose",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }

            item(key = "row_backup_now") {
                FlatSettingsRow(
                    icon = Icons.Filled.Backup,
                    title = if (isBackingUpNow) "Saving backup…" else "Back up now",
                    subtitle = "Last backed up: $lastBackupText",
                    enabled = hasFolder && !isBackingUpNow,
                    onClick = onRunAutoBackupNow,
                    iconAnimationType = IconAnimationType.SHIELD_PULSE,
                    modifier = Modifier.testTag("backup_now_button")
                )
            }

            item(key = "manual_backup_header") {
                FlatSettingsSectionHeader("Manual Backup & Restore")
            }

            item(key = "row_export_unideck_media_toggle") {
                FlatSettingsSwitchRow(
                    icon = Icons.Filled.Folder,
                    title = if (hasVaultFiles) "Include PDFs & images (~$formattedVaultSize)" else "Include PDFs & images",
                    subtitle = if (hasVaultFiles) {
                        "Packs Official Timetables & PYQs into the exported .unideck archive"
                    } else {
                        "No local files to include"
                    },
                    checked = effectiveManualIncludeMedia,
                    onCheckedChange = { manualIncludeMedia = it },
                    enabled = hasVaultFiles && !isBackingUpNow,
                    switchTestTag = "manual_export_include_media_switch",
                    iconAnimationType = IconAnimationType.FOLDER_OPEN
                )
            }

            item(key = "row_export_unideck") {
                FlatSettingsRow(
                    icon = Icons.Rounded.Upload,
                    title = if (isBackingUpNow) "Exporting backup..." else "Export Backup (.unideck)",
                    subtitle = if (effectiveManualIncludeMedia) {
                        "Full archive with timetables & PYQs (~$formattedVaultSize)"
                    } else {
                        "Recommended - lightweight plain-text backup"
                    },
                    enabled = !isBackingUpNow,
                    onClick = { onExportUniDeck(effectiveManualIncludeMedia) },
                    iconAnimationType = IconAnimationType.FOLDER_OPEN,
                    modifier = Modifier.testTag("export_unideck_button"),
                    trailing = {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Default",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                )
            }

            item(key = "row_export_json") {
                FlatSettingsRow(
                    icon = Icons.Rounded.FileUpload,
                    title = "Export JSON (.json)",
                    subtitle = "Save as standard JSON for inspection or compatibility",
                    onClick = onExportJson,
                    iconAnimationType = IconAnimationType.FOLDER_OPEN,
                    modifier = Modifier.testTag("export_json_button")
                )
            }

            item(key = "row_import_backup") {
                FlatSettingsRow(
                    icon = Icons.Rounded.Download,
                    title = "Import Backup (.unideck / .json)",
                    subtitle = "Merge or restore semesters, courses, timetable, and logs",
                    onClick = onImportBackup,
                    iconAnimationType = IconAnimationType.FOLDER_OPEN,
                    modifier = Modifier.testTag("import_json_button")
                )
            }
        }
    }
}

@Composable
private fun MinAttendanceTargetDialog(
    initialThreshold: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var value by remember(initialThreshold) { mutableIntStateOf(initialThreshold) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Minimum Attendance Target", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = { value = (value - 1).coerceAtLeast(50) },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("min_att_decrement")
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease target")
                    }
                    Spacer(modifier = Modifier.width(20.dp))
                    Text(
                        text = "$value%",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(20.dp))
                    FilledTonalIconButton(
                        onClick = { value = (value + 1).coerceAtMost(99) },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("min_att_increment")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase target")
                    }
                }

                val presets = remember { listOf(65, 75, 80, 85) }
                ExpressiveSegmentedPillGroup(
                    items = presets.map { "$it%" },
                    selectedIndex = presets.indexOf(value),
                    onSelect = { idx -> value = presets[idx] },
                    showCheckmarkOnSelected = false
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(value) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SyllabusProgressWeightingDialog(
    selectedMode: SyllabusProgressMode,
    onDismiss: () -> Unit,
    onSelectMode: (SyllabusProgressMode) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val options = remember {
        listOf(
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
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Syllabus progress weighting", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_syllabus_progress_mode"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                options.forEach { (mode, title, description) ->
                    val isSelected = selectedMode == mode
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            cs.primaryContainer.copy(alpha = 0.72f)
                        } else {
                            cs.surfaceContainerHigh.copy(alpha = 0.55f)
                        },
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
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectMode(mode) }
                            )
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
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
internal fun GradeCutoffsDialog(
    initial: GradeCutoffs,
    onDismiss: () -> Unit,
    onSave: (GradeCutoffs) -> Unit
) {
    var aPlusMin by remember { mutableIntStateOf(initial.aPlusMin) }
    var aMin by remember { mutableIntStateOf(initial.aMin) }
    var bMin by remember { mutableIntStateOf(initial.bMin) }
    var cMin by remember { mutableIntStateOf(initial.cMin) }
    var dMin by remember { mutableIntStateOf(initial.dMin) }
    var eMin by remember { mutableIntStateOf(initial.eMin) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("10-Point Grade Cutoffs", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CutoffStepperRow("A+ (10 pts)", aPlusMin, { aPlusMin = (aPlusMin - 1).coerceAtLeast(aMin + 1) }, { aPlusMin = (aPlusMin + 1).coerceAtMost(100) })
                CutoffStepperRow("A (9 pts)", aMin, { aMin = (aMin - 1).coerceAtLeast(bMin + 1) }, { aMin = (aMin + 1).coerceAtMost(aPlusMin - 1) })
                CutoffStepperRow("B (8 pts)", bMin, { bMin = (bMin - 1).coerceAtLeast(cMin + 1) }, { bMin = (bMin + 1).coerceAtMost(aMin - 1) })
                CutoffStepperRow("C (7 pts)", cMin, { cMin = (cMin - 1).coerceAtLeast(dMin + 1) }, { cMin = (cMin + 1).coerceAtMost(bMin - 1) })
                CutoffStepperRow("D (6 pts)", dMin, { dMin = (dMin - 1).coerceAtLeast(eMin + 1) }, { dMin = (dMin + 1).coerceAtMost(cMin - 1) })
                CutoffStepperRow("E (5 pts)", eMin, { eMin = (eMin - 1).coerceAtLeast(1) }, { eMin = (eMin + 1).coerceAtMost(dMin - 1) })
                TextButton(
                    onClick = {
                        val def = GradeCutoffs()
                        aPlusMin = def.aPlusMin; aMin = def.aMin; bMin = def.bMin
                        cMin = def.cMin; dMin = def.dMin; eMin = def.eMin
                    }
                ) { Text("Reset to Defaults (90/80/70/60/50/40)") }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(GradeCutoffs(aPlusMin, aMin, bMin, cMin, dMin, eMin)) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CutoffStepperRow(
    label: String,
    value: Int,
    onDec: () -> Unit,
    onInc: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onDec) { Text("-") }
            Text(
                text = "≥ $value%",
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(onClick = onInc) { Text("+") }
        }
    }
}

private fun formatStackedDateRange(sem: SemesterEntity): String {
    val s = sem.startDateEpochDay?.let { LocalDate.ofEpochDay(it) }
    val e = sem.endDateEpochDay?.let { LocalDate.ofEpochDay(it) }
    val fullFmt = DateTimeFormatter.ofPattern("MMM d, yyyy")
    return when {
        s != null && e != null -> "${s.format(fullFmt)} –\n${e.format(fullFmt)}"
        s != null -> "From ${s.format(fullFmt)}"
        e != null -> "Until ${e.format(fullFmt)}"
        else -> "No dates set"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageSemestersScreen(
    semesters: List<SemesterEntity>,
    completedSemesterIds: Set<Long>,
    minAttendanceThreshold: Int = 75,
    allExamDates: List<ExamDateEntity> = emptyList(),
    allCourses: List<CourseEntity> = emptyList(),
    allSchedules: List<ClassScheduleEntity> = emptyList(),
    allAttendanceLogs: List<AttendanceLogEntity> = emptyList(),
    use24HourFormat: Boolean = false,
    onBack: () -> Unit,
    onAdd: (String, Long?, Long?) -> Unit,
    onUpdate: (SemesterEntity) -> Unit,
    onSwitch: (Long) -> Unit,
    onToggleCompleted: (Long) -> Unit,
    onDelete: (SemesterEntity) -> Unit,
    onSaveExamDate: (ExamDateEntity) -> Unit = {},
    onDeleteExamDate: (ExamDateEntity) -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    var showAddEditor by remember { mutableStateOf(false) }
    var editingSemester by remember { mutableStateOf<SemesterEntity?>(null) }
    var examSheetSemesterId by remember { mutableStateOf<Long?>(null) }
    var recapSemesterId by remember { mutableStateOf<Long?>(null) }
    var sharePosterSemesterId by remember { mutableStateOf<Long?>(null) }
    var sharePosterLabelMode by remember { mutableStateOf(TimetableLabelMode.SHORT_NAME) }
    var isExportingPoster by remember { mutableStateOf(false) }
    var semesterToDelete by remember { mutableStateOf<SemesterEntity?>(null) }
    val posterCoroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val posterContext = androidx.compose.ui.platform.LocalContext.current

    if (showAddEditor) {
        SemesterEditorDialog(
            initial = null,
            defaultName = "Sem ${semesters.size + 1}",
            existingSemesters = semesters,
            onDismiss = { showAddEditor = false },
            onSave = { name, start, end ->
                onAdd(name, start, end)
                showAddEditor = false
            }
        )
    }

    editingSemester?.let { existing ->
        SemesterEditorDialog(
            initial = existing,
            defaultName = existing.name,
            existingSemesters = semesters,
            onDismiss = { editingSemester = null },
            onSave = { name, start, end ->
                onUpdate(
                    existing.copy(
                        name = name,
                        startDateEpochDay = start,
                        endDateEpochDay = end
                    )
                )
                editingSemester = null
            }
        )
    }

    semesterToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { semesterToDelete = null },
            title = { Text("Delete ${target.name}?") },
            text = {
                Text("This permanently removes ${target.name} and all of its courses, schedules, attendance logs, and exam dates.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.confirm()
                        onDelete(target)
                        semesterToDelete = null
                    }
                ) {
                    Text("Delete", color = cs.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { semesterToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    val targetSharePosterSemId = sharePosterSemesterId
    if (targetSharePosterSemId != null) {
        val targetSem = semesters.firstOrNull { it.id == targetSharePosterSemId }
        if (targetSem != null) {
            val targetSchedules = remember(allSchedules, targetSem.id) {
                allSchedules.filter { it.semesterId == targetSem.id }
            }
            val targetCoursesById = remember(allCourses, targetSem.id) {
                allCourses.filter { it.semesterId == targetSem.id }.associateBy { it.id }
            }
            val posterDayCount = remember(targetSchedules) {
                resolveTimetablePosterDays(targetSchedules).size
            }
            val bgArgb = cs.surface.toArgb()
            val cardArgb = cs.surfaceContainerHigh.toArgb()
            val accentArgb = cs.primaryContainer.toArgb()
            val onAccentArgb = cs.onPrimaryContainer.toArgb()
            val textArgb = cs.onSurface.toArgb()
            val subTextArgb = cs.onSurfaceVariant.toArgb()
            val borderArgb = cs.outlineVariant.copy(alpha = 0.65f).toArgb()

            AlertDialog(
                onDismissRequest = {
                    if (!isExportingPoster) sharePosterSemesterId = null
                },
                containerColor = cs.surfaceContainerHigh,
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        tint = cs.primary
                    )
                },
                title = {
                    Text(
                        text = "Share Timetable Poster",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${targetSem.name} - $posterDayCount-day grid, ${targetSchedules.size} classes, 2x crisp PNG.",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            text = "Card labels",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSurface
                        )
                        ExpressiveSegmentedPillGroup(
                            items = TimetableLabelMode.entries.map { it.label },
                            selectedIndex = TimetableLabelMode.entries.indexOf(sharePosterLabelMode).coerceAtLeast(0),
                            onSelect = { idx ->
                                haptics.tick()
                                sharePosterLabelMode = TimetableLabelMode.entries[idx]
                            },
                            testTags = listOf("poster_label_short_names", "poster_label_course_codes"),
                            showCheckmarkOnSelected = false
                        )
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !isExportingPoster && targetSchedules.isNotEmpty(),
                        onClick = {
                            if (isExportingPoster) return@Button
                            haptics.confirm()
                            isExportingPoster = true
                            val colors = TimetablePosterThemeColors(
                                bgColor = bgArgb,
                                cardColor = cardArgb,
                                accentColor = accentArgb,
                                onAccentColor = onAccentArgb,
                                textColor = textArgb,
                                subTextColor = subTextArgb,
                                borderColor = borderArgb
                            )
                            posterCoroutineScope.launch {
                                val result = exportAndShareTimetablePoster(
                                    context = posterContext,
                                    semesterName = targetSem.name,
                                    schedules = targetSchedules,
                                    coursesById = targetCoursesById,
                                    use24Hour = use24HourFormat,
                                    labelMode = sharePosterLabelMode,
                                    colors = colors
                                )
                                isExportingPoster = false
                                sharePosterSemesterId = null
                                if (result.isFailure) {
                                    android.widget.Toast.makeText(
                                        posterContext,
                                        "Could not share timetable image",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        modifier = Modifier.testTag("poster_share_confirm_button")
                    ) {
                        Text(if (isExportingPoster) "Preparing..." else "Share PNG")
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !isExportingPoster,
                        onClick = { sharePosterSemesterId = null }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }
    }

    val targetExamSemId = examSheetSemesterId
    if (targetExamSemId != null) {
        val targetSem = semesters.firstOrNull { it.id == targetExamSemId }
        if (targetSem != null) {
            SemesterExamCalendarSheet(
                semester = targetSem,
                courses = allCourses.filter { it.semesterId == targetExamSemId },
                examDates = allExamDates.filter { it.semesterId == targetExamSemId },
                onDismiss = { examSheetSemesterId = null },
                onSaveExamDate = onSaveExamDate,
                onDeleteExamDate = onDeleteExamDate
            )
        }
    }

    val targetRecapSemId = recapSemesterId
    if (targetRecapSemId != null) {
        val targetSem = semesters.firstOrNull { it.id == targetRecapSemId }
        if (targetSem != null) {
            val recapSummary = remember(targetSem, allCourses, allAttendanceLogs, minAttendanceThreshold) {
                SemesterRecapCalculator.compute(
                    semester = targetSem,
                    allCourses = allCourses,
                    allLogs = allAttendanceLogs,
                    thresholdPercent = minAttendanceThreshold
                )
            }
            SemesterRecapBottomSheet(
                summary = recapSummary,
                onDismiss = { recapSemesterId = null }
            )
        }
    }

    val listState = rememberLazyListState()
    val activeSem = remember(semesters) {
        semesters.resolveLiveSemester()
    }
    val archivedSemesters = remember(semesters, activeSem?.id) {
        semesters.filter { it.id != activeSem?.id }
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val backInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        haptics.tick()
                        onBack()
                    },
                    interactionSource = backInteraction,
                    modifier = Modifier.testTag("manage_semesters_back")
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
                Text(
                    text = "Manage Semesters",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (activeSem != null) {
                    item(key = "active_semester_hero") {
                        val courseCount = remember(allCourses, activeSem.id) {
                            allCourses.count { it.semesterId == activeSem.id }
                        }
                        val examCount = remember(allExamDates, activeSem.id) {
                            allExamDates.count { it.semesterId == activeSem.id }
                        }
                        val isManuallyCompleted = activeSem.id in completedSemesterIds
                        val isActiveArchived = com.unideck.app.domain.SemesterStateResolver.isArchived(
                            activeSem,
                            completedSemesterIds
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cs.surfaceContainerHigh,
                            border = BorderStroke(1.5.dp, cs.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("active_semester_hero_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = activeSem.name,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            haptics.tick()
                                            editingSemester = activeSem
                                        },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("edit_semester_${activeSem.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit ${activeSem.name}",
                                            tint = cs.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isActiveArchived) cs.surfaceContainerHighest else cs.primaryContainer
                                    ) {
                                        Text(
                                            text = if (isActiveArchived) "ARCHIVED" else "ACTIVE",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = if (isActiveArchived) cs.onSurfaceVariant else cs.primary,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = activeSem.formatDateRange(),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = TABULAR_NUMS
                                            ),
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$courseCount ${if (courseCount == 1) "course" else "courses"} · $examCount ${if (examCount == 1) "exam entry" else "exam entries"} · ${minAttendanceThreshold}% target",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Surface(
                                        onClick = {
                                            haptics.tick()
                                            recapSemesterId = activeSem.id
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = cs.primaryContainer.copy(alpha = 0.75f),
                                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)),
                                        modifier = Modifier.testTag("active_semester_recap_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = SemesterRecapIcon,
                                                contentDescription = null,
                                                tint = cs.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Recap",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = cs.primary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val activeSchedules = remember(allSchedules, activeSem.id) {
                                        allSchedules.filter { it.semesterId == activeSem.id }
                                    }
                                    val activeCoursesById = remember(allCourses, activeSem.id) {
                                        allCourses.filter { it.semesterId == activeSem.id }.associateBy { it.id }
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            haptics.tick()
                                            examSheetSemesterId = activeSem.id
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .testTag("add_exam_semester_${activeSem.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EventNote,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Exams",
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (activeSchedules.isNotEmpty()) {
                                        FilledTonalButton(
                                            onClick = {
                                                haptics.tick()
                                                sharePosterSemesterId = activeSem.id
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .testTag("export_timetable_image_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Share,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Share",
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (semesters.size <= 1) {
                                        FilledTonalButton(
                                            onClick = {
                                                haptics.tick()
                                                editingSemester = activeSem
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Edit",
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        FilledTonalButton(
                                            onClick = {
                                                haptics.tick()
                                                onToggleCompleted(activeSem.id)
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .testTag("toggle_complete_semester_${activeSem.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (isManuallyCompleted) Icons.Filled.LockOpen else Icons.Filled.Archive,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isManuallyCompleted) "Reopen" else "Archive",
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

                if (archivedSemesters.isNotEmpty()) {
                    item(key = "archived_semesters_header") {
                        Text(
                            text = "Archived Semesters",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurfaceVariant
                        )
                    }

                    item(key = "archived_semesters_grid") {
                        val archivedRows = archivedSemesters.chunked(2)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            archivedRows.forEach { rowSemesters ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowSemesters.forEach { sem ->
                                        val semExamCount = remember(allExamDates, sem.id) {
                                            allExamDates.count { it.semesterId == sem.id }
                                        }
                                        var menuExpanded by remember { mutableStateOf(false) }
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = cs.surfaceContainer,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable {
                                                    haptics.tick()
                                                    onSwitch(sem.id)
                                                }
                                                .testTag("archived_semester_tile_${sem.id}")
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(14.dp),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = sem.name,
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = cs.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Box {
                                                        IconButton(
                                                            onClick = {
                                                                haptics.tick()
                                                                menuExpanded = true
                                                            },
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .testTag("semester_menu_${sem.id}")
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.MoreVert,
                                                                contentDescription = "Options for ${sem.name}",
                                                                tint = cs.onSurfaceVariant,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                        DropdownMenu(
                                                            expanded = menuExpanded,
                                                            onDismissRequest = { menuExpanded = false }
                                                        ) {
                                                            DropdownMenuItem(
                                                                text = { Text("Semester Recap") },
                                                                leadingIcon = {
                                                                    Icon(SemesterRecapIcon, contentDescription = null)
                                                                },
                                                                onClick = {
                                                                    menuExpanded = false
                                                                    recapSemesterId = sem.id
                                                                }
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text("Exams") },
                                                                leadingIcon = {
                                                                    Icon(Icons.Filled.EventNote, contentDescription = null)
                                                                },
                                                                onClick = {
                                                                    menuExpanded = false
                                                                    examSheetSemesterId = sem.id
                                                                }
                                                            )
                                                            DropdownMenuItem(
                                                                text = {
                                                                    Text(
                                                                        text = "Share Timetable",
                                                                        maxLines = 1,
                                                                        softWrap = false
                                                                    )
                                                                },
                                                                leadingIcon = {
                                                                    Icon(Icons.Filled.Share, contentDescription = null)
                                                                },
                                                                onClick = {
                                                                    menuExpanded = false
                                                                    val hasSchedules = allSchedules.any { it.semesterId == sem.id }
                                                                    if (hasSchedules) {
                                                                        sharePosterSemesterId = sem.id
                                                                    } else {
                                                                        android.widget.Toast.makeText(
                                                                            posterContext,
                                                                            "No classes scheduled for ${sem.name}",
                                                                            android.widget.Toast.LENGTH_SHORT
                                                                        ).show()
                                                                    }
                                                                },
                                                                modifier = Modifier.testTag("share_timetable_semester_${sem.id}")
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text("Set as Active") },
                                                                leadingIcon = {
                                                                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                                                },
                                                                onClick = {
                                                                    menuExpanded = false
                                                                    onSwitch(sem.id)
                                                                }
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text("Edit Dates / Name") },
                                                                leadingIcon = {
                                                                    Icon(Icons.Filled.Edit, contentDescription = null)
                                                                },
                                                                onClick = {
                                                                    menuExpanded = false
                                                                    editingSemester = sem
                                                                }
                                                            )
                                                            if (semesters.size > 1) {
                                                                DropdownMenuItem(
                                                                    text = { Text("Delete", color = cs.error) },
                                                                    leadingIcon = {
                                                                        Icon(
                                                                            Icons.Filled.Delete,
                                                                            contentDescription = null,
                                                                            tint = cs.error
                                                                        )
                                                                    },
                                                                    onClick = {
                                                                        menuExpanded = false
                                                                        semesterToDelete = sem
                                                                    }
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(8.dp))

                                                Text(
                                                    text = formatStackedDateRange(sem),
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontFeatureSettings = TABULAR_NUMS
                                                    ),
                                                    color = cs.onSurfaceVariant,
                                                    minLines = 2,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )

                                                Spacer(modifier = Modifier.height(10.dp))

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = cs.surfaceContainerHighest
                                                    ) {
                                                        Text(
                                                            text = "Archived",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = cs.onSurfaceVariant,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                    if (semExamCount > 0) {
                                                        Text(
                                                            text = "$semExamCount ${if (semExamCount == 1) "exam" else "exams"}",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontFeatureSettings = TABULAR_NUMS
                                                            ),
                                                            color = cs.primary,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (rowSemesters.size == 1) {
                                        val dashedBorderColor = cs.outlineVariant
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(16.dp))
                                                .drawBehind {
                                                    val strokeWidth = 1.5.dp.toPx()
                                                    val cornerRadius = 16.dp.toPx()
                                                    drawRoundRect(
                                                        color = dashedBorderColor,
                                                        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
                                                        style = Stroke(
                                                            width = strokeWidth,
                                                            pathEffect = PathEffect.dashPathEffect(
                                                                floatArrayOf(12f, 10f),
                                                                0f
                                                            )
                                                        )
                                                    )
                                                }
                                                .clickable {
                                                    haptics.tick()
                                                    showAddEditor = true
                                                }
                                                .testTag("archived_grid_add_slot")
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.padding(14.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Add,
                                                    contentDescription = "Add Semester",
                                                    tint = cs.primary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Text(
                                                    text = "Add",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = cs.primary,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    haptics.confirm()
                    showAddEditor = true
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(52.dp)
                    .testTag("manage_semesters_add_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "New Semester",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SemesterExamCalendarSheet(
    semester: SemesterEntity,
    courses: List<CourseEntity>,
    examDates: List<ExamDateEntity>,
    onDismiss: () -> Unit,
    onSaveExamDate: (ExamDateEntity) -> Unit,
    onDeleteExamDate: (ExamDateEntity) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val sortedExams = remember(examDates) {
        examDates.sortedBy { minOf(it.startDateEpochDay, it.endDateEpochDay) }
    }
    val midSemExams = remember(sortedExams) {
        sortedExams.filter { it.examType == ExamType.MID_SEM }
    }
    val endSemExams = remember(sortedExams) {
        sortedExams.filter { it.examType == ExamType.END_SEM }
    }

    var selectedFilter by remember(semester.id) {
        mutableStateOf(
            if (midSemExams.isNotEmpty() || endSemExams.isEmpty()) ExamType.MID_SEM else ExamType.END_SEM
        )
    }
    var displayedMonth by remember(semester.id) {
        val seedEpoch = (if (selectedFilter == ExamType.MID_SEM) midSemExams else endSemExams)
            .firstOrNull()?.startDateEpochDay
            ?: sortedExams.firstOrNull()?.startDateEpochDay
            ?: semester.startDateEpochDay
        val seedDate = seedEpoch?.let(LocalDate::ofEpochDay) ?: LocalDate.now()
        mutableStateOf(YearMonth.from(seedDate))
    }
    var selectedEpochDay by remember(semester.id) {
        mutableStateOf(
            (if (selectedFilter == ExamType.MID_SEM) midSemExams else endSemExams)
                .firstOrNull()?.startDateEpochDay
                ?: sortedExams.firstOrNull()?.startDateEpochDay
        )
    }

    var showAddEditSheet by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<ExamDateEntity?>(null) }

    if (showAddEditSheet || editingExam != null) {
        val defaultEpoch = selectedEpochDay
            ?: semester.startDateEpochDay?.coerceAtLeast(LocalDate.now().toEpochDay())
            ?: LocalDate.now().toEpochDay()
        ExamDateBottomSheet(
            semesterId = semester.id,
            initialDateEpochDay = editingExam?.startDateEpochDay ?: defaultEpoch,
            existingExam = editingExam,
            courses = courses,
            existingExamDates = examDates,
            onDismiss = {
                showAddEditSheet = false
                editingExam = null
            },
            onSave = { exam ->
                onSaveExamDate(exam)
                showAddEditSheet = false
                editingExam = null
            },
            onDelete = editingExam?.let { target ->
                {
                    onDeleteExamDate(target)
                    showAddEditSheet = false
                    editingExam = null
                }
            }
        )
    }

    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    val dayHeaderLabels = remember { listOf("M", "T", "W", "T", "F", "S", "S") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets.statusBars },
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with + Add Exam button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${semester.name} Exams",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${sortedExams.size} scheduled ${if (sortedExams.size == 1) "entry" else "entries"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = {
                        editingExam = null
                        showAddEditSheet = true
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Exam", maxLines = 1, softWrap = false)
                }
            }

            // Two Material You Quick-Jump Filter Pills: Mid-Sem & End-Sem
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    ExamType.MID_SEM to midSemExams,
                    ExamType.END_SEM to endSemExams
                ).forEach { (type, typeExams) ->
                    val isSelected = selectedFilter == type
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedFilter = type
                            val firstMatch = typeExams.firstOrNull()
                            if (firstMatch != null) {
                                val firstDay = minOf(firstMatch.startDateEpochDay, firstMatch.endDateEpochDay)
                                displayedMonth = YearMonth.from(LocalDate.ofEpochDay(firstDay))
                                selectedEpochDay = firstDay
                            } else {
                                selectedEpochDay = null
                            }
                        },
                        label = {
                            Text(
                                text = "${type.shortLabel} (${typeExams.size})",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Interactive Month Calendar Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { displayedMonth = displayedMonth.minusMonths(1) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
                        }
                        Text(
                            text = displayedMonth.format(monthFormatter),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.onSurface
                        )
                        IconButton(
                            onClick = { displayedMonth = displayedMonth.plusMonths(1) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        dayHeaderLabels.forEach { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val firstOfMonth = displayedMonth.atDay(1)
                    val leadingEmpty = (firstOfMonth.dayOfWeek.value - 1 + 7) % 7
                    val daysInMonth = displayedMonth.lengthOfMonth()
                    val totalCells = leadingEmpty + daysInMonth
                    val rows = (totalCells + 6) / 7

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (row in 0 until rows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (col in 0 until 7) {
                                    val cellIndex = row * 7 + col
                                    val dayNum = cellIndex - leadingEmpty + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val date = displayedMonth.atDay(dayNum)
                                        val epochDay = date.toEpochDay()
                                        val dayExams = sortedExams.examsForEpochDay(epochDay)
                                        val matchesActiveFilter = dayExams.any { it.examType == selectedFilter }
                                        val isSelected = selectedEpochDay == epochDay
                                        val hasAnyExam = dayExams.isNotEmpty()

                                        val cellBg = when {
                                            isSelected -> cs.primary
                                            matchesActiveFilter -> cs.tertiaryContainer
                                            hasAnyExam -> cs.secondaryContainer
                                            else -> cs.surfaceContainerLow
                                        }
                                        val cellFg = when {
                                            isSelected -> cs.onPrimary
                                            matchesActiveFilter -> cs.onTertiaryContainer
                                            hasAnyExam -> cs.onSecondaryContainer
                                            else -> cs.onSurface
                                        }

                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(cellBg)
                                                .clickable { selectedEpochDay = epochDay }
                                                .padding(vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (isSelected || hasAnyExam) FontWeight.ExtraBold else FontWeight.Medium,
                                                    fontFeatureSettings = TABULAR_NUMS
                                                ),
                                                color = cellFg,
                                                maxLines = 1
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            !hasAnyExam -> androidx.compose.ui.graphics.Color.Transparent
                                                            isSelected -> cs.onPrimary
                                                            matchesActiveFilter -> cs.tertiary
                                                            else -> cs.primary
                                                        }
                                                    )
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Scheduled Exams / Subject Names for Selected Day or Active Filter
            val selectedDayExams = remember(selectedEpochDay, sortedExams) {
                selectedEpochDay?.let { sortedExams.examsForEpochDay(it) }.orEmpty()
            }
            val filterExams = remember(selectedFilter, midSemExams, endSemExams) {
                if (selectedFilter == ExamType.MID_SEM) midSemExams else endSemExams
            }
            val displayedList = if (selectedDayExams.isNotEmpty()) selectedDayExams else filterExams
            val sectionTitle = if (selectedDayExams.isNotEmpty() && selectedEpochDay != null) {
                val dateText = LocalDate.ofEpochDay(selectedEpochDay!!).format(
                    DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
                )
                "Exams on $dateText"
            } else {
                "${selectedFilter.displayLabel} (${filterExams.size})"
            }

            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = cs.primary
            )

            if (displayedList.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No ${selectedFilter.shortLabel} exams added yet",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            text = "Tap + Add Exam above to schedule subjects and dates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    displayedList.forEach { exam ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cs.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { editingExam = exam }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (exam.examType == ExamType.MID_SEM) cs.primaryContainer else cs.tertiaryContainer
                                ) {
                                    Text(
                                        text = exam.examType.shortLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (exam.examType == ExamType.MID_SEM) cs.onPrimaryContainer else cs.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = exam.label.ifBlank { exam.examType.displayLabel },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = exam.formatDateRange(),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit exam",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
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
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                        .bringIntoViewOnFocusWithMargin(32.dp)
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
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                    if (birthMonth != null || birthDay != null) {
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
                    text = "Stored 100% locally for daily greetings, an in-app birthday banner, and a birthday notification.",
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
                if (name.isNotBlank() || birthMonth != null || birthDay != null) {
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

@Composable
private fun BirthdateMonthDayPickerRow(
    birthMonth: Int?,
    birthDay: Int?,
    onBirthdateChange: (Int?, Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var monthMenuExpanded by remember { mutableStateOf(false) }
    var dayMenuExpanded by remember { mutableStateOf(false) }

    val selectedMonth = birthMonth?.takeIf { it in 1..12 }
    val maxDayInMonth = remember(selectedMonth) {
        if (selectedMonth == null) 31 else YearMonth.of(2024, selectedMonth).lengthOfMonth()
    }
    val selectedDay = birthDay?.coerceIn(1, maxDayInMonth)

    val monthLabel = remember(selectedMonth) {
        selectedMonth?.let {
            Month.of(it).getDisplayName(TextStyle.FULL, Locale.getDefault())
        } ?: "Month"
    }
    val dayLabel = selectedDay?.toString() ?: "Day"

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.weight(1.35f)) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (selectedMonth != null) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = if (selectedMonth != null) cs.onSurface else cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = "Select month",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { monthMenuExpanded = true }
                    .testTag("birthdate_month_selector")
            )
            DropdownMenu(
                expanded = monthMenuExpanded,
                onDismissRequest = { monthMenuExpanded = false },
                modifier = Modifier.heightIn(max = 260.dp)
            ) {
                for (m in 1..12) {
                    val mName = Month.of(m).getDisplayName(TextStyle.FULL, Locale.getDefault())
                    DropdownMenuItem(
                        text = { Text(mName) },
                        onClick = {
                            monthMenuExpanded = false
                            val nextMax = YearMonth.of(2024, m).lengthOfMonth()
                            val clampedDay = (selectedDay ?: 1).coerceAtMost(nextMax)
                            onBirthdateChange(m, clampedDay)
                        }
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(0.85f)) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (selectedDay != null) FontWeight.Bold else FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = if (selectedDay != null) cs.onSurface else cs.onSurfaceVariant,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = "Select day",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { dayMenuExpanded = true }
                    .testTag("birthdate_day_selector")
            )
            DropdownMenu(
                expanded = dayMenuExpanded,
                onDismissRequest = { dayMenuExpanded = false },
                modifier = Modifier.heightIn(max = 260.dp)
            ) {
                for (d in 1..maxDayInMonth) {
                    DropdownMenuItem(
                        text = { Text(d.toString()) },
                        onClick = {
                            dayMenuExpanded = false
                            onBirthdateChange(selectedMonth, d)
                        }
                    )
                }
            }
        }
    }
}
