package com.unideck.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.GradeLetter
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.domain.SemesterStateResolver
import com.unideck.app.ui.UniDeckViewModel
import com.unideck.app.ui.components.CircularAttendanceRing
import com.unideck.app.ui.components.excludeFromDragBack
import com.unideck.app.ui.components.Cookie9SidedShape
import com.unideck.app.ui.components.ExpressiveBentoMetricTile
import com.unideck.app.ui.components.ExpressiveGroupedCard
import com.unideck.app.ui.components.ExpressiveSegmentedPillGroup
import com.unideck.app.ui.components.GradeDistributionBar
import com.unideck.app.ui.components.HeroTintCard
import com.unideck.app.ui.components.ScallopedGradeBadge
import com.unideck.app.ui.components.SgpaCgpaTrendChart
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue

@Composable
fun GradesScreen(
    semesters: List<SemesterEntity>,
    activeSemester: SemesterEntity?,
    activeCourses: List<CourseEntity>,
    allCourses: List<CourseEntity>,
    preferences: UserPreferences,
    whatIfGrades: Map<Long, GradeLetter>,
    onSetWhatIfGrade: (Long, GradeLetter?) -> Unit,
    onResetWhatIf: () -> Unit,
    onSwitchSemester: (Long) -> Unit,
    onOpenAddCourse: () -> Unit,
    onSetTargetCgpa: (Float?) -> Unit = {},
    allLogs: List<AttendanceLogEntity> = emptyList(),
    isReadOnly: Boolean = false,
    currentSemesterId: Long? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalUniDeckColors.current
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val haptics = rememberUniDeckHaptics()
    val activeSemId = activeSemester?.id ?: -1L
    val realCurrentSemId = remember(semesters, currentSemesterId) {
        currentSemesterId ?: SemesterStateResolver.resolveCurrentSemester(semesters)?.id
    }

    val trajectory = remember(
        semesters,
        allCourses,
        preferences.gradeCutoffs,
        activeSemId,
        whatIfGrades,
        preferences.courseGradingConfigs,
        preferences.theoryComponents,
        preferences.labComponents
    ) {
        AcademicCalculator.computeSemesterTrajectory(
            semesters = semesters,
            allCourses = allCourses,
            cutoffs = preferences.gradeCutoffs,
            activeSemesterId = activeSemId,
            whatIfOverrides = whatIfGrades,
            courseConfigs = preferences.courseGradingConfigs,
            theoryComponents = preferences.theoryComponents,
            labComponents = preferences.labComponents
        )
    }

    val coursesBySemester = remember(allCourses) {
        allCourses.groupBy { it.semesterId }
    }

    val semesterAttendanceMap = remember(semesters, coursesBySemester, allLogs, preferences.minAttendanceThreshold) {
        semesters.associate { sem ->
            val semCourses = coursesBySemester[sem.id].orEmpty()
            sem.id to AcademicCalculator.computeSemesterAttendanceStats(
                courses = semCourses,
                allLogs = allLogs,
                thresholdPercent = preferences.minAttendanceThreshold
            )
        }
    }

    val currentSgpa = remember(
        activeCourses,
        preferences.gradeCutoffs,
        whatIfGrades,
        preferences.courseGradingConfigs,
        preferences.theoryComponents,
        preferences.labComponents
    ) {
        AcademicCalculator.computeSgpa(
            courses = activeCourses,
            cutoffs = preferences.gradeCutoffs,
            whatIfOverrides = whatIfGrades,
            courseConfigs = preferences.courseGradingConfigs,
            theoryComponents = preferences.theoryComponents,
            labComponents = preferences.labComponents
        )
    }
    val baseSgpa = remember(
        activeCourses,
        preferences.gradeCutoffs,
        preferences.courseGradingConfigs,
        preferences.theoryComponents,
        preferences.labComponents
    ) {
        AcademicCalculator.computeSgpa(
            courses = activeCourses,
            cutoffs = preferences.gradeCutoffs,
            courseConfigs = preferences.courseGradingConfigs,
            theoryComponents = preferences.theoryComponents,
            labComponents = preferences.labComponents
        )
    }
    val cumulativeCgpa = remember(trajectory) {
        trajectory.lastOrNull()?.cumulativeCgpa ?: 0.0
    }
    val equivalentPct = cumulativeCgpa * 10.0

    val gradeCounts = remember(
        activeCourses,
        preferences.gradeCutoffs,
        whatIfGrades,
        preferences.courseGradingConfigs,
        preferences.theoryComponents,
        preferences.labComponents
    ) {
        activeCourses.groupingBy { course ->
            whatIfGrades[course.id]
                ?: AcademicCalculator.summarizeCourseScore(
                    course = course,
                    cutoffs = preferences.gradeCutoffs,
                    gradingConfig = preferences.courseGradingConfigs[course.id],
                    theoryComponents = preferences.theoryComponents,
                    labComponents = preferences.labComponents
                ).resolvedGrade
        }.eachCount()
    }

    val highCreditCourses = remember(activeCourses) {
        activeCourses.filter { it.credits >= 4.0 }.sortedByDescending { it.credits }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (onBack != null) {
            item(key = "grades_nav_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("grades_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Grades & SGPA Calculator",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // 0. Top Semester Tab Strip (Sem 1, Sem 2...) + Share Summary Button
        item(key = "grades_semester_tab_strip") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (semesters.size in 2..4) {
                    val selectedSemIdx = semesters.indexOfFirst { it.id == activeSemId }.coerceAtLeast(0)
                    ExpressiveSegmentedPillGroup(
                        items = semesters.map { it.name },
                        selectedIndex = selectedSemIdx,
                        onSelect = { idx -> onSwitchSemester(semesters[idx].id) },
                        testTags = semesters.map { "grades_sem_tab_${it.id}" },
                        showCheckmarkOnSelected = false,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyRow(
                        modifier = Modifier
                            .weight(1f)
                            .excludeFromDragBack("grades_semester_tabs"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(semesters, key = { it.id }) { sem ->
                            val selected = sem.id == activeSemId
                            Surface(
                                shape = CircleShape,
                                color = if (selected) cs.primary else cs.surfaceContainerHigh,
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        haptics.tick()
                                        onSwitchSemester(sem.id)
                                    }
                                    .testTag("grades_sem_tab_${sem.id}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Text(
                                        text = sem.name,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
                                        ),
                                        color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                FilledTonalIconButton(
                    onClick = {
                        haptics.confirm()
                        val semName = activeSemester?.name ?: "Semester"
                        val activeAtt = semesterAttendanceMap[activeSemId]
                        val attLine = if (activeAtt != null && activeAtt.totalCounted > 0) {
                            "${PercentageFormatter.formatOverall(activeAtt.present, activeAtt.totalCounted)} (${activeAtt.present}/${activeAtt.totalCounted})"
                        } else {
                            "--"
                        }
                        val summaryText = buildString {
                            appendLine("UniDeck • $semName Academic Summary")
                            appendLine("SGPA: ${if (activeCourses.isEmpty()) "--" else "%.2f".format(currentSgpa)} | CGPA: ${if (allCourses.isEmpty()) "--" else "%.2f".format(cumulativeCgpa)}")
                            appendLine("Attendance: $attLine")
                            if (activeCourses.isNotEmpty()) {
                                appendLine()
                                activeCourses.forEach { c ->
                                    val g = whatIfGrades[c.id]
                                        ?: AcademicCalculator.summarizeCourseScore(
                                            course = c,
                                            cutoffs = preferences.gradeCutoffs,
                                            gradingConfig = preferences.courseGradingConfigs[c.id],
                                            theoryComponents = preferences.theoryComponents,
                                            labComponents = preferences.labComponents
                                        ).resolvedGrade
                                    appendLine("• ${c.code} (${AcademicCalculator.formatCredits(c.credits)} cr): ${g.label}")
                                }
                            }
                        }.trim()
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "UniDeck $semName Summary")
                            putExtra(Intent.EXTRA_TEXT, summaryText)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(sendIntent, "Share Summary"))
                        }
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("grades_share_summary_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share Academic Summary",
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // 1. Expressive Bento Hero Stats (SGPA / CGPA / Equivalent %)
        item(key = "grades_hero") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (whatIfGrades.isNotEmpty()) {
                    val delta = currentSgpa - baseSgpa
                    val sign = if (delta >= 0) "+" else ""
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.primaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "WHAT-IF PREVIEW ACTIVE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = cs.primary
                            )
                            Text(
                                text = "$sign${"%.2f".format(delta)} SGPA",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = if (delta >= 0) ext.safe else ext.danger
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExpressiveBentoMetricTile(
                        label = "${activeSemester?.name ?: "Sem"} SGPA",
                        value = if (activeCourses.isEmpty()) "--" else "%.2f".format(currentSgpa),
                        unitOrBadge = "/ 10",
                        subtitle = "${activeCourses.size} ${if (activeCourses.size == 1) "course" else "courses"}",
                        emphasized = true,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveBentoMetricTile(
                        label = "Cumulative CGPA",
                        value = if (allCourses.isEmpty()) "--" else "%.2f".format(cumulativeCgpa),
                        unitOrBadge = "/ 10",
                        subtitle = if (allCourses.isEmpty()) null else "Equiv ${PercentageFormatter.formatInt(equivalentPct)}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 1b. Cumulative CGPA Target Planner
        if (allCourses.isNotEmpty()) {
            item(key = "cgpa_target_planner") {
                val (earnedGradePoints, completedCredits) = remember(
                    semesters,
                    allCourses,
                    preferences.gradeCutoffs,
                    activeSemId,
                    whatIfGrades,
                    preferences.courseGradingConfigs,
                    preferences.theoryComponents,
                    preferences.labComponents
                ) {
                    AcademicCalculator.computeEarnedPointsAndCredits(
                        semesters = semesters,
                        allCourses = allCourses,
                        cutoffs = preferences.gradeCutoffs,
                        activeSemesterId = activeSemId,
                        whatIfOverrides = whatIfGrades,
                        courseConfigs = preferences.courseGradingConfigs,
                        theoryComponents = preferences.theoryComponents,
                        labComponents = preferences.labComponents
                    )
                }
                var nextCredits by remember { mutableFloatStateOf(20f) }
                val maxReachableExact = remember(earnedGradePoints, completedCredits, nextCredits) {
                    AcademicCalculator.computeMaxReachableCgpa(
                        earnedGradePoints = earnedGradePoints,
                        completedCredits = completedCredits,
                        nextCredits = nextCredits.toDouble()
                    )
                }
                val maxReachableSlider = remember(maxReachableExact) {
                    AcademicCalculator.floorCgpaToTwoDecimals(maxReachableExact).toFloat()
                }
                val sliderMin = minOf(5.0f, maxReachableSlider)
                val savedTarget = preferences.targetCgpa
                var targetCgpa by remember(cumulativeCgpa, savedTarget) {
                    val initial = savedTarget
                        ?: (cumulativeCgpa + 0.3).toFloat()
                    mutableFloatStateOf(initial.coerceIn(sliderMin, maxReachableSlider))
                }
                val clampedTargetCgpa = targetCgpa.coerceIn(sliderMin, maxReachableSlider)
                val requiredSgpa = remember(earnedGradePoints, completedCredits, clampedTargetCgpa, nextCredits) {
                    AcademicCalculator.computeClampedRequiredNextSgpa(
                        earnedGradePoints = earnedGradePoints,
                        completedCredits = completedCredits,
                        targetCgpa = clampedTargetCgpa.toDouble(),
                        nextCredits = nextCredits.toDouble()
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ext.cardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cgpa_target_planner_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "CGPA Target Planner",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = cs.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val reqText = requiredSgpa?.let { "Need ${"%.2f".format(it)} SGPA" } ?: "--"
                                val badgeContainer = if (requiredSgpa != null) ext.safe.copy(alpha = 0.16f) else cs.surfaceContainerHighest
                                val badgeContent = if (requiredSgpa != null) ext.safe else cs.onSurfaceVariant
                                Surface(
                                    shape = CircleShape,
                                    color = badgeContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (requiredSgpa != null) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = badgeContent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = reqText,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = TABULAR_NUMS
                                            ),
                                            color = badgeContent,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Slide to set your goal CGPA and next semester's credits to see the SGPA you need.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.TrackChanges,
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (savedTarget != null) "Custom Target CGPA" else "Target CGPA",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Max reachable: ${"%.2f".format(maxReachableExact)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.wrapContentWidth()
                                ) {
                                    if (savedTarget != null) {
                                        TextButton(
                                            onClick = {
                                                haptics.tick()
                                                onSetTargetCgpa(null)
                                            },
                                            modifier = Modifier
                                                .wrapContentWidth()
                                                .testTag("clear_target_cgpa_button")
                                        ) {
                                            Text(
                                                text = "Clear",
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Clip
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${"%.2f".format(clampedTargetCgpa)} / 10",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = cs.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Slider(
                                value = clampedTargetCgpa,
                                onValueChange = { raw ->
                                    targetCgpa = raw.coerceIn(sliderMin, maxReachableSlider)
                                },
                                onValueChangeFinished = {
                                    onSetTargetCgpa(clampedTargetCgpa)
                                },
                                valueRange = sliderMin..maxReachableSlider.coerceAtLeast(sliderMin),
                                modifier = Modifier.excludeFromDragBack("grades_target_cgpa_slider")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.School,
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Next Sem Credits",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${nextCredits.toInt()} cr",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = cs.primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Slider(
                                value = nextCredits,
                                onValueChange = { raw ->
                                    val updated = Math.round(raw).toFloat().coerceIn(8f, 32f)
                                    nextCredits = updated
                                    val newMax = AcademicCalculator.floorCgpaToTwoDecimals(
                                        AcademicCalculator.computeMaxReachableCgpa(
                                            earnedGradePoints = earnedGradePoints,
                                            completedCredits = completedCredits,
                                            nextCredits = updated.toDouble()
                                        )
                                    ).toFloat()
                                    if (targetCgpa > newMax) {
                                        targetCgpa = newMax
                                        if (savedTarget != null) {
                                            onSetTargetCgpa(newMax)
                                        }
                                    }
                                },
                                valueRange = 8f..32f,
                                modifier = Modifier.excludeFromDragBack("grades_next_credits_slider")
                            )
                        }
                    }
                }
            }
        }

        // 2. Grade Distribution Bar + High-Credit Impact Indicator
        if (activeCourses.isNotEmpty()) {
            item(key = "grade_dist_card") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ext.cardSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Grade Distribution",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        GradeDistributionBar(
                            gradeCounts = gradeCounts,
                            hasCourses = activeCourses.isNotEmpty()
                        )

                        if (highCreditCourses.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "High-Credit Impact (${highCreditCourses.size})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = highCreditCourses.joinToString(", ") {
                                                "${it.code} (${AcademicCalculator.formatCredits(it.credits)} cr)"
                                            } + " ${if (highCreditCourses.size == 1) "carries" else "carry"} the highest weight on this semester's SGPA.",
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

        // 3. Compact Semester History Card with Circular Attendance Progress Ring
        if (trajectory.isNotEmpty()) {
            item(key = "semester_history_card") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ext.cardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("semester_history_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Semester History",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "ATT % • SGPA / CGPA",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        trajectory.forEach { point ->
                            val isViewed = point.semester.id == activeSemId
                            val isArchived = UniDeckViewModel.isSemesterArchived(
                                point.semester,
                                preferences.completedSemesterIds
                            )
                            val isRealActive = point.semester.id == realCurrentSemId && !isArchived
                            val semAtt = semesterAttendanceMap[point.semester.id]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptics.tick()
                                        onSwitchSemester(point.semester.id)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                                    .testTag("semester_history_row_${point.semester.id}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = point.semester.name,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = if (isRealActive || isViewed) FontWeight.ExtraBold else FontWeight.Bold
                                            ),
                                            color = if (isRealActive || isViewed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isRealActive) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = "Active",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        } else if (isArchived) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHighest
                                            ) {
                                                Text(
                                                    text = "Archived",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    val attSummaryText = if (semAtt != null && semAtt.totalCounted > 0) {
                                        "${AcademicCalculator.formatCredits(point.credits)} cr • ${semAtt.present}/${semAtt.totalCounted} classes"
                                    } else {
                                        "${AcademicCalculator.formatCredits(point.credits)} cr"
                                    }
                                    Text(
                                        text = attSummaryText,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Compact Circular Attendance Progress Bar for quick visual reference
                                    CircularAttendanceRing(
                                        percentage = semAtt?.percentage ?: 0.0,
                                        health = semAtt?.health ?: com.unideck.app.domain.AttendanceHealth.NONE,
                                        hasData = (semAtt?.totalCounted ?: 0) > 0,
                                        size = 42.dp,
                                        strokeWidth = 4.2.dp,
                                        modifier = Modifier.testTag("semester_history_attendance_ring_${point.semester.id}"),
                                        present = semAtt?.present,
                                        total = semAtt?.totalCounted
                                    )

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (point.courseCount == 0) "--" else "%.2f".format(point.sgpa),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFeatureSettings = TABULAR_NUMS
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "CGPA ${"%.2f".format(point.cumulativeCgpa)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMS),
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

        // 4. What-If Simulator
        item(key = "what_if_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "What-If Simulator",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tap organic grade badges to simulate SGPA/CGPA live",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (whatIfGrades.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            haptics.confirm()
                            onResetWhatIf()
                        },
                        modifier = Modifier
                            .wrapContentWidth()
                            .testTag("reset_what_if_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Reset",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }

        if (activeCourses.isEmpty()) {
            item(key = "grades_empty") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ext.cardSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Add courses to calculate SGPA & CGPA",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "UniDeck uses your customizable 10-point scale from Settings and computes credit-weighted SGPA automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onOpenAddCourse,
                            enabled = !isReadOnly
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Course")
                        }
                    }
                }
            }
        } else {
            item(key = "what_if_list") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    activeCourses.forEachIndexed { idx, course ->
                        val actualGrade = AcademicCalculator.summarizeCourseScore(
                            course = course,
                            cutoffs = preferences.gradeCutoffs,
                            gradingConfig = preferences.courseGradingConfigs[course.id],
                            theoryComponents = preferences.theoryComponents,
                            labComponents = preferences.labComponents
                        ).resolvedGrade
                        val activeGrade = whatIfGrades[course.id] ?: actualGrade
                        val isSimulated = whatIfGrades.containsKey(course.id)

                        ExpressiveGroupedCard(index = idx, count = activeCourses.size) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = course.code,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        val formattedCr = AcademicCalculator.formatCredits(course.credits)
                                        val crText = when {
                                            course.credits == 0.0 -> "0 credits • Audit"
                                            course.credits == 1.0 -> "1 credit"
                                            else -> "$formattedCr credits"
                                        }
                                        Text(
                                            text = crText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                            color = if (course.credits >= 4.0) ext.margin else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = course.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isSimulated) {
                                        Text(
                                            text = "Sim",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = cs.primary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    ScallopedGradeBadge(
                                        gradeLabel = activeGrade.label,
                                        size = 38.dp,
                                        useTertiary = isSimulated
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                GradeLetter.selectablePills.forEach { pill ->
                                    val selected = activeGrade == pill
                                    val pillRadius by animateDpAsState(
                                        targetValue = if (selected) 20.dp else 12.dp,
                                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                                        label = "whatIfPillRadius"
                                    )
                                    val pillShape = RoundedCornerShape(pillRadius)
                                    Surface(
                                        shape = pillShape,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 46.dp)
                                            .clip(pillShape)
                                            .clickable {
                                                haptics.tick()
                                                if (pill == actualGrade && !isSimulated) {
                                                    onSetWhatIfGrade(course.id, null)
                                                } else if (whatIfGrades[course.id] == pill) {
                                                    onSetWhatIfGrade(course.id, null)
                                                } else {
                                                    onSetWhatIfGrade(course.id, pill)
                                                }
                                            }
                                            .testTag("whatif_${course.id}_${pill.name}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 2.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = pill.label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                                    fontFeatureSettings = TABULAR_NUMS
                                                ),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                textAlign = TextAlign.Center,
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
    }
}
