package com.unideck.app.ui.screens

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.clipToBounds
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
import com.unideck.app.data.local.displayShortName
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.HolidayEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.AttendanceHealth
import com.unideck.app.ui.RemainingClassOccurrence
import com.unideck.app.ui.RemainingClassStatus
import com.unideck.app.ui.SubjectRemainingProjection
import com.unideck.app.ui.UniDeckViewModel
import com.unideck.app.ui.components.ArchivedSemesterBanner
import com.unideck.app.ui.components.excludeFromDragBack
import com.unideck.app.ui.components.AttendanceActionRow
import com.unideck.app.ui.components.AttendancePillOrder
import com.unideck.app.ui.components.AttendanceTrendSparkline
import com.unideck.app.ui.components.ExpressiveGroupedCard
import com.unideck.app.ui.components.HeroTintCard
import com.unideck.app.ui.components.UniformCardShape
import com.unideck.app.ui.components.attendanceActiveColors
import com.unideck.app.ui.components.healthColor
import com.unideck.app.ui.components.rememberUniDeckHaptics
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
import kotlinx.coroutines.launch

private enum class AuditLogFilter(val label: String, val statusKey: String?) {
    ALL("All", null),
    PRESENT("Present", AttendanceStatus.PRESENT),
    ABSENT("Absent", AttendanceStatus.ABSENT),
    CANCELLED("Cancelled", AttendanceStatus.CANCELLED),
    MEDICAL_LEAVE("Medical", AttendanceStatus.MEDICAL_LEAVE),
    DUTY_LEAVE("Duty", AttendanceStatus.DUTY_LEAVE),
    EXTRA_CLASS("Extra", AttendanceStatus.EXTRA_CLASS),
    LATE_PARTIAL("Late", AttendanceStatus.LATE_PARTIAL)
}

private enum class SubjectDetailTab(val label: String) {
    OVERVIEW("Overview"),
    AUDIT_LOG("Audit Log")
}

