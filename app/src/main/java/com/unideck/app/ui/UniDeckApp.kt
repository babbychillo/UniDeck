package com.unideck.app.ui

import android.content.ClipData
import android.content.Intent
import android.os.Build
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.LocalOwnersProvider
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.createGraph
import androidx.navigation.toRoute
import com.unideck.app.backup.BackupManager
import com.unideck.app.backup.ImportMode
import com.unideck.app.backup.PendingBackupImport
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamType
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.ui.components.ArchivedSemesterBanner
import com.unideck.app.ui.components.DockedBoomFabButton
import com.unideck.app.ui.components.ExpressiveFloatingNavBar
import com.unideck.app.ui.components.ExpressiveNavTab
import com.unideck.app.ui.components.ExpressiveNavigationRail
import com.unideck.app.ui.components.IconAnimationType
import com.unideck.app.ui.components.LocalDragBackExclusions
import com.unideck.app.ui.components.LocalTabActive
import com.unideck.app.ui.components.ImportViaAiSheet
import com.unideck.app.ui.components.SemesterEditorDialog
import com.unideck.app.ui.components.TimetableImportPreviewSheet
import com.unideck.app.ui.components.UniDeckWordmark
import com.unideck.app.ui.components.expressiveIconTap
import com.unideck.app.ui.components.predictiveDragBack
import com.unideck.app.ui.components.rememberDragBackExclusions
import com.unideck.app.ui.components.rememberIsImeVisible
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.screens.AcademicSettingsScreen
import com.unideck.app.ui.screens.AppearanceScreen
import com.unideck.app.ui.screens.ArchivedSemesterCoursesScreen
import com.unideck.app.ui.screens.AttendanceAnalyticsScreen
import com.unideck.app.ui.screens.AttendanceScreen
import com.unideck.app.ui.screens.BackupSettingsScreen
import com.unideck.app.ui.screens.CourseEditorDialog
import com.unideck.app.ui.screens.GradesScreen
import com.unideck.app.ui.screens.ManageSemestersScreen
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.sin

@Serializable
private data object HomeRoute

@Serializable
private data class ArchivedSemesterCoursesRoute(val semesterId: Long)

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
private data object ManageSemestersRoute

@Serializable
private data object RemindersSettingsRoute

@Serializable
private data object ShareTimetableRoute

