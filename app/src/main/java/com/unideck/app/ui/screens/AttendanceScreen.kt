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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.Undo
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
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.SwapHoriz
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.blur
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
import com.unideck.app.data.local.DEFAULT_ATTENDANCE_TARGET_PERCENT
import com.unideck.app.data.local.resolvedAttendanceTarget
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.HolidaySpan
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.formatDateRange
import com.unideck.app.data.prefs.AcademicMilestoneItem
import com.unideck.app.data.prefs.AcademicNoteItem
import com.unideck.app.data.prefs.AcademicTaskItem
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.domain.SkipTomorrowCourseRisk
import com.unideck.app.domain.SkipTomorrowEvaluation
import com.unideck.app.domain.SkipTomorrowEvaluator
import com.unideck.app.ui.components.ClearImeFocusOnDispose
import com.unideck.app.ui.components.SheetImeContainer
import com.unideck.app.ui.components.bringIntoViewOnFocusWithMargin
import com.unideck.app.domain.SkipTomorrowSeverity
import com.unideck.app.domain.syllabusReadinessPercent
import com.unideck.app.domain.SkipTomorrowSuppressReason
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
import com.unideck.app.ui.components.UndoRoundedLoopIcon
import com.unideck.app.ui.components.UniDeckDatePickerDialog
import com.unideck.app.ui.components.UniDeckTimePickerDialog
import com.unideck.app.ui.components.attendanceActiveColors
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
    "Psst - class reminders are off! Turn them on so you don't miss attendance.",
    "Still no alerts? Let me ping you 10m before class!",
    "Don't risk a bunk slip-up - enable notifications.",
    "Alerts are muted right now - tap Enable so I can keep you on track!"
)

