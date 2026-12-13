package com.unideck.app.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.HolidaySpan
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.displayShortName
import com.unideck.app.data.local.formatDateRange
import com.unideck.app.data.prefs.AcademicMilestoneItem
import com.unideck.app.data.prefs.AcademicNoteItem
import com.unideck.app.data.prefs.AcademicTaskItem
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.notifications.BirthdayNotificationScheduler
import com.unideck.app.ui.AttendanceUiProjection
import com.unideck.app.ui.components.AnimalCompanionView
import com.unideck.app.ui.components.AttendancePillOrder
import com.unideck.app.ui.components.CircularAttendanceRing
import com.unideck.app.ui.components.ClassNoteBottomSheet
import com.unideck.app.ui.components.DailyClassTimelineRow
import com.unideck.app.ui.components.DailyTimelineItem
import com.unideck.app.ui.components.ExamCountdownChip
import com.unideck.app.ui.components.ExamDateBottomSheet
import com.unideck.app.ui.components.ExamDayBannerCard
import com.unideck.app.ui.components.ExpressiveConnectedButtonGroup
import com.unideck.app.ui.components.ExpressiveFabMenu
import com.unideck.app.ui.components.ExpressiveFabMenuItem
import com.unideck.app.ui.components.ExpressiveGroupedCard
import com.unideck.app.ui.components.HeroTintCard
import com.unideck.app.ui.components.HolidayVacationBottomSheet
import com.unideck.app.ui.components.IconAnimationType
import com.unideck.app.ui.components.LocalTabActive
import com.unideck.app.ui.components.NoClassesEmptyState
import com.unideck.app.ui.components.ProfessorAutocompleteField
import com.unideck.app.ui.components.SemesterCompleteBanner
import com.unideck.app.ui.components.SemesterCompleteConfettiOverlay
import com.unideck.app.ui.components.TimePickerPill
import com.unideck.app.ui.components.OptionalDatePickerRow
import com.unideck.app.ui.components.UniDeckDatePickerDialog
import com.unideck.app.ui.components.UniDeckTimePickerDialog
import com.unideck.app.ui.components.attendanceActiveColors
import com.unideck.app.ui.components.attendanceStatusTooltipLabel
import com.unideck.app.ui.components.expressiveIconTap
import com.unideck.app.ui.components.healthColor
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val DAY_LABEL_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")
private val MONTH_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM")
private val CALENDAR_DAY_HEADERS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
private val HUB_NOTE_CATEGORIES = listOf("Assignments", "Exam", "Faculty", "Pinned")

private val MASCOT_NOTIFICATION_NUDGE_MESSAGES = listOf(
    "Psst — class reminders are off! Turn them on so you don't miss attendance.",
    "Still no alerts? Let me ping you 10m before class!",
    "Don't risk a bunk slip-up — enable notifications.",
    "Alerts are muted right now — tap Enable so I can keep you on track!"
)

private object MascotNudgeSessionState {
    var dismissedForSession: Boolean = false
    var deniedInSession: Boolean = false
    var resolvedMessageIndexForSession: Int? = null

    fun nextMessageIndex(context: Context): Int {
        resolvedMessageIndexForSession?.let { return it }
        val prefs = context.getSharedPreferences("unideck_nudge_prefs", Context.MODE_PRIVATE)
        val current = prefs.getInt("notif_nudge_index", 0)
        val idx = ((current % MASCOT_NOTIFICATION_NUDGE_MESSAGES.size) + MASCOT_NOTIFICATION_NUDGE_MESSAGES.size) %
            MASCOT_NOTIFICATION_NUDGE_MESSAGES.size
        prefs.edit().putInt("notif_nudge_index", idx + 1).apply()
        resolvedMessageIndexForSession = idx
        return idx
    }
}

private fun areAppNotificationsEnabled(context: Context): Boolean {
    val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
    return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
}

private fun Context.findActivity(): Activity? {
    var cur: Context? = this
    while (cur is ContextWrapper) {
        if (cur is Activity) return cur
        cur = cur.baseContext
    }
    return null
}

