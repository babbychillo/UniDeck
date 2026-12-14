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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
    onBack: () -> Unit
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

    var selectedHeatmapEpochDay by remember { mutableStateOf<Long?>(null) }
    var lastDisplayedHeatmapEpochDay by remember { mutableStateOf<Long?>(null) }
    if (selectedHeatmapEpochDay != null) {
        lastDisplayedHeatmapEpochDay = selectedHeatmapEpochDay
    }
    val isHeatmapOverlayVisible = selectedHeatmapEpochDay != null
    val supportsOsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val backdropBlurRadius by animateDpAsState(
        targetValue = if (isHeatmapOverlayVisible && supportsOsBlur) 12.dp else 0.dp,
        animationSpec = tween(durationMillis = 220),
        label = "heatmap_backdrop_blur"
    )
    val backdropScrimAlpha by animateFloatAsState(
        targetValue = if (isHeatmapOverlayVisible) {
            if (supportsOsBlur) 0.42f else 0.6f
        } else {
            0f
        },
        animationSpec = tween(durationMillis = 220),
        label = "heatmap_backdrop_scrim"
    )

    BackHandler(enabled = isHeatmapOverlayVisible) {
        selectedHeatmapEpochDay = null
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
                            text = "Spot which weekdays get missed most often",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        WeekdayBreakdownChart(
                            stats = weekdayStats,
                            thresholdPercent = preferences.minAttendanceThreshold
                        )
                    }
                }
            }

            // 5. GitHub-inspired 12-week Attendance Heatmap
            item(key = "attendance_heatmap") {
                AttendanceHeatmapCard(
                    logs = filteredLogs,
                    selectedEpochDay = selectedHeatmapEpochDay,
                    onSelectEpochDay = { epoch ->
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
                    ) { selectedHeatmapEpochDay = null }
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
            "Future date — no attendance recorded yet."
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
private fun AttendanceHeatmapCard(
    logs: List<AttendanceLogEntity>,
    selectedEpochDay: Long?,
    onSelectEpochDay: (Long) -> Unit,
    modifier: Modifier = Modifier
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
    val startMonday = remember(today) {
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(11)
    }
    val dayLabels = remember { listOf("M", "T", "W", "T", "F", "S", "S") }
    val cellShape = remember { RoundedCornerShape(5.dp) }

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
                        text = "Last 12 weeks • Tap any day for details",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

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
