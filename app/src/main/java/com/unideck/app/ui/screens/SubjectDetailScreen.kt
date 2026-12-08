package com.unideck.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.ui.components.ArchivedSemesterBanner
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

private enum class AuditLogFilter(val label: String) {
    ALL("All"),
    PRESENT("Present"),
    ABSENT("Absent"),
    CANCELLED("Cancelled")
}

@OptIn(ExperimentalMaterial3Api::class)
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
    onDeleteLog: (Long) -> Unit
) {
    if (course == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Course not found")
        }
        return
    }

    val ext = LocalUniDeckColors.current
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val courseLogs = remember(logs, course.id) { logs.filter { it.courseId == course.id } }
    val courseSchedules = remember(schedules, course.id) { schedules.filter { it.courseId == course.id } }

    val stats = remember(course, courseLogs, preferences.minAttendanceThreshold) {
        AcademicCalculator.computeAttendanceStats(
            logs = courseLogs,
            thresholdPercent = preferences.minAttendanceThreshold,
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
    var expandedLogId by remember { mutableStateOf<Long?>(null) }
    var selectedFilter by remember { mutableStateOf(AuditLogFilter.ALL) }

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
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d") }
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

    // Build upcoming scheduled classes respecting semester start/end dates, exam dates & completed status
    val upcoming = remember(courseSchedules, semester, isSemesterCompleted, today, examDates) {
        AcademicCalculator.computeUpcomingCourseClasses(
            schedules = courseSchedules,
            startDateEpochDay = semester?.startDateEpochDay,
            endDateEpochDay = semester?.endDateEpochDay,
            isSemesterCompleted = isSemesterCompleted,
            today = today,
            limit = 5,
            examDates = examDates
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
                        Text(course.code, style = MaterialTheme.typography.titleLarge)
                        Text(
                            course.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clipToBounds(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isReadOnly) {
                item(key = "detail_archived_banner") {
                    ArchivedSemesterBanner(onUnlock = onUnlockArchived)
                }
            }
            // 1. Hero Header with Split-Decimal 44sp + 20sp Typography
            item(key = "hero_header") {
                val wholePart = if (stats.totalCounted == 0) "--" else stats.percentage.toInt().toString()
                val decimalPart = if (stats.totalCounted == 0) "" else {
                    ".%02d%%".format(((stats.percentage - stats.percentage.toInt()) * 100).toInt().coerceIn(0, 99))
                }
                val accent = if (stats.totalCounted == 0) MaterialTheme.colorScheme.primary else healthColor(stats.health)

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
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(
                                        SpanStyle(
                                            fontSize = 44.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.75).sp,
                                            fontFeatureSettings = TABULAR_NUMS,
                                            color = MaterialTheme.colorScheme.onSurface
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
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${stats.present}/${stats.totalCounted} classes",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Required: ${preferences.minAttendanceThreshold}%",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                            .testTag("detail_offset_badge")
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { if (stats.totalCounted == 0) 0f else (stats.percentage / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = accent,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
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

            // 2. Swipeable Components Card (LECTURE / LAB / TUTORIAL)
            item(key = "swipeable_components") {
                Surface(
                    shape = UniformCardShape,
                    color = ext.cardSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Component Breakdown",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                breakdowns.indices.forEach { i ->
                                    Box(
                                        modifier = Modifier
                                            .size(if (pagerState.currentPage == i) 8.dp else 6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (pagerState.currentPage == i) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outline
                                                }
                                            )
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalPager(state = pagerState) { page ->
                            val item = breakdowns[page]
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = "Slot Weight ${item.slotWeight}x",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.primary,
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
                                            color = MaterialTheme.colorScheme.onSurface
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

            // 3. Attendance Trend Card (Tap to open Full Interactive Analytics)
            item(key = "trend_card") {
                Surface(
                    shape = UniformCardShape,
                    color = ext.cardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(UniformCardShape)
                        .clickable {
                            snackbarHostState?.currentSnackbarData?.dismiss()
                            onOpenAnalytics(course.id)
                        }
                        .testTag("open_analytics_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Attendance Trend",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (monthlyPct != null) {
                                            "This month: ${"%.1f%%".format(monthlyPct)}"
                                        } else {
                                            "This month: --"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                                        color = MaterialTheme.colorScheme.primary,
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
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = "Open full analytics",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        AttendanceTrendSparkline(
                            points = trendPoints,
                            thresholdPercent = preferences.minAttendanceThreshold
                        )
                    }
                }
            }

            // 4. Upcoming Classes
            item(key = "upcoming_header") {
                Text(
                    text = "Upcoming Classes",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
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
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = emptyMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                item(key = "upcoming_list") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        upcoming.forEachIndexed { idx, (date, slot) ->
                            ExpressiveGroupedCard(index = idx, count = upcoming.size) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = date.format(dateFmt),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${AcademicCalculator.formatMinutes(slot.startTime, preferences.use24HourFormat)} – ${AcademicCalculator.formatMinutes(slot.endTime, preferences.use24HourFormat)}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = slot.componentType,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (slot.roomNumber.isNotBlank()) {
                                            Text(
                                                text = "Room ${slot.roomNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Complete Per-Subject Attendance Audit Log (Virtualized LazyColumn with Filters & 1-Tap Inline Fix)
            item(key = "log_history_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Attendance Audit Log (${courseLogs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (courseLogs.isNotEmpty() && !isReadOnly) {
                            Text(
                                text = "Tap any entry to fix",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (courseLogs.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(vertical = 2.dp),
                            modifier = Modifier.testTag("audit_log_filter_row")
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
                                            text = if (filter == AuditLogFilter.ALL) {
                                                "${filter.label} ($count)"
                                            } else if (count > 0) {
                                                "${filter.label} ($count)"
                                            } else {
                                                filter.label
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                fontFeatureSettings = TABULAR_NUMS
                                            )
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
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No attendance logs recorded for ${course.code} yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else if (filteredHistory.isEmpty()) {
                item(key = "empty_filtered_audit_log") {
                    Surface(
                        shape = UniformCardShape,
                        color = ext.cardSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No ${selectedFilter.label} entries found for ${course.code}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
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
                        modifier = Modifier
                            .testTag("log_history_row_${log.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = LocalDate.ofEpochDay(log.dateEpochDay).format(dateFmt),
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
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                    fontSize = 13.sp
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
