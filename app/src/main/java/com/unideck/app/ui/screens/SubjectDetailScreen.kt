package com.unideck.app.ui.screens

import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.resolvedAttendanceTarget
import com.unideck.app.data.local.resolvedComponents
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.HolidayEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.formatDateRange
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.AttendanceHealth
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.domain.SyllabusCodec
import com.unideck.app.domain.SyllabusModule
import com.unideck.app.domain.parseSyllabus
import com.unideck.app.ui.RemainingClassOccurrence
import com.unideck.app.ui.RemainingClassStatus
import com.unideck.app.ui.SubjectRemainingProjection
import com.unideck.app.ui.UniDeckViewModel
import com.unideck.app.ui.components.ArchivedSemesterBanner
import com.unideck.app.ui.components.ClearImeFocusOnDispose
import com.unideck.app.ui.components.SheetImeContainer
import com.unideck.app.ui.components.bringIntoViewOnFocusWithMargin
import com.unideck.app.ui.components.excludeFromDragBack
import com.unideck.app.ui.components.AttendanceActionRow
import com.unideck.app.ui.components.AttendancePillOrder
import com.unideck.app.ui.components.AttendanceTrendSparkline
import com.unideck.app.ui.components.ExpressiveGroupedCard
import com.unideck.app.ui.components.HeroTintCard
import com.unideck.app.ui.components.IconAnimationType
import com.unideck.app.ui.components.UniformCardShape
import com.unideck.app.ui.components.attendanceActiveColors
import com.unideck.app.ui.components.expressiveIconTap
import com.unideck.app.ui.components.healthColor
import com.unideck.app.ui.components.isValidSpotlightBounds
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.components.safeSegment
import com.unideck.app.ui.components.spotlightScrimColor
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AuditLogFilter(val label: String) {
    ALL("All"),
    PRESENT("Present"),
    ABSENT("Absent"),
    CANCELLED("Cancelled")
}

private enum class SubjectDetailTab(val label: String) {
    OVERVIEW("Overview"),
    SYLLABUS("Syllabus"),
    EXAMS("Exams")
}

