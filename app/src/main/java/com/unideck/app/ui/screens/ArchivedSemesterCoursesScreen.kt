package com.unideck.app.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.unideck.app.ui.components.bringIntoViewOnFocusWithMargin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.OneOffClassEntity
import com.unideck.app.data.local.resolvedAttendanceTarget
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.formatDateRange
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.AttendanceStats
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.domain.SemesterRecapCalculator
import com.unideck.app.domain.SubjectNameFormatter
import com.unideck.app.ui.UniDeckViewModel
import com.unideck.app.ui.components.ArchivedSemesterBanner
import com.unideck.app.ui.components.isValidSpotlightBounds
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.components.safeSegment
import com.unideck.app.ui.components.spotlightScrimColor
import com.unideck.app.ui.theme.TABULAR_NUMS
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
private data class ArchivedCourseAnalysisItem(
    val course: CourseEntity,
    val displayTitle: String,
    val shortCode: String,
    val stats: AttendanceStats,
    val bestStreak: Int,
    val lectureCount: Int,
    val labCount: Int,
    val tutorialCount: Int
)

/**
 * Dedicated read-only (until unlocked) course attendance analysis screen for an archived semester.
 * Styled strictly from the user's active [MaterialTheme.colorScheme] (dynamic Material You,
 * custom accent swatches, dark-first M3, and pure #000000 AMOLED dark mode).
 */
