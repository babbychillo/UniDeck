package com.unideck.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.prefs.GradeCutoffs
import com.unideck.app.data.prefs.CourseGradingConfig
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.CourseScoreSummary
import com.unideck.app.domain.GradeLetter
import com.unideck.app.ui.components.ExpressiveGroupedCard
import com.unideck.app.ui.components.ExpressiveSegmentedPillGroup
import com.unideck.app.ui.components.ExpressiveSwitch
import com.unideck.app.ui.components.HeroTintCard
import com.unideck.app.ui.components.LegendDot
import com.unideck.app.ui.components.ScallopedGradeBadge
import com.unideck.app.ui.components.SubjectComparisonBarChart
import com.unideck.app.ui.components.rememberUniDeckHaptics
import androidx.compose.animation.core.spring
import androidx.compose.material.icons.filled.Calculate
import com.unideck.app.ui.ScoresUiProjection
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS

private enum class ScoreFilter(val label: String) {
    ALL("All"),
    THEORY("Theory (50/50)"),
    LAB("Lab (60/40)")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoresScreen(
    courses: List<CourseEntity>,
    preferences: UserPreferences,
    projection: ScoresUiProjection,
    onUpdateCourse: (CourseEntity) -> Unit,
    onOpenAddCourse: () -> Unit,
    onOpenGrades: () -> Unit = {},
    onSetCourseGradingConfig: (Long, CourseGradingConfig?) -> Unit = { _, _ -> },
    isReadOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(ScoreFilter.ALL) }
    var showInsightsSheet by remember { mutableStateOf(false) }
    val expandedIds = remember { mutableStateMapOf<Long, Boolean>() }
    val haptics = rememberUniDeckHaptics()

    val allSummaries = projection.allSummaries
    val filteredSummaries = when (activeFilter) {
        ScoreFilter.ALL -> projection.allSummaries
        ScoreFilter.THEORY -> projection.theorySummaries
        ScoreFilter.LAB -> projection.labSummaries
    }

