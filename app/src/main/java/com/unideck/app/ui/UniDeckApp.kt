package com.unideck.app.ui

import android.content.ClipData
import android.content.Intent
import android.os.Build
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.unideck.app.backup.BackupManager
import com.unideck.app.backup.ImportMode
import com.unideck.app.backup.PendingBackupImport
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamType
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.ui.components.ArchivedSemesterBanner
import com.unideck.app.ui.components.ExpressiveFloatingNavBar
import com.unideck.app.ui.components.ExpressiveNavTab
import com.unideck.app.ui.components.ExpressiveNavigationRail
import com.unideck.app.ui.components.IconAnimationType
import com.unideck.app.ui.components.LocalTabActive
import com.unideck.app.ui.components.SemesterEditorDialog
import com.unideck.app.ui.components.UniDeckWordmark
import com.unideck.app.ui.components.expressiveIconTap
import com.unideck.app.ui.screens.AcademicSettingsScreen
import com.unideck.app.ui.screens.AppearanceScreen
import com.unideck.app.ui.screens.AttendanceAnalyticsScreen
import com.unideck.app.ui.screens.AttendanceScreen
import com.unideck.app.ui.screens.BackupSettingsScreen
import com.unideck.app.ui.screens.CourseEditorDialog
import com.unideck.app.ui.screens.GradesScreen
import com.unideck.app.ui.screens.OnboardingScreen
import com.unideck.app.ui.screens.RemindersSettingsScreen
import com.unideck.app.ui.screens.ScoresScreen
import com.unideck.app.ui.screens.SettingsScreen
import com.unideck.app.ui.screens.ShareTimetableScreen
import com.unideck.app.ui.screens.SubjectDetailScreen
import com.unideck.app.ui.screens.TimetableScreen
import com.unideck.app.widget.core.WidgetDestination
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
private data object HomeRoute

@Serializable
private data class SubjectDetailRoute(val courseId: Long)

@Serializable
private data class AttendanceAnalyticsRoute(val courseId: Long)

@Serializable
private data object TimetableRoute

@Serializable
private data object GradesRoute

@Serializable
private data object SettingsRoute

@Serializable
private data object AppearanceRoute

@Serializable
private data object AcademicSettingsRoute

@Serializable
private data object RemindersSettingsRoute

@Serializable
private data object ShareTimetableRoute

@Serializable
private data object BackupSettingsRoute



private val ParallaxSpatialOffsetSpec = spring<IntOffset>(
    dampingRatio = 0.94f,
    stiffness = 420f
)

private val ParallaxSpatialFloatSpec = spring<Float>(
    dampingRatio = 0.94f,
    stiffness = 420f
)

private val ParallaxAlphaTweenSpec = tween<Float>(
    durationMillis = 220,
    easing = FastOutSlowInEasing
)

private val ExpressiveEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    slideInHorizontally(
        initialOffsetX = { fullWidth -> fullWidth },
        animationSpec = ParallaxSpatialOffsetSpec
    ) + fadeIn(
        initialAlpha = 0.85f,
        animationSpec = ParallaxAlphaTweenSpec
    )
}

private val ExpressiveExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    slideOutHorizontally(
        targetOffsetX = { fullWidth -> -(fullWidth * 0.14f).toInt() },
        animationSpec = ParallaxSpatialOffsetSpec
    ) + scaleOut(
        targetScale = 0.94f,
        animationSpec = ParallaxSpatialFloatSpec
    ) + fadeOut(
        targetAlpha = 0.55f,
        animationSpec = ParallaxAlphaTweenSpec
    )
}

private val SettingsPopEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    slideInHorizontally(
        initialOffsetX = { fullWidth -> -(fullWidth * 0.14f).toInt() },
        animationSpec = ParallaxSpatialOffsetSpec
    ) + scaleIn(
        initialScale = 0.94f,
        animationSpec = ParallaxSpatialFloatSpec
    ) + fadeIn(
        initialAlpha = 0.55f,
        animationSpec = ParallaxAlphaTweenSpec
    )
}