@Serializable
private data object BackupSettingsRoute

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UniDeckApp(
    viewModel: UniDeckViewModel,
    initialPreferences: UserPreferences = UserPreferences()
) {
    val splashState by viewModel.splashState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val lifecycleOwner = LocalLifecycleOwner.current
    val viewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current) {
        "UniDeckApp requires a ViewModelStoreOwner"
    }
    remember(navController, lifecycleOwner, viewModelStoreOwner) {
        navController.setLifecycleOwner(lifecycleOwner)
        navController.setViewModelStore(viewModelStoreOwner.viewModelStore)
        true
    }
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
    val liveSemester by viewModel.liveSemester.collectAsStateWithLifecycle()
    val activeSemester by viewModel.activeSemester.collectAsStateWithLifecycle()
    val activeCourses by viewModel.activeCourses.collectAsStateWithLifecycle()
    val allCourses by viewModel.allCourses.collectAsStateWithLifecycle()
    val allSchedules by viewModel.allSchedules.collectAsStateWithLifecycle()
    val activeSchedules by viewModel.activeSchedules.collectAsStateWithLifecycle()
    val canUndoSelectedDay by viewModel.canUndoSelectedDay.collectAsStateWithLifecycle()
    val activeHolidays by viewModel.activeHolidays.collectAsStateWithLifecycle()
    val allLogs by viewModel.allAttendanceLogs.collectAsStateWithLifecycle()
    val allExamPapers by viewModel.allExamPapers.collectAsStateWithLifecycle()
    val allExamDates by viewModel.allExamDates.collectAsStateWithLifecycle()
    val attendanceProjection by viewModel.attendanceProjection.collectAsStateWithLifecycle()
    val scoresProjection by viewModel.scoresProjection.collectAsStateWithLifecycle()
    val savedProfessors by viewModel.savedProfessors.collectAsStateWithLifecycle()
    val isActiveSemesterArchived by viewModel.isActiveSemesterArchived.collectAsStateWithLifecycle()
    val isActiveSemesterLocked by viewModel.isActiveSemesterLocked.collectAsStateWithLifecycle()
    val unlockedArchivedSemesterIds by viewModel.unlockedArchivedSemesterIds.collectAsStateWithLifecycle()
    val waybackSemesterId by viewModel.waybackSemesterId.collectAsStateWithLifecycle()
    val waybackSelectedEpochDay by viewModel.waybackSelectedEpochDay.collectAsStateWithLifecycle()
    val selectedEpochDay by viewModel.selectedEpochDay.collectAsStateWithLifecycle()
    val whatIfGrades by viewModel.whatIfGrades.collectAsStateWithLifecycle()
    val pdfVersion by viewModel.pdfVersion.collectAsStateWithLifecycle()
    val activeTimetablePdfFile by viewModel.activeTimetablePdfFile.collectAsStateWithLifecycle()
    val imageVersion by viewModel.imageVersion.collectAsStateWithLifecycle()
    val activeTimetableImageFile by viewModel.activeTimetableImageFile.collectAsStateWithLifecycle()
    val isBackingUpNow by viewModel.isBackingUpNow.collectAsStateWithLifecycle()
    val pendingBackupImport by viewModel.pendingBackupImport.collectAsStateWithLifecycle()
    val isImportingBackup by viewModel.isImportingBackup.collectAsStateWithLifecycle()
    val detectedOnboardingBackupUri by viewModel.detectedOnboardingBackupUri.collectAsStateWithLifecycle()
    val isSwitchingSemester by viewModel.isSwitchingSemester.collectAsStateWithLifecycle()
    val isSharingSemester by viewModel.isSharingSemester.collectAsStateWithLifecycle()
    val pendingTimetableImport by viewModel.pendingTimetableImport.collectAsStateWithLifecycle()
    val isCommittingTimetableImport by viewModel.isCommittingTimetableImport.collectAsStateWithLifecycle()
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
    var pendingManualExportIncludeMedia by remember { mutableStateOf(false) }
    val exportUniDeckLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BackupManager.MIME_UNIDECK)
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(
                uri = uri,
                formatLabel = ".unideck",
                includeMedia = pendingManualExportIncludeMedia
            )
        }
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
    var isAttendanceFabMenuExpanded by remember { mutableStateOf(false) }
    var isAttendanceFabVisible by remember { mutableStateOf(true) }
    var isTimetableFabVisible by remember { mutableStateOf(true) }
    var canAddTimetableSlot by remember { mutableStateOf(false) }
    var addTimetableSlotTrigger by remember { mutableIntStateOf(0) }
    var isTabSwitchingForFab by remember { mutableStateOf(false) }
    var hasRenderedInitialTab by remember { mutableStateOf(false) }

    var showAddCourseDialog by remember { mutableStateOf(false) }
    var editingCourse by remember { mutableStateOf<CourseEntity?>(null) }
    var showNewSemesterDialog by remember { mutableStateOf(false) }
    var showImportViaAiSheet by rememberSaveable { mutableStateOf(false) }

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
            semesterId = editingCourse?.semesterId ?: activeSemester?.id ?: 0L,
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
            existingSemesters = semesters,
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
                        if (pending.attachmentCount > 0) {
                            val fileWord = if (pending.attachmentCount == 1) "file" else "files"
                            Text(
                                text = "Includes ${pending.attachmentCount} bundled timetable/PYQ $fileWord.",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (isImportingBackup) {
                            androidx.compose.material3.LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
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
                            ", ${pending.examDateCount} $examWord"
                        } else {
                            ""
                        }
                        val holidaySummary = if (pending.holidayCount > 0) {
                            val holidayWord = if (pending.holidayCount == 1) "holiday" else "holidays"
                            ", ${pending.holidayCount} $holidayWord"
                        } else {
                            ""
                        }
                        val syllabusSummary = if (pending.syllabusCount > 0) {
                            val syllabusWord = if (pending.syllabusCount == 1) "course syllabus" else "course syllabi"
                            ", and ${pending.syllabusCount} $syllabusWord"
                        } else {
                            ""
                        }
                        val examPaperSummary = if (pending.examPaperCount > 0) {
                            val paperWord = if (pending.examPaperCount == 1) "exam paper" else "exam papers"
                            ", ${pending.examPaperCount} $paperWord"
                        } else {
                            ""
                        }
                        val attachmentSummary = if (pending.attachmentCount > 0) {
                            val fileWord = if (pending.attachmentCount == 1) "attached file" else "attached files"
                            ", ${pending.attachmentCount} $fileWord"
                        } else {
                            ""
                        }
                        Text(
                            text = "Contains ${pending.courseCount} $courseWord, ${pending.slotCount} $slotWord$examSummary$holidaySummary$syllabusSummary$examPaperSummary$attachmentSummary.",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isImportingBackup) {
                            androidx.compose.material3.LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Text(
                            text = "Choose whether to add this as a new semester or merge into your current semester. Existing attendance logs and marks stay untouched.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    val currentSem = activeSemester
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (currentSem != null) {
                            OutlinedButton(
                                onClick = {
                                    appHaptics.confirm()
                                    viewModel.confirmPendingBackupImport(targetSemesterId = currentSem.id)
                                },
                                enabled = !isImportingBackup,
                                modifier = Modifier.testTag("import_shared_current_semester")
                            ) {
                                Text(if (isImportingBackup) "Importing…" else "Current Sem")
                            }
                        }
                        Button(
                            onClick = {
                                appHaptics.confirm()
                                viewModel.confirmPendingBackupImport(targetSemesterId = null)
                            },
                            enabled = !isImportingBackup,
                            modifier = Modifier.testTag("import_shared_confirm")
                        ) {
                            Text(if (isImportingBackup) "Importing…" else "New Sem")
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
                        modifier = Modifier.testTag("import_shared_cancel")
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        is PendingBackupImport.MultiTimetableShare -> {
            val semWord = if (pending.semesterCount == 1) "Semester" else "Semesters"
            val courseWord = if (pending.courseCount == 1) "course" else "courses"
            val slotWord = if (pending.slotCount == 1) "slot" else "slots"
            AlertDialog(
                onDismissRequest = { viewModel.dismissPendingBackupImport() },
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Import shared semesters bundle",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                title = {
                    Text(
                        text = "Import ${pending.semesterCount} $semWord?",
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
                            text = "Each semester will stay separate (${pending.courseCount} $courseWord, ${pending.slotCount} $slotWord total).",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pending.payload.semesters.forEach { bundle ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = bundle.semester.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val parts = buildList {
                                            add("${bundle.courseCount} ${if (bundle.courseCount == 1) "course" else "courses"}")
                                            add("${bundle.slotCount} ${if (bundle.slotCount == 1) "slot" else "slots"}")
                                            if (bundle.examDateCount > 0) {
                                                add("${bundle.examDateCount} ${if (bundle.examDateCount == 1) "exam" else "exams"}")
                                            }
                                            if (bundle.holidayCount > 0) {
                                                add("${bundle.holidayCount} ${if (bundle.holidayCount == 1) "holiday" else "holidays"}")
                                            }
                                            if (bundle.oneOffCount > 0) {
                                                add("${bundle.oneOffCount} extra")
                                            }
                                            if (bundle.syllabusCount > 0) {
                                                add("${bundle.syllabusCount} ${if (bundle.syllabusCount == 1) "syllabus" else "syllabi"}")
                                            }
                                        }
                                        Text(
                                            text = parts.joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "New Semesters creates a separate semester for each entry. Merge Matching merges into semesters with the same name without touching existing attendance or scores.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                appHaptics.confirm()
                                viewModel.confirmPendingBackupImport(mergeIntoMatchingSemesters = true)
                            },
                            enabled = !isImportingBackup,
                            modifier = Modifier.testTag("import_shared_multi_merge")
                        ) {
                            Text(if (isImportingBackup) "Importing…" else "Merge Matching")
                        }
                        Button(
                            onClick = {
                                appHaptics.confirm()
                                viewModel.confirmPendingBackupImport(mergeIntoMatchingSemesters = false)
                            },
                            enabled = !isImportingBackup,
                            modifier = Modifier.testTag("import_shared_multi_new")
                        ) {
                            Text(if (isImportingBackup) "Importing…" else "New Semesters")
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
                        modifier = Modifier.testTag("import_shared_multi_cancel")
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
        if (navController.currentDestination == null) {
            navController.currentBackStackEntryFlow.first()
        }
        if (navController.currentBackStackEntry != null) {
            runCatching { navController.popBackStack(HomeRoute, inclusive = false) }
        }
        if (navController.currentDestination == null) {
            navController.currentBackStackEntryFlow.first()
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
                if (isActiveSemesterLocked) {
                    val unlocked = liveSemester
                    if (unlocked != null && unlocked.id != activeSemester?.id) {
                        viewModel.switchSemester(unlocked.id)
                    }
                }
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
        if (navController.currentDestination == null) {
            navController.currentBackStackEntryFlow.first()
        }
        if (navController.currentBackStackEntry != null) {
            runCatching { navController.popBackStack(HomeRoute, inclusive = false) }
        }
        selectedTabIndex = 0
        navController.navigate(SubjectDetailRoute(courseId)) {
            launchSingleTop = true
        }
        viewModel.consumeWidgetCourseId()
    }

    val dragBackExclusions = rememberDragBackExclusions()
    CompositionLocalProvider(LocalDragBackExclusions provides dragBackExclusions) {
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
                    val wizardScrubProgress = remember { Animatable(0f) }
                    val finishReplay: () -> Unit = {
                        isReplayingTutorial = false
                        if (!preferences.hasCompletedOnboarding) {
                            viewModel.completeOnboarding()
                        }
                    }
                    PredictiveBackHandler(enabled = isReplayingTutorial) { progressFlow ->
                        try {
                            progressFlow.collect { event ->
                                wizardScrubProgress.snapTo(event.progress.coerceIn(0f, 1f))
                            }
                            wizardScrubProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = 0.96f, stiffness = 340f)
                            )
                            finishReplay()
                        } catch (e: CancellationException) {
                            wizardScrubProgress.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.96f, stiffness = 340f)
                            )
                            throw e
                        }
                    }
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val wizardWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                        val wizardProgress = if (isReplayingTutorial) {
                            wizardScrubProgress.value.coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        val wizardCorner = lerp(0.dp, 32.dp, (wizardProgress * 3f).coerceIn(0f, 1f))
                        val wizardShape = RoundedCornerShape(wizardCorner)
                        val cs = MaterialTheme.colorScheme
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val wizardScale = 1f - 0.10f * wizardProgress
                                    translationX = wizardWidthPx * wizardProgress
                                    scaleX = wizardScale
                                    scaleY = wizardScale
                                    shape = wizardShape
                                    clip = wizardCorner > 0.dp
                                    shadowElevation = if (wizardProgress > 0f) 16.dp.toPx() * (1f - wizardProgress) else 0f
                                }
                                .background(cs.background)
                                .predictiveDragBack(
                                    enabled = isReplayingTutorial,
                                    backScrubProgress = wizardScrubProgress,
                                    onCommitPop = finishReplay
                                )
                        ) {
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
                                onFinishReplay = finishReplay
                            )
                        }
                    }
                }
                else -> {
                    val saveableStateHolder = rememberSaveableStateHolder()
                    val composeNavigator = remember(navController) {
                        navController.navigatorProvider.getNavigator(ComposeNavigator::class.java)
                    }
                    val navGraph = remember(navController) {
                        navController.createGraph(startDestination = HomeRoute) {
                            composable<HomeRoute> {}
                            composable<GradesRoute> {}
                            composable<ArchivedSemesterCoursesRoute> {}
                            composable<SubjectDetailRoute> {}
                            composable<AttendanceAnalyticsRoute> {}
                            composable<TimetableRoute> {}
                            composable<SettingsRoute> {}
                            composable<AppearanceRoute> {}
                            composable<AcademicSettingsRoute> {}
                            composable<ManageSemestersRoute> {}
                            composable<RemindersSettingsRoute> {}
                            composable<ShareTimetableRoute> {}
                            composable<BackupSettingsRoute> {}
                        }
                    }
                    remember(navController, navGraph) {
                        navController.graph = navGraph
                        true
                    }
                    val backStack by composeNavigator.backStack.collectAsStateWithLifecycle()
                    val entryScrubProgress = remember {
                        mutableMapOf<String, Animatable<Float, AnimationVector1D>>()
                    }
                    LaunchedEffect(backStack) {
                        backStack.forEach { composeNavigator.onTransitionComplete(it) }
                        val activeIds = backStack.mapTo(HashSet()) { it.id }
                        entryScrubProgress.keys.retainAll(activeIds)
                    }

                    val topEntry = backStack.lastOrNull()
                    val parentEntry = if (backStack.size >= 2) backStack[backStack.size - 2] else null
                    val canPopSubScreen = backStack.size >= 2 && topEntry != null
                    val topScrubProgress = if (topEntry != null && canPopSubScreen) {
                        remember(topEntry.id) {
                            entryScrubProgress.getOrPut(topEntry.id) { Animatable(1f) }
                        }
                    } else {
                        null
                    }

                    var isBackScrubbing by remember(topEntry?.id) { mutableStateOf(false) }

                    if (topEntry != null && topScrubProgress != null) {
                        LaunchedEffect(topEntry.id) {
                            isBackScrubbing = false
                            if (topScrubProgress.value > 0f) {
                                topScrubProgress.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                                )
                            }
                        }
                    }

                    val deckScope = rememberCoroutineScope()
                    var isPoppingTop by remember(topEntry?.id) { mutableStateOf(false) }
                    val animatedPopBack: () -> Unit = {
                        if (canPopSubScreen && topScrubProgress != null && !isPoppingTop) {
                            isPoppingTop = true
                            isBackScrubbing = false
                            deckScope.launch {
                                topScrubProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                                )
                                safeNavigateBack()
                            }
                        }
                    }

                    PredictiveBackHandler(enabled = canPopSubScreen && topScrubProgress != null) { progressFlow ->
                        val scrub = topScrubProgress ?: return@PredictiveBackHandler
                        isBackScrubbing = true
                        try {
                            progressFlow.collect { event ->
                                scrub.snapTo(event.progress.coerceIn(0f, 1f))
                            }
                            scrub.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = 0.96f, stiffness = 340f)
                            )
                            safeNavigateBack()
                        } catch (e: CancellationException) {
                            try {
                                scrub.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.96f, stiffness = 340f)
                                )
                            } finally {
                                isBackScrubbing = false
                            }
                            throw e
                        }
                    }

                    val renderDestination: @Composable (NavBackStackEntry, () -> Unit) -> Unit = { entry, onBack ->
                        val dest = entry.destination
                        when {
                            dest.hasRoute<HomeRoute>() -> {
                val haptics = com.unideck.app.ui.components.rememberUniDeckHaptics()
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWideScreen = maxWidth >= 600.dp
                    val isImeVisible = rememberIsImeVisible()

                    Scaffold(
                        snackbarHost = {
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .imePadding()
                                    .padding(
                                        bottom = if (isImeVisible || selectedTabIndex == 1 || isWideScreen) 8.dp else 76.dp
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
                            if (!isWideScreen && !isImeVisible) {
                                ExpressiveFloatingNavBar(
                                    tabs = tabs,
                                    selectedIndex = selectedTabIndex,
                                    onSelect = { selectedTabIndex = it }
                                )
                            }
                        }
                    ) { innerPadding ->
                        val layoutDirection = LocalLayoutDirection.current
                        val floatingNavBottomInset = if (isWideScreen || isImeVisible) 0.dp else innerPadding.calculateBottomPadding()
                        val appliedPadding = PaddingValues(
                            start = innerPadding.calculateStartPadding(layoutDirection),
                            top = innerPadding.calculateTopPadding(),
                            end = innerPadding.calculateEndPadding(layoutDirection),
                            bottom = if (isWideScreen || isImeVisible) innerPadding.calculateBottomPadding() else 0.dp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(appliedPadding)
                                .consumeWindowInsets(appliedPadding)
                                .imePadding()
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

                                    val tabSaveableStateHolder = rememberSaveableStateHolder()

                                    AnimatedContent(
                                        targetState = selectedTabIndex,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        transitionSpec = {
                                            val spec = when (targetState) {
                                                0 -> {
                                                    (fadeIn(tween(190, easing = FastOutSlowInEasing)) +
                                                        slideInVertically(tween(210, easing = FastOutSlowInEasing)) { it / 22 }) togetherWith
                                                        (fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                                                            slideOutVertically(tween(150, easing = FastOutSlowInEasing)) { -it / 28 })
                                                }
                                                2 -> {
                                                    val movingForward = targetState > initialState
                                                    (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                                                        slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { width ->
                                                            if (movingForward) width / 16 else -width / 16
                                                        }) togetherWith
                                                        (fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                                                            slideOutHorizontally(tween(150, easing = FastOutSlowInEasing)) { width ->
                                                                if (movingForward) -width / 20 else width / 20
                                                            })
                                                }
                                                else -> {
                                                    (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                                                        scaleIn(
                                                            initialScale = 0.96f,
                                                            animationSpec = tween(220, easing = FastOutSlowInEasing)
                                                        ) +
                                                        slideInVertically(tween(210, easing = FastOutSlowInEasing)) { it / 32 }) togetherWith
                                                        (fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                                                            scaleOut(
                                                                targetScale = 0.98f,
                                                                animationSpec = tween(150, easing = FastOutSlowInEasing)
                                                            ))
                                                }
                                            }
                                            spec.using(SizeTransform(clip = false))
                                        },
                                        label = "rootTabContent"
                                    ) { tabIndex ->
                                        tabSaveableStateHolder.SaveableStateProvider(key = "root_tab_$tabIndex") {
                                            CompositionLocalProvider(LocalTabActive provides (tabIndex == selectedTabIndex)) {
                                                when (tabIndex) {
                                                    0 -> AttendanceScreen(
                                                        activeSemester = activeSemester,
                                                        courses = activeCourses,
                                                        projection = attendanceProjection,
                                                        selectedEpochDay = selectedEpochDay,
                                                        selectedSubTab = attendanceSubTab,
                                                        preferences = preferences,
                                                        isReadOnly = isActiveSemesterLocked,
                                                        isArchivedSemester = isActiveSemesterArchived,
                                                        onOpenArchivedSemesterCourses = { semId ->
                                                            navController.navigate(ArchivedSemesterCoursesRoute(semId)) {
                                                                launchSingleTop = true
                                                            }
                                                        },
                                                        canUndo = canUndoSelectedDay,
                                                        onUndoLastAttendanceMark = viewModel::undoLastAttendanceMarkForSelectedDay,
                                                        onSelectSubTab = { attendanceSubTab = it },
                                                        openExtraClassTrigger = openExtraClassTrigger,
                                                        onSelectDate = viewModel::selectDate,
                                                        onJumpToToday = viewModel::jumpToToday,
                                                        onMarkJumpToTodayTutorialSeen = viewModel::markJumpToTodayTutorialSeen,
                                                        onMarkUndoSingleEntryHintShown = viewModel::markUndoSingleEntryHintShown,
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
                                                        onDismissBirthdayBanner = { viewModel.dismissBirthdayBanner() },
                                                        semesterCompleteBannerName = semesterCompleteBannerName,
                                                        semesterCelebrationPulse = semesterCelebrationPulse,
                                                        onDismissSemesterCompleteBanner = { semesterCompleteBannerName = null },
                                                        schedules = activeSchedules,
                                                        allLogs = allLogs,
                                                        holidays = activeHolidays,
                                                        isScreenActive = selectedTabIndex == 0,
                                                        fabMenuExpanded = isAttendanceFabMenuExpanded,
                                                        onFabMenuExpandedChange = { isAttendanceFabMenuExpanded = it },
                                                        onFabVisibilityChanged = { isAttendanceFabVisible = it },
                                                        bottomBarInset = floatingNavBottomInset
                                                    )
                                                    1 -> ScoresScreen(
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
                                                        onMarkWhatIfTutorialSeen = viewModel::markWhatIfTutorialSeen,
                                                        onOpenGrades = {
                                                            navController.navigate(GradesRoute) {
                                                                launchSingleTop = true
                                                            }
                                                        },
                                                        bottomBarInset = floatingNavBottomInset,
                                                        examPapers = allExamPapers
                                                    )
                                                    else -> TimetableScreen(
                                                        semesterId = activeSemester?.id ?: 0L,
                                                        semesterName = activeSemester?.name ?: "Sem 1",
                                                        courses = activeCourses,
                                                        schedules = activeSchedules,
                                                        savedProfessors = savedProfessors,
                                                        preferences = preferences,
                                                        pdfFile = activeTimetablePdfFile,
                                                        pdfVersion = pdfVersion,
                                                        imageFile = activeTimetableImageFile,
                                                        imageVersion = imageVersion,
                                                        isReadOnly = isActiveSemesterLocked,
                                                        isEmbeddedInHome = true,
                                                        addScheduleTrigger = addTimetableSlotTrigger,
                                                        onInAppTimetableVisibilityChanged = { canAddTimetableSlot = it },
                                                        onFabVisibilityChanged = { isTimetableFabVisible = it },
                                                        bottomBarInset = floatingNavBottomInset,
                                                        onUnlockArchived = viewModel::unlockActiveArchivedSemester,
                                                        onBack = { selectedTabIndex = 0 },
                                                        onSaveSchedule = viewModel::saveSchedule,
                                                        onDeleteSchedule = viewModel::deleteSchedule,
                                                        onUpdateCourseProfessor = viewModel::updateCourseProfessorIfChanged,
                                                        onImportPdf = viewModel::importTimetablePdf,
                                                        onRemovePdf = viewModel::removeTimetablePdf,
                                                        onImportImage = viewModel::importTimetableImage,
                                                        onRemoveImage = viewModel::removeTimetableImage,
                                                        onOpenAiImport = { showImportViaAiSheet = true },
                                                        onMarkAiImportTutorialSeen = viewModel::markAiImportTutorialSeen
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!isWideScreen) {
                                    LaunchedEffect(selectedTabIndex, attendanceSubTab, canAddTimetableSlot) {
                                        isAttendanceFabMenuExpanded = false
                                        if (hasRenderedInitialTab) {
                                            isTabSwitchingForFab = true
                                            kotlinx.coroutines.delay(280L)
                                            isTabSwitchingForFab = false
                                        } else {
                                            hasRenderedInitialTab = true
                                        }
                                    }
                                    val isEligibleAttendanceFab = selectedTabIndex == 0 && !isActiveSemesterLocked
                                    val isEligibleTimetableFab = selectedTabIndex == 2 && canAddTimetableSlot && !isActiveSemesterLocked
                                    val showDockedFab = !isImeVisible && when {
                                        isEligibleAttendanceFab -> isAttendanceFabMenuExpanded || (isAttendanceFabVisible && !isTabSwitchingForFab)
                                        isEligibleTimetableFab -> isTimetableFabVisible && !isTabSwitchingForFab
                                        else -> false
                                    }
                                    val dockedFabDescription = when {
                                        selectedTabIndex == 2 -> "Add class"
                                        attendanceSubTab == 0 -> if (isAttendanceFabMenuExpanded) "Close quick actions" else "Quick actions"
                                        else -> "Add course"
                                    }
                                    val dockedFabTestTag = when {
                                        selectedTabIndex == 2 -> "add_schedule_fab"
                                        attendanceSubTab == 0 -> "attendance_fab_menu"
                                        else -> "add_subject_fab"
                                    }
                                    DockedBoomFabButton(
                                        visible = showDockedFab,
                                        expanded = selectedTabIndex == 0 && attendanceSubTab == 0 && isAttendanceFabMenuExpanded,
                                        contentDescription = dockedFabDescription,
                                        onClick = {
                                            when (selectedTabIndex) {
                                                2 -> addTimetableSlotTrigger++
                                                0 -> {
                                                    if (attendanceSubTab == 0) {
                                                        isAttendanceFabMenuExpanded = !isAttendanceFabMenuExpanded
                                                    } else {
                                                        showAddCourseDialog = true
                                                    }
                                                }
                                            }
                                        },
                                        testTag = dockedFabTestTag,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 16.dp, bottom = floatingNavBottomInset + 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
                            dest.hasRoute<GradesRoute>() -> {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .consumeWindowInsets(innerPadding)
                                .imePadding(),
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
                                currentSemesterId = liveSemester?.id,
                                onSetWhatIfGrade = viewModel::setWhatIfGrade,
                                onResetWhatIf = viewModel::resetWhatIf,
                                onSwitchSemester = viewModel::switchSemester,
                                onOpenAddCourse = { showAddCourseDialog = true },
                                onSetTargetCgpa = viewModel::setTargetCgpa,
                                onBack = onBack,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 720.dp)
                            )
                        }
                    }
            }

                            dest.hasRoute<ArchivedSemesterCoursesRoute>() -> {
                val route = entry.toRoute<ArchivedSemesterCoursesRoute>()
                val targetSemester = semesters.firstOrNull { it.id == route.semesterId }
                val targetOneOffs by remember(route.semesterId) {
                    viewModel.observeOneOffClassesForSemester(route.semesterId)
                }.collectAsStateWithLifecycle(initialValue = emptyList())
                val isTargetSemesterLocked = targetSemester != null &&
                    UniDeckViewModel.isSemesterReadOnlyLocked(
                        semester = targetSemester,
                        completedSemesterIds = preferences.completedSemesterIds,
                        unlockedSemesterIds = unlockedArchivedSemesterIds
                    )
                val isWaybackActiveForTarget = targetSemester != null &&
                    waybackSemesterId == targetSemester.id
                    ArchivedSemesterCoursesScreen(
                        semester = targetSemester,
                        allCourses = allCourses,
                        allLogs = allLogs,
                        minAttendanceThreshold = preferences.minAttendanceThreshold,
                        isReadOnly = isTargetSemesterLocked,
                        onUnlockArchived = {
                            if (targetSemester != null) {
                                viewModel.unlockArchivedSemester(targetSemester.id)
                            }
                        },
                        onOpenCourseDetail = { courseId ->
                            navController.navigate(SubjectDetailRoute(courseId)) {
                                launchSingleTop = true
                            }
                        },
                        onBack = onBack,
                        allSchedules = allSchedules,
                        semesterOneOffClasses = targetOneOffs,
                        isWaybackActive = isWaybackActiveForTarget,
                        waybackSelectedEpochDay = if (isWaybackActiveForTarget) waybackSelectedEpochDay else null,
                        hasSeenWaybackTutorial = preferences.hasSeenWaybackTutorial,
                        onEnterWayback = { semLogs ->
                            if (targetSemester != null) {
                                viewModel.enterWaybackMode(targetSemester, semLogs)
                            }
                        },
                        onExitWayback = viewModel::exitWaybackMode,
                        onSelectWaybackDate = { epochDay, semLogs ->
                            if (targetSemester != null) {
                                viewModel.selectWaybackDate(targetSemester, epochDay, semLogs)
                            }
                        },
                        onUpdateLogStatus = viewModel::updateAttendanceLogStatus,
                        onDeleteLog = viewModel::deleteAttendanceLog,
                        onAddManualLog = viewModel::addWaybackAttendanceLog,
                        onMarkScheduledClass = viewModel::markWaybackScheduledClass,
                        onAddOneOffClass = { courseId, dateEpochDay, componentType, startTime, endTime, note ->
                            if (targetSemester != null) {
                                viewModel.createWaybackOneOffClass(
                                    semesterId = targetSemester.id,
                                    courseId = courseId,
                                    dateEpochDay = dateEpochDay,
                                    componentType = componentType,
                                    startTime = startTime,
                                    endTime = endTime,
                                    note = note
                                )
                            }
                        },
                        onMarkOneOffClass = viewModel::markWaybackOneOffClass,
                        onDeleteOneOffClass = viewModel::deleteWaybackOneOffClass,
                        onMarkWaybackTutorialSeen = viewModel::markWaybackTutorialSeen
                    )
            }

                            dest.hasRoute<SubjectDetailRoute>() -> {
                val route = entry.toRoute<SubjectDetailRoute>()
                val course = allCourses.firstOrNull { it.id == route.courseId }
                val parentSemester = semesters.firstOrNull { it.id == course?.semesterId }
                val isParentSemesterArchived = parentSemester != null &&
                    UniDeckViewModel.isSemesterArchived(parentSemester, preferences.completedSemesterIds)
                val courseExamDates = remember(allExamDates, parentSemester?.id) {
                    val semId = parentSemester?.id
                    if (semId == null) emptyList() else allExamDates.filter { it.semesterId == semId }
                }
                val courseSemesterSchedules = remember(allSchedules, parentSemester?.id, activeSchedules) {
                    val semId = parentSemester?.id
                    if (semId == null) activeSchedules else allSchedules.filter { it.semesterId == semId }
                }
                    SubjectDetailScreen(
                        course = course,
                        semester = parentSemester,
                        schedules = courseSemesterSchedules,
                        logs = allLogs,
                        examDates = courseExamDates,
                        preferences = preferences,
                        snackbarHostState = snackbarHostState,
                        isReadOnly = isActiveSemesterLocked,
                        isArchivedSemester = isParentSemesterArchived,
                        onUnlockArchived = viewModel::unlockActiveArchivedSemester,
                        onBack = onBack,
                        onEditCourse = { editingCourse = it },
                        onSaveCourseBaseline = { c, attended, total ->
                            viewModel.saveCourse(
                                c.copy(
                                    initialAttended = attended,
                                    initialTotal = total
                                )
                            )
                        },
                        onOpenAnalytics = { cid ->
                            navController.navigate(AttendanceAnalyticsRoute(cid)) {
                                launchSingleTop = true
                            }
                        },
                        onLogManualAttendance = { c, status, comp ->
                            viewModel.logManualAttendance(c, status, comp)
                        },
                        onUpdateLogStatus = viewModel::updateAttendanceLogStatus,
                        onDeleteLog = viewModel::deleteAttendanceLog,
                        onMarkAutoParseTutorialSeen = viewModel::markAutoParseTutorialSeen,
                        onMarkCramModeTutorialSeen = viewModel::markCramModeTutorialSeen,
                        onMarkSyllabusTutorialSeen = viewModel::markSyllabusTutorialSeen,
                        onMarkBaselineTutorialSeen = viewModel::markBaselineTutorialSeen,
                        onMarkSnapBoardTutorialSeen = viewModel::markSnapBoardTutorialSeen,
                        onMarkBoardMultiSelectTutorialSeen = viewModel::markBoardMultiSelectTutorialSeen
                    )
            }

                            dest.hasRoute<AttendanceAnalyticsRoute>() -> {
                val route = entry.toRoute<AttendanceAnalyticsRoute>()
                val course = allCourses.firstOrNull { it.id == route.courseId }
                val targetSemester = if (course != null) {
                    semesters.firstOrNull { it.id == course.semesterId } ?: activeSemester
                } else {
                    activeSemester
                }
                val semesterLogs = if (course == null && targetSemester != null) {
                    val semesterCourseIds = allCourses
                        .filter { it.semesterId == targetSemester.id }
                        .mapTo(HashSet()) { it.id }
                    allLogs.filter { it.courseId in semesterCourseIds }
                } else {
                    allLogs
                }
                    AttendanceAnalyticsScreen(
                        course = course,
                        logs = semesterLogs,
                        preferences = preferences,
                        onBack = onBack,
                        allCourses = allCourses,
                        isSemesterCompleted = targetSemester?.id?.let { it in preferences.completedSemesterIds } == true,
                        semesterEndEpochDay = targetSemester?.endDateEpochDay
                    )
            }

                            dest.hasRoute<TimetableRoute>() -> {
                    TimetableScreen(
                        semesterId = activeSemester?.id ?: 0L,
                        semesterName = activeSemester?.name ?: "Sem 1",
                        courses = activeCourses,
                        schedules = activeSchedules,
                        savedProfessors = savedProfessors,
                        preferences = preferences,
                        pdfFile = activeTimetablePdfFile,
                        pdfVersion = pdfVersion,
                        imageFile = activeTimetableImageFile,
                        imageVersion = imageVersion,
                        isReadOnly = isActiveSemesterLocked,
                        snackbarHostState = snackbarHostState,
                        onUnlockArchived = viewModel::unlockActiveArchivedSemester,
                        onBack = onBack,
                        onSaveSchedule = viewModel::saveSchedule,
                        onDeleteSchedule = viewModel::deleteSchedule,
                        onUpdateCourseProfessor = viewModel::updateCourseProfessorIfChanged,
                        onImportPdf = viewModel::importTimetablePdf,
                        onRemovePdf = viewModel::removeTimetablePdf,
                        onImportImage = viewModel::importTimetableImage,
                        onRemoveImage = viewModel::removeTimetableImage,
                        onOpenAiImport = { showImportViaAiSheet = true },
                        onMarkAiImportTutorialSeen = viewModel::markAiImportTutorialSeen
                    )
            }

                            dest.hasRoute<SettingsRoute>() -> {
                    SettingsScreen(
                        preferences = preferences,
                        semesterCount = semesters.size,
                        onBack = onBack,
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
                        },
                        onResetTutorials = viewModel::resetTutorials,
                        onUnlockSecretIcon = viewModel::unlockSecretIcon
                    )
            }

                            dest.hasRoute<AppearanceRoute>() -> {
                    AppearanceScreen(
                        preferences = preferences,
                        onBack = onBack,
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

                            dest.hasRoute<AcademicSettingsRoute>() -> {
                    AcademicSettingsScreen(
                        preferences = preferences,
                        semesters = semesters,
                        allExamDates = allExamDates,
                        allCourses = allCourses,
                        onBack = onBack,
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
                        onSetLabComponents = viewModel::setLabComponents,
                        onSetSyllabusProgressMode = viewModel::setSyllabusProgressMode,
                        onOpenManageSemesters = {
                            navController.navigate(ManageSemestersRoute) { launchSingleTop = true }
                        }
                    )
            }

                            dest.hasRoute<ManageSemestersRoute>() -> {
                    ManageSemestersScreen(
                        semesters = semesters,
                        completedSemesterIds = preferences.completedSemesterIds,
                        minAttendanceThreshold = preferences.minAttendanceThreshold,
                        allExamDates = allExamDates,
                        allCourses = allCourses,
                        allSchedules = allSchedules,
                        allAttendanceLogs = allLogs,
                        use24HourFormat = preferences.use24HourFormat,
                        onBack = onBack,
                        onAdd = viewModel::addSemester,
                        onUpdate = viewModel::updateSemester,
                        onSwitch = viewModel::switchSemester,
                        onToggleCompleted = viewModel::toggleSemesterCompleted,
                        onDelete = viewModel::deleteSemester,
                        onSaveExamDate = viewModel::saveExamDate,
                        onDeleteExamDate = viewModel::deleteExamDate
                    )
            }

                            dest.hasRoute<RemindersSettingsRoute>() -> {
                    RemindersSettingsScreen(
                        preferences = preferences,
                        onBack = onBack,
                        onSetReminderLeadMinutes = viewModel::setReminderLeadMinutes,
                        onSetUse24Hour = viewModel::setUse24HourFormat,
                        onSetLiveClassNotificationEnabled = viewModel::setLiveClassNotificationEnabled,
                        onSetSkipTomorrowAlertEnabled = viewModel::setSkipTomorrowAlertEnabled,
                        onSetSkipTomorrowAlertMinutes = viewModel::setSkipTomorrowAlertMinutes
                    )
            }

                            dest.hasRoute<ShareTimetableRoute>() -> {
                    ShareTimetableScreen(
                        semesters = semesters,
                        activeSemesterId = activeSemester?.id,
                        allCourses = allCourses,
                        allSchedules = allSchedules,
                        isSharingSemester = isSharingSemester,
                        calculateVaultSizeBytes = { ids -> viewModel.calculateVaultSizeBytes(ids) },
                        snackbarHostState = snackbarHostState,
                        onBack = onBack,
                        onShareSemesters = { ids, includeSyllabi, includeMedia ->
                            viewModel.shareTimetableForSemesters(ids, includeSyllabi, includeMedia)
                        },
                        onImportUniDeck = {
                            importBackupLauncher.launch(BackupManager.IMPORT_MIME_TYPES)
                        }
                    )
            }

                            dest.hasRoute<BackupSettingsRoute>() -> {
                    var vaultSizeBytes by remember { mutableStateOf(0L) }
                    LaunchedEffect(Unit) {
                        vaultSizeBytes = viewModel.calculateVaultSizeBytes()
                    }
                    BackupSettingsScreen(
                        preferences = preferences,
                        isBackingUpNow = isBackingUpNow,
                        vaultSizeBytes = vaultSizeBytes,
                        snackbarHostState = snackbarHostState,
                        onBack = onBack,
                        onSetAutoBackupEnabled = viewModel::setAutoBackupEnabled,
                        onSetAutoBackupIncludeMedia = viewModel::setAutoBackupIncludeMedia,
                        onAutoBackupFolderSelected = viewModel::onAutoBackupFolderSelected,
                        onRunAutoBackupNow = viewModel::runAutoBackupNow,
                        onExportUniDeck = { includeMedia ->
                            pendingManualExportIncludeMedia = includeMedia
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

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val containerWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                        val progress = if (canPopSubScreen && topScrubProgress != null) {
                            topScrubProgress.value.coerceIn(0f, 1f)
                        } else {
                            1f
                        }
                        val bgEntry = parentEntry ?: topEntry

                        if (bgEntry != null) {
                            key(bgEntry.id) {
                                val parentScale = 0.94f + 0.06f * progress
                                val parentBlurRadius = 14.dp * (1f - progress)
                                val parentScrimAlpha = 0.34f * (1f - progress)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .zIndex(0f)
                                        .graphicsLayer {
                                            translationX = -24.dp.toPx() * (1f - progress)
                                            scaleX = parentScale
                                            scaleY = parentScale
                                        }
                                        .then(
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && parentBlurRadius > 0.5.dp) {
                                                Modifier.blur(
                                                    radius = parentBlurRadius,
                                                    edgeTreatment = BlurredEdgeTreatment.Rectangle
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    bgEntry.LocalOwnersProvider(saveableStateHolder) {
                                        renderDestination(bgEntry, safeNavigateBack)
                                    }
                                    if (parentScrimAlpha > 0.001f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = parentScrimAlpha))
                                                .pointerInput(Unit) {
                                                    awaitPointerEventScope {
                                                        while (true) {
                                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                                            event.changes.forEach { it.consume() }
                                                        }
                                                    }
                                                }
                                        )
                                    }
                                }
                            }
                        }

                        if (canPopSubScreen && topEntry != null && topScrubProgress != null) {
                            key(topEntry.id) {
                                val cs = MaterialTheme.colorScheme
                                val cardCorner = lerp(0.dp, 32.dp, (progress * 3f).coerceIn(0f, 1f))
                                val cardShape = RoundedCornerShape(cardCorner)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .zIndex(1f)
                                        .graphicsLayer {
                                            val cardScale = if (isBackScrubbing) {
                                                1f - 0.10f * progress
                                            } else {
                                                1f - 0.10f * sin(PI * progress).toFloat()
                                            }
                                            translationX = containerWidthPx * progress
                                            scaleX = cardScale
                                            scaleY = cardScale
                                            shape = cardShape
                                            clip = cardCorner > 0.dp
                                            shadowElevation = if (progress > 0f) 16.dp.toPx() * (1f - progress) else 0f
                                        }
                                        .background(cs.background)
                                        .predictiveDragBack(
                                            enabled = true,
                                            backScrubProgress = topScrubProgress,
                                            onScrubbingChange = { isBackScrubbing = it },
                                            onCommitPop = safeNavigateBack
                                        )
                                ) {
                                    topEntry.LocalOwnersProvider(saveableStateHolder) {
                                        renderDestination(topEntry, animatedPopBack)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showImportViaAiSheet) {
            ImportViaAiSheet(
                onDismiss = { showImportViaAiSheet = false },
                onParsedResult = { parsed ->
                    showImportViaAiSheet = false
                    viewModel.presentTimetableImportPreview(parsed)
                }
            )
        }

        if (pendingTimetableImport != null) {
            TimetableImportPreviewSheet(
                result = pendingTimetableImport!!,
                currentSemesterName = activeSemester?.name ?: "Current Semester",
                use24Hour = preferences.use24HourFormat,
                isImporting = isCommittingTimetableImport,
                onDismiss = viewModel::dismissTimetableImportPreview,
                onImportIntoCurrentSemester = { courses, slots ->
                    viewModel.commitTimetableImport(
                        createNewSemester = false,
                        newSemesterName = "",
                        courses = courses,
                        slots = slots
                    )
                },
                onCreateNewSemesterAndImport = { semName, courses, slots ->
                    viewModel.commitTimetableImport(
                        createNewSemester = true,
                        newSemesterName = semName,
                        courses = courses,
                        slots = slots
                    )
                }
            )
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
}