private enum class RemainingClassesFilter {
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
    onUnlockArchived: () -> Unit = {},
    onBack: () -> Unit,
    onEditCourse: (CourseEntity) -> Unit,
    onOpenAnalytics: (Long) -> Unit,
    onLogManualAttendance: (CourseEntity, String, String) -> Unit,
    onUpdateLogStatus: (Long, String) -> Unit,
    onDeleteLog: (Long) -> Unit,
    holidays: List<HolidayEntity> = emptyList(),
    @Suppress("UNUSED_PARAMETER") onOpenScores: (() -> Unit)? = null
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
    val vmProjections by (sharedViewModel?.subjectRemainingProjections?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyMap()) })

    val effectiveHolidays = remember(holidays, vmHolidays) {
        if (holidays.isNotEmpty()) holidays else vmHolidays
    }
    val holidayEpochDays = remember(effectiveHolidays) {
        effectiveHolidays.mapTo(HashSet()) { it.dateEpochDay }
    }

    val courseLogs = remember(logs, course.id) { logs.filter { it.courseId == course.id } }
    val courseSchedules = remember(schedules, course.id) { schedules.filter { it.courseId == course.id } }

    val statusRules = preferences.attendanceStatusRules
    val courseCompTypes = remember(courseSchedules) {
        courseSchedules.map { it.componentType }.toSet()
    }
    val effectiveMinAttendance = remember(preferences, course, courseCompTypes) {
        preferences.effectiveMinAttendanceForCourse(course, courseCompTypes)
    }
    val stats = remember(course, courseLogs, effectiveMinAttendance, statusRules) {
        AcademicCalculator.computeAttendanceStats(
            logs = courseLogs,
            thresholdPercent = effectiveMinAttendance,
            initialAttended = course.initialAttended,
            initialTotal = course.initialTotal,
            statusRules = statusRules
        )
    }
    val breakdowns = remember(courseLogs, courseSchedules, statusRules) {
        AcademicCalculator.computeComponentBreakdowns(courseLogs, courseSchedules, statusRules)
    }
    val trendPoints = remember(course, courseLogs, statusRules) {
        AcademicCalculator.computeTrendPoints(
            logs = courseLogs,
            initialAttended = course.initialAttended,
            initialTotal = course.initialTotal,
            statusRules = statusRules
        )
    }
    val monthlyPct = remember(courseLogs, statusRules) {
        val currentMonthPct = AcademicCalculator.computeMonthlyPercentage(courseLogs, statusRules = statusRules)
        if (currentMonthPct != null) {
            currentMonthPct
        } else {
            val latestEpoch = courseLogs
                .filter { AttendanceStatus.isCounted(it.status, statusRules) }
                .maxOfOrNull { it.dateEpochDay }
            if (latestEpoch != null) {
                val latestDate = LocalDate.ofEpochDay(latestEpoch)
                AcademicCalculator.computeMonthlyPercentage(
                    logs = courseLogs,
                    month = java.time.YearMonth.of(latestDate.year, latestDate.month),
                    statusRules = statusRules
                )
            } else {
                null
            }
        }
    }

    var selectedTab by rememberSaveable(course.id) { mutableStateOf(SubjectDetailTab.OVERVIEW) }
    var expandedLogId by remember { mutableStateOf<Long?>(null) }
    var selectedFilter by remember { mutableStateOf(AuditLogFilter.ALL) }
    var whatIfDelta by rememberSaveable(course.id) { mutableIntStateOf(0) }

    val sortedHistory = remember(courseLogs) {
        courseLogs.sortedWith(
            compareByDescending<AttendanceLogEntity> { it.dateEpochDay }.thenByDescending { it.id }
        )
    }
    val filteredHistory = remember(sortedHistory, selectedFilter) {
        val targetStatus = selectedFilter.statusKey
        if (targetStatus == null) sortedHistory
        else sortedHistory.filter { AttendanceStatus.normalize(it.status) == targetStatus }
    }
    val filterCounts = remember(sortedHistory) {
        AuditLogFilter.entries.associateWith { filter ->
            val targetStatus = filter.statusKey
            if (targetStatus == null) sortedHistory.size
            else sortedHistory.count { AttendanceStatus.normalize(it.status) == targetStatus }
        }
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

    val currentStreak = remember(courseLogs, statusRules) {
        AcademicCalculator.computeCurrentStreak(courseLogs, statusRules)
    }
    val worstMissedDayLabel = remember(courseLogs, statusRules) {
        val worst = AcademicCalculator.computeWeekdayBreakdown(courseLogs, statusRules)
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

    val listState = rememberLazyListState()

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

    Scaffold(
        snackbarHost = {
            snackbarHostState?.let { SnackbarHost(it) }
        },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = course.displayShortName(),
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
                    val exportContext = androidx.compose.ui.platform.LocalContext.current
                    IconButton(
                        onClick = {
                            snackbarHostState?.currentSnackbarData?.dismiss()
                            com.unideck.app.export.AttendancePdfReportGenerator.exportAndShareCourseReport(
                                context = exportContext,
                                course = course,
                                semester = semester,
                                logs = courseLogs,
                                preferences = preferences
                            )
                        },
                        modifier = Modifier.testTag("export_course_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = "Export attendance report PDF"
                        )
                    }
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
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clipToBounds(),
            contentPadding = PaddingValues(vertical = 16.dp),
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
                val wholePart = if (stats.totalCounted == 0) "--" else stats.percentage.toInt().toString()
                val decimalPart = if (stats.totalCounted == 0) "" else {
                    ".%02d%%".format(((stats.percentage - stats.percentage.toInt()) * 100).toInt().coerceIn(0, 99))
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
                                    text = "Required: ${preferences.minAttendanceThreshold}%",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                    color = cs.onSurfaceVariant
                                )
                                if (course.initialTotal > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = cs.primaryContainer
                                    ) {
                                        Text(
                                            text = "Offset: ${course.initialAttended}/${course.initialTotal}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFeatureSettings = TABULAR_NUMS
                                            ),
                                            color = cs.onPrimaryContainer,
                                            modifier = Modifier
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                                .testTag("detail_offset_badge")
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = {
                                if (stats.totalCounted == 0) 0f
                                else (stats.percentage / 100.0).toFloat().coerceIn(0f, 1f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = accent,
                            trackColor = cs.outline.copy(alpha = 0.35f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stats.statusHint,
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

            // 2. Material 3 Expressive Segmented Tab Row (Overview vs Audit Log)
            item(key = "detail_segmented_tabs") {
                SubjectDetailSegmentedTabs(
                    selectedTab = selectedTab,
                    auditLogCount = courseLogs.size,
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
                                SmartInsightBadge(
                                    icon = Icons.Filled.LocalFireDepartment,
                                    text = "$currentStreak-class streak",
                                    containerColor = ext.safe.copy(alpha = 0.14f),
                                    contentColor = ext.safe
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
                                                text = if (item.totalCounted == 0) "--" else "%.1f%%".format(item.percentage),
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
                                        val periodLabel = when {
                                            isSemesterCompleted -> {
                                                if (stats.totalCounted > 0) "Whole semester: ${"%.1f%%".format(stats.percentage)}"
                                                else "Whole semester: --"
                                            }
                                            monthlyPct != null -> {
                                                val currentMonthName = java.time.YearMonth.now().month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                                                val currentYear = java.time.YearMonth.now().year
                                                "$currentMonthName $currentYear: ${"%.1f%%".format(monthlyPct)}"
                                            }
                                            else -> "Whole semester: ${if (stats.totalCounted > 0) "${"%.1f%%".format(stats.percentage)}" else "--"}"
                                        }
                                        Text(
                                            text = periodLabel,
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
                                thresholdPercent = preferences.minAttendanceThreshold
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(12.dp))

                            WhatIfAttendanceSlider(
                                present = stats.present,
                                total = stats.totalCounted,
                                thresholdPercent = preferences.minAttendanceThreshold,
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
            } else {
                // AUDIT LOG TAB (Only rendered when user taps Audit Log tab)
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
                            val auditFilterListState = rememberLazyListState()
                            Box(modifier = Modifier.fillMaxWidth()) {
                                LazyRow(
                                    state = auditFilterListState,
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
                                                selectedFilter = filter
                                                expandedLogId = null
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
                                if (auditFilterListState.canScrollForward) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .width(28.dp)
                                            .height(40.dp)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color.Transparent, cs.background)
                                                )
                                            )
                                    )
                                }
                                if (auditFilterListState.canScrollBackward) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .width(24.dp)
                                            .height(40.dp)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(cs.background, Color.Transparent)
                                                )
                                            )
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
                            else -> Triple(cs.secondaryContainer, cs.onSecondaryContainer, "Cxl")
                        }

                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            ExpressiveGroupedCard(
                                index = idx,
                                count = filteredHistory.size,
                                onClick = if (isReadOnly) null else {
                                    {
                                        haptics.tick()
                                        snackbarHostState?.currentSnackbarData?.dismiss()
                                        expandedLogId = if (isExpanded) null else log.id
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
                                            "${AcademicCalculator.formatMinutes(startMinutes, preferences.use24HourFormat)} – ${AcademicCalculator.formatMinutes(endMinutes, preferences.use24HourFormat)}"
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
                                                        expandedLogId = null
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

    if (showRemainingClassesSheet) {
        RemainingClassesModalBottomSheet(
            projection = remainingProjection,
            today = today,
            use24HourFormat = preferences.use24HourFormat,
            dateFormatter = upcomingDateFmt,
            onDismiss = { showRemainingClassesSheet = false }
        )
    }
}

@Composable
private fun SubjectDetailSegmentedTabs(
    selectedTab: SubjectDetailTab,
    auditLogCount: Int,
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
        Animatable(if (selectedTab == SubjectDetailTab.OVERVIEW) 0f else 1f)
    }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTab) {
        if (!isDragging) {
            val target = if (selectedTab == SubjectDetailTab.OVERVIEW) 0f else 1f
            pillFraction.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f)
            )
        }
    }

    val velocityStretch = (abs(pillFraction.velocity).coerceIn(0f, 3f) / 3f)
    val arcStretch = sin(PI * pillFraction.value.coerceIn(0f, 1f)).toFloat()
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
        val innerWidth = (maxWidth - 8.dp).coerceAtLeast(0.dp)
        val pillWidth = innerWidth / 2f
        val pillWidthPx = with(density) { pillWidth.toPx() }.coerceAtLeast(1f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .pointerInput(pillWidthPx, hapticsEnabled) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val touchSlop = viewConfiguration.touchSlop
                        var totalDx = 0f
                        var totalDy = 0f
                        var locked = false
                        var startFraction = pillFraction.value
                        var velocityTracker: VelocityTracker? = null
                        var lastCrossedTab = if (startFraction >= 0.5f) {
                            SubjectDetailTab.AUDIT_LOG
                        } else {
                            SubjectDetailTab.OVERVIEW
                        }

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
                                    val nextFrac = (startFraction + totalDx / pillWidthPx).coerceIn(0f, 1f)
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
                                    val targetTab = when {
                                        vx > 250f -> SubjectDetailTab.AUDIT_LOG
                                        vx < -250f -> SubjectDetailTab.OVERVIEW
                                        pillFraction.value >= 0.5f -> SubjectDetailTab.AUDIT_LOG
                                        else -> SubjectDetailTab.OVERVIEW
                                    }
                                    isDragging = false
                                    onScrubSelectTab(targetTab)
                                    val targetFrac = if (targetTab == SubjectDetailTab.OVERVIEW) 0f else 1f
                                    scope.launch {
                                        pillFraction.animateTo(
                                            targetValue = targetFrac,
                                            animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f)
                                        )
                                    }
                                    return@awaitEachGesture
                                }

                                tracker.addPointerInputChange(change)
                                totalDx += change.positionChange().x
                                change.consume()

                                val nextFrac = (startFraction + totalDx / pillWidthPx).coerceIn(0f, 1f)
                                scope.launch { pillFraction.snapTo(nextFrac) }

                                val crossedTab = if (nextFrac >= 0.5f) {
                                    SubjectDetailTab.AUDIT_LOG
                                } else {
                                    SubjectDetailTab.OVERVIEW
                                }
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
                            val settleTarget = if (selectedTab == SubjectDetailTab.OVERVIEW) 0f else 1f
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
                            .padding(horizontal = 10.dp)
                            .testTag("detail_tab_${tab.name.lowercase()}"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (tab == SubjectDetailTab.OVERVIEW) {
                                Icons.Outlined.Dashboard
                            } else {
                                Icons.Outlined.History
                            },
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            ),
                            color = fg,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (tab == SubjectDetailTab.AUDIT_LOG) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) cs.primary else cs.secondaryContainer
                            ) {
                                Text(
                                    text = "$auditLogCount",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = if (isSelected) cs.onPrimary else cs.onSecondaryContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                            if (!isSelected) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(cs.primary)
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
private fun SmartInsightBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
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
        delta > 0 -> "Attend next $delta -> ${"%.1f%%".format(projectedPct)}"
        delta < 0 -> "Miss next ${-delta} -> ${"%.1f%%".format(projectedPct)}"
        else -> "Current: ${"%.1f%%".format(projectedPct)}"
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
                "%.1f%%".format(projection.maxPossiblePercentage)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemainingClassesModalBottomSheet(
    projection: SubjectRemainingProjection,
    today: LocalDate,
    use24HourFormat: Boolean,
    dateFormatter: DateTimeFormatter,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedFilter by remember { mutableStateOf(RemainingClassesFilter.ALL) }

    val occurrences = projection.occurrences
    val scheduledCount = remember(occurrences) {
        occurrences.count { it.status == RemainingClassStatus.SCHEDULED }
    }
    val excludedCount = remember(occurrences) {
        occurrences.count { it.status != RemainingClassStatus.SCHEDULED }
    }
    val filteredOccurrences = remember(occurrences, selectedFilter) {
        when (selectedFilter) {
            RemainingClassesFilter.ALL -> occurrences
            RemainingClassesFilter.SCHEDULED -> occurrences.filter { it.status == RemainingClassStatus.SCHEDULED }
            RemainingClassesFilter.EXCLUDED -> occurrences.filter { it.status != RemainingClassStatus.SCHEDULED }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        scrimColor = Color.Black.copy(alpha = 0.50f),
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets.navigationBars },
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Remaining Classes",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface
                )
                val summaryText = buildString {
                    append("${projection.remainingClasses} active")
                    if (excludedCount > 0) {
                        append(" • $excludedCount excluded by holidays/exams")
                    } else if (!projection.hasSemesterEndDate) {
                        append(" • Set semester end date")
                    }
                }
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                    color = cs.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val remainingFilterListState = rememberLazyListState()
            Box(modifier = Modifier.fillMaxWidth()) {
                LazyRow(
                    state = remainingFilterListState,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .excludeFromDragBack("subject_detail_remaining_filters")
                ) {
                    item(key = "filter_all") {
                        FilterChip(
                            selected = selectedFilter == RemainingClassesFilter.ALL,
                            onClick = { selectedFilter = RemainingClassesFilter.ALL },
                            label = { Text("All (${occurrences.size})", maxLines = 1, softWrap = false) }
                        )
                    }
                    item(key = "filter_scheduled") {
                        FilterChip(
                            selected = selectedFilter == RemainingClassesFilter.SCHEDULED,
                            onClick = { selectedFilter = RemainingClassesFilter.SCHEDULED },
                            label = { Text("Scheduled ($scheduledCount)", maxLines = 1, softWrap = false) }
                        )
                    }
                    item(key = "filter_excluded") {
                        FilterChip(
                            selected = selectedFilter == RemainingClassesFilter.EXCLUDED,
                            onClick = { selectedFilter = RemainingClassesFilter.EXCLUDED },
                            label = { Text("Holidays & Cancelled ($excludedCount)", maxLines = 1, softWrap = false) }
                        )
                    }
                }
                if (remainingFilterListState.canScrollForward) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(28.dp)
                            .height(40.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, cs.surfaceContainerLow)
                                )
                            )
                    )
                }
                if (remainingFilterListState.canScrollBackward) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(24.dp)
                            .height(40.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(cs.surfaceContainerLow, Color.Transparent)
                                )
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredOccurrences.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when {
                            !projection.hasSemesterEndDate -> "Set a semester end date to view remaining classes."
                            projection.isSemesterEndedOrCompleted -> "This semester has already ended."
                            selectedFilter == RemainingClassesFilter.EXCLUDED -> "No holiday, exam, or cancelled classes ahead."
                            else -> "No remaining classes scheduled for this subject."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = filteredOccurrences,
                        key = { idx, occ -> "${occ.epochDay}_${occ.startTime}_${occ.componentType}_${occ.status}_$idx" }
                    ) { idx, occ ->
                        RemainingOccurrenceRow(
                            occurrence = occ,
                            today = today,
                            use24HourFormat = use24HourFormat,
                            dateFormatter = dateFormatter,
                            index = idx,
                            count = filteredOccurrences.size
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RemainingOccurrenceRow(
    occurrence: RemainingClassOccurrence,
    today: LocalDate,
    use24HourFormat: Boolean,
    dateFormatter: DateTimeFormatter,
    index: Int,
    count: Int
) {
    val cs = MaterialTheme.colorScheme
    val date = remember(occurrence.epochDay) { LocalDate.ofEpochDay(occurrence.epochDay) }
    val daysUntil = ChronoUnit.DAYS.between(today, date).toInt().coerceAtLeast(0)
    val isScheduled = occurrence.status == RemainingClassStatus.SCHEDULED

    val (compBg, compFg) = when (occurrence.componentType.uppercase()) {
        ComponentType.LAB -> cs.tertiaryContainer to cs.onTertiaryContainer
        ComponentType.TUTORIAL -> cs.secondaryContainer to cs.onSecondaryContainer
        else -> cs.primaryContainer.copy(alpha = 0.75f) to cs.onPrimaryContainer
    }

    val (statusLabel, statusBg, statusFg) = when (occurrence.status) {
        RemainingClassStatus.SCHEDULED -> {
            val rel = when (daysUntil) {
                0 -> "Today"
                1 -> "Tomorrow"
                else -> "In ${daysUntil}d"
            }
            val colors = when (daysUntil) {
                0 -> cs.primaryContainer to cs.onPrimaryContainer
                1 -> cs.secondaryContainer to cs.onSecondaryContainer
                else -> cs.surfaceContainerHigh to cs.onSurfaceVariant
            }
            Triple(rel, colors.first, colors.second)
        }
        RemainingClassStatus.HOLIDAY -> {
            val label = occurrence.holidayLabel?.takeIf { it.isNotBlank() }?.let { "Holiday: $it" } ?: "Holiday"
            Triple(label, cs.tertiaryContainer.copy(alpha = 0.72f), cs.onTertiaryContainer)
        }
        RemainingClassStatus.EXAM_BREAK -> {
            Triple("Exam Break", cs.secondaryContainer.copy(alpha = 0.75f), cs.onSecondaryContainer)
        }
        RemainingClassStatus.CANCELLED -> {
            Triple("Cancelled", cs.errorContainer.copy(alpha = 0.75f), cs.onErrorContainer)
        }
    }

    val ext = LocalUniDeckColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isScheduled) ext.cardSurface else cs.surfaceContainer.copy(alpha = 0.72f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = cs.surfaceContainerHigh
                    ) {
                        Text(
                            text = date.format(dateFormatter),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS,
                                textDecoration = if (isScheduled) TextDecoration.None else TextDecoration.LineThrough
                            ),
                            color = if (isScheduled) cs.onSurface else cs.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = statusBg
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = statusFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isScheduled) compBg else compBg.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = occurrence.componentType,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isScheduled) compFg else compFg.copy(alpha = 0.75f),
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
                        tint = if (isScheduled) cs.primary else cs.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${AcademicCalculator.formatMinutes(occurrence.startTime, use24HourFormat)} – ${AcademicCalculator.formatMinutes(occurrence.endTime, use24HourFormat)}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMS,
                            textDecoration = if (isScheduled) TextDecoration.None else TextDecoration.LineThrough
                        ),
                        color = if (isScheduled) cs.onSurface else cs.onSurfaceVariant
                    )
                }
                if (occurrence.room.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = occurrence.room,
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