private val SettingsPopExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    slideOutHorizontally(
        targetOffsetX = { fullWidth -> fullWidth },
        animationSpec = ParallaxSpatialOffsetSpec
    ) + fadeOut(
        targetAlpha = 0.95f,
        animationSpec = ParallaxAlphaTweenSpec
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UniDeckApp(
    viewModel: UniDeckViewModel,
    initialPreferences: UserPreferences = UserPreferences()
) {
    val splashState by viewModel.splashState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val safeNavigateBack: () -> Unit = remember(navController) {
        {
            if (navController.previousBackStackEntry != null) {
                navController.popBackStack()
            }
        }
    }

    val livePreferences by viewModel.preferences.collectAsStateWithLifecycle()
    val preferences = if (splashState.isThemePreferencesLoaded) livePreferences else initialPreferences
    val semesters by viewModel.semesters.collectAsStateWithLifecycle()
    val activeSemester by viewModel.activeSemester.collectAsStateWithLifecycle()
    val activeCourses by viewModel.activeCourses.collectAsStateWithLifecycle()
    val allCourses by viewModel.allCourses.collectAsStateWithLifecycle()
    val allSchedules by viewModel.allSchedules.collectAsStateWithLifecycle()
    val activeSchedules by viewModel.activeSchedules.collectAsStateWithLifecycle()
    val activeHolidays by viewModel.activeHolidays.collectAsStateWithLifecycle()
    val allLogs by viewModel.allAttendanceLogs.collectAsStateWithLifecycle()
    val allExamDates by viewModel.allExamDates.collectAsStateWithLifecycle()
    val attendanceProjection by viewModel.attendanceProjection.collectAsStateWithLifecycle()
    val scoresProjection by viewModel.scoresProjection.collectAsStateWithLifecycle()
    val savedProfessors by viewModel.savedProfessors.collectAsStateWithLifecycle()
    val isActiveSemesterLocked by viewModel.isActiveSemesterLocked.collectAsStateWithLifecycle()
    val selectedEpochDay by viewModel.selectedEpochDay.collectAsStateWithLifecycle()
    val whatIfGrades by viewModel.whatIfGrades.collectAsStateWithLifecycle()
    val pdfVersion by viewModel.pdfVersion.collectAsStateWithLifecycle()
    val activeTimetablePdfFile by viewModel.activeTimetablePdfFile.collectAsStateWithLifecycle()
    val isBackingUpNow by viewModel.isBackingUpNow.collectAsStateWithLifecycle()
    val pendingBackupImport by viewModel.pendingBackupImport.collectAsStateWithLifecycle()
    val isImportingBackup by viewModel.isImportingBackup.collectAsStateWithLifecycle()
    val detectedOnboardingBackupUri by viewModel.detectedOnboardingBackupUri.collectAsStateWithLifecycle()
    val isSwitchingSemester by viewModel.isSwitchingSemester.collectAsStateWithLifecycle()
    val isSharingSemester by viewModel.isSharingSemester.collectAsStateWithLifecycle()
    val appHaptics = com.unideck.app.ui.components.rememberUniDeckHaptics()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.shareTimetableEvents.collect { export ->
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = BackupManager.MIME_UNIDECK
                putExtra(Intent.EXTRA_STREAM, export.contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "${export.semesterName} Timetable & Courses")
                putExtra(Intent.EXTRA_TITLE, export.fileName)
                clipData = ClipData.newRawUri(export.fileName, export.contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Share ${export.semesterName} Timetable").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching { context.startActivity(chooser) }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collectLatest { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val isBriefAttendanceOrAudit = event.undoAction != SnackbarUndoAction.NONE ||
                event.message == "Log entry deleted" ||
                event.message.startsWith("Log ") ||
                event.message.startsWith("Marked ")
            val effectiveDurationMs = if (isBriefAttendanceOrAudit) {
                (event.durationMs ?: 1100L).coerceAtMost(1100L)
            } else {
                event.durationMs
            }
            val dismissTimer = effectiveDurationMs?.let { timeoutMs ->
                launch {
                    delay(timeoutMs)
                    snackbarHostState.currentSnackbarData?.dismiss()
                }
            }
            val result = try {
                snackbarHostState.showSnackbar(
                    message = event.message,
                    actionLabel = event.actionLabel,
                    withDismissAction = event.actionLabel == null,
                    duration = when {
                        event.preferShortDuration -> SnackbarDuration.Short
                        effectiveDurationMs != null -> SnackbarDuration.Indefinite
                        event.actionLabel != null -> SnackbarDuration.Long
                        else -> SnackbarDuration.Short
                    }
                )
            } finally {
                dismissTimer?.cancel()
            }
            if (result == SnackbarResult.ActionPerformed && event.undoAction != SnackbarUndoAction.NONE) {
                viewModel.performUndo(event.undoAction)
            }
        }
    }

    LaunchedEffect(navController) {
        navController.currentBackStackEntryFlow.collect {
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    // SAF Launchers for Dual .unideck & .json Offline Export and Safe Merge Import
    val exportUniDeckLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BackupManager.MIME_UNIDECK)
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri, formatLabel = ".unideck")
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BackupManager.MIME_JSON)
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri, formatLabel = ".json")
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.handleIncomingBackupUri(uri)
    }

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var attendanceSubTab by rememberSaveable { mutableIntStateOf(preferences.defaultAttendanceTab) }
    LaunchedEffect(selectedTabIndex, attendanceSubTab) {
        snackbarHostState.currentSnackbarData?.dismiss()
    }
    LaunchedEffect(preferences.defaultAttendanceTab) {
        attendanceSubTab = preferences.defaultAttendanceTab
    }

    var isReplayingTutorial by rememberSaveable { mutableStateOf(false) }
    var birthdayCelebrationPulse by remember { mutableIntStateOf(0) }
    var semesterCelebrationPulse by remember { mutableIntStateOf(0) }
    var semesterCompleteBannerName by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.birthdayCelebrationEvents.collect {
            isReplayingTutorial = false
            selectedTabIndex = 0
            attendanceSubTab = 0
            birthdayCelebrationPulse++
            if (navController.currentBackStackEntry != null) {
                runCatching { navController.popBackStack(HomeRoute, inclusive = false) }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.semesterCompleteEvents.collect { semesterName ->
            semesterCompleteBannerName = semesterName
            semesterCelebrationPulse++
        }
    }

    val pendingWidgetDestination by viewModel.widgetDestinationEvents.collectAsStateWithLifecycle()
    val pendingWidgetCourseId by viewModel.widgetCourseIdEvents.collectAsStateWithLifecycle()
    var openExtraClassTrigger by remember { mutableIntStateOf(0) }

    var showAddCourseDialog by remember { mutableStateOf(false) }
    var editingCourse by remember { mutableStateOf<CourseEntity?>(null) }
    var showNewSemesterDialog by remember { mutableStateOf(false) }

    LaunchedEffect(showAddCourseDialog, editingCourse, showNewSemesterDialog) {
        snackbarHostState.currentSnackbarData?.dismiss()
    }

    if (!isActiveSemesterLocked && (showAddCourseDialog || editingCourse != null)) {
        val activeSemExams = remember(allExamDates, activeSemester?.id) {
            val semId = activeSemester?.id
            if (semId == null) emptyList() else allExamDates.filter { it.semesterId == semId }
        }
        val semMidSemStart = activeSemExams
            .firstOrNull { it.examType == ExamType.MID_SEM }
            ?.let { minOf(it.startDateEpochDay, it.endDateEpochDay) }
        val semEndSemStart = activeSemExams
            .firstOrNull { it.examType == ExamType.END_SEM }
            ?.let { minOf(it.startDateEpochDay, it.endDateEpochDay) }
        CourseEditorDialog(
            initialCourse = editingCourse,
            semesterId = activeSemester?.id ?: 0L,
            savedProfessors = savedProfessors,
            defaultMidSemEpochDay = semMidSemStart,
            defaultEndSemEpochDay = semEndSemStart,
            onDismiss = {
                showAddCourseDialog = false
                editingCourse = null
            },
            onSave = { course -> viewModel.saveCourse(course) },
            onDelete = editingCourse?.let { existing ->
                { viewModel.deleteCourse(existing) }
            }
        )
    }

    if (showNewSemesterDialog) {
        SemesterEditorDialog(
            initial = null,
            defaultName = "Sem ${semesters.size + 1}",
            onDismiss = { showNewSemesterDialog = false },
            onSave = { name, start, end ->
                viewModel.addSemester(name, start, end)
                showNewSemesterDialog = false
            }
        )
    }

    when (val pending = pendingBackupImport) {
        is PendingBackupImport.FullBackup -> {
            val semWord = if (pending.semesterCount == 1) "semester" else "semesters"
            val courseWord = if (pending.courseCount == 1) "course" else "courses"
            AlertDialog(
                onDismissRequest = { viewModel.dismissPendingBackupImport() },
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Backup,
                        contentDescription = "Import UniDeck backup",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                title = {
                    Text(
                        text = "Import to UniDeck?",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!pending.displayName.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = pending.displayName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Text(
                            text = "Found ${pending.semesterCount} $semWord and ${pending.courseCount} $courseWord in this backup.",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Merge keeps existing semesters and smartly resolves matching or colliding semester names.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Replace All permanently wipes all current semesters, courses, attendance logs, schedules, exams, and holidays before restoring.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                appHaptics.confirm()
                                viewModel.confirmPendingBackupImport(ImportMode.REPLACE_ALL)
                            },
                            enabled = !isImportingBackup,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("import_dialog_replace_all")
                        ) {
                            Text("Replace All")
                        }
                        Button(
                            onClick = {
                                appHaptics.confirm()
                                viewModel.confirmPendingBackupImport(ImportMode.MERGE)
                            },
                            enabled = !isImportingBackup,
                            modifier = Modifier.testTag("import_dialog_confirm")
                        ) {
                            Text(if (isImportingBackup) "Importing…" else "Merge")
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            appHaptics.tick()
                            viewModel.dismissPendingBackupImport()
                        },
                        enabled = !isImportingBackup,
                        modifier = Modifier.testTag("import_dialog_cancel")
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        is PendingBackupImport.TimetableShare -> {
            val courseWord = if (pending.courseCount == 1) "course" else "courses"
            val slotWord = if (pending.slotCount == 1) "timetable slot" else "timetable slots"
            AlertDialog(
                onDismissRequest = { viewModel.dismissPendingBackupImport() },
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Import shared semester",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                title = {
                    Text(
                        text = "Import Shared Semester?",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = pending.semesterName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        val examSummary = if (pending.examDateCount > 0) {
                            val examWord = if (pending.examDateCount == 1) "exam range" else "exam ranges"
                            ", and ${pending.examDateCount} $examWord"
                        } else {
                            ""
                        }
                        Text(
                            text = "Contains ${pending.courseCount} $courseWord, ${pending.slotCount} $slotWord$examSummary.",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "This will be added as a brand-new semester with fresh local IDs. Existing semesters, attendance logs, marks, and settings will remain untouched.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            appHaptics.confirm()
                            viewModel.confirmPendingBackupImport()
                        },
                        enabled = !isImportingBackup,
                        modifier = Modifier.testTag("import_shared_confirm")
                    ) {
                        Text(if (isImportingBackup) "Importing…" else "Import")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            appHaptics.tick()
                            viewModel.dismissPendingBackupImport()
                        },
                        enabled = !isImportingBackup,
                        modifier = Modifier.testTag("import_shared_cancel")
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        null -> Unit
    }

    val tabs = remember {
        listOf(
            ExpressiveNavTab(
                label = "Attendance",
                selectedIcon = Icons.Filled.CheckCircle,
                unselectedIcon = Icons.Outlined.CheckCircle,
                testTag = "tab_attendance",
                iconAnimationType = IconAnimationType.CHECK_POP
            ),
            ExpressiveNavTab(
                label = "Scores",
                selectedIcon = Icons.Filled.Assessment,
                unselectedIcon = Icons.Outlined.Assessment,
                testTag = "tab_scores",
                iconAnimationType = IconAnimationType.BARS_RISE
            ),
            ExpressiveNavTab(
                label = "Timetable",
                selectedIcon = Icons.Filled.CalendarMonth,
                unselectedIcon = Icons.Outlined.CalendarMonth,
                testTag = "tab_timetable",
                iconAnimationType = IconAnimationType.CLOCK_TICK
            )
        )
    }

    val showOnboarding = !preferences.hasCompletedOnboarding || isReplayingTutorial
    var hasHydrationTimedOut by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(splashState.isReady) {
        if (!splashState.isReady && !hasHydrationTimedOut) {
            delay(2000L)
            hasHydrationTimedOut = true
        }
    }
    val showLoadingScreen = !splashState.isReady && !hasHydrationTimedOut

    // Defer WorkManager, reminders, birthday alarm, and widget refreshes until initial data is ready and first frame renders.
    LaunchedEffect(splashState.isReady) {
        if (splashState.isReady) {
            withFrameNanos { }
            viewModel.scheduleDeferredBackgroundWork()
        }
    }

    val rootStage = when {
        showLoadingScreen -> 0
        showOnboarding -> 1
        else -> 2
    }

    LaunchedEffect(pendingWidgetDestination, rootStage) {
        if (rootStage != 2) return@LaunchedEffect
        val dest = pendingWidgetDestination ?: return@LaunchedEffect
        isReplayingTutorial = false
        if (navController.currentBackStackEntry != null) {
            runCatching { navController.popBackStack(HomeRoute, inclusive = false) }
        }
        when (dest) {
            WidgetDestination.TODAY -> {
                selectedTabIndex = 0
                attendanceSubTab = 0
            }
            WidgetDestination.COURSES -> {
                selectedTabIndex = 0
                attendanceSubTab = 1
            }
            WidgetDestination.SCORES -> {
                selectedTabIndex = 1
            }
            WidgetDestination.TIMETABLE -> {
                selectedTabIndex = 2
            }
            WidgetDestination.ADD_EXTRA_CLASS -> {
                selectedTabIndex = 0
                attendanceSubTab = 0
                openExtraClassTrigger++
            }
            WidgetDestination.SUBJECT_DETAIL -> Unit
            WidgetDestination.ACADEMIC_SETTINGS -> {
                navController.navigate(AcademicSettingsRoute) {
                    launchSingleTop = true
                }
            }
        }
        viewModel.consumeWidgetDestination()
    }

    LaunchedEffect(pendingWidgetCourseId, rootStage) {
        if (rootStage != 2) return@LaunchedEffect
        val courseId = pendingWidgetCourseId ?: return@LaunchedEffect
        isReplayingTutorial = false
        if (navController.currentBackStackEntry != null) {
            runCatching { navController.popBackStack(HomeRoute, inclusive = false) }
        }
        selectedTabIndex = 0
        navController.navigate(SubjectDetailRoute(courseId)) {
            launchSingleTop = true
        }
        viewModel.consumeWidgetCourseId()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(
            targetState = rootStage,
            animationSpec = tween(durationMillis = 135, easing = FastOutSlowInEasing),
            label = "app_root_crossfade"
        ) { stage ->
            when (stage) {
                0 -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .testTag("expressive_loading_indicator"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ContainedLoadingIndicator(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                indicatorColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(56.dp)
                            )
                            UniDeckWordmark(fontSize = 28.sp)
                        }
                    }
                }
                1 -> {
                    LaunchedEffect(Unit) {
                        viewModel.refreshDetectedOnboardingBackup()
                    }
                    // Completely decoupled from main NavHost/tabs: zero recomposition or memory overhead once dismissed
                    OnboardingScreen(
                        preferences = preferences,
                        initialSemester = activeSemester,
                        isReplay = isReplayingTutorial,
                        detectedBackupUri = detectedOnboardingBackupUri,
                        onRestoreDetectedBackup = { uri ->
                            viewModel.importBackup(uri)
                        },
                        onSaveUserName = { name ->
                            viewModel.saveUserProfile(name, null, null, showConfirmation = false)
                        },
                        onSelectCompanion = viewModel::setSelectedCompanion,
                        onSetCompanionEnabled = viewModel::setCompanionEnabled,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetAccentKey = viewModel::setAccentKey,
                        onSetDynamicMonet = viewModel::setDynamicMonet,
                        onSetPaletteStyle = viewModel::setPaletteStyle,
                        onSetFontFamily = viewModel::setFontFamily,
                        onSetReminderLeadMinutes = viewModel::setReminderLeadMinutes,
                        onSetLiveClassNotificationEnabled = viewModel::setLiveClassNotificationEnabled,
                        onAutoBackupFolderSelected = viewModel::onAutoBackupFolderSelected,
                        onImportBackupClick = { importBackupLauncher.launch(arrayOf("*/*")) },
                        onCompleteSetup = { semName, startEpoch, endEpoch, minAtt, courseName, courseCode, initialStatus ->
                            viewModel.completeOnboardingSetup(
                                semesterName = semName,
                                startEpochDay = startEpoch,
                                endEpochDay = endEpoch,
                                minAttendancePercent = minAtt,
                                courseName = courseName,
                                courseCode = courseCode,
                                initialStatus = initialStatus
                            )
                            isReplayingTutorial = false
                        },
                        onFinishReplay = {
                            isReplayingTutorial = false
                            if (!preferences.hasCompletedOnboarding) {
                                viewModel.completeOnboarding()
                            }
                        }
                    )
                }
                else -> {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                        enterTransition = ExpressiveEnterTransition,
                        exitTransition = ExpressiveExitTransition,
                        popEnterTransition = SettingsPopEnterTransition,
                        popExitTransition = SettingsPopExitTransition
                    ) {
            composable<HomeRoute> {
                val haptics = com.unideck.app.ui.components.rememberUniDeckHaptics()
                ParallaxParentBackdrop {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWideScreen = maxWidth >= 600.dp

                    Scaffold(
                        snackbarHost = {
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier.padding(
                                    bottom = if (selectedTabIndex == 1 || isWideScreen) 8.dp else 76.dp
                                )
                            )
                        },
                        topBar = {
                            TopAppBar(
                                title = { UniDeckWordmark() },
                                actions = {
                                    // Right-aligned borderless tonal Semester Switcher Pill
                                    var menuExpanded by remember { mutableStateOf(false) }
                                    val semesterSwitcherInteraction = remember { MutableInteractionSource() }
                                    Box {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable(
                                                    interactionSource = semesterSwitcherInteraction,
                                                    indication = LocalIndication.current
                                                ) {
                                                    haptics.tick()
                                                    menuExpanded = true
                                                }
                                                .testTag("semester_switcher_pill")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = activeSemester?.name ?: "Sem 1",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Icon(
                                                    imageVector = Icons.Filled.ExpandMore,
                                                    contentDescription = "Switch Semester",
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .expressiveIconTap(
                                                            type = IconAnimationType.FOLDER_OPEN,
                                                            interactionSource = semesterSwitcherInteraction
                                                        ),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false }
                                        ) {
                                            semesters.forEach { sem ->
                                                val isArchived = UniDeckViewModel.isSemesterArchived(
                                                    sem,
                                                    preferences.completedSemesterIds
                                                )
                                                val isSelected = sem.id == activeSemester?.id
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = if (isArchived) "${sem.name} (Archived)" else sem.name,
                                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    },
                                                    onClick = {
                                                        haptics.tick()
                                                        menuExpanded = false
                                                        viewModel.switchSemester(sem.id)
                                                    }
                                                )
                                            }
                                            HorizontalDivider()
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        "+ New Semester",
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                },
                                                onClick = {
                                                    haptics.tick()
                                                    menuExpanded = false
                                                    showNewSemesterDialog = true
                                                }
                                            )
                                        }
                                    }

                                    var gradesTapCount by remember { mutableIntStateOf(0) }
                                    val gradesInteractionSource = remember { MutableInteractionSource() }

                                    IconButton(
                                        onClick = {
                                            haptics.tick()
                                            gradesTapCount += 1
                                            navController.navigate(GradesRoute) {
                                                launchSingleTop = true
                                            }
                                        },
                                        interactionSource = gradesInteractionSource,
                                        modifier = Modifier.testTag("top_bar_grades_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.School,
                                            contentDescription = "Grades & SGPA",
                                            modifier = Modifier.expressiveIconTap(
                                                type = IconAnimationType.CAP_TOSS,
                                                interactionSource = gradesInteractionSource,
                                                tapTrigger = gradesTapCount
                                            )
                                        )
                                    }

                                    var settingsTapCount by remember { mutableIntStateOf(0) }
                                    val settingsInteractionSource = remember { MutableInteractionSource() }

                                    IconButton(
                                        onClick = {
                                            haptics.tick()
                                            settingsTapCount += 1
                                            navController.navigate(SettingsRoute) {
                                                launchSingleTop = true
                                            }
                                        },
                                        interactionSource = settingsInteractionSource,
                                        modifier = Modifier.testTag("top_bar_settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Settings,
                                            contentDescription = "Settings",
                                            modifier = Modifier.expressiveIconTap(
                                                type = IconAnimationType.GEAR_SPIN,
                                                interactionSource = settingsInteractionSource,
                                                tapTrigger = settingsTapCount
                                            )
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background
                                )
                            )
                        },
                        bottomBar = {
                            if (!isWideScreen) {
                                ExpressiveFloatingNavBar(
                                    tabs = tabs,
                                    selectedIndex = selectedTabIndex,
                                    onSelect = { selectedTabIndex = it }
                                )
                            }
                        }
                    ) { innerPadding ->
                        val layoutDirection = LocalLayoutDirection.current
                        val floatingNavBottomInset = if (isWideScreen) 0.dp else innerPadding.calculateBottomPadding()
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = innerPadding.calculateStartPadding(layoutDirection),
                                    top = innerPadding.calculateTopPadding(),
                                    end = innerPadding.calculateEndPadding(layoutDirection),
                                    bottom = if (isWideScreen) innerPadding.calculateBottomPadding() else 0.dp
                                )
                        ) {
                            if (isWideScreen) {
                                ExpressiveNavigationRail(
                                    tabs = tabs,
                                    selectedIndex = selectedTabIndex,
                                    onSelect = { selectedTabIndex = it }
                                )
                            }

                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 720.dp)
                                ) {
                                    if (isActiveSemesterLocked) {
                                        ArchivedSemesterBanner(
                                            onUnlock = viewModel::unlockActiveArchivedSemester,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                        )
                                    }

                                    // Lazy-mount off-screen root tabs on first visit and keep them alive afterward
                                    // for 0ms instant tab switching without loading all 3 tabs on Frame 1.
                                    var prewarmScoresTab by rememberSaveable { mutableStateOf(selectedTabIndex == 1) }
                                    var prewarmTimetableTab by rememberSaveable { mutableStateOf(selectedTabIndex == 2) }

                                    LaunchedEffect(selectedTabIndex) {
                                        if (selectedTabIndex == 1) prewarmScoresTab = true
                                        if (selectedTabIndex == 2) prewarmTimetableTab = true
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    ) {
                                        RootTabLayer(
                                            tabIndex = 0,
                                            isActive = selectedTabIndex == 0
                                        ) {
                                            AttendanceScreen(
                                                activeSemester = activeSemester,
                                                courses = activeCourses,
                                                projection = attendanceProjection,
                                                selectedEpochDay = selectedEpochDay,
                                                selectedSubTab = attendanceSubTab,
                                                preferences = preferences,
                                                isReadOnly = isActiveSemesterLocked,
                                                onSelectSubTab = { attendanceSubTab = it },
                                                openExtraClassTrigger = openExtraClassTrigger,
                                                onSelectDate = viewModel::selectDate,
                                                onJumpToToday = viewModel::jumpToToday,
                                                onMarkJumpToTodayTutorialSeen = viewModel::markJumpToTodayTutorialSeen,
                                                onMarkScheduledClass = viewModel::markScheduledClass,
                                                onMarkTimelineItem = viewModel::markTimelineItem,
                                                onBulkMarkDay = viewModel::bulkMarkSelectedDay,
                                                onSaveClassNote = viewModel::saveClassNote,
                                                onUpdateHolidayName = viewModel::updateSelectedDayHolidayName,
                                                onClearHoliday = viewModel::clearSelectedDayHoliday,
                                                onSaveHolidayRange = viewModel::saveHolidayOrVacation,
                                                onClearHolidayRange = viewModel::clearHolidayRange,
                                                onSetWeekendDaySwap = viewModel::setWeekendDaySwap,
                                                onLogManualAttendance = { course, status, comp ->
                                                    viewModel.logManualAttendance(course, status, comp)
                                                },
                                                onAddExtraClass = { course, status, comp, startTime, endTime, note ->
                                                    viewModel.logExtraClass(course, status, comp, startTime, endTime, note)
                                                },
                                                onCreateExtraClass = { c, comp, start, end, note ->
                                                    viewModel.createExtraClass(c, comp, start, end, note)
                                                },
                                                onDeleteExtraClass = viewModel::deleteExtraClass,
                                                onOpenCourseDetail = { courseId ->
                                                    navController.navigate(SubjectDetailRoute(courseId)) {
                                                        launchSingleTop = true
                                                    }
                                                },
                                                onOpenAddCourse = { showAddCourseDialog = true },
                                                onEditCourse = { editingCourse = it },
                                                onOpenTimetable = { selectedTabIndex = 2 },
                                                onImportBackup = {
                                                    importBackupLauncher.launch(BackupManager.IMPORT_MIME_TYPES)
                                                },
                                                onUpdateNotes = viewModel::setAcademicNotes,
                                                onUpdateTasks = viewModel::setAcademicTasks,
                                                onUpdateMilestones = viewModel::setAcademicMilestones,
                                                onSaveExamDate = viewModel::saveExamDate,
                                                onDeleteExamDate = viewModel::deleteExamDate,
                                                birthdayCelebrationPulse = birthdayCelebrationPulse,
                                                semesterCompleteBannerName = semesterCompleteBannerName,
                                                semesterCelebrationPulse = semesterCelebrationPulse,
                                                onDismissSemesterCompleteBanner = { semesterCompleteBannerName = null },
                                                schedules = activeSchedules,
                                                allLogs = allLogs,
                                                holidays = activeHolidays,
                                                isScreenActive = selectedTabIndex == 0,
                                                bottomBarInset = floatingNavBottomInset
                                            )
                                        }

                                        if (prewarmScoresTab) {
                                            RootTabLayer(
                                                tabIndex = 1,
                                                isActive = selectedTabIndex == 1
                                            ) {
                                                ScoresScreen(
                                                    courses = activeCourses,
                                                    preferences = preferences,
                                                    projection = scoresProjection,
                                                    isReadOnly = isActiveSemesterLocked,
                                                    onUpdateCourse = viewModel::saveCourse,
                                                    onSetCourseGradingConfig = viewModel::setCourseGradingConfig,
                                                    onSetTheoryComponents = viewModel::setTheoryComponents,
                                                    onSetLabComponents = viewModel::setLabComponents,
                                                    onSaveCourseScheme = viewModel::saveCourseCustomScheme,
                                                    onResetCourseScheme = viewModel::resetCourseCustomScheme,
                                                    onOpenAddCourse = { showAddCourseDialog = true },
                                                    onOpenGrades = {
                                                        navController.navigate(GradesRoute) {
                                                            launchSingleTop = true
                                                        }
                                                    },
                                                    bottomBarInset = floatingNavBottomInset
                                                )
                                            }
                                        }

                                        if (prewarmTimetableTab) {
                                            RootTabLayer(
                                                tabIndex = 2,
                                                isActive = selectedTabIndex == 2
                                            ) {
                                                TimetableScreen(
                                                    semesterId = activeSemester?.id ?: 0L,
                                                    semesterName = activeSemester?.name ?: "Sem 1",
                                                    courses = activeCourses,
                                                    schedules = activeSchedules,
                                                    savedProfessors = savedProfessors,
                                                    preferences = preferences,
                                                    pdfFile = activeTimetablePdfFile,
                                                    pdfVersion = pdfVersion,
                                                    isReadOnly = isActiveSemesterLocked,
                                                    isEmbeddedInHome = true,
                                                    bottomBarInset = floatingNavBottomInset,
                                                    onUnlockArchived = viewModel::unlockActiveArchivedSemester,
                                                    onBack = { selectedTabIndex = 0 },
                                                    onSaveSchedule = viewModel::saveSchedule,
                                                    onDeleteSchedule = viewModel::deleteSchedule,
                                                    onUpdateCourseProfessor = viewModel::updateCourseProfessorIfChanged,
                                                    onImportPdf = viewModel::importTimetablePdf,
                                                    onRemovePdf = viewModel::removeTimetablePdf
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
            }

            composable<GradesRoute>(
                enterTransition = ExpressiveEnterTransition,
                exitTransition = ExpressiveExitTransition,
                popEnterTransition = SettingsPopEnterTransition,
                popExitTransition = SettingsPopExitTransition
            ) {
                PredictiveBackSurface(onBack = safeNavigateBack) {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            GradesScreen(
                                semesters = semesters,
                                activeSemester = activeSemester,
                                activeCourses = activeCourses,
                                allCourses = allCourses,
                                allLogs = allLogs,
                                preferences = preferences,
                                whatIfGrades = whatIfGrades,
                                isReadOnly = isActiveSemesterLocked,
                                onSetWhatIfGrade = viewModel::setWhatIfGrade,
                                onResetWhatIf = viewModel::resetWhatIf,
                                onSwitchSemester = viewModel::switchSemester,
                                onOpenAddCourse = { showAddCourseDialog = true },
                                onBack = safeNavigateBack,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 720.dp)
                            )
                        }
                    }
                }
            }

            composable<SubjectDetailRoute>(
                enterTransition = ExpressiveEnterTransition,
                exitTransition = ExpressiveExitTransition,
                popEnterTransition = SettingsPopEnterTransition,
                popExitTransition = SettingsPopExitTransition
            ) { entry ->
                val route = entry.toRoute<SubjectDetailRoute>()
                val course = allCourses.firstOrNull { it.id == route.courseId }
                val parentSemester = semesters.firstOrNull { it.id == course?.semesterId }
                val courseExamDates = remember(allExamDates, parentSemester?.id) {
                    val semId = parentSemester?.id
                    if (semId == null) emptyList() else allExamDates.filter { it.semesterId == semId }
                }
                PredictiveBackSurface(onBack = safeNavigateBack) {
                    SubjectDetailScreen(
                        course = course,
                        semester = parentSemester,
                        schedules = activeSchedules,
                        logs = allLogs,
                        examDates = courseExamDates,
                        preferences = preferences,
                        snackbarHostState = snackbarHostState,
                        isReadOnly = isActiveSemesterLocked,
                        onUnlockArchived = viewModel::unlockActiveArchivedSemester,
                        onBack = safeNavigateBack,
                        onEditCourse = { editingCourse = it },
                        onOpenAnalytics = { cid ->
                            navController.navigate(AttendanceAnalyticsRoute(cid)) {
                                launchSingleTop = true
                            }
                        },
                        onLogManualAttendance = { c, status, comp ->
                            viewModel.logManualAttendance(c, status, comp)
                        },
                        onUpdateLogStatus = viewModel::updateAttendanceLogStatus,
                        onDeleteLog = viewModel::deleteAttendanceLog
                    )
                }
            }

            composable<AttendanceAnalyticsRoute>(
                enterTransition = ExpressiveEnterTransition,
                exitTransition = ExpressiveExitTransition,
                popEnterTransition = SettingsPopEnterTransition,
                popExitTransition = SettingsPopExitTransition
            ) { entry ->
                val route = entry.toRoute<AttendanceAnalyticsRoute>()
                val course = allCourses.firstOrNull { it.id == route.courseId }
                PredictiveBackSurface(onBack = safeNavigateBack) {
                    AttendanceAnalyticsScreen(
                        course = course,
                        logs = allLogs,
                        preferences = preferences,
                        onBack = safeNavigateBack
                    )
                }
            }

            composable<TimetableRoute>(
                enterTransition = ExpressiveEnterTransition,
                exitTransition = ExpressiveExitTransition,
                popEnterTransition = SettingsPopEnterTransition,
                popExitTransition = SettingsPopExitTransition
            ) {
                PredictiveBackSurface(onBack = safeNavigateBack) {
                    TimetableScreen(
                        semesterId = activeSemester?.id ?: 0L,
                        semesterName = activeSemester?.name ?: "Sem 1",
                        courses = activeCourses,
                        schedules = activeSchedules,
                        savedProfessors = savedProfessors,
                        preferences = preferences,
                        pdfFile = activeTimetablePdfFile,
                        pdfVersion = pdfVersion,
                        isReadOnly = isActiveSemesterLocked,
                        snackbarHostState = snackbarHostState,
                        onUnlockArchived = viewModel::unlockActiveArchivedSemester,
                        onBack = safeNavigateBack,
                        onSaveSchedule = viewModel::saveSchedule,
                        onDeleteSchedule = viewModel::deleteSchedule,
                        onUpdateCourseProfessor = viewModel::updateCourseProfessorIfChanged,
                        onImportPdf = viewModel::importTimetablePdf,
                        onRemovePdf = viewModel::removeTimetablePdf
                    )
                }
            }

            composable<SettingsRoute>(
                enterTransition = ExpressiveEnterTransition,
                exitTransition = ExpressiveExitTransition,
                popEnterTransition = SettingsPopEnterTransition,
                popExitTransition = SettingsPopExitTransition
            ) {
                PredictiveBackSurface(onBack = safeNavigateBack) {
                    SettingsScreen(
                        preferences = preferences,
                        semesterCount = semesters.size,
                        onBack = safeNavigateBack,
                        onOpenAppearance = {
                            navController.navigate(AppearanceRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenAcademic = {
                            navController.navigate(AcademicSettingsRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenReminders = {
                            navController.navigate(RemindersSettingsRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenShareTimetable = {
                            navController.navigate(ShareTimetableRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenBackup = {
                            navController.navigate(BackupSettingsRoute) {
                                launchSingleTop = true
                            }
                        },
                        onSaveUserProfile = { name, month, day ->
                            viewModel.saveUserProfile(name, month, day, showConfirmation = true)
                        },
                        onReplayTutorial = {
                            isReplayingTutorial = true
                        }
                    )
                }
            }

            composable<AppearanceRoute>(
                enterTransition = ExpressiveEnterTransition,
                exitTransition = ExpressiveExitTransition,
                popEnterTransition = SettingsPopEnterTransition,
                popExitTransition = SettingsPopExitTransition
            ) {
                PredictiveBackSurface(onBack = safeNavigateBack) {
                    AppearanceScreen(
                        preferences = preferences,
                        onBack = safeNavigateBack,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetPitchBlack = viewModel::setPitchBlack,
                        onSetDynamicMonet = viewModel::setDynamicMonet,
                        onSetAccentKey = viewModel::setAccentKey,
                        onSetCutCorners = viewModel::setCutCorners,
                        onSetPaletteStyle = viewModel::setPaletteStyle,
                        onSelectAppIcon = viewModel::selectAppIcon,
                        onSetUseSystemFont = viewModel::setUseSystemFont,
                        onSetDefaultAttendanceTab = viewModel::setDefaultAttendanceTab,
                        onSetHapticsEnabled = viewModel::setHapticsEnabled,
                        onSetFontFamily = viewModel::setFontFamily,
                        onSetCompanionEnabled = viewModel::setCompanionEnabled,
                        onSetSelectedCompanion = viewModel::setSelectedCompanion
                    )
                }
            }

            composable<AcademicSettingsRoute>(
                enterTransition = ExpressiveEnterTransition,
                exitTransition = ExpressiveExitTransition,
                popEnterTransition = SettingsPopEnterTransition,
                popExitTransition = SettingsPopExitTransition
            ) {
                PredictiveBackSurface(onBack = safeNavigateBack) {
                    AcademicSettingsScreen(
                        preferences = preferences,
                        semesters = semesters,
                        allExamDates = allExamDates,
                        allCourses = allCourses,
                        onBack = safeNavigateBack,
                        onSetMinAttendance = viewModel::setMinAttendanceThreshold,
                        onSetGradeCutoffs = viewModel::setGradeCutoffs,
                        onAddSemester = viewModel::addSemester,
                        onUpdateSemester = viewModel::updateSemester,
                        onSwitchSemester = viewModel::switchSemester,
                        onToggleSemesterCompleted = viewModel::toggleSemesterCompleted,
                        onDeleteSemester = viewModel::deleteSemester,
                        onSaveExamDate = viewModel::saveExamDate,
                        onDeleteExamDate = viewModel::deleteExamDate,
                        onSaveUserProfile = { name, month, day ->
                            viewModel.saveUserProfile(name, month, day, showConfirmation = true)
                        },
                        onSetTheoryComponents = viewModel::setTheoryComponents,
                        onSetLabComponents = viewModel::setLabComponents
                    )
                }
            }

            composable<RemindersSettingsRoute>(
                enterTransition = ExpressiveEnterTransition,
                exitTransition = ExpressiveExitTransition,
                popEnterTransition = SettingsPopEnterTransition,
                popExitTransition = SettingsPopExitTransition
            ) {
                PredictiveBackSurface(onBack = safeNavigateBack) {
                    RemindersSettingsScreen(
                        preferences = preferences,
                        onBack = safeNavigateBack,
                        onSetReminderLeadMinutes = viewModel::setReminderLeadMinutes,
                        onSetUse24Hour = viewModel::setUse24HourFormat,
                        onSetLiveClassNotificationEnabled = viewModel::setLiveClassNotificationEnabled
                    )
                }
            }

            composable<ShareTimetableRoute>(
                enterTransition = ExpressiveEnterTransition,
                exitTransition = ExpressiveExitTransition,
                popEnterTransition = SettingsPopEnterTransition,
                popExitTransition = SettingsPopExitTransition
            ) {
                PredictiveBackSurface(onBack = safeNavigateBack) {
                    ShareTimetableScreen(
                        semesters = semesters,
                        activeSemesterId = activeSemester?.id,
                        allCourses = allCourses,
                        allSchedules = allSchedules,
                        isSharingSemester = isSharingSemester,
                        snackbarHostState = snackbarHostState,
                        onBack = safeNavigateBack,
                        onShareSemesters = { ids ->
                            viewModel.shareTimetableForSemesters(ids)
                        }
                    )
                }
            }

            composable<BackupSettingsRoute>(
                enterTransition = ExpressiveEnterTransition,
                exitTransition = ExpressiveExitTransition,
                popEnterTransition = SettingsPopEnterTransition,
                popExitTransition = SettingsPopExitTransition
            ) {
                PredictiveBackSurface(onBack = safeNavigateBack) {
                    BackupSettingsScreen(
                        preferences = preferences,
                        isBackingUpNow = isBackingUpNow,
                        snackbarHostState = snackbarHostState,
                        onBack = safeNavigateBack,
                        onSetAutoBackupEnabled = viewModel::setAutoBackupEnabled,
                        onAutoBackupFolderSelected = viewModel::onAutoBackupFolderSelected,
                        onRunAutoBackupNow = viewModel::runAutoBackupNow,
                        onExportUniDeck = {
                            exportUniDeckLauncher.launch(
                                BackupManager.manualBackupFileName(extension = BackupManager.EXTENSION_UNIDECK)
                            )
                        },
                        onExportJson = {
                            exportJsonLauncher.launch(
                                BackupManager.manualBackupFileName(extension = BackupManager.EXTENSION_JSON)
                            )
                        },
                        onImportBackup = {
                            importBackupLauncher.launch(BackupManager.IMPORT_MIME_TYPES)
                        }
                    )
                }
            }
            }
                }
            }
        }

        if (splashState.isReady && (isImportingBackup || isSwitchingSemester)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.25f))
                    .zIndex(10f)
                    .testTag("expressive_refresh_indicator"),
                contentAlignment = Alignment.Center
            ) {
                ContainedLoadingIndicator(modifier = Modifier.size(48.dp))
            }
        }
    }
}

@Composable
private fun AnimatedContentScope.ParallaxParentBackdrop(
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val blurRadius by transition.animateDp(
        transitionSpec = { tween(durationMillis = 220, easing = FastOutSlowInEasing) },
        label = "parent_parallax_blur"
    ) { state ->
        if (state == EnterExitState.Visible) 0.dp else 10.dp
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .then(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadius > 0.5.dp) {
                    Modifier.blur(blurRadius)
                } else {
                    Modifier
                }
            )
    ) {
        content()
    }
}

@Composable
private fun AnimatedContentScope.PredictiveBackSurface(
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    val backProgress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    val cs = MaterialTheme.colorScheme

    val transitionCorner by transition.animateDp(
        transitionSpec = { spring(dampingRatio = 0.94f, stiffness = 420f) },
        label = "card_transition_corner"
    ) { state ->
        if (state == EnterExitState.Visible) 0.dp else 28.dp
    }

    PredictiveBackHandler { progressFlow ->
        try {
            progressFlow.collect { event ->
                swipeEdge = event.swipeEdge
                backProgress.snapTo(event.progress.coerceIn(0f, 1f))
            }
            onBack()
        } catch (e: CancellationException) {
            backProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessHigh
                )
            )
        }
    }

    val p = backProgress.value
    val gestureCorner = (p * 28f).dp
    val cornerRadius = if (gestureCorner > transitionCorner) gestureCorner else transitionCorner
    val scale = 1f - (p * 0.08f)
    val edgeSign = if (swipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
    val showBorder = cornerRadius > 0.5.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = edgeSign * p * 18.dp.toPx()
                shape = RoundedCornerShape(cornerRadius)
                clip = showBorder
            }
            .background(cs.background)
            .then(
                if (showBorder) {
                    Modifier.border(
                        width = 1.dp,
                        color = cs.outlineVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(cornerRadius)
                    )
                } else {
                    Modifier
                }
            )
    ) {
        content()
    }
}

/**
 * Keeps all 3 root tabs composed and laid out in a Box simultaneously.
 * Switching tabs updates only graphicsLayer alpha and zIndex — zero composition teardown,
 * zero layout rebuild, zero blank-frame flashes (0ms instant switch), and preserved scroll state.
 * The active layer absorbs unhandled touches on PointerEventPass.Final so hidden tabs never intercept input.
 */
@Composable
private fun RootTabLayer(
    tabIndex: Int,
    isActive: Boolean,
    content: @Composable () -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.background
    key(tabIndex) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(if (isActive) 1f else 0f)
                .graphicsLayer {
                    alpha = if (isActive) 1f else 0f
                }
                .background(bgColor)
                .pointerInput(isActive) {
                    if (isActive) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Final)
                            }
                        }
                    }
                }
        ) {
            CompositionLocalProvider(LocalTabActive provides isActive) {
                content()
            }
        }
    }
}
