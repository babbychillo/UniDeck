package com.unideck.app.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.core.content.FileProvider
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.PdfZoomMath
import com.unideck.app.domain.PdfZoomTransform
import com.unideck.app.ui.components.ArchivedSemesterBanner
import com.unideck.app.ui.components.LocalTabActive
import com.unideck.app.ui.components.excludeFromDragBack
import com.unideck.app.ui.components.ExpressiveGroupedCard
import com.unideck.app.ui.components.ExpressiveSegmentedPillGroup
import com.unideck.app.ui.components.IconAnimationType
import com.unideck.app.ui.components.MinimalPdfIcon
import com.unideck.app.ui.components.ProfessorAutocompleteField
import com.unideck.app.ui.components.bringIntoViewOnFocusWithMargin
import com.unideck.app.ui.components.TimePickerPill
import com.unideck.app.ui.components.UniDeckTimePickerDialog
import com.unideck.app.ui.components.UniformCardShape
import com.unideck.app.ui.components.expressiveIconTap
import com.unideck.app.ui.components.isValidSpotlightBounds
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.components.safeSegment
import com.unideck.app.ui.components.spotlightScrimColor
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val TIMETABLE_DAYS = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat")
private val DIALOG_DAYS = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(
    semesterId: Long,
    semesterName: String,
    courses: List<CourseEntity>,
    schedules: List<ClassScheduleEntity>,
    savedProfessors: List<String>,
    preferences: UserPreferences,
    pdfFile: File?,
    pdfVersion: Int,
    imageFile: File? = null,
    imageVersion: Int = 0,
    isReadOnly: Boolean = false,
    isEmbeddedInHome: Boolean = false,
    addScheduleTrigger: Int = 0,
    onInAppTimetableVisibilityChanged: (Boolean) -> Unit = {},
    onScrollActiveChanged: (Boolean) -> Unit = {},
    bottomBarInset: Dp = 0.dp,
    snackbarHostState: SnackbarHostState? = null,
    onUnlockArchived: () -> Unit = {},
    onBack: () -> Unit,
    onSaveSchedule: (ClassScheduleEntity) -> Unit,
    onDeleteSchedule: (ClassScheduleEntity) -> Unit,
    onUpdateCourseProfessor: (Long, String) -> Unit = { _, _ -> },
    onImportPdf: (Uri) -> Unit,
    onRemovePdf: () -> Unit,
    onImportImage: (Uri) -> Unit = {},
    onRemoveImage: () -> Unit = {},
    onOpenAiImport: () -> Unit = {},
    onMarkAiImportTutorialSeen: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val hasSundaySwap = remember(preferences.weekendDaySwaps, schedules) {
        preferences.weekendDaySwaps.keys.any { epoch ->
            LocalDate.ofEpochDay(epoch).dayOfWeek == java.time.DayOfWeek.SUNDAY
        } || schedules.any { it.dayOfWeek == 7 }
    }
    var selectedDay by remember {
        val todayIso = LocalDate.now().dayOfWeek.value
        mutableIntStateOf(if (todayIso in 1..6 || (todayIso == 7 && hasSundaySwap)) todayIso else 1)
    }
    var editingSchedule by remember { mutableStateOf<ClassScheduleEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var aiImportButtonRectInRoot by remember { mutableStateOf<Rect?>(null) }
    var rootOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var tutorialStep by remember { mutableIntStateOf(0) }
    val isTabActive = if (isEmbeddedInHome) LocalTabActive.current else true
    val showAiImportTutorial = isTabActive &&
        !isReadOnly &&
        selectedTab == 0 &&
        !preferences.hasSeenAiImportTutorial &&
        aiImportButtonRectInRoot != null
    val tutorialBlurRadius by animateDpAsState(
        targetValue = if (showAiImportTutorial && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 12.dp else 0.dp,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "aiImportTutorialBlur"
    )
    val haptics = rememberUniDeckHaptics()
    val listState = androidx.compose.runtime.key(semesterId) { rememberLazyListState() }
    var handledAddScheduleTrigger by remember { mutableIntStateOf(addScheduleTrigger) }

    LaunchedEffect(addScheduleTrigger, isReadOnly, selectedTab, courses.isNotEmpty()) {
        if (addScheduleTrigger > handledAddScheduleTrigger) {
            handledAddScheduleTrigger = addScheduleTrigger
            if (!isReadOnly && selectedTab == 0 && courses.isNotEmpty()) {
                showAddDialog = true
            }
        }
    }

    LaunchedEffect(selectedTab, isReadOnly, courses.isNotEmpty()) {
        onInAppTimetableVisibilityChanged(!isReadOnly && selectedTab == 0 && courses.isNotEmpty())
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .collect { scrolling ->
                if (scrolling) {
                    onScrollActiveChanged(true)
                } else {
                    delay(220L)
                    onScrollActiveChanged(false)
                }
            }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportPdf(uri)
    }
    val imageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportImage(uri)
    }

    val coursesById = remember(courses) { courses.associateBy { it.id } }
    val activeSundaySwapDow = remember(preferences.weekendDaySwaps) {
        preferences.weekendDaySwaps.entries
            .filter { (epoch, _) -> LocalDate.ofEpochDay(epoch).dayOfWeek == java.time.DayOfWeek.SUNDAY }
            .maxByOrNull { it.key }
            ?.let { (epoch, raw) -> runCatching { java.time.DayOfWeek.valueOf(raw).value }.getOrNull() }
    }
    val daySlots = remember(schedules, selectedDay, activeSundaySwapDow) {
        val targetDow = if (selectedDay == 7 && schedules.none { it.dayOfWeek == 7 }) {
            activeSundaySwapDow ?: 7
        } else {
            selectedDay
        }
        schedules.filter { it.dayOfWeek == targetDow }.sortedBy { it.startTime }
    }

    if (!isReadOnly && (showAddDialog || editingSchedule != null)) {
        ScheduleEditorDialog(
            initial = editingSchedule,
            defaultDay = selectedDay,
            semesterId = semesterId,
            courses = courses,
            savedProfessors = savedProfessors,
            use24Hour = preferences.use24HourFormat,
            onDismiss = {
                showAddDialog = false
                editingSchedule = null
            },
            onSave = { entity, professor ->
                onUpdateCourseProfessor(entity.courseId, professor)
                onSaveSchedule(entity)
                showAddDialog = false
                editingSchedule = null
            },
            onDelete = editingSchedule?.let { existing ->
                {
                    onDeleteSchedule(existing)
                    editingSchedule = null
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootOriginInRoot = coords.positionInRoot()
            }
    ) {
        Scaffold(
            modifier = if (showAiImportTutorial && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && tutorialBlurRadius > 0.5.dp) {
                Modifier.blur(tutorialBlurRadius)
            } else {
                Modifier
            },
            contentWindowInsets = if (isEmbeddedInHome) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        snackbarHost = {
            if (!isEmbeddedInHome && snackbarHostState != null) {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 76.dp)
                )
            }
        },
        topBar = {
            if (!isEmbeddedInHome) {
                TopAppBar(
                    title = {
                        Column {
                            Text("Timetable", style = MaterialTheme.typography.titleLarge)
                            Text(
                                semesterName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        val backInteractionSource = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = onBack,
                            interactionSource = backInteractionSource,
                            modifier = Modifier.testTag("timetable_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier.expressiveIconTap(
                                    type = IconAnimationType.BACK_NUDGE,
                                    interactionSource = backInteractionSource
                                )
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            }
        },
        floatingActionButton = {
            if (!isEmbeddedInHome && !isReadOnly && selectedTab == 0 && courses.isNotEmpty()) {
                val fabInteractionSource = remember { MutableInteractionSource() }
                FloatingActionButton(
                    onClick = {
                        haptics.tick()
                        showAddDialog = true
                    },
                    shape = CircleShape,
                    interactionSource = fabInteractionSource,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .size(48.dp)
                        .padding(bottom = bottomBarInset)
                        .testTag("add_schedule_fab")
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "Add class",
                        modifier = Modifier.expressiveIconTap(
                            type = IconAnimationType.CLOCK_TICK,
                            interactionSource = fabInteractionSource
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        val context = LocalContext.current
        val cs = MaterialTheme.colorScheme
        val density = LocalDensity.current
        var topOverlayHeightDp by remember { mutableStateOf(64.dp) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(
                    if (!isEmbeddedInHome) {
                        Modifier
                            .consumeWindowInsets(innerPadding)
                            .imePadding()
                    } else {
                        Modifier
                    }
                )
        ) {
            if (selectedTab == 0) {
                InAppTimetableTab(
                    listState = listState,
                    selectedDay = selectedDay,
                    onSelectDay = { selectedDay = it },
                    courses = courses,
                    coursesById = coursesById,
                    daySlots = daySlots,
                    hasAnySchedules = schedules.isNotEmpty(),
                    includeSunday = hasSundaySwap,
                    use24Hour = preferences.use24HourFormat,
                    isReadOnly = isReadOnly,
                    topContentPadding = topOverlayHeightDp + 8.dp,
                    bottomBarInset = bottomBarInset,
                    onEditSlot = { if (!isReadOnly) editingSchedule = it },
                    onOpenAiImport = onOpenAiImport
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topOverlayHeightDp)
                ) {
                    OfflinePdfViewerTab(
                        pdfFile = pdfFile,
                        pdfVersion = pdfVersion,
                        imageFile = imageFile,
                        imageVersion = imageVersion,
                        isReadOnly = isReadOnly,
                        onPickPdf = { pdfLauncher.launch(arrayOf("application/pdf")) },
                        onRemovePdf = onRemovePdf,
                        onPickImage = { imageLauncher.launch(arrayOf("image/jpeg", "image/png")) },
                        onRemoveImage = onRemoveImage
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                cs.background,
                                cs.background.copy(alpha = 0.90f),
                                Color.Transparent
                            )
                        )
                    )
                    .onSizeChanged { size ->
                        val measured = with(density) { size.height.toDp() }
                        if (measured > 0.dp) topOverlayHeightDp = measured
                    }
                    .padding(top = 8.dp, bottom = 10.dp)
            ) {
                if (isReadOnly && !isEmbeddedInHome) {
                    ArchivedSemesterBanner(
                        onUnlock = onUnlockArchived,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExpressiveSegmentedPillGroup(
                        items = listOf("In-App Timetable", "Timetable PDF"),
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it },
                        testTags = listOf("timetable_tab_grid", "timetable_tab_pdf"),
                        showCheckmarkOnSelected = false,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isReadOnly && selectedTab == 0) {
                        FilledTonalIconButton(
                            onClick = {
                                haptics.tick()
                                onOpenAiImport()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .onGloballyPositioned { coords ->
                                    aiImportButtonRectInRoot = coords.boundsInRoot()
                                }
                                .testTag("timetable_ai_import_pill")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "AI Import",
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        }

        AnimatedVisibility(
            visible = showAiImportTutorial,
            enter = fadeIn(tween(240, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(180, easing = FastOutSlowInEasing))
        ) {
            aiImportButtonRectInRoot?.let { btnRect ->
                AiImportSpotlightTutorialOverlay(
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
                        onMarkAiImportTutorialSeen()
                    },
                    onFinish = {
                        haptics.confirm()
                        onMarkAiImportTutorialSeen()
                    },
                    onTapHighlightedButton = {
                        haptics.confirm()
                        onMarkAiImportTutorialSeen()
                        onOpenAiImport()
                    }
                )
            }
        }
    }
}

@Composable
private fun InAppTimetableTab(
    listState: LazyListState,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    courses: List<CourseEntity>,
    coursesById: Map<Long, CourseEntity>,
    daySlots: List<ClassScheduleEntity>,
    hasAnySchedules: Boolean,
    includeSunday: Boolean,
    use24Hour: Boolean,
    isReadOnly: Boolean,
    topContentPadding: Dp = 12.dp,
    bottomBarInset: Dp = 0.dp,
    onEditSlot: (ClassScheduleEntity) -> Unit,
    onOpenAiImport: () -> Unit = {}
) {
    val ext = LocalUniDeckColors.current
    val visibleDays = remember(includeSunday) {
        if (includeSunday) TIMETABLE_DAYS + (7 to "Sun") else TIMETABLE_DAYS
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topContentPadding,
            bottom = 96.dp + bottomBarInset
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "day_pills", contentType = "day_pills") {
            val haptics = rememberUniDeckHaptics()
            val cs = MaterialTheme.colorScheme
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.excludeFromDragBack("timetable_day_pills")
            ) {
                items(
                    items = visibleDays,
                    key = { it.first },
                    contentType = { "day_chip" }
                ) { (dayInt, label) ->
                    val selected = selectedDay == dayInt
                    val pillCorner by animateDpAsState(
                        targetValue = if (selected) 20.dp else 12.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "dayPillCorner_$dayInt"
                    )
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) cs.primary else cs.surfaceContainerHigh,
                        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
                        label = "dayPillBg_$dayInt"
                    )
                    val pillFg by animateColorAsState(
                        targetValue = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
                        label = "dayPillFg_$dayInt"
                    )
                    val pillShape = RoundedCornerShape(pillCorner.coerceAtLeast(0.dp))
                    Surface(
                        shape = pillShape,
                        color = pillBg,
                        modifier = Modifier
                            .height(40.dp)
                            .clip(pillShape)
                            .clickable {
                                haptics.tick()
                                onSelectDay(dayInt)
                            }
                            .testTag("timetable_day_$dayInt")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
                                ),
                                color = pillFg,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (!isReadOnly && !hasAnySchedules) {
            item(key = "ai_empty_setup_card", contentType = "ai_setup_card") {
                val cs = MaterialTheme.colorScheme
                val haptics = rememberUniDeckHaptics()
                Surface(
                    shape = UniformCardShape,
                    color = cs.primaryContainer.copy(alpha = 0.36f),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(UniformCardShape)
                        .clickable {
                            haptics.tick()
                            onOpenAiImport()
                        }
                        .testTag("timetable_empty_ai_setup_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = cs.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = cs.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Set up in seconds with AI",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = cs.onSurface
                            )
                            Text(
                                text = "Copy a prompt, attach your timetable photo/PDF in any AI, and paste the JSON back.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (courses.isEmpty()) {
            item(key = "no_courses_timetable", contentType = "empty_card") {
                Surface(
                    shape = UniformCardShape,
                    color = ext.cardSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Add at least one course in the Attendance tab first, then schedule your Mon–Sat classes here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else if (daySlots.isEmpty()) {
            item(key = "no_slots_day", contentType = "empty_card") {
                Surface(
                    shape = UniformCardShape,
                    color = ext.cardSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No classes scheduled on this day. Tap + Add class to build your weekly grid.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            itemsIndexed(
                items = daySlots,
                key = { _, slot -> slot.id },
                contentType = { _, _ -> "timetable_slot" }
            ) { idx, slot ->
                val cs = MaterialTheme.colorScheme
                val course = coursesById[slot.courseId]
                val onSlotClick = remember(slot, isReadOnly, onEditSlot) {
                    if (isReadOnly) null else { { onEditSlot(slot) } }
                }
                val startFormatted = remember(slot.startTime, use24Hour) {
                    AcademicCalculator.formatMinutes(slot.startTime, use24Hour)
                }
                val endFormatted = remember(slot.endTime, use24Hour) {
                    AcademicCalculator.formatMinutes(slot.endTime, use24Hour)
                }
                val startParts = remember(startFormatted, use24Hour) {
                    if (use24Hour) startFormatted to "" else {
                        val split = startFormatted.split(" ", limit = 2)
                        (split.firstOrNull().orEmpty()) to (split.getOrNull(1).orEmpty())
                    }
                }
                val roomText = remember(slot.roomNumber) {
                    slot.roomNumber.takeIf { it.isNotBlank() }?.let { "Room $it" }
                }
                val professorText = remember(slot.instructor, course?.instructor, course?.professorName) {
                    slot.instructor.takeIf { it.isNotBlank() }
                        ?: course?.instructor?.takeIf { it.isNotBlank() }
                        ?: course?.professorName?.takeIf { it.isNotBlank() }
                }
                ExpressiveGroupedCard(
                    index = idx,
                    count = daySlots.size,
                    onClick = onSlotClick
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Expressive Time Block with bold condensed/tabular start numerals & crisp AM/PM badge
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cs.primaryContainer,
                            modifier = Modifier.width(96.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = startParts.first,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 20.sp,
                                            lineHeight = 22.sp,
                                            letterSpacing = (-0.6).sp,
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = cs.onPrimaryContainer,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    if (startParts.second.isNotEmpty()) {
                                        Text(
                                            text = startParts.second,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.sp
                                            ),
                                            color = cs.primary,
                                            modifier = Modifier.padding(bottom = 2.dp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                Text(
                                    text = "to $endFormatted",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = cs.onPrimaryContainer.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f, fill = false),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = course?.code ?: "COURSE",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = cs.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val shortBadge = course?.shortName?.trim()
                                        ?.takeIf { it.isNotBlank() && !it.equals(course.code, ignoreCase = true) }
                                    if (shortBadge != null) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = cs.tertiaryContainer
                                        ) {
                                            Text(
                                                text = shortBadge,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                ),
                                                color = cs.onTertiaryContainer,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                val showSlotBadge = slot.componentType != ComponentType.LECTURE || slot.weight != 1
                                if (showSlotBadge) {
                                    val badgeText = buildString {
                                        append(
                                            when (slot.componentType) {
                                                ComponentType.LAB -> "Lab"
                                                ComponentType.TUTORIAL -> "Tutorial"
                                                else -> "Lecture"
                                            }
                                        )
                                        if (slot.weight != 1) {
                                            append(" • ${slot.weight}x")
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = cs.secondaryContainer
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.5.sp,
                                                fontFeatureSettings = TABULAR_NUMS
                                            ),
                                            color = cs.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = course?.name ?: "Course",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = cs.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (roomText != null) {
                                Text(
                                    text = roomText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (professorText != null) {
                                Text(
                                    text = professorText,
                                    style = MaterialTheme.typography.bodySmall,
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
    }
}

private object OfficialTimetableBitmapCache {
    private const val MAX_CACHE_BYTES = 20 * 1024 * 1024 // 20 MB cap

    private val cache = object : android.util.LruCache<String, Pair<Int, Bitmap>>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Pair<Int, Bitmap>): Int =
            value.second.allocationByteCount.coerceAtLeast(1)
    }

    fun keyFor(file: File, pageIndex: Int, rotationQuarterTurns: Int): String =
        "${file.absolutePath}:${file.lastModified()}:$pageIndex:${rotationQuarterTurns % 4}"

    fun get(key: String): Pair<Int, Bitmap>? {
        val entry = cache.get(key) ?: return null
        return if (!entry.second.isRecycled) entry else {
            cache.remove(key)
            null
        }
    }

    fun put(key: String, entry: Pair<Int, Bitmap>) {
        if (!entry.second.isRecycled && entry.second.allocationByteCount <= MAX_CACHE_BYTES) {
            cache.put(key, entry)
        }
    }
}

@Composable
private fun OfflinePdfViewerTab(
    pdfFile: File?,
    pdfVersion: Int,
    imageFile: File? = null,
    imageVersion: Int = 0,
    isReadOnly: Boolean,
    onPickPdf: () -> Unit,
    onRemovePdf: () -> Unit,
    onPickImage: () -> Unit = {},
    onRemoveImage: () -> Unit = {}
) {
    val ext = LocalUniDeckColors.current
    val hasPdf = pdfFile != null && pdfFile.exists() && pdfFile.length() > 0L
    val hasImage = imageFile != null && imageFile.exists() && imageFile.length() > 0L

    if (!hasPdf && !hasImage) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = UniformCardShape,
                color = ext.cardSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = MinimalPdfIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Official Timetable",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Import your official semester timetable PDF or image (.jpg, .jpeg, .png). UniDeck saves a private local copy per semester with pinch-to-zoom viewing.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onPickPdf,
                            enabled = !isReadOnly,
                            modifier = Modifier.testTag("import_pdf_button")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import PDF", maxLines = 1, softWrap = false)
                        }
                        FilledTonalButton(
                            onClick = onPickImage,
                            enabled = !isReadOnly,
                            modifier = Modifier.testTag("import_image_button")
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import Image", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
        return
    }

    var viewingImage by remember(hasPdf, hasImage) {
        mutableStateOf(!hasPdf && hasImage)
    }
    val activeFile = if (viewingImage && hasImage) imageFile else pdfFile
    val activeVersion = if (viewingImage && hasImage) imageVersion else pdfVersion
    val isShowingImage = viewingImage && hasImage

    val screenWidthPx = androidx.compose.ui.platform.LocalConfiguration.current.let { cfg ->
        val density = androidx.compose.ui.platform.LocalDensity.current
        with(density) { cfg.screenWidthDp.dp.toPx() }.toInt().coerceAtLeast(720)
    }
    val targetMaxDim = remember(screenWidthPx) {
        (screenWidthPx * 2).coerceIn(1080, 2048)
    }

    var pageIndex by remember(activeFile, activeVersion, isShowingImage) { mutableIntStateOf(0) }
    var rotationQuarterTurns by remember(activeFile, activeVersion, isShowingImage) { mutableIntStateOf(0) }
    val initialCacheEntry = remember(activeFile, pageIndex, rotationQuarterTurns) {
        activeFile?.let { file ->
            OfficialTimetableBitmapCache.get(
                OfficialTimetableBitmapCache.keyFor(file, pageIndex, rotationQuarterTurns)
            )
        }
    }
    var pageCount by remember(activeFile, activeVersion, isShowingImage) {
        mutableIntStateOf(initialCacheEntry?.first ?: 1)
    }
    var renderedBitmap by remember(activeFile, activeVersion, isShowingImage) {
        mutableStateOf(initialCacheEntry?.second)
    }
    var isLoading by remember(activeFile, activeVersion, isShowingImage) {
        mutableStateOf(initialCacheEntry == null)
    }
    var renderError by remember(activeFile, activeVersion, isShowingImage) { mutableStateOf(false) }
    val zoomScope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(PdfZoomMath.MIN_SCALE) }
    val offsetXAnim = remember { Animatable(0f) }
    val offsetYAnim = remember { Animatable(0f) }
    val zoomJobHolder = remember { object { var job: Job? = null } }
    var containerSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }

    fun cancelActiveZoom() {
        zoomJobHolder.job?.cancel()
        zoomJobHolder.job = null
    }

    fun animateZoomTo(target: PdfZoomTransform, durationMillis: Int = 260) {
        cancelActiveZoom()
        zoomJobHolder.job = zoomScope.launch {
            val animSpec = tween<Float>(
                durationMillis = durationMillis,
                easing = FastOutSlowInEasing
            )
            launch { scaleAnim.animateTo(target.scale, animSpec) }
            launch { offsetXAnim.animateTo(target.offsetX, animSpec) }
            launch { offsetYAnim.animateTo(target.offsetY, animSpec) }
        }
    }

    fun snapZoomTo(target: PdfZoomTransform) {
        cancelActiveZoom()
        zoomJobHolder.job = zoomScope.launch {
            scaleAnim.snapTo(target.scale)
            offsetXAnim.snapTo(target.offsetX)
            offsetYAnim.snapTo(target.offsetY)
        }
    }

    fun resetZoomImmediate() {
        snapZoomTo(PdfZoomTransform(scale = PdfZoomMath.MIN_SCALE, offsetX = 0f, offsetY = 0f))
    }

    LaunchedEffect(pageIndex, activeVersion, rotationQuarterTurns, isShowingImage) {
        cancelActiveZoom()
        scaleAnim.snapTo(PdfZoomMath.MIN_SCALE)
        offsetXAnim.snapTo(0f)
        offsetYAnim.snapTo(0f)
    }

    LaunchedEffect(activeFile, activeVersion, pageIndex, rotationQuarterTurns, isShowingImage, targetMaxDim) {
        val targetFile = activeFile ?: return@LaunchedEffect
        val cacheKey = OfficialTimetableBitmapCache.keyFor(targetFile, pageIndex, rotationQuarterTurns)
        val cached = OfficialTimetableBitmapCache.get(cacheKey)
        if (cached != null) {
            pageCount = cached.first
            renderedBitmap = cached.second
            isLoading = false
            renderError = false
            return@LaunchedEffect
        }
        isLoading = true
        renderError = false
        val result = withContext(Dispatchers.IO) {
            if (isShowingImage) {
                try {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(targetFile.absolutePath, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                    var sampleSize = 1
                    while (bounds.outWidth / sampleSize > targetMaxDim || bounds.outHeight / sampleSize > targetMaxDim) {
                        sampleSize *= 2
                    }
                    val rawBmp = try {
                        BitmapFactory.decodeFile(
                            targetFile.absolutePath,
                            BitmapFactory.Options().apply { inSampleSize = sampleSize }
                        )
                    } catch (_: OutOfMemoryError) {
                        BitmapFactory.decodeFile(
                            targetFile.absolutePath,
                            BitmapFactory.Options().apply { inSampleSize = sampleSize * 2 }
                        )
                    } ?: return@withContext null
                    val finalBmp = if (rotationQuarterTurns % 4 != 0) {
                        val matrix = Matrix().apply { postRotate((rotationQuarterTurns % 4) * 90f) }
                        val rotated = Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, matrix, true)
                        if (rotated !== rawBmp) rawBmp.recycle()
                        rotated
                    } else {
                        rawBmp
                    }
                    1 to finalBmp
                } catch (_: Throwable) {
                    null
                }
            } else {
                try {
                    ParcelFileDescriptor.open(targetFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            val count = renderer.pageCount.coerceAtLeast(1)
                            val safePage = pageIndex.coerceIn(0, count - 1)
                            val rawBmp = renderer.openPage(safePage).use { page ->
                                val maxDimF = targetMaxDim.toFloat()
                                val targetScale = (maxDimF / maxOf(page.width, page.height).coerceAtLeast(1)).coerceIn(1.2f, 2.5f)
                                val bmpWidth = (page.width * targetScale).toInt().coerceIn(1, targetMaxDim)
                                val bmpHeight = (page.height * targetScale).toInt().coerceIn(1, targetMaxDim)
                                val bitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
                                bitmap.eraseColor(android.graphics.Color.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmap
                            }
                            val finalBmp = if (rotationQuarterTurns % 4 != 0) {
                                val matrix = Matrix().apply { postRotate((rotationQuarterTurns % 4) * 90f) }
                                val rotated = Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, matrix, true)
                                if (rotated !== rawBmp) {
                                    rawBmp.recycle()
                                }
                                rotated
                            } else {
                                rawBmp
                            }
                            count to finalBmp
                        }
                    }
                } catch (_: Throwable) {
                    null
                }
            }
        }
        isLoading = false
        if (result != null) {
            OfficialTimetableBitmapCache.put(cacheKey, result)
            pageCount = result.first
            renderedBitmap = result.second
            renderError = false
        } else {
            renderError = true
        }
    }

    val bmp = renderedBitmap
    val effectiveAspectRatio = remember(bmp) {
        if (bmp != null && bmp.height > 0) {
            (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.6f, 2.2f)
        } else {
            1.414f
        }
    }

    fun clampOffsetFor(
        candidate: Offset,
        targetScale: Float,
        size: androidx.compose.ui.unit.IntSize,
        bitmap: Bitmap?
    ): Offset {
        if (targetScale <= PdfZoomMath.MIN_SCALE || size.width == 0 || size.height == 0 || bitmap == null || bitmap.height == 0) {
            return Offset.Zero
        }
        val cw = size.width.toFloat()
        val ch = size.height.toFloat()
        val fitScale = minOf(cw / bitmap.width.toFloat(), ch / bitmap.height.toFloat())
        val contentW = bitmap.width.toFloat() * fitScale * targetScale
        val contentH = bitmap.height.toFloat() * fitScale * targetScale
        val maxX = ((contentW - cw) / 2f).coerceAtLeast(0f)
        val maxY = ((contentH - ch) / 2f).coerceAtLeast(0f)
        return Offset(
            x = candidate.x.coerceIn(-maxX, maxX),
            y = candidate.y.coerceIn(-maxY, maxY)
        )
    }

    val latestContainerSize by rememberUpdatedState(containerSize)
    val latestBitmap by rememberUpdatedState(bmp)
    val latestPageCount by rememberUpdatedState(pageCount)
    val latestPageIndex by rememberUpdatedState(pageIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (hasPdf && hasImage) {
            ExpressiveSegmentedPillGroup(
                items = listOf("PDF", "Image (${imageFile.extension.uppercase()})"),
                selectedIndex = if (isShowingImage) 1 else 0,
                onSelect = { viewingImage = it == 1 },
                showCheckmarkOnSelected = false,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (hasPdf && !hasImage && !isReadOnly) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onPickImage,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Add Image (.jpg/.png)", maxLines = 1, softWrap = false)
                }
            }
        } else if (!hasPdf && hasImage && !isReadOnly) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onPickPdf,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Add PDF", maxLines = 1, softWrap = false)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = if (isShowingImage) onPickImage else onPickPdf,
                    enabled = !isReadOnly,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(40.dp)
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Replace", maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = if (isShowingImage) onRemoveImage else onRemovePdf,
                    enabled = !isReadOnly,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(40.dp)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Remove", maxLines = 1, softWrap = false)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        rotationQuarterTurns = (rotationQuarterTurns + 1) % 4
                        resetZoomImmediate()
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Filled.RotateRight, contentDescription = if (isShowingImage) "Rotate image" else "Rotate PDF")
                }
                if (scaleAnim.value > PdfZoomMath.ZOOM_RESET_THRESHOLD || rotationQuarterTurns != 0) {
                    FilledTonalButton(
                        onClick = {
                            resetZoomImmediate()
                            rotationQuarterTurns = 0
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = "Reset view",
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Reset",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        if (pageCount > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { if (pageIndex > 0) pageIndex-- },
                    enabled = pageIndex > 0
                ) { Text("Prev Page") }
                Text(
                    text = "Page ${pageIndex + 1} / $pageCount",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TABULAR_NUMS)
                )
                TextButton(
                    onClick = { if (pageIndex < pageCount - 1) pageIndex++ },
                    enabled = pageIndex < pageCount - 1
                ) { Text("Next Page") }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .aspectRatio(effectiveAspectRatio)
                .heightIn(max = 520.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White)
                .excludeFromDragBack("timetable_pdf_viewer")
                .onSizeChanged { containerSize = it }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { tapOffset ->
                            val size = latestContainerSize
                            val rawTarget = PdfZoomMath.computeDoubleTapTarget(
                                currentScale = scaleAnim.value,
                                tapX = tapOffset.x,
                                tapY = tapOffset.y,
                                containerWidth = size.width.toFloat(),
                                containerHeight = size.height.toFloat()
                            )
                            val clampedTargetOffset = if (rawTarget.scale > PdfZoomMath.MIN_SCALE) {
                                clampOffsetFor(
                                    Offset(rawTarget.offsetX, rawTarget.offsetY),
                                    rawTarget.scale,
                                    size,
                                    latestBitmap
                                )
                            } else {
                                Offset.Zero
                            }
                            animateZoomTo(
                                PdfZoomTransform(
                                    scale = rawTarget.scale,
                                    offsetX = clampedTargetOffset.x,
                                    offsetY = clampedTargetOffset.y
                                ),
                                durationMillis = 260
                            )
                        }
                    )
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var swipeAccumX = 0f
                        var didPinchInGesture = false
                        var didZoomOrPan = false
                        do {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val isMultiTouch = pressedCount > 1 || event.changes.size > 1
                            val isPinching = isMultiTouch || abs(zoomChange - 1f) > 0.01f

                            if (isPinching || didPinchInGesture || scaleAnim.value > PdfZoomMath.ZOOM_RESET_THRESHOLD) {
                                if (isPinching) {
                                    didPinchInGesture = true
                                }
                                didZoomOrPan = true
                                cancelActiveZoom()
                                val newScale = (scaleAnim.value * zoomChange)
                                    .coerceIn(PdfZoomMath.MIN_SCALE, PdfZoomMath.MAX_SCALE)
                                val newOffset = if (newScale > PdfZoomMath.MIN_SCALE) {
                                    clampOffsetFor(
                                        Offset(offsetXAnim.value + panChange.x, offsetYAnim.value + panChange.y),
                                        newScale,
                                        latestContainerSize,
                                        latestBitmap
                                    )
                                } else {
                                    Offset.Zero
                                }
                                snapZoomTo(
                                    PdfZoomTransform(
                                        scale = newScale,
                                        offsetX = newOffset.x,
                                        offsetY = newOffset.y
                                    )
                                )
                                event.changes.forEach { it.consume() }
                            } else if (abs(panChange.x) > 0f) {
                                swipeAccumX += panChange.x
                                // Consume horizontal drags so outer HorizontalPager never jumps to Scores
                                if (abs(panChange.x) >= abs(panChange.y)) {
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        if (didPinchInGesture &&
                            scaleAnim.value > PdfZoomMath.MIN_SCALE &&
                            PdfZoomMath.shouldSettleToFit(scaleAnim.value)
                        ) {
                            animateZoomTo(
                                PdfZoomTransform(
                                    scale = PdfZoomMath.MIN_SCALE,
                                    offsetX = 0f,
                                    offsetY = 0f
                                ),
                                durationMillis = 200
                            )
                        } else if (!didZoomOrPan && scaleAnim.value <= 1.01f && latestPageCount > 1) {
                            val thresholdPx = 90f
                            val currentPage = latestPageIndex
                            if (swipeAccumX < -thresholdPx && currentPage < latestPageCount - 1) {
                                pageIndex = currentPage + 1
                            } else if (swipeAccumX > thresholdPx && currentPage > 0) {
                                pageIndex = currentPage - 1
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            when {
                bmp != null -> {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = if (isShowingImage) "Timetable Image" else "Timetable PDF Page ${pageIndex + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scaleAnim.value
                                scaleY = scaleAnim.value
                                translationX = offsetXAnim.value
                                translationY = offsetYAnim.value
                            }
                    )
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 3.dp
                        )
                    }
                }
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(32.dp),
                        strokeWidth = 3.dp
                    )
                }
                renderError -> {
                    Text(
                        text = "Unable to render PDF page",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.DarkGray
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleEditorDialog(
    initial: ClassScheduleEntity?,
    defaultDay: Int,
    semesterId: Long,
    courses: List<CourseEntity>,
    savedProfessors: List<String>,
    use24Hour: Boolean,
    onDismiss: () -> Unit,
    onSave: (ClassScheduleEntity, String) -> Unit,
    onDelete: (() -> Unit)?
) {
    val activeSemesterCourses = remember(courses, semesterId) {
        courses.filter { it.semesterId == semesterId }
    }
    val initialCourseId = initial?.courseId ?: activeSemesterCourses.firstOrNull()?.id ?: 0L
    var selectedCourseId by remember(initial, activeSemesterCourses) {
        mutableStateOf(initialCourseId)
    }
    var courseMenuExpanded by remember { mutableStateOf(false) }
    var professor by remember(initial, courses) {
        mutableStateOf(
            initial?.instructor?.takeIf { it.isNotBlank() }
                ?: courses.firstOrNull { it.id == initialCourseId }?.let { c ->
                    c.instructor.ifBlank { c.professorName }
                }
                ?: ""
        )
    }
    var dayOfWeek by remember(initial, defaultDay) { mutableIntStateOf(initial?.dayOfWeek ?: defaultDay) }
    var startMinutes by remember(initial) { mutableIntStateOf(initial?.startTime ?: 540) } // 9:00 AM
    var endMinutes by remember(initial) { mutableIntStateOf(initial?.endTime ?: 590) } // 9:50 AM (50m default)
    var room by remember(initial) { mutableStateOf(initial?.roomNumber ?: "") }
    var componentType by remember(initial) { mutableStateOf(initial?.componentType ?: ComponentType.LECTURE) }
    var weight by remember(initial) { mutableIntStateOf(initial?.weight ?: 1) }
    var pickingStartTime by remember { mutableStateOf(false) }
    var pickingEndTime by remember { mutableStateOf(false) }
    val haptics = rememberUniDeckHaptics()

    val currentDuration = (endMinutes - startMinutes).coerceAtLeast(0)

    if (pickingStartTime) {
        UniDeckTimePickerDialog(
            title = "Select Start Time",
            initialMinutes = startMinutes,
            is24Hour = use24Hour,
            onDismiss = { pickingStartTime = false },
            onConfirm = { picked ->
                startMinutes = picked
                if (endMinutes < picked) {
                    endMinutes = (picked + 50).coerceAtMost(1439)
                }
                pickingStartTime = false
            }
        )
    }

    if (pickingEndTime) {
        UniDeckTimePickerDialog(
            title = "Select End Time",
            initialMinutes = endMinutes,
            is24Hour = use24Hour,
            referenceStartMinutes = startMinutes,
            onDismiss = { pickingEndTime = false },
            onConfirm = { picked ->
                endMinutes = if (picked < startMinutes) {
                    startMinutes
                } else {
                    picked
                }
                pickingEndTime = false
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add Timetable Slot" else "Edit Timetable Slot",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val hasCourses = activeSemesterCourses.isNotEmpty()
                val selectedCourse = activeSemesterCourses.firstOrNull { it.id == selectedCourseId }
                    ?: courses.firstOrNull { it.id == selectedCourseId }
                val courseDisplayText = if (!hasCourses) {
                    "No courses in this semester"
                } else {
                    selectedCourse?.name.orEmpty()
                }

                Text("Course", style = MaterialTheme.typography.labelLarge)
                ExposedDropdownMenuBox(
                    expanded = courseMenuExpanded && hasCourses,
                    onExpandedChange = { shouldExpand ->
                        if (hasCourses) {
                            courseMenuExpanded = shouldExpand
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = courseDisplayText,
                        onValueChange = {},
                        readOnly = true,
                        enabled = hasCourses,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        supportingText = if (hasCourses && selectedCourse != null && selectedCourse.code.isNotBlank()) {
                            {
                                Text(
                                    text = selectedCourse.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            null
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(
                                expanded = courseMenuExpanded && hasCourses
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = hasCourses)
                            .testTag("schedule_course_dropdown")
                    )

                    ExposedDropdownMenu(
                        expanded = courseMenuExpanded && hasCourses,
                        onDismissRequest = { courseMenuExpanded = false },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 0.dp,
                        shadowElevation = 4.dp,
                        modifier = Modifier.heightIn(max = 260.dp)
                    ) {
                        activeSemesterCourses.forEach { course ->
                            val isSelected = course.id == selectedCourseId
                            DropdownMenuItem(
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = course.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (course.code.isNotBlank()) {
                                            Text(
                                                text = course.code,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    selectedCourseId = course.id
                                    professor = course.instructor.ifBlank { course.professorName }
                                    courseMenuExpanded = false
                                },
                                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                modifier = Modifier
                                    .background(
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .testTag("schedule_course_option_${course.id}")
                            )
                        }
                    }
                }

                Text("Day", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DIALOG_DAYS.forEach { (d, lbl) ->
                        val selected = dayOfWeek == d
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { dayOfWeek = d }
                                .testTag("dialog_day_$d")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Material You Start & End Time Picker Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimePickerPill(
                        label = "Start",
                        formattedTime = AcademicCalculator.formatMinutes(startMinutes, use24Hour),
                        onClick = { pickingStartTime = true },
                        modifier = Modifier.weight(1f),
                        testTagName = "schedule_start_time_pill"
                    )
                    TimePickerPill(
                        label = "End",
                        formattedTime = AcademicCalculator.formatMinutes(endMinutes, use24Hour),
                        onClick = { pickingEndTime = true },
                        modifier = Modifier.weight(1f),
                        testTagName = "schedule_end_time_pill"
                    )
                }

                // Discrete Duration Slider synced with Start & End
                ExpressiveDurationSliderSection(
                    durationMinutes = currentDuration,
                    onDurationChange = { newMinutes ->
                        if (newMinutes != currentDuration) {
                            haptics.tick()
                        }
                        endMinutes = (startMinutes + newMinutes).coerceAtMost(1439)
                    },
                    onQuickSelect = { presetMinutes ->
                        haptics.tick()
                        endMinutes = (startMinutes + presetMinutes).coerceAtMost(1439)
                    }
                )

                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Room / Lab Number") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                )

                ProfessorAutocompleteField(
                    value = professor,
                    onValueChange = { professor = it },
                    savedProfessors = savedProfessors,
                    label = "Professor (Optional)",
                    testTagName = "schedule_professor_input"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ComponentType.all.forEach { comp ->
                        val shortLabel = when (comp) {
                            ComponentType.LAB -> "Lab"
                            ComponentType.TUTORIAL -> "Tut"
                            else -> "Lec"
                        }
                        FilterChip(
                            selected = componentType == comp,
                            onClick = { componentType = comp },
                            label = {
                                Text(
                                    text = shortLabel,
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Weight",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 2, 3).forEach { w ->
                            FilterChip(
                                selected = weight == w,
                                onClick = { weight = w },
                                label = {
                                    Text(
                                        text = "${w}x",
                                        maxLines = 1,
                                        softWrap = false,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Delete Slot", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedCourseId != 0L) {
                        val entity = (initial ?: ClassScheduleEntity(
                            courseId = selectedCourseId,
                            semesterId = semesterId,
                            dayOfWeek = dayOfWeek,
                            startTime = startMinutes,
                            endTime = endMinutes
                        )).copy(
                            courseId = selectedCourseId,
                            dayOfWeek = dayOfWeek,
                            startTime = startMinutes,
                            endTime = endMinutes.coerceAtLeast(startMinutes),
                            roomNumber = room.trim(),
                            componentType = componentType,
                            weight = weight
                        )
                        onSave(entity, professor)
                    }
                },
                enabled = selectedCourseId != 0L,
                modifier = Modifier.testTag("save_schedule_button")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpressiveDurationSliderSection(
    durationMinutes: Int,
    onDurationChange: (Int) -> Unit,
    onQuickSelect: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val durationStops = listOf(30, 45, 50, 60, 90, 120, 180)
    val nearestIndex = remember(durationMinutes) {
        durationStops.indices.minByOrNull { idx ->
            kotlin.math.abs(durationStops[idx] - durationMinutes)
        } ?: 2
    }
    val sliderValue = nearestIndex.toFloat()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Duration",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                Surface(
                    shape = CircleShape,
                    color = cs.primaryContainer
                ) {
                    Text(
                        text = "$durationMinutes min",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = cs.onPrimaryContainer,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                            .testTag("schedule_duration_badge")
                    )
                }
            }

            Slider(
                value = sliderValue,
                onValueChange = { raw ->
                    val idx = raw.roundToInt().coerceIn(0, durationStops.lastIndex)
                    onDurationChange(durationStops[idx])
                },
                valueRange = 0f..durationStops.lastIndex.toFloat(),
                steps = durationStops.size - 2,
                colors = SliderDefaults.colors(
                    thumbColor = cs.primary,
                    activeTrackColor = cs.primary,
                    inactiveTrackColor = cs.surfaceContainerHighest
                ),
                thumb = {
                    Box(
                        modifier = Modifier
                            .width(5.dp)
                            .height(28.dp)
                            .clip(CircleShape)
                            .background(cs.primary)
                    )
                },
                track = { sliderState ->
                    val fraction = ((sliderState.value - sliderState.valueRange.start) /
                        (sliderState.valueRange.endInclusive - sliderState.valueRange.start))
                        .coerceIn(0f, 1f)
                    val activeColor = cs.primary
                    val inactiveColor = cs.surfaceContainerHighest
                    val activeTickColor = cs.onPrimary.copy(alpha = 0.65f)
                    val inactiveTickColor = cs.onSurfaceVariant.copy(alpha = 0.45f)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                    ) {
                        val trackHeight = size.height
                        val cornerRadius = trackHeight / 2f
                        val thumbGap = 6.dp.toPx()
                        val thumbX = size.width * fraction

                        val activeEnd = (thumbX - thumbGap).coerceAtLeast(0f)
                        if (activeEnd > 2f) {
                            drawRoundRect(
                                color = activeColor,
                                topLeft = Offset.Zero,
                                size = androidx.compose.ui.geometry.Size(activeEnd, trackHeight),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius, cornerRadius)
                            )
                        }

                        val inactiveStart = (thumbX + thumbGap).coerceAtMost(size.width)
                        val inactiveWidth = (size.width - inactiveStart).coerceAtLeast(0f)
                        if (inactiveWidth > 2f) {
                            drawRoundRect(
                                color = inactiveColor,
                                topLeft = Offset(inactiveStart, 0f),
                                size = androidx.compose.ui.geometry.Size(inactiveWidth, trackHeight),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius, cornerRadius)
                            )
                        }

                        val dotRadius = 2.dp.toPx()
                        val lastIdx = durationStops.lastIndex.toFloat()
                        for (i in durationStops.indices) {
                            val stop = i / lastIdx
                            val x = (size.width * stop).coerceIn(dotRadius + 4f, size.width - dotRadius - 4f)
                            if (kotlin.math.abs(x - thumbX) > thumbGap + dotRadius) {
                                drawCircle(
                                    color = if (stop < fraction) activeTickColor else inactiveTickColor,
                                    radius = dotRadius,
                                    center = Offset(x, trackHeight / 2f)
                                )
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .excludeFromDragBack("timetable_duration_slider")
                    .testTag("schedule_duration_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                durationStops.forEach { stop ->
                    val isSelected = durationMinutes == stop
                    val label = if (stop >= 120 && stop % 60 == 0) {
                        "${stop / 60}h"
                    } else {
                        "${stop}m"
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = if (isSelected) cs.primary else cs.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onQuickSelect(stop) }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("schedule_duration_preset_$stop")
                    )
                }
            }
        }
    }
}

internal fun shareTimetableImage(
    context: Context,
    semesterName: String,
    schedules: List<ClassScheduleEntity>,
    coursesById: Map<Long, CourseEntity>,
    use24Hour: Boolean,
    bgColor: Int,
    cardColor: Int,
    accentColor: Int,
    onAccentColor: Int,
    textColor: Int,
    subTextColor: Int
) {
    val activeDays = TIMETABLE_DAYS.filter { (dow, _) -> schedules.any { it.dayOfWeek == dow } }
        .ifEmpty { TIMETABLE_DAYS }
    val maxSlots = activeDays.maxOfOrNull { (dow, _) -> schedules.count { it.dayOfWeek == dow } } ?: 1
    val width = 1200
    val headerH = 120
    val colPad = 24
    val rowH = 84
    val height = (headerH + 72 + maxSlots.coerceAtLeast(1) * rowH + 40).coerceAtLeast(420)

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(bgColor)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = 42f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = subTextColor
        textSize = 24f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = cardColor
        style = Paint.Style.FILL
    }
    val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        style = Paint.Style.FILL
    }
    val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = onAccentColor
        textSize = 24f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val cellTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = 22f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val cellSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = subTextColor
        textSize = 18f
    }

    canvas.drawText("UniDeck • $semesterName Timetable", 32f, 64f, titlePaint)
    canvas.drawText("Weekly Class Schedule", 32f, 98f, subPaint)

    val colWidth = (width - colPad * 2f) / activeDays.size.coerceAtLeast(1)
    activeDays.forEachIndexed { colIdx, (dow, dayName) ->
        val x = colPad + colIdx * colWidth + 6f
        val w = colWidth - 12f
        canvas.drawRoundRect(RectF(x, headerH.toFloat(), x + w, headerH + 46f), 16f, 16f, pillPaint)
        canvas.drawText(dayName, x + 16f, headerH + 32f, pillTextPaint)

        val daySlots = schedules.filter { it.dayOfWeek == dow }.sortedBy { it.startTime }
        daySlots.forEachIndexed { rowIdx, slot ->
            val y = headerH + 60f + rowIdx * rowH
            canvas.drawRoundRect(RectF(x, y, x + w, y + rowH - 10f), 16f, 16f, cardPaint)
            val code = coursesById[slot.courseId]?.code?.ifBlank { coursesById[slot.courseId]?.name } ?: "Class"
            val timeStr = AcademicCalculator.formatMinutes(slot.startTime, use24Hour)
            canvas.drawText(code.take(12), x + 14f, y + 32f, cellTitlePaint)
            canvas.drawText(timeStr, x + 14f, y + 58f, cellSubPaint)
        }
    }

    runCatching {
        val dir = File(context.cacheDir, "shared_timetables").apply { mkdirs() }
        val outFile = File(dir, "unideck_timetable.png")
        outFile.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Export Timetable Image"))
    }
}

@Composable
private fun AiImportSpotlightTutorialOverlay(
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

        // Crisp S-curved ("curly") Material You pointer arrow from tooltip card up to the highlighted "AI Import" button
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

        // Highlighted "AI Import" button spotlight halo + crisp unblurred replica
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

        Surface(
            shape = CircleShape,
            color = cs.primaryContainer,
            modifier = Modifier
                .offset {
                    IntOffset(
                        buttonRectInLocal.left.roundToInt(),
                        buttonRectInLocal.top.roundToInt()
                    )
                }
                .size(width = btnWidthDp, height = btnHeightDp)
                .clip(CircleShape)
                .clickable(onClick = onTapHighlightedButton)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "AI Import",
                    tint = cs.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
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
                    .testTag("ai_import_tutorial_card")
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
                            text = if (step == 0) "Instant Timetable Setup" else "100% Offline, Zero Typing",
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
                        label = "aiImportTutorialCopy"
                    ) { currentStep ->
                        Text(
                            text = if (currentStep == 0) {
                                "Skip manual entry. Tap AI Import to copy a ready-made prompt for Gemini or ChatGPT."
                            } else {
                                "Attach your timetable photo or PDF in any AI app, paste the JSON back here, and your whole semester sets up in seconds."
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
                            modifier = Modifier.testTag("ai_import_tutorial_skip")
                        ) {
                            Text("Skip")
                        }
                        Button(
                            onClick = if (step == 0) onNext else onFinish,
                            shape = CircleShape,
                            modifier = Modifier.testTag(
                                if (step == 0) "ai_import_tutorial_next" else "ai_import_tutorial_got_it"
                            )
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
