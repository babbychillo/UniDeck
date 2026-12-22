package com.unideck.app.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.resolvedAttendanceTarget
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.ui.components.ExpressiveBentoMetricTile
import com.unideck.app.ui.components.excludeFromDragBack
import com.unideck.app.ui.components.HeroTintCard
import com.unideck.app.ui.components.InteractiveAttendanceTrendChart
import com.unideck.app.ui.components.LegendDot
import com.unideck.app.ui.components.UniformCardShape
import com.unideck.app.ui.components.WeekdayBreakdownChart
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceAnalyticsScreen(
    course: CourseEntity?,
    logs: List<AttendanceLogEntity>,
    preferences: UserPreferences,
    onBack: () -> Unit,
    allCourses: List<CourseEntity> = emptyList(),
    isSemesterCompleted: Boolean = false,
    semesterEndEpochDay: Long? = null
) {
    val ext = LocalUniDeckColors.current
    val filteredLogs = remember(logs, course) {
        if (course != null) logs.filter { it.courseId == course.id } else logs
    }
    val effectiveThreshold = remember(course, preferences.minAttendanceThreshold) {
        course?.resolvedAttendanceTarget() ?: preferences.minAttendanceThreshold
    }
    val stats = remember(course, filteredLogs, effectiveThreshold) {
        AcademicCalculator.computeAttendanceStats(
            logs = filteredLogs,
            thresholdPercent = effectiveThreshold,
            initialAttended = course?.initialAttended ?: 0,
            initialTotal = course?.initialTotal ?: 0
        )
    }
    val monthlyPct = remember(filteredLogs) {
        AcademicCalculator.computeMonthlyPercentage(filteredLogs)
    }
    val trendPoints = remember(course, filteredLogs) {
        AcademicCalculator.computeTrendPoints(
            logs = filteredLogs,
            initialAttended = course?.initialAttended ?: 0,
            initialTotal = course?.initialTotal ?: 0
        )
    }
    val weekdayStats = remember(filteredLogs) {
        AcademicCalculator.computeWeekdayBreakdown(filteredLogs)
    }
    val streak = remember(filteredLogs) {
        AcademicCalculator.computeCurrentStreak(filteredLogs)
    }

    var sliderDelta by remember { mutableFloatStateOf(0f) }
    val deltaInt = sliderDelta.roundToInt()
    val projectedPct = remember(stats, deltaInt) {
        AcademicCalculator.projectAttendance(stats.present, stats.totalCounted, deltaInt)
    }

    val cs = MaterialTheme.colorScheme
    val today = remember { LocalDate.now() }
    val logsByEpoch = remember(filteredLogs) { filteredLogs.groupBy { it.dateEpochDay } }
    val dayStatusByEpoch = remember(logsByEpoch) {
        logsByEpoch.mapValues { (_, dayLogs) ->
            val statuses = dayLogs.map { AttendanceStatus.normalize(it.status) }
            when {
                AttendanceStatus.ABSENT in statuses -> HeatmapDayStatus.ABSENT
                AttendanceStatus.PRESENT in statuses -> HeatmapDayStatus.PRESENT
                AttendanceStatus.CANCELLED in statuses -> HeatmapDayStatus.CANCELLED
                else -> HeatmapDayStatus.NONE
            }
        }
    }

    val courseById = remember(allCourses, course) {
        buildMap {
            allCourses.forEach { put(it.id, it) }
            if (course != null) put(course.id, course)
        }
    }

    var selectedHeatmapEpochDay by remember { mutableStateOf<Long?>(null) }
    var lastDisplayedHeatmapEpochDay by remember { mutableStateOf<Long?>(null) }
    if (selectedHeatmapEpochDay != null) {
        lastDisplayedHeatmapEpochDay = selectedHeatmapEpochDay
    }
    var selectedWeekday by remember { mutableStateOf<DayOfWeek?>(null) }
    var lastDisplayedWeekday by remember { mutableStateOf<DayOfWeek?>(null) }
    if (selectedWeekday != null) {
        lastDisplayedWeekday = selectedWeekday
    }
    val isHeatmapOverlayVisible = selectedHeatmapEpochDay != null
    val isWeekdayOverlayVisible = selectedWeekday != null
    val isAnyOverlayVisible = isHeatmapOverlayVisible || isWeekdayOverlayVisible
    val supportsOsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val backdropBlurRadius by animateDpAsState(
        targetValue = if (isAnyOverlayVisible && supportsOsBlur) 12.dp else 0.dp,
        animationSpec = tween(durationMillis = 220),
        label = "analytics_backdrop_blur"
    )
    val backdropScrimAlpha by animateFloatAsState(
        targetValue = if (isAnyOverlayVisible) {
            if (supportsOsBlur) 0.42f else 0.6f
        } else {
            0f
        },
        animationSpec = tween(durationMillis = 220),
        label = "analytics_backdrop_scrim"
    )

    val dismissOverlays: () -> Unit = {
        selectedHeatmapEpochDay = null
        selectedWeekday = null
    }

    BackHandler(enabled = isAnyOverlayVisible) {
        dismissOverlays()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (supportsOsBlur && backdropBlurRadius > 0.dp) {
                        Modifier.blur(backdropBlurRadius)
                    } else {
                        Modifier
                    }
                ),
            topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (course != null) "${course.code} Analytics" else "Attendance Analytics",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (course != null) {
                            Text(
                                text = course.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("analytics_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Full Interactive Trend Chart (Touch-to-Scrub)
            item(key = "full_trend_chart") {
                Surface(
                    shape = UniformCardShape,
                    color = ext.cardSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Cumulative Attendance Trend",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        InteractiveAttendanceTrendChart(
                            points = trendPoints,
                            thresholdPercent = preferences.minAttendanceThreshold
                        )
                    }
                }
            }

            // 2. Monthly vs Overall Bento Tiles
            item(key = "monthly_vs_overall") {
                val delta = if (monthlyPct != null && stats.totalCounted > 0) {
                    monthlyPct - stats.percentage
                } else null
                val deltaSubtitle = delta?.let {
                    val sign = if (it >= 0) "+" else ""
                    "$sign${PercentageFormatter.formatCourse(it)} vs overall"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExpressiveBentoMetricTile(
                        label = "THIS MONTH",
                        value = monthlyPct?.let { PercentageFormatter.formatCourse(it) } ?: "--",
                        subtitle = deltaSubtitle,
                        emphasized = true,
                        accentColor = if (delta != null) {
                            if (delta >= 0) ext.safe else ext.danger
                        } else null,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveBentoMetricTile(
                        label = "OVERALL",
                        value = if (stats.totalCounted == 0) "--" else PercentageFormatter.formatCourse(stats.present, stats.totalCounted),
                        subtitle = "${stats.present}/${stats.totalCounted} attended",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. What-If & Recovery Simulator + Streak & Buffer
            item(key = "what_if_recovery_calculator") {
                HeroTintCard {
                    Text(
                        text = "What-If & Recovery Simulator",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val scenarioLabel = when {
                        deltaInt == 0 -> "Current standing (slide left to miss, right to attend)"
                        deltaInt > 0 -> "If I attend the next $deltaInt ${if (deltaInt == 1) "class" else "classes"}"
                        else -> "If I miss the next ${abs(deltaInt)} ${if (abs(deltaInt) == 1) "class" else "classes"}"
                    }
                    Text(
                        text = scenarioLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (stats.totalCounted == 0 && deltaInt == 0) "--" else PercentageFormatter.formatCourse(projectedPct),
                            style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                            color = if (projectedPct >= effectiveThreshold) ext.safe else ext.danger
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (projectedPct >= effectiveThreshold) ext.presentFill else ext.absentFill
                        ) {
                            Text(
                                text = if (projectedPct >= effectiveThreshold) "Above $effectiveThreshold%" else "Below $effectiveThreshold%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (projectedPct >= effectiveThreshold) ext.safe else ext.danger,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Slider(
                        value = sliderDelta,
                        onValueChange = { sliderDelta = it },
                        valueRange = -15f..15f,
                        steps = 29,
                        modifier = Modifier
                            .fillMaxWidth()
                            .excludeFromDragBack("analytics_bunk_recovery_slider")
                            .testTag("bunk_recovery_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Miss 15", style = MaterialTheme.typography.labelSmall, color = ext.danger)
                        Text("0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Attend 15", style = MaterialTheme.typography.labelSmall, color = ext.safe)
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = ext.margin
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "STREAK",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.6.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "$streak",
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = if (stats.safeBunks > 0) ext.safe else ext.danger
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (stats.percentage >= effectiveThreshold) "SAFE BUFFER" else "TO RECOVER",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.6.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (stats.percentage >= effectiveThreshold) "${stats.safeBunks}" else "-${stats.classesNeeded}",
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Day-of-Week Breakdown
            item(key = "weekday_breakdown") {
                Surface(
                    shape = UniformCardShape,
                    color = ext.cardSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Day-of-Week Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Spot which weekdays get missed most often • Tap a day for classes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        WeekdayBreakdownChart(
                            stats = weekdayStats,
                            thresholdPercent = preferences.minAttendanceThreshold,
                            selectedDay = selectedWeekday,
                            onSelectDay = { day ->
                                selectedHeatmapEpochDay = null
                                selectedWeekday = if (selectedWeekday == day) null else day
                            }
                        )
                    }
                }
            }

            // 5. GitHub-inspired 12-week Attendance Heatmap
            item(key = "attendance_heatmap") {
                AttendanceHeatmapCard(
                    logs = filteredLogs,
                    selectedEpochDay = selectedHeatmapEpochDay,
                    isSemesterCompleted = isSemesterCompleted,
                    semesterEndEpochDay = semesterEndEpochDay,
                    onSelectEpochDay = { epoch ->
                        selectedWeekday = null
                        selectedHeatmapEpochDay = if (selectedHeatmapEpochDay == epoch) null else epoch
                    }
                )
            }
        }
        }

        // Translucent dismissible scrim (API < 31 uses 0f -> 0.6f scrim without OS blur)
        if (backdropScrimAlpha > 0.01f) {
            val scrimInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cs.scrim.copy(alpha = backdropScrimAlpha))
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null
                    ) { dismissOverlays() }
                    .testTag("heatmap_overlay_scrim")
            )
        }

        // Floating Material 3 Expressive Day Detail Card
        AnimatedVisibility(
            visible = isHeatmapOverlayVisible,
            enter = fadeIn(animationSpec = tween(durationMillis = 180)) +
                scaleIn(
                    initialScale = 0.86f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)
                ),
            exit = fadeOut(animationSpec = tween(durationMillis = 140)) +
                scaleOut(
                    targetScale = 0.9f,
                    animationSpec = tween(durationMillis = 160)
                ),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp)
        ) {
            val activeEpoch = lastDisplayedHeatmapEpochDay ?: return@AnimatedVisibility
            val activeDate = LocalDate.ofEpochDay(activeEpoch)
            val isFuture = activeDate.isAfter(today)
            val dayLogs = if (isFuture) emptyList() else logsByEpoch[activeEpoch].orEmpty()
            val status = if (isFuture) {
                HeatmapDayStatus.NONE
            } else {
                dayStatusByEpoch[activeEpoch] ?: HeatmapDayStatus.NONE
            }
            HeatmapDayDetailFloatingCard(
                date = activeDate,
                isFuture = isFuture,
                status = status,
                dayLogs = dayLogs,
                onDismiss = { selectedHeatmapEpochDay = null }
            )
        }

        // Floating Material 3 Expressive Weekday Detail Card
        AnimatedVisibility(
            visible = isWeekdayOverlayVisible,
            enter = fadeIn(animationSpec = tween(durationMillis = 180)) +
                scaleIn(
                    initialScale = 0.86f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)
                ),
            exit = fadeOut(animationSpec = tween(durationMillis = 140)) +
                scaleOut(
                    targetScale = 0.9f,
                    animationSpec = tween(durationMillis = 160)
                ),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp)
        ) {
            val activeDay = lastDisplayedWeekday ?: return@AnimatedVisibility
            val dayStat = weekdayStats.firstOrNull { it.dayOfWeek == activeDay }
            val dayLogs = remember(filteredLogs, activeDay) {
                filteredLogs
                    .filter { LocalDate.ofEpochDay(it.dateEpochDay).dayOfWeek == activeDay }
                    .sortedWith(compareByDescending<AttendanceLogEntity> { it.dateEpochDay }.thenByDescending { it.id })
            }
            WeekdayDetailFloatingCard(
                dayOfWeek = activeDay,
                presentCount = dayStat?.present ?: 0,
                countedTotal = dayStat?.total ?: 0,
                thresholdPercent = effectiveThreshold,
                dayLogs = dayLogs,
                courseById = courseById,
                onDismiss = { selectedWeekday = null }
            )
        }
    }
}