    if (showInsightsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showInsightsSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            ScoresInsightsSheetContent(summaries = allSummaries)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Filter Chips
        item(key = "scores_filter_bar", contentType = "scores_filter_bar") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Exam Scores",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )

                val filterLabels = remember { listOf("All", "Theory 50/50", "Lab 60/40") }
                ExpressiveSegmentedPillGroup(
                    items = filterLabels,
                    selectedIndex = ScoreFilter.entries.indexOf(activeFilter).coerceAtLeast(0),
                    onSelect = { idx -> activeFilter = ScoreFilter.entries[idx] },
                    testTags = ScoreFilter.entries.map { "score_filter_${it.name.lowercase()}" },
                    showCheckmarkOnSelected = false
                )
            }
        }

        if (courses.isNotEmpty()) {
            item(key = "scores_bento_overview", contentType = "scores_bento_overview") {
                val cs = MaterialTheme.colorScheme
                val cutoffs = preferences.gradeCutoffs
                val totalCredits = remember(courses, preferences.courseGradingConfigs) {
                    courses.filter { preferences.courseGradingConfigs[it.id]?.isAuditOrPassFail != true }
                        .sumOf { it.credits.coerceAtLeast(0.0) }
                }
                val estimatedSgpa = remember(courses, cutoffs, preferences.courseGradingConfigs) {
                    AcademicCalculator.computeSgpa(courses, cutoffs, courseConfigs = preferences.courseGradingConfigs)
                }
                val sgpaText = if (totalCredits > 0.0) "%.2f".format(estimatedSgpa) else "--"
                val avgPct = remember(allSummaries) {
                    if (allSummaries.isEmpty()) 0 else allSummaries.map { it.totalPercentage }.average().toInt()
                }
                val onTargetCount = remember(allSummaries, cutoffs) {
                    allSummaries.count {
                        it.totalPercentage >= cutoffs.aMin ||
                            it.resolvedGrade == GradeLetter.A_PLUS ||
                            it.resolvedGrade == GradeLetter.A
                    }
                }
                val needPushCount = (allSummaries.size - onTargetCount).coerceAtLeast(0)
                val paceText = if (needPushCount == 0) {
                    "All ${allSummaries.size} on A/A+ pace"
                } else {
                    "$onTargetCount/${allSummaries.size} on A/A+ pace • Push $needPushCount"
                }
                val bestSummary = remember(allSummaries) {
                    allSummaries.maxWithOrNull(
                        compareBy<CourseScoreSummary> { it.totalPercentage }
                            .thenBy { it.resolvedGrade.points }
                    )
                }
                val lowestSummary = remember(allSummaries) {
                    if (allSummaries.size > 1) {
                        allSummaries.minWithOrNull(
                            compareBy<CourseScoreSummary> { it.totalPercentage }
                                .thenBy { it.resolvedGrade.points }
                        )
                    } else {
                        null
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Left Bento Card: SGPA & Grades
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = cs.primaryContainer,
                        onClick = {
                            haptics.tick()
                            onOpenGrades()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("open_grades_button")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "EST. SGPA",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp
                                    ),
                                    color = cs.onPrimaryContainer.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = sgpaText,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = cs.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "${allSummaries.size} ${if (allSummaries.size == 1) "course" else "courses"} • Avg $avgPct%",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = cs.onPrimaryContainer.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = paceText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = cs.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cs.surface.copy(alpha = 0.65f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Calculate,
                                        contentDescription = null,
                                        tint = cs.onSurface,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Grades",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Right Bento Card: Standing & Insights
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = cs.surfaceContainerHigh,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                        onClick = {
                            haptics.tick()
                            showInsightsSheet = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("scores_insights_button")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "STANDING",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp
                                    ),
                                    color = cs.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Best",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = bestSummary?.let {
                                            "${it.course.code} • ${it.resolvedGrade.label} ${it.totalPercentage.toInt()}%"
                                        } ?: "--",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Lowest",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = lowestSummary?.let {
                                            "${it.course.code} • ${it.resolvedGrade.label} ${it.totalPercentage.toInt()}%"
                                        } ?: if (bestSummary != null) "Single course" else "--",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cs.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Insights,
                                        contentDescription = null,
                                        tint = cs.onSecondaryContainer,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Insights",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = cs.onSecondaryContainer,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (courses.isEmpty()) {
            item(key = "scores_empty", contentType = "scores_empty") {
                HeroTintCard {
                    Text(
                        text = "No courses to record scores yet",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Add your Theory (50/50) and Lab (60/40) courses to track Mid-Sem, Quizzes, Assignments, and live overall grade targets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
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
        } else if (filteredSummaries.isEmpty()) {
            item(key = "scores_filter_empty", contentType = "scores_filter_empty") {
                val ext = LocalUniDeckColors.current
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ext.cardSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No ${activeFilter.label} courses in this semester.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            // Material You Harmonized Legend for Segmented Score Bar
            item(key = "scores_legend", contentType = "scores_legend") {
                val cs = MaterialTheme.colorScheme
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LegendDot(cs.primary, "Mid/Int")
                    LegendDot(cs.secondary, "Quizzes")
                    LegendDot(cs.tertiary, "Asgn/Rec")
                    LegendDot(cs.inversePrimary, "End-Sem")
                }
            }

            itemsIndexed(
                items = filteredSummaries,
                key = { _, summary -> summary.course.id },
                contentType = { _, _ -> "score_card" }
            ) { idx, summary ->
                val course = summary.course
                val expanded = expandedIds[course.id] ?: false
                ExpressiveGroupedCard(
                    index = idx,
                    count = filteredSummaries.size,
                    onClick = {
                        haptics.tick()
                        expandedIds[course.id] = !expanded
                    },
                    modifier = Modifier.testTag("score_card_${course.id}")
                ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = if (course.isLab) "Lab 60/40" else "Theory 50/50",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = course.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${summary.totalPercentage.toInt()}%",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    // 9-Sided Scalloped Organic Grade Badge
                                    ScallopedGradeBadge(
                                        gradeLabel = summary.resolvedGrade.label,
                                        size = 38.dp
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (expanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Full-Width Material You Segmented Score Bar with Target Tick
                            SegmentedScoreProgressBar(
                                course = course,
                                totalPercentage = summary.totalPercentage,
                                cutoffs = preferences.gradeCutoffs
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            val ext = LocalUniDeckColors.current
                            val guidanceText = summary.endSemNeededForAPlus
                            val isFailFinal = guidanceText.startsWith("Final grade: F")
                            val guidanceIsHard = isFailFinal ||
                                guidanceText.contains("unreachable", ignoreCase = true) ||
                                guidanceText.contains("Maxed", ignoreCase = true)
                            val guidanceIsAchieved = !isFailFinal && (
                                guidanceText.contains("achieved", ignoreCase = true) ||
                                    guidanceText.contains("secured", ignoreCase = true) ||
                                    guidanceText.startsWith("Final grade:")
                                )
                            val guidanceColor = when {
                                guidanceIsHard -> ext.danger
                                guidanceIsAchieved -> ext.safe
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Text(
                                text = guidanceText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = guidanceColor
                            )

                            AnimatedVisibility(visible = expanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (course.isLab) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            ScoreInputBox(
                                                label = "Internal /60",
                                                value = course.midSem,
                                                maxValue = 60f,
                                                enabled = !isReadOnly,
                                                onCommit = {
                                                    haptics.tick()
                                                    onUpdateCourse(course.copy(midSem = it))
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            ScoreInputBox(
                                                label = "End-Sem /40",
                                                value = course.endSem,
                                                maxValue = 40f,
                                                enabled = !isReadOnly,
                                                onCommit = {
                                                    haptics.tick()
                                                    onUpdateCourse(course.copy(endSem = it))
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ScoreInputBox(
                                                label = "Mid-Sem /25",
                                                value = course.midSem,
                                                maxValue = 25f,
                                                enabled = !isReadOnly,
                                                onCommit = {
                                                    haptics.tick()
                                                    onUpdateCourse(course.copy(midSem = it))
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            ScoreInputBox(
                                                label = "Quiz 1 /10",
                                                value = course.quiz1,
                                                maxValue = 10f,
                                                enabled = !isReadOnly,
                                                onCommit = {
                                                    haptics.tick()
                                                    onUpdateCourse(course.copy(quiz1 = it))
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            ScoreInputBox(
                                                label = "Quiz 2 /10",
                                                value = course.quiz2,
                                                maxValue = 10f,
                                                enabled = !isReadOnly,
                                                onCommit = {
                                                    haptics.tick()
                                                    onUpdateCourse(course.copy(quiz2 = it))
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ScoreInputBox(
                                                label = "Assignment /5",
                                                value = course.assignment,
                                                maxValue = 5f,
                                                enabled = !isReadOnly,
                                                onCommit = {
                                                    haptics.tick()
                                                    onUpdateCourse(course.copy(assignment = it))
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            ScoreInputBox(
                                                label = "End-Sem /50",
                                                value = course.endSem,
                                                maxValue = 50f,
                                                enabled = !isReadOnly,
                                                onCommit = {
                                                    haptics.tick()
                                                    onUpdateCourse(course.copy(endSem = it))
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    val cfg = preferences.courseGradingConfigs[course.id] ?: CourseGradingConfig(
                                        midSemMax = if (course.isLab) 60 else 25,
                                        quiz1Max = if (course.isLab) 0 else 10,
                                        quiz2Max = if (course.isLab) 0 else 10,
                                        assignmentMax = if (course.isLab) 0 else 5,
                                        endSemMax = if (course.isLab) 40 else 50
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Audit / Pass-Fail",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Exclude this course from SGPA & CGPA",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        ExpressiveSwitch(
                                            checked = cfg.isAuditOrPassFail,
                                            enabled = !isReadOnly,
                                            onCheckedChange = { isAudit ->
                                                onSetCourseGradingConfig(
                                                    course.id,
                                                    cfg.copy(isAuditOrPassFail = isAudit)
                                                )
                                            }
                                        )
                                    }

                                    // Per-course Relative Grading Switch + Scalloped Override Pills
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Relative Grading",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Override grade manually for bell-curve courses",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        ExpressiveSwitch(
                                            checked = course.relativeGradingEnabled,
                                            enabled = !isReadOnly,
                                            onCheckedChange = { enabled ->
                                                onUpdateCourse(
                                                    course.copy(
                                                        relativeGradingEnabled = enabled,
                                                        customGradeOverride = if (enabled) {
                                                            course.customGradeOverride ?: summary.resolvedGrade.label
                                                        } else null
                                                    )
                                                )
                                            }
                                        )
                                    }

                                    AnimatedVisibility(visible = course.relativeGradingEnabled) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(
                                                items = GradeLetter.entries,
                                                key = { it.name },
                                                contentType = { "grade_override_chip" }
                                            ) { grade ->
                                                val selected = summary.resolvedGrade == grade
                                                FilterChip(
                                                    selected = selected,
                                                    enabled = !isReadOnly,
                                                    onClick = {
                                                        haptics.confirm()
                                                        onUpdateCourse(course.copy(customGradeOverride = grade.label))
                                                    },
                                                    label = { Text(grade.label) }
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

/**
 * Full-width Material You Segmented Progress Bar (height = 10.dp):
 * - Track: CircleShape in surfaceContainerHighest
 * - Segments: RoundedCornerShape(4.dp) separated by 3.dp transparent gaps
 * - Colors: strictly MaterialTheme.colorScheme (primary, secondary, tertiary, inversePrimary)
 * - Target tick: subtle 2.dp vertical marker on the track indicating next reachable grade cutoff
 */
@Composable
private fun SegmentedScoreProgressBar(
    course: CourseEntity,
    totalPercentage: Float,
    cutoffs: GradeCutoffs
) {
    val cs = MaterialTheme.colorScheme
    val trackColor = cs.surfaceContainerHighest
    val segments: List<Pair<Float, Color>> = if (course.isLab) {
        listOf(
            course.midSem.coerceIn(0f, 60f) to cs.primary,
            course.endSem.coerceIn(0f, 40f) to cs.inversePrimary
        )
    } else {
        val quizzesCombined = (course.quiz1.coerceIn(0f, 10f) + course.quiz2.coerceIn(0f, 10f))
        listOf(
            course.midSem.coerceIn(0f, 25f) to cs.primary,
            quizzesCombined to cs.secondary,
            course.assignment.coerceIn(0f, 5f) to cs.tertiary,
            course.endSem.coerceIn(0f, 50f) to cs.inversePrimary
        )
    }
    val totalEarned = segments.sumOf { it.first.toDouble() }.toFloat().coerceIn(0f, 100f)
    val remaining = (100f - totalEarned).coerceAtLeast(0f)

    // Next reachable grade cutoff tick (or A+ cutoff if already high)
    val nextCutoffFraction = remember(totalPercentage, cutoffs) {
        val ordered = listOf(
            cutoffs.eMin,
            cutoffs.dMin,
            cutoffs.cMin,
            cutoffs.bMin,
            cutoffs.aMin,
            cutoffs.aPlusMin
        )
        val target = ordered.firstOrNull { it > totalPercentage } ?: cutoffs.aPlusMin
        (target.coerceIn(1, 100) / 100f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            segments.forEachIndexed { idx, (value, color) ->
                if (value > 0f) {
                    val animatedVal by animateFloatAsState(
                        targetValue = value,
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                        label = "seg_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(animatedVal.coerceAtLeast(0.01f))
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(color)
                    )
                }
            }
            if (remaining > 0f) {
                val animatedRem by animateFloatAsState(
                    targetValue = remaining,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                    label = "seg_rem"
                )
                Spacer(modifier = Modifier.weight(animatedRem.coerceAtLeast(0.01f)))
            }
        }

        // Subtle 2.dp vertical target-grade cutoff tick marker
        val tickColor = cs.primary.copy(alpha = 0.85f)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        ) {
            val tickX = (size.width * nextCutoffFraction).coerceIn(2.dp.toPx(), size.width - 2.dp.toPx())
            drawLine(
                color = tickColor,
                start = Offset(tickX, 0f),
                end = Offset(tickX, size.height),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun ScoreInputBox(
    label: String,
    value: Float,
    maxValue: Float,
    onCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var text by remember(value) {
        mutableStateOf(if (value == 0f) "" else AcademicCalculator.formatMark(value))
    }

    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val cleaned = raw.filter { it.isDigit() || it == '.' }
            text = cleaned
            val parsed = cleaned.toFloatOrNull()
            if (parsed != null) {
                onCommit(parsed.coerceIn(0f, maxValue))
            } else if (cleaned.isEmpty()) {
                onCommit(0f)
            }
        },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_NUMS),
        modifier = modifier
    )
}

@Composable
private fun ScoresInsightsSheetContent(summaries: List<CourseScoreSummary>) {
    val ext = LocalUniDeckColors.current
    val cs = MaterialTheme.colorScheme
    val avgInternalPct = remember(summaries) {
        if (summaries.isEmpty()) 0.0
        else summaries.map { (it.internalEarned / it.internalMax) * 100.0 }.average()
    }
    val avgEndSemPct = remember(summaries) {
        if (summaries.isEmpty()) 0.0
        else summaries.map { (it.endSemEarned / it.endSemMax) * 100.0 }.average()
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Analytics, contentDescription = null, tint = cs.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Exam Insights",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface
                )
            }
        }

        // Compact 2-Column Internal vs End-Sem Split
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ext.cardSurface,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "INTERNAL AVG",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${"%.1f".format(avgInternalPct)}%",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.primary
                        )
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ext.cardSurface,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "END-SEM AVG",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${"%.1f".format(avgEndSemPct)}%",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.tertiary
                        )
                    }
                }
            }
        }

        // Subject Performance Comparison Bar Chart
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = ext.cardSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Subject Comparison",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SubjectComparisonBarChart(summaries = summaries)
                }
            }
        }

        // Clean Grade Target Matrix
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = ext.cardSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Overall Grade Targets",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface
                    )
                    val matrixGrades = listOf(
                        GradeLetter.A_PLUS,
                        GradeLetter.A,
                        GradeLetter.B,
                        GradeLetter.C,
                        GradeLetter.D
                    )
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Course",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.weight(1.25f)
                        )
                        matrixGrades.forEach { g ->
                            Text(
                                text = g.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = cs.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    HorizontalDivider(color = cs.outline.copy(alpha = 0.35f))
                    summaries.forEach { s ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = s.course.code,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.25f)
                            )
                            matrixGrades.forEach { g ->
                                val txt = s.targetMatrix[g] ?: "--"
                                val col = when (txt) {
                                    "Secured" -> ext.safe
                                    "Maxed", "Missed" -> ext.danger
                                    else -> cs.onSurface
                                }
                                Text(
                                    text = txt,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = col,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