private fun companionDayLines(speciesKey: String, dayType: String): List<String> =
    when (speciesKey) {
        "cat" -> when (dayType) {
            "HOLIDAY" -> listOf(
                "Purr-fect day off! Curl up and enjoy every quiet minute.",
                "Zero lectures today - claim the coziest sunbeam.",
                "Holiday naps are strictly recommended by your Study Buddy.",
                "Stretch, snack, and soak up the calm today."
            )
            "SEMESTER_BREAK" -> listOf(
                "You landed on your paws this semester - enjoy the break!",
                "Long nap season is officially open. You earned it.",
                "No deadlines chasing you today - just pure cozy vibes.",
                "Rest well now so next semester feels effortless."
            )
            else -> listOf(
                "A wide-open day! Stretch out and move at your own pace.",
                "No classes on the radar - perfect for a slow, cozy recharge.",
                "Purr-fect time for a hobby, a walk, or an extra nap.",
                "Breathe easy - quiet days make the busy ones lighter."
            )
        }
        "bee" -> when (dayType) {
            "HOLIDAY" -> listOf(
                "No buzzing to class today - enjoy the sweet holiday!",
                "Even the busiest bees take a sunny break in the garden.",
                "Pollinate your joy today - zero lectures on the schedule!",
                "Rest your wings and soak up the good vibes."
            )
            "SEMESTER_BREAK" -> listOf(
                "What a harvest of hard work - enjoy your semester break!",
                "Time to hang up the backpack and enjoy sweet calm days.",
                "You kept buzzing all term - now rest those wings.",
                "Great seasons grow from good rest. Enjoy every day!"
            )
            else -> listOf(
                "Clear skies and no classes - buzz gently today!",
                "A calm flower patch of a day. Rest up and recharge.",
                "No rush anywhere - savor the quiet hum of a free day.",
                "Little breaks keep your wings strong for what's next."
            )
        }
        "penguin" -> when (dayType) {
            "HOLIDAY" -> listOf(
                "Happy day off! Waddle slow and enjoy the chill vibes.",
                "No lectures today - grab a warm drink and stay cozy.",
                "Slide into a peaceful holiday. You deserve every bit!",
                "Cool breeze, zero classes, maximum comfort today."
            )
            "SEMESTER_BREAK" -> listOf(
                "You glided through the semester - enjoy the break!",
                "Time for cool, unhurried mornings and long cozy rests.",
                "No early alarms calling - celebrate how far you've come.",
                "Recharge in the calm before the next big adventure."
            )
            else -> listOf(
                "Smooth ice ahead - no classes scheduled today.",
                "Waddle at your own pace and enjoy the open day.",
                "A crisp, quiet free day to rest, read, or relax.",
                "Take a deep breath - you're doing great, really."
            )
        }
        else -> when (dayType) { // rabbit (default)
            "HOLIDAY" -> listOf(
                "Hop into a happy day off - zero classes today!",
                "Time to slow down, sip something warm, and smile.",
                "Holiday magic is on - enjoy every cozy moment.",
                "Rest your paws today; tomorrow can wait."
            )
            "SEMESTER_BREAK" -> listOf(
                "You hopped across the finish line - enjoy your break!",
                "Proud of every step you took this term. Rest up!",
                "Bright, quiet days ahead - soak in the breather.",
                "Great energy grows from gentle rest. You earned this."
            )
            else -> listOf(
                "A wide-open free day - hop gently and recharge!",
                "No lectures today, just calm space to breathe.",
                "Pick one small thing that makes you smile today.",
                "Quiet days are the secret fuel for bright weeks."
            )
        }
    }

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
    onMarkUndoSingleEntryHintShown: () -> Unit = {},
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
    isArchivedSemester: Boolean = false,
    onOpenArchivedSemesterCourses: (Long) -> Unit = {},
    canUndo: Boolean = false,
    onUndoLastAttendanceMark: () -> Unit = {},
    onMarkTimelineItem: (DailyTimelineItem, Long, String) -> Unit = { item, epochDay, status ->
        onMarkScheduledClass(item.course, epochDay, item.componentType, status)
    },
    onCreateExtraClass: (CourseEntity, String, Int, Int, String) -> Unit = { _, _, _, _, _ -> },
    onDeleteExtraClass: (DailyTimelineItem) -> Unit = {},
    onSetWeekendDaySwap: (Long, DayOfWeek?) -> Unit = { _, _ -> },
    onSaveHolidayRange: (Long, Long, String) -> Unit = { _, _, _ -> },
    onClearHolidayRange: (Long, Long) -> Unit = { _, _ -> },
    openExtraClassTrigger: Int = 0,
    fabMenuExpanded: Boolean = false,
    onFabMenuExpandedChange: (Boolean) -> Unit = {},
    onScrollActiveChanged: (Boolean) -> Unit = {},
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
    var showLeaveSimulatorDialog by remember { mutableStateOf(false) }
    var leaveSimulatorStartDate by remember { mutableStateOf<LocalDate?>(null) }
    var leaveSimulatorInitialDays by remember { mutableIntStateOf(1) }
    var showSkipTomorrowModal by remember { mutableStateOf(false) }
    val haptics = rememberUniDeckHaptics()
    val listState = androidx.compose.runtime.key(activeSemester?.id) { rememberLazyListState() }
    val isScrollingDown = rememberIsScrollingDown(
        listState = listState,
        resetKey = selectedSubTab to activeSemester?.id
    )

    LaunchedEffect(listState, isScrollingDown) {
        snapshotFlow {
            Triple(
                listState.isScrollInProgress,
                listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0,
                isScrollingDown
            )
        }.collect { (scrolling, atTop, scrollingDown) ->
            if (scrolling) {
                onFabMenuExpandedChange(false)
            }
            val shouldHideFab = when {
                atTop -> false
                scrollingDown -> true
                scrolling -> true
                else -> false
            }
            if (shouldHideFab) {
                onScrollActiveChanged(true)
            } else {
                delay(180L)
                onScrollActiveChanged(false)
            }
        }
    }

    LaunchedEffect(selectedSubTab, isReadOnly) {
        onFabMenuExpandedChange(false)
        if (selectedSubTab != 1) {
            showLeavePlannerDialog = false
        }
    }
    BackHandler(enabled = fabMenuExpanded) {
        onFabMenuExpandedChange(false)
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

    if (showLeaveSimulatorDialog || showLeavePlannerDialog) {
        val isSimulator = showLeaveSimulatorDialog
        val dialogStartDate = if (isSimulator) {
            leaveSimulatorStartDate ?: today.plusDays(1)
        } else {
            today.plusDays(1)
        }
        val dialogInitialDays = if (isSimulator) leaveSimulatorInitialDays else 3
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
            initialStartDate = dialogStartDate,
            initialLeaveDays = dialogInitialDays,
            onDismiss = {
                if (isSimulator) {
                    showLeaveSimulatorDialog = false
                    leaveSimulatorStartDate = null
                    leaveSimulatorInitialDays = 1
                } else {
                    showLeavePlannerDialog = false
                }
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

    val skipForecast = remember(
        isArchivedSemester,
        activeSemester,
        courses,
        schedules,
        projection.oneOffClasses,
        allLogs,
        holidays,
        projection.examDates,
        preferences,
        selectedDate,
        today
    ) {
        if (isArchivedSemester || activeSemester == null || courses.isEmpty()) {
            null
        } else {
            SkipTomorrowEvaluator.evaluate(
                activeSemester = activeSemester,
                courses = courses,
                schedules = schedules,
                oneOffClasses = projection.oneOffClasses,
                allLogs = allLogs,
                holidays = holidays,
                preferences = preferences,
                selectedDate = selectedDate,
                referenceToday = today,
                examDates = projection.examDates
            )
        }
    }
    var lastDisplayedSkipForecast by remember { mutableStateOf<SkipTomorrowEvaluation?>(null) }
    if (skipForecast != null && skipForecast.isVisible) {
        lastDisplayedSkipForecast = skipForecast
    }
    val isSkipModalVisible = showSkipTomorrowModal && skipForecast?.isVisible == true
    LaunchedEffect(skipForecast?.isVisible) {
        if (skipForecast?.isVisible != true && showSkipTomorrowModal) {
            showSkipTomorrowModal = false
        }
    }
    val supportsOsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val skipModalBlurRadius by animateDpAsState(
        targetValue = if (isSkipModalVisible && supportsOsBlur) 12.dp else 0.dp,
        animationSpec = tween(durationMillis = 220),
        label = "skip_modal_backdrop_blur"
    )
    val skipModalScrimAlpha by animateFloatAsState(
        targetValue = if (isSkipModalVisible) {
            if (supportsOsBlur) 0.42f else 0.6f
        } else {
            0f
        },
        animationSpec = tween(durationMillis = 220),
        label = "skip_modal_backdrop_scrim"
    )
    BackHandler(enabled = isSkipModalVisible) {
        showSkipTomorrowModal = false
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .then(
                    if (supportsOsBlur && skipModalBlurRadius > 0.dp) {
                        Modifier.blur(skipModalBlurRadius)
                    } else {
                        Modifier
                    }
                ),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = when {
                    selectedSubTab == 0 && selectedDate != today -> maxOf(184.dp, bottomBarInset + 88.dp)
                    selectedSubTab == 0 -> maxOf(168.dp, bottomBarInset + 76.dp)
                    else -> maxOf(148.dp, bottomBarInset + 72.dp)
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

            if (isArchivedSemester && activeSemester != null) {
                item(key = "archived_semester_summary_card", contentType = "archived_summary") {
                    val finalStats = projection.overallStats
                    val finalPctText = if (finalStats.totalCounted == 0) {
                        "--"
                    } else {
                        PercentageFormatter.formatOverall(finalStats.present, finalStats.totalCounted)
                    }
                    Surface(
                        onClick = {
                            haptics.tick()
                            onOpenArchivedSemesterCourses(activeSemester.id)
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .testTag("archived_semester_summary_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = activeSemester.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                                ) {
                                    Text(
                                        text = "Archived",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = "View archived courses",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = activeSemester.formatDateRange(),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Final: $finalPctText • ${finalStats.present}/${finalStats.totalCounted} classes • ${courses.size} ${if (courses.size == 1) "course" else "courses"}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            } else {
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

                    if (timelineItems.isEmpty()) {
                        if (skipForecast?.isVisible == true && selectedWeekendSwap == null) {
                            item(key = "day_schedule_header_empty_skip", contentType = "day_schedule_header") {
                                val dateLabel = remember(selectedDate, today) {
                                    if (selectedDate == today) "Today" else selectedDate.format(DAY_LABEL_FORMATTER)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp, bottom = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = dateLabel,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    )
                                    SkipTomorrowTriggerButton(
                                        evaluation = skipForecast,
                                        onClick = {
                                            haptics.tick()
                                            showSkipTomorrowModal = true
                                        }
                                    )
                                }
                            }
                        }
                        if (selectedWeekendSwap == null) {
                            val primaryExam = selectedDayExams.firstOrNull() ?: selectedDayExam
                            val dateHeadingPrefix = selectedDate.format(DAY_LABEL_FORMATTER)
                            val speciesKey = preferences.selectedCompanion.trim().lowercase()
                            val emptyKey: String
                            val emptyTitle: String
                            val emptySubtitle: String
                            val emptySupportLines: List<String>
                            val emptyOutsideSemester: Boolean
                            val emptyModifier: Modifier
                            when {
                                primaryExam != null -> {
                                    emptyKey = "exam_day_empty_${primaryExam.id}"
                                    emptyTitle = "$dateHeadingPrefix • ${primaryExam.label.ifBlank { "Exam Day" }}"
                                    emptySubtitle = "Regular classes are paused - breathe easy, you've got this!"
                                    emptySupportLines = listOf(
                                        "You've prepared for this - trust yourself!",
                                        "Stay hydrated and take it one question at a time.",
                                        "Rooting for you all the way today!"
                                    )
                                    emptyOutsideSemester = false
                                    emptyModifier = Modifier
                                }
                                selectedHoliday != null -> {
                                    val cleanHolidayName = selectedHoliday.name.trim()
                                    val holidaySuffix = if (cleanHolidayName.isEmpty() || cleanHolidayName.equals("Holiday", ignoreCase = true)) {
                                        "Day Off"
                                    } else {
                                        cleanHolidayName
                                    }
                                    emptyKey = "holiday_empty_${selectedHoliday.id}"
                                    emptyTitle = "$dateHeadingPrefix • $holidaySuffix"
                                    emptySupportLines = companionDayLines(speciesKey, "HOLIDAY")
                                    emptySubtitle = emptySupportLines.first()
                                    emptyOutsideSemester = false
                                    emptyModifier = Modifier
                                }
                                !isWithinSemester || isReadOnly -> {
                                    emptyKey = "outside_semester_empty"
                                    emptyTitle = "$dateHeadingPrefix • Semester Break"
                                    emptySupportLines = companionDayLines(speciesKey, "SEMESTER_BREAK")
                                    emptySubtitle = emptySupportLines.first()
                                    emptyOutsideSemester = true
                                    emptyModifier = Modifier.testTag("outside_semester_banner")
                                }
                                else -> {
                                    emptyKey = "no_classes_today"
                                    emptyTitle = "$dateHeadingPrefix • Free Day"
                                    emptySupportLines = companionDayLines(speciesKey, "FREE_DAY")
                                    emptySubtitle = emptySupportLines.first()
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (skipForecast?.isVisible == true) {
                                        SkipTomorrowTriggerButton(
                                            evaluation = skipForecast,
                                            onClick = {
                                                haptics.tick()
                                                showSkipTomorrowModal = true
                                            }
                                        )
                                    }
                                    if (!isArchivedSemester) {
                                        val undoBg = if (canUndo) cs.secondaryContainer else cs.surfaceContainerHigh
                                        val undoFg = if (canUndo) cs.onSecondaryContainer else cs.onSurfaceVariant
                                        var showUndoHintPopup by remember { mutableStateOf(false) }
                                        val undoDensity = LocalDensity.current
                                        val undoPopupOffset = remember(undoDensity) {
                                            with(undoDensity) { IntOffset(x = 0, y = 42.dp.roundToPx()) }
                                        }
                                        Box(contentAlignment = Alignment.Center) {
                                            Surface(
                                                shape = CircleShape,
                                                color = undoBg,
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .alpha(if (canUndo) 1f else 0.38f)
                                                    .clip(CircleShape)
                                                    .clickable(
                                                        enabled = canUndo && !isReadOnly,
                                                        onClick = {
                                                            haptics.tick()
                                                            if (!preferences.undoSingleEntryHintShown) {
                                                                showUndoHintPopup = true
                                                                onMarkUndoSingleEntryHintShown()
                                                            }
                                                            onUndoLastAttendanceMark()
                                                        }
                                                    )
                                                    .testTag("today_undo_attendance_button")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = UndoRoundedLoopIcon,
                                                        contentDescription = "Undo last attendance mark",
                                                        tint = undoFg,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }

                                            if (showUndoHintPopup) {
                                                Popup(
                                                    alignment = Alignment.TopEnd,
                                                    offset = undoPopupOffset,
                                                    onDismissRequest = { showUndoHintPopup = false },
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
                                                            .testTag("undo_single_entry_hint_tooltip")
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
                                                                            imageVector = UndoRoundedLoopIcon,
                                                                            contentDescription = null,
                                                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                            modifier = Modifier.size(14.dp)
                                                                        )
                                                                    }
                                                                }
                                                                Text(
                                                                    text = "One entry at a time",
                                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
                                                            }
                                                            Spacer(modifier = Modifier.height(6.dp))
                                                            Text(
                                                                text = "Undo reverts one entry at a time.",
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
                                                                        showUndoHintPopup = false
                                                                    },
                                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                                    modifier = Modifier.testTag("undo_single_entry_hint_got_it")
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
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

                                if (!isArchivedSemester && (isWeekendDay || selectedWeekendSwap != null)) {
                                    var showSwapMenu by remember { mutableStateOf(false) }
                                    val swapLabel = selectedWeekendSwap?.let {
                                        "Swapped: ${it.getDisplayName(TextStyle.SHORT, Locale.getDefault())}"
                                    } ?: "Swap day"
                                    val cs = MaterialTheme.colorScheme
                                    val swapBg = if (selectedWeekendSwap != null) cs.secondaryContainer else cs.surfaceContainerHigh
                                    val swapFg = if (selectedWeekendSwap != null) cs.onSecondaryContainer else cs.onSurfaceVariant
                                    @OptIn(ExperimentalFoundationApi::class)
                                    Box {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = swapBg,
                                            modifier = Modifier
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .combinedClickable(
                                                    onClick = {
                                                        haptics.tick()
                                                        showSwapMenu = true
                                                    },
                                                    onLongClick = {
                                                        haptics.tick()
                                                        showSwapMenu = true
                                                    }
                                                )
                                                .testTag("today_swap_day_pill")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.SwapHoriz,
                                                    contentDescription = "Swap day schedule",
                                                    tint = swapFg,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = swapLabel,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = swapFg,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = showSwapMenu,
                                            onDismissRequest = { showSwapMenu = false }
                                        ) {
                                            listOf(
                                                DayOfWeek.MONDAY,
                                                DayOfWeek.TUESDAY,
                                                DayOfWeek.WEDNESDAY,
                                                DayOfWeek.THURSDAY,
                                                DayOfWeek.FRIDAY,
                                                DayOfWeek.SATURDAY
                                            ).forEach { dow ->
                                                DropdownMenuItem(
                                                    text = { Text(dow.getDisplayName(TextStyle.SHORT, Locale.getDefault())) },
                                                    onClick = {
                                                        showSwapMenu = false
                                                        haptics.tick()
                                                        onSetWeekendDaySwap(selectedEpochDay, dow)
                                                    }
                                                )
                                            }
                                            if (selectedWeekendSwap != null) {
                                                DropdownMenuItem(
                                                    text = { Text("Clear swap") },
                                                    onClick = {
                                                        showSwapMenu = false
                                                        haptics.tick()
                                                        onSetWeekendDaySwap(selectedEpochDay, null)
                                                    }
                                                )
                                            }
                                        }
                                    }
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
                                    text = "Add your courses to track equal-weight attendance, plan safe bunks, record exam scores, and simulate SGPA - 100% offline.",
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
                                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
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
                                            text = if (overallStats.totalCounted == 0) "--" else PercentageFormatter.formatOverall(overallStats.present, overallStats.totalCounted),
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
                                        strokeWidth = 7.dp,
                                        present = overallStats.present,
                                        total = overallStats.totalCounted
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

                        itemsIndexed(
                            items = courses,
                            key = { _, course -> course.id },
                            contentType = { _, _ -> "course_card" }
                        ) { idx, course ->
                            val stats = courseStatsMap[course.id] ?: emptyStats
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
                            val syllabusReadiness = remember(course.syllabusJson, preferences.syllabusProgressMode) {
                                course.syllabusReadinessPercent(preferences.syllabusProgressMode)
                            }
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
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = course.code,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.align(Alignment.CenterVertically)
                                            )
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
                                            if (syllabusReadiness != null) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                                ) {
                                                    Text(
                                                        text = "Syllabus $syllabusReadiness%",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontFeatureSettings = TABULAR_NUMS
                                                        ),
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = course.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (isArchivedSemester) {
                                                "${stats.present}/${stats.totalCounted} classes"
                                            } else {
                                                "${stats.present}/${stats.totalCounted} • ${stats.statusHint}"
                                            },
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
                                    if (!isReadOnly) {
                                        IconButton(
                                            onClick = onEditClick,
                                            modifier = Modifier.testTag("edit_course_${course.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "Edit ${course.name}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    CircularAttendanceRing(
                                        percentage = stats.percentage,
                                        health = stats.health,
                                        hasData = stats.totalCounted > 0,
                                        size = 54.dp,
                                        strokeWidth = 5.dp,
                                        present = stats.present,
                                        total = stats.totalCounted
                                    )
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

        // Subtle scrim when docked quick-action menu is expanded on Today tab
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
                    ) { onFabMenuExpandedChange(false) }
            )
        }

        // Stacked quick-action pills rendered directly above the docked circular `+` button on Today tab
        if (!isReadOnly && activeSubTab == 0) {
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
                visible = fabMenuExpanded,
                enter = fadeIn(tween(150)) +
                    expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        expandFrom = Alignment.Bottom
                    ),
                exit = fadeOut(tween(120)) +
                    shrinkVertically(
                        animationSpec = tween(140, easing = FastOutSlowInEasing),
                        shrinkTowards = Alignment.Bottom
                    ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = bottomBarInset + 64.dp)
                    .zIndex(6f)
            ) {
                val cs = MaterialTheme.colorScheme
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    fabItems.forEach { item ->
                        Surface(
                            shape = CircleShape,
                            color = cs.primaryContainer,
                            shadowElevation = 4.dp,
                            tonalElevation = 3.dp,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.tick()
                                    onFabMenuExpandedChange(false)
                                    item.onClick()
                                }
                                .testTag(item.testTag)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = cs.onPrimaryContainer,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = cs.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        if (skipModalScrimAlpha > 0.01f) {
            val scrimInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(10f)
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = skipModalScrimAlpha))
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null
                    ) { showSkipTomorrowModal = false }
                    .testTag("skip_tomorrow_modal_scrim")
            )
        }

        AnimatedVisibility(
            visible = isSkipModalVisible,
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
                .zIndex(11f)
        ) {
            val activeEval = lastDisplayedSkipForecast ?: return@AnimatedVisibility
            SkipTomorrowBreakdownModal(
                evaluation = activeEval,
                targetPercent = preferences.minAttendanceThreshold,
                onOpenLeaveSimulator = { targetDate ->
                    haptics.tick()
                    showSkipTomorrowModal = false
                    leaveSimulatorStartDate = targetDate
                    leaveSimulatorInitialDays = 1
                    showLeaveSimulatorDialog = true
                },
                onDismiss = {
                    haptics.tick()
                    showSkipTomorrowModal = false
                }
            )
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
private fun SkipTomorrowTriggerButton(
    evaluation: SkipTomorrowEvaluation,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalUniDeckColors.current
    val cs = MaterialTheme.colorScheme
    val targetContainer = when (evaluation.severity) {
        SkipTomorrowSeverity.DANGER -> ext.absentFill.copy(alpha = 0.78f)
        SkipTomorrowSeverity.TIGHT_BUFFER -> ext.margin.copy(alpha = 0.18f)
        SkipTomorrowSeverity.SAFE -> ext.presentFill.copy(alpha = 0.58f)
    }
    val targetAccent = when (evaluation.severity) {
        SkipTomorrowSeverity.DANGER -> ext.danger
        SkipTomorrowSeverity.TIGHT_BUFFER -> ext.margin
        SkipTomorrowSeverity.SAFE -> ext.safe
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = tween(durationMillis = 220),
        label = "skip_trigger_bg"
    )
    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 220),
        label = "skip_trigger_fg"
    )
    val badgeCount = when (evaluation.severity) {
        SkipTomorrowSeverity.DANGER -> evaluation.atRiskCourses.size
        SkipTomorrowSeverity.TIGHT_BUFFER -> evaluation.tightBufferCourses.size
        SkipTomorrowSeverity.SAFE -> evaluation.totalScheduledClasses
    }
    val contentDesc = if (evaluation.isActualTomorrow) {
        "Skip tomorrow forecast"
    } else {
        "Skip next day forecast"
    }

    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = modifier
            .height(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .animateContentSize()
            .testTag("skip_tomorrow_trigger")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.EventBusy,
                contentDescription = contentDesc,
                tint = accentColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = badgeCount.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    fontFeatureSettings = TABULAR_NUMS
                ),
                color = accentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun SkipTomorrowBreakdownModal(
    evaluation: SkipTomorrowEvaluation,
    targetPercent: Int,
    onOpenLeaveSimulator: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }
    val formattedTargetDate = remember(evaluation.targetDate) { evaluation.targetDate.format(dateFormatter) }

    val titleText = if (evaluation.isActualTomorrow) {
        "Skip tomorrow?"
    } else {
        "Skip next day ($formattedTargetDate)?"
    }
    val missingPrefix = if (evaluation.isActualTomorrow) {
        "Missing tomorrow"
    } else {
        "Missing $formattedTargetDate"
    }
    val summaryText = when (evaluation.severity) {
        SkipTomorrowSeverity.DANGER -> {
            val count = evaluation.atRiskCourses.size
            "$missingPrefix drops $count ${if (count == 1) "course" else "courses"} below $targetPercent%."
        }
        SkipTomorrowSeverity.TIGHT_BUFFER -> {
            val count = evaluation.tightBufferCourses.size
            "$missingPrefix leaves $count ${if (count == 1) "course" else "courses"} with 0 safe skips."
        }
        SkipTomorrowSeverity.SAFE -> {
            val count = evaluation.courseRisks.size
            "$missingPrefix keeps all $count ${if (count == 1) "course" else "courses"} safely above $targetPercent%."
        }
    }
    val severityColor = when (evaluation.severity) {
        SkipTomorrowSeverity.DANGER -> ext.danger
        SkipTomorrowSeverity.TIGHT_BUFFER -> ext.margin
        SkipTomorrowSeverity.SAFE -> ext.safe
    }
    val severityLabel = when (evaluation.severity) {
        SkipTomorrowSeverity.DANGER -> "At Risk"
        SkipTomorrowSeverity.TIGHT_BUFFER -> "Tight Buffer"
        SkipTomorrowSeverity.SAFE -> "Safe"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant),
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 380.dp)
            .testTag("skip_tomorrow_breakdown_modal")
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
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = severityColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = severityLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = severityColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = cs.secondaryContainer
                        ) {
                            Text(
                                text = "Target $targetPercent%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = cs.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("skip_tomorrow_modal_close")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = summaryText,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = cs.onSurfaceVariant
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                evaluation.courseRisks.forEach { risk ->
                    SkipTomorrowCourseRow(risk = risk)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onOpenLeaveSimulator(evaluation.targetDate) },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("skip_modal_open_leave_simulator")
                ) {
                    Text(
                        text = "Leave Simulator",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
                FilledTonalButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("skip_modal_dismiss")
                ) {
                    Text(
                        text = "Dismiss",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SkipTomorrowCourseRow(risk: SkipTomorrowCourseRisk) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val rowAccent = when {
        risk.dropsBelowTarget -> ext.danger
        risk.reachesZeroSafeSkips -> ext.margin
        else -> ext.safe
    }
    val deltaText = "${PercentageFormatter.formatCourse(risk.deltaPercent)}"
    val statusText = when {
        risk.dropsBelowTarget -> "Below ${risk.targetPercent}% · Need ${risk.classesNeededAfter} to recover"
        risk.reachesZeroSafeSkips -> "0 safe skips left"
        else -> "${risk.safeSkipsAfter} safe ${if (risk.safeSkipsAfter == 1) "skip" else "skips"} left"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, rowAccent.copy(alpha = 0.24f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = risk.displayLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = CircleShape,
                        color = cs.secondaryContainer
                    ) {
                        Text(
                            text = "-${risk.tomorrowClassCount}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = rowAccent
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${PercentageFormatter.formatCourse(risk.currentPercent)} \u2192 ${PercentageFormatter.formatCourse(risk.projectedPercent)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = cs.onSurface
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = rowAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title (e.g. OS Lab Viva / Prof Office Hours)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewOnFocusWithMargin(32.dp)
                            .testTag("hub_note_title_input")
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Details / Room / Deadline") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewOnFocusWithMargin(32.dp)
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
                        .bringIntoViewOnFocusWithMargin(32.dp)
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
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { yearText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Year (e.g. 2026)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewOnFocusWithMargin(32.dp)
                    )
                    OutlinedTextField(
                        value = msTitle,
                        onValueChange = { msTitle = it },
                        label = { Text("Milestone (e.g. Summer Internship / Capstone)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewOnFocusWithMargin(32.dp)
                    )
                    OutlinedTextField(
                        value = msSubtitle,
                        onValueChange = { msSubtitle = it },
                        label = { Text("Target / Notes (Optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewOnFocusWithMargin(32.dp)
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
    var attendanceTargetPercent by remember(initialCourse) {
        mutableIntStateOf(initialCourse?.resolvedAttendanceTarget() ?: DEFAULT_ATTENDANCE_TARGET_PERCENT)
    }
    val goalPresets = remember { listOf(65, 70, 75, 80, 85, 90) }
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

    val offsetValidation = remember(initialAttendedText, initialTotalText) {
        AcademicCalculator.validateAttendanceBaseline(initialAttendedText, initialTotalText)
    }
    val parsedInitAttended = offsetValidation.attended
    val parsedInitTotal = offsetValidation.total
    val offsetValid = offsetValidation.isValid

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
                        .bringIntoViewOnFocusWithMargin(32.dp)
                        .testTag("course_code_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Course Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                        .testTag("course_name_input")
                )
                OutlinedTextField(
                    value = shortName,
                    onValueChange = { shortName = it },
                    label = { Text("Short name (Optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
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
                                .bringIntoViewOnFocusWithMargin(32.dp)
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
                                            .bringIntoViewOnFocusWithMargin(32.dp)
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
                                            .bringIntoViewOnFocusWithMargin(32.dp)
                                            .testTag("course_initial_total_input")
                                    )
                                }
                                if (!offsetValid && offsetValidation.errorMessage != null) {
                                    Text(
                                        text = offsetValidation.errorMessage,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                } else {
                                    Text(
                                        text = "Added to your logged classes when calculating your target %",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Attendance Goal",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "$attendanceTargetPercent%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("course_goal_value_label")
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(items = goalPresets, key = { it }) { pct ->
                            val selected = attendanceTargetPercent == pct
                            FilterChip(
                                selected = selected,
                                onClick = { attendanceTargetPercent = pct },
                                label = {
                                    Text(
                                        text = "$pct%",
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier.testTag("course_goal_chip_$pct")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fine-tune (50%–100%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = {
                                    attendanceTargetPercent = (attendanceTargetPercent - 1).coerceAtLeast(50)
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("course_goal_decrement")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "−",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Text(
                                text = "$attendanceTargetPercent%",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                onClick = {
                                    attendanceTargetPercent = (attendanceTargetPercent + 1).coerceAtMost(100)
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("course_goal_increment")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "+",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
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
                            shortName = shortName.trim().takeIf { it.isNotEmpty() },
                            professorName = professor.trim(),
                            credits = finalCredits,
                            isLab = isLab,
                            initialAttended = parsedInitAttended,
                            initialTotal = parsedInitTotal,
                            midSemExamEpochDay = midSemExamEpochDay,
                            endSemExamEpochDay = endSemExamEpochDay,
                            attendanceTargetPercent = attendanceTargetPercent.coerceIn(50, 100)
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
                    .weight(pillWeight.coerceAtLeast(0.5f))
                    .offset(x = pillNudge)
                    .graphicsLayer {
                        scaleX = pillScale
                        scaleY = pillScale
                    }
                    .height(38.dp)
                    .clip(shape)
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
                    .testTag(tag)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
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
            referenceStartMinutes = startMinutes,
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
        ClearImeFocusOnDispose()
        SheetImeContainer {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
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
                    .bringIntoViewOnFocusWithMargin(32.dp)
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