@Composable
fun ArchivedSemesterCoursesScreen(
    semester: SemesterEntity?,
    allCourses: List<CourseEntity>,
    allLogs: List<AttendanceLogEntity>,
    minAttendanceThreshold: Int,
    isReadOnly: Boolean,
    onUnlockArchived: () -> Unit,
    onOpenCourseDetail: (Long) -> Unit,
    onBack: () -> Unit,
    allSchedules: List<ClassScheduleEntity> = emptyList(),
    semesterOneOffClasses: List<OneOffClassEntity> = emptyList(),
    isWaybackActive: Boolean = false,
    waybackSelectedEpochDay: Long? = null,
    hasSeenWaybackTutorial: Boolean = true,
    onEnterWayback: (List<AttendanceLogEntity>) -> Unit = {},
    onExitWayback: () -> Unit = {},
    onSelectWaybackDate: (Long, List<AttendanceLogEntity>) -> Unit = { _, _ -> },
    onUpdateLogStatus: (Long, String) -> Unit = { _, _ -> },
    onDeleteLog: (Long) -> Unit = {},
    onAddManualLog: (courseId: Long, dateEpochDay: Long, status: String, componentType: String) -> Unit = { _, _, _, _ -> },
    onMarkScheduledClass: (CourseEntity, Long, String, String) -> Unit = { _, _, _, _ -> },
    onAddOneOffClass: (courseId: Long, dateEpochDay: Long, componentType: String, startTime: Int, endTime: Int, note: String) -> Unit = { _, _, _, _, _, _ -> },
    onMarkOneOffClass: (Long, String) -> Unit = { _, _ -> },
    onDeleteOneOffClass: (Long) -> Unit = {},
    onMarkWaybackTutorialSeen: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()

    val semesterCourses = remember(semester?.id, allCourses) {
        val id = semester?.id ?: return@remember emptyList()
        allCourses.filter { it.semesterId == id }
    }

    val semesterCourseIds = remember(semesterCourses) {
        semesterCourses.map { it.id }.toSet()
    }

    val semesterLogs = remember(semesterCourseIds, allLogs) {
        if (semesterCourseIds.isEmpty()) emptyList()
        else allLogs.filter { it.courseId in semesterCourseIds }
    }

    val semesterSchedules = remember(semester?.id, allSchedules, semesterCourseIds) {
        val id = semester?.id ?: return@remember emptyList()
        allSchedules.filter { it.semesterId == id && it.courseId in semesterCourseIds }
    }

    val logsByCourse = remember(semesterLogs) {
        semesterLogs.groupBy { it.courseId }
    }

    val overallStats = remember(semesterCourses, semesterLogs, minAttendanceThreshold) {
        AcademicCalculator.computeSemesterAttendanceStats(
            courses = semesterCourses,
            allLogs = semesterLogs,
            thresholdPercent = minAttendanceThreshold
        )
    }

    var waybackButtonRectInRoot by remember { mutableStateOf<Rect?>(null) }
    var tutorialDismissedLocally by remember { mutableStateOf(false) }
    val showWaybackTutorial = semester != null &&
        !hasSeenWaybackTutorial &&
        !tutorialDismissedLocally &&
        waybackButtonRectInRoot.isValidSpotlightBounds()
    val tutorialBlurRadius by animateDpAsState(
        targetValue = if (showWaybackTutorial) 8.dp else 0.dp,
        animationSpec = tween(200),
        label = "waybackTutorialBlur"
    )
    val dismissWaybackTutorial: () -> Unit = {
        tutorialDismissedLocally = true
        onMarkWaybackTutorialSeen()
    }

    val courseItems = remember(semesterCourses, logsByCourse, minAttendanceThreshold) {
        semesterCourses.map { course ->
            val logs = logsByCourse[course.id].orEmpty()
            val stats = AcademicCalculator.computeAttendanceStats(
                logs = logs,
                thresholdPercent = course.resolvedAttendanceTarget(),
                initialAttended = course.initialAttended,
                initialTotal = course.initialTotal
            )
            val countedLogs = logs.filter { AttendanceStatus.normalize(it.status) != AttendanceStatus.CANCELLED }
            val resolvedShort = SubjectNameFormatter.resolveDisplayShortName(
                shortName = course.shortName,
                courseName = course.name,
                fallbackCode = course.code
            )
            val displayTitle = course.name.ifBlank { resolvedShort.ifBlank { course.code.ifBlank { "Course" } } }
            val shortCode = buildString {
                if (course.code.isNotBlank()) {
                    append(course.code.trim())
                }
                if (resolvedShort.isNotBlank() && !resolvedShort.equals(displayTitle, ignoreCase = true) && !resolvedShort.equals(course.code.trim(), ignoreCase = true)) {
                    if (isNotEmpty()) append(" · ")
                    append(resolvedShort)
                }
            }

            ArchivedCourseAnalysisItem(
                course = course,
                displayTitle = displayTitle,
                shortCode = shortCode,
                stats = stats,
                bestStreak = SemesterRecapCalculator.computeBestStreak(logs),
                lectureCount = countedLogs.count { it.componentType.equals(ComponentType.LECTURE, ignoreCase = true) },
                labCount = countedLogs.count { it.componentType.equals(ComponentType.LAB, ignoreCase = true) },
                tutorialCount = countedLogs.count { it.componentType.equals(ComponentType.TUTORIAL, ignoreCase = true) }
            )
        }.sortedWith(
            compareByDescending<ArchivedCourseAnalysisItem> { it.stats.totalCounted > 0 }
                .thenByDescending { it.stats.percentage }
                .thenBy { it.displayTitle.lowercase() }
        )
    }

    val metCount = remember(courseItems) {
        courseItems.count { it.stats.totalCounted > 0 && it.stats.percentage >= it.course.resolvedAttendanceTarget() }
    }
    val belowCount = remember(courseItems) {
        courseItems.count { it.stats.totalCounted > 0 && it.stats.percentage < it.course.resolvedAttendanceTarget() }
    }

    val waybackBounds = remember(semester, semesterLogs) {
        semester?.let { UniDeckViewModel.resolveWaybackBounds(it, semesterLogs) }
    }
    val effectiveWaybackDay = remember(waybackSelectedEpochDay, waybackBounds) {
        val bounds = waybackBounds ?: return@remember LocalDate.now().toEpochDay()
        (waybackSelectedEpochDay ?: bounds.first).coerceIn(bounds.first, bounds.second)
    }

    val listState = rememberLazyListState()
    val waybackSemesterId = if (isWaybackActive) semester?.id else null
    var wasWaybackActive by remember(semester?.id) { mutableStateOf(false) }
    LaunchedEffect(isWaybackActive, waybackSemesterId) {
        if (isWaybackActive && !wasWaybackActive) {
            listState.animateScrollToItem(0)
        }
        wasWaybackActive = isWaybackActive
    }

    var showAddLogDialog by remember { mutableStateOf(false) }
    var showAddExtraDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = cs.background,
            modifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && tutorialBlurRadius > 0.5.dp) {
                Modifier.blur(tutorialBlurRadius)
            } else {
                Modifier
            },
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onBack()
                        },
                        modifier = Modifier.testTag("archived_courses_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = cs.onSurface
                        )
                    }
                    Text(
                        text = semester?.name ?: "Archived Semester",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (semester != null) {
                        IconButton(
                            onClick = {
                                haptics.confirm()
                                if (isWaybackActive) {
                                    onExitWayback()
                                } else {
                                    onEnterWayback(semesterLogs)
                                }
                            },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = if (isWaybackActive) cs.primaryContainer else Color.Transparent,
                                contentColor = if (isWaybackActive) cs.onPrimaryContainer else cs.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .onGloballyPositioned { coords ->
                                    waybackButtonRectInRoot = coords.boundsInRoot()
                                }
                                .testTag("archived_wayback_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = if (isWaybackActive) "Exit Wayback mode" else "Enter Wayback mode"
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = cs.surfaceContainerHigh,
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Archived",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                ) {
                    if (isWaybackActive && semester != null) {
                        WaybackActiveBanner(
                            semesterName = semester.name,
                            selectedEpochDay = effectiveWaybackDay,
                            onExit = {
                                haptics.tick()
                                onExitWayback()
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    } else if (isReadOnly) {
                        ArchivedSemesterBanner(
                            onUnlock = onUnlockArchived,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isWaybackActive && semester != null && waybackBounds != null) {
                            item(key = "wayback_calendar_editor") {
                                WaybackCalendarEditorCard(
                                    startEpochDay = waybackBounds.first,
                                    endEpochDay = waybackBounds.second,
                                    selectedEpochDay = effectiveWaybackDay,
                                    semesterCourses = semesterCourses,
                                    semesterSchedules = semesterSchedules,
                                    semesterLogs = semesterLogs,
                                    semesterOneOffs = semesterOneOffClasses,
                                    onSelectDate = { day ->
                                        haptics.tick()
                                        onSelectWaybackDate(day, semesterLogs)
                                    },
                                    onUpdateLogStatus = { logId, status ->
                                        haptics.confirm()
                                        onUpdateLogStatus(logId, status)
                                    },
                                    onDeleteLog = { logId ->
                                        haptics.reject()
                                        onDeleteLog(logId)
                                    },
                                    onMarkScheduledClass = { course, comp, status ->
                                        haptics.confirm()
                                        onMarkScheduledClass(course, effectiveWaybackDay, comp, status)
                                    },
                                    onMarkOneOffClass = { oneOffId, status ->
                                        haptics.confirm()
                                        onMarkOneOffClass(oneOffId, status)
                                    },
                                    onDeleteOneOffClass = { oneOffId ->
                                        haptics.reject()
                                        onDeleteOneOffClass(oneOffId)
                                    },
                                    onOpenAddLog = { showAddLogDialog = true },
                                    onOpenAddExtra = { showAddExtraDialog = true }
                                )
                            }
                        }

                        if (semester != null) {
                            item(key = "archived_overview_card") {
                                ArchivedOverviewCard(
                                    semester = semester,
                                    overallStats = overallStats,
                                    courseCount = courseItems.size,
                                    metCount = metCount,
                                    belowCount = belowCount,
                                    thresholdPercent = minAttendanceThreshold
                                )
                            }
                        }

                        if (courseItems.isEmpty()) {
                            item(key = "archived_courses_empty") {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = cs.surfaceContainerLow,
                                    border = BorderStroke(1.dp, cs.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.School,
                                            contentDescription = null,
                                            tint = cs.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Text(
                                            text = "No courses in this semester",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onSurface
                                        )
                                        Text(
                                            text = "Attendance analysis will appear here when courses are recorded.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            item(key = "archived_courses_section_label") {
                                Text(
                                    text = "Course Attendance Analysis",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                                )
                            }

                            items(
                                items = courseItems,
                                key = { it.course.id }
                            ) { item ->
                                ArchivedCourseAnalysisCard(
                                    item = item,
                                    thresholdPercent = item.course.resolvedAttendanceTarget(),
                                    onClick = {
                                        haptics.tick()
                                        onOpenCourseDetail(item.course.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showWaybackTutorial,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160))
        ) {
            waybackButtonRectInRoot?.let { rect ->
                WaybackSpotlightTutorialOverlay(
                    buttonRectInLocal = rect,
                    onDismiss = dismissWaybackTutorial,
                    onTapHighlightedButton = {
                        dismissWaybackTutorial()
                        if (!isWaybackActive && semester != null) {
                            onEnterWayback(semesterLogs)
                        }
                    }
                )
            }
        }
    }

    if (showAddLogDialog && semesterCourses.isNotEmpty()) {
        WaybackAddEntryDialog(
            title = "Log Attendance",
            dateEpochDay = effectiveWaybackDay,
            courses = semesterCourses,
            isExtraClass = false,
            onDismiss = { showAddLogDialog = false },
            onConfirmLog = { courseId, comp, status ->
                onAddManualLog(courseId, effectiveWaybackDay, status, comp)
                showAddLogDialog = false
            },
            onConfirmExtra = { _, _, _, _, _ -> }
        )
    }

    if (showAddExtraDialog && semesterCourses.isNotEmpty()) {
        WaybackAddEntryDialog(
            title = "Add Extra Class",
            dateEpochDay = effectiveWaybackDay,
            courses = semesterCourses,
            isExtraClass = true,
            onDismiss = { showAddExtraDialog = false },
            onConfirmLog = { _, _, _ -> },
            onConfirmExtra = { courseId, comp, startMin, endMin, note ->
                onAddOneOffClass(courseId, effectiveWaybackDay, comp, startMin, endMin, note)
                showAddExtraDialog = false
            }
        )
    }
}

@Composable
private fun ArchivedOverviewCard(
    semester: SemesterEntity,
    overallStats: AttendanceStats,
    courseCount: Int,
    metCount: Int,
    belowCount: Int,
    thresholdPercent: Int
) {
    val cs = MaterialTheme.colorScheme
    val hasLogs = overallStats.totalCounted > 0
    val metOverall = hasLogs && overallStats.percentage >= thresholdPercent
    val finalPctText = if (!hasLogs) {
        "--"
    } else {
        PercentageFormatter.formatOverall(overallStats.present, overallStats.totalCounted)
    }

    val statusContainer = when {
        !hasLogs -> cs.secondaryContainer
        metOverall -> cs.primaryContainer
        else -> cs.errorContainer
    }
    val statusContent = when {
        !hasLogs -> cs.onSecondaryContainer
        metOverall -> cs.onPrimaryContainer
        else -> cs.onErrorContainer
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("archived_courses_overview_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Final Attendance",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = semester.formatDateRange(),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = finalPctText,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = cs.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusContainer
                ) {
                    Text(
                        text = when {
                            !hasLogs -> "No logs"
                            metOverall -> "Target $thresholdPercent% met"
                            else -> "Below $thresholdPercent%"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = statusContent,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "${overallStats.present}/${overallStats.totalCounted} classes · $courseCount ${if (courseCount == 1) "course" else "courses"}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (overallStats.cancelled > 0 || metCount > 0 || belowCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (metCount > 0) {
                        SummaryChip(
                            label = "$metCount met",
                            container = cs.primaryContainer.copy(alpha = 0.7f),
                            content = cs.onPrimaryContainer
                        )
                    }
                    if (belowCount > 0) {
                        SummaryChip(
                            label = "$belowCount below",
                            container = cs.errorContainer.copy(alpha = 0.8f),
                            content = cs.onErrorContainer
                        )
                    }
                    if (overallStats.cancelled > 0) {
                        SummaryChip(
                            label = "${overallStats.cancelled} cancelled",
                            container = cs.secondaryContainer.copy(alpha = 0.75f),
                            content = cs.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryChip(
    label: String,
    container: Color,
    content: Color
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = container
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = TABULAR_NUMS
            ),
            color = content,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun ArchivedCourseAnalysisCard(
    item: ArchivedCourseAnalysisItem,
    thresholdPercent: Int,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val stats = item.stats
    val hasLogs = stats.totalCounted > 0
    val metTarget = hasLogs && stats.percentage >= thresholdPercent
    val pctText = if (!hasLogs) {
        "--"
    } else {
        PercentageFormatter.formatCourse(stats.present, stats.totalCounted)
    }
    val progressFraction = if (!hasLogs) {
        0f
    } else {
        PercentageFormatter.progressFraction(stats.present, stats.totalCounted)
    }

    val statusContainer = when {
        !hasLogs -> cs.secondaryContainer
        metTarget -> cs.primaryContainer
        else -> cs.errorContainer
    }
    val statusContent = when {
        !hasLogs -> cs.onSecondaryContainer
        metTarget -> cs.onPrimaryContainer
        else -> cs.onErrorContainer
    }
    val progressTint = when {
        !hasLogs -> cs.outlineVariant
        metTarget -> cs.primary
        else -> cs.error
    }

    val marginText = when {
        !hasLogs -> "No classes logged"
        metTarget && stats.safeBunks > 0 -> "Margin: +${stats.safeBunks} safe ${if (stats.safeBunks == 1) "miss" else "misses"}"
        metTarget -> "Right at $thresholdPercent% target"
        else -> "Short by ${stats.classesNeeded} ${if (stats.classesNeeded == 1) "class" else "classes"}"
    }

    val sessionBreakdown = remember(item.lectureCount, item.labCount, item.tutorialCount) {
        buildList {
            if (item.lectureCount > 0) add("${item.lectureCount} Lec")
            if (item.labCount > 0) add("${item.labCount} Lab")
            if (item.tutorialCount > 0) add("${item.tutorialCount} Tut")
        }.joinToString(" · ")
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("archived_course_card_${item.course.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: course name/code + final percentage + chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.displayTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.shortCode.isNotBlank()) {
                        Text(
                            text = item.shortCode,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.2.sp
                            ),
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = pctText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = if (!hasLogs) cs.onSurfaceVariant else if (metTarget) cs.primary else cs.error,
                    maxLines = 1,
                    softWrap = false
                )

                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open course details",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Progress bar
            LinearProgressIndicator(
                progress = { progressFraction },
                color = progressTint,
                trackColor = cs.surfaceContainerHighest,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )

            // Counts + status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (stats.cancelled > 0) {
                        "${stats.present}/${stats.totalCounted} classes · ${stats.cancelled} cancelled"
                    } else {
                        "${stats.present}/${stats.totalCounted} classes"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (hasLogs) {
                            Icon(
                                imageVector = if (metTarget) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = statusContent,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = when {
                                !hasLogs -> "No logs"
                                metTarget -> "Target met"
                                else -> "Below target"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusContent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Margin & session/streak analysis footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = marginText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                val rightDetail = buildString {
                    if (sessionBreakdown.isNotEmpty()) append(sessionBreakdown)
                    if (item.bestStreak > 0) {
                        if (isNotEmpty()) append(" · ")
                        append("Streak ${item.bestStreak}")
                    }
                }
                if (rightDetail.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = rightDetail,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}


@Composable
private fun WaybackActiveBanner(
    semesterName: String,
    selectedEpochDay: Long,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()) }
    val dateLabel = remember(selectedEpochDay) { LocalDate.ofEpochDay(selectedEpochDay).format(dateFmt) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.primaryContainer,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wayback_active_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = cs.onPrimaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Wayback · $semesterName",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Editing $dateLabel",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                    color = cs.onPrimaryContainer.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onExit,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("wayback_exit_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = cs.onPrimaryContainer
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Exit",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun WaybackCalendarEditorCard(
    startEpochDay: Long,
    endEpochDay: Long,
    selectedEpochDay: Long,
    semesterCourses: List<CourseEntity>,
    semesterSchedules: List<ClassScheduleEntity>,
    semesterLogs: List<AttendanceLogEntity>,
    semesterOneOffs: List<OneOffClassEntity>,
    onSelectDate: (Long) -> Unit,
    onUpdateLogStatus: (Long, String) -> Unit,
    onDeleteLog: (Long) -> Unit,
    onMarkScheduledClass: (CourseEntity, String, String) -> Unit,
    onMarkOneOffClass: (Long, String) -> Unit,
    onDeleteOneOffClass: (Long) -> Unit,
    onOpenAddLog: () -> Unit,
    onOpenAddExtra: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val monthFmt = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    val fullDateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()) }
    val dayNameFmt = remember { DateTimeFormatter.ofPattern("EEE", Locale.getDefault()) }

    val allDays = remember(startEpochDay, endEpochDay) {
        val lo = minOf(startEpochDay, endEpochDay)
        val hi = maxOf(startEpochDay, endEpochDay)
        // Guard against extreme spans while covering full semesters comfortably
        val safeHi = minOf(hi, lo + 366L)
        (lo..safeHi).toList()
    }
    val dateListState = rememberLazyListState()
    LaunchedEffect(selectedEpochDay, allDays) {
        val idx = allDays.indexOf(selectedEpochDay)
        if (idx >= 0 && !dateListState.isScrollInProgress) {
            val targetIdx = (idx - 2).coerceAtLeast(0)
            val alreadyVisible = dateListState.layoutInfo.visibleItemsInfo.any { it.index == idx }
            if (!alreadyVisible && dateListState.firstVisibleItemIndex != targetIdx) {
                dateListState.animateScrollToItem(targetIdx)
            }
        }
    }

    val coursesById = remember(semesterCourses) { semesterCourses.associateBy { it.id } }
    val daysWithLogs = remember(semesterLogs) { semesterLogs.mapTo(HashSet()) { it.dateEpochDay } }
    val daysWithOneOffs = remember(semesterOneOffs) { semesterOneOffs.mapTo(HashSet()) { it.dateEpochDay } }

    val selectedDate = remember(selectedEpochDay) { LocalDate.ofEpochDay(selectedEpochDay) }
    val dayLogs = remember(semesterLogs, selectedEpochDay) {
        semesterLogs.filter { it.dateEpochDay == selectedEpochDay }.sortedBy { it.id }
    }
    val dayOneOffs = remember(semesterOneOffs, selectedEpochDay) {
        semesterOneOffs.filter { it.dateEpochDay == selectedEpochDay }.sortedBy { it.startTime }
    }
    val linkedOneOffLogIds = remember(dayOneOffs) {
        dayOneOffs.mapNotNullTo(HashSet()) { it.attendanceLogId }
    }
    val standaloneLogs = remember(dayLogs, linkedOneOffLogIds) {
        dayLogs.filter { it.id !in linkedOneOffLogIds }
    }
    val daySchedules = remember(semesterSchedules, selectedDate) {
        val dow = selectedDate.dayOfWeek.value
        semesterSchedules.filter { it.dayOfWeek == dow }.sortedBy { it.startTime }
    }
    val unloggedSchedules = remember(daySchedules, dayLogs) {
        val loggedKeys = dayLogs
            .filter { !it.isManualEntry && !it.isExtraClass }
            .mapTo(HashSet()) { "${it.courseId}|${it.componentType.uppercase()}" }
        daySchedules.filter { "${it.courseId}|${it.componentType.uppercase()}" !in loggedKeys }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wayback_calendar_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Month + quick Day 1 / prev / next controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = selectedDate.format(monthFmt),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selectedEpochDay != startEpochDay) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = cs.secondaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectDate(startEpochDay) }
                        ) {
                            Text(
                                text = "Day 1",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onSelectDate((selectedEpochDay - 7L).coerceAtLeast(startEpochDay)) },
                        enabled = selectedEpochDay > startEpochDay,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous week",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { onSelectDate((selectedEpochDay + 7L).coerceAtMost(endEpochDay)) },
                        enabled = selectedEpochDay < endEpochDay,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next week",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Strictly bounded [startDate, endDate] scrollable date strip
            LazyRow(
                state = dateListState,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(items = allDays, key = { it }) { day ->
                    val date = LocalDate.ofEpochDay(day)
                    val isSelected = day == selectedEpochDay
                    val hasActivity = day in daysWithLogs || day in daysWithOneOffs
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) cs.primary else cs.surfaceContainerHighest.copy(alpha = 0.7f),
                        modifier = Modifier
                            .width(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectDate(day) }
                            .testTag("wayback_day_$day")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = date.format(dayNameFmt).take(3),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (isSelected) cs.onPrimary.copy(alpha = 0.85f) else cs.onSurfaceVariant,
                                maxLines = 1
                            )
                            Text(
                                text = date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = if (isSelected) cs.onPrimary else cs.onSurface,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            !hasActivity -> Color.Transparent
                                            isSelected -> cs.onPrimary
                                            else -> cs.primary
                                        }
                                    )
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))

            // Selected date header + quick add buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedDate.format(fullDateFmt),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (semesterCourses.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onOpenAddLog,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .testTag("wayback_add_log_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Log", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        OutlinedButton(
                            onClick = onOpenAddExtra,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .testTag("wayback_add_extra_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Extra", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            // Existing attendance_logs on selected date
            if (standaloneLogs.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    standaloneLogs.forEach { log ->
                        val course = coursesById[log.courseId]
                        val title = course?.let {
                            SubjectNameFormatter.resolveDisplayShortName(it.shortName, it.name, it.code)
                        } ?: "Course"
                        val normalized = AttendanceStatus.normalize(log.status)
                        WaybackEntryRow(
                            title = title,
                            subtitle = buildString {
                                append(log.componentType.lowercase().replaceFirstChar { it.titlecase() })
                                if (log.isExtraClass) append(" · Extra")
                                if (log.isManualEntry && !log.isExtraClass) append(" · Manual")
                            },
                            activeStatus = normalized,
                            onSelectStatus = { newStatus -> onUpdateLogStatus(log.id, newStatus) },
                            onDelete = { onDeleteLog(log.id) }
                        )
                    }
                }
            }

            // Existing one_off_classes on selected date
            if (dayOneOffs.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    dayOneOffs.forEach { oneOff ->
                        val course = coursesById[oneOff.courseId]
                        val title = course?.let {
                            SubjectNameFormatter.resolveDisplayShortName(it.shortName, it.name, it.code)
                        } ?: "Course"
                        val linkedLog = oneOff.attendanceLogId?.let { id -> dayLogs.firstOrNull { it.id == id } }
                        val currentStatus = linkedLog?.let { AttendanceStatus.normalize(it.status) }
                        val timeRange = "${formatMinutesCompact(oneOff.startTime)}–${formatMinutesCompact(oneOff.endTime)}"
                        WaybackEntryRow(
                            title = title,
                            subtitle = "Extra · ${oneOff.componentType.lowercase().replaceFirstChar { it.titlecase() }} · $timeRange",
                            activeStatus = currentStatus,
                            onSelectStatus = { status -> onMarkOneOffClass(oneOff.id, status) },
                            onDelete = { onDeleteOneOffClass(oneOff.id) }
                        )
                    }
                }
            }

            // Unlogged scheduled classes on this day of week
            if (unloggedSchedules.isNotEmpty()) {
                Text(
                    text = "Unlogged timetable slots",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    unloggedSchedules.forEach { slot ->
                        val course = coursesById[slot.courseId] ?: return@forEach
                        val title = SubjectNameFormatter.resolveDisplayShortName(course.shortName, course.name, course.code)
                        val timeRange = "${formatMinutesCompact(slot.startTime)}–${formatMinutesCompact(slot.endTime)}"
                        WaybackEntryRow(
                            title = title,
                            subtitle = "${slot.componentType.lowercase().replaceFirstChar { it.titlecase() }} · $timeRange",
                            activeStatus = null,
                            onSelectStatus = { status -> onMarkScheduledClass(course, slot.componentType, status) },
                            onDelete = null
                        )
                    }
                }
            }

            if (standaloneLogs.isEmpty() && dayOneOffs.isEmpty() && unloggedSchedules.isEmpty()) {
                Text(
                    text = "No classes logged on this date. Use + Log or + Extra to add one directly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun WaybackEntryRow(
    title: String,
    subtitle: String,
    activeStatus: String?,
    onSelectStatus: (String) -> Unit,
    onDelete: (() -> Unit)?
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cs.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            listOf(
                AttendanceStatus.PRESENT to "P",
                AttendanceStatus.ABSENT to "A",
                AttendanceStatus.CANCELLED to "C"
            ).forEach { (status, label) ->
                val selected = activeStatus == status
                val bg = when {
                    !selected -> cs.surfaceContainerHighest.copy(alpha = 0.7f)
                    status == AttendanceStatus.PRESENT -> Color(0xFF1F8A4C)
                    status == AttendanceStatus.ABSENT -> Color(0xFFD9383A)
                    else -> Color(0xFF2563EB)
                }
                val fg = when {
                    !selected -> cs.onSurfaceVariant.copy(alpha = 0.75f)
                    else -> Color.White
                }
                val border = if (selected) {
                    null
                } else {
                    BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f))
                }
                Surface(
                    shape = CircleShape,
                    color = bg,
                    border = border,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { onSelectStatus(status) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = fg
                        )
                    }
                }
            }
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete entry",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WaybackAddEntryDialog(
    title: String,
    dateEpochDay: Long,
    courses: List<CourseEntity>,
    isExtraClass: Boolean,
    onDismiss: () -> Unit,
    onConfirmLog: (courseId: Long, componentType: String, status: String) -> Unit,
    onConfirmExtra: (courseId: Long, componentType: String, startMinutes: Int, endMinutes: Int, note: String) -> Unit
) {
    var selectedCourseId by remember(courses) { mutableStateOf(courses.firstOrNull()?.id ?: 0L) }
    var selectedComponent by remember { mutableStateOf(ComponentType.LECTURE) }
    var selectedStatus by remember { mutableStateOf(AttendanceStatus.PRESENT) }
    var note by remember { mutableStateOf("") }
    val dateLabel = remember(dateEpochDay) {
        LocalDate.ofEpochDay(dateEpochDay).format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Course", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(courses, key = { it.id }) { c ->
                        val label = SubjectNameFormatter.resolveDisplayShortName(c.shortName, c.name, c.code)
                        FilterChip(
                            selected = selectedCourseId == c.id,
                            onClick = { selectedCourseId = c.id },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }
                Text("Component", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        ComponentType.LECTURE to "Lecture",
                        ComponentType.LAB to "Lab",
                        ComponentType.TUTORIAL to "Tut"
                    ).forEach { (comp, label) ->
                        FilterChip(
                            selected = selectedComponent == comp,
                            onClick = { selectedComponent = comp },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }
                if (!isExtraClass) {
                    Text("Status", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            AttendanceStatus.PRESENT to "Present",
                            AttendanceStatus.ABSENT to "Absent",
                            AttendanceStatus.CANCELLED to "Cancel"
                        ).forEach { (st, label) ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = st },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note (optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewOnFocusWithMargin(32.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedCourseId == 0L) return@Button
                    if (isExtraClass) {
                        onConfirmExtra(selectedCourseId, selectedComponent, 10 * 60, 11 * 60, note.trim())
                    } else {
                        onConfirmLog(selectedCourseId, selectedComponent, selectedStatus)
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun WaybackSpotlightTutorialOverlay(
    buttonRectInLocal: Rect,
    onDismiss: () -> Unit,
    onTapHighlightedButton: () -> Unit
) {
    if (!buttonRectInLocal.isValidSpotlightBounds()) return
    BackHandler(onBack = onDismiss)

    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scrimColor = spotlightScrimColor(cs)

    val arrowDrawProgress = remember { Animatable(0f) }
    val bobOffset = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        arrowDrawProgress.snapTo(0f)
        arrowDrawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
        bobOffset.snapTo(0f)
        bobOffset.animateTo(
            targetValue = 6f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
        bobOffset.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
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
        val btnWidthDp = with(density) { buttonRectInLocal.width.toDp() }
        val btnHeightDp = with(density) { buttonRectInLocal.height.toDp() }
        val btnCenterX = buttonRectInLocal.left + buttonRectInLocal.width / 2f
        val btnBottomY = buttonRectInLocal.bottom

        val arrowColor = cs.primary
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cardHorizontalPadding = 20.dp.toPx()
            val cardWidth = (size.width - cardHorizontalPadding * 2f).coerceAtLeast(0f)
            val startX = (cardHorizontalPadding + cardWidth * 0.55f).coerceAtMost(btnCenterX - 24.dp.toPx())
            val startY = btnBottomY + 76.dp.toPx() + bobOffset.value
            val endX = btnCenterX
            val endY = btnBottomY + 10.dp.toPx()

            val dx = endX - startX
            val dy = startY - endY
            val cp1X = startX + dx * 0.72f
            val cp1Y = startY - dy * 0.16f
            val cp2X = endX - min(14.dp.toPx(), abs(dx) * 0.12f)
            val cp2Y = endY + dy * 0.52f

            val fullPath = Path().apply {
                moveTo(startX, startY)
                cubicTo(cp1X, cp1Y, cp2X, cp2Y, endX, endY)
            }
            val partialPath = Path()
            PathMeasure().apply {
                setPath(fullPath, false)
                safeSegment(arrowDrawProgress.value, partialPath)
            }
            val strokeStyle = Stroke(
                width = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            drawPath(
                path = partialPath,
                color = arrowColor,
                style = strokeStyle
            )
            if (arrowDrawProgress.value > 0.85f) {
                val headAlpha = ((arrowDrawProgress.value - 0.85f) / 0.15f).coerceIn(0f, 1f)
                val angle = atan2(endY - cp2Y, endX - cp2X)
                val wingLength = 12.dp.toPx()
                val wingSpread = Math.toRadians(35.0).toFloat()
                val leftX = endX - wingLength * cos(angle - wingSpread)
                val leftY = endY - wingLength * sin(angle - wingSpread)
                val rightX = endX - wingLength * cos(angle + wingSpread)
                val rightY = endY - wingLength * sin(angle + wingSpread)

                val headPath = Path().apply {
                    moveTo(leftX, leftY)
                    lineTo(endX, endY)
                    lineTo(rightX, rightY)
                }
                drawPath(
                    path = headPath,
                    color = arrowColor.copy(alpha = headAlpha),
                    style = strokeStyle
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = cs.primary.copy(alpha = 0.24f),
            border = BorderStroke(2.dp, cs.primaryContainer),
            modifier = Modifier
                .offset {
                    IntOffset(
                        (buttonRectInLocal.left - 4.dp.toPx()).roundToInt(),
                        (buttonRectInLocal.top - 4.dp.toPx()).roundToInt()
                    )
                }
                .size(width = btnWidthDp + 8.dp, height = btnHeightDp + 8.dp)
        ) {}

        FilledTonalIconButton(
            onClick = onTapHighlightedButton,
            modifier = Modifier
                .offset {
                    IntOffset(
                        buttonRectInLocal.left.roundToInt(),
                        buttonRectInLocal.top.roundToInt()
                    )
                }
                .size(width = btnWidthDp, height = btnHeightDp)
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = "Enter Wayback mode"
            )
        }

        val cardTopDp = with(density) { (btnBottomY + 84.dp.toPx()).toDp() }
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
                    .testTag("wayback_tutorial_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Wayback Editing",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface
                    )
                    Text(
                        text = "Tap the history icon to unlock this archived semester and jump to Day 1. Add, edit, or delete real attendance logs and extra classes while Final Attendance updates live.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = onDismiss,
                            shape = CircleShape,
                            modifier = Modifier.testTag("wayback_tutorial_got_it")
                        ) {
                            Text("Got it", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private fun formatMinutesCompact(totalMinutes: Int): String {
    val safe = totalMinutes.coerceIn(0, 1439)
    val h = safe / 60
    val m = safe % 60
    return String.format(Locale.getDefault(), "%02d:%02d", h, m)
}