private fun openAppNotificationSettingsFromNudge(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        runCatching { context.startActivity(fallback) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    activeSemester: SemesterEntity?,
    courses: List<CourseEntity>,
    projection: AttendanceUiProjection,
    selectedEpochDay: Long,
    selectedSubTab: Int,
    preferences: UserPreferences,
    onSelectSubTab: (Int) -> Unit,
    onSelectDate: (Long) -> Unit,
    onJumpToToday: () -> Unit,
    onMarkJumpToTodayTutorialSeen: () -> Unit = {},
    onMarkScheduledClass: (CourseEntity, Long, String, String) -> Unit,
    onBulkMarkDay: (String, String?) -> Unit,
    onSaveClassNote: (DailyTimelineItem, Long, String) -> Unit,
    onUpdateHolidayName: (String) -> Unit,
    onClearHoliday: () -> Unit,
    onLogManualAttendance: (CourseEntity, String, String) -> Unit,
    onAddExtraClass: (CourseEntity, String, String, Int?, Int?, String) -> Unit = { _, _, _, _, _, _ -> },
    onOpenCourseDetail: (Long) -> Unit,
    onOpenAddCourse: () -> Unit,
    onEditCourse: (CourseEntity) -> Unit,
    onOpenTimetable: () -> Unit,
    onImportBackup: () -> Unit,
    onUpdateNotes: (List<AcademicNoteItem>) -> Unit = {},
    onUpdateTasks: (List<AcademicTaskItem>) -> Unit = {},
    onUpdateMilestones: (List<AcademicMilestoneItem>) -> Unit = {},
    onSaveExamDate: (ExamDateEntity) -> Unit = {},
    onDeleteExamDate: (ExamDateEntity) -> Unit = {},
    birthdayCelebrationPulse: Int = 0,
    onDismissBirthdayBanner: () -> Unit = {},
    semesterCompleteBannerName: String? = null,
    semesterCelebrationPulse: Int = 0,
    onDismissSemesterCompleteBanner: () -> Unit = {},
    schedules: List<com.unideck.app.data.local.ClassScheduleEntity> = emptyList(),
    allLogs: List<com.unideck.app.data.local.AttendanceLogEntity> = emptyList(),
    holidays: List<com.unideck.app.data.local.HolidayEntity> = emptyList(),
    isScreenActive: Boolean = true,
    isReadOnly: Boolean = false,
    onMarkTimelineItem: (DailyTimelineItem, Long, String) -> Unit = { item, epochDay, status ->
        onMarkScheduledClass(item.course, epochDay, item.componentType, status)
    },
    onCreateExtraClass: (CourseEntity, String, Int, Int, String) -> Unit = { _, _, _, _, _ -> },
    onDeleteExtraClass: (DailyTimelineItem) -> Unit = {},
    onSetWeekendDaySwap: (Long, DayOfWeek?) -> Unit = { _, _ -> },
    onSaveHolidayRange: (Long, Long, String) -> Unit = { _, _, _ -> },
    onClearHolidayRange: (Long, Long) -> Unit = { _, _ -> },
    openExtraClassTrigger: Int = 0,
    bottomBarInset: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val selectedDate = remember(selectedEpochDay) { LocalDate.ofEpochDay(selectedEpochDay) }
    var currentDate by remember { mutableStateOf(LocalDate.now()) }
    var currentMinutes by remember {
        mutableIntStateOf(LocalTime.now().let { it.hour * 60 + it.minute })
    }
    val today = currentDate
    var isMonthExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var editingNoteItem by remember { mutableStateOf<DailyTimelineItem?>(null) }
    var showHolidayDialog by remember { mutableStateOf(false) }
    var pendingRemoveHolidaySpan by remember { mutableStateOf<HolidaySpan?>(null) }
    var showExamSheet by remember { mutableStateOf(false) }
    var editingExamDate by remember { mutableStateOf<ExamDateEntity?>(null) }
    var showExtraClassSheet by remember { mutableStateOf(false) }
    var handledExtraClassTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(openExtraClassTrigger, isReadOnly, courses.isNotEmpty()) {
        if (openExtraClassTrigger > handledExtraClassTrigger && !isReadOnly && courses.isNotEmpty()) {
            handledExtraClassTrigger = openExtraClassTrigger
            showExtraClassSheet = true
        }
    }
    var showLeavePlannerDialog by remember { mutableStateOf(false) }
    var fabMenuExpanded by remember { mutableStateOf(false) }
    val haptics = rememberUniDeckHaptics()
    val listState = rememberLazyListState()
    val isScrollingDown = rememberIsScrollingDown(listState = listState, resetKey = selectedSubTab)

    LaunchedEffect(selectedSubTab, isReadOnly) {
        fabMenuExpanded = false
    }
    BackHandler(enabled = fabMenuExpanded) {
        fabMenuExpanded = false
    }

    val logsByDate = projection.logsByDate
    val coursesById = projection.coursesById
    val isWithinSemester = projection.isWithinSemester
    val overallStats = projection.overallStats
    val courseStatsMap = projection.courseStatsMap
    val lowCoursesCount = projection.lowCoursesCount
    val timelineItems = projection.timelineItems
    val unlinkedManualLogs = remember(projection.unlinkedManualLogs) {
        projection.unlinkedManualLogs.filterNot { it.isExtraClass }
    }
    val selectedHoliday = projection.selectedHoliday
    val selectedHolidaySpan = projection.selectedHolidaySpan
    val selectedDayExam = projection.selectedDayExam
    val selectedDayExams = projection.selectedDayExams
    val selectedWeekendSwap = projection.selectedWeekendSwap
    val isWeekendDay = selectedDate.dayOfWeek == DayOfWeek.SATURDAY || selectedDate.dayOfWeek == DayOfWeek.SUNDAY

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateAsState()
    var notificationsEnabled by remember { mutableStateOf(areAppNotificationsEnabled(context)) }
    var nudgeDismissedThisSession by remember { mutableStateOf(MascotNudgeSessionState.dismissedForSession) }
    val nudgeMessage = remember(context) {
        MASCOT_NOTIFICATION_NUDGE_MESSAGES[MascotNudgeSessionState.nextMessageIndex(context)]
    }
    val nudgePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsEnabled = granted && areAppNotificationsEnabled(context)
        if (!granted) {
            MascotNudgeSessionState.deniedInSession = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsEnabled = areAppNotificationsEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val isTimelineVisible = isScreenActive &&
        LocalTabActive.current &&
        selectedSubTab == 0 &&
        lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    LaunchedEffect(isTimelineVisible, selectedDate == currentDate, timelineItems.isNotEmpty()) {
        if (!isTimelineVisible) return@LaunchedEffect
        while (true) {
            val nowDate = LocalDate.now()
            val nowTime = LocalTime.now()
            if (currentDate != nowDate) currentDate = nowDate
            val mins = nowTime.hour * 60 + nowTime.minute
            if (currentMinutes != mins) currentMinutes = mins
            if (selectedDate != nowDate || timelineItems.isEmpty()) break
            val millisUntilNextMinute = ((60 - nowTime.second) * 1000L - (nowTime.nano / 1_000_000L))
                .coerceIn(250L, 60_000L)
            delay(millisUntilNextMinute)
        }
    }

    LaunchedEffect(semesterCelebrationPulse) {
        if (semesterCelebrationPulse > 0) {
            haptics.confirm()
            delay(95L)
            haptics.heavy()
            delay(110L)
            haptics.confirm()
        }
    }

    if (showDatePicker) {
        UniDeckDatePickerDialog(
            initialEpochDay = selectedEpochDay,
            onDismiss = { showDatePicker = false },
            onDateSelected = { pickedEpochDay ->
                onSelectDate(pickedEpochDay)
                showDatePicker = false
            }
        )
    }

    val activeNoteItem = editingNoteItem
    if (activeNoteItem != null && !isReadOnly) {
        ClassNoteBottomSheet(
            item = activeNoteItem,
            selectedDate = selectedDate,
            onDismiss = { editingNoteItem = null },
            onSaveNote = { newNote ->
                onSaveClassNote(activeNoteItem, selectedEpochDay, newNote)
            },
            onSelectStatus = { status ->
                onMarkTimelineItem(activeNoteItem, selectedEpochDay, status)
            }
        )
    }

    if (showHolidayDialog && !isReadOnly) {
        HolidayVacationBottomSheet(
            selectedDate = selectedDate,
            initialName = selectedHoliday?.name.orEmpty(),
            initialStartEpochDay = selectedHolidaySpan?.startEpochDay ?: selectedEpochDay,
            initialEndEpochDay = selectedHolidaySpan?.endEpochDay ?: selectedEpochDay,
            isEditingExisting = selectedHoliday != null,
            onDismiss = { showHolidayDialog = false },
            onConfirm = { start, end, name ->
                showHolidayDialog = false
                onSaveHolidayRange(start, end, name)
            }
        )
    }

    val removeSpan = pendingRemoveHolidaySpan
    if (removeSpan != null && !isReadOnly) {
        val lo = minOf(removeSpan.startEpochDay, removeSpan.endEpochDay)
        val hi = maxOf(removeSpan.startEpochDay, removeSpan.endEpochDay)
        AlertDialog(
            onDismissRequest = { pendingRemoveHolidaySpan = null },
            title = {
                Text(
                    text = "Remove Vacation / Holiday?",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${removeSpan.name.ifBlank { "Vacation" }} (${removeSpan.formatSpanLabel()}). Choose what to remove:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            haptics.reject()
                            pendingRemoveHolidaySpan = null
                            onClearHoliday()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("remove_holiday_just_this_day")
                    ) {
                        Text(
                            text = "Just this day (${selectedDate.format(DAY_LABEL_FORMATTER)})",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            haptics.reject()
                            pendingRemoveHolidaySpan = null
                            onClearHolidayRange(lo, hi)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("remove_holiday_entire_vacation")
                    ) {
                        Text(
                            text = "Entire vacation (${removeSpan.dayCount} days)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.tick()
                        pendingRemoveHolidaySpan = null
                    }
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showExamSheet && !isReadOnly && activeSemester != null) {
        ExamDateBottomSheet(
            semesterId = activeSemester.id,
            initialDateEpochDay = selectedEpochDay,
            existingExam = editingExamDate,
            courses = courses.filter { it.semesterId == activeSemester.id },
            existingExamDates = projection.examDates,
            onDismiss = {
                showExamSheet = false
                editingExamDate = null
            },
            onSave = { entity ->
                onSaveExamDate(entity)
            },
            onDelete = editingExamDate?.let { existing ->
                { onDeleteExamDate(existing) }
            }
        )
    }

    if (showExtraClassSheet && !isReadOnly && courses.isNotEmpty()) {
        val semesterCourses = remember(courses, activeSemester) {
            if (activeSemester != null) {
                courses.filter { it.semesterId == activeSemester.id }.ifEmpty { courses }
            } else {
                courses
            }
        }
        AddExtraClassBottomSheet(
            courses = semesterCourses,
            selectedDate = selectedDate,
            use24Hour = preferences.use24HourFormat,
            onDismiss = { showExtraClassSheet = false },
            onSave = { course, componentType, startTime, endTime, note ->
                onCreateExtraClass(course, componentType, startTime, endTime, note)
                showExtraClassSheet = false
            }
        )
    }

    val isBirthdayToday = remember(preferences.birthMonth, preferences.birthDay, today) {
        BirthdayNotificationScheduler.isUserBirthday(
            birthMonth = preferences.birthMonth,
            birthDay = preferences.birthDay,
            date = today
        )
    }
    val isBirthdayDismissedThisYear = preferences.dismissedBirthdayYear == today.year
    val showBirthdayBanner = (isBirthdayToday && !isBirthdayDismissedThisYear) || birthdayCelebrationPulse > 0
    val timeGreeting = remember(preferences.userName, preferences.birthMonth, preferences.birthDay, today) {
        BirthdayNotificationScheduler.formatTimeGreeting(
            userName = preferences.userName,
            birthMonth = preferences.birthMonth,
            birthDay = preferences.birthDay
        )
    }

    val isSelectedDateBirthday = remember(preferences.birthMonth, preferences.birthDay, selectedDate) {
        BirthdayNotificationScheduler.isUserBirthday(
            birthMonth = preferences.birthMonth,
            birthDay = preferences.birthDay,
            date = selectedDate
        )
    }
    val emptyStats = remember(preferences.minAttendanceThreshold) {
        AcademicCalculator.computeAttendanceStats(emptyList(), preferences.minAttendanceThreshold)
    }

    val floatingFabHeight = 56.dp
    val floatingFabBottomGap = 16.dp
    val floatingNavBarFallbackHeight = 80.dp
    val fabPlusNavClearance = maxOf(
        floatingNavBarFallbackHeight + floatingFabHeight + floatingFabBottomGap,
        bottomBarInset + floatingFabHeight + floatingFabBottomGap
    )
    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = when {
                    selectedSubTab == 0 && selectedDate != today -> fabPlusNavClearance + 28.dp
                    selectedSubTab == 0 -> fabPlusNavClearance + 16.dp
                    else -> fabPlusNavClearance + 16.dp
                }
            ),
            verticalArrangement = Arrangement.Top
        ) {
            if (semesterCompleteBannerName != null) {
                item(key = "semester_complete_banner", contentType = "semester_complete_banner") {
                    SemesterCompleteBanner(
                        semesterName = semesterCompleteBannerName,
                        onDismiss = onDismissSemesterCompleteBanner,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
            }
            if (showBirthdayBanner) {
                item(key = "birthday_celebration_banner", contentType = "birthday_banner") {
                    val (_, wishBody) = remember(preferences.userName) {
                        BirthdayNotificationScheduler.buildBirthdayMessage(
                            userName = preferences.userName
                        )
                    }
                    val birthdayHeadline = remember(preferences.userName) {
                        val trimmed = preferences.userName.trim()
                        if (trimmed.isNotEmpty()) {
                            "Happy Birthday, $trimmed! \uD83C\uDF89"
                        } else {
                            "Happy Birthday! \uD83C\uDF89"
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .testTag("today_birthday_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cake,
                                        contentDescription = "Birthday wish",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = birthdayHeadline,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = wishBody,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onDismissBirthdayBanner,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("today_birthday_banner_dismiss")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss birthday banner",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if ((!showBirthdayBanner && timeGreeting != null) || projection.upcomingExamCountdown != null) {
                item(key = "today_header_greeting_countdown", contentType = "time_greeting") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 2.dp, top = 0.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!showBirthdayBanner && timeGreeting != null) {
                            Text(
                                text = timeGreeting,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.1).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                                    .testTag("today_time_greeting")
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        ExamCountdownChip(
                            countdown = projection.upcomingExamCountdown,
                            onClick = { exam ->
                                onSelectDate(exam.startDateEpochDay)
                            }
                        )
                    }
                }
            }

            // 1. Expandable Month/Week Strip at Top
            item(key = "calendar_card", contentType = "calendar_card") {
                ExpandableCalendarCard(
                    selectedDate = selectedDate,
                    todayDate = today,
                    isMonthExpanded = isMonthExpanded,
                    logsByDate = logsByDate,
                    examEpochDays = projection.examEpochDays,
                    holidayEpochDays = projection.holidayEpochDays,
                    hasSeenJumpToTodayTutorial = preferences.hasSeenJumpToTodayTutorial,
                    onSelectDate = {
                        haptics.tick()
                        onSelectDate(it.toEpochDay())
                    },
                    onToggleExpand = {
                        haptics.tick()
                        isMonthExpanded = !isMonthExpanded
                    },
                    onJumpToToday = onJumpToToday,
                    onMarkJumpToTodayTutorialSeen = onMarkJumpToTodayTutorialSeen
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            // 2. Material 3 Expressive Connected Pill Button Group: Today | Courses
            item(key = "attendance_subtab_toggle", contentType = "subtab_toggle") {
                ExpressiveConnectedButtonGroup(
                    items = listOf("Today", "Courses"),
                    selectedIndex = selectedSubTab.coerceIn(0, 1),
                    onSelect = onSelectSubTab,
                    testTags = listOf(
                        "attendance_subtab_today",
                        "attendance_subtab_courses"
                    ),
                    modifier = Modifier.testTag("attendance_subtab_row")
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            when (selectedSubTab.coerceIn(0, 1)) {
                0 -> {
                    if (preferences.hasCompletedOnboarding && !notificationsEnabled && !nudgeDismissedThisSession) {
                        item(key = "mascot_notification_nudge", contentType = "mascot_notification_nudge") {
                            MascotNotificationNudgeCard(
                                species = preferences.selectedCompanion,
                                message = nudgeMessage,
                                onEnable = {
                                    haptics.confirm()
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val permGranted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (!permGranted) {
                                            val activity = context.findActivity()
                                            val shouldShowRationale = activity != null &&
                                                ActivityCompat.shouldShowRequestPermissionRationale(
                                                    activity,
                                                    Manifest.permission.POST_NOTIFICATIONS
                                                )
                                            if (MascotNudgeSessionState.deniedInSession && !shouldShowRationale) {
                                                openAppNotificationSettingsFromNudge(context)
                                            } else {
                                                nudgePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        } else {
                                            openAppNotificationSettingsFromNudge(context)
                                        }
                                    } else {
                                        openAppNotificationSettingsFromNudge(context)
                                    }
                                },
                                onLater = {
                                    haptics.tick()
                                    MascotNudgeSessionState.dismissedForSession = true
                                    nudgeDismissedThisSession = true
                                },
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                    }

                    // TODAY VIEW: Outside-semester banner (when classes exist) + Bulk pills + Vertical Time-Rail & Connected Cards
                    if (!isWithinSemester && activeSemester != null && timelineItems.isNotEmpty()) {
                        item(key = "outside_semester_banner", contentType = "outside_semester_banner") {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .testTag("outside_semester_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Outside semester dates (${activeSemester.formatDateRange()})",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (selectedHoliday != null) {
                        item(key = "holiday_banner_${selectedHoliday.id}", contentType = "holiday_banner") {
                            val ext = LocalUniDeckColors.current
                            val holidayTitle = selectedHoliday.name.ifBlank { "Holiday" }
                            val spanLabel = selectedHolidaySpan?.formatSpanLabel()
                            val dayCount = selectedHolidaySpan?.dayCount ?: 1
                            val subtitleText = when {
                                spanLabel != null && dayCount > 1 -> spanLabel
                                spanLabel != null && !isReadOnly -> "$spanLabel • Tap to edit"
                                spanLabel != null -> spanLabel
                                isReadOnly -> "Holiday marked"
                                else -> "Holiday • Tap to edit"
                            }
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = ext.cancelledFill,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .clip(MaterialTheme.shapes.large)
                                    .clickable(enabled = !isReadOnly) {
                                        haptics.tick()
                                        showHolidayDialog = true
                                    }
                                    .testTag("holiday_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(ext.cancelledSelected),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Celebration,
                                            contentDescription = null,
                                            tint = if (ext.cancelledSelected.luminance() > 0.45f) MaterialTheme.colorScheme.onSurface else Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = holidayTitle,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = ext.cancelledContent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = subtitleText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = TABULAR_NUMS
                                            ),
                                            color = ext.cancelledContent.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (!isReadOnly) {
                                        IconButton(
                                            onClick = {
                                                haptics.tick()
                                                showHolidayDialog = true
                                            },
                                            modifier = Modifier
                                                .size(34.dp)
                                                .testTag("holiday_banner_edit")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "Edit holiday",
                                                tint = ext.cancelledContent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                haptics.tick()
                                                val span = selectedHolidaySpan
                                                if (span != null && span.dayCount > 1) {
                                                    pendingRemoveHolidaySpan = span
                                                } else {
                                                    onClearHoliday()
                                                }
                                            },
                                            modifier = Modifier
                                                .size(34.dp)
                                                .testTag("holiday_banner_clear")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Remove holiday",
                                                tint = ext.cancelledContent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (selectedDayExams.isNotEmpty()) {
                        items(
                            items = selectedDayExams,
                            key = { exam -> "exam_day_banner_${exam.id}" },
                            contentType = { "exam_day_banner" }
                        ) { exam ->
                            ExamDayBannerCard(
                                exam = exam,
                                isReadOnly = isReadOnly,
                                onEdit = {
                                    editingExamDate = exam
                                    showExamSheet = true
                                },
                                onRemove = {
                                    onDeleteExamDate(exam)
                                },
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                    }

                    if (isWeekendDay && (selectedWeekendSwap != null || (selectedHoliday == null && selectedDayExams.isEmpty()))) {
                        item(key = "weekend_day_swap_card", contentType = "weekend_day_swap") {
                            WeekendDaySwapCard(
                                selectedDate = selectedDate,
                                selectedSwap = selectedWeekendSwap,
                                isReadOnly = isReadOnly,
                                hasTimelineItems = timelineItems.isNotEmpty(),
                                onSelectSwap = { dow ->
                                    onSetWeekendDaySwap(selectedEpochDay, dow)
                                },
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                    }

                    if (timelineItems.isEmpty()) {
                        if (selectedWeekendSwap == null) {
                            val primaryExam = selectedDayExams.firstOrNull() ?: selectedDayExam
                            val emptyKey: String
                            val emptyTitle: String
                            val emptySubtitle: String
                            val emptySupportLines: List<String>
                            val emptyOutsideSemester: Boolean
                            val emptyModifier: Modifier
                            when {
                                primaryExam != null -> {
                                    emptyKey = "exam_day_empty_${primaryExam.id}"
                                    emptyTitle = primaryExam.label.ifBlank { "Exam Day" }
                                    emptySubtitle = "Regular classes are paused — breathe easy, you've got this!"
                                    emptySupportLines = listOf(
                                        "You've prepared for this — trust yourself!",
                                        "Stay hydrated and take it one question at a time.",
                                        "Rooting for you all the way today!"
                                    )
                                    emptyOutsideSemester = false
                                    emptyModifier = Modifier
                                }
                                selectedHoliday != null -> {
                                    val holidayTitle = selectedHoliday.name.ifBlank { "Holiday" }
                                    emptyKey = "holiday_empty_${selectedHoliday.id}"
                                    emptyTitle = holidayTitle
                                    emptySubtitle = "Happy Holiday! Enjoy your break."
                                    emptySupportLines = listOf(
                                        "Unplug, unwind, and soak up the holiday!",
                                        "Zero lectures today — enjoy every minute.",
                                        "Tap or pet me anytime you need a smile!"
                                    )
                                    emptyOutsideSemester = false
                                    emptyModifier = Modifier
                                }
                                !isWithinSemester || isReadOnly -> {
                                    emptyKey = "outside_semester_empty"
                                    emptyTitle = if (isReadOnly) "Semester complete" else "Semester break"
                                    emptySubtitle = if (activeSemester != null) {
                                        "You earned this breather — rest up and recharge!"
                                    } else {
                                        "Peaceful day ahead — enjoy the calm!"
                                    }
                                    emptySupportLines = listOf(
                                        "Proud of how far you've come — enjoy the break!",
                                        "Good rest is part of great progress.",
                                        "Tap, pet, or drag me around while you relax!"
                                    )
                                    emptyOutsideSemester = true
                                    emptyModifier = Modifier.testTag("outside_semester_banner")
                                }
                                else -> {
                                    emptyKey = "no_classes_today"
                                    emptyTitle = if (selectedDate == today) {
                                        "No classes today"
                                    } else {
                                        "No classes on ${selectedDate.format(DAY_LABEL_FORMATTER)}"
                                    }
                                    emptySubtitle = if (selectedDate == today) {
                                        "No classes today — rest up and recharge!"
                                    } else {
                                        "A wide-open day — take it easy and recharge!"
                                    }
                                    emptySupportLines = listOf(
                                        "No rush today — grab a cozy drink and breathe.",
                                        "Free days are made for recharging your battery.",
                                        "Pet me for good vibes or tap for encouragement!"
                                    )
                                    emptyOutsideSemester = false
                                    emptyModifier = Modifier
                                }
                            }

                            item(key = emptyKey, contentType = "empty_schedule") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    NoClassesEmptyState(
                                        titleText = emptyTitle,
                                        subtitleText = emptySubtitle,
                                        isOutsideSemester = emptyOutsideSemester,
                                        companionEnabled = preferences.companionEnabled,
                                        selectedCompanion = preferences.selectedCompanion,
                                        supportLines = emptySupportLines,
                                        hapticsEnabled = preferences.hapticsEnabled,
                                        modifier = emptyModifier
                                    )
                                }
                            }
                        }
                    } else {
                        // Slim Header Row with Date Label + Single "All Pre" Action Pill
                        if (selectedDate == today && !isReadOnly && courses.isNotEmpty() && schedules.isNotEmpty()) {
                            if (preferences.companionEnabled) {
                                item(key = "companion_mood_pill", contentType = "companion_mood_pill") {
                                    val cs = MaterialTheme.colorScheme
                                    val ext = LocalUniDeckColors.current
                                    val ctx = LocalContext.current
                                    val reduceMotion = remember(ctx) {
                                        com.unideck.app.domain.CompanionMoodResolver.shouldReduceMotion(ctx)
                                    }
                                    val minMargin = remember(courses, courseStatsMap, preferences) {
                                        courses.mapNotNull { c ->
                                            val st = courseStatsMap[c.id] ?: return@mapNotNull null
                                            if (st.totalCounted == 0) null
                                            else st.percentage - preferences.effectiveMinAttendanceForCourse(c)
                                        }.minOrNull()
                                    }
                                    val maxStreak = remember(allLogs, preferences.attendanceStatusRules) {
                                        AcademicCalculator.computeCurrentStreak(allLogs, preferences.attendanceStatusRules)
                                    }
                                    val isFreeDay = remember(timelineItems) { timelineItems.isEmpty() }
                                    val mood = com.unideck.app.domain.CompanionMoodResolver.resolve(
                                        currentStreak = maxStreak,
                                        minMarginToTarget = minMargin,
                                        isFreeDay = isFreeDay
                                    )
                                    val moodColor = when (mood) {
                                        com.unideck.app.domain.CompanionMood.WORRIED -> ext.danger
                                        com.unideck.app.domain.CompanionMood.CELEBRATING -> ext.safe
                                        com.unideck.app.domain.CompanionMood.SLEEPY -> cs.tertiary
                                        com.unideck.app.domain.CompanionMood.HAPPY -> cs.primary
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = ext.cardSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 8.dp)
                                            .testTag("companion_mood_pill")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            AnimalCompanionView(
                                                species = preferences.selectedCompanion,
                                                interactive = !reduceMotion,
                                                showBackdrop = false,
                                                hapticsEnabled = preferences.hapticsEnabled,
                                                modifier = Modifier.size(30.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${preferences.selectedCompanion.replaceFirstChar { it.uppercase() }} • ${mood.label}",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = moodColor
                                                )
                                                Text(
                                                    text = when (mood) {
                                                        com.unideck.app.domain.CompanionMood.WORRIED -> "At least one course is within 3% of its target"
                                                        com.unideck.app.domain.CompanionMood.CELEBRATING -> "$maxStreak classes attended in a row!"
                                                        com.unideck.app.domain.CompanionMood.SLEEPY -> "Take a breather — no classes today"
                                                        com.unideck.app.domain.CompanionMood.HAPPY -> "All courses comfortably on track"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = cs.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            item(key = "skip_tomorrow_forecast", contentType = "skip_tomorrow_forecast") {
                                val ext = LocalUniDeckColors.current
                                val cs = MaterialTheme.colorScheme
                                val holidayDays = remember(projection.holidayEpochDays, holidays) {
                                    projection.holidayEpochDays.ifEmpty { holidays.mapTo(HashSet()) { it.dateEpochDay } }
                                }
                                val forecast = remember(
                                    courses,
                                    schedules,
                                    allLogs,
                                    today,
                                    activeSemester,
                                    holidayDays,
                                    projection.examDates,
                                    preferences
                                ) {
                                    AcademicCalculator.computeSkipTomorrowForecast(
                                        courses = courses,
                                        schedules = schedules,
                                        allLogs = allLogs,
                                        targetDate = today.plusDays(1),
                                        semesterStartEpochDay = activeSemester?.startDateEpochDay,
                                        semesterEndEpochDay = activeSemester?.endDateEpochDay,
                                        holidayEpochDays = holidayDays,
                                        examDates = projection.examDates,
                                        weekendDaySwaps = preferences.weekendDaySwaps,
                                        statusRules = preferences.attendanceStatusRules,
                                        thresholdProvider = { course, compTypes ->
                                            preferences.effectiveMinAttendanceForCourse(course, compTypes)
                                        }
                                    )
                                }
                                val accentColor = when {
                                    forecast.isHolidayOrExam || forecast.impacts.isEmpty() -> cs.onSurfaceVariant
                                    forecast.isSafe -> ext.safe
                                    else -> ext.danger
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (forecast.isSafe || forecast.isHolidayOrExam || forecast.impacts.isEmpty()) {
                                        ext.cardSurface
                                    } else {
                                        ext.absentFill
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp)
                                        .testTag("skip_tomorrow_forecast_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Skip tomorrow?",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = accentColor
                                        )
                                        Text(
                                            text = forecast.headline(),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = TABULAR_NUMS
                                            ),
                                            color = cs.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedDate == today && !isReadOnly) {
                            item(key = "planner_today_card", contentType = "planner_today_card") {
                                var showPlannerDialog by remember { mutableStateOf(false) }
                                var openPlannerEditor by remember { mutableStateOf(false) }
                                val semId = activeSemester?.id ?: 0L
                                val semesterTasks = remember(preferences.academicTasks, semId) {
                                    preferences.academicTasks.filter { it.semesterId == 0L || it.semesterId == semId }
                                }
                                if (showPlannerDialog) {
                                    com.unideck.app.ui.components.PlannerListDialog(
                                        semesterId = semId,
                                        courses = courses,
                                        tasks = semesterTasks,
                                        use24Hour = preferences.use24HourFormat,
                                        initialEditorOpen = openPlannerEditor,
                                        onDismiss = {
                                            showPlannerDialog = false
                                            openPlannerEditor = false
                                        },
                                        onUpdateTasks = { updated ->
                                            val otherTasks = preferences.academicTasks.filterNot { it.semesterId == 0L || it.semesterId == semId }
                                            onUpdateTasks(otherTasks + updated)
                                        }
                                    )
                                }
                                com.unideck.app.ui.components.UpcomingPlannerTodayCard(
                                    tasks = semesterTasks,
                                    today = today,
                                    onToggleDone = { target ->
                                        onUpdateTasks(
                                            preferences.academicTasks.map {
                                                if (it.id == target.id) it.copy(completed = !it.completed) else it
                                            }
                                        )
                                    },
                                    onOpenList = {
                                        openPlannerEditor = false
                                        showPlannerDialog = true
                                    },
                                    onAddClick = {
                                        openPlannerEditor = true
                                        showPlannerDialog = true
                                    },
                                    modifier = Modifier.padding(bottom = 10.dp)
                                )
                            }
                        }

                        item(key = "day_schedule_header", contentType = "day_schedule_header") {
                            val ext = LocalUniDeckColors.current
                            val cs = MaterialTheme.colorScheme
                            val dateLabel = remember(selectedDate) {
                                if (selectedDate == today) {
                                    "Today"
                                } else {
                                    selectedDate.format(DAY_LABEL_FORMATTER)
                                }
                            }
                            val allPresent = remember(timelineItems) {
                                timelineItems.isNotEmpty() && timelineItems.all {
                                    it.activeStatus?.let(AttendanceStatus::normalize) == AttendanceStatus.PRESENT
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp, bottom = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = cs.onBackground,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                val allPreInteraction = remember { MutableInteractionSource() }
                                var showBulkMenu by remember { mutableStateOf(false) }
                                Box {
                                    @OptIn(ExperimentalFoundationApi::class)
                                    Surface(
                                        shape = CircleShape,
                                        color = when {
                                            isReadOnly -> cs.surfaceContainerHigh
                                            allPresent -> ext.presentContent
                                            else -> cs.surfaceContainerHigh
                                        },
                                        modifier = Modifier
                                            .height(34.dp)
                                            .clip(CircleShape)
                                            .combinedClickable(
                                                enabled = !isReadOnly,
                                                interactionSource = allPreInteraction,
                                                indication = LocalIndication.current,
                                                onClick = {
                                                    haptics.confirm()
                                                    onBulkMarkDay(AttendanceStatus.PRESENT, null)
                                                },
                                                onLongClick = {
                                                    haptics.tick()
                                                    showBulkMenu = true
                                                }
                                            )
                                            .testTag("bulk_mark_all_present")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            val pillFg = when {
                                                isReadOnly -> cs.onSurfaceVariant.copy(alpha = 0.42f)
                                                allPresent -> if (ext.presentContent.luminance() > 0.45f) Color(0xFF032112) else Color.White
                                                else -> cs.onSurfaceVariant
                                            }
                                            Icon(
                                                imageVector = Icons.Rounded.DoneAll,
                                                contentDescription = "Mark all classes",
                                                tint = pillFg,
                                                modifier = Modifier
                                                    .size(15.dp)
                                                    .expressiveIconTap(
                                                        type = IconAnimationType.CHECK_POP,
                                                        interactionSource = allPreInteraction,
                                                        enabled = !isReadOnly,
                                                        tapTrigger = allPresent.takeIf { it }
                                                    )
                                            )
                                            Text(
                                                text = "Mark All",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (allPresent) FontWeight.ExtraBold else FontWeight.Bold,
                                                    fontSize = 12.sp
                                                ),
                                                color = pillFg,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showBulkMenu,
                                        onDismissRequest = { showBulkMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("All Present", fontWeight = FontWeight.SemiBold) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.DoneAll,
                                                    contentDescription = null,
                                                    tint = ext.presentContent
                                                )
                                            },
                                            onClick = {
                                                showBulkMenu = false
                                                haptics.confirm()
                                                onBulkMarkDay(AttendanceStatus.PRESENT, null)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("All Absent", fontWeight = FontWeight.SemiBold) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Cancel,
                                                    contentDescription = null,
                                                    tint = ext.absentContent
                                                )
                                            },
                                            onClick = {
                                                showBulkMenu = false
                                                haptics.confirm()
                                                onBulkMarkDay(AttendanceStatus.ABSENT, null)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("All Cancelled", fontWeight = FontWeight.SemiBold) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Block,
                                                    contentDescription = null,
                                                    tint = ext.cancelledContent
                                                )
                                            },
                                            onClick = {
                                                showBulkMenu = false
                                                haptics.confirm()
                                                onBulkMarkDay(AttendanceStatus.CANCELLED, null)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        itemsIndexed(
                            items = timelineItems,
                            key = { _, item -> item.key },
                            contentType = { _, _ -> "timeline_card" }
                        ) { idx, item ->
                            val stats = courseStatsMap[item.course.id] ?: emptyStats
                            val onOpenDetail = remember(item.course.id, onOpenCourseDetail) {
                                { onOpenCourseDetail(item.course.id) }
                            }
                            val onSelectStatus = remember(item, selectedEpochDay, onMarkTimelineItem) {
                                { status: String ->
                                    onMarkTimelineItem(item, selectedEpochDay, status)
                                }
                            }
                            val onDeleteExtra = remember(item, isReadOnly, onDeleteExtraClass) {
                                if (item.isExtraClass && !isReadOnly) {
                                    { onDeleteExtraClass(item) }
                                } else {
                                    null
                                }
                            }
                            val onOpenNote = remember(item) {
                                { editingNoteItem = item }
                            }
                            DailyClassTimelineRow(
                                item = item,
                                stats = stats,
                                thresholdPercent = preferences.minAttendanceThreshold,
                                use24Hour = preferences.use24HourFormat,
                                isFirst = idx == 0,
                                isLast = idx == timelineItems.lastIndex,
                                index = idx,
                                totalCount = timelineItems.size,
                                selectedDate = selectedDate,
                                cutCorners = preferences.cutCorners,
                                isReadOnly = isReadOnly,
                                currentToday = today,
                                currentMinutes = currentMinutes,
                                isLiveAnimationEnabled = isScreenActive && selectedSubTab == 0,
                                onOpenCourseDetail = onOpenDetail,
                                onSelectStatus = onSelectStatus,
                                onOpenNote = onOpenNote,
                                onDeleteExtraClass = onDeleteExtra
                            )
                        }
                    }

                    if (unlinkedManualLogs.isNotEmpty()) {
                        item(key = "manual_logs_section", contentType = "manual_logs_section") {
                            Spacer(modifier = Modifier.height(10.dp))
                            val ext = LocalUniDeckColors.current
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = ext.cardSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Logged on this date",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    unlinkedManualLogs.forEach { log ->
                                        val course = coursesById[log.courseId]
                                        val cs = MaterialTheme.colorScheme
                                        val normalizedStatus = AttendanceStatus.normalize(log.status)
                                        val statusColor = when (normalizedStatus) {
                                            AttendanceStatus.PRESENT -> cs.onPrimaryContainer
                                            AttendanceStatus.ABSENT -> cs.onErrorContainer
                                            else -> cs.onSecondaryContainer
                                        }
                                        val statusBg = when (normalizedStatus) {
                                            AttendanceStatus.PRESENT -> cs.primaryContainer
                                            AttendanceStatus.ABSENT -> cs.errorContainer
                                            else -> cs.secondaryContainer
                                        }
                                        val statusLabel = normalizedStatus.lowercase().replaceFirstChar { it.uppercase() }
                                        val compLabel = log.componentType.lowercase().replaceFirstChar { it.uppercase() }
                                        val timeRangeText = if (log.customStartTime != null && log.customEndTime != null) {
                                            " • ${AcademicCalculator.formatMinutes(log.customStartTime, preferences.use24HourFormat)} – ${AcademicCalculator.formatMinutes(log.customEndTime, preferences.use24HourFormat)}"
                                        } else {
                                            ""
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { if (course != null) onOpenCourseDetail(course.id) }
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = course?.name ?: "Course",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = cs.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${course?.code ?: ""} • $compLabel$timeRangeText",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = cs.onSurfaceVariant
                                                )
                                                if (log.note.isNotBlank()) {
                                                    Text(
                                                        text = log.note,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = cs.primary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = statusBg
                                            ) {
                                                Text(
                                                    text = statusLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = statusColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!isReadOnly && courses.isNotEmpty()) {
                        item(key = "today_add_extra_class_row", contentType = "today_add_extra_class") {
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                val addExtraInteraction = remember { MutableInteractionSource() }
                                FilledTonalButton(
                                    onClick = {
                                        haptics.tick()
                                        showExtraClassSheet = true
                                    },
                                    interactionSource = addExtraInteraction,
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("today_add_extra_class_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .expressiveIconTap(
                                                type = IconAnimationType.CLOCK_TICK,
                                                interactionSource = addExtraInteraction
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Add extra class",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // COURSES VIEW: Overall Attendance Hero Card + Courses list
                    if (courses.isEmpty()) {
                        item(key = "welcome_empty_state", contentType = "welcome_empty_state") {
                            HeroTintCard {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.School,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Your semester workspace is ready",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Add your courses to track equal-weight attendance, plan safe bunks, record exam scores, and simulate SGPA — 100% offline.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val addCourseInteraction = remember { MutableInteractionSource() }
                                    Button(
                                        onClick = onOpenAddCourse,
                                        enabled = !isReadOnly,
                                        interactionSource = addCourseInteraction,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("empty_add_course_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.Add,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .expressiveIconTap(
                                                    type = IconAnimationType.CAP_TOSS,
                                                    interactionSource = addCourseInteraction,
                                                    enabled = !isReadOnly
                                                )
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add Course", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                    }
                                    FilledTonalButton(
                                        onClick = onImportBackup,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("empty_import_backup_button")
                                    ) {
                                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Import JSON", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "overall_hero", contentType = "overall_hero") {
                            val ext = LocalUniDeckColors.current
                            HeroTintCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "OVERALL ATTENDANCE",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = com.unideck.app.domain.AttendancePercentFormatter.formatOverallPercent(
                                                percentage = overallStats.percentage,
                                                hasData = overallStats.totalCounted > 0
                                            ),
                                            style = MaterialTheme.typography.displayMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFeatureSettings = TABULAR_NUMS
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${overallStats.present}/${overallStats.totalCounted} classes • Target ${preferences.minAttendanceThreshold}%",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = TABULAR_NUMS
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (lowCoursesCount > 0) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = ext.absentFill,
                                                border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.5f))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Warning,
                                                        contentDescription = null,
                                                        tint = ext.danger,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "$lowCoursesCount ${if (lowCoursesCount == 1) "course" else "courses"} below ${preferences.minAttendanceThreshold}%",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = ext.danger
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    CircularAttendanceRing(
                                        percentage = overallStats.percentage,
                                        health = overallStats.health,
                                        hasData = overallStats.totalCounted > 0,
                                        size = 76.dp,
                                        strokeWidth = 7.dp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        item(key = "courses_header", contentType = "courses_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Courses (${courses.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                if (schedules.isNotEmpty()) {
                                    FilledTonalButton(
                                        onClick = {
                                            haptics.tick()
                                            showLeavePlannerDialog = true
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("open_leave_planner_button")
                                    ) {
                                        Text(
                                            text = "Leave Planner",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        if (showLeavePlannerDialog) {
                            item(key = "leave_planner_dialog_host") {
                                LeavePlannerDialog(
                                    courses = courses,
                                    schedules = schedules,
                                    allLogs = allLogs,
                                    thresholdPercent = preferences.minAttendanceThreshold,
                                    semesterStartEpochDay = activeSemester?.startDateEpochDay,
                                    semesterEndEpochDay = activeSemester?.endDateEpochDay,
                                    holidayEpochDays = remember(projection.holidayEpochDays, holidays) {
                                        projection.holidayEpochDays.ifEmpty {
                                            holidays.mapTo(HashSet()) { it.dateEpochDay }
                                        }
                                    },
                                    examDates = projection.examDates,
                                    weekendDaySwaps = preferences.weekendDaySwaps,
                                    onDismiss = { showLeavePlannerDialog = false }
                                )
                            }
                        }

                        itemsIndexed(
                            items = courses,
                            key = { _, course -> course.id },
                            contentType = { _, _ -> "course_card" }
                        ) { idx, course ->
                            val courseCompTypes = remember(schedules, course.id) {
                                schedules.filter { it.courseId == course.id }.map { it.componentType }.toSet()
                            }
                            val effectiveThreshold = remember(preferences, course, courseCompTypes) {
                                preferences.effectiveMinAttendanceForCourse(course, courseCompTypes)
                            }
                            val hasOverride = remember(preferences, course, courseCompTypes) {
                                preferences.hasMinAttendanceOverride(course, courseCompTypes)
                            }
                            val stats = remember(course, allLogs, effectiveThreshold, hasOverride, courseStatsMap[course.id], preferences.attendanceStatusRules) {
                                if (!hasOverride || effectiveThreshold == preferences.minAttendanceThreshold) {
                                    courseStatsMap[course.id] ?: emptyStats
                                } else {
                                    AcademicCalculator.computeAttendanceStats(
                                        logs = allLogs.filter { it.courseId == course.id },
                                        thresholdPercent = effectiveThreshold,
                                        initialAttended = course.initialAttended,
                                        initialTotal = course.initialTotal,
                                        statusRules = preferences.attendanceStatusRules
                                    )
                                }
                            }
                            val onOpenDetail = remember(course.id, onOpenCourseDetail) {
                                { onOpenCourseDetail(course.id) }
                            }
                            val onEditClick = remember(course, onEditCourse) {
                                { onEditCourse(course) }
                            }
                            val onLogStatus = remember(course, onLogManualAttendance) {
                                { status: String ->
                                    val comp = if (course.isLab) ComponentType.LAB else ComponentType.LECTURE
                                    onLogManualAttendance(course, status, comp)
                                }
                            }
                            val crLabel = remember(course.credits) { AcademicCalculator.formatCredits(course.credits) }
                            ExpressiveGroupedCard(
                                index = idx,
                                count = courses.size,
                                onClick = onOpenDetail,
                                modifier = Modifier
                                    .padding(bottom = if (idx < courses.lastIndex) 10.dp else 0.dp)
                                    .testTag("course_card_${course.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (course.shortName.isNotBlank()) {
                                                Text(
                                                    text = course.code,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = if (course.isLab) "LAB • $crLabel CR" else "$crLabel CR",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = TABULAR_NUMS
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (hasOverride) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                                ) {
                                                    Text(
                                                        text = "Target $effectiveThreshold%",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontFeatureSettings = TABULAR_NUMS
                                                        ),
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = course.displayShortName(),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${stats.present}/${stats.totalCounted} • ${stats.statusHint}",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = TABULAR_NUMS
                                            ),
                                            color = if (stats.totalCounted == 0) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                healthColor(stats.health)
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    if (!isReadOnly) {
                                        IconButton(
                                            onClick = onEditClick,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("edit_course_${course.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "Edit ${course.name}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Box(
                                        modifier = Modifier.width(54.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularAttendanceRing(
                                            percentage = stats.percentage,
                                            health = stats.health,
                                            hasData = stats.totalCounted > 0,
                                            size = 54.dp,
                                            strokeWidth = 5.dp
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                CourseTonalAttendanceRow(
                                    activeStatus = null,
                                    enabled = !isReadOnly,
                                    onSelectStatus = onLogStatus,
                                    testTagPrefix = "course_${course.id}"
                                )
                            }
                        }
                    }
                }
            }
        }

        val activeSubTab = selectedSubTab.coerceIn(0, 1)

        // Subtle scrim when Expressive FAB Menu is expanded on Today tab
        AnimatedVisibility(
            visible = !isReadOnly && activeSubTab == 0 && fabMenuExpanded,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(5f)
        ) {
            val scrimInteractionSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = scrimInteractionSource,
                        indication = null
                    ) { fabMenuExpanded = false }
            )
        }

        // Today Tab: Expressive Expanding FAB Action Stack | Courses Tab: Direct Squircle Add Course FAB
        if (!isReadOnly) {
            if (activeSubTab == 0) {
                val fabItems = buildList {
                    if (activeSemester != null) {
                        add(
                            ExpressiveFabMenuItem(
                                key = "fab_exam",
                                label = "Schedule exam",
                                icon = Icons.Filled.EventNote,
                                testTag = "fab_action_exam",
                                onClick = {
                                    editingExamDate = null
                                    showExamSheet = true
                                }
                            )
                        )
                        add(
                            ExpressiveFabMenuItem(
                                key = "fab_holiday",
                                label = if (selectedHoliday != null) "Edit holiday" else "Mark holiday",
                                icon = Icons.Filled.EventBusy,
                                testTag = "fab_action_holiday",
                                onClick = { showHolidayDialog = true }
                            )
                        )
                    }
                    add(
                        ExpressiveFabMenuItem(
                            key = "fab_timetable",
                            label = "Edit timetable",
                            icon = Icons.Filled.Schedule,
                            testTag = "fab_action_timetable",
                            onClick = onOpenTimetable
                        )
                    )
                }
                AnimatedVisibility(
                    visible = fabMenuExpanded || !isScrollingDown || !listState.canScrollBackward || courses.isEmpty(),
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(130)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = bottomBarInset + 16.dp)
                        .zIndex(6f)
                ) {
                    ExpressiveFabMenu(
                        expanded = fabMenuExpanded,
                        onExpandedChange = { fabMenuExpanded = it },
                        items = fabItems,
                        fabTestTag = "attendance_fab_menu"
                    )
                }
            } else {
                AnimatedVisibility(
                    visible = !isScrollingDown || !listState.canScrollBackward || courses.isEmpty(),
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(130)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = bottomBarInset + 16.dp)
                        .zIndex(6f)
                ) {
                    FloatingActionButton(
                        onClick = {
                            haptics.tick()
                            onOpenAddCourse()
                        },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_subject_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add course"
                        )
                    }
                }
            }
        }

        // Pure-Canvas, non-blocking semester-complete confetti burst overlay
        SemesterCompleteConfettiOverlay(
            burstTrigger = semesterCelebrationPulse,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(9f)
        )
    }
}

@Composable
internal fun rememberIsScrollingDown(
    listState: LazyListState,
    resetKey: Any? = Unit
): Boolean {
    var previousIndex by remember(listState, resetKey) { mutableIntStateOf(listState.firstVisibleItemIndex) }
    var previousScrollOffset by remember(listState, resetKey) { mutableIntStateOf(listState.firstVisibleItemScrollOffset) }
    var isScrollingDown by remember(listState, resetKey) { mutableStateOf(false) }

    LaunchedEffect(listState, resetKey) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                val scrollingDown = when {
                    index != previousIndex -> index > previousIndex
                    offset != previousScrollOffset -> offset > previousScrollOffset
                    else -> isScrollingDown
                }
                isScrollingDown = scrollingDown
                previousIndex = index
                previousScrollOffset = offset
            }
    }
    return isScrollingDown
}

private const val CALENDAR_PAGE_COUNT = 2400
private const val CALENDAR_ANCHOR_PAGE = 1200

@Composable
private fun ExpandableCalendarCard(
    selectedDate: LocalDate,
    todayDate: LocalDate = LocalDate.now(),
    isMonthExpanded: Boolean,
    logsByDate: Map<Long, List<AttendanceLogEntity>>,
    examEpochDays: Set<Long> = emptySet(),
    holidayEpochDays: Set<Long> = emptySet(),
    hasSeenJumpToTodayTutorial: Boolean = true,
    onSelectDate: (LocalDate) -> Unit,
    onToggleExpand: () -> Unit,
    onJumpToToday: () -> Unit = {},
    onMarkJumpToTodayTutorialSeen: () -> Unit = {}
) {
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()
    val today = todayDate
    val selectedEpochDay = selectedDate.toEpochDay()
    val todayEpochDay = today.toEpochDay()
    val showJumpToTodayTutorial = selectedEpochDay != todayEpochDay && !hasSeenJumpToTodayTutorial
    val density = LocalDensity.current
    val tutorialPopupOffset = remember(density) {
        with(density) { IntOffset(x = 0, y = 42.dp.roundToPx()) }
    }
    val anchorSunday = remember { today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY)) }
    val anchorMonth = remember { YearMonth.from(today) }
    val coroutineScope = rememberCoroutineScope()
    val latestSelectedDate by rememberUpdatedState(selectedDate)

    fun weekPageFor(date: LocalDate): Int {
        val dateSunday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        val weeksDiff = ChronoUnit.WEEKS.between(anchorSunday, dateSunday).toInt()
        return (CALENDAR_ANCHOR_PAGE + weeksDiff).coerceIn(0, CALENDAR_PAGE_COUNT - 1)
    }

    fun monthPageFor(date: LocalDate): Int {
        val monthsDiff = ChronoUnit.MONTHS.between(anchorMonth, YearMonth.from(date)).toInt()
        return (CALENDAR_ANCHOR_PAGE + monthsDiff).coerceIn(0, CALENDAR_PAGE_COUNT - 1)
    }

    val weekPagerState = rememberPagerState(
        initialPage = weekPageFor(selectedDate),
        pageCount = { CALENDAR_PAGE_COUNT }
    )
    val monthPagerState = rememberPagerState(
        initialPage = monthPageFor(selectedDate),
        pageCount = { CALENDAR_PAGE_COUNT }
    )

    // Keep newly revealed pager synced when expanding/collapsing
    LaunchedEffect(isMonthExpanded) {
        if (isMonthExpanded) {
            val target = monthPageFor(latestSelectedDate)
            if (monthPagerState.currentPage != target) {
                monthPagerState.scrollToPage(target)
            }
        } else {
            val target = weekPageFor(latestSelectedDate)
            if (weekPagerState.currentPage != target) {
                weekPagerState.scrollToPage(target)
            }
        }
    }

    // Swipe -> State & Haptics (Collapsed Week View)
    LaunchedEffect(weekPagerState, isMonthExpanded) {
        if (isMonthExpanded) return@LaunchedEffect
        snapshotFlow { weekPagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                val currentSelected = latestSelectedDate
                val expectedPage = weekPageFor(currentSelected)
                if (settled != expectedPage) {
                    val targetWeekStart = anchorSunday.plusWeeks((settled - CALENDAR_ANCHOR_PAGE).toLong())
                    val dayOffset = (currentSelected.dayOfWeek.value % 7).toLong()
                    onSelectDate(targetWeekStart.plusDays(dayOffset))
                }
            }
    }

    // Swipe -> State & Haptics (Expanded Month View)
    LaunchedEffect(monthPagerState, isMonthExpanded) {
        if (!isMonthExpanded) return@LaunchedEffect
        snapshotFlow { monthPagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                val currentSelected = latestSelectedDate
                val expectedPage = monthPageFor(currentSelected)
                if (settled != expectedPage) {
                    val targetYm = anchorMonth.plusMonths((settled - CALENDAR_ANCHOR_PAGE).toLong())
                    val safeDay = currentSelected.dayOfMonth.coerceAtMost(targetYm.lengthOfMonth())
                    onSelectDate(targetYm.atDay(safeDay))
                }
            }
    }

    // External selectedDate change (e.g. "Jump to today", Date Picker) -> Pager Sync
    LaunchedEffect(selectedDate, isMonthExpanded) {
        if (!isMonthExpanded) {
            val target = weekPageFor(selectedDate)
            if (weekPagerState.currentPage != target && !weekPagerState.isScrollInProgress) {
                if (abs(weekPagerState.currentPage - target) <= 4) {
                    weekPagerState.animateScrollToPage(target)
                } else {
                    weekPagerState.scrollToPage(target)
                }
            }
        } else {
            val target = monthPageFor(selectedDate)
            if (monthPagerState.currentPage != target && !monthPagerState.isScrollInProgress) {
                if (abs(monthPagerState.currentPage - target) <= 3) {
                    monthPagerState.animateScrollToPage(target)
                } else {
                    monthPagerState.scrollToPage(target)
                }
            }
        }
    }

    // Live displayed month title synced with the active pager page
    val headerMonthTitle = if (isMonthExpanded) {
        val visibleYm = anchorMonth.plusMonths((monthPagerState.currentPage - CALENDAR_ANCHOR_PAGE).toLong())
        visibleYm.atDay(1).format(MONTH_FORMATTER)
    } else {
        val visiblePage = weekPagerState.currentPage
        if (visiblePage == weekPageFor(selectedDate)) {
            selectedDate.format(MONTH_FORMATTER)
        } else {
            val weekStart = anchorSunday.plusWeeks((visiblePage - CALENDAR_ANCHOR_PAGE).toLong())
            val dayOffset = (selectedDate.dayOfWeek.value % 7).toLong()
            weekStart.plusDays(dayOffset).format(MONTH_FORMATTER)
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = ext.cardSurface,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Expandable Month Header (e.g., "November ▾" / "November ▲") taking remaining width
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleExpand)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("calendar_expand_toggle")
                ) {
                    Text(
                        text = headerMonthTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (isMonthExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (isMonthExpanded) "Collapse to Week" else "Expand to Month",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Right: Animated Jump-to-Today icon + 36.dp circular previous (<) and next (>) navigation buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnimatedVisibility(
                        visible = selectedEpochDay != todayEpochDay,
                        enter = scaleIn(
                            initialScale = 0.72f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        ) + fadeIn(animationSpec = tween(durationMillis = 160)),
                        exit = scaleOut(
                            targetScale = 0.72f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        ) + fadeOut(animationSpec = tween(durationMillis = 140))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                                FilledTonalIconButton(
                                    onClick = {
                                        haptics.confirm()
                                        if (showJumpToTodayTutorial) {
                                            onMarkJumpToTodayTutorialSeen()
                                        }
                                        onJumpToToday()
                                    },
                                    shape = CircleShape,
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("calendar_jump_today_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Today,
                                        contentDescription = "Jump to Today",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            if (showJumpToTodayTutorial) {
                                Popup(
                                    alignment = Alignment.TopEnd,
                                    offset = tutorialPopupOffset,
                                    onDismissRequest = onMarkJumpToTodayTutorialSeen,
                                    properties = PopupProperties(
                                        focusable = false,
                                        dismissOnBackPress = true,
                                        dismissOnClickOutside = true
                                    )
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        tonalElevation = 6.dp,
                                        shadowElevation = 6.dp,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                        ),
                                        modifier = Modifier
                                            .widthIn(max = 256.dp)
                                            .testTag("jump_today_tutorial_tooltip")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(
                                                start = 14.dp,
                                                end = 10.dp,
                                                top = 12.dp,
                                                bottom = 6.dp
                                            )
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Today,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "Jump back to today",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Tap this icon anytime to snap back to today's classes.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                TextButton(
                                                    onClick = {
                                                        haptics.tick()
                                                        onMarkJumpToTodayTutorialSeen()
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.testTag("jump_today_tutorial_got_it")
                                                ) {
                                                    Text(
                                                        text = "Got it",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val prevInteraction = remember { MutableInteractionSource() }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = prevInteraction,
                                indication = LocalIndication.current
                            ) {
                                coroutineScope.launch {
                                    if (isMonthExpanded) {
                                        val target = (monthPagerState.currentPage - 1).coerceAtLeast(0)
                                        monthPagerState.animateScrollToPage(target)
                                    } else {
                                        val target = (weekPagerState.currentPage - 1).coerceAtLeast(0)
                                        weekPagerState.animateScrollToPage(target)
                                    }
                                }
                            }
                            .testTag("calendar_prev_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.ChevronLeft,
                                contentDescription = "Previous",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .expressiveIconTap(
                                        type = IconAnimationType.BACK_NUDGE,
                                        interactionSource = prevInteraction
                                    )
                            )
                        }
                    }

                    val nextInteraction = remember { MutableInteractionSource() }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = nextInteraction,
                                indication = LocalIndication.current
                            ) {
                                coroutineScope.launch {
                                    if (isMonthExpanded) {
                                        val target = (monthPagerState.currentPage + 1).coerceAtMost(CALENDAR_PAGE_COUNT - 1)
                                        monthPagerState.animateScrollToPage(target)
                                    } else {
                                        val target = (weekPagerState.currentPage + 1).coerceAtMost(CALENDAR_PAGE_COUNT - 1)
                                        weekPagerState.animateScrollToPage(target)
                                    }
                                }
                            }
                            .testTag("calendar_next_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = "Next",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .expressiveIconTap(
                                        type = IconAnimationType.BACK_NUDGE,
                                        interactionSource = nextInteraction
                                    )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Weekday Header Row (Sun - Sat)
            Row(modifier = Modifier.fillMaxWidth()) {
                CALENDAR_DAY_HEADERS.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (!isMonthExpanded) {
                HorizontalPager(
                    state = weekPagerState,
                    userScrollEnabled = true,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_week_pager")
                ) { page ->
                    val startOfWeek = anchorSunday.plusWeeks((page - CALENDAR_ANCHOR_PAGE).toLong())
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (i in 0..6) {
                            val d = startOfWeek.plusDays(i.toLong())
                            val epoch = d.toEpochDay()
                            CalendarDayCell(
                                date = d,
                                isSelected = d == selectedDate,
                                isToday = d == today,
                                isExamDay = epoch in examEpochDays,
                                isHolidayDay = epoch in holidayEpochDays,
                                dayLogs = logsByDate[epoch].orEmpty(),
                                onClick = { onSelectDate(d) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                HorizontalPager(
                    state = monthPagerState,
                    userScrollEnabled = true,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_month_pager")
                ) { page ->
                    val ym = anchorMonth.plusMonths((page - CALENDAR_ANCHOR_PAGE).toLong())
                    val firstDay = ym.atDay(1)
                    val leadingEmpty = firstDay.dayOfWeek.value % 7 // Sun=0 .. Sat=6
                    val daysInMonth = ym.lengthOfMonth()
                    val totalCells = leadingEmpty + daysInMonth
                    val rows = (totalCells + 6) / 7

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                for (c in 0..6) {
                                    val cellIdx = r * 7 + c
                                    val dayNum = cellIdx - leadingEmpty + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val d = ym.atDay(dayNum)
                                        val epoch = d.toEpochDay()
                                        CalendarDayCell(
                                            date = d,
                                            isSelected = d == selectedDate,
                                            isToday = d == today,
                                            isExamDay = epoch in examEpochDays,
                                            isHolidayDay = epoch in holidayEpochDays,
                                            dayLogs = logsByDate[epoch].orEmpty(),
                                            onClick = { onSelectDate(d) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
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
private fun CalendarDayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    isExamDay: Boolean,
    isHolidayDay: Boolean = false,
    dayLogs: List<AttendanceLogEntity>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalUniDeckColors.current
    val cs = MaterialTheme.colorScheme

    val badgeShape = CircleShape
    val badgeBg = when {
        isSelected -> cs.primary
        isExamDay -> cs.tertiaryContainer.copy(alpha = 0.78f)
        isHolidayDay -> ext.cancelledFill
        isToday -> cs.secondaryContainer
        else -> cs.surface.copy(alpha = 0f)
    }
    val badgeFg = when {
        isSelected -> cs.onPrimary
        isExamDay -> cs.onTertiaryContainer
        isHolidayDay -> ext.cancelledContent
        isToday -> cs.onSecondaryContainer
        else -> cs.onSurface
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(badgeShape)
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isSelected || isToday || isExamDay || isHolidayDay) FontWeight.ExtraBold else FontWeight.Bold,
                    fontFeatureSettings = TABULAR_NUMS
                ),
                color = badgeFg
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.height(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isExamDay) {
                Box(
                    modifier = Modifier
                        .width(10.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(cs.tertiary)
                )
            }
            if (isHolidayDay) {
                Box(
                    modifier = Modifier
                        .width(10.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ext.cancelledSelected)
                )
            } else {
                val maxDots = (3 - (if (isExamDay) 1 else 0)).coerceAtLeast(1)
                val statuses = dayLogs
                    .asSequence()
                    .map { AttendanceStatus.normalize(it.status) }
                    .filter { it == AttendanceStatus.PRESENT || it == AttendanceStatus.ABSENT }
                    .distinct()
                    .take(maxDots)
                    .toList()
                statuses.forEach { st ->
                    val dotColor = if (st == AttendanceStatus.PRESENT) ext.safe else ext.danger
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }
    }
}

/**
 * 100% Offline Academic Hub (Faculty & Course Notes, Task & Admin Checklist, and Semester Milestones)
 * displayed inside the Events tab.
 */
@Composable
private fun OfflineEventsAndAcademicHubSection(
    semesterId: Long,
    courses: List<CourseEntity>,
    notes: List<AcademicNoteItem>,
    tasks: List<AcademicTaskItem>,
    milestones: List<AcademicMilestoneItem>,
    isReadOnly: Boolean,
    onUpdateNotes: (List<AcademicNoteItem>) -> Unit,
    onUpdateTasks: (List<AcademicTaskItem>) -> Unit,
    onUpdateMilestones: (List<AcademicMilestoneItem>) -> Unit
) {
    val ext = LocalUniDeckColors.current
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()

    val categories = remember { listOf("All", "Pinned", "Assignments", "Faculty", "Exam") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showAddMilestoneDialog by remember { mutableStateOf(false) }

    val filteredNotes = remember(notes, selectedCategory, semesterId) {
        val semNotes = notes.filter { it.semesterId == 0L || it.semesterId == semesterId }
        when (selectedCategory) {
            "Pinned" -> semNotes.filter { it.pinned || it.category == "Pinned" }
            "All" -> semNotes
            else -> semNotes.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
    }

    if (showAddNoteDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Assignments") }
        var courseCode by remember { mutableStateOf(courses.firstOrNull()?.code ?: "") }
        var pinned by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddNoteDialog = false },
            title = {
                Text(
                    "Add Event / Note",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title (e.g. OS Lab Viva / Prof Office Hours)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hub_note_title_input")
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Details / Room / Deadline") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hub_note_body_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(
                            items = HUB_NOTE_CATEGORIES,
                            key = { it },
                            contentType = { "note_category_chip" }
                        ) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = {
                                    Text(
                                        cat,
                                        fontWeight = if (category == cat) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                }
                            )
                        }
                    }
                    if (courses.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(
                                items = courses,
                                key = { it.id },
                                contentType = { "note_course_chip" }
                            ) { c ->
                                FilterChip(
                                    selected = courseCode == c.code,
                                    onClick = { courseCode = c.code },
                                    label = {
                                        Text(
                                            c.code,
                                            fontWeight = if (courseCode == c.code) FontWeight.Bold else FontWeight.SemiBold
                                        )
                                    }
                                )
                            }
                        }
                    }
                    FilterChip(
                        selected = pinned,
                        onClick = { pinned = !pinned },
                        leadingIcon = {
                            Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Pin to top", fontWeight = FontWeight.SemiBold) }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            haptics.confirm()
                            val newItem = AcademicNoteItem(
                                id = System.currentTimeMillis(),
                                semesterId = semesterId,
                                title = title.trim(),
                                body = body.trim(),
                                category = category,
                                courseCode = courseCode,
                                pinned = pinned
                            )
                            onUpdateNotes(listOf(newItem) + notes)
                            showAddNoteDialog = false
                        }
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.testTag("hub_save_note_button")
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddNoteDialog = false }) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showAddTaskDialog) {
        var taskTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = {
                Text(
                    "Add Checklist Task",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                OutlinedTextField(
                    value = taskTitle,
                    onValueChange = { taskTitle = it },
                    label = { Text("Task (e.g. Submit Scholarship Form)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hub_task_title_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (taskTitle.isNotBlank()) {
                            haptics.confirm()
                            val item = AcademicTaskItem(
                                id = System.currentTimeMillis(),
                                semesterId = semesterId,
                                title = taskTitle.trim(),
                                completed = false
                            )
                            onUpdateTasks(tasks + item)
                            showAddTaskDialog = false
                        }
                    },
                    enabled = taskTitle.isNotBlank(),
                    modifier = Modifier.testTag("hub_save_task_button")
                ) {
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTaskDialog = false }) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showAddMilestoneDialog) {
        var yearText by remember { mutableStateOf(LocalDate.now().year.toString()) }
        var msTitle by remember { mutableStateOf("") }
        var msSubtitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddMilestoneDialog = false },
            title = {
                Text(
                    "Add Academic Milestone",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { yearText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Year (e.g. 2026)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = msTitle,
                        onValueChange = { msTitle = it },
                        label = { Text("Milestone (e.g. Summer Internship / Capstone)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = msSubtitle,
                        onValueChange = { msSubtitle = it },
                        label = { Text("Target / Notes (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val yr = yearText.toIntOrNull() ?: LocalDate.now().year
                        if (msTitle.isNotBlank()) {
                            haptics.confirm()
                            val item = AcademicMilestoneItem(
                                id = System.currentTimeMillis(),
                                year = yr,
                                title = msTitle.trim(),
                                subtitle = msSubtitle.trim()
                            )
                            onUpdateMilestones((milestones + item).sortedBy { it.year })
                            showAddMilestoneDialog = false
                        }
                    },
                    enabled = msTitle.isNotBlank()
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMilestoneDialog = false }) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Faculty & Course Notes / Events Section
        Surface(
            shape = MaterialTheme.shapes.large,
            color = ext.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Events & Course Notes",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.onSurface
                        )
                    }
                    if (!isReadOnly) {
                        FilledTonalButton(
                            onClick = { showAddNoteDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("hub_add_note_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(
                        items = categories,
                        key = { it },
                        contentType = { "hub_filter_chip" }
                    ) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                haptics.tick()
                                selectedCategory = cat
                            },
                            label = {
                                Text(
                                    cat,
                                    fontWeight = if (selectedCategory == cat) FontWeight.Bold else FontWeight.SemiBold
                                )
                            },
                            modifier = Modifier.testTag("hub_filter_${cat.lowercase()}")
                        )
                    }
                }

                if (filteredNotes.isEmpty()) {
                    Text(
                        text = "No $selectedCategory events or faculty notes yet. Tap Add to save exam dates, assignment deadlines, or faculty cabin details offline.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurfaceVariant
                    )
                } else {
                    filteredNotes.forEach { note ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = cs.primaryContainer
                                        ) {
                                            Text(
                                                text = note.category,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = cs.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (note.courseCode.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = cs.secondaryContainer
                                            ) {
                                                Text(
                                                    text = note.courseCode,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = cs.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = note.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = cs.onSurface
                                    )
                                    if (note.body.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = note.body,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                                if (!isReadOnly) {
                                    Row {
                                        IconButton(
                                            onClick = {
                                                haptics.tick()
                                                onUpdateNotes(
                                                    notes.map {
                                                        if (it.id == note.id) it.copy(pinned = !it.pinned) else it
                                                    }
                                                )
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PushPin,
                                                contentDescription = "Pin",
                                                tint = if (note.pinned) cs.primary else cs.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                haptics.reject()
                                                onUpdateNotes(notes.filterNot { it.id == note.id })
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "Delete note",
                                                tint = cs.onSurfaceVariant,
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

        // 2. Task & Admin Checklist
        Surface(
            shape = MaterialTheme.shapes.large,
            color = ext.cardSurface,
            modifier = Modifier.fillMaxWidth()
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CheckBox,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Task & Admin Checklist",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.onSurface
                        )
                    }
                    if (!isReadOnly) {
                        TextButton(
                            onClick = { showAddTaskDialog = true },
                            modifier = Modifier.testTag("hub_add_task_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Task", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (tasks.isEmpty()) {
                    Text(
                        text = "Keep track of exam registrations, lab records, and admin submissions.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurfaceVariant
                    )
                } else {
                    tasks.forEach { task ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !isReadOnly) {
                                    haptics.confirm()
                                    onUpdateTasks(
                                        tasks.map {
                                            if (it.id == task.id) it.copy(completed = !it.completed) else it
                                        }
                                    )
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (task.completed) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                    contentDescription = null,
                                    tint = if (task.completed) cs.primary else cs.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (task.completed) cs.onSurfaceVariant else cs.onSurface
                                )
                            }
                            if (!isReadOnly) {
                                IconButton(
                                    onClick = {
                                        haptics.reject()
                                        onUpdateTasks(tasks.filterNot { it.id == task.id })
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete task",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Semester Milestone Timeline
        Surface(
            shape = MaterialTheme.shapes.large,
            color = ext.cardSurface,
            modifier = Modifier.fillMaxWidth()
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = null,
                            tint = cs.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Academic Milestones",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.onSurface
                        )
                    }
                    if (!isReadOnly) {
                        TextButton(
                            onClick = { showAddMilestoneDialog = true },
                            modifier = Modifier.testTag("hub_add_milestone_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Milestone", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (milestones.isEmpty()) {
                    Text(
                        text = "Map your multi-year academic roadmap (2025 → 2028) offline.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurfaceVariant
                    )
                } else {
                    milestones.forEach { ms ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = cs.tertiaryContainer
                            ) {
                                Text(
                                    text = ms.year.toString(),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = cs.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ms.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface
                                )
                                if (ms.subtitle.isNotBlank()) {
                                    Text(
                                        text = ms.subtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                            if (!isReadOnly) {
                                IconButton(
                                    onClick = {
                                        haptics.reject()
                                        onUpdateMilestones(milestones.filterNot { it.id == ms.id })
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete milestone",
                                        tint = cs.onSurfaceVariant,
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

@Composable
fun CourseEditorDialog(
    initialCourse: CourseEntity?,
    semesterId: Long,
    savedProfessors: List<String> = emptyList(),
    defaultMidSemEpochDay: Long? = null,
    defaultEndSemEpochDay: Long? = null,
    onDismiss: () -> Unit,
    onSave: (CourseEntity) -> Unit,
    onDelete: ((CourseEntity) -> Unit)? = null
) {
    val presetCredits = remember { listOf(0.0, 1.5, 2.0, 3.0, 4.0) }
    val initialCreditsVal = initialCourse?.credits ?: 3.0
    val matchesPreset = remember(initialCourse) {
        presetCredits.any { abs(it - initialCreditsVal) < 0.0001 }
    }

    var code by remember(initialCourse) { mutableStateOf(initialCourse?.code ?: "") }
    var name by remember(initialCourse) { mutableStateOf(initialCourse?.name ?: "") }
    var shortName by remember(initialCourse) { mutableStateOf(initialCourse?.shortName ?: "") }
    var professor by remember(initialCourse) { mutableStateOf(initialCourse?.professorName ?: "") }
    var selectedPresetCredit by remember(initialCourse) {
        mutableStateOf(if (matchesPreset) presetCredits.first { abs(it - initialCreditsVal) < 0.0001 } else null)
    }
    var isCustomCredits by remember(initialCourse) { mutableStateOf(!matchesPreset) }
    var customCreditsText by remember(initialCourse) {
        mutableStateOf(if (!matchesPreset) AcademicCalculator.formatCredits(initialCreditsVal) else "")
    }
    var isLab by remember(initialCourse) { mutableStateOf(initialCourse?.isLab ?: false) }
    var initialAttendedText by remember(initialCourse) {
        mutableStateOf(
            if ((initialCourse?.initialAttended ?: 0) == 0 && (initialCourse?.initialTotal ?: 0) == 0) ""
            else (initialCourse?.initialAttended ?: 0).toString()
        )
    }
    var initialTotalText by remember(initialCourse) {
        mutableStateOf(
            if ((initialCourse?.initialTotal ?: 0) == 0) ""
            else (initialCourse?.initialTotal ?: 0).toString()
        )
    }
    var midSemExamEpochDay by remember(initialCourse) {
        mutableStateOf(initialCourse?.midSemExamEpochDay)
    }
    var endSemExamEpochDay by remember(initialCourse) {
        mutableStateOf(initialCourse?.endSemExamEpochDay)
    }
    var pickingExamTarget by remember { mutableStateOf<String?>(null) }

    when (pickingExamTarget) {
        "MID_SEM" -> UniDeckDatePickerDialog(
            initialEpochDay = midSemExamEpochDay ?: defaultMidSemEpochDay,
            onDismiss = { pickingExamTarget = null },
            onDateSelected = { midSemExamEpochDay = it }
        )
        "END_SEM" -> UniDeckDatePickerDialog(
            initialEpochDay = endSemExamEpochDay ?: defaultEndSemEpochDay,
            onDismiss = { pickingExamTarget = null },
            onDateSelected = { endSemExamEpochDay = it }
        )
    }

    val resolvedCredits: Double? = if (isCustomCredits) {
        customCreditsText.trim().toDoubleOrNull()?.takeIf { it >= 0.0 && it.isFinite() }
    } else {
        selectedPresetCredit ?: 3.0
    }
    val creditsValid = resolvedCredits != null && resolvedCredits >= 0.0

    val parsedInitAttended = initialAttendedText.toIntOrNull() ?: 0
    val parsedInitTotal = initialTotalText.toIntOrNull() ?: 0
    val offsetValid = parsedInitAttended <= parsedInitTotal

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialCourse == null) "Add Course" else "Edit Course",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().take(12) },
                    label = { Text("Course Code (e.g. CS301)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("course_code_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Course Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("course_name_input")
                )
                OutlinedTextField(
                    value = shortName,
                    onValueChange = { shortName = it.take(24) },
                    label = { Text("Short name (Optional)") },
                    placeholder = { Text("Falls back to course code if blank") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("course_short_name_input")
                )
                ProfessorAutocompleteField(
                    value = professor,
                    onValueChange = { professor = it },
                    savedProfessors = savedProfessors,
                    label = "Professor (Optional)",
                    testTagName = "course_professor_input"
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Credits", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        presetCredits.forEach { cr ->
                            val label = AcademicCalculator.formatCredits(cr)
                            val isSelected = !isCustomCredits && selectedPresetCredit != null && abs(selectedPresetCredit!! - cr) < 0.0001
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    isCustomCredits = false
                                    selectedPresetCredit = cr
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier.testTag("credit_preset_$label")
                            )
                        }
                        FilterChip(
                            selected = isCustomCredits,
                            onClick = {
                                if (!isCustomCredits) {
                                    isCustomCredits = true
                                    if (customCreditsText.isBlank()) {
                                        customCreditsText = selectedPresetCredit?.let { AcademicCalculator.formatCredits(it) } ?: ""
                                    }
                                }
                            },
                            label = {
                                Text(
                                    text = "Custom",
                                    fontWeight = if (isCustomCredits) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier.testTag("credit_preset_custom")
                        )
                    }

                    if (isCustomCredits) {
                        OutlinedTextField(
                            value = customCreditsText,
                            onValueChange = { raw ->
                                val filtered = buildString {
                                    var dotSeen = false
                                    for (ch in raw) {
                                        if (ch.isDigit()) {
                                            append(ch)
                                        } else if (ch == '.' && !dotSeen) {
                                            dotSeen = true
                                            append(ch)
                                        }
                                    }
                                }.take(6)
                                customCreditsText = filtered
                            },
                            label = { Text("Custom Credits") },
                            placeholder = { Text("e.g. 0.5, 1.5, 2.5") },
                            singleLine = true,
                            isError = !creditsValid,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                            supportingText = if (!creditsValid) {
                                { Text("Enter a valid credit value ≥ 0") }
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_credits_input")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isLab,
                        onClick = { isLab = false },
                        label = {
                            Text(
                                "Theory (50/50)",
                                fontWeight = if (!isLab) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = isLab,
                        onClick = { isLab = true },
                        label = {
                            Text(
                                "Lab (60/40)",
                                fontWeight = if (isLab) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                var offsetExpanded by remember(initialCourse) {
                    mutableStateOf((initialCourse?.initialTotal ?: 0) > 0 || (initialCourse?.initialAttended ?: 0) > 0)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { offsetExpanded = !offsetExpanded }
                                .padding(vertical = 2.dp)
                                .testTag("course_offset_expand_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Starting Attendance (Mid-Sem Offset)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (parsedInitTotal > 0) {
                                        "Starting with $parsedInitAttended / $parsedInitTotal classes"
                                    } else {
                                        "Optional • Sync past classes if starting mid-semester"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (parsedInitTotal > 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Icon(
                                imageVector = if (offsetExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (offsetExpanded) "Collapse starting attendance" else "Expand starting attendance",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        AnimatedVisibility(visible = offsetExpanded) {
                            Column(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = initialAttendedText,
                                        onValueChange = { raw ->
                                            initialAttendedText = raw.filter { it.isDigit() }.take(4)
                                        },
                                        label = { Text("Already Attended", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        placeholder = { Text("0") },
                                        singleLine = true,
                                        isError = !offsetValid,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("course_initial_attended_input")
                                    )
                                    OutlinedTextField(
                                        value = initialTotalText,
                                        onValueChange = { raw ->
                                            initialTotalText = raw.filter { it.isDigit() }.take(4)
                                        },
                                        label = { Text("Already Held", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        placeholder = { Text("0") },
                                        singleLine = true,
                                        isError = !offsetValid,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("course_initial_total_input")
                                    )
                                }
                                if (!offsetValid) {
                                    Text(
                                        text = "Already Attended cannot exceed Already Held",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                } else {
                                    Text(
                                        text = "Added automatically to your total attended and held counts.",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Subject Exam Dates (Optional)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    OptionalDatePickerRow(
                        label = "Mid-Sem Exam Date",
                        epochDay = midSemExamEpochDay,
                        onPickClick = { pickingExamTarget = "MID_SEM" },
                        onClearClick = { midSemExamEpochDay = null },
                        testTagPrefix = "course_midsem_exam_date"
                    )
                    OptionalDatePickerRow(
                        label = "End-Sem Exam Date",
                        epochDay = endSemExamEpochDay,
                        onPickClick = { pickingExamTarget = "END_SEM" },
                        onClearClick = { endSemExamEpochDay = null },
                        testTagPrefix = "course_endsem_exam_date"
                    )
                }

                if (initialCourse != null && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(initialCourse)
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Course", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedCode = code.trim()
                    val trimmedName = name.trim()
                    val finalCredits = resolvedCredits
                    if (trimmedCode.isNotEmpty() && trimmedName.isNotEmpty() && offsetValid && finalCredits != null) {
                        val updated = (initialCourse ?: CourseEntity(
                            semesterId = semesterId,
                            code = trimmedCode,
                            name = trimmedName
                        )).copy(
                            code = trimmedCode,
                            name = trimmedName,
                            shortName = shortName.trim(),
                            professorName = professor.trim(),
                            credits = finalCredits,
                            isLab = isLab,
                            initialAttended = parsedInitAttended,
                            initialTotal = parsedInitTotal,
                            midSemExamEpochDay = midSemExamEpochDay,
                            endSemExamEpochDay = endSemExamEpochDay
                        )
                        onSave(updated)
                        onDismiss()
                    }
                },
                enabled = code.isNotBlank() && name.isNotBlank() && offsetValid && creditsValid,
                modifier = Modifier.testTag("save_course_button")
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", fontWeight = FontWeight.SemiBold) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseTonalAttendanceRow(
    activeStatus: String?,
    onSelectStatus: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTagPrefix: String = "att"
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()
    var flashStatus by remember { mutableStateOf<String?>(null) }
    var flashTick by remember { mutableIntStateOf(0) }
    var pulseIdx by remember { mutableStateOf<Int?>(null) }
    var pulseTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(flashTick) {
        if (flashStatus != null) {
            delay(360L)
            flashStatus = null
        }
    }
    LaunchedEffect(pulseTick) {
        if (pulseIdx != null) {
            delay(260L)
            pulseIdx = null
        }
    }

    val interactionSources = remember { List(3) { MutableInteractionSource() } }
    val pressed0 by interactionSources[0].collectIsPressedAsState()
    val pressed1 by interactionSources[1].collectIsPressedAsState()
    val pressed2 by interactionSources[2].collectIsPressedAsState()
    val pressedStates = listOf(pressed0, pressed1, pressed2)
    val pressedIdx = pressedStates.indexOfFirst { it }.takeIf { it >= 0 }
    val focusIdx = pressedIdx ?: pulseIdx

    val items = AttendancePillOrder.map { (statusKey, label) ->
        val suffix = when (statusKey) {
            AttendanceStatus.CANCELLED -> "cancelled"
            AttendanceStatus.ABSENT -> "absent"
            else -> "present"
        }
        Triple(statusKey, label, "${testTagPrefix}_$suffix")
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { idx, (statusKey, label, tag) ->
            val normalizedActive = activeStatus?.let(AttendanceStatus::normalize)
            val isSelected = normalizedActive == statusKey
            val isPressed = pressedStates[idx]
            val isFlashing = flashStatus == statusKey
            val isFocused = focusIdx == idx
            val isActive = isSelected || isFlashing || isPressed

            val (activeBg, activeFg) = ext.attendanceActiveColors(statusKey)

            val pillBg = if (isActive) activeBg else cs.surfaceContainerHigh
            val pillFg = if (isActive) activeFg else cs.onSurfaceVariant
            val pillWeight by animateFloatAsState(
                targetValue = when {
                    isFocused -> 1.14f
                    focusIdx != null -> 0.93f
                    else -> 1f
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "coursePillWeight"
            )
            val pillNudge by animateDpAsState(
                targetValue = when {
                    focusIdx == null || isFocused -> 0.dp
                    idx < focusIdx -> (-3.5).dp
                    else -> 3.5.dp
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "coursePillNudge"
            )
            val pillScale by animateFloatAsState(
                targetValue = if (isPressed) 0.96f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "coursePillScale"
            )
            val pillCorner by animateDpAsState(
                targetValue = if (isSelected || isFlashing || isPressed) 18.dp else 14.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "coursePillCorner"
            )
            val shape = RoundedCornerShape(pillCorner.coerceAtLeast(0.dp))

            val tooltipLabel = attendanceStatusTooltipLabel(statusKey)
            val showCancelIcon = statusKey == AttendanceStatus.CANCELLED
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                    positioning = TooltipAnchorPosition.Above
                ),
                tooltip = {
                    PlainTooltip {
                        Text(text = tooltipLabel)
                    }
                },
                state = rememberTooltipState(),
                modifier = Modifier
                    .weight(pillWeight.coerceAtLeast(0.5f))
                    .testTag(tag)
            ) {
                Surface(
                    shape = shape,
                    color = pillBg,
                    border = if (!isActive) {
                        BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
                    } else {
                        null
                    },
                    shadowElevation = if (isSelected || isFlashing) 2.dp else 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(x = pillNudge)
                        .graphicsLayer {
                            scaleX = pillScale
                            scaleY = pillScale
                        }
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(shape)
                        .semantics {
                            contentDescription = tooltipLabel
                        }
                        .clickable(
                            enabled = enabled,
                            interactionSource = interactionSources[idx],
                            indication = null
                        ) {
                            haptics.forAttendanceStatus(statusKey)
                            pulseIdx = idx
                            pulseTick++
                            if (activeStatus == null) {
                                flashStatus = statusKey
                                flashTick++
                            }
                            onSelectStatus(statusKey)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (showCancelIcon) {
                            Icon(
                                imageVector = Icons.Rounded.Cancel,
                                contentDescription = null,
                                tint = pillFg,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected || isFlashing) FontWeight.ExtraBold else FontWeight.Bold,
                                fontSize = 12.5.sp
                            ),
                            color = pillFg,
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

@Composable
private fun WeekendDaySwapCard(
    selectedDate: LocalDate,
    selectedSwap: DayOfWeek?,
    isReadOnly: Boolean,
    hasTimelineItems: Boolean,
    onSelectSwap: (DayOfWeek?) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()
    val weekdayChoices = remember {
        listOf(
            DayOfWeek.MONDAY to "Mon",
            DayOfWeek.TUESDAY to "Tue",
            DayOfWeek.WEDNESDAY to "Wed",
            DayOfWeek.THURSDAY to "Thu",
            DayOfWeek.FRIDAY to "Fri"
        )
    }
    val swappedFullName = remember(selectedSwap) {
        selectedSwap?.getDisplayName(TextStyle.FULL, Locale.getDefault())
    }
    val containerColor = if (selectedSwap != null) {
        cs.secondaryContainer.copy(alpha = 0.72f)
    } else {
        ext.cardSurface
    }
    val titleColor = if (selectedSwap != null) cs.onSecondaryContainer else cs.onSurface
    val subColor = if (selectedSwap != null) {
        cs.onSecondaryContainer.copy(alpha = 0.8f)
    } else {
        cs.onSurfaceVariant
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekend_swap_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (selectedSwap != null) cs.primary else cs.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = null,
                        tint = if (selectedSwap != null) cs.onPrimary else cs.onPrimaryContainer,
                        modifier = Modifier
                            .size(18.dp)
                            .expressiveIconTap(
                                type = IconAnimationType.CLOCK_TICK,
                                tapTrigger = selectedSwap
                            )
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (swappedFullName != null) {
                            "Following $swappedFullName's schedule"
                        } else {
                            "Swap day"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag(
                            if (selectedSwap != null) "weekend_swap_banner" else "weekend_swap_title"
                        )
                    )
                    Text(
                        text = if (swappedFullName != null) {
                            "${selectedDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())} follows $swappedFullName's classes"
                        } else {
                            "Follow a weekday timetable?"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = subColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (selectedSwap != null) {
                    val resetInteraction = remember { MutableInteractionSource() }
                    TextButton(
                        enabled = !isReadOnly,
                        onClick = {
                            haptics.tick()
                            onSelectSwap(null)
                        },
                        interactionSource = resetInteraction,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("weekend_swap_reset")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RestartAlt,
                            contentDescription = "Reset swap",
                            modifier = Modifier
                                .size(15.dp)
                                .expressiveIconTap(
                                    type = IconAnimationType.CLOCK_TICK,
                                    interactionSource = resetInteraction,
                                    enabled = !isReadOnly
                                )
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isReadOnly) 0.5f else 1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                weekdayChoices.forEach { (dow, shortLabel) ->
                    val isSelected = selectedSwap == dow
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) cs.primary else cs.surfaceContainerHigh,
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !isReadOnly) {
                                haptics.tick()
                                onSelectSwap(if (isSelected) null else dow)
                            }
                            .testTag("weekend_swap_${dow.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = shortLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
                                ),
                                color = if (isSelected) cs.onPrimary else cs.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (swappedFullName != null && !hasTimelineItems) {
                Text(
                    text = "No classes scheduled on $swappedFullName's timetable.",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = subColor
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddExtraClassBottomSheet(
    courses: List<CourseEntity>,
    selectedDate: LocalDate,
    use24Hour: Boolean,
    onDismiss: () -> Unit,
    onSave: (CourseEntity, String, Int, Int, String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCourseId by remember(courses) { mutableStateOf(courses.first().id) }
    val selectedCourse = courses.firstOrNull { it.id == selectedCourseId } ?: courses.first()
    var courseMenuExpanded by remember { mutableStateOf(false) }
    var selectedComponent by remember(selectedCourse.id) {
        mutableStateOf(if (selectedCourse.isLab) ComponentType.LAB else ComponentType.LECTURE)
    }
    var startMinutes by remember { mutableIntStateOf(9 * 60) }
    var endMinutes by remember { mutableIntStateOf(9 * 60 + 50) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }
    var noteText by remember { mutableStateOf("") }

    val durationMinutes = (endMinutes - startMinutes).coerceAtLeast(0)
    val isTimeValid = endMinutes > startMinutes
    val applyDuration = { targetMinutes: Int ->
        val maxEnd = 23 * 60 + 59
        if (startMinutes + targetMinutes <= maxEnd) {
            endMinutes = startMinutes + targetMinutes
        } else {
            endMinutes = maxEnd
            startMinutes = (maxEnd - targetMinutes).coerceAtLeast(0)
        }
    }

    if (pickingStart) {
        UniDeckTimePickerDialog(
            title = "Start Time",
            initialMinutes = startMinutes,
            is24Hour = use24Hour,
            onDismiss = { pickingStart = false },
            onConfirm = { picked ->
                val preservedDuration = (endMinutes - startMinutes).takeIf { it > 0 } ?: 50
                val clampedStart = picked.coerceAtMost(23 * 60 + 58)
                startMinutes = clampedStart
                endMinutes = (clampedStart + preservedDuration).coerceIn(clampedStart + 1, 23 * 60 + 59)
                pickingStart = false
            }
        )
    }

    if (pickingEnd) {
        UniDeckTimePickerDialog(
            title = "End Time",
            initialMinutes = endMinutes,
            is24Hour = use24Hour,
            onDismiss = { pickingEnd = false },
            onConfirm = { picked ->
                endMinutes = if (picked > startMinutes) picked else (startMinutes + 50).coerceAtMost(23 * 60 + 59)
                pickingEnd = false
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets.statusBars },
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Add Extra Class",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = selectedDate.format(DAY_LABEL_FORMATTER),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Course",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                ExposedDropdownMenuBox(
                    expanded = courseMenuExpanded,
                    onExpandedChange = { courseMenuExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedCourse.name,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        supportingText = if (selectedCourse.code.isNotBlank()) {
                            {
                                Text(
                                    text = selectedCourse.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            null
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseMenuExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                            .testTag("extra_class_course_dropdown")
                    )

                    ExposedDropdownMenu(
                        expanded = courseMenuExpanded,
                        onDismissRequest = { courseMenuExpanded = false },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = cs.surfaceContainerHigh,
                        tonalElevation = 0.dp,
                        shadowElevation = 4.dp,
                        modifier = Modifier.heightIn(max = 260.dp)
                    ) {
                        courses.forEach { course ->
                            val isSelected = course.id == selectedCourse.id
                            DropdownMenuItem(
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = course.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) cs.primary else cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (course.code.isNotBlank()) {
                                            Text(
                                                text = course.code,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    haptics.tick()
                                    selectedCourseId = course.id
                                    courseMenuExpanded = false
                                },
                                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                modifier = Modifier
                                    .background(
                                        if (isSelected) {
                                            cs.primaryContainer.copy(alpha = 0.45f)
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .testTag("extra_class_course_${course.id}")
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Session Type",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ComponentType.LECTURE to "Lecture",
                        ComponentType.LAB to "Lab",
                        ComponentType.TUTORIAL to "Tutorial"
                    ).forEach { (type, label) ->
                        FilterChip(
                            selected = selectedComponent == type,
                            onClick = {
                                haptics.tick()
                                selectedComponent = type
                            },
                            label = {
                                Text(
                                    label,
                                    fontWeight = if (selectedComponent == type) FontWeight.Bold else FontWeight.SemiBold
                                )
                            }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimePickerPill(
                        label = "Start",
                        formattedTime = AcademicCalculator.formatMinutes(startMinutes, use24Hour),
                        onClick = { pickingStart = true },
                        modifier = Modifier.weight(1f),
                        testTagName = "extra_class_start_time"
                    )
                    TimePickerPill(
                        label = "End",
                        formattedTime = AcademicCalculator.formatMinutes(endMinutes, use24Hour),
                        onClick = { pickingEnd = true },
                        modifier = Modifier.weight(1f),
                        testTagName = "extra_class_end_time"
                    )
                }

                ExtraClassDurationSliderCard(
                    durationMinutes = durationMinutes,
                    onDurationChange = { mins -> applyDuration(mins) },
                    onQuickSelect = { mins ->
                        haptics.tick()
                        applyDuration(mins)
                    }
                )
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { if (it.length <= 200) noteText = it },
                label = { Text("Note (optional)") },
                placeholder = { Text("e.g., Makeup lecture, Extra lab") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("extra_class_note_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    enabled = isTimeValid,
                    onClick = {
                        haptics.confirm()
                        onSave(
                            selectedCourse,
                            selectedComponent,
                            startMinutes,
                            endMinutes,
                            noteText.trim()
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_extra_class_button")
                ) {
                    Text("Add Class", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExtraClassDurationSliderCard(
    durationMinutes: Int,
    onDurationChange: (Int) -> Unit,
    onQuickSelect: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val durationStops = remember { listOf(30, 45, 50, 60, 90, 120, 180) }
    val nearestIndex = remember(durationMinutes) {
        durationStops.indices.minByOrNull { idx ->
            abs(durationStops[idx] - durationMinutes)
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
                            .testTag("extra_class_duration_badge")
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
                                size = Size(activeEnd, trackHeight),
                                cornerRadius = CornerRadius(cornerRadius, cornerRadius)
                            )
                        }

                        val inactiveStart = (thumbX + thumbGap).coerceAtMost(size.width)
                        val inactiveWidth = (size.width - inactiveStart).coerceAtLeast(0f)
                        if (inactiveWidth > 2f) {
                            drawRoundRect(
                                color = inactiveColor,
                                topLeft = Offset(inactiveStart, 0f),
                                size = Size(inactiveWidth, trackHeight),
                                cornerRadius = CornerRadius(cornerRadius, cornerRadius)
                            )
                        }

                        val dotRadius = 2.dp.toPx()
                        val lastIdx = durationStops.lastIndex.toFloat()
                        for (i in durationStops.indices) {
                            val stop = i / lastIdx
                            val x = (size.width * stop).coerceIn(dotRadius + 4f, size.width - dotRadius - 4f)
                            if (abs(x - thumbX) > thumbGap + dotRadius) {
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
                    .testTag("extra_class_duration_slider")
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
                            .testTag("extra_class_duration_preset_$stop")
                    )
                }
            }
        }
    }
}

@Composable
private fun LeavePlannerDialog(
    courses: List<CourseEntity>,
    schedules: List<com.unideck.app.data.local.ClassScheduleEntity>,
    allLogs: List<com.unideck.app.data.local.AttendanceLogEntity>,
    thresholdPercent: Int,
    semesterStartEpochDay: Long?,
    semesterEndEpochDay: Long?,
    holidayEpochDays: Set<Long>,
    examDates: List<ExamDateEntity>,
    weekendDaySwaps: Map<Long, String> = emptyMap(),
    onDismiss: () -> Unit
) {
    var leaveDays by remember { mutableIntStateOf(3) }
    val startDate = remember { LocalDate.now().plusDays(1) }
    val endDate = remember(startDate, leaveDays) { startDate.plusDays((leaveDays - 1).toLong().coerceAtLeast(0L)) }
    val impacts = remember(
        courses,
        schedules,
        allLogs,
        startDate,
        endDate,
        thresholdPercent,
        semesterStartEpochDay,
        semesterEndEpochDay,
        holidayEpochDays,
        examDates,
        weekendDaySwaps
    ) {
        AcademicCalculator.simulateMultiDayLeave(
            courses = courses,
            schedules = schedules,
            logs = allLogs,
            startDate = startDate,
            endDate = endDate,
            thresholdPercent = thresholdPercent,
            semesterStartEpochDay = semesterStartEpochDay,
            semesterEndEpochDay = semesterEndEpochDay,
            holidayEpochDays = holidayEpochDays,
            examDates = examDates,
            weekendDaySwaps = weekendDaySwaps
        )
    }
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Multi-Day Leave Simulator",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "If you take off $leaveDays ${if (leaveDays == 1) "day" else "days"} (${startDate.format(dateFmt)} – ${endDate.format(dateFmt)}):",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 2, 3, 5, 7).forEach { days ->
                        FilterChip(
                            selected = leaveDays == days,
                            onClick = { leaveDays = days },
                            label = {
                                Text(
                                    text = "${days}d",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        )
                    }
                }
                if (impacts.isEmpty()) {
                    Text(
                        text = "No scheduled classes fall in this range.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        impacts.forEach { impact ->
                            val bg = if (impact.dropsBelowTarget) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = bg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${impact.course.code} (-${impact.missedClasses})",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (impact.dropsBelowTarget) {
                                            Text(
                                                text = "Attend ${impact.classesNeededAfter} after to recover",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${"%.0f".format(impact.beforePct)}% → ${"%.0f".format(impact.afterPct)}%",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = if (impact.dropsBelowTarget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun MascotNotificationNudgeCard(
    species: String,
    message: String,
    onEnable: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.secondaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("mascot_notification_nudge_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimalCompanionView(
                species = species,
                interactive = false,
                showBackdrop = true,
                modifier = Modifier.size(54.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSecondaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onEnable,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("mascot_nudge_enable")
                    ) {
                        Text(
                            text = "Enable",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                    TextButton(
                        onClick = onLater,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("mascot_nudge_later")
                    ) {
                        Text(
                            text = "Later",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}
