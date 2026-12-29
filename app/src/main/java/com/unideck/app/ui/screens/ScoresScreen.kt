package com.unideck.app.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.resolvedComponents
import com.unideck.app.data.local.scoreForComponent
import com.unideck.app.data.local.withUpdatedComponentScore
import com.unideck.app.data.prefs.AssessmentCategory
import com.unideck.app.data.prefs.AssessmentComponent
import com.unideck.app.data.prefs.GradeCutoffs
import com.unideck.app.data.prefs.CourseGradingConfig
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.CourseScoreSummary
import com.unideck.app.domain.sanitizeAndClampMarksInput
import com.unideck.app.domain.GradeLetter
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.domain.SubjectNameFormatter
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch
import com.unideck.app.ui.components.ExpressiveGroupedCard
import com.unideck.app.ui.components.ExpressiveSegmentedPillGroup
import com.unideck.app.ui.components.ExpressiveSwitch
import com.unideck.app.ui.components.HeroTintCard
import com.unideck.app.ui.components.IconAnimationType
import com.unideck.app.ui.components.LegendDot
import com.unideck.app.ui.components.MarkingSchemeBottomSheet
import com.unideck.app.ui.components.ScallopedGradeBadge
import com.unideck.app.ui.components.rememberIsImeVisible
import com.unideck.app.ui.components.shouldGradeBadgeShine
import com.unideck.app.ui.components.SubjectComparisonBarChart
import com.unideck.app.ui.components.expressiveIconTap
import com.unideck.app.ui.components.formatSchemeBadgeLabel
import com.unideck.app.ui.components.isValidSpotlightBounds
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.components.safeSegment
import com.unideck.app.ui.components.spotlightScrimColor
import com.unideck.app.ui.components.swatchColor
import androidx.compose.animation.core.spring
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
    onMarkWhatIfTutorialSeen: () -> Unit = {},
    onSetCourseGradingConfig: (Long, CourseGradingConfig?) -> Unit = { _, _ -> },
    onSetTheoryComponents: (List<AssessmentComponent>) -> Unit = {},
    onSetLabComponents: (List<AssessmentComponent>) -> Unit = {},
    onSaveCourseScheme: (CourseEntity, List<AssessmentComponent>) -> Unit = { _, _ -> },
    onResetCourseScheme: (CourseEntity) -> Unit = {},
    activeSemesterName: String? = null,
    isReadOnly: Boolean = false,
    bottomBarInset: Dp = 0.dp,
    examPapers: List<com.unideck.app.data.local.ExamPaperEntity> = emptyList(),
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(ScoreFilter.ALL) }
    var showInsightsSheet by remember { mutableStateOf(false) }
    var showMarkingSchemeSheet by remember { mutableStateOf(false) }
    var showWhatIfCalculator by remember { mutableStateOf(false) }
    var editingSchemeCourse by remember { mutableStateOf<CourseEntity?>(null) }
    val expandedIds = remember { mutableStateMapOf<Long, Boolean>() }
    val listState = rememberLazyListState()
    val isImeVisible = rememberIsImeVisible()
    val focusManager = LocalFocusManager.current
    val haptics = rememberUniDeckHaptics()
    var rootOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var whatIfButtonRectInRoot by remember { mutableStateOf<Rect?>(null) }
    var tutorialDismissedLocally by remember { mutableStateOf(false) }
    var tutorialStep by remember { mutableIntStateOf(0) }
    val showWhatIfTutorial = !preferences.hasSeenWhatIfTutorial &&
        !tutorialDismissedLocally &&
        courses.isNotEmpty() &&
        whatIfButtonRectInRoot != null
    val tutorialBlurRadius by animateDpAsState(
        targetValue = if (showWhatIfTutorial) 8.dp else 0.dp,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "whatIfTutorialBlur"
    )
    val dismissWhatIfTutorial: () -> Unit = {
        tutorialDismissedLocally = true
        onMarkWhatIfTutorialSeen()
    }
    val theoryBadge = remember(preferences.theoryComponents) {
        formatSchemeBadgeLabel("Theory", preferences.theoryComponents)
    }
    val labBadge = remember(preferences.labComponents) {
        formatSchemeBadgeLabel("Lab", preferences.labComponents)
    }

    val allSummaries = projection.allSummaries
    val filteredSummaries = when (activeFilter) {
        ScoreFilter.ALL -> projection.allSummaries
        ScoreFilter.THEORY -> projection.theorySummaries
        ScoreFilter.LAB -> projection.labSummaries
    }

    if (showInsightsSheet) {
        val sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { true }
        )
        val scope = rememberCoroutineScope()
        var isDismissing by remember { mutableStateOf(false) }
        val dismissSheet: () -> Unit = {
            if (!isDismissing) {
                isDismissing = true
                scope.launch {
                    sheetState.hide()
                }.invokeOnCompletion {
                    showInsightsSheet = false
                }
            }
        }
        ModalBottomSheet(
            onDismissRequest = {
                isDismissing = true
                showInsightsSheet = false
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            contentWindowInsets = { WindowInsets.statusBars },
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            ScoresInsightsSheetContent(
                summaries = allSummaries,
                onRequestDismiss = dismissSheet
            )
        }
    }

    if (showMarkingSchemeSheet) {
        MarkingSchemeBottomSheet(
            initialTheoryComponents = preferences.theoryComponents,
            initialLabComponents = preferences.labComponents,
            initialTabIsLab = activeFilter == ScoreFilter.LAB,
            onDismiss = { showMarkingSchemeSheet = false },
            onSaveTheory = onSetTheoryComponents,
            onSaveLab = onSetLabComponents
        )
    }

    if (showWhatIfCalculator && courses.isNotEmpty()) {
        WhatIfScoreTargetDialog(
            courses = courses,
            preferences = preferences,
            onDismiss = { showWhatIfCalculator = false }
        )
    }

    editingSchemeCourse?.let { target ->
        val resolved = remember(target, preferences.theoryComponents, preferences.labComponents) {
            target.resolvedComponents(preferences.theoryComponents, preferences.labComponents)
        }
        MarkingSchemeBottomSheet(
            targetCourse = target,
            initialCourseComponents = resolved,
            onDismiss = { editingSchemeCourse = null },
            onSaveCourseScheme = { updated ->
                onSaveCourseScheme(target, updated)
                editingSchemeCourse = null
            },
            onResetCourseScheme = {
                onResetCourseScheme(target)
                editingSchemeCourse = null
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootOriginInRoot = coords.positionInRoot()
            }
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && tutorialBlurRadius > 0.5.dp) {
                    Modifier.blur(tutorialBlurRadius)
                } else {
                    Modifier
                }
            ),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 6.dp,
            bottom = if (isImeVisible) 24.dp else maxOf(168.dp, bottomBarInset + 76.dp)
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Filter Chips
        item(key = "scores_filter_bar", contentType = "scores_filter_bar") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Exam Scores",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (courses.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = {
                                    haptics.tick()
                                    showWhatIfCalculator = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .onGloballyPositioned { coords ->
                                        whatIfButtonRectInRoot = coords.boundsInRoot()
                                    }
                                    .testTag("scores_what_if_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Calculate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "What-If?",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                        if (!isReadOnly) {
                            val tuneInteraction = remember { MutableInteractionSource() }
                            IconButton(
                                onClick = {
                                    haptics.tick()
                                    showMarkingSchemeSheet = true
                                },
                                interactionSource = tuneInteraction,
                                modifier = Modifier.testTag("scores_customize_scheme_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "Customize Marking Scheme",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.expressiveIconTap(
                                        type = IconAnimationType.SLIDERS_NUDGE,
                                        interactionSource = tuneInteraction
                                    )
                                )
                            }
                        }
                    }
                }

                val filterLabels = remember(theoryBadge, labBadge) { listOf("All", theoryBadge, labBadge) }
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
                val ext = LocalUniDeckColors.current
                val cutoffs = preferences.gradeCutoffs
                val totalCredits = remember(courses, preferences.courseGradingConfigs) {
                    courses.filter { preferences.courseGradingConfigs[it.id]?.isAuditOrPassFail != true }
                        .sumOf { it.credits.coerceAtLeast(0.0) }
                }
                val estimatedSgpa = remember(
                    courses,
                    cutoffs,
                    preferences.courseGradingConfigs,
                    preferences.theoryComponents,
                    preferences.labComponents
                ) {
                    AcademicCalculator.computeSgpa(
                        courses = courses,
                        cutoffs = cutoffs,
                        courseConfigs = preferences.courseGradingConfigs,
                        theoryComponents = preferences.theoryComponents,
                        labComponents = preferences.labComponents
                    )
                }
                val sgpaText = if (totalCredits > 0.0) "%.2f".format(estimatedSgpa) else "--"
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

                val sgpaLabel = remember(activeSemesterName) {
                    activeSemesterName?.trim()?.takeIf { it.isNotEmpty() }?.let { "$it SGPA" } ?: "EST. SGPA"
                }
                val courseCountLabel = "${courses.size} ${if (courses.size == 1) "course" else "courses"}"
                val cardShape = RoundedCornerShape(24.dp)

                val isLightTheme = cs.background.luminance() > 0.5f
                val isInspectionMode = LocalInspectionMode.current
                val sgpaBorderAlpha = if (isLightTheme && !isInspectionMode) {
                    val sgpaPulseTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "sgpaLightPulse")
                    val frac = sgpaPulseTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                        ),
                        label = "sgpaLightPulseFraction"
                    ).value
                    0.20f + 0.24f * frac
                } else {
                    0.35f
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Left Bento Card: SGPA (matches GradesScreen SGPA tile, tapping opens Grades)
                    Surface(
                        shape = cardShape,
                        color = cs.primaryContainer,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = sgpaBorderAlpha)),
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
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = sgpaLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.7.sp
                                ),
                                color = cs.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = sgpaText,
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 28.sp,
                                        lineHeight = 32.sp,
                                        letterSpacing = (-0.8).sp,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = cs.onPrimaryContainer,
                                    modifier = Modifier.alignByBaseline(),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "/ 10",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.alignByBaseline(),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Text(
                                text = courseCountLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Right Bento Card: Highest & Lowest Standing (tapping opens Insights)
                    Surface(
                        shape = cardShape,
                        color = cs.surfaceContainerLow,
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
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "▲",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (bestSummary != null) ext.safe else cs.onSurfaceVariant
                                    )
                                    Text(
                                        text = bestSummary?.let { PercentageFormatter.formatInt(it.totalPercentage) } ?: "--",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = if (bestSummary != null) ext.safe else cs.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = bestSummary?.course?.code ?: "Highest",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "▼",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (lowestSummary != null) ext.danger else cs.onSurfaceVariant
                                    )
                                    Text(
                                        text = lowestSummary?.let { PercentageFormatter.formatInt(it.totalPercentage) } ?: "--",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = if (lowestSummary != null) ext.danger else cs.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = lowestSummary?.course?.code ?: if (bestSummary != null) "1 course" else "Lowest",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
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
                    LegendDot(AssessmentCategory.END_SEM.swatchColor(), "End-Sem")
                }
            }

            itemsIndexed(
                items = filteredSummaries,
                key = { _, summary -> summary.course.id },
                contentType = { _, _ -> "score_card" }
            ) { idx, summary ->
                val course = summary.course
                val expanded = expandedIds[course.id] ?: false
                val courseComponents = remember(
                    course,
                    preferences.theoryComponents,
                    preferences.labComponents
                ) {
                    course.resolvedComponents(preferences.theoryComponents, preferences.labComponents)
                }
                val courseBadge = remember(course.isLab, courseComponents) {
                    formatSchemeBadgeLabel(if (course.isLab) "Lab" else "Theory", courseComponents)
                }
                val draftScores = remember(course.id) {
                    mutableStateMapOf<String, Float>()
                }
                LaunchedEffect(
                    course.id,
                    course.midSem,
                    course.quiz1,
                    course.quiz2,
                    course.assignment,
                    course.endSem,
                    course.customScoresJson
                ) {
                    // Sync external DB updates cleanly for any component that matches or was cleared
                    val keysToRemove = draftScores.entries
                        .filter { (compId, draftVal) ->
                            kotlin.math.abs(course.scoreForComponent(compId) - draftVal) < 0.0001f
                        }
                        .map { it.key }
                    keysToRemove.forEach { draftScores.remove(it) }
                }
                val draftCourse = remember(course, draftScores.toMap()) {
                    draftScores.entries.fold(course) { acc, (compId, score) ->
                        acc.withUpdatedComponentScore(compId, score)
                    }
                }
                val liveSummary = remember(
                    draftCourse,
                    preferences.gradeCutoffs,
                    preferences.courseGradingConfigs,
                    preferences.theoryComponents,
                    preferences.labComponents
                ) {
                    AcademicCalculator.summarizeCourseScore(
                        course = draftCourse,
                        cutoffs = preferences.gradeCutoffs,
                        gradingConfig = preferences.courseGradingConfigs[draftCourse.id],
                        theoryComponents = preferences.theoryComponents,
                        labComponents = preferences.labComponents
                    )
                }
                val isState1Blank = !liveSummary.hasAnyComponentEntered
                val isTargetMet = !isState1Blank && shouldGradeBadgeShine(
                    grade = liveSummary.resolvedGrade.label,
                    targetGrade = course.targetGrade
                )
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
                                            color = if (course.customSchemeJson.isNotBlank()) {
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            }
                                        ) {
                                            Text(
                                                text = courseBadge,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (course.customSchemeJson.isNotBlank()) {
                                                    MaterialTheme.colorScheme.onTertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                },
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (!isReadOnly) {
                                            val editSchemeInteraction = remember { MutableInteractionSource() }
                                            IconButton(
                                                onClick = {
                                                    haptics.tick()
                                                    editingSchemeCourse = course
                                                },
                                                interactionSource = editSchemeInteraction,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .testTag("score_edit_scheme_${course.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = "Customize ${course.code} marking scheme",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier
                                                        .size(15.dp)
                                                        .expressiveIconTap(
                                                            type = IconAnimationType.NOTE_SCRIBBLE,
                                                            interactionSource = editSchemeInteraction
                                                        )
                                                )
                                            }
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
                                        text = if (isState1Blank) "-" else PercentageFormatter.formatInt(liveSummary.totalPercentage),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = if (isState1Blank) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    // Organic Grade Badge (neutral placeholder when State 1 blank)
                                    ScallopedGradeBadge(
                                        gradeLabel = if (isState1Blank) "--" else liveSummary.resolvedGrade.label,
                                        size = 38.dp,
                                        targetGrade = course.targetGrade,
                                        targetMet = isTargetMet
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
                                course = draftCourse,
                                components = courseComponents,
                                totalPercentage = liveSummary.totalPercentage,
                                cutoffs = preferences.gradeCutoffs
                            )

                            val cs = MaterialTheme.colorScheme
                            val ext = LocalUniDeckColors.current
                            val selectedTargetGrade = remember(course.targetGrade) {
                                GradeLetter.entries.firstOrNull {
                                    it.name.equals(course.targetGrade, ignoreCase = true) ||
                                        it.label.equals(course.targetGrade, ignoreCase = true)
                                } ?: GradeLetter.A_PLUS
                            }
                            val targetGrades = remember {
                                listOf(
                                    GradeLetter.A_PLUS,
                                    GradeLetter.A,
                                    GradeLetter.B,
                                    GradeLetter.C,
                                    GradeLetter.D
                                )
                            }
                            val targetReadout = remember(liveSummary, selectedTargetGrade, preferences.gradeCutoffs) {
                                liveSummary.formatTargetGradeReadout(selectedTargetGrade, preferences.gradeCutoffs)
                            }
                            val isReadoutHard = targetReadout.startsWith("Final grade: F") ||
                                targetReadout.startsWith("Not reachable") ||
                                targetReadout.contains("unreachable", ignoreCase = true) ||
                                targetReadout.contains("Maxed", ignoreCase = true)
                            val isReadoutAchieved = !isReadoutHard && (
                                targetReadout.contains("secured", ignoreCase = true) ||
                                    targetReadout.contains("achieved", ignoreCase = true) ||
                                    targetReadout.contains("already met", ignoreCase = true) ||
                                    targetReadout.startsWith("Final grade:")
                                )
                            val targetReadoutColor = when {
                                isReadoutHard -> cs.error
                                isReadoutAchieved -> ext.safe
                                targetReadout.startsWith("Target:") -> cs.onSurfaceVariant
                                else -> cs.primary
                            }

                            if (!expanded && targetReadout.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = targetReadout,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = targetReadoutColor,
                                    modifier = Modifier.testTag("target_grade_message_${course.id}")
                                )
                            }

                            AnimatedVisibility(
                                visible = expanded,
                                enter = expandVertically(
                                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                    expandFrom = Alignment.Top
                                ) + fadeIn(tween(durationMillis = 120, easing = FastOutSlowInEasing)),
                                exit = shrinkVertically(
                                    animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                    shrinkTowards = Alignment.Top
                                ) + fadeOut(tween(durationMillis = 100, easing = FastOutSlowInEasing)),
                                modifier = Modifier.clipToBounds()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val fieldIds = remember(courseComponents) { courseComponents.map { it.id } }
                                    val fieldFocusRequesters = remember(course.id, fieldIds) {
                                        fieldIds.associateWith { FocusRequester() }
                                    }
                                    courseComponents.chunked(2).forEachIndexed { rowIdx, rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            rowItems.forEachIndexed { colIdx, comp ->
                                                val compIdx = rowIdx * 2 + colIdx
                                                val isLastComp = compIdx == courseComponents.lastIndex
                                                val nextCompId = if (!isLastComp) courseComponents.getOrNull(compIdx + 1)?.id else null
                                                val maxMarkFloat = comp.maxMarks.toFloat().coerceAtLeast(1f)
                                                val maxLabel = AcademicCalculator.formatMark(maxMarkFloat)
                                                val currentActualScore = draftCourse.scoreForComponent(comp.id)
                                                val ghostPaperEstimate = remember(examPapers, course.id, comp.id, currentActualScore) {
                                                    if (currentActualScore > 0f) {
                                                        null
                                                    } else {
                                                        examPapers
                                                            .asSequence()
                                                            .filter { it.courseId == course.id }
                                                            .filter {
                                                                com.unideck.app.domain.ExamPaperCategory
                                                                    .fromStorage(it.category)
                                                                    .matchesComponentId(comp.id)
                                                            }
                                                            .mapNotNull { entity ->
                                                                val parsed = com.unideck.app.domain.ExamPaperCodec.decode(entity.contentJson)
                                                                    ?: return@mapNotNull null
                                                                if (!parsed.hasAnyExpectedMarks()) return@mapNotNull null
                                                                parsed.computeEstimatedMarks() to parsed.resolvedMaxMarks()
                                                            }
                                                            .firstOrNull()
                                                    }
                                                }
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    ScoreInputBox(
                                                        subjectId = course.id,
                                                        fieldKey = comp.id,
                                                        label = "${comp.label} /$maxLabel",
                                                        value = currentActualScore,
                                                        maxValue = maxMarkFloat,
                                                        enabled = !isReadOnly,
                                                        imeAction = if (isLastComp) ImeAction.Done else ImeAction.Next,
                                                        focusRequester = fieldFocusRequesters[comp.id],
                                                        onNext = {
                                                            if (nextCompId != null) {
                                                                fieldFocusRequesters[nextCompId]?.requestFocus()
                                                            } else if (!focusManager.moveFocus(FocusDirection.Next)) {
                                                                focusManager.clearFocus()
                                                            }
                                                        },
                                                        onDone = { focusManager.clearFocus() },
                                                        onDraftChange = { newVal ->
                                                            draftScores[comp.id] = newVal
                                                        },
                                                        onCommit = { newVal ->
                                                            draftScores[comp.id] = newVal
                                                            onUpdateCourse(draftCourse.withUpdatedComponentScore(comp.id, newVal))
                                                        },
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                    if (ghostPaperEstimate != null && !isReadOnly) {
                                                        val (estRaw, estMax) = ghostPaperEstimate
                                                        val estClamped = estRaw.coerceIn(0f, maxMarkFloat)
                                                        val ghostBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f))
                                                                .drawBehind {
                                                                    drawRoundRect(
                                                                        color = ghostBorderColor,
                                                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                                                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                                            width = 1.dp.toPx(),
                                                                            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                                                                                floatArrayOf(8f, 6f),
                                                                                0f
                                                                            )
                                                                        )
                                                                    )
                                                                }
                                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                                .testTag("scores_ghost_est_${course.id}_${comp.id}"),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = "~${com.unideck.app.domain.ExamPaperCodec.formatMark(estRaw)}/${com.unideck.app.domain.ExamPaperCodec.formatMark(if (estMax > 0f) estMax else maxMarkFloat)} • Est.",
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontFeatureSettings = TABULAR_NUMS
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = "Apply",
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontWeight = FontWeight.ExtraBold
                                                                ),
                                                                color = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(6.dp))
                                                                    .clickable {
                                                                        draftScores[comp.id] = estClamped
                                                                        onUpdateCourse(
                                                                            draftCourse.withUpdatedComponentScore(comp.id, estClamped)
                                                                        )
                                                                    }
                                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                                                    .testTag("scores_ghost_apply_${course.id}_${comp.id}")
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (rowItems.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }

                                    // Unrestricted Target grade selector placed cleanly below score inputs
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp, bottom = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Target grade",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = cs.onSurfaceVariant
                                            )
                                            if (targetReadout.isNotBlank()) {
                                                Text(
                                                    text = targetReadout,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = TABULAR_NUMS
                                                    ),
                                                    color = targetReadoutColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier
                                                        .padding(start = 8.dp)
                                                        .testTag("target_grade_message_${course.id}")
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            targetGrades.forEach { grade ->
                                                val isSelected = grade == selectedTargetGrade
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isSelected) {
                                                        cs.primaryContainer
                                                    } else {
                                                        cs.surfaceContainerHigh
                                                    },
                                                    border = if (isSelected) {
                                                        BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f))
                                                    } else {
                                                        BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f))
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(CircleShape)
                                                        .clickable(enabled = !isReadOnly) {
                                                            haptics.tick()
                                                            onUpdateCourse(course.copy(targetGrade = grade.name))
                                                        }
                                                        .testTag("target_grade_${course.id}_${grade.label}")
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.padding(vertical = 8.dp)
                                                    ) {
                                                        Text(
                                                            text = grade.label,
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                                            ),
                                                            color = if (isSelected) {
                                                                cs.onPrimaryContainer
                                                            } else {
                                                                cs.onSurfaceVariant
                                                            },
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))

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
                                            checked = course.isAudit || cfg.isAuditOrPassFail,
                                            enabled = !isReadOnly,
                                            onCheckedChange = { isAudit ->
                                                onUpdateCourse(course.copy(isAudit = isAudit))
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
                                        val isRelActive = course.isRelativeGrading || course.relativeGradingEnabled
                                        ExpressiveSwitch(
                                            checked = isRelActive,
                                            enabled = !isReadOnly,
                                            onCheckedChange = { enabled ->
                                                val overrideLabel = if (enabled) {
                                                    course.manualGrade ?: course.customGradeOverride ?: summary.resolvedGrade.label
                                                } else null
                                                onUpdateCourse(
                                                    course.copy(
                                                        relativeGradingEnabled = enabled,
                                                        isRelativeGrading = enabled,
                                                        customGradeOverride = overrideLabel,
                                                        manualGrade = overrideLabel
                                                    )
                                                )
                                            }
                                        )
                                    }

                                    AnimatedVisibility(visible = course.isRelativeGrading || course.relativeGradingEnabled) {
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
                                                        onUpdateCourse(
                                                            course.copy(
                                                                customGradeOverride = grade.label,
                                                                manualGrade = grade.label
                                                            )
                                                        )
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

    AnimatedVisibility(
        visible = showWhatIfTutorial,
        enter = fadeIn(tween(240, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(180, easing = FastOutSlowInEasing))
    ) {
        whatIfButtonRectInRoot?.let { btnRect ->
            WhatIfSpotlightTutorialOverlay(
                buttonRectInLocal = Rect(
                    left = btnRect.left - rootOriginInRoot.x,
                    top = btnRect.top - rootOriginInRoot.y,
                    right = btnRect.right - rootOriginInRoot.x,
                    bottom = btnRect.bottom - rootOriginInRoot.y
                ),
                step = tutorialStep,
                onNext = {
                    haptics.tick()
                    tutorialStep = 1
                },
                onSkip = {
                    haptics.tick()
                    dismissWhatIfTutorial()
                },
                onFinish = {
                    haptics.confirm()
                    dismissWhatIfTutorial()
                },
                onTapHighlightedButton = {
                    haptics.tick()
                    dismissWhatIfTutorial()
                    showWhatIfCalculator = true
                }
            )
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
    components: List<AssessmentComponent>,
    totalPercentage: Float,
    cutoffs: GradeCutoffs
) {
    val cs = MaterialTheme.colorScheme
    val trackColor = cs.surfaceContainerHighest
    val active = components.filter { it.maxMarks > 0.0 }
    val segments: List<Pair<Float, Color>> = active.map { comp ->
        val max = comp.maxMarks.toFloat().coerceAtLeast(0f)
        val earned = course.scoreForComponent(comp.id).coerceIn(0f, max)
        earned to comp.category.swatchColor()
    }
    val totalSchemeMax = active.sumOf { it.maxMarks.coerceAtLeast(0.0) }.toFloat().coerceAtLeast(1f)
    val totalEarned = segments.sumOf { it.first.toDouble() }.toFloat().coerceIn(0f, totalSchemeMax)
    val remaining = (totalSchemeMax - totalEarned).coerceAtLeast(0f)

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

private val VALID_SCORE_INPUT_REGEX = Regex("^\\d+(\\.\\d?)?$")

/**
 * Synchronous guardrail for Theory and Lab score inputs.
 * Rejects non-numeric text, negative signs, leading dots, >1 decimal place,
 * and any parsed value exceeding [maxValue].
 */
internal fun isValidScoreInput(raw: String, maxValue: Float): Boolean {
    if (raw.isEmpty()) return true
    if (!VALID_SCORE_INPUT_REGEX.matches(raw)) return false
    val parsed = raw.toFloatOrNull() ?: return false
    return parsed in 0f..maxValue
}

@Composable
private fun ScoreInputBox(
    subjectId: Long,
    fieldKey: String,
    label: String,
    value: Float,
    maxValue: Float,
    onDraftChange: (Float) -> Unit,
    onCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Next,
    focusRequester: FocusRequester? = null,
    onNext: () -> Unit = {},
    onDone: () -> Unit = {}
) {
    val hapticFeedback = LocalHapticFeedback.current
    val currentOnCommit by rememberUpdatedState(onCommit)
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    val extraBottomPx = remember(density) { with(density) { 24.dp.toPx() } }
    val coroutineScope = rememberCoroutineScope()
    var fieldSize by remember { mutableStateOf(IntSize.Zero) }
    val initialText = if (value == 0f) "" else AcademicCalculator.formatMark(value)
    var fieldValue by remember(subjectId, fieldKey) {
        mutableStateOf(TextFieldValue(text = initialText, selection = TextRange(initialText.length)))
    }
    var isFocused by remember(subjectId, fieldKey) { mutableStateOf(false) }
    var pendingCommitValue by remember(subjectId, fieldKey) { mutableStateOf<Float?>(null) }
    var lastCommittedValue by remember(subjectId, fieldKey) { mutableFloatStateOf(value) }

    // Only sync external DB updates (e.g., Apply exam estimate) when not actively typing.
    LaunchedEffect(value, isFocused) {
        if (!isFocused && pendingCommitValue == null) {
            val formatted = if (value == 0f) "" else AcademicCalculator.formatMark(value)
            if (fieldValue.text != formatted) {
                fieldValue = TextFieldValue(text = formatted, selection = TextRange(formatted.length))
            }
            lastCommittedValue = value
        }
    }

    // Debounce Room persistence by 350ms so typing stays instantaneous with zero DB round-trips.
    LaunchedEffect(pendingCommitValue) {
        val pending = pendingCommitValue ?: return@LaunchedEffect
        kotlinx.coroutines.delay(350L)
        if (kotlin.math.abs(pending - lastCommittedValue) > 0.0001f) {
            lastCommittedValue = pending
            currentOnCommit(pending)
        }
        pendingCommitValue = null
    }

    fun flushPendingCommit() {
        val pending = pendingCommitValue ?: return
        pendingCommitValue = null
        if (kotlin.math.abs(pending - lastCommittedValue) > 0.0001f) {
            lastCommittedValue = pending
            currentOnCommit(pending)
        }
    }

    DisposableEffect(subjectId, fieldKey) {
        onDispose {
            flushPendingCommit()
        }
    }

    OutlinedTextField(
        value = fieldValue,
        onValueChange = { incoming ->
            val sanitized = sanitizeAndClampMarksInput(incoming.text, maxValue.toDouble())
            val rawNumeric = incoming.text.filter { it.isDigit() || it == '.' }.toDoubleOrNull()
            val wasClamped = maxValue > 0f && rawNumeric != null && rawNumeric > maxValue.toDouble() + 1e-9
            val newSelection = if (wasClamped || sanitized != incoming.text) {
                TextRange(sanitized.length)
            } else {
                TextRange(
                    incoming.selection.start.coerceIn(0, sanitized.length),
                    incoming.selection.end.coerceIn(0, sanitized.length)
                )
            }
            if (wasClamped) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            fieldValue = incoming.copy(text = sanitized, selection = newSelection)
            val parsed = when {
                sanitized.isEmpty() || sanitized == "." -> 0f
                else -> sanitized.toFloatOrNull()
            }
            if (parsed != null) {
                onDraftChange(parsed)
                pendingCommitValue = parsed
            }
        },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onDone = {
                flushPendingCommit()
                onDone()
            },
            onNext = {
                flushPendingCommit()
                onNext()
            }
        ),
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_NUMS),
        modifier = modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onSizeChanged { fieldSize = it }
            .bringIntoViewRequester(bringIntoViewRequester)
            .onFocusChanged { focusState ->
                val wasFocused = isFocused
                isFocused = focusState.isFocused
                if (focusState.isFocused && !wasFocused) {
                    coroutineScope.launch {
                        val size = fieldSize
                        val targetRect = if (size.width > 0 && size.height > 0) {
                            Rect(
                                left = 0f,
                                top = 0f,
                                right = size.width.toFloat(),
                                bottom = size.height.toFloat() + extraBottomPx
                            )
                        } else {
                            null
                        }
                        bringIntoViewRequester.bringIntoView(targetRect)
                    }
                } else if (wasFocused && !focusState.isFocused) {
                    flushPendingCommit()
                }
            }
    )
}

@Composable
private fun ScoresInsightsSheetContent(
    summaries: List<CourseScoreSummary>,
    onRequestDismiss: () -> Unit
) {
    val ext = LocalUniDeckColors.current
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val dismissDistancePx = remember(density) { with(density) { 88.dp.toPx() } }
    val dismissVelocityPx = remember(density) { with(density) { 650.dp.toPx() } }
    var overscrollDownPx by remember { mutableFloatStateOf(0f) }

    // Ensures a single downward swipe or flick from the top of the content dismisses
    // the ModalBottomSheet cleanly instead of being swallowed by verticalScroll / snapping back.
    val dismissNestedScroll = remember(scrollState, dismissDistancePx, dismissVelocityPx, onRequestDismiss) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f && overscrollDownPx > 0f) {
                    overscrollDownPx = (overscrollDownPx + available.y).coerceAtLeast(0f)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && scrollState.value == 0) {
                    if (available.y > 0f) {
                        overscrollDownPx += available.y
                    } else if (available.y < 0f) {
                        overscrollDownPx = 0f
                    }
                } else if (scrollState.value > 0) {
                    overscrollDownPx = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (scrollState.value == 0 && (available.y > dismissVelocityPx || overscrollDownPx > dismissDistancePx)) {
                    overscrollDownPx = 0f
                    onRequestDismiss()
                    return available
                }
                overscrollDownPx = 0f
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (scrollState.value == 0 && (available.y > dismissVelocityPx || overscrollDownPx > dismissDistancePx)) {
                    overscrollDownPx = 0f
                    onRequestDismiss()
                } else {
                    overscrollDownPx = 0f
                }
                return Velocity.Zero
            }
        }
    }

    val avgInternalPct = remember(summaries) {
        val valid = summaries.filter { it.internalMax > 0f }
        if (valid.isEmpty()) 0.0
        else valid.map { (it.internalEarned / it.internalMax) * 100.0 }.average()
    }
    val avgEndSemPct = remember(summaries) {
        val valid = summaries.filter { it.endSemMax > 0f }
        if (valid.isEmpty()) 0.0
        else valid.map { (it.endSemEarned / it.endSemMax) * 100.0 }.average()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        // Non-scrolling header so dragging down on "Exam Insights" always drives sheet dismissal directly.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            Icon(Icons.Filled.Analytics, contentDescription = null, tint = cs.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Exam Insights",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = cs.onSurface
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(dismissNestedScroll)
                .verticalScroll(scrollState)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

        // Compact 2-Column Internal vs End-Sem Split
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
                        text = PercentageFormatter.formatCourse(avgInternalPct),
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
                        text = PercentageFormatter.formatCourse(avgEndSemPct),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = cs.tertiary
                    )
                }
            }
        }

        // Subject Performance Comparison Bar Chart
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

        // Clean 3-Column Grade Targets: Course | Current | Next Target
        Surface(
            shape = MaterialTheme.shapes.large,
            color = cs.surfaceContainer,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            val gradeLadder = remember {
                listOf(
                    GradeLetter.F,
                    GradeLetter.E,
                    GradeLetter.D,
                    GradeLetter.C,
                    GradeLetter.B,
                    GradeLetter.A,
                    GradeLetter.A_PLUS
                )
            }
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Overall Grade Targets",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface
                )
                if (summaries.any { it.canShowEndSemTarget }) {
                    Text(
                        text = "Shows the next grade milestone from your entered scores",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Course",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1.1f)
                    )
                    Text(
                        text = "Current",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(0.95f)
                    )
                    Text(
                        text = "Next Target",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1.35f)
                    )
                }
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.7f))
                summaries.forEachIndexed { index, s ->
                    val currentText = when {
                        s.isAuditOrPassFail -> "Audit"
                        !s.hasAnyComponentEntered -> "-"
                        !s.isAllComponentsFilled -> PercentageFormatter.formatCourse(s.totalPercentage)
                        else -> "${s.resolvedGrade.label} · ${PercentageFormatter.formatCourse(s.totalPercentage)}"
                    }
                    val (nextText, nextColor) = when {
                        s.isAuditOrPassFail -> "Pass / Fail" to cs.onSurfaceVariant
                        s.course.isRelativeGrading || s.course.relativeGradingEnabled ->
                            "Relative grading" to cs.onSurfaceVariant
                        s.isAllComponentsFilled && s.resolvedGrade == GradeLetter.A_PLUS -> "Top grade" to cs.primary
                        s.isAllComponentsFilled -> "Final: ${s.resolvedGrade.label}" to cs.primary
                        else -> {
                            val currentIdx = gradeLadder.indexOf(s.resolvedGrade)
                            val nextGrade = gradeLadder.getOrNull(currentIdx + 1) ?: GradeLetter.A_PLUS
                            if (!s.hasAnyComponentEntered) {
                                "Target: ${nextGrade.label}" to cs.onSurfaceVariant
                            } else if (s.canShowEndSemTarget) {
                                val needed = s.endSemRequiredByGrade[nextGrade]
                                when {
                                    needed == null -> "${nextGrade.label} out of reach" to cs.error
                                    needed <= 0 -> "Target already met in End-Sem" to cs.primary
                                    else -> "Need $needed/${AcademicCalculator.formatMark(s.endSemMax)} for ${nextGrade.label}" to cs.onSurface
                                }
                            } else {
                                when (val raw = s.targetMatrix[nextGrade]) {
                                    "Secured" -> "${nextGrade.label} secured" to cs.primary
                                    "Maxed", "Missed" -> "${nextGrade.label} out of reach" to cs.error
                                    null -> "Target: ${nextGrade.label}" to cs.onSurfaceVariant
                                    else -> "${raw.removePrefix("+")} marks needed for ${nextGrade.label}" to cs.onSurface
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1.1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = s.course.code,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (s.course.isLab) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = cs.tertiaryContainer
                                ) {
                                    Text(
                                        text = "LAB",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.sp,
                                            letterSpacing = 0.3.sp
                                        ),
                                        color = cs.onTertiaryContainer,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = currentText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(0.95f)
                        )
                        Text(
                            text = nextText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = nextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.35f)
                        )
                    }
                    if (index < summaries.lastIndex) {
                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.3f))
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun WhatIfScoreTargetDialog(
    courses: List<CourseEntity>,
    preferences: UserPreferences,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val cutoffs = preferences.gradeCutoffs
    var selectedCourseId by remember(courses) { mutableLongStateOf(courses.first().id) }
    val selectedCourse = remember(courses, selectedCourseId) {
        courses.firstOrNull { it.id == selectedCourseId } ?: courses.first()
    }
    val components = remember(selectedCourse, preferences.theoryComponents, preferences.labComponents) {
        selectedCourse.resolvedComponents(preferences.theoryComponents, preferences.labComponents)
    }

    val initialEarned = remember(selectedCourse, components) {
        components.sumOf { comp ->
            val max = comp.maxMarks.coerceAtLeast(0.0)
            selectedCourse.scoreForComponent(comp.id).toDouble().coerceIn(0.0, max)
        }.toFloat()
    }
    val initialCompletedWeight = remember(selectedCourse, components) {
        components.sumOf { comp ->
            val max = comp.maxMarks.coerceAtLeast(0.0)
            if (selectedCourse.scoreForComponent(comp.id) > 0f) max else 0.0
        }.toFloat()
    }
    val maxRemainingWeight = remember(initialCompletedWeight) {
        (100f - initialCompletedWeight).coerceAtLeast(0f)
    }
    val initialRemainingWeight = remember(selectedCourse, components, maxRemainingWeight) {
        components.sumOf { comp ->
            val max = comp.maxMarks.coerceAtLeast(0.0)
            if (selectedCourse.scoreForComponent(comp.id) <= 0f) max else 0.0
        }.toFloat().coerceIn(0f, maxRemainingWeight)
    }

    var targetPercent by remember(cutoffs) { mutableFloatStateOf(cutoffs.aMin.toFloat()) }
    var remainingWeight by remember(selectedCourseId, initialRemainingWeight) {
        mutableFloatStateOf(initialRemainingWeight)
    }

    val result = remember(initialEarned, initialCompletedWeight, remainingWeight, targetPercent) {
        AcademicCalculator.computeWhatIfScoreTarget(
            earnedMarks = initialEarned,
            completedWeightMax = initialCompletedWeight,
            remainingWeightMax = remainingWeight,
            targetOverallPercent = targetPercent
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "What-If Score Target",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (courses.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        courses.forEach { course ->
                            val label = SubjectNameFormatter.resolveDisplayShortName(
                                shortName = course.shortName,
                                courseName = course.name,
                                fallbackCode = course.code
                            )
                            FilterChip(
                                selected = course.id == selectedCourse.id,
                                onClick = { selectedCourseId = course.id },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }

                Text(
                    text = "Earned so far: ${AcademicCalculator.formatMark(initialEarned)} / ${AcademicCalculator.formatMark(initialCompletedWeight)} • Remaining weight: ${AcademicCalculator.formatMark(remainingWeight)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = cs.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "A+ (${cutoffs.aPlusMin}%)" to cutoffs.aPlusMin.toFloat(),
                        "A (${cutoffs.aMin}%)" to cutoffs.aMin.toFloat(),
                        "B (${cutoffs.bMin}%)" to cutoffs.bMin.toFloat(),
                        "C (${cutoffs.cMin}%)" to cutoffs.cMin.toFloat()
                    ).forEach { (label, pct) ->
                        FilterChip(
                            selected = targetPercent.toInt() == pct.toInt(),
                            onClick = { targetPercent = pct },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }

                Column {
                    Text(
                        text = "Target Overall: ${targetPercent.toInt()}%",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = TABULAR_NUMS
                        )
                    )
                    Slider(
                        value = targetPercent,
                        onValueChange = { targetPercent = it.toInt().toFloat() },
                        valueRange = 40f..100f
                    )
                }

                Column {
                    Text(
                        text = "Remaining Assessment Weight: ${remainingWeight.toInt()} marks",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = TABULAR_NUMS
                        )
                    )
                    Slider(
                        value = remainingWeight.coerceIn(0f, maxRemainingWeight.coerceAtLeast(1f)),
                        onValueChange = {
                            if (maxRemainingWeight > 0f) {
                                remainingWeight = it.toInt().toFloat().coerceIn(0f, maxRemainingWeight)
                            }
                        },
                        enabled = maxRemainingWeight > 0f,
                        valueRange = 0f..maxRemainingWeight.coerceAtLeast(1f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        result.isAlreadySecured -> cs.primaryContainer
                        result.isAchievable -> cs.secondaryContainer
                        else -> cs.errorContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val haptics = rememberUniDeckHaptics()
                        val isImpossible = !result.isAlreadySecured && !result.isAchievable
                        var roastTapCount by remember(
                            selectedCourse.id,
                            targetPercent,
                            remainingWeight,
                            isImpossible
                        ) {
                            mutableIntStateOf(0)
                        }
                        val roastLines = remember {
                            listOf(
                                "Time to invent a time machine.",
                                "Start praying for a curve."
                            )
                        }
                        val roastIndex = if (isImpossible && roastTapCount >= 3) {
                            (roastTapCount - 3) % roastLines.size
                        } else {
                            -1
                        }
                        val headline = when {
                            result.isAlreadySecured -> "Target already achieved!"
                            result.isAchievable -> "Need ${AcademicCalculator.formatMark(result.requiredMarksOnRemaining)} / ${AcademicCalculator.formatMark(remainingWeight)} (${AcademicCalculator.formatMark(result.requiredPercentOnRemaining)}%)"
                            roastIndex >= 0 -> roastLines[roastIndex]
                            else -> "Not possible with remaining marks"
                        }
                        val headlineColor = when {
                            result.isAlreadySecured -> cs.onPrimaryContainer
                            result.isAchievable -> cs.onSecondaryContainer
                            else -> cs.onErrorContainer
                        }
                        AnimatedContent(
                            targetState = headline,
                            transitionSpec = {
                                fadeIn(tween(180)) togetherWith fadeOut(tween(150))
                            },
                            label = "whatIfImpossibleRoast",
                            modifier = if (isImpossible) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    val nextTap = roastTapCount + 1
                                    roastTapCount = nextTap
                                    if (nextTap >= 3) {
                                        haptics.tick()
                                    }
                                }
                            } else {
                                Modifier
                            }
                        ) { displayedHeadline ->
                            Text(
                                text = displayedHeadline,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = headlineColor
                            )
                        }
                        if (!result.isAlreadySecured && !result.isAchievable && result.maxPossiblePercent > 0f) {
                            Text(
                                text = "Max possible: ${AcademicCalculator.formatMark(result.maxPossiblePercent)}%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = cs.onErrorContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun WhatIfSpotlightTutorialOverlay(
    buttonRectInLocal: Rect,
    step: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    onTapHighlightedButton: () -> Unit
) {
    if (!buttonRectInLocal.isValidSpotlightBounds()) return
    BackHandler(onBack = onSkip)

    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scrimColor = spotlightScrimColor(cs)

    val arrowDrawProgress = remember { Animatable(0f) }
    val bobOffset = remember { Animatable(0f) }
    LaunchedEffect(step) {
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

        // Crisp S-curved ("curly") Material You pointer arrow from tooltip card up to the highlighted "What-If?" button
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

        // Highlighted "What-If?" button above the blur/scrim at exact measured bounds
        Surface(
            shape = RoundedCornerShape(16.dp),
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

        FilledTonalButton(
            onClick = onTapHighlightedButton,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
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
                imageVector = Icons.Filled.Calculate,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "What-If?",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }

        // Expressive Tooltip Card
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
                    .testTag("what_if_tutorial_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (step == 0) "Meet What-If?" else "How it works",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.onSurface
                        )
                        Surface(
                            shape = CircleShape,
                            color = cs.primaryContainer
                        ) {
                            Text(
                                text = "${step + 1} / 2",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = cs.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        },
                        label = "whatIfTutorialCopy"
                    ) { currentStep ->
                        Text(
                            text = if (currentStep == 0) {
                                "Curious what you need in finals? Tap What-If? to calculate exact marks for your target grade."
                            } else {
                                "Pick a subject, choose your target grade or slider, and set remaining exam weight to see the exact marks needed."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier.testTag("what_if_tutorial_skip")
                        ) {
                            Text("Skip")
                        }
                        Button(
                            onClick = if (step == 0) onNext else onFinish,
                            shape = CircleShape,
                            modifier = Modifier.testTag("what_if_tutorial_action")
                        ) {
                            Text(
                                text = if (step == 0) "Next" else "Got it",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