internal enum class RemainingClassesFilter {
    ALL,
    SCHEDULED,
    EXCLUDED
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubjectDetailScreen(
    course: CourseEntity?,
    semester: SemesterEntity? = null,
    schedules: List<ClassScheduleEntity>,
    logs: List<AttendanceLogEntity>,
    examDates: List<ExamDateEntity> = emptyList(),
    preferences: UserPreferences,
    snackbarHostState: SnackbarHostState? = null,
    isReadOnly: Boolean = false,
    isArchivedSemester: Boolean = false,
    onUnlockArchived: () -> Unit = {},
    onBack: () -> Unit,
    onEditCourse: (CourseEntity) -> Unit,
    onSaveCourseBaseline: (CourseEntity, Int, Int) -> Unit = { _, _, _ -> },
    onOpenAnalytics: (Long) -> Unit,
    onLogManualAttendance: (CourseEntity, String, String) -> Unit,
    onUpdateLogStatus: (Long, String) -> Unit,
    onDeleteLog: (Long) -> Unit,
    holidays: List<HolidayEntity> = emptyList(),
    @Suppress("UNUSED_PARAMETER") onOpenScores: (() -> Unit)? = null,
    onMarkAutoParseTutorialSeen: () -> Unit = {},
    onMarkCramModeTutorialSeen: () -> Unit = {},
    onMarkSyllabusTutorialSeen: (alsoMarkCramMode: Boolean) -> Unit = {},
    onMarkBaselineTutorialSeen: () -> Unit = {},
    onMarkSnapBoardTutorialSeen: () -> Unit = {},
    onMarkBoardMultiSelectTutorialSeen: () -> Unit = {}
) {
    if (course == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Course not found", style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    val ext = LocalUniDeckColors.current
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()

    val context = LocalContext.current
    val activity = remember(context) { context.findComponentActivity() }
    val sharedViewModel: UniDeckViewModel? = if (activity != null) {
        viewModel(viewModelStoreOwner = activity)
    } else {
        null
    }

    val vmHolidays by (sharedViewModel?.activeHolidays?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList()) })
    val allVmExamPapers by (sharedViewModel?.allExamPapers?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList()) })
    val courseExamPapers = remember(allVmExamPapers, course.id) {
        allVmExamPapers.filter { it.courseId == course.id }
    }
    val pyqFilesFlow = remember(sharedViewModel, course.id) {
        sharedViewModel?.observePyqFilesForCourse(course.id)
    }
    val coursePyqFiles by (pyqFilesFlow?.collectAsStateWithLifecycle(initialValue = emptyList())
        ?: remember { mutableStateOf(emptyList()) })

    var showPastePaperSheet by remember { mutableStateOf(false) }
    var editingExamPaper by remember { mutableStateOf<com.unideck.app.data.local.ExamPaperEntity?>(null) }
    var activeEstimatorPaper by remember { mutableStateOf<com.unideck.app.data.local.ExamPaperEntity?>(null) }
    var showImportPyqDialog by remember { mutableStateOf(false) }
    var editingPyq by remember { mutableStateOf<com.unideck.app.data.local.PyqFileEntity?>(null) }
    var activePyqViewer by remember { mutableStateOf<com.unideck.app.data.local.PyqFileEntity?>(null) }
    val vmProjections by (sharedViewModel?.subjectRemainingProjections?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyMap()) })

    var showBaselineSheet by rememberSaveable { mutableStateOf(false) }

    val effectiveHolidays = remember(holidays, vmHolidays) {
        if (holidays.isNotEmpty()) holidays else vmHolidays
    }
    val holidayEpochDays = remember(effectiveHolidays) {
        effectiveHolidays.mapTo(HashSet()) { it.dateEpochDay }
    }

    val courseLogs = remember(logs, course.id) { logs.filter { it.courseId == course.id } }
    val courseSchedules = remember(schedules, course.id) { schedules.filter { it.courseId == course.id } }

    val effectiveThreshold = remember(course, preferences.minAttendanceThreshold) {
        course.resolvedAttendanceTarget()
    }
    val stats = remember(course, courseLogs, effectiveThreshold) {
        AcademicCalculator.computeAttendanceStats(
            logs = courseLogs,
            thresholdPercent = effectiveThreshold,
            initialAttended = course.initialAttended,
            initialTotal = course.initialTotal
        )
    }
    val breakdowns = remember(courseLogs, courseSchedules) {
        AcademicCalculator.computeComponentBreakdowns(courseLogs, courseSchedules)
    }
    val trendPoints = remember(course, courseLogs) {
        AcademicCalculator.computeTrendPoints(
            logs = courseLogs,
            initialAttended = course.initialAttended,
            initialTotal = course.initialTotal
        )
    }
    val monthlyPct = remember(courseLogs) {
        val currentMonthPct = AcademicCalculator.computeMonthlyPercentage(courseLogs)
        if (currentMonthPct != null) {
            currentMonthPct
        } else {
            val latestEpoch = courseLogs
                .filter { AttendanceStatus.normalize(it.status) != AttendanceStatus.CANCELLED }
                .maxOfOrNull { it.dateEpochDay }
            if (latestEpoch != null) {
                val latestDate = LocalDate.ofEpochDay(latestEpoch)
                AcademicCalculator.computeMonthlyPercentage(
                    logs = courseLogs,
                    month = java.time.YearMonth.of(latestDate.year, latestDate.month)
                )
            } else {
                null
            }
        }
    }

    var selectedTab by rememberSaveable(course.id) { mutableStateOf(SubjectDetailTab.OVERVIEW) }
    var showAuditLogView by rememberSaveable(course.id) { mutableStateOf(false) }
    val syllabusModules = remember(course.syllabusJson) { course.parseSyllabus() }
    val syllabusTabState = androidx.compose.runtime.key(course.id) { rememberSyllabusTabController() }
    val uiScope = rememberCoroutineScope()
    val onUpdateSyllabus: (List<SyllabusModule>) -> Unit = remember(course.id, sharedViewModel) {
        { updated -> sharedViewModel?.updateCourseSyllabus(course.id, updated) }
    }
    var expandedLogId by remember { mutableStateOf<Long?>(null) }
    var selectedFilter by remember { mutableStateOf(AuditLogFilter.ALL) }
    var whatIfDelta by rememberSaveable(course.id) { mutableIntStateOf(0) }

    val sortedHistory = remember(courseLogs) {
        courseLogs.sortedWith(
            compareByDescending<AttendanceLogEntity> { it.dateEpochDay }.thenByDescending { it.id }
        )
    }
    val filteredHistory = remember(sortedHistory, selectedFilter) {
        when (selectedFilter) {
            AuditLogFilter.ALL -> sortedHistory
            AuditLogFilter.PRESENT -> sortedHistory.filter { AttendanceStatus.normalize(it.status) == AttendanceStatus.PRESENT }
            AuditLogFilter.ABSENT -> sortedHistory.filter { AttendanceStatus.normalize(it.status) == AttendanceStatus.ABSENT }
            AuditLogFilter.CANCELLED -> sortedHistory.filter { AttendanceStatus.normalize(it.status) == AttendanceStatus.CANCELLED }
        }
    }
    val filterCounts = remember(sortedHistory) {
        mapOf(
            AuditLogFilter.ALL to sortedHistory.size,
            AuditLogFilter.PRESENT to sortedHistory.count { AttendanceStatus.normalize(it.status) == AttendanceStatus.PRESENT },
            AuditLogFilter.ABSENT to sortedHistory.count { AttendanceStatus.normalize(it.status) == AttendanceStatus.ABSENT },
            AuditLogFilter.CANCELLED to sortedHistory.count { AttendanceStatus.normalize(it.status) == AttendanceStatus.CANCELLED }
        )
    }

    val pagerState = rememberPagerState(pageCount = { breakdowns.size })
    val upcomingDateFmt = remember { DateTimeFormatter.ofPattern("EEE • MMM d") }
    val auditDateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d") }
    val endDateFmt = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }
    val today = remember { LocalDate.now() }
    val semesterEndDate = remember(semester?.endDateEpochDay) {
        semester?.endDateEpochDay?.let { LocalDate.ofEpochDay(it) }
    }
    val hasSemesterEnded = remember(semesterEndDate, today) {
        semesterEndDate != null && today.isAfter(semesterEndDate)
    }
    val isSemesterCompleted = remember(semester?.id, preferences.completedSemesterIds) {
        semester != null && semester.id in preferences.completedSemesterIds
    }

    val remainingProjection = remember(
        vmProjections,
        course,
        semester,
        courseSchedules,
        courseLogs,
        examDates,
        holidayEpochDays,
        effectiveHolidays,
        preferences.weekendDaySwaps,
        preferences.minAttendanceThreshold,
        isSemesterCompleted,
        today
    ) {
        vmProjections[course.id] ?: UniDeckViewModel.computeSubjectRemainingProjection(
            course = course,
            semester = semester,
            courseSchedules = courseSchedules,
            courseLogs = courseLogs,
            examDates = examDates,
            holidayEpochDays = holidayEpochDays,
            holidays = effectiveHolidays,
            weekendDaySwaps = preferences.weekendDaySwaps,
            thresholdPercent = preferences.minAttendanceThreshold,
            isSemesterCompleted = isSemesterCompleted,
            todayEpochDay = today.toEpochDay()
        )
    }

    var showRemainingClassesSheet by rememberSaveable { mutableStateOf(false) }

    val currentStreak = remember(courseLogs) {
        AcademicCalculator.computeCurrentStreak(courseLogs)
    }
    val worstMissedDayLabel = remember(courseLogs) {
        val worst = AcademicCalculator.computeWeekdayBreakdown(courseLogs)
            .filter { it.total > 0 && (it.total - it.present) >= 2 }
            .maxByOrNull { it.total - it.present }
        worst?.let {
            "Most missed: ${it.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())}s"
        }
    }

    // Build upcoming scheduled classes respecting semester dates, exam dates, holidays & weekend swaps
    val upcoming = remember(
        courseSchedules,
        semester,
        isSemesterCompleted,
        today,
        examDates,
        holidayEpochDays,
        preferences.weekendDaySwaps
    ) {
        AcademicCalculator.computeUpcomingCourseClasses(
            schedules = courseSchedules,
            startDateEpochDay = semester?.startDateEpochDay,
            endDateEpochDay = semester?.endDateEpochDay,
            isSemesterCompleted = isSemesterCompleted,
            today = today,
            limit = 5,
            examDates = examDates,
            holidayEpochDays = holidayEpochDays,
            weekendDaySwaps = preferences.weekendDaySwaps
        )
    }

    val listState = androidx.compose.runtime.key(course.id) { rememberLazyListState() }
    var rootOriginInRoot by remember(course.id) { mutableStateOf(Offset.Zero) }
    var rootSizePx by remember(course.id) { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    var actionRowRectInRoot by remember(course.id, selectedTab) { mutableStateOf<Rect?>(null) }
    var examScopeRectInRoot by remember(course.id, selectedTab) { mutableStateOf<Rect?>(null) }
    var syllabusTutorialStep by remember(course.id, selectedTab) { mutableIntStateOf(0) }
    var cramModeButtonRectInRoot by remember(course.id, selectedTab) { mutableStateOf<Rect?>(null) }
    var showCramModeTutorial by remember(course.id, selectedTab) { mutableStateOf(false) }
    var cramModeTutorialStep by remember(course.id, selectedTab) { mutableIntStateOf(0) }
    var baselinePillRectInRoot by remember(course.id, selectedTab) { mutableStateOf<Rect?>(null) }
    var snapBoardButtonRectInRoot by remember(course.id, selectedTab) { mutableStateOf<Rect?>(null) }
    var saveToGalleryButtonRectInRoot by remember(course.id, selectedTab) { mutableStateOf<Rect?>(null) }
    var firstBoardThumbnailRectInRoot by remember(course.id, selectedTab) { mutableStateOf<Rect?>(null) }
    var boardNotesPhotoCount by remember(course.id) { mutableIntStateOf(0) }
    var boardNotesSelectionMode by remember(course.id, selectedTab) { mutableStateOf(false) }
    var boardNotesViewerOpen by remember(course.id, selectedTab) { mutableStateOf(false) }
    var boardNotesIntroStep by remember(course.id, selectedTab) { mutableIntStateOf(0) }
    var isSnapBoardTutorialActive by remember(course.id, selectedTab) { mutableStateOf(false) }

    // Keep companions quiet while the opt-in Snap Board walkthrough is visible.
    androidx.compose.runtime.DisposableEffect(isSnapBoardTutorialActive) {
        com.unideck.app.ui.components.CompanionSessionStore.setTutorialActive(isSnapBoardTutorialActive)
        onDispose {
            com.unideck.app.ui.components.CompanionSessionStore.setTutorialActive(false)
        }
    }
    val showSyllabusTutorial = !showAuditLogView &&
        selectedTab == SubjectDetailTab.SYLLABUS &&
        !isReadOnly &&
        !preferences.hasSeenSyllabusTutorial &&
        actionRowRectInRoot.isValidSpotlightBounds()
    val showCramModeSpotlight = !showAuditLogView &&
        !showSyllabusTutorial &&
        selectedTab == SubjectDetailTab.SYLLABUS &&
        !isReadOnly &&
        showCramModeTutorial &&
        cramModeButtonRectInRoot.isValidSpotlightBounds()
    val showBaselineSpotlight = !showAuditLogView &&
        !showSyllabusTutorial &&
        !showCramModeSpotlight &&
        !showBaselineSheet &&
        selectedTab == SubjectDetailTab.OVERVIEW &&
        !isReadOnly &&
        !preferences.hasSeenBaselineTutorial &&
        baselinePillRectInRoot.isValidSpotlightBounds()
    val localSnapBoardRect = snapBoardButtonRectInRoot?.translate(-rootOriginInRoot)
    val localSaveGalleryRect = saveToGalleryButtonRectInRoot?.translate(-rootOriginInRoot)
    val localFirstThumbRect = firstBoardThumbnailRectInRoot?.translate(-rootOriginInRoot)
    val anyModalOrSheetOpen = showBaselineSheet ||
        showRemainingClassesSheet ||
        showPastePaperSheet ||
        editingExamPaper != null ||
        activeEstimatorPaper != null ||
        showImportPyqDialog ||
        activePyqViewer != null ||
        boardNotesViewerOpen
    val boardNotesTutorialOverlay = com.unideck.app.domain.BoardNotesManager.resolveBoardNotesTutorialOverlay(
        com.unideck.app.domain.BoardNotesTutorialInputs(
            isOverviewTab = selectedTab == SubjectDetailTab.OVERVIEW,
            isReadOnly = isReadOnly,
            isAuditLogVisible = showAuditLogView,
            isOtherSpotlightActive = showSyllabusTutorial || showCramModeSpotlight || showBaselineSpotlight,
            hasSeenBaselineTutorial = preferences.hasSeenBaselineTutorial,
            isBaselineTutorialEligible = !isReadOnly &&
                selectedTab == SubjectDetailTab.OVERVIEW &&
                baselinePillRectInRoot.isValidSpotlightBounds(),
            hasSeenSnapBoardTutorial = preferences.hasSeenSnapBoardTutorial,
            isSnapBoardTutorialActive = isSnapBoardTutorialActive,
            hasSeenBoardMultiSelectTutorial = preferences.hasSeenBoardMultiSelectTutorial,
            isSelectionMode = boardNotesSelectionMode,
            isModalOrSheetOpen = anyModalOrSheetOpen,
            photoCount = boardNotesPhotoCount,
            introStep = boardNotesIntroStep,
            snapBoardTargetVisible = localSnapBoardRect.isRectVisibleInViewport(rootSizePx),
            saveGalleryTargetVisible = localSaveGalleryRect.isRectVisibleInViewport(rootSizePx),
            firstThumbnailTargetVisible = localFirstThumbRect.isRectVisibleInViewport(rootSizePx)
        )
    )
    val isAnySpotlightTutorialActive = showSyllabusTutorial ||
        showCramModeSpotlight ||
        showBaselineSpotlight ||
        boardNotesTutorialOverlay != com.unideck.app.domain.BoardNotesTutorialOverlayType.NONE
    // Do not blur behind the cutout-based Snap Board spotlight so the target button stays razor sharp.
    val shouldBlurBehindSpotlight = showSyllabusTutorial ||
        showCramModeSpotlight ||
        showBaselineSpotlight
    val tutorialBlurRadius by animateDpAsState(
        targetValue = if (shouldBlurBehindSpotlight && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) 12.dp else 0.dp,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "syllabusSpotlightBlur"
    )

    var streakTapCount by remember(course.id) { mutableIntStateOf(0) }
    var lastStreakTapAtMs by remember(course.id) { mutableLongStateOf(0L) }
    var blueFlameActive by remember(course.id) { mutableStateOf(false) }
    var blueFlameTrigger by remember(course.id) { mutableIntStateOf(0) }

    LaunchedEffect(blueFlameTrigger) {
        if (blueFlameTrigger > 0) {
            blueFlameActive = true
            delay(3000L)
            blueFlameActive = false
        }
    }

    LaunchedEffect(course.id) {
        snackbarHostState?.currentSnackbarData?.dismiss()
    }
    DisposableEffect(Unit) {
        onDispose {
            snackbarHostState?.currentSnackbarData?.dismiss()
        }
    }
    LaunchedEffect(filteredHistory) {
        if (expandedLogId != null && filteredHistory.none { it.id == expandedLogId }) {
            expandedLogId = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootOriginInRoot = coords.positionInRoot()
                rootSizePx = coords.size
            }
    ) {
    if (showPastePaperSheet) {
        val componentMaxMarks = remember(course, preferences.theoryComponents, preferences.labComponents) {
            val comps = course.resolvedComponents(preferences.theoryComponents, preferences.labComponents)
            buildMap {
                for (comp in comps) {
                    val matchedCat = com.unideck.app.domain.ExamPaperCategory.entries
                        .firstOrNull { it.matchesComponentId(comp.id) }
                    if (matchedCat != null && comp.maxMarks > 0.0) {
                        put(matchedCat, comp.maxMarks.toFloat())
                    }
                }
            }
        }
        PasteExamPaperSheet(
            componentMaxMarks = componentMaxMarks,
            onDismiss = { showPastePaperSheet = false },
            onSaveParsed = { parsed ->
                sharedViewModel?.saveExamPaper(
                    com.unideck.app.data.local.ExamPaperEntity(
                        courseId = course.id,
                        semesterId = course.semesterId,
                        title = parsed.title,
                        category = parsed.category.name,
                        yearTag = parsed.year,
                        maxMarks = parsed.resolvedMaxMarks(),
                        contentJson = com.unideck.app.domain.ExamPaperCodec.encode(parsed)
                    )
                )
                showPastePaperSheet = false
                uiScope.launch {
                    snackbarHostState?.showSnackbar("Saved \"${parsed.title}\"")
                }
            }
        )
    }

    editingExamPaper?.let { paperEntity ->
        EditExamPaperSheet(
            entity = paperEntity,
            onDismiss = { editingExamPaper = null },
            onSaveEdited = { updated ->
                sharedViewModel?.saveExamPaper(updated)
                editingExamPaper = null
                if (activeEstimatorPaper?.id == updated.id) {
                    activeEstimatorPaper = updated
                }
                uiScope.launch {
                    snackbarHostState?.showSnackbar("Updated \"${updated.title}\"")
                }
            }
        )
    }

    activeEstimatorPaper?.let { paperEntity ->
        ExamPaperEstimatorSheet(
            entity = paperEntity,
            isReadOnly = isReadOnly,
            onDismiss = { activeEstimatorPaper = null },
            onEditPaper = { editingExamPaper = paperEntity },
            onSave = { updated ->
                sharedViewModel?.saveExamPaper(updated)
                activeEstimatorPaper = null
                uiScope.launch {
                    snackbarHostState?.showSnackbar("Estimate saved (on hold until applied in Scores)")
                }
            }
        )
    }

    if (showImportPyqDialog) {
        ImportPyqDialog(
            onDismiss = { showImportPyqDialog = false },
            onPickFile = { label, yearTag, uri ->
                showImportPyqDialog = false
                sharedViewModel?.importPyqFile(
                    semesterId = course.semesterId,
                    courseId = course.id,
                    sourceUri = uri,
                    label = label,
                    yearTag = yearTag
                )
            }
        )
    }

    val pyqExportContext = androidx.compose.ui.platform.LocalContext.current
    val pyqExportScope = rememberCoroutineScope()
    var pendingSafExportPyq by remember { mutableStateOf<Pair<com.unideck.app.data.local.PyqFileEntity, java.io.File>?>(null) }
    val pyqSafExportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("*/*")
    ) { destUri ->
        val pending = pendingSafExportPyq
        pendingSafExportPyq = null
        if (destUri != null && pending != null) {
            pyqExportScope.launch {
                com.unideck.app.domain.PyqExportHelper.exportToUri(pyqExportContext, pending.second, destUri)
                    .onSuccess {
                        android.widget.Toast.makeText(pyqExportContext, "Saved to device", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    .onFailure { err ->
                        android.widget.Toast.makeText(
                            pyqExportContext,
                            err.localizedMessage ?: "Could not save file",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
            }
        }
    }
    val handleSavePyqToDevice: (com.unideck.app.data.local.PyqFileEntity) -> Unit = { pyqEntity ->
        val srcFile = sharedViewModel?.getPyqFile(pyqEntity)
        if (srcFile == null || !srcFile.isFile || srcFile.length() <= 0L) {
            android.widget.Toast.makeText(
                pyqExportContext,
                "Source file is missing on this device",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            pyqExportScope.launch {
                com.unideck.app.domain.PyqExportHelper.exportToDownloads(
                    context = pyqExportContext,
                    sourceFile = srcFile,
                    courseCode = course.code.ifBlank { course.shortName.orEmpty().ifBlank { course.name } },
                    title = pyqEntity.label,
                    yearTag = pyqEntity.yearTag,
                    fileType = pyqEntity.fileType
                ).onSuccess { location ->
                    android.widget.Toast.makeText(
                        pyqExportContext,
                        "Saved to $location",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }.onFailure { err ->
                    android.widget.Toast.makeText(
                        pyqExportContext,
                        err.localizedMessage ?: "Could not save file",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
        } else {
            val exportName = com.unideck.app.domain.PyqExportHelper.buildExportFileName(
                title = pyqEntity.label,
                yearTag = pyqEntity.yearTag,
                sourceFileName = srcFile.name
            )
            pendingSafExportPyq = pyqEntity to srcFile
            pyqSafExportLauncher.launch(exportName)
        }
    }

    editingPyq?.let { pyqEntity ->
        val pyqFileSize = remember(pyqEntity) {
            runCatching {
                sharedViewModel?.getPyqFile(pyqEntity)?.takeIf { it.isFile }?.length()
            }.getOrNull()
        }
        EditPyqDialog(
            entity = pyqEntity,
            fileSizeBytes = pyqFileSize,
            onDismiss = { editingPyq = null },
            onSave = { updatedLabel, updatedYearTag ->
                val updated = pyqEntity.copy(
                    label = updatedLabel,
                    yearTag = updatedYearTag
                )
                sharedViewModel?.updatePyqFile(updated)
                if (activePyqViewer?.id == updated.id) {
                    activePyqViewer = updated
                }
                editingPyq = null
            }
        )
    }

    activePyqViewer?.let { pyqEntity ->
        val pyqFile = sharedViewModel?.getPyqFile(pyqEntity)
        if (pyqFile != null) {
            PyqViewerDialog(
                entity = pyqEntity,
                file = pyqFile,
                onSaveToDevice = { handleSavePyqToDevice(pyqEntity) },
                onDismiss = { activePyqViewer = null }
            )
        }
    }

    if (showBaselineSheet && !isReadOnly) {
        val loggedPresent = (stats.present - course.initialAttended).coerceAtLeast(0)
        val loggedTotal = (stats.totalCounted - course.initialTotal).coerceAtLeast(0)
        AttendanceBaselineBottomSheet(
            course = course,
            loggedPresent = loggedPresent,
            loggedTotal = loggedTotal,
            effectiveThreshold = effectiveThreshold,
            onDismiss = { showBaselineSheet = false },
            onSave = { attended, total ->
                haptics.confirm()
                onSaveCourseBaseline(course, attended, total)
                showBaselineSheet = false
            }
        )
    }

    Scaffold(
        modifier = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
            tutorialBlurRadius > 0.5.dp &&
            !showAuditLogView
        ) {
            Modifier.blur(tutorialBlurRadius)
        } else {
            Modifier
        },
        snackbarHost = {
            snackbarHostState?.let { SnackbarHost(it) }
        },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = course.code,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = course.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            snackbarHostState?.currentSnackbarData?.dismiss()
                            onBack()
                        },
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!isReadOnly) {
                        IconButton(onClick = {
                            snackbarHostState?.currentSnackbarData?.dismiss()
                            onEditCourse(course)
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Course")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
            contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isReadOnly) {
                item(key = "detail_archived_banner") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        ArchivedSemesterBanner(onUnlock = onUnlockArchived)
                    }
                }
            }

            // 1. Hero Header with Split-Decimal 44sp + 20sp Typography
            item(key = "hero_header") {
                val (wholePart, decimalPart) = if (stats.totalCounted == 0) {
                    "--" to ""
                } else {
                    PercentageFormatter.splitCourseParts(stats.present, stats.totalCounted)
                }
                val accent = if (stats.totalCounted == 0) cs.primary else healthColor(stats.health)

                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    HeroTintCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "ATTENDANCE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = cs.primary
                                )
                                val isClutch75 = stats.totalCounted > 0 &&
                                    PercentageFormatter.formatCourse(stats.present, stats.totalCounted) == "75.0%"
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                fontSize = 44.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = (-0.8).sp,
                                                fontFeatureSettings = TABULAR_NUMS,
                                                color = cs.onSurface
                                            )
                                        ) {
                                            append(wholePart)
                                        }
                                        withStyle(
                                            SpanStyle(
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFeatureSettings = TABULAR_NUMS,
                                                color = accent
                                            )
                                        ) {
                                            append(decimalPart)
                                        }
                                    },
                                    modifier = Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        if (isClutch75) {
                                            uiScope.launch {
                                                haptics.tick()
                                                delay(65L)
                                                haptics.confirm()
                                                if (snackbarHostState != null) {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    snackbarHostState.showSnackbar("Living on the edge.")
                                                } else {
                                                    Toast.makeText(context, "Living on the edge.", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${stats.present}/${stats.totalCounted} classes",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "Required: $effectiveThreshold%",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                    color = cs.onSurfaceVariant
                                )
                                val hasBaseline = course.initialTotal > 0 || course.initialAttended > 0
                                Box(
                                    contentAlignment = Alignment.CenterEnd,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = !isReadOnly) {
                                            haptics.tick()
                                            showBaselineSheet = true
                                        }
                                        .testTag("detail_offset_badge")
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (hasBaseline) cs.primaryContainer else cs.surfaceContainerHigh,
                                        modifier = Modifier.onGloballyPositioned { coords ->
                                            val rect = coords.boundsInRoot()
                                            if (rect.isValidSpotlightBounds()) {
                                                baselinePillRectInRoot = rect
                                            }
                                        }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = null,
                                                tint = if (hasBaseline) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = if (hasBaseline) {
                                                    "Baseline +${course.initialAttended}/${course.initialTotal}"
                                                } else {
                                                    "Set baseline"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFeatureSettings = TABULAR_NUMS
                                                ),
                                                color = if (hasBaseline) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = {
                                if (stats.totalCounted == 0) 0f
                                else PercentageFormatter.progressFraction(stats.present, stats.totalCounted)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = accent,
                            trackColor = cs.outline.copy(alpha = if (ext.isDark) 0.35f else 0.45f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (isArchivedSemester) {
                                val range = semester?.formatDateRange()
                                if (range != null && range != "No dates set") {
                                    "Final: ${stats.present}/${stats.totalCounted} classes • $range"
                                } else {
                                    "Final: ${stats.present}/${stats.totalCounted} classes"
                                }
                            } else {
                                stats.statusHint
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        AttendanceActionRow(
                            activeStatus = null,
                            enabled = !isReadOnly,
                            onSelectStatus = { st ->
                                val comp = breakdowns.getOrNull(pagerState.currentPage)?.componentType
                                    ?: if (course.isLab) ComponentType.LAB else ComponentType.LECTURE
                                onLogManualAttendance(course, st, comp)
                            },
                            testTagPrefix = "detail_manual"
                        )
                    }
                }
            }

            // 2. Material 3 Expressive Segmented Tab Row (Overview | Syllabus)
            item(key = "detail_segmented_tabs") {
                SubjectDetailSegmentedTabs(
                    selectedTab = selectedTab,
                    hapticsEnabled = preferences.hapticsEnabled,
                    onSelectTab = { tab ->
                        haptics.tick()
                        snackbarHostState?.currentSnackbarData?.dismiss()
                        selectedTab = tab
                    },
                    onScrubSelectTab = { tab ->
                        snackbarHostState?.currentSnackbarData?.dismiss()
                        selectedTab = tab
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            if (selectedTab == SubjectDetailTab.OVERVIEW) {
                // 3. Smart Pattern Insight Badges
                if (currentStreak >= 2 || worstMissedDayLabel != null || stats.cancelled > 0) {
                    item(key = "insights_badges") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            if (currentStreak >= 2) {
                                val flameTint by animateColorAsState(
                                    targetValue = if (blueFlameActive) Color(0xFF2979FF) else ext.safe,
                                    animationSpec = tween(durationMillis = 220),
                                    label = "blueFlameTint"
                                )
                                SmartInsightBadge(
                                    icon = Icons.Filled.LocalFireDepartment,
                                    text = "$currentStreak-class streak",
                                    containerColor = ext.safe.copy(alpha = 0.14f),
                                    contentColor = ext.safe,
                                    iconTint = flameTint,
                                    onClick = {
                                        val nowMs = System.currentTimeMillis()
                                        val nextCount = if (nowMs - lastStreakTapAtMs <= 1500L) streakTapCount + 1 else 1
                                        lastStreakTapAtMs = nowMs
                                        if (nextCount >= 5) {
                                            streakTapCount = 0
                                            blueFlameTrigger += 1
                                            haptics.confirm()
                                            uiScope.launch {
                                                if (snackbarHostState != null) {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    snackbarHostState.showSnackbar("Academic weapon detected.")
                                                } else {
                                                    Toast.makeText(context, "Academic weapon detected.", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        } else {
                                            streakTapCount = nextCount
                                        }
                                    }
                                )
                            }
                            if (worstMissedDayLabel != null) {
                                SmartInsightBadge(
                                    icon = Icons.Filled.EventBusy,
                                    text = worstMissedDayLabel,
                                    containerColor = ext.margin.copy(alpha = 0.16f),
                                    contentColor = ext.margin
                                )
                            }
                            if (currentStreak < 2 && worstMissedDayLabel == null && stats.cancelled > 0) {
                                SmartInsightBadge(
                                    icon = Icons.Outlined.History,
                                    text = "${stats.cancelled} cancelled",
                                    containerColor = cs.secondaryContainer,
                                    contentColor = cs.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                // 4. Swipeable Components Card (LECTURE / LAB / TUTORIAL)
                item(key = "swipeable_components") {
                    Surface(
                        shape = UniformCardShape,
                        color = ext.cardSurface,
                        border = if (!ext.isDark) BorderStroke(1.dp, ext.cardBorder) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Component Breakdown",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    breakdowns.indices.forEach { i ->
                                        Box(
                                            modifier = Modifier
                                                .size(if (pagerState.currentPage == i) 8.dp else 6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (pagerState.currentPage == i) cs.primary
                                                    else cs.outline
                                                )
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.excludeFromDragBack("subject_detail_component_pager")
                            ) { page ->
                                val item = breakdowns[page]
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = cs.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = item.componentType,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = cs.primary
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = cs.primaryContainer
                                                ) {
                                                    Text(
                                                        text = "Slot Weight ${item.slotWeight}x",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontFeatureSettings = TABULAR_NUMS
                                                        ),
                                                        color = cs.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (item.totalCounted == 0) "--" else PercentageFormatter.formatCourse(item.totalPresent, item.totalCounted),
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFeatureSettings = TABULAR_NUMS
                                                ),
                                                color = cs.onSurface
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            MetricMiniCol("Timetable", "${item.timetablePresent}/${item.timetableTotal}")
                                            MetricMiniCol("Manual", "${item.manualPresent}/${item.manualTotal}")
                                            MetricMiniCol("Total Ratio", "${item.totalPresent}/${item.totalCounted}")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Attendance Trend Card + Live "What-If" Attendance Slider
                item(key = "trend_card") {
                    Surface(
                        shape = UniformCardShape,
                        color = ext.cardSurface,
                        border = if (!ext.isDark) BorderStroke(1.dp, ext.cardBorder) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        snackbarHostState?.currentSnackbarData?.dismiss()
                                        onOpenAnalytics(course.id)
                                    }
                                    .testTag("open_analytics_card")
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Attendance Trend",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (monthlyPct != null) {
                                                "This month: ${PercentageFormatter.formatCourse(monthlyPct)}"
                                            } else {
                                                "This month: --"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                                            color = cs.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Analytics",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.primary
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.ChevronRight,
                                        contentDescription = "Open full analytics",
                                        tint = cs.primary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            AttendanceTrendSparkline(
                                points = trendPoints,
                                thresholdPercent = effectiveThreshold
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(12.dp))

                            WhatIfAttendanceSlider(
                                present = stats.present,
                                total = stats.totalCounted,
                                thresholdPercent = effectiveThreshold,
                                maxRange = if (remainingProjection.remainingClasses > 0) {
                                    remainingProjection.remainingClasses.coerceIn(5, 15)
                                } else {
                                    10
                                },
                                delta = whatIfDelta,
                                onDeltaChange = { newDelta ->
                                    if (newDelta != whatIfDelta) {
                                        haptics.tick()
                                        whatIfDelta = newDelta
                                    }
                                }
                            )
                        }
                    }
                }

                // 6. Semester-End Projection Strip (above Upcoming Classes)
                item(key = "semester_projection_strip") {
                    SemesterEndProjectionStrip(
                        projection = remainingProjection,
                        onRemainingClick = if (remainingProjection.hasSemesterEndDate) {
                            {
                                haptics.tick()
                                showRemainingClassesSheet = true
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // 6.5 Audit Log Preview Strip (above Upcoming Classes)
                item(key = "audit_log_preview_strip") {
                    AuditLogPreviewStrip(
                        latestLog = sortedHistory.firstOrNull(),
                        totalCount = courseLogs.size,
                        auditDateFmt = auditDateFmt,
                        onClick = {
                            haptics.tick()
                            snackbarHostState?.currentSnackbarData?.dismiss()
                            showAuditLogView = true
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // 6.75 Board Notes Section (grouped by date, newest first, 3-column grid)
                item(key = "board_notes_section") {
                    BoardNotesOverviewSection(
                        course = course,
                        snackbarHostState = snackbarHostState,
                        showSnapBoardTutorialTrigger = !isReadOnly &&
                            !preferences.hasSeenSnapBoardTutorial &&
                            !isSnapBoardTutorialActive,
                        onStartSnapBoardTutorial = {
                            boardNotesIntroStep = 0
                            isSnapBoardTutorialActive = true
                        },
                        onPhotoCountChanged = { count -> boardNotesPhotoCount = count },
                        onSelectionModeChanged = { active -> boardNotesSelectionMode = active },
                        onViewerOpenChanged = { open -> boardNotesViewerOpen = open },
                        onSnapBoardBoundsChanged = { rect -> snapBoardButtonRectInRoot = rect },
                        onSaveGalleryBoundsChanged = { rect -> saveToGalleryButtonRectInRoot = rect },
                        onFirstThumbnailBoundsChanged = { rect -> firstBoardThumbnailRectInRoot = rect },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // 7. Upcoming Classes
                item(key = "upcoming_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Upcoming Classes",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onBackground
                        )
                        if (upcoming.isNotEmpty()) {
                            Text(
                                text = "Next ${upcoming.size}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }

                if (upcoming.isEmpty()) {
                    item(key = "no_upcoming") {
                        val emptyMessage = when {
                            hasSemesterEnded && semesterEndDate != null ->
                                "Semester ended on ${semesterEndDate.format(endDateFmt)} • No upcoming classes"
                            isSemesterCompleted ->
                                "Semester marked completed • No upcoming classes"
                            else ->
                                "No weekly timetable slots configured for ${course.code} yet."
                        }
                        Surface(
                            shape = UniformCardShape,
                            color = ext.cardSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = emptyMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    item(key = "upcoming_list") {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            upcoming.forEachIndexed { idx, (date, slot) ->
                                val daysUntil = ChronoUnit.DAYS.between(today, date).toInt().coerceAtLeast(0)
                                val relativeLabel = when (daysUntil) {
                                    0 -> "Today"
                                    1 -> "Tomorrow"
                                    else -> "In ${daysUntil}d"
                                }
                                val (relBg, relFg) = when (daysUntil) {
                                    0 -> cs.primaryContainer to cs.onPrimaryContainer
                                    1 -> cs.secondaryContainer to cs.onSecondaryContainer
                                    else -> cs.surfaceContainerHigh to cs.onSurfaceVariant
                                }
                                val (compBg, compFg) = when (slot.componentType.uppercase()) {
                                    ComponentType.LAB -> cs.tertiaryContainer to cs.onTertiaryContainer
                                    ComponentType.TUTORIAL -> cs.secondaryContainer to cs.onSecondaryContainer
                                    else -> cs.primaryContainer.copy(alpha = 0.75f) to cs.onPrimaryContainer
                                }

                                ExpressiveGroupedCard(index = idx, count = upcoming.size) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = cs.surfaceContainerHigh
                                                ) {
                                                    Text(
                                                        text = date.format(upcomingDateFmt),
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontFeatureSettings = TABULAR_NUMS
                                                        ),
                                                        color = cs.onSurface,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = relBg
                                                ) {
                                                    Text(
                                                        text = relativeLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontFeatureSettings = TABULAR_NUMS
                                                        ),
                                                        color = relFg,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = compBg
                                            ) {
                                                Text(
                                                    text = slot.componentType,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.ExtraBold
                                                    ),
                                                    color = compFg,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Filled.Schedule,
                                                    contentDescription = null,
                                                    tint = cs.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "${AcademicCalculator.formatMinutes(slot.startTime, preferences.use24HourFormat)} – ${AcademicCalculator.formatMinutes(slot.endTime, preferences.use24HourFormat)}",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontFeatureSettings = TABULAR_NUMS
                                                    ),
                                                    color = cs.onSurface
                                                )
                                            }
                                            if (slot.roomNumber.isNotBlank()) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Filled.LocationOn,
                                                        contentDescription = null,
                                                        tint = cs.onSurfaceVariant,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = "Room ${slot.roomNumber}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = cs.onSurfaceVariant,
                                                        maxLines = 1,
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
                }
            } else if (selectedTab == SubjectDetailTab.SYLLABUS) {
                syllabusTabItems(
                    course = course,
                    modules = syllabusModules,
                    state = syllabusTabState,
                    isReadOnly = isReadOnly,
                    progressMode = preferences.syllabusProgressMode,
                    onUpdateModules = onUpdateSyllabus,
                    onShareAsText = {
                        shareSyllabusPlainText(context, course, syllabusModules, preferences.syllabusProgressMode)
                    },
                    onAttachPdf = { moduleId ->
                        syllabusTabState.pendingPdfModuleId = moduleId
                    },
                    onOpenPdf = { uriString ->
                        openLocalSyllabusPdf(context, uriString) { errMsg ->
                            uiScope.launch { snackbarHostState?.showSnackbar(errMsg) }
                        }
                    },
                    onActionRowBoundsChanged = { rect ->
                        if (rect.isValidSpotlightBounds()) actionRowRectInRoot = rect
                    },
                    onExamScopeBoundsChanged = { rect ->
                        if (rect.isValidSpotlightBounds()) examScopeRectInRoot = rect
                    },
                    onCramModeBoundsChanged = { rect ->
                        if (rect.isValidSpotlightBounds()) cramModeButtonRectInRoot = rect
                    },
                    onCramModeTap = {
                        if (!preferences.hasSeenCramModeTutorial && cramModeButtonRectInRoot.isValidSpotlightBounds()) {
                            cramModeTutorialStep = 0
                            showCramModeTutorial = true
                        } else {
                            syllabusTabState.cramMode = !syllabusTabState.cramMode
                        }
                    }
                )
            } else {
                examsTabItems(
                    course = course,
                    examPapers = courseExamPapers,
                    pyqFiles = coursePyqFiles,
                    isReadOnly = isReadOnly,
                    onOpenPasteSheet = { showPastePaperSheet = true },
                    onImportPyqClick = { showImportPyqDialog = true },
                    onOpenPaperEstimator = { activeEstimatorPaper = it },
                    onEditPaper = { editingExamPaper = it },
                    onDeletePaper = { sharedViewModel?.deleteExamPaper(it) },
                    onOpenPyqViewer = { activePyqViewer = it },
                    onEditPyq = { editingPyq = it },
                    onSavePyqToDevice = handleSavePyqToDevice,
                    onDeletePyq = { sharedViewModel?.deletePyqFile(it) }
                )
            }
        }
        if (syllabusTabState.courseMasteryConfettiBurstId > 0) {
            SyllabusGeometricConfettiOverlay(
                burstId = syllabusTabState.courseMasteryConfettiBurstId,
                onFinished = { syllabusTabState.courseMasteryConfettiBurstId = 0 },
                modifier = Modifier.matchParentSize()
            )
        }
        }
    }

        AnimatedVisibility(
            visible = showAuditLogView,
            enter = fadeIn(tween(190, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(150, easing = FastOutSlowInEasing))
        ) {
            BackHandler(enabled = showAuditLogView) {
                showAuditLogView = false
            }
            CourseAuditLogSubView(
                course = course,
                courseLogs = courseLogs,
                filteredHistory = filteredHistory,
                selectedFilter = selectedFilter,
                filterCounts = filterCounts,
                expandedLogId = expandedLogId,
                isReadOnly = isReadOnly,
                use24HourFormat = preferences.use24HourFormat,
                auditDateFmt = auditDateFmt,
                snackbarHostState = snackbarHostState,
                onBack = { showAuditLogView = false },
                onSelectFilter = { filter ->
                    selectedFilter = filter
                    expandedLogId = null
                },
                onToggleExpanded = { logId ->
                    expandedLogId = if (expandedLogId == logId) null else logId
                },
                onUpdateLogStatus = { logId, statusKey ->
                    onUpdateLogStatus(logId, statusKey)
                    expandedLogId = null
                },
                onDeleteLog = onDeleteLog
            )
        }

        AnimatedVisibility(
            visible = showSyllabusTutorial,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            val localActionRect = actionRowRectInRoot?.translate(-rootOriginInRoot)
            if (localActionRect.isValidSpotlightBounds()) {
                val localExamRect = examScopeRectInRoot?.translate(-rootOriginInRoot)
                    ?.takeIf { it.isValidSpotlightBounds() }
                val localCramRect = cramModeButtonRectInRoot?.translate(-rootOriginInRoot)
                    ?.takeIf { it.isValidSpotlightBounds() }
                val availableSteps = buildList {
                    add(0)
                    if (localExamRect != null) add(1)
                    if (localCramRect != null) add(2)
                }
                val activeStepIndex = syllabusTutorialStep.coerceIn(0, availableSteps.lastIndex)
                val activeStepValue = availableSteps[activeStepIndex]
                SyllabusSpotlightTutorialOverlay(
                    actionRowRectInLocal = localActionRect!!,
                    examScopeRectInLocal = localExamRect,
                    cramModeRectInLocal = localCramRect,
                    step = syllabusTutorialStep,
                    onNext = {
                        if (activeStepIndex < availableSteps.lastIndex) {
                            syllabusTutorialStep = activeStepIndex + 1
                        }
                    },
                    onSkip = {
                        onMarkSyllabusTutorialSeen(activeStepValue == 2)
                    },
                    onFinish = {
                        onMarkSyllabusTutorialSeen(activeStepValue == 2)
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = showCramModeSpotlight,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            val localCramRect = cramModeButtonRectInRoot?.translate(-rootOriginInRoot)
            if (localCramRect.isValidSpotlightBounds()) {
                CramModeSpotlightTutorialOverlay(
                    buttonRectInLocal = localCramRect!!,
                    step = cramModeTutorialStep,
                    onNext = { cramModeTutorialStep = 1 },
                    onSkip = {
                        showCramModeTutorial = false
                        onMarkCramModeTutorialSeen()
                    },
                    onFinish = {
                        showCramModeTutorial = false
                        onMarkCramModeTutorialSeen()
                        syllabusTabState.cramMode = true
                    },
                    onTapHighlightedButton = {
                        showCramModeTutorial = false
                        onMarkCramModeTutorialSeen()
                        syllabusTabState.cramMode = true
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = showBaselineSpotlight,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            val localBaselineRect = baselinePillRectInRoot?.translate(-rootOriginInRoot)
            if (localBaselineRect.isValidSpotlightBounds()) {
                val hasBaselineNow = course.initialTotal > 0 || course.initialAttended > 0
                val baselineLabel = if (hasBaselineNow) {
                    "Baseline +${course.initialAttended}/${course.initialTotal}"
                } else {
                    "Set baseline"
                }
                BaselineSpotlightTutorialOverlay(
                    pillRectInLocal = localBaselineRect!!,
                    pillLabel = baselineLabel,
                    hasBaseline = hasBaselineNow,
                    onDismiss = onMarkBaselineTutorialSeen,
                    onTapHighlightedPill = {
                        onMarkBaselineTutorialSeen()
                        showBaselineSheet = true
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = boardNotesTutorialOverlay != com.unideck.app.domain.BoardNotesTutorialOverlayType.NONE,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            when (boardNotesTutorialOverlay) {
                com.unideck.app.domain.BoardNotesTutorialOverlayType.SNAP_BOARD_INTRO_STEP_1 -> {
                    val target = localSnapBoardRect
                    if (target.isValidSpotlightBounds()) {
                        BoardNotesSpotlightTutorialOverlay(
                            targetRectInLocal = target!!,
                            viewportSizePx = rootSizePx,
                            cornerRadiusDp = 50.dp,
                            stepLabel = "1 / 2",
                            title = "Snap the Board",
                            body = "Capture class board photos right from this subject. Each photo is saved offline and named automatically by course, date, and class number.",
                            primaryButtonText = "Next",
                            showSkip = true,
                            onSkip = {
                                isSnapBoardTutorialActive = false
                                onMarkSnapBoardTutorialSeen()
                            },
                            onPrimary = {
                                if (localSaveGalleryRect.isRectVisibleInViewport(rootSizePx)) {
                                    boardNotesIntroStep = 1
                                } else {
                                    isSnapBoardTutorialActive = false
                                    onMarkSnapBoardTutorialSeen()
                                }
                            },
                            onBack = {
                                isSnapBoardTutorialActive = false
                                onMarkSnapBoardTutorialSeen()
                            },
                            testTag = "board_notes_tutorial_step1"
                        )
                    }
                }
                com.unideck.app.domain.BoardNotesTutorialOverlayType.SNAP_BOARD_INTRO_STEP_2 -> {
                    val target = localSaveGalleryRect
                    if (target.isValidSpotlightBounds()) {
                        BoardNotesSpotlightTutorialOverlay(
                            targetRectInLocal = target!!,
                            viewportSizePx = rootSizePx,
                            cornerRadiusDp = 12.dp,
                            stepLabel = "2 / 2",
                            title = "Save or Export as PDF",
                            body = "Save 1 or 2 snapshots straight to your UniDeck album in Gallery. With 3+ photos, select them to merge into one offline PDF in Downloads/UniDeck/.",
                            primaryButtonText = "Got it",
                            showSkip = true,
                            onSkip = {
                                isSnapBoardTutorialActive = false
                                onMarkSnapBoardTutorialSeen()
                            },
                            onPrimary = {
                                isSnapBoardTutorialActive = false
                                onMarkSnapBoardTutorialSeen()
                            },
                            onBack = {
                                isSnapBoardTutorialActive = false
                                onMarkSnapBoardTutorialSeen()
                            },
                            testTag = "board_notes_tutorial_step2"
                        )
                    }
                }
                com.unideck.app.domain.BoardNotesTutorialOverlayType.HOLD_TO_SELECT_TIP -> {
                    val target = localFirstThumbRect
                    if (target.isValidSpotlightBounds()) {
                        BoardNotesSpotlightTutorialOverlay(
                            targetRectInLocal = target!!,
                            viewportSizePx = rootSizePx,
                            cornerRadiusDp = 12.dp,
                            stepLabel = null,
                            title = "Hold to Select",
                            body = "Press and hold any snapshot to select multiple photos, use Select All, or tap once to view full screen.",
                            primaryButtonText = "Got it",
                            showSkip = false,
                            onSkip = onMarkBoardMultiSelectTutorialSeen,
                            onPrimary = onMarkBoardMultiSelectTutorialSeen,
                            onBack = onMarkBoardMultiSelectTutorialSeen,
                            testTag = "board_notes_tutorial_multiselect"
                        )
                    }
                }
                com.unideck.app.domain.BoardNotesTutorialOverlayType.NONE -> Unit
            }
        }
    }

    if (showRemainingClassesSheet) {
        RemainingClassesModalBottomSheet(
            projection = remainingProjection,
            today = today,
            use24HourFormat = preferences.use24HourFormat,
            dateFormatter = upcomingDateFmt,
            onDismiss = { showRemainingClassesSheet = false }
        )
    }

    SyllabusTabOverlays(
        course = course,
        modules = syllabusModules,
        state = syllabusTabState,
        snackbarHostState = snackbarHostState,
        onUpdateModules = onUpdateSyllabus
    )
}

@Composable
private fun SubjectDetailSegmentedTabs(
    selectedTab: SubjectDetailTab,
    hapticsEnabled: Boolean,
    onSelectTab: (SubjectDetailTab) -> Unit,
    onScrubSelectTab: (SubjectDetailTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val pillFraction = remember {
        Animatable(selectedTab.ordinal.toFloat())
    }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTab) {
        if (!isDragging) {
            pillFraction.animateTo(
                targetValue = selectedTab.ordinal.toFloat(),
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f)
            )
        }
    }

    val velocityStretch = (abs(pillFraction.velocity).coerceIn(0f, 3f) / 3f)
    val arcStretch = sin(PI * (pillFraction.value % 1f).coerceIn(0f, 1f)).toFloat()
    val motionStretch = ((velocityStretch * 0.65f) + (arcStretch * 0.35f)).coerceIn(0f, 1f)

    val capsuleShape = RoundedCornerShape(50)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(capsuleShape)
            .background(cs.surfaceContainerHigh.copy(alpha = 0.72f))
            .border(
                width = 1.dp,
                color = cs.outlineVariant.copy(alpha = 0.22f),
                shape = capsuleShape
            )
            .excludeFromDragBack("subject_detail_overview_audit_tabs")
    ) {
        val tabCount = SubjectDetailTab.entries.size.coerceAtLeast(1)
        val maxTabIndex = SubjectDetailTab.entries.lastIndex.coerceAtLeast(0)
        val innerWidth = (maxWidth - 8.dp).coerceAtLeast(0.dp)
        val pillWidth = innerWidth / tabCount.toFloat()
        val pillWidthPx = with(density) { pillWidth.toPx() }.coerceAtLeast(1f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .pointerInput(pillWidthPx, maxTabIndex, hapticsEnabled) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val touchSlop = viewConfiguration.touchSlop
                        var totalDx = 0f
                        var totalDy = 0f
                        var locked = false
                        var startFraction = pillFraction.value.coerceIn(0f, maxTabIndex.toFloat())
                        var velocityTracker: VelocityTracker? = null
                        var lastCrossedTab = SubjectDetailTab.entries[
                            kotlin.math.round(startFraction).toInt().coerceIn(0, maxTabIndex)
                        ]

                        try {
                            while (!locked) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: return@awaitEachGesture
                                if (!change.pressed) return@awaitEachGesture
                                if (change.isConsumed) return@awaitEachGesture

                                val delta = change.positionChange()
                                totalDx += delta.x
                                totalDy += delta.y

                                if (abs(totalDy) > touchSlop && abs(totalDy) * 1.15f >= abs(totalDx)) {
                                    return@awaitEachGesture
                                }

                                if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy)) {
                                    locked = true
                                    isDragging = true
                                    startFraction = pillFraction.value
                                    velocityTracker = VelocityTracker().apply {
                                        addPointerInputChange(change)
                                    }
                                    change.consume()
                                    val nextFrac = (startFraction + totalDx / pillWidthPx).coerceIn(0f, maxTabIndex.toFloat())
                                    scope.launch { pillFraction.snapTo(nextFrac) }
                                }
                            }

                            val tracker = velocityTracker ?: VelocityTracker()
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) {
                                    if (change != null) {
                                        tracker.addPointerInputChange(change)
                                        change.consume()
                                    }
                                    val vx = tracker.calculateVelocity().x
                                    val baseIdx = kotlin.math.round(startFraction).toInt().coerceIn(0, maxTabIndex)
                                    val nearestIdx = kotlin.math.round(pillFraction.value).toInt().coerceIn(0, maxTabIndex)
                                    val targetIdx = when {
                                        vx > 250f -> (baseIdx + 1).coerceAtMost(maxTabIndex)
                                        vx < -250f -> (baseIdx - 1).coerceAtLeast(0)
                                        else -> nearestIdx
                                    }
                                    val targetTab = SubjectDetailTab.entries[targetIdx]
                                    isDragging = false
                                    onScrubSelectTab(targetTab)
                                    scope.launch {
                                        pillFraction.animateTo(
                                            targetValue = targetTab.ordinal.toFloat(),
                                            animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f)
                                        )
                                    }
                                    return@awaitEachGesture
                                }

                                tracker.addPointerInputChange(change)
                                totalDx += change.positionChange().x
                                change.consume()

                                val nextFrac = (startFraction + totalDx / pillWidthPx).coerceIn(0f, maxTabIndex.toFloat())
                                scope.launch { pillFraction.snapTo(nextFrac) }

                                val crossedIdx = kotlin.math.round(nextFrac).toInt().coerceIn(0, maxTabIndex)
                                val crossedTab = SubjectDetailTab.entries[crossedIdx]
                                if (crossedTab != lastCrossedTab) {
                                    lastCrossedTab = crossedTab
                                    if (hapticsEnabled) {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onScrubSelectTab(crossedTab)
                                }
                            }
                        } catch (e: CancellationException) {
                            isDragging = false
                            val settleTarget = selectedTab.ordinal.toFloat()
                            scope.launch {
                                pillFraction.animateTo(
                                    targetValue = settleTarget,
                                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f)
                                )
                            }
                            throw e
                        }
                    }
                }
        ) {
            // Sliding Liquid Glass Lens
            val topRimAlpha = (0.42f + 0.15f * motionStretch).coerceAtMost(1f)
            Box(
                modifier = Modifier
                    .width(pillWidth)
                    .height(42.dp)
                    .graphicsLayer {
                        translationX = pillWidthPx * pillFraction.value
                        transformOrigin = TransformOrigin.Center
                        scaleX = 1f + 0.08f * motionStretch
                        scaleY = 1f - 0.06f * motionStretch
                    }
                    .clip(capsuleShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                cs.primaryContainer.copy(alpha = 0.42f),
                                cs.primary.copy(alpha = 0.22f)
                            )
                        )
                    )
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.20f),
                                Color.Transparent,
                                cs.primary.copy(alpha = 0.14f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = topRimAlpha),
                                cs.primary.copy(alpha = 0.35f),
                                Color.White.copy(alpha = 0.12f)
                            )
                        ),
                        shape = capsuleShape
                    )
            )

            // Foreground Tab Labels & Icons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubjectDetailTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    val fg by animateColorAsState(
                        targetValue = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        label = "detailTabFg_${tab.name}"
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(capsuleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelectTab(tab) }
                            .padding(horizontal = 4.dp)
                            .testTag("detail_tab_${tab.name.lowercase()}"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (tab) {
                                SubjectDetailTab.OVERVIEW -> Icons.Outlined.Dashboard
                                SubjectDetailTab.SYLLABUS -> Icons.Outlined.MenuBook
                                SubjectDetailTab.EXAMS -> Icons.Outlined.Description
                            },
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            ),
                            color = fg,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditLogPreviewStrip(
    latestLog: AttendanceLogEntity?,
    totalCount: Int,
    auditDateFmt: DateTimeFormatter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current

    Surface(
        shape = UniformCardShape,
        color = ext.cardSurface,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(UniformCardShape)
            .clickable(onClick = onClick)
            .testTag("audit_log_preview_strip")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Audit Log",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface
                    )
                    Surface(
                        shape = CircleShape,
                        color = cs.secondaryContainer
                    ) {
                        Text(
                            text = "$totalCount",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open Audit Log",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (latestLog == null) {
                Text(
                    text = "No classes logged yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            } else {
                val normalizedStatus = AttendanceStatus.normalize(latestLog.status)
                val (statusBg, statusFg, statusLabel) = when (normalizedStatus) {
                    AttendanceStatus.PRESENT -> Triple(cs.primaryContainer, cs.onPrimaryContainer, "Present")
                    AttendanceStatus.ABSENT -> Triple(cs.errorContainer, cs.onErrorContainer, "Absent")
                    else -> Triple(cs.secondaryContainer, cs.onSecondaryContainer, "Cancelled")
                }
                val dateText = LocalDate.ofEpochDay(latestLog.dateEpochDay).format(auditDateFmt)
                val compText = latestLog.componentType.lowercase().replaceFirstChar { it.uppercase() }
                val noteText = latestLog.note.trim().takeIf { it.isNotEmpty() }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = statusBg
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = statusFg,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = buildString {
                            append(dateText)
                            append(" • ")
                            append(compText)
                            if (noteText != null) {
                                append(" • ")
                                append(noteText)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseAuditLogSubView(
    course: CourseEntity,
    courseLogs: List<AttendanceLogEntity>,
    filteredHistory: List<AttendanceLogEntity>,
    selectedFilter: AuditLogFilter,
    filterCounts: Map<AuditLogFilter, Int>,
    expandedLogId: Long?,
    isReadOnly: Boolean,
    use24HourFormat: Boolean,
    auditDateFmt: DateTimeFormatter,
    snackbarHostState: SnackbarHostState?,
    onBack: () -> Unit,
    onSelectFilter: (AuditLogFilter) -> Unit,
    onToggleExpanded: (Long) -> Unit,
    onUpdateLogStatus: (Long, String) -> Unit,
    onDeleteLog: (Long) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()

    Scaffold(
        containerColor = cs.background,
        snackbarHost = {
            snackbarHostState?.let { SnackbarHost(it) }
        },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Audit Log",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${course.code} • ${course.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    val backInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onBack()
                        },
                        interactionSource = backInteraction,
                        modifier = Modifier.testTag("audit_log_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Overview",
                            modifier = Modifier.expressiveIconTap(
                                type = IconAnimationType.BACK_NUDGE,
                                interactionSource = backInteraction
                            )
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "log_history_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Attendance Audit Log (${courseLogs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onBackground
                        )
                        if (courseLogs.isNotEmpty() && !isReadOnly) {
                            Text(
                                text = "Tap any entry to fix",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    if (courseLogs.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .excludeFromDragBack("subject_detail_audit_log_filters")
                                .testTag("audit_log_filter_row")
                        ) {
                            items(
                                items = AuditLogFilter.entries,
                                key = { it.name }
                            ) { filter ->
                                val count = filterCounts[filter] ?: 0
                                val isSelected = selectedFilter == filter
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        haptics.tick()
                                        snackbarHostState?.currentSnackbarData?.dismiss()
                                        onSelectFilter(filter)
                                    },
                                    label = {
                                        Text(
                                            text = if (filter == AuditLogFilter.ALL || count > 0) {
                                                "${filter.label} ($count)"
                                            } else {
                                                filter.label
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontFeatureSettings = TABULAR_NUMS
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    modifier = Modifier.testTag("audit_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            if (courseLogs.isEmpty()) {
                item(key = "empty_log_history") {
                    Surface(
                        shape = UniformCardShape,
                        color = ext.cardSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "No attendance logs recorded for ${course.code} yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else if (filteredHistory.isEmpty()) {
                item(key = "empty_filtered_audit_log") {
                    Surface(
                        shape = UniformCardShape,
                        color = ext.cardSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "No ${selectedFilter.label} entries found for ${course.code}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = filteredHistory,
                    key = { _, log -> "audit_log_${log.id}" },
                    contentType = { _, _ -> "audit_log_row" }
                ) { idx, log ->
                    val isExpanded = !isReadOnly && expandedLogId == log.id
                    val normalizedStatus = AttendanceStatus.normalize(log.status)
                    val (pillFill, pillContent, statusLabel) = when (normalizedStatus) {
                        AttendanceStatus.PRESENT -> Triple(cs.primaryContainer, cs.onPrimaryContainer, "Pre")
                        AttendanceStatus.ABSENT -> Triple(cs.errorContainer, cs.onErrorContainer, "Abs")
                        else -> Triple(cs.secondaryContainer, cs.onSecondaryContainer, "Can")
                    }

                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        ExpressiveGroupedCard(
                            index = idx,
                            count = filteredHistory.size,
                            onClick = if (isReadOnly) null else {
                                {
                                    haptics.tick()
                                    snackbarHostState?.currentSnackbarData?.dismiss()
                                    onToggleExpanded(log.id)
                                }
                            },
                            modifier = Modifier.testTag("log_history_row_${log.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = LocalDate.ofEpochDay(log.dateEpochDay).format(auditDateFmt),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = cs.onSurface
                                    )
                                    val compText = log.componentType.lowercase().replaceFirstChar { it.uppercase() }
                                    val originText = when {
                                        log.isExtraClass -> "Extra Class"
                                        log.isManualEntry -> "Manual"
                                        else -> "Timetable"
                                    }
                                    val startMinutes = log.customStartTime
                                    val endMinutes = log.customEndTime
                                    val timeRangeText = if (startMinutes != null && endMinutes != null) {
                                        "${AcademicCalculator.formatMinutes(startMinutes, use24HourFormat)} – ${AcademicCalculator.formatMinutes(endMinutes, use24HourFormat)}"
                                    } else {
                                        null
                                    }
                                    Text(
                                        text = listOfNotNull(compText, originText, timeRangeText).joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (log.note.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.StickyNote2,
                                                contentDescription = null,
                                                tint = cs.primary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = log.note,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = pillFill
                                    ) {
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = pillContent,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (!isReadOnly) {
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = if (isExpanded) "Collapse editor" else "Edit log entry",
                                            tint = cs.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HorizontalDivider(color = cs.outline.copy(alpha = 0.35f))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AttendancePillOrder.forEach { (statusKey, pillLabel) ->
                                            val (activeBg, activeFg) = ext.attendanceActiveColors(statusKey)
                                            val suffix = when (statusKey) {
                                                AttendanceStatus.CANCELLED -> "cancelled"
                                                AttendanceStatus.ABSENT -> "absent"
                                                else -> "present"
                                            }
                                            InlineLogActionChip(
                                                label = pillLabel,
                                                selected = normalizedStatus == statusKey,
                                                fill = cs.surfaceContainerHigh,
                                                content = cs.onSurfaceVariant,
                                                selectedBg = activeBg,
                                                selectedFg = activeFg,
                                                onClick = {
                                                    haptics.forAttendanceStatus(statusKey)
                                                    onUpdateLogStatus(log.id, statusKey)
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("edit_log_${suffix}_${log.id}")
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = cs.errorContainer.copy(alpha = 0.65f),
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    haptics.reject()
                                                    onDeleteLog(log.id)
                                                }
                                                .testTag("delete_log_${log.id}")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = "Delete log entry",
                                                    tint = cs.error,
                                                    modifier = Modifier.size(16.dp)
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
    }
}

@Composable
private fun SmartInsightBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    containerColor: Color,
    contentColor: Color,
    iconTint: Color = contentColor,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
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
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun WhatIfAttendanceSlider(
    present: Int,
    total: Int,
    thresholdPercent: Int,
    maxRange: Int,
    delta: Int,
    onDeltaChange: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val projectedPct = remember(present, total, delta) {
        AcademicCalculator.projectAttendance(present, total, delta)
    }
    val projectedHealth = when {
        total == 0 && delta == 0 -> AttendanceHealth.NONE
        projectedPct < thresholdPercent -> AttendanceHealth.DANGER
        projectedPct < thresholdPercent + 5.0 -> AttendanceHealth.MARGIN
        else -> AttendanceHealth.SAFE
    }
    val statusColor = if (projectedHealth == AttendanceHealth.NONE) {
        cs.primary
    } else {
        healthColor(projectedHealth)
    }
    val statusSummary = when {
        total == 0 && delta == 0 -> "Drag to simulate"
        delta > 0 -> "Attend next $delta -> ${PercentageFormatter.formatCourse(projectedPct)}"
        delta < 0 -> "Miss next ${-delta} -> ${PercentageFormatter.formatCourse(projectedPct)}"
        else -> "Current: ${PercentageFormatter.formatCourse(projectedPct)}"
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "What-If Simulator",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = statusSummary,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = statusColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                if (delta != 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onDeltaChange(0) }
                    ) {
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Slider(
            value = delta.toFloat(),
            onValueChange = { raw -> onDeltaChange(raw.roundToInt().coerceIn(-maxRange, maxRange)) },
            valueRange = -maxRange.toFloat()..maxRange.toFloat(),
            steps = (maxRange * 2) - 1,
            colors = SliderDefaults.colors(
                thumbColor = statusColor,
                activeTrackColor = statusColor,
                inactiveTrackColor = cs.surfaceContainerHighest
            ),
            modifier = Modifier
                .fillMaxWidth()
                .excludeFromDragBack("subject_detail_what_if_slider")
                .testTag("what_if_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "-$maxRange miss",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                color = cs.error
            )
            Text(
                text = "0",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                color = cs.onSurfaceVariant
            )
            Text(
                text = "+$maxRange attend",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                color = healthColor(AttendanceHealth.SAFE)
            )
        }
    }
}

@Composable
private fun SemesterEndProjectionStrip(
    projection: SubjectRemainingProjection,
    onRemainingClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val safeColor = healthColor(AttendanceHealth.SAFE)
    val dangerColor = healthColor(AttendanceHealth.DANGER)
    val marginColor = healthColor(AttendanceHealth.MARGIN)

    Surface(
        shape = UniformCardShape,
        color = ext.cardSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Semester-End Projection",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = cs.secondaryContainer
                ) {
                    Text(
                        text = if (!projection.hasSemesterEndDate) {
                            "No end date"
                        } else if (projection.isSemesterEndedOrCompleted) {
                            "Ended"
                        } else {
                            "Holiday-adjusted"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSecondaryContainer,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            val hasTotalOrRemaining = projection.totalCounted + projection.remainingClasses > 0
            val maxPossibleText = if (!projection.hasSemesterEndDate || !hasTotalOrRemaining) {
                "--"
            } else {
                PercentageFormatter.formatCourse(projection.maxPossiblePercentage)
            }
            val remainingText = if (!projection.hasSemesterEndDate) "--" else "${projection.remainingClasses}"
            val bunkText = if (!projection.hasSemesterEndDate) "--" else "${projection.bunkBudget}"
            val mustAttendText = when {
                !projection.hasSemesterEndDate -> "--"
                projection.mustAttendToRecover > 0 -> "${projection.mustAttendToRecover}"
                else -> "0"
            }
            val mustAttendSub = when {
                !projection.hasSemesterEndDate -> "Set sem end date"
                projection.mustAttendToRecover > 0 && !projection.isRecoveryPossible ->
                    "Need ${projection.mustAttendToRecover} (${projection.remainingClasses} left)"
                projection.mustAttendToRecover > 0 -> "To reach ${projection.targetThreshold}%"
                else -> "On track"
            }
            val mustAttendColor = when {
                !projection.hasSemesterEndDate -> cs.onSurfaceVariant
                projection.mustAttendToRecover > 0 && !projection.isRecoveryPossible -> dangerColor
                projection.mustAttendToRecover > 0 -> marginColor
                else -> safeColor
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProjectionTile(
                    label = "Remaining",
                    value = remainingText,
                    sublabel = if (projection.hasSemesterEndDate) "Classes left • View all" else "Set sem end date",
                    valueColor = cs.primary,
                    onClick = onRemainingClick,
                    showChevron = onRemainingClick != null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("projection_remaining_tile")
                )
                ProjectionTile(
                    label = "Max Possible",
                    value = maxPossibleText,
                    sublabel = "If all attended",
                    valueColor = if (projection.maxPossiblePercentage >= projection.targetThreshold || !hasTotalOrRemaining) {
                        cs.onSurface
                    } else {
                        dangerColor
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProjectionTile(
                    label = "Bunk Budget",
                    value = bunkText,
                    sublabel = "Can skip safely",
                    valueColor = if (projection.bunkBudget > 0) safeColor else cs.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                ProjectionTile(
                    label = "Must-Attend",
                    value = mustAttendText,
                    sublabel = mustAttendSub,
                    valueColor = mustAttendColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ProjectionTile(
    label: String,
    value: String,
    sublabel: String,
    valueColor: Color,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerHigh,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (showChevron) {
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "View remaining classes",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = TABULAR_NUMS
                ),
                color = valueColor,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InlineLogActionChip(
    label: String,
    selected: Boolean,
    fill: Color,
    content: Color,
    selectedBg: Color,
    selectedFg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillRadius by animateDpAsState(
        targetValue = if (selected) 18.dp else 14.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "auditPillRadius"
    )
    val bg = if (selected) selectedBg else fill
    val fg = if (selected) selectedFg else content
    val shape = RoundedCornerShape(pillRadius.coerceAtLeast(0.dp))

    Surface(
        shape = shape,
        color = bg,
        border = if (!selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        } else {
            null
        },
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .height(36.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                ),
                color = fg,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MetricMiniCol(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TABULAR_NUMS),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun BaselineSpotlightTutorialOverlay(
    pillRectInLocal: Rect,
    pillLabel: String,
    hasBaseline: Boolean,
    onDismiss: () -> Unit,
    onTapHighlightedPill: () -> Unit
) {
    if (!pillRectInLocal.isValidSpotlightBounds()) return
    BackHandler(onBack = onDismiss)

    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scrimColor = spotlightScrimColor(cs)

    val arrowDrawProgress = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        arrowDrawProgress.snapTo(0f)
        arrowDrawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
    }

    var cardVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { cardVisible = true }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scrimColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        val pillWidthDp = with(density) { pillRectInLocal.width.toDp() }
        val pillHeightDp = with(density) { pillRectInLocal.height.toDp() }
        val pillCenterX = pillRectInLocal.left + pillRectInLocal.width / 2f
        val pillBottomY = pillRectInLocal.bottom

        val arrowColor = cs.primary
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val startX = (size.width * 0.56f).coerceAtMost(pillCenterX - 18.dp.toPx())
            val startY = pillBottomY + 72.dp.toPx()
            val endX = pillCenterX
            val endY = pillBottomY + 10.dp.toPx()
            val dx = endX - startX
            val dy = startY - endY
            val cp1X = startX + dx * 0.65f
            val cp1Y = startY - dy * 0.16f
            val cp2X = endX - kotlin.math.min(14.dp.toPx(), kotlin.math.abs(dx) * 0.12f)
            val cp2Y = endY + dy * 0.52f

            val fullPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(startX, startY)
                cubicTo(cp1X, cp1Y, cp2X, cp2Y, endX, endY)
            }
            val partialPath = androidx.compose.ui.graphics.Path()
            androidx.compose.ui.graphics.PathMeasure().apply {
                setPath(fullPath, false)
                safeSegment(arrowDrawProgress.value, partialPath)
            }
            val strokeStyle = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 3.5.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
            drawPath(path = partialPath, color = arrowColor, style = strokeStyle)
            if (arrowDrawProgress.value > 0.85f) {
                val headAlpha = ((arrowDrawProgress.value - 0.85f) / 0.15f).coerceIn(0f, 1f)
                val angle = kotlin.math.atan2(endY - cp2Y, endX - cp2X)
                val wingLen = 12.dp.toPx()
                val spread = Math.toRadians(35.0).toFloat()
                val headPath = androidx.compose.ui.graphics.Path().apply {
                    moveTo(
                        endX - wingLen * kotlin.math.cos(angle - spread),
                        endY - wingLen * kotlin.math.sin(angle - spread)
                    )
                    lineTo(endX, endY)
                    moveTo(
                        endX - wingLen * kotlin.math.cos(angle + spread),
                        endY - wingLen * kotlin.math.sin(angle + spread)
                    )
                    lineTo(endX, endY)
                }
                drawPath(path = headPath, color = arrowColor.copy(alpha = headAlpha), style = strokeStyle)
            }
        }

        // Halo + crisp unblurred pill replica
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = cs.primary.copy(alpha = 0.24f),
            border = BorderStroke(2.dp, cs.primary.copy(alpha = 0.7f)),
            modifier = Modifier
                .offset {
                    androidx.compose.ui.unit.IntOffset(
                        (pillRectInLocal.left - 4.dp.toPx()).toInt(),
                        (pillRectInLocal.top - 4.dp.toPx()).toInt()
                    )
                }
                .size(width = pillWidthDp + 8.dp, height = pillHeightDp + 8.dp)
        ) {}

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (hasBaseline) cs.primaryContainer else cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f)),
            modifier = Modifier
                .offset {
                    androidx.compose.ui.unit.IntOffset(
                        pillRectInLocal.left.toInt(),
                        pillRectInLocal.top.toInt()
                    )
                }
                .size(width = pillWidthDp, height = pillHeightDp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onTapHighlightedPill)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    tint = if (hasBaseline) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = pillLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = if (hasBaseline) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val cardTopDp = with(density) { (pillBottomY + 80.dp.toPx()).toDp() }
        AnimatedVisibility(
            visible = cardVisible,
            enter = fadeIn(tween(240)) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.94f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = cardTopDp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainerHigh,
                tonalElevation = 8.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("baseline_tutorial_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Set Attendance Baseline",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface
                    )
                    Text(
                        text = "Joined mid-semester or skipped logging? Enter your attended and total classes from your college portal here - UniDeck adds them to your logs so your target % stays accurate.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Skip")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("baseline_tutorial_got_it")
                        ) {
                            Text("Got it")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AttendanceBaselineBottomSheet(
    course: CourseEntity,
    loggedPresent: Int,
    loggedTotal: Int,
    effectiveThreshold: Int,
    onDismiss: () -> Unit,
    onSave: (attended: Int, total: Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var attendedText by remember(course.id, course.initialAttended, course.initialTotal) {
        mutableStateOf(
            if (course.initialAttended == 0 && course.initialTotal == 0) ""
            else course.initialAttended.toString()
        )
    }
    var totalText by remember(course.id, course.initialAttended, course.initialTotal) {
        mutableStateOf(
            if (course.initialTotal == 0) ""
            else course.initialTotal.toString()
        )
    }

    val validation = remember(attendedText, totalText) {
        AcademicCalculator.validateAttendanceBaseline(attendedText, totalText)
    }
    val hasActiveBaseline = course.initialTotal > 0 || course.initialAttended > 0 ||
        validation.total > 0 || validation.attended > 0
    val previewPresent = loggedPresent + validation.attended
    val previewTotal = loggedTotal + validation.total
    val previewPctText = if (previewTotal == 0) {
        "0%"
    } else {
        PercentageFormatter.formatCourse(previewPresent, previewTotal)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets.statusBars },
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        ClearImeFocusOnDispose()
        SheetImeContainer {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Starting Attendance",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface
                )
                Text(
                    text = "Add classes held before you started logging in UniDeck.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = attendedText,
                    onValueChange = { raw ->
                        attendedText = raw.filter { it.isDigit() || it == '-' }.take(5)
                    },
                    label = { Text("Attended", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    placeholder = { Text("0") },
                    singleLine = true,
                    isError = !validation.isValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TABULAR_NUMS),
                    modifier = Modifier
                        .weight(1f)
                        .bringIntoViewOnFocusWithMargin(32.dp)
                        .testTag("detail_baseline_attended_input")
                )
                OutlinedTextField(
                    value = totalText,
                    onValueChange = { raw ->
                        totalText = raw.filter { it.isDigit() || it == '-' }.take(5)
                    },
                    label = { Text("Total", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    placeholder = { Text("0") },
                    singleLine = true,
                    isError = !validation.isValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TABULAR_NUMS),
                    modifier = Modifier
                        .weight(1f)
                        .bringIntoViewOnFocusWithMargin(32.dp)
                        .testTag("detail_baseline_total_input")
                )
            }

            if (!validation.isValid && validation.errorMessage != null) {
                Text(
                    text = validation.errorMessage,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.error,
                    modifier = Modifier.testTag("detail_baseline_error")
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Combined attendance",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            text = if (validation.isValid) {
                                "$previewPresent/$previewTotal classes ($loggedPresent/$loggedTotal logged + ${validation.attended}/${validation.total} baseline)"
                            } else {
                                "Fix values above to preview"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                            color = cs.onSurface
                        )
                    }
                    Text(
                        text = if (validation.isValid) previewPctText else "-",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = if (!validation.isValid) {
                            cs.onSurfaceVariant
                        } else if (previewTotal > 0 && (previewPresent * 100.0 / previewTotal) < effectiveThreshold) {
                            cs.error
                        } else {
                            cs.primary
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasActiveBaseline) {
                    TextButton(
                        onClick = {
                            attendedText = "0"
                            totalText = "0"
                        },
                        modifier = Modifier.testTag("detail_baseline_reset_button")
                    ) {
                        Text("Reset to 0")
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (validation.isValid) {
                                onSave(validation.attended, validation.total)
                            }
                        },
                        enabled = validation.isValid,
                        modifier = Modifier.testTag("detail_baseline_save_button")
                    ) {
                        Text("Save")
                    }
                }
            }
            }
        }
    }
}

private fun Rect?.isRectVisibleInViewport(
    viewportSizePx: androidx.compose.ui.unit.IntSize
): Boolean {
    if (!this.isValidSpotlightBounds()) return false
    if (viewportSizePx.width <= 0 || viewportSizePx.height <= 0) return false
    val rect = this!!
    val marginPx = 8f
    return rect.left >= -marginPx &&
        rect.right <= viewportSizePx.width + marginPx &&
        rect.top >= marginPx &&
        rect.bottom <= viewportSizePx.height - marginPx
}

@Composable
private fun BoardNotesSpotlightTutorialOverlay(
    targetRectInLocal: Rect,
    viewportSizePx: androidx.compose.ui.unit.IntSize,
    cornerRadiusDp: androidx.compose.ui.unit.Dp,
    stepLabel: String? = null,
    title: String,
    body: String,
    primaryButtonText: String,
    showSkip: Boolean,
    onSkip: () -> Unit,
    onPrimary: () -> Unit,
    onBack: () -> Unit,
    testTag: String
) {
    if (!targetRectInLocal.isValidSpotlightBounds()) return
    BackHandler(onBack = onBack)

    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val isDark = LocalUniDeckColors.current.isDark
    val scrimColor = if (isDark) Color.Black.copy(alpha = 0.72f) else Color.Black.copy(alpha = 0.58f)

    val arrowDrawProgress = remember(testTag) { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(testTag) {
        arrowDrawProgress.snapTo(0f)
        arrowDrawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
    }

    var cardVisible by remember(testTag) { mutableStateOf(false) }
    LaunchedEffect(testTag) { cardVisible = true }

    val viewportHeightPx = viewportSizePx.height.toFloat().coerceAtLeast(targetRectInLocal.bottom + 320f)
    val spaceBelowPx = viewportHeightPx - targetRectInLocal.bottom
    val placeBelow = spaceBelowPx >= with(density) { 260.dp.toPx() } || targetRectInLocal.top < viewportHeightPx * 0.45f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        val targetWidthDp = with(density) { targetRectInLocal.width.toDp() }
        val targetHeightDp = with(density) { targetRectInLocal.height.toDp() }
        val targetCenterX = targetRectInLocal.left + targetRectInLocal.width / 2f
        val arrowColor = cs.primary
        val cutoutPadPx = with(density) { 6.dp.toPx() }
        val cutoutRadiusPx = with(density) { (cornerRadiusDp + 6.dp).toPx() }

        // True transparent cutout punched through the high-contrast scrim so the target control
        // stays completely crisp, unblurred, and legible.
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                }
        ) {
            drawRect(color = scrimColor)
            val left = (targetRectInLocal.left - cutoutPadPx).coerceAtLeast(0f)
            val top = (targetRectInLocal.top - cutoutPadPx).coerceAtLeast(0f)
            val right = (targetRectInLocal.right + cutoutPadPx).coerceAtMost(size.width)
            val bottom = (targetRectInLocal.bottom + cutoutPadPx).coerceAtMost(size.height)
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(left, top),
                size = androidx.compose.ui.geometry.Size(
                    (right - left).coerceAtLeast(0f),
                    (bottom - top).coerceAtLeast(0f)
                ),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cutoutRadiusPx, cutoutRadiusPx),
                blendMode = androidx.compose.ui.graphics.BlendMode.Clear
            )
        }

        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val startX = if (targetCenterX > size.width * 0.55f) {
                (size.width * 0.52f).coerceAtMost(targetCenterX - 18.dp.toPx())
            } else {
                (size.width * 0.48f).coerceAtLeast(targetCenterX + 18.dp.toPx())
            }
            val startY = if (placeBelow) {
                targetRectInLocal.bottom + 68.dp.toPx()
            } else {
                targetRectInLocal.top - 68.dp.toPx()
            }
            val endX = targetCenterX
            val endY = if (placeBelow) {
                targetRectInLocal.bottom + 12.dp.toPx()
            } else {
                targetRectInLocal.top - 12.dp.toPx()
            }
            val dx = endX - startX
            val dy = endY - startY
            val cp1X = startX + dx * 0.65f
            val cp1Y = startY + dy * 0.16f
            val cp2X = endX - kotlin.math.min(14.dp.toPx(), kotlin.math.abs(dx) * 0.12f)
            val cp2Y = endY - dy * 0.52f

            val fullPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(startX, startY)
                cubicTo(cp1X, cp1Y, cp2X, cp2Y, endX, endY)
            }
            val partialPath = androidx.compose.ui.graphics.Path()
            androidx.compose.ui.graphics.PathMeasure().apply {
                setPath(fullPath, false)
                safeSegment(arrowDrawProgress.value, partialPath)
            }
            val strokeStyle = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 3.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
            drawPath(path = partialPath, color = arrowColor, style = strokeStyle)
            if (arrowDrawProgress.value > 0.85f) {
                val headAlpha = ((arrowDrawProgress.value - 0.85f) / 0.15f).coerceIn(0f, 1f)
                val angle = kotlin.math.atan2(endY - cp2Y, endX - cp2X)
                val wingLen = 11.dp.toPx()
                val spread = Math.toRadians(35.0).toFloat()
                val headPath = androidx.compose.ui.graphics.Path().apply {
                    moveTo(
                        endX - wingLen * kotlin.math.cos(angle - spread),
                        endY - wingLen * kotlin.math.sin(angle - spread)
                    )
                    lineTo(endX, endY)
                    moveTo(
                        endX - wingLen * kotlin.math.cos(angle + spread),
                        endY - wingLen * kotlin.math.sin(angle + spread)
                    )
                    lineTo(endX, endY)
                }
                drawPath(path = headPath, color = arrowColor.copy(alpha = headAlpha), style = strokeStyle)
            }
        }

        // Crisp highlight ring around the transparent cutout (zero tinted fill over target).
        Surface(
            shape = RoundedCornerShape(cornerRadiusDp + 6.dp),
            color = Color.Transparent,
            border = BorderStroke(2.5.dp, cs.primary),
            modifier = Modifier
                .offset {
                    androidx.compose.ui.unit.IntOffset(
                        (targetRectInLocal.left - 6.dp.toPx()).toInt(),
                        (targetRectInLocal.top - 6.dp.toPx()).toInt()
                    )
                }
                .size(width = targetWidthDp + 12.dp, height = targetHeightDp + 12.dp)
        ) {}

        val cardPaddingModifier = if (placeBelow) {
            val topDp = with(density) { (targetRectInLocal.bottom + 76.dp.toPx()).toDp() }
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = topDp)
        } else {
            val bottomDp = with(density) {
                ((viewportHeightPx - targetRectInLocal.top) + 76.dp.toPx())
                    .coerceAtLeast(24f)
                    .toDp()
            }
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = bottomDp)
        }

        AnimatedVisibility(
            visible = cardVisible,
            enter = fadeIn(tween(220)) + scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.95f),
            modifier = cardPaddingModifier
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (!stepLabel.isNullOrBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = cs.primaryContainer
                            ) {
                                Text(
                                    text = stepLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = cs.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showSkip) {
                            TextButton(onClick = onSkip) {
                                Text("Skip")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Button(onClick = onPrimary) {
                            Text(primaryButtonText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardNotesOverviewSection(
    course: CourseEntity,
    snackbarHostState: SnackbarHostState?,
    showSnapBoardTutorialTrigger: Boolean = false,
    onStartSnapBoardTutorial: () -> Unit = {},
    onPhotoCountChanged: (Int) -> Unit = {},
    onSelectionModeChanged: (Boolean) -> Unit = {},
    onViewerOpenChanged: (Boolean) -> Unit = {},
    onSnapBoardBoundsChanged: (Rect?) -> Unit = {},
    onSaveGalleryBoundsChanged: (Rect?) -> Unit = {},
    onFirstThumbnailBoundsChanged: (Rect?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val shortCourse = remember(course.shortName, course.code, course.name) {
        course.shortName?.takeIf { it.isNotBlank() }
            ?: course.code.takeIf { it.isNotBlank() }
            ?: course.name
    }
    var refreshTick by remember(course.id) { mutableIntStateOf(0) }
    val photos = remember(course.id, refreshTick) {
        com.unideck.app.domain.BoardNotesManager.listPhotosForCourse(context, course.id)
    }
    val groupedByDate = remember(photos) {
        photos.groupBy { file ->
            com.unideck.app.domain.BoardNotesManager.parseDateFromFileName(file.name, file.lastModified())
        }.toSortedMap(compareByDescending { it })
    }
    val groupDateFmt = remember { DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault()) }

    var pendingCaptureFile by remember { mutableStateOf<java.io.File?>(null) }
    var viewingPhoto by remember { mutableStateOf<java.io.File?>(null) }
    var isSelectionMode by remember(course.id) { mutableStateOf(false) }
    var selectedPaths by remember(course.id) { mutableStateOf<Set<String>>(emptySet()) }
    var isExporting by remember(course.id) { mutableStateOf(false) }

    fun showFeedback(message: String) {
        scope.launch {
            if (snackbarHostState != null) {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            } else {
                android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun exitSelectionMode() {
        isSelectionMode = false
        selectedPaths = emptySet()
    }

    LaunchedEffect(photos.size) {
        onPhotoCountChanged(photos.size)
        if (photos.isEmpty()) {
            onFirstThumbnailBoundsChanged(null)
            if (isSelectionMode) {
                exitSelectionMode()
            }
        } else {
            val validPaths = photos.mapTo(HashSet()) { it.absolutePath }
            if (selectedPaths.any { it !in validPaths }) {
                selectedPaths = selectedPaths.intersect(validPaths)
            }
        }
    }
    LaunchedEffect(isSelectionMode) {
        onSelectionModeChanged(isSelectionMode)
    }
    LaunchedEffect(viewingPhoto) {
        onViewerOpenChanged(viewingPhoto != null)
    }

    BackHandler(enabled = isSelectionMode) {
        exitSelectionMode()
    }

    val cameraLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.TakePicture()
    ) { success ->
        val tempFile = pendingCaptureFile
        pendingCaptureFile = null
        if (success && tempFile != null) {
            scope.launch {
                val result = com.unideck.app.domain.BoardNotesManager.commitCapturedPhoto(
                    context = context,
                    tempFile = tempFile,
                    subjectId = course.id,
                    shortCourse = shortCourse,
                    date = LocalDate.now(),
                    classNumber = 1,
                    saveToGallery = false
                )
                result.onSuccess {
                    refreshTick++
                    showFeedback("Snapshot saved to Board Notes")
                }.onFailure { err ->
                    showFeedback("Could not save snapshot: ${err.localizedMessage ?: "Error"}")
                }
            }
        } else {
            tempFile?.let { runCatching { it.delete() } }
        }
    }

    if (viewingPhoto != null) {
        com.unideck.app.ui.components.BoardPhotoViewerDialog(
            file = viewingPhoto!!,
            onDismiss = { viewingPhoto = null },
            onDelete = {
                viewingPhoto?.let { com.unideck.app.domain.BoardNotesManager.deletePhoto(it) }
                refreshTick++
            }
        )
    }

    val exportAction = com.unideck.app.domain.BoardNotesManager.resolveBoardNotesExportAction(
        totalPhotoCount = photos.size,
        isSelectionMode = isSelectionMode,
        selectedCount = selectedPaths.size
    )

    val actionButtonEnabled = !isExporting &&
        exportAction != com.unideck.app.domain.BoardNotesExportAction.SelectionDisabled
    val actionButtonText = when (exportAction) {
        is com.unideck.app.domain.BoardNotesExportAction.SelectionDisabled -> "Select photos"
        is com.unideck.app.domain.BoardNotesExportAction.SaveSelectedToGalleryMultiple ->
            "Save ${exportAction.count} to Gallery"
        is com.unideck.app.domain.BoardNotesExportAction.ExportSelectedAsPdf ->
            "Save as PDF (${exportAction.count})"
        else -> "Save to Gallery"
    }
    val actionIsPdf = exportAction is com.unideck.app.domain.BoardNotesExportAction.ExportSelectedAsPdf

    fun handleSaveActionClick() {
        if (isExporting) return
        haptics.tick()
        when (exportAction) {
            is com.unideck.app.domain.BoardNotesExportAction.ShowEmptyMessage -> {
                showFeedback(exportAction.message)
            }
            is com.unideck.app.domain.BoardNotesExportAction.EnterSelectionMode -> {
                isSelectionMode = true
                selectedPaths = emptySet()
                showFeedback(exportAction.hint)
            }
            is com.unideck.app.domain.BoardNotesExportAction.SelectionDisabled -> Unit
            is com.unideck.app.domain.BoardNotesExportAction.SaveSingleToGallery -> {
                val target = photos.firstOrNull() ?: run {
                    showFeedback("No images or snapshots")
                    return
                }
                isExporting = true
                scope.launch {
                    val result = com.unideck.app.domain.BoardNotesManager.exportPhotosToGallery(
                        context = context,
                        photos = listOf(target)
                    )
                    isExporting = false
                    result.onSuccess {
                        showFeedback("Image saved to UniDeck album")
                    }.onFailure { err ->
                        showFeedback("Save failed: ${err.localizedMessage ?: "Unknown error"}")
                    }
                }
            }
            is com.unideck.app.domain.BoardNotesExportAction.SaveSelectedToGallerySingle -> {
                val chosen = photos.filter { it.absolutePath in selectedPaths }.take(1)
                if (chosen.isEmpty()) return
                isExporting = true
                scope.launch {
                    val result = com.unideck.app.domain.BoardNotesManager.exportPhotosToGallery(
                        context = context,
                        photos = chosen
                    )
                    isExporting = false
                    result.onSuccess {
                        exitSelectionMode()
                        showFeedback("Image saved to UniDeck album")
                    }.onFailure { err ->
                        showFeedback("Save failed: ${err.localizedMessage ?: "Unknown error"}")
                    }
                }
            }
            is com.unideck.app.domain.BoardNotesExportAction.SaveSelectedToGalleryMultiple -> {
                val chosen = photos.filter { it.absolutePath in selectedPaths }
                if (chosen.isEmpty()) return
                isExporting = true
                scope.launch {
                    val result = com.unideck.app.domain.BoardNotesManager.exportPhotosToGallery(
                        context = context,
                        photos = chosen
                    )
                    isExporting = false
                    result.onSuccess { saved ->
                        exitSelectionMode()
                        showFeedback("${saved.size} images saved to UniDeck album")
                    }.onFailure { err ->
                        showFeedback("Save failed: ${err.localizedMessage ?: "Unknown error"}")
                    }
                }
            }
            is com.unideck.app.domain.BoardNotesExportAction.ExportSelectedAsPdf -> {
                val chosen = photos.filter { it.absolutePath in selectedPaths }
                if (chosen.isEmpty()) return
                isExporting = true
                scope.launch {
                    val result = com.unideck.app.domain.BoardNotesManager.exportPhotosToPdf(
                        context = context,
                        photos = chosen,
                        shortCourse = shortCourse
                    )
                    isExporting = false
                    result.onSuccess { pdf ->
                        exitSelectionMode()
                        showFeedback("PDF saved to Downloads/UniDeck/ - ${pdf.fileName} (${pdf.pageCount} pages)")
                    }.onFailure { err ->
                        showFeedback("PDF export failed: ${err.localizedMessage ?: "Unknown error"}")
                    }
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isSelectionMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedPaths.size} selected",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.primary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val allSelected = photos.isNotEmpty() && selectedPaths.size == photos.size
                        IconButton(
                            onClick = {
                                haptics.tick()
                                selectedPaths = if (allSelected) {
                                    emptySet()
                                } else {
                                    photos.mapTo(HashSet()) { it.absolutePath }
                                }
                            },
                            modifier = Modifier.testTag("board_notes_select_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SelectAll,
                                contentDescription = if (allSelected) "Deselect all" else "Select all",
                                tint = if (allSelected) cs.primary else cs.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.tick()
                                exitSelectionMode()
                            },
                            modifier = Modifier.testTag("board_notes_cancel_selection_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cancel selection",
                                tint = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Board Notes",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSurface
                            )
                            if (showSnapBoardTutorialTrigger) {
                                IconButton(
                                    onClick = {
                                        haptics.tick()
                                        onStartSnapBoardTutorial()
                                    },
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("snap_board_tutorial_trigger")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                        contentDescription = "Snap Board tutorial",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (photos.isEmpty()) {
                                "Offline board photos for this course"
                            } else {
                                "${photos.size} ${if (photos.size == 1) "photo" else "photos"} saved"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = cs.primaryContainer,
                        onClick = {
                            haptics.tick()
                            runCatching {
                                val (tmp, uri) = com.unideck.app.domain.BoardNotesManager.createTempCaptureTarget(context)
                                pendingCaptureFile = tmp
                                cameraLauncher.launch(uri)
                            }.onFailure { err ->
                                showFeedback("Could not open camera: ${err.localizedMessage ?: "Error"}")
                            }
                        },
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                val rect = coords.boundsInRoot()
                                if (rect.isValidSpotlightBounds()) {
                                    onSnapBoardBoundsChanged(rect)
                                }
                            }
                            .testTag("overview_snap_board_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Rounded.PhotoCamera,
                                contentDescription = null,
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Snap Board",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { handleSaveActionClick() },
                    enabled = actionButtonEnabled,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            val rect = coords.boundsInRoot()
                            if (rect.isValidSpotlightBounds()) {
                                onSaveGalleryBoundsChanged(rect)
                            }
                        }
                        .testTag("board_notes_save_to_gallery_chip")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                            color = cs.onSecondaryContainer
                        )
                    } else {
                        Icon(
                            imageVector = if (actionIsPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.SaveAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isExporting && actionIsPdf) "Creating PDF..." else actionButtonText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }

            if (groupedByDate.isNotEmpty()) {
                var thumbnailIndex = 0
                groupedByDate.forEach { (date, datePhotos) ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = date.format(groupDateFmt),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurfaceVariant
                        )
                        datePhotos.chunked(3).forEach { rowPhotos ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowPhotos.forEach { photoFile ->
                                    val isFirst = thumbnailIndex == 0
                                    thumbnailIndex++
                                    val isSelected = photoFile.absolutePath in selectedPaths
                                    com.unideck.app.ui.components.BoardPhotoThumbnail(
                                        file = photoFile,
                                        isSelectionMode = isSelectionMode,
                                        isSelected = isSelected,
                                        onClick = {
                                            if (isSelectionMode) {
                                                haptics.tick()
                                                selectedPaths = if (isSelected) {
                                                    selectedPaths - photoFile.absolutePath
                                                } else {
                                                    selectedPaths + photoFile.absolutePath
                                                }
                                            } else {
                                                viewingPhoto = photoFile
                                            }
                                        },
                                        onLongClick = {
                                            haptics.tick()
                                            if (!isSelectionMode) {
                                                isSelectionMode = true
                                                selectedPaths = setOf(photoFile.absolutePath)
                                            } else {
                                                selectedPaths = if (isSelected) {
                                                    selectedPaths - photoFile.absolutePath
                                                } else {
                                                    selectedPaths + photoFile.absolutePath
                                                }
                                            }
                                        },
                                        onDelete = {
                                            com.unideck.app.domain.BoardNotesManager.deletePhoto(photoFile)
                                            refreshTick++
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(92.dp)
                                            .then(
                                                if (isFirst) {
                                                    Modifier.onGloballyPositioned { coords ->
                                                        val rect = coords.boundsInRoot()
                                                        if (rect.isValidSpotlightBounds()) {
                                                            onFirstThumbnailBoundsChanged(rect)
                                                        }
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    )
                                }
                                repeat(3 - rowPhotos.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


