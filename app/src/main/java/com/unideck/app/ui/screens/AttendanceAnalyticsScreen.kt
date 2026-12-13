package com.unideck.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.displayShortName
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.ui.components.ExpressiveBentoMetricTile
import com.unideck.app.ui.components.excludeFromDragBack
import com.unideck.app.ui.components.HeroTintCard
import com.unideck.app.ui.components.InteractiveAttendanceTrendChart
import com.unideck.app.ui.components.UniformCardShape
import com.unideck.app.ui.components.WeekdayBreakdownChart
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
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
                            text = if (course != null) "${course.displayShortName()} Analytics" else "Attendance Analytics",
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
                    "$sign${"%.1f".format(it)}% vs overall"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExpressiveBentoMetricTile(
                        label = "This Month",
                        value = monthlyPct?.let { "%.1f%%".format(it) } ?: "--",
                        subtitle = deltaSubtitle,
                        emphasized = true,
                        accentColor = if (delta != null) {
                            if (delta >= 0) ext.safe else ext.danger
                        } else null,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveBentoMetricTile(
                        label = "Overall",
                        value = if (stats.totalCounted == 0) "--" else "%.1f%%".format(stats.percentage),
                        subtitle = "${stats.present}/${stats.totalCounted} attended",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Smart Bunk / Recovery Calculator + Streak & Buffer
            item(key = "bunk_recovery_calculator") {
                HeroTintCard {
                    Text(
                        text = "Smart Bunk & Recovery Simulator",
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
                            text = if (stats.totalCounted == 0 && deltaInt == 0) "--" else "%.2f%%".format(projectedPct),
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

            // 5. GitHub-style Attendance Heatmap Calendar (last 12 weeks)
            item(key = "attendance_heatmap_calendar") {
                val rules = preferences.attendanceStatusRules
                val today = remember { java.time.LocalDate.now() }
                val logsByDay = remember(courseLogs) { courseLogs.groupBy { it.dateEpochDay } }
                val startMonday = remember(today) {
                    val thisMonday = today.minusDays((today.dayOfWeek.value - 1).toLong())
                    thisMonday.minusWeeks(11)
                }
                val presentColor = ext.safe
                val absentColor = ext.danger
                val excludedColor = MaterialTheme.colorScheme.tertiary
                val emptyColor = MaterialTheme.colorScheme.surfaceContainerHighest

                Surface(
                    shape = UniformCardShape,
                    color = ext.cardSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column {
                            Text(
                                text = "Attendance Heatmap",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Last 12 weeks • Mon to Sun",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(12) { weekOffset ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    for (dow in 0..6) {
                                        val date = startMonday.plusWeeks(weekOffset.toLong()).plusDays(dow.toLong())
                                        val dayLogs = logsByDay[date.toEpochDay()].orEmpty()
                                        val cellColor = when {
                                            dayLogs.isEmpty() -> emptyColor
                                            dayLogs.any { com.unideck.app.data.local.AttendanceStatus.isAbsent(it.status, rules) } -> absentColor
                                            dayLogs.any { com.unideck.app.data.local.AttendanceStatus.isAttended(it.status, rules) } -> presentColor
                                            else -> excludedColor
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(cellColor)
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            listOf(
                                presentColor to "Present",
                                absentColor to "Absent",
                                excludedColor to "Leave/Cxl",
                                emptyColor to "None"
                            ).forEach { (col, lbl) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(col)
                                    )
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
