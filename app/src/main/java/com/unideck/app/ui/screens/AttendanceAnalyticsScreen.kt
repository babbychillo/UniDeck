package com.unideck.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.CourseEntity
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
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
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
    val stats = remember(course, filteredLogs, preferences.minAttendanceThreshold) {
        AcademicCalculator.computeAttendanceStats(
            logs = filteredLogs,
            thresholdPercent = preferences.minAttendanceThreshold,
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

    Scaffold(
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
                            color = if (projectedPct >= preferences.minAttendanceThreshold) ext.safe else ext.danger
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (projectedPct >= preferences.minAttendanceThreshold) ext.presentFill else ext.absentFill
                        ) {
                            Text(
                                text = if (projectedPct >= preferences.minAttendanceThreshold) "Above ${preferences.minAttendanceThreshold}%" else "Below ${preferences.minAttendanceThreshold}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (projectedPct >= preferences.minAttendanceThreshold) ext.safe else ext.danger,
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
                                        text = if (stats.percentage >= preferences.minAttendanceThreshold) "SAFE BUFFER" else "TO RECOVER",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.6.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (stats.percentage >= preferences.minAttendanceThreshold) "${stats.safeBunks}" else "-${stats.classesNeeded}",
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
                AttendanceHeatmapCard(logs = filteredLogs)
            }
        }
    }
}

private enum class HeatmapDayStatus {
    NONE, PRESENT, ABSENT, CANCELLED
}

@Composable
private fun AttendanceHeatmapCard(
    logs: List<AttendanceLogEntity>,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val today = remember { LocalDate.now() }
    val dayStatusByEpoch = remember(logs) {
        val grouped = logs.groupBy { it.dateEpochDay }
        grouped.mapValues { (_, dayLogs) ->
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

    Surface(
        shape = UniformCardShape,
        color = ext.cardSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Attendance Heatmap",
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface
            )
            Text(
                text = "Last 12 weeks • Mon to Sun",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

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
                            val isFuture = cellDate.isAfter(today)
                            val status = if (isFuture) {
                                HeatmapDayStatus.NONE
                            } else {
                                dayStatusByEpoch[cellDate.toEpochDay()] ?: HeatmapDayStatus.NONE
                            }
                            val cellColor: Color = when (status) {
                                HeatmapDayStatus.PRESENT -> ext.safe
                                HeatmapDayStatus.ABSENT -> ext.danger
                                HeatmapDayStatus.CANCELLED -> ext.cancelledSelected
                                HeatmapDayStatus.NONE -> cs.surfaceContainerHighest.copy(
                                    alpha = if (isFuture) 0.35f else 0.75f
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .background(cellColor)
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