private enum class HeatmapDayStatus {
    NONE, PRESENT, ABSENT, CANCELLED
}

@Composable
private fun HeatmapDayDetailFloatingCard(
    date: LocalDate,
    isFuture: Boolean,
    status: HeatmapDayStatus,
    dayLogs: List<AttendanceLogEntity>,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()) }

    val presentCount = dayLogs.count { AttendanceStatus.isAttended(it.status) }
    val absentCount = dayLogs.count { AttendanceStatus.normalize(it.status) == AttendanceStatus.ABSENT }
    val cancelledCount = dayLogs.count { AttendanceStatus.normalize(it.status) == AttendanceStatus.CANCELLED }
    val notes = dayLogs.mapNotNull { it.note.trim().takeIf(String::isNotEmpty) }.distinct()

    val statusLabel = when (status) {
        HeatmapDayStatus.PRESENT -> "Present"
        HeatmapDayStatus.ABSENT -> "Absent"
        HeatmapDayStatus.CANCELLED -> "Can"
        HeatmapDayStatus.NONE -> if (isFuture) "Upcoming" else "None"
    }
    val statusMeaning = when (status) {
        HeatmapDayStatus.PRESENT -> "Attended class counted toward your attendance percentage and streak."
        HeatmapDayStatus.ABSENT -> "Missed class reducing your attendance percentage and safe buffer."
        HeatmapDayStatus.CANCELLED -> "Cancelled class excluded from the attendance denominator."
        HeatmapDayStatus.NONE -> if (isFuture) {
            "Future date - no attendance recorded yet."
        } else {
            "No scheduled or logged class on this day."
        }
    }
    val statusContainer = when (status) {
        HeatmapDayStatus.PRESENT -> ext.safe.copy(alpha = 0.18f)
        HeatmapDayStatus.ABSENT -> ext.danger.copy(alpha = 0.18f)
        HeatmapDayStatus.CANCELLED -> ext.cancelledSelected.copy(alpha = 0.2f)
        HeatmapDayStatus.NONE -> cs.secondaryContainer
    }
    val statusContent = when (status) {
        HeatmapDayStatus.PRESENT -> ext.safe
        HeatmapDayStatus.ABSENT -> ext.danger
        HeatmapDayStatus.CANCELLED -> ext.cancelledSelected
        HeatmapDayStatus.NONE -> cs.onSecondaryContainer
    }
    val sessionSummary = buildList {
        if (presentCount > 0) add("$presentCount present")
        if (absentCount > 0) add("$absentCount absent")
        if (cancelledCount > 0) add("$cancelledCount cancelled")
    }.joinToString(" · ")

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant),
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .testTag("heatmap_day_detail_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = date.format(dateFormatter),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("heatmap_day_detail_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close details",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusContainer
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = statusContent,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (sessionSummary.isNotEmpty()) {
                    Text(
                        text = sessionSummary,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = cs.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = statusMeaning,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant
            )

            if (notes.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Note: ${notes.joinToString(" • ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekdayDetailFloatingCard(
    dayOfWeek: DayOfWeek,
    presentCount: Int,
    countedTotal: Int,
    thresholdPercent: Int,
    dayLogs: List<AttendanceLogEntity>,
    courseById: Map<Long, CourseEntity>,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val dayTitle = remember(dayOfWeek) {
        dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
    }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()) }
    val percentage = if (countedTotal == 0) 0.0 else (presentCount * 100.0) / countedTotal
    val cancelledCount = remember(dayLogs) {
        dayLogs.count { AttendanceStatus.normalize(it.status) == AttendanceStatus.CANCELLED }
    }

    val summaryContainer = when {
        countedTotal == 0 -> cs.secondaryContainer
        percentage < thresholdPercent -> ext.danger.copy(alpha = 0.18f)
        percentage < thresholdPercent + 5 -> ext.margin.copy(alpha = 0.18f)
        else -> ext.safe.copy(alpha = 0.18f)
    }
    val summaryContent = when {
        countedTotal == 0 -> cs.onSecondaryContainer
        percentage < thresholdPercent -> ext.danger
        percentage < thresholdPercent + 5 -> ext.margin
        else -> ext.safe
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant),
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 380.dp)
            .testTag("weekday_detail_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dayTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("weekday_detail_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close details",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = summaryContainer
                ) {
                    Text(
                        text = if (countedTotal == 0) "--" else PercentageFormatter.formatInt(presentCount, countedTotal),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = summaryContent,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                val countSummary = buildList {
                    if (countedTotal > 0) add("$presentCount/$countedTotal attended")
                    if (cancelledCount > 0) add("$cancelledCount cancelled")
                }.joinToString(" · ")
                if (countSummary.isNotEmpty()) {
                    Text(
                        text = countSummary,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (dayLogs.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No classes recorded on this day",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dayLogs.forEach { log ->
                        val normalized = AttendanceStatus.normalize(log.status)
                        val isAttended = AttendanceStatus.isAttended(normalized)
                        val (badgeLabel, badgeContainer, badgeContent) = when {
                            normalized == AttendanceStatus.ABSENT -> Triple(
                                "Absent",
                                ext.danger.copy(alpha = 0.16f),
                                ext.danger
                            )
                            normalized == AttendanceStatus.CANCELLED -> Triple(
                                "Can",
                                ext.cancelledSelected.copy(alpha = 0.18f),
                                ext.cancelledSelected
                            )
                            isAttended -> Triple(
                                "Present",
                                ext.safe.copy(alpha = 0.16f),
                                ext.safe
                            )
                            else -> Triple(
                                "None",
                                cs.secondaryContainer,
                                cs.onSecondaryContainer
                            )
                        }
                        val logDate = LocalDate.ofEpochDay(log.dateEpochDay)
                        val courseInfo = courseById[log.courseId]
                        val titleText = if (courseInfo != null) {
                            "${courseInfo.code} · ${log.componentType}"
                        } else {
                            log.componentType
                        }
                        val noteText = log.note.trim()

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceContainer,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = titleText,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = logDate.format(dateFormatter),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    if (noteText.isNotEmpty()) {
                                        Text(
                                            text = noteText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = badgeContainer
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = badgeContent,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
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

private fun computeHeatmapMonthTicks(
    startMonday: LocalDate,
    weekCount: Int = 12,
    minGapColumns: Int = 2
): Map<Int, String> {
    val formatter = DateTimeFormatter.ofPattern("MMM", Locale.getDefault())
    val ticks = mutableMapOf<Int, String>()
    var lastTickWeek = -minGapColumns

    for (week in 0 until weekCount) {
        val weekStart = startMonday.plusWeeks(week.toLong())
        val weekEnd = weekStart.plusDays(6)
        val firstOfNextMonth = weekStart.withDayOfMonth(1).plusMonths(1)
        val monthStartsInWeek = !firstOfNextMonth.isBefore(weekStart) && !firstOfNextMonth.isAfter(weekEnd)

        val candidateLabel: String? = when {
            week == 0 -> weekStart.format(formatter)
            monthStartsInWeek -> firstOfNextMonth.format(formatter)
            weekStart.dayOfMonth == 1 -> weekStart.format(formatter)
            else -> null
        }

        if (candidateLabel != null && (week - lastTickWeek) >= minGapColumns) {
            ticks[week] = candidateLabel
            lastTickWeek = week
        }
    }
    return ticks
}

private fun formatHeatmapDateSpan(startDate: LocalDate, endDate: LocalDate): String {
    val sameYear = startDate.year == endDate.year
    val startFmt = DateTimeFormatter.ofPattern(if (sameYear) "MMM d" else "MMM d, yyyy", Locale.getDefault())
    val endFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    return "${startDate.format(startFmt)} – ${endDate.format(endFmt)}"
}

internal fun resolveHeatmapAnchorDate(
    logs: List<AttendanceLogEntity>,
    today: LocalDate = LocalDate.now(),
    isSemesterCompleted: Boolean = false,
    semesterEndEpochDay: Long? = null
): LocalDate {
    val latestLogDate = logs.maxOfOrNull { it.dateEpochDay }?.let { LocalDate.ofEpochDay(it) }
    val semesterEndDate = semesterEndEpochDay?.let { LocalDate.ofEpochDay(it) }
    val hasLogsNearToday = latestLogDate != null && !latestLogDate.isBefore(today.minusWeeks(11))

    return when {
        isSemesterCompleted -> latestLogDate ?: semesterEndDate ?: today
        latestLogDate != null && !hasLogsNearToday -> latestLogDate
        semesterEndDate != null && semesterEndDate.isBefore(today) -> semesterEndDate
        else -> today
    }
}

@Composable
private fun AttendanceHeatmapCard(
    logs: List<AttendanceLogEntity>,
    selectedEpochDay: Long?,
    onSelectEpochDay: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isSemesterCompleted: Boolean = false,
    semesterEndEpochDay: Long? = null
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()
    val today = remember { LocalDate.now() }

    val logsByEpoch = remember(logs) { logs.groupBy { it.dateEpochDay } }
    val dayStatusByEpoch = remember(logsByEpoch) {
        logsByEpoch.mapValues { (_, dayLogs) ->
            val statuses = dayLogs.map { AttendanceStatus.normalize(it.status) }
            when {
                AttendanceStatus.ABSENT in statuses -> HeatmapDayStatus.ABSENT
                AttendanceStatus.PRESENT in statuses -> HeatmapDayStatus.PRESENT
                AttendanceStatus.CANCELLED in statuses -> HeatmapDayStatus.CANCELLED
                else -> HeatmapDayStatus.NONE
            }
        }
    }
    val anchorDate = remember(logs, today, isSemesterCompleted, semesterEndEpochDay) {
        resolveHeatmapAnchorDate(
            logs = logs,
            today = today,
            isSemesterCompleted = isSemesterCompleted,
            semesterEndEpochDay = semesterEndEpochDay
        )
    }
    val startMonday = remember(anchorDate) {
        anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(11)
    }
    val gridEndDate = remember(startMonday) {
        startMonday.plusWeeks(11).plusDays(6)
    }
    val dateSpanLabel = remember(startMonday, gridEndDate) {
        formatHeatmapDateSpan(startMonday, gridEndDate)
    }
    val monthTicks = remember(startMonday) {
        computeHeatmapMonthTicks(startMonday = startMonday, weekCount = 12, minGapColumns = 2)
    }
    val readoutDateFormatter = remember {
        DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault())
    }
    val dayLabels = remember { listOf("M", "T", "W", "T", "F", "S", "S") }
    val cellShape = remember { RoundedCornerShape(5.dp) }

    val selectedStatusInfo = remember(selectedEpochDay, dayStatusByEpoch, today, readoutDateFormatter) {
        if (selectedEpochDay == null) {
            null
        } else {
            val selectedDate = LocalDate.ofEpochDay(selectedEpochDay)
            val isFuture = selectedDate.isAfter(today)
            val status = if (isFuture) {
                HeatmapDayStatus.NONE
            } else {
                dayStatusByEpoch[selectedEpochDay] ?: HeatmapDayStatus.NONE
            }
            val label = when (status) {
                HeatmapDayStatus.PRESENT -> "Present"
                HeatmapDayStatus.ABSENT -> "Absent"
                HeatmapDayStatus.CANCELLED -> "Can"
                HeatmapDayStatus.NONE -> if (isFuture) "Upcoming" else "None"
            }
            val text = "${selectedDate.format(readoutDateFormatter)} · $label"
            Triple(text, status, isFuture)
        }
    }

    Surface(
        shape = UniformCardShape,
        color = ext.cardSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Attendance Heatmap",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface
                    )
                    Text(
                        text = "$dateSpanLabel · Tap any square for details",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact live selection readout directly above the grid
            val readoutDotColor = when (selectedStatusInfo?.second) {
                HeatmapDayStatus.PRESENT -> ext.safe
                HeatmapDayStatus.ABSENT -> ext.danger
                HeatmapDayStatus.CANCELLED -> ext.cancelledSelected
                HeatmapDayStatus.NONE -> cs.outlineVariant
                null -> cs.outlineVariant.copy(alpha = 0.6f)
            }
            val readoutTextColor = when (selectedStatusInfo?.second) {
                HeatmapDayStatus.PRESENT -> ext.safe
                HeatmapDayStatus.ABSENT -> ext.danger
                HeatmapDayStatus.CANCELLED -> ext.cancelledSelected
                HeatmapDayStatus.NONE -> cs.onSurface
                null -> cs.onSurfaceVariant
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("heatmap_live_readout")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(readoutDotColor)
                    )
                    Text(
                        text = selectedStatusInfo?.first ?: "Select a square to see date and status",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selectedStatusInfo != null) FontWeight.Bold else FontWeight.Medium,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = readoutTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sparse top axis month ticks aligned above month-start columns
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(12.dp))
                for (week in 0 until 12) {
                    val tickLabel = monthTicks[week]
                    Box(modifier = Modifier.weight(1f)) {
                        if (tickLabel != null) {
                            Text(
                                text = tickLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.sp
                                ),
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(unbounded = true, align = Alignment.Start)
                            )
                        }
                    }
                }
            }

            val hasSelection = selectedEpochDay != null
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                for (row in 0 until 7) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dayLabels[row],
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            ),
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.width(12.dp)
                        )
                        for (week in 0 until 12) {
                            val cellDate = startMonday.plusWeeks(week.toLong()).plusDays(row.toLong())
                            val cellEpoch = cellDate.toEpochDay()
                            val isFuture = cellDate.isAfter(today)
                            val isSelected = selectedEpochDay == cellEpoch
                            val status = if (isFuture) {
                                HeatmapDayStatus.NONE
                            } else {
                                dayStatusByEpoch[cellEpoch] ?: HeatmapDayStatus.NONE
                            }
                            val baseColor: Color = when (status) {
                                HeatmapDayStatus.PRESENT -> ext.safe
                                HeatmapDayStatus.ABSENT -> ext.danger
                                HeatmapDayStatus.CANCELLED -> ext.cancelledSelected
                                HeatmapDayStatus.NONE -> cs.surfaceContainerHighest.copy(
                                    alpha = if (isFuture) 0.35f else 0.75f
                                )
                            }
                            val targetAlpha = when {
                                isSelected -> 1f
                                hasSelection -> 0.55f
                                else -> 1f
                            }
                            val animatedAlpha by animateFloatAsState(
                                targetValue = targetAlpha,
                                animationSpec = tween(durationMillis = 160),
                                label = "heatmap_cell_alpha"
                            )
                            val animatedScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.14f else 1f,
                                animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
                                label = "heatmap_cell_scale"
                            )
                            val animatedBorderColor by animateColorAsState(
                                targetValue = if (isSelected) cs.onSurface else Color.Transparent,
                                animationSpec = tween(durationMillis = 180),
                                label = "heatmap_cell_border"
                            )
                            val interactionSource = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .graphicsLayer {
                                        scaleX = animatedScale
                                        scaleY = animatedScale
                                        alpha = animatedAlpha
                                    }
                                    .clip(cellShape)
                                    .background(baseColor)
                                    .border(
                                        width = if (isSelected) 2.dp else 0.dp,
                                        color = animatedBorderColor,
                                        shape = cellShape
                                    )
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        role = Role.Button
                                    ) {
                                        haptics.tick()
                                        onSelectEpochDay(cellEpoch)
                                    }
                                    .testTag("heatmap_cell_$cellEpoch")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = ext.safe, label = "Present")
                LegendDot(color = ext.danger, label = "Absent")
                LegendDot(color = ext.cancelledSelected, label = "Can")
                LegendDot(color = cs.surfaceContainerHighest, label = "None")
            }
        }
    }
}
