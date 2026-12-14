package com.unideck.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.resolvedAttendanceTarget
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.formatDateRange
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.AttendanceStats
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.domain.SemesterWrappedCalculator
import com.unideck.app.domain.SubjectNameFormatter
import com.unideck.app.ui.components.ArchivedSemesterBanner
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.TABULAR_NUMS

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
    onBack: () -> Unit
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

    val logsByCourse = remember(semesterCourseIds, allLogs) {
        if (semesterCourseIds.isEmpty()) {
            emptyMap()
        } else {
            allLogs
                .filter { it.courseId in semesterCourseIds }
                .groupBy { it.courseId }
        }
    }

    val overallStats = remember(semesterCourses, allLogs, semesterCourseIds, minAttendanceThreshold) {
        val scopedLogs = if (semesterCourseIds.isEmpty()) emptyList() else allLogs.filter { it.courseId in semesterCourseIds }
        AcademicCalculator.computeSemesterAttendanceStats(
            courses = semesterCourses,
            allLogs = scopedLogs,
            thresholdPercent = minAttendanceThreshold
        )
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
                bestStreak = SemesterWrappedCalculator.computeBestStreak(logs),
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

    Scaffold(
        containerColor = cs.background,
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
                if (isReadOnly) {
                    ArchivedSemesterBanner(
                        onUnlock = onUnlockArchived,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
