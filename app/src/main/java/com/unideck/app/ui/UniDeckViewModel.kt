package com.unideck.app.ui

import android.app.Application
import android.content.ContentUris
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.unideck.app.UniDeckApplication
import com.unideck.app.backup.AutoBackupScheduler
import com.unideck.app.backup.BackupManager
import com.unideck.app.backup.ImportMode
import com.unideck.app.backup.PendingBackupImport
import com.unideck.app.backup.SharedTimetableExportFile
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ClassNoteEntity
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.canonicalProfessor
import com.unideck.app.data.local.resolveAttendanceTarget
import com.unideck.app.data.local.resolvedAttendanceTarget
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.ExamType
import com.unideck.app.data.local.HolidayEntity
import com.unideck.app.data.local.HolidaySpan
import com.unideck.app.data.local.OneOffClassEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.examsForEpochDay
import com.unideck.app.data.local.holidaySpanForEpochDay
import com.unideck.app.data.local.isDateWithinSemester
import com.unideck.app.data.local.isExamEpochDay
import com.unideck.app.data.local.matchLogsToDayScheduleParts
import com.unideck.app.data.local.resolveLiveSemester
import com.unideck.app.data.local.splitByWeight
import com.unideck.app.data.local.withCustomScheme
import com.unideck.app.data.prefs.GradeCutoffs
import com.unideck.app.data.prefs.ThemeMode
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.data.prefs.effectiveDayOfWeek
import com.unideck.app.data.prefs.resolvedWeekendSwap
import com.unideck.app.data.repository.AuditLogUndoSnapshot
import com.unideck.app.data.repository.BulkAttendanceSnapshot
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.AttendanceHealth
import com.unideck.app.domain.AttendanceStats
import com.unideck.app.domain.CourseScoreSummary
import com.unideck.app.domain.GradeLetter
import com.unideck.app.domain.SemesterStateResolver
import com.unideck.app.domain.UpcomingExamCountdown
import com.unideck.app.domain.timetableimport.ImportedCourseDraft
import com.unideck.app.domain.timetableimport.ImportedSlotDraft
import com.unideck.app.domain.timetableimport.TimetableImportResult
import com.unideck.app.notifications.BirthdayNotificationScheduler
import com.unideck.app.notifications.ReminderScheduler
import com.unideck.app.system.AppIconManager
import com.unideck.app.ui.components.DailyTimelineItem
import com.unideck.app.widget.UniDeckWidgetUpdater
import com.unideck.app.widget.core.WidgetDestination
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean

@Immutable
data class SplashScreenState(
    val isThemePreferencesLoaded: Boolean = false,
    val isInitialUiStateLoaded: Boolean = false,
    val hasCompletedLaunchTransition: Boolean = false
) {
    val isReady: Boolean
        get() = isThemePreferencesLoaded && isInitialUiStateLoaded
}

@Immutable
data class AttendanceUiProjection(
    val overallStats: AttendanceStats = AcademicCalculator.computeAttendanceStats(emptyList(), 75),
    val courseStatsMap: Map<Long, AttendanceStats> = emptyMap(),
    val coursesById: Map<Long, CourseEntity> = emptyMap(),
    val lowCoursesCount: Int = 0,
    val logsByDate: Map<Long, List<AttendanceLogEntity>> = emptyMap(),
    val timelineItems: List<DailyTimelineItem> = emptyList(),
    val unlinkedManualLogs: List<AttendanceLogEntity> = emptyList(),
    val selectedHoliday: HolidayEntity? = null,
    val isWithinSemester: Boolean = true,
    val examDates: List<ExamDateEntity> = emptyList(),
    val examEpochDays: Set<Long> = emptySet(),
    val selectedDayExam: ExamDateEntity? = null,
    val upcomingExamCountdown: UpcomingExamCountdown? = null,
    val finalSemesterClassEpochDay: Long? = null,
    val holidays: List<HolidayEntity> = emptyList(),
    val holidayEpochDays: Set<Long> = emptySet(),
    val selectedHolidaySpan: HolidaySpan? = null,
    val selectedDayExams: List<ExamDateEntity> = emptyList(),
    val selectedWeekendSwap: DayOfWeek? = null,
    val oneOffClasses: List<OneOffClassEntity> = emptyList()
)

@Immutable
data class ScoresUiProjection(
    val allSummaries: List<CourseScoreSummary> = emptyList(),
    val theorySummaries: List<CourseScoreSummary> = emptyList(),
    val labSummaries: List<CourseScoreSummary> = emptyList()
)

enum class RemainingClassStatus {
    SCHEDULED,
    HOLIDAY,
    EXAM_BREAK,
    CANCELLED
}

@Immutable
data class RemainingClassOccurrence(
    val epochDay: Long,
    val effectiveDayOfWeek: DayOfWeek,
    val startTime: Int,
    val endTime: Int,
    val componentType: String,
    val room: String,
    val status: RemainingClassStatus,
    val holidayLabel: String? = null
)

@Immutable
data class SubjectRemainingProjection(
    val remainingClasses: Int = 0,
    val hasSemesterEndDate: Boolean = false,
    val isSemesterEndedOrCompleted: Boolean = false,
    val maxPossiblePercentage: Double = 0.0,
    val bunkBudget: Int = 0,
    val mustAttendToRecover: Int = 0,
    val isRecoveryPossible: Boolean = true,
    val currentPercentage: Double = 0.0,
    val totalCounted: Int = 0,
    val targetThreshold: Int = 75,
    val occurrences: List<RemainingClassOccurrence> = emptyList()
)

enum class SnackbarUndoAction {
    NONE,
    BULK_MARK,
    AUDIT_LOG
}

data class UiSnackbarEvent(
    val message: String,
    val actionLabel: String? = null,
    val undoAction: SnackbarUndoAction = SnackbarUndoAction.NONE,
    val durationMs: Long? = null,
    val preferShortDuration: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class UniDeckViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as UniDeckApplication
    private val prefsRepo by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { app.preferencesRepository }
    private val repository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { app.repository }

    // Flips to true on Dispatchers.IO once lazy DataStore & Room instances are initialized off the main thread.
    private val prefsIoReady = MutableStateFlow(false)
    private val dbIoReady = MutableStateFlow(false)

    val preferences: StateFlow<UserPreferences> = prefsIoReady
        .filter { it }
        .flatMapLatest { prefsRepo.preferencesFlow }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserPreferences()
        )

    val semesters: StateFlow<List<SemesterEntity>> = dbIoReady
        .filter { it }
        .flatMapLatest { repository.semesters }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _browsingSemesterId = MutableStateFlow<Long?>(null)

    val liveSemester: StateFlow<SemesterEntity?> = semesters.map { list ->
        SemesterStateResolver.resolveCurrentSemester(list)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    val activeSemester: StateFlow<SemesterEntity?> = combine(
        semesters,
        liveSemester,
        _browsingSemesterId
    ) { list, live, browsingId ->
        SemesterStateResolver.resolveViewedSemester(list, browsingId, live)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    val activeCourses: StateFlow<List<CourseEntity>> = activeSemester.flatMapLatest { sem ->
        if (sem == null) flowOf(emptyList()) else repository.observeCoursesBySemester(sem.id)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val allCourses: StateFlow<List<CourseEntity>> = dbIoReady
        .filter { it }
        .flatMapLatest { repository.allCourses }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val allSchedules: StateFlow<List<ClassScheduleEntity>> = dbIoReady
        .filter { it }
        .flatMapLatest { repository.allSchedules }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val activeSchedules: StateFlow<List<ClassScheduleEntity>> = activeSemester.flatMapLatest { sem ->
        if (sem == null) flowOf(emptyList()) else repository.observeSchedulesBySemester(sem.id)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val allAttendanceLogs: StateFlow<List<AttendanceLogEntity>> = dbIoReady
        .filter { it }
        .flatMapLatest { repository.allAttendanceLogs }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val allExamPapers: StateFlow<List<com.unideck.app.data.local.ExamPaperEntity>> = dbIoReady
        .filter { it }
        .flatMapLatest { repository.observeAllExamPapers() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val allClassNotes: StateFlow<List<ClassNoteEntity>> = dbIoReady
        .filter { it }
        .flatMapLatest { repository.allClassNotes }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val activeHolidays: StateFlow<List<HolidayEntity>> = dbIoReady
        .filter { it }
        .flatMapLatest { repository.allHolidays }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val activeExamDates: StateFlow<List<ExamDateEntity>> = activeSemester.flatMapLatest { sem ->
        if (sem == null) flowOf(emptyList()) else repository.observeExamDatesBySemester(sem.id)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val activeOneOffClasses: StateFlow<List<OneOffClassEntity>> = activeSemester.flatMapLatest { sem ->
        if (sem == null) flowOf(emptyList()) else repository.observeOneOffClassesBySemester(sem.id)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val allExamDates: StateFlow<List<ExamDateEntity>> = dbIoReady
        .filter { it }
        .flatMapLatest { repository.allExamDates }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val savedProfessors: StateFlow<List<String>> = dbIoReady
        .filter { it }
        .flatMapLatest { repository.distinctProfessors }
        .map { rawList ->
            val seen = LinkedHashMap<String, String>()
            rawList.forEach { entry ->
                val cleaned = entry.trim()
                if (cleaned.isNotEmpty()) {
                    val key = cleaned.lowercase()
                    if (!seen.containsKey(key)) {
                        seen[key] = cleaned
                    }
                }
            }
            seen.values.sortedWith(String.CASE_INSENSITIVE_ORDER)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _unlockedArchivedSemesterIds = MutableStateFlow<Set<Long>>(emptySet())
    val unlockedArchivedSemesterIds: StateFlow<Set<Long>> = _unlockedArchivedSemesterIds.asStateFlow()

    // Ephemeral in-memory Wayback editing mode (never persisted to DataStore or Room).
    private val _waybackSemesterId = MutableStateFlow<Long?>(null)
    val waybackSemesterId: StateFlow<Long?> = _waybackSemesterId.asStateFlow()

    private val _waybackSelectedEpochDay = MutableStateFlow<Long?>(null)
    val waybackSelectedEpochDay: StateFlow<Long?> = _waybackSelectedEpochDay.asStateFlow()

    val isActiveSemesterArchived: StateFlow<Boolean> = combine(
        activeSemester,
        preferences
    ) { sem, prefs ->
        if (sem == null) false
        else isSemesterArchived(sem, prefs.completedSemesterIds)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    val isActiveSemesterLocked: StateFlow<Boolean> = combine(
        activeSemester,
        preferences,
        unlockedArchivedSemesterIds
    ) { sem, prefs, unlocked ->
        if (sem == null) false
        else SemesterStateResolver.isReadOnlyLocked(sem, prefs.completedSemesterIds, unlocked)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    private val _selectedEpochDay = MutableStateFlow(LocalDate.now().toEpochDay())
    val selectedEpochDay: StateFlow<Long> = _selectedEpochDay.asStateFlow()

    private data class AttendanceBaseInput(
        val semester: SemesterEntity?,
        val courses: List<CourseEntity>,
        val schedules: List<ClassScheduleEntity>,
        val logs: List<AttendanceLogEntity>
    )

    private val attendanceBaseFlow = combine(
        activeSemester,
        activeCourses,
        activeSchedules,
        allAttendanceLogs
    ) { semester, courses, schedules, logs ->
        AttendanceBaseInput(semester, courses, schedules, logs)
    }

    private data class AttendanceExtrasInput(
        val classNotes: List<ClassNoteEntity>,
        val holidays: List<HolidayEntity>,
        val examDates: List<ExamDateEntity>
    )

    private val attendanceExtrasFlow = combine(
        allClassNotes,
        activeHolidays,
        activeExamDates
    ) { classNotes, holidays, examDates ->
        AttendanceExtrasInput(classNotes, holidays, examDates)
    }

    /**
     * All Attendance calculations (overall stats, per-course bunk/needed stats, daily timeline,
     * class notes, holiday banner, exam date suppression, and upcoming exam countdown)
     * computed off the main thread on Dispatchers.Default.
     */
    val attendanceProjection: StateFlow<AttendanceUiProjection> = combine(
        attendanceBaseFlow,
        attendanceExtrasFlow,
        activeOneOffClasses,
        selectedEpochDay,
        preferences.map { it.minAttendanceThreshold to it.weekendDaySwaps }.distinctUntilChanged()
    ) { base, extras, oneOffClasses, epochDay, (threshold, weekendDaySwaps) ->
        val coursesById = base.courses.associateBy { it.id }
        val activeCourseIds = coursesById.keys
        val semesterLogs = base.logs.filter { it.courseId in activeCourseIds }
        val logsByDate = semesterLogs.groupBy { it.dateEpochDay }
        val logsByCourse = semesterLogs.groupBy { it.courseId }

        val totalInitAttended = base.courses.sumOf { it.initialAttended.coerceAtLeast(0) }
        val totalInitClasses = base.courses.sumOf { it.initialTotal.coerceAtLeast(0) }
        val overallStats = AcademicCalculator.computeAttendanceStats(
            logs = semesterLogs,
            thresholdPercent = threshold,
            initialAttended = totalInitAttended,
            initialTotal = totalInitClasses
        )

        val courseStatsMap = base.courses.associate { course ->
            val cLogs = logsByCourse[course.id].orEmpty()
            course.id to AcademicCalculator.computeAttendanceStats(
                logs = cLogs,
                thresholdPercent = resolveAttendanceTarget(course, threshold),
                initialAttended = course.initialAttended,
                initialTotal = course.initialTotal
            )
        }
        val lowCoursesCount = courseStatsMap.values.count {
            it.totalCounted > 0 && it.health == AttendanceHealth.DANGER
        }

        val selectedDate = LocalDate.ofEpochDay(epochDay)
        val isWithinSemester = base.semester?.isDateWithinSemester(epochDay) ?: true
        val holidayEpochDays = extras.holidays.mapTo(HashSet()) { it.dateEpochDay }
        val selectedHoliday = extras.holidays.firstOrNull { it.dateEpochDay == epochDay }
        val selectedHolidaySpan = extras.holidays.holidaySpanForEpochDay(epochDay)
        val selectedDayExams = extras.examDates.examsForEpochDay(epochDay)
        val selectedDayExam = selectedDayExams.firstOrNull()
        val selectedWeekendSwap = weekendDaySwaps.resolvedWeekendSwap(epochDay)
        val effectiveDow = selectedWeekendSwap?.value ?: selectedDate.dayOfWeek.value
        val examEpochDays = buildSet {
            for (exam in extras.examDates) {
                val lo = minOf(exam.startDateEpochDay, exam.endDateEpochDay)
                val hi = minOf(maxOf(exam.startDateEpochDay, exam.endDateEpochDay), lo + 120L)
                var day = lo
                while (day <= hi) {
                    add(day)
                    day++
                }
            }
        }
        val upcomingExamCountdown = AcademicCalculator.computeUpcomingExamCountdown(
            examDates = extras.examDates,
            today = LocalDate.now()
        )
        val finalSemesterClassEpochDay = AcademicCalculator.resolveFinalScheduledClassEpochDay(
            semester = base.semester,
            schedules = base.schedules,
            examDates = extras.examDates,
            holidayEpochDays = holidayEpochDays,
            weekendDaySwaps = weekendDaySwaps
        )

        val dayLogs = logsByDate[epochDay].orEmpty()
        val dayNotesByKey = extras.classNotes
            .filter { it.dateEpochDay == epochDay && it.courseId in activeCourseIds }
            .associateBy { "${it.courseId}|${it.componentType}" }

        // Suppress regular recurring classes on active Mid-Sem / End-Sem exam days and holidays
        val regularItems = if (isWithinSemester && selectedDayExams.isEmpty() && selectedHoliday == null) {
            val parts = base.schedules
                .filter { it.dayOfWeek == effectiveDow }
                .flatMap { it.splitByWeight() }
            val matchedLogs = matchLogsToDayScheduleParts(parts, dayLogs)
            parts.mapNotNull { part ->
                val slot = part.schedule
                val course = coursesById[slot.courseId] ?: return@mapNotNull null
                val matchedLog = matchedLogs[slot.id to part.partIndex]
                val savedNote = dayNotesByKey["${course.id}|${slot.componentType}"]?.note.orEmpty()
                val resolvedNote = matchedLog?.note?.takeIf { it.isNotBlank() } ?: savedNote
                DailyTimelineItem(
                    key = "sched_${slot.id}_p${part.partIndex}",
                    course = course,
                    startTime = part.startTime,
                    endTime = part.endTime,
                    roomNumber = slot.roomNumber,
                    componentType = slot.componentType,
                    activeStatus = matchedLog?.status?.let(AttendanceStatus::normalize),
                    note = resolvedNote,
                    isExtraClass = false,
                    hasCustomTime = true,
                    partIndex = part.partIndex,
                    partCount = part.partCount,
                    scheduleId = slot.id
                )
            }
        } else {
            emptyList()
        }

        val dayOneOffs = oneOffClasses.filter { it.dateEpochDay == epochDay }
        val linkedOneOffLogIds = dayOneOffs.mapNotNullTo(HashSet()) { it.attendanceLogId }

        val oneOffExtraItems = dayOneOffs.mapNotNull { extra ->
            val course = coursesById[extra.courseId] ?: return@mapNotNull null
            val linkedLog = extra.attendanceLogId?.let { id -> dayLogs.firstOrNull { it.id == id } }
            DailyTimelineItem(
                key = "oneoff_${extra.id}",
                course = course,
                startTime = extra.startTime,
                endTime = extra.endTime,
                roomNumber = extra.roomNumber,
                componentType = extra.componentType,
                activeStatus = linkedLog?.status?.let(AttendanceStatus::normalize),
                note = extra.note.ifBlank { linkedLog?.note.orEmpty() },
                isExtraClass = true,
                oneOffClassId = extra.id,
                hasCustomTime = true
            )
        }

        val legacyExtraItems = dayLogs
            .filter { it.isExtraClass && it.id !in linkedOneOffLogIds }
            .mapNotNull { log ->
                val course = coursesById[log.courseId] ?: return@mapNotNull null
                val hasTime = log.customStartTime != null && log.customEndTime != null && log.customEndTime > log.customStartTime
                DailyTimelineItem(
                    key = "legacy_extra_${log.id}",
                    course = course,
                    startTime = if (hasTime) log.customStartTime else Int.MAX_VALUE,
                    endTime = if (hasTime) log.customEndTime else Int.MAX_VALUE,
                    roomNumber = "",
                    componentType = log.componentType,
                    activeStatus = AttendanceStatus.normalize(log.status),
                    note = log.note,
                    isExtraClass = true,
                    legacyExtraLogId = log.id,
                    hasCustomTime = hasTime
                )
            }

        val timelineItems = (regularItems + oneOffExtraItems + legacyExtraItems).sortedWith(
            compareBy<DailyTimelineItem> { it.startTime }
                .thenBy { it.endTime }
                .thenBy { it.key }
        )

        val unlinkedManualLogs = dayLogs.filter { it.isManualEntry && !it.isExtraClass }

        AttendanceUiProjection(
            overallStats = overallStats,
            courseStatsMap = courseStatsMap,
            coursesById = coursesById,
            lowCoursesCount = lowCoursesCount,
            logsByDate = logsByDate,
            timelineItems = timelineItems,
            unlinkedManualLogs = unlinkedManualLogs,
            selectedHoliday = selectedHoliday,
            isWithinSemester = isWithinSemester,
            examDates = extras.examDates,
            examEpochDays = examEpochDays,
            selectedDayExam = selectedDayExam,
            upcomingExamCountdown = upcomingExamCountdown,
            finalSemesterClassEpochDay = finalSemesterClassEpochDay,
            holidays = extras.holidays,
            holidayEpochDays = holidayEpochDays,
            selectedHolidaySpan = selectedHolidaySpan,
            selectedDayExams = selectedDayExams,
            selectedWeekendSwap = selectedWeekendSwap,
            oneOffClasses = oneOffClasses
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AttendanceUiProjection()
        )

    /**
     * All Exam Score breakdowns, grade cutoffs, and A+ target matrices computed off the main thread.
     */
    val scoresProjection: StateFlow<ScoresUiProjection> = combine(
        activeCourses,
        preferences
    ) { courses, prefs ->
        val cutoffs = prefs.gradeCutoffs
        val configs = prefs.courseGradingConfigs
        val all = courses.map {
            AcademicCalculator.summarizeCourseScore(
                course = it,
                cutoffs = cutoffs,
                gradingConfig = configs[it.id],
                theoryComponents = prefs.theoryComponents,
                labComponents = prefs.labComponents
            )
        }
        ScoresUiProjection(
            allSummaries = all,
            theorySummaries = all.filter { !it.course.isLab },
            labSummaries = all.filter { it.course.isLab }
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ScoresUiProjection()
        )

    /**
     * Per-subject holiday-, exam-, and weekend-swap-adjusted remaining classes and semester-end
     * projection metrics computed off the main thread on Dispatchers.Default.
     */
    val subjectRemainingProjections: StateFlow<Map<Long, SubjectRemainingProjection>> = combine(
        attendanceBaseFlow,
        attendanceExtrasFlow,
        activeOneOffClasses,
        preferences.map {
            Triple(it.minAttendanceThreshold, it.weekendDaySwaps, it.completedSemesterIds)
        }.distinctUntilChanged()
    ) { base, extras, oneOffClasses, (threshold, weekendDaySwaps, completedIds) ->
        val semester = base.semester
        val holidayEpochDays = extras.holidays.mapTo(HashSet()) { it.dateEpochDay }
        val isCompleted = semester != null && semester.id in completedIds
        val schedulesByCourse = base.schedules.groupBy { it.courseId }
        val logsByCourse = base.logs.groupBy { it.courseId }
        val oneOffsByCourse = oneOffClasses.groupBy { it.courseId }

        base.courses.associate { course ->
            course.id to computeSubjectRemainingProjection(
                course = course,
                semester = semester,
                courseSchedules = schedulesByCourse[course.id].orEmpty(),
                courseLogs = logsByCourse[course.id].orEmpty(),
                courseOneOffs = oneOffsByCourse[course.id].orEmpty(),
                examDates = extras.examDates,
                holidayEpochDays = holidayEpochDays,
                holidays = extras.holidays,
                weekendDaySwaps = weekendDaySwaps,
                thresholdPercent = resolveAttendanceTarget(course, threshold),
                isSemesterCompleted = isCompleted
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap()
        )

    private val _whatIfGrades = MutableStateFlow<Map<Long, GradeLetter>>(emptyMap())
    val whatIfGrades: StateFlow<Map<Long, GradeLetter>> = _whatIfGrades.asStateFlow()

    private val _pdfVersion = MutableStateFlow(0)
    val pdfVersion: StateFlow<Int> = _pdfVersion.asStateFlow()

    val activeTimetablePdfFile: StateFlow<File?> = combine(
        dbIoReady.filter { it },
        activeSemester,
        _pdfVersion
    ) { _, sem, _ ->
        val semId = sem?.id ?: return@combine null
        val file = repository.getTimetablePdfFile(semId)
        if (file.exists() && file.length() > 0L) file else null
    }
        .flowOn(Dispatchers.IO)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    private val _imageVersion = MutableStateFlow(0)
    val imageVersion: StateFlow<Int> = _imageVersion.asStateFlow()

    val activeTimetableImageFile: StateFlow<File?> = combine(
        dbIoReady.filter { it },
        activeSemester,
        _imageVersion
    ) { _, sem, _ ->
        val semId = sem?.id ?: return@combine null
        repository.getTimetableImageFile(semId)
    }
        .flowOn(Dispatchers.IO)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    private val _isBackingUpNow = MutableStateFlow(false)
    val isBackingUpNow: StateFlow<Boolean> = _isBackingUpNow.asStateFlow()

    private val _pendingImportUri = MutableStateFlow<Uri?>(null)
    val pendingImportUri: StateFlow<Uri?> = _pendingImportUri.asStateFlow()

    private val _pendingBackupImport = MutableStateFlow<PendingBackupImport?>(null)
    val pendingBackupImport: StateFlow<PendingBackupImport?> = _pendingBackupImport.asStateFlow()

    private val _isImportingBackup = MutableStateFlow(false)
    val isImportingBackup: StateFlow<Boolean> = _isImportingBackup.asStateFlow()

    private val _isSwitchingSemester = MutableStateFlow(false)
    val isSwitchingSemester: StateFlow<Boolean> = _isSwitchingSemester.asStateFlow()

    private val _isSharingSemester = MutableStateFlow(false)
    val isSharingSemester: StateFlow<Boolean> = _isSharingSemester.asStateFlow()

    private val _shareTimetableEvents = MutableSharedFlow<SharedTimetableExportFile>(extraBufferCapacity = 2)
    val shareTimetableEvents: SharedFlow<SharedTimetableExportFile> = _shareTimetableEvents.asSharedFlow()

    private val _snackbarEvents = MutableSharedFlow<UiSnackbarEvent>(extraBufferCapacity = 6)
    val snackbarEvents: SharedFlow<UiSnackbarEvent> = _snackbarEvents.asSharedFlow()

    private val _birthdayCelebrationEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val birthdayCelebrationEvents: SharedFlow<Unit> = _birthdayCelebrationEvents.asSharedFlow()

    private val _semesterCompleteEvents = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val semesterCompleteEvents: SharedFlow<String> = _semesterCompleteEvents.asSharedFlow()

    private val _widgetDestinationEvents = MutableStateFlow<WidgetDestination?>(null)
    val widgetDestinationEvents: StateFlow<WidgetDestination?> = _widgetDestinationEvents.asStateFlow()

    private val _widgetCourseIdEvents = MutableStateFlow<Long?>(null)
    val widgetCourseIdEvents: StateFlow<Long?> = _widgetCourseIdEvents.asStateFlow()

    fun navigateFromWidget(destination: WidgetDestination) {
        _widgetDestinationEvents.value = destination
    }

    fun navigateToSubjectFromWidget(courseId: Long) {
        if (courseId > 0L) {
            _widgetCourseIdEvents.value = courseId
        }
    }

    fun consumeWidgetCourseId() {
        _widgetCourseIdEvents.value = null
    }

    fun consumeWidgetDestination() {
        _widgetDestinationEvents.value = null
    }

    private val _splashState = MutableStateFlow(SplashScreenState())
    val splashState: StateFlow<SplashScreenState> = _splashState.asStateFlow()

    private val _detectedOnboardingBackupUri = MutableStateFlow<Uri?>(null)
    val detectedOnboardingBackupUri: StateFlow<Uri?> = _detectedOnboardingBackupUri.asStateFlow()

    fun markLaunchTransitionCompleted() {
        _splashState.update { it.copy(hasCompletedLaunchTransition = true) }
    }

    private sealed interface TodayUndoEntry {
        data class Bulk(val snapshot: BulkAttendanceSnapshot) : TodayUndoEntry
        data class SingleSlot(
            val courseId: Long,
            val dateEpochDay: Long,
            val componentType: String,
            val previousLog: AttendanceLogEntity?,
            val partStartTime: Int? = null,
            val partEndTime: Int? = null,
            val allowLegacyFallback: Boolean = true,
            val oneOffClassId: Long? = null,
            val legacyExtraLogId: Long? = null
        ) : TodayUndoEntry
    }

    private var lastBulkSnapshot: BulkAttendanceSnapshot? = null
    private var lastAuditUndo: AuditLogUndoSnapshot? = null
    private val todayUndoStacks = mutableMapOf<Long, ArrayDeque<TodayUndoEntry>>()
    private val _todayUndoStackSizes = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val canUndoSelectedDay: StateFlow<Boolean> = combine(
        _selectedEpochDay,
        _todayUndoStackSizes
    ) { epochDay, sizes ->
        (sizes[epochDay] ?: 0) > 0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private fun pushTodayUndo(dateEpochDay: Long, entry: TodayUndoEntry) {
        val stack = todayUndoStacks.getOrPut(dateEpochDay) { ArrayDeque() }
        stack.addLast(entry)
        _todayUndoStackSizes.value = _todayUndoStackSizes.value.toMutableMap().apply {
            put(dateEpochDay, stack.size)
        }
    }

    fun undoLastAttendanceMarkForSelectedDay() {
        val epochDay = _selectedEpochDay.value
        val stack = todayUndoStacks[epochDay] ?: return
        val entry = stack.removeLastOrNull() ?: return
        _todayUndoStackSizes.value = _todayUndoStackSizes.value.toMutableMap().apply {
            put(epochDay, stack.size)
        }
        viewModelScope.launch {
            when (entry) {
                is TodayUndoEntry.Bulk -> {
                    repository.restoreBulkAttendanceSnapshot(entry.snapshot)
                    if (entry.snapshot.holidayModified) {
                        ReminderScheduler.scheduleNextReminder(app)
                    }
                }
                is TodayUndoEntry.SingleSlot -> {
                    repository.restoreSingleSlotAttendance(
                        courseId = entry.courseId,
                        dateEpochDay = entry.dateEpochDay,
                        componentType = entry.componentType,
                        previousLog = entry.previousLog,
                        partStartTime = entry.partStartTime,
                        partEndTime = entry.partEndTime,
                        allowLegacyFallback = entry.allowLegacyFallback,
                        oneOffClassId = entry.oneOffClassId,
                        legacyExtraLogId = entry.legacyExtraLogId
                    )
                }
            }
            UniDeckWidgetUpdater.updateAll(app)
        }
    }

    private fun emitMessage(message: String, durationMs: Long? = 1100L) {
        _snackbarEvents.tryEmit(UiSnackbarEvent(message = message, durationMs = durationMs))
    }

    private fun formatStatusDisplay(status: String): String = when (AttendanceStatus.normalize(status)) {
        AttendanceStatus.PRESENT -> "Present"
        AttendanceStatus.ABSENT -> "Absent"
        AttendanceStatus.CANCELLED -> "Cancelled"
        else -> status.lowercase().replaceFirstChar { it.uppercase() }
    }

    private val backgroundWorkScheduled = AtomicBoolean(false)

    init {
        // Initialize DataStore & Room strictly off the main thread on Dispatchers.IO.
        // Zero artificial delays; WorkManager/notifications are deferred until the main UI is visible.
        viewModelScope.launch(Dispatchers.IO) {
            val prefsJob = launch {
                val loadedPrefs = withTimeoutOrNull(800L) {
                    prefsRepo.getPreferencesSync()
                }
                prefsIoReady.value = true
                if (loadedPrefs != null) {
                    withTimeoutOrNull(800L) {
                        preferences.first { it == loadedPrefs }
                    }
                }
                _splashState.update { it.copy(isThemePreferencesLoaded = true) }
            }
            val dataJob = launch {
                val repo = repository
                dbIoReady.value = true
                withTimeoutOrNull(800L) {
                    repo.ensureInitialSemester()
                    repo.semesters.first { it.isNotEmpty() }
                }
                _splashState.update { it.copy(isInitialUiStateLoaded = true) }
            }
            prefsJob.join()
            launch { refreshDetectedOnboardingBackupSync() }
            dataJob.join()
            _splashState.update {
                it.copy(
                    isThemePreferencesLoaded = true,
                    isInitialUiStateLoaded = true,
                    hasCompletedLaunchTransition = true
                )
            }
        }
    }

    /**
     * Defers WorkManager scheduling (reminders, daily auto-backup) and widget
     * refreshes until after the first visible UI frame renders so cold start stays under 500ms.
     */
    fun scheduleDeferredBackgroundWork() {
        if (!backgroundWorkScheduled.compareAndSet(false, true)) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                ReminderScheduler.createNotificationChannels(app)
                ReminderScheduler.scheduleNextReminder(app)
                com.unideck.app.notifications.SkipTomorrowAlertScheduler.createNotificationChannel(app)
                com.unideck.app.notifications.SkipTomorrowAlertScheduler.scheduleNextCheck(app)
                UniDeckWidgetUpdater.updateAll(app)
                val currentPrefs = prefsRepo.getPreferencesSync()
                if (currentPrefs.autoBackupEnabled && !currentPrefs.autoBackupFolderUri.isNullOrBlank()) {
                    AutoBackupScheduler.scheduleDailyBackup(app)
                }
            }
        }
    }

    /**
     * Updates the initial active semester in-place during first-time setup (or creates one if needed).
     */
    fun configureInitialSemester(
        name: String,
        startDateEpochDay: Long? = null,
        endDateEpochDay: Long? = null
    ) {
        val cleanedName = name.trim().ifBlank { "Sem 1" }
        viewModelScope.launch(Dispatchers.IO) {
            val existing = activeSemester.value ?: repository.ensureInitialSemester()
            repository.updateSemester(
                existing.copy(
                    name = cleanedName,
                    startDateEpochDay = startDateEpochDay,
                    endDateEpochDay = endDateEpochDay
                )
            )
            ReminderScheduler.scheduleNextReminder(app)
            UniDeckWidgetUpdater.updateAll(app)
        }
    }

    fun selectDate(epochDay: Long) {
        _selectedEpochDay.value = epochDay
    }

    fun jumpToToday() {
        _selectedEpochDay.value = LocalDate.now().toEpochDay()
    }

    // --- Semester Operations ---
    fun switchSemester(semesterId: Long) {
        _browsingSemesterId.value = semesterId
        _whatIfGrades.value = emptyMap()
    }

    fun resetToLiveSemester() {
        _browsingSemesterId.value = null
        _whatIfGrades.value = emptyMap()
    }

    private fun findSemesterDateValidationError(
        startDateEpochDay: Long?,
        endDateEpochDay: Long?,
        excludeSemesterId: Long? = null
    ): String? {
        if (startDateEpochDay == null || endDateEpochDay == null) return null
        if (endDateEpochDay <= startDateEpochDay) {
            return "End date must be after start date"
        }
        val conflict = semesters.value.firstOrNull { other ->
            other.id != excludeSemesterId &&
                other.startDateEpochDay != null &&
                other.endDateEpochDay != null &&
                startDateEpochDay <= other.endDateEpochDay &&
                endDateEpochDay >= other.startDateEpochDay
        }
        return conflict?.let { "Dates overlap with ${it.name}" }
    }

    fun addSemester(
        name: String,
        startDateEpochDay: Long? = null,
        endDateEpochDay: Long? = null
    ) {
        viewModelScope.launch {
            findSemesterDateValidationError(startDateEpochDay, endDateEpochDay)?.let { error ->
                emitMessage(error)
                return@launch
            }
            val newId = repository.addSemester(
                name = name,
                makeCurrent = true,
                startDateEpochDay = startDateEpochDay,
                endDateEpochDay = endDateEpochDay
            )
            _browsingSemesterId.value = newId
            _whatIfGrades.value = emptyMap()
            ReminderScheduler.scheduleNextReminder(app)
            UniDeckWidgetUpdater.updateAll(app)
            emitMessage("Added $name")
        }
    }

    fun updateSemester(semester: SemesterEntity) {
        viewModelScope.launch {
            findSemesterDateValidationError(
                startDateEpochDay = semester.startDateEpochDay,
                endDateEpochDay = semester.endDateEpochDay,
                excludeSemesterId = semester.id
            )?.let { error ->
                emitMessage(error)
                return@launch
            }
            repository.updateSemester(semester)
            ReminderScheduler.scheduleNextReminder(app)
            UniDeckWidgetUpdater.updateAll(app)
            emitMessage("Updated ${semester.name}")
        }
    }

    fun renameSemester(semester: SemesterEntity, newName: String) {
        viewModelScope.launch {
            repository.renameSemester(semester, newName)
            UniDeckWidgetUpdater.updateAll(app)
        }
    }

    fun deleteSemester(semester: SemesterEntity) {
        viewModelScope.launch {
            if (semesters.value.size <= 1) {
                emitMessage("At least one semester is required")
                return@launch
            }
            if (_browsingSemesterId.value == semester.id) {
                _browsingSemesterId.value = null
            }
            repository.deleteSemester(semester)
            _whatIfGrades.value = emptyMap()
            ReminderScheduler.scheduleNextReminder(app)
            UniDeckWidgetUpdater.updateAll(app)
            emitMessage("Deleted ${semester.name}")
        }
    }

    fun toggleSemesterCompleted(semesterId: Long) {
        viewModelScope.launch {
            val currentlyCompleted = semesterId in preferences.value.completedSemesterIds
            prefsRepo.setSemesterCompleted(semesterId, !currentlyCompleted)
            ReminderScheduler.scheduleNextReminder(app)
            if (!currentlyCompleted) {
                _unlockedArchivedSemesterIds.value = _unlockedArchivedSemesterIds.value - semesterId
                emitMessage("Semester marked completed (read-only)")
            } else {
                emitMessage("Semester reopened for editing")
            }
        }
    }

    fun unlockActiveArchivedSemester() {
        val semId = activeSemester.value?.id ?: return
        unlockArchivedSemester(semId)
    }

    fun unlockArchivedSemester(semesterId: Long) {
        _unlockedArchivedSemesterIds.value = _unlockedArchivedSemesterIds.value + semesterId
        emitMessage("Archived semester unlocked for this session")
    }

    fun lockActiveArchivedSemester() {
        val semId = activeSemester.value?.id ?: return
        _unlockedArchivedSemesterIds.value = _unlockedArchivedSemesterIds.value - semId
        if (_waybackSemesterId.value == semId) {
            _waybackSemesterId.value = null
            _waybackSelectedEpochDay.value = null
        }
        emitMessage("Archived semester locked (read-only)")
    }

    /**
     * Enters ephemeral in-memory Wayback editing mode for a single archived semester.
     * Automatically unlocks the semester for this session and jumps to its start date (day 1).
     */
    fun enterWaybackMode(
        semester: SemesterEntity,
        semesterLogs: List<AttendanceLogEntity> = emptyList()
    ) {
        val targetSemId = semester.id
        _unlockedArchivedSemesterIds.value = _unlockedArchivedSemesterIds.value + targetSemId
        _waybackSemesterId.value = targetSemId
        val initialDay = resolveWaybackStartEpochDay(semester, semesterLogs)
        _waybackSelectedEpochDay.value = initialDay
        emitMessage("Wayback mode active - editing ${semester.name}")
    }

    fun exitWaybackMode() {
        if (_waybackSemesterId.value != null || _waybackSelectedEpochDay.value != null) {
            _waybackSemesterId.value = null
            _waybackSelectedEpochDay.value = null
            emitMessage("Exited Wayback mode")
        }
    }

    fun selectWaybackDate(
        semester: SemesterEntity,
        epochDay: Long,
        semesterLogs: List<AttendanceLogEntity> = emptyList()
    ) {
        if (_waybackSemesterId.value != semester.id) return
        _waybackSelectedEpochDay.value = clampEpochDayToWaybackBounds(epochDay, semester, semesterLogs)
    }

    fun observeOneOffClassesForSemester(semesterId: Long): Flow<List<OneOffClassEntity>> =
        repository.observeOneOffClassesBySemester(semesterId)

    fun createWaybackOneOffClass(
        semesterId: Long,
        courseId: Long,
        dateEpochDay: Long,
        componentType: String,
        startTime: Int,
        endTime: Int,
        note: String = ""
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.addOneOffExtraClass(
                    semesterId = semesterId,
                    courseId = courseId,
                    dateEpochDay = dateEpochDay,
                    componentType = componentType,
                    startTime = startTime,
                    endTime = endTime,
                    note = note
                )
                UniDeckWidgetUpdater.updateAll(app)
                emitMessage("Added extra class")
            }.onFailure { err ->
                emitMessage("Failed to add extra class: ${err.localizedMessage ?: "Error"}")
            }
        }
    }

    fun markWaybackOneOffClass(oneOffId: Long, status: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.markOneOffExtraClass(oneOffId, status)
                UniDeckWidgetUpdater.updateAll(app)
            }.onFailure { err ->
                emitMessage("Failed to update extra class: ${err.localizedMessage ?: "Error"}")
            }
        }
    }

    fun deleteWaybackOneOffClass(oneOffId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.deleteOneOffExtraClass(oneOffId)
                UniDeckWidgetUpdater.updateAll(app)
                emitMessage("Removed extra class")
            }.onFailure { err ->
                emitMessage("Failed to remove extra class: ${err.localizedMessage ?: "Error"}")
            }
        }
    }

    fun addWaybackAttendanceLog(
        courseId: Long,
        dateEpochDay: Long,
        status: String,
        componentType: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.addManualAttendance(
                    courseId = courseId,
                    dateEpochDay = dateEpochDay,
                    status = status,
                    componentType = componentType
                )
                UniDeckWidgetUpdater.updateAll(app)
                emitMessage("Attendance logged")
            }.onFailure { err ->
                emitMessage("Failed to log attendance: ${err.localizedMessage ?: "Error"}")
            }
        }
    }

    fun markWaybackScheduledClass(
        course: CourseEntity,
        dateEpochDay: Long,
        componentType: String,
        status: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.markScheduledAttendance(
                    courseId = course.id,
                    dateEpochDay = dateEpochDay,
                    componentType = componentType,
                    status = status
                )
                UniDeckWidgetUpdater.updateAll(app)
            }.onFailure { err ->
                emitMessage("Failed to update attendance: ${err.localizedMessage ?: "Error"}")
            }
        }
    }

    private var widgetRefreshJob: kotlinx.coroutines.Job? = null

    private fun scheduleDebouncedWidgetRefresh(delayMs: Long = 400L) {
        widgetRefreshJob?.cancel()
        widgetRefreshJob = viewModelScope.launch {
            kotlinx.coroutines.delay(delayMs)
            UniDeckWidgetUpdater.updateAll(app)
        }
    }

    // --- Course Operations ---
    fun saveCourse(course: CourseEntity) {
        viewModelScope.launch {
            val semId = if (course.semesterId == 0L) {
                activeSemester.value?.id ?: repository.ensureInitialSemester().id
            } else {
                course.semesterId
            }
            val previous = allCourses.value.firstOrNull { it.id == course.id }
            val isScoreOnlyUpdate = previous != null &&
                previous.copy(
                    midSem = course.midSem,
                    quiz1 = course.quiz1,
                    quiz2 = course.quiz2,
                    assignment = course.assignment,
                    endSem = course.endSem,
                    customScoresJson = course.customScoresJson
                ) == course
            repository.saveCourse(course.copy(semesterId = semId))
            if (isScoreOnlyUpdate) {
                scheduleDebouncedWidgetRefresh()
            } else {
                ReminderScheduler.scheduleNextReminder(app)
                UniDeckWidgetUpdater.updateAll(app)
            }
        }
    }

    fun updateCourseProfessorIfChanged(courseId: Long, professorName: String) {
        val trimmed = professorName.trim()
        val course = allCourses.value.firstOrNull { it.id == courseId } ?: return
        val currentProfessor = course.canonicalProfessor()
        if (currentProfessor != trimmed || course.professorName.trim() != trimmed || course.instructor.trim() != trimmed) {
            saveCourse(course.copy(professorName = trimmed, instructor = trimmed))
        }
    }

    fun updateCourseSyllabus(courseId: Long, modules: List<com.unideck.app.domain.SyllabusModule>) {
        viewModelScope.launch {
            val course = allCourses.value.firstOrNull { it.id == courseId } ?: return@launch
            val encoded = com.unideck.app.domain.SyllabusCodec.encode(modules)
            if (course.syllabusJson != encoded) {
                repository.saveCourse(course.copy(syllabusJson = encoded))
            }
        }
    }

    // --- Exam Papers & Local PYQ Vault ---
    fun observePyqFilesForCourse(courseId: Long): Flow<List<com.unideck.app.data.local.PyqFileEntity>> =
        dbIoReady
            .filter { it }
            .flatMapLatest { repository.observePyqFilesByCourse(courseId) }

    fun getPyqFile(entity: com.unideck.app.data.local.PyqFileEntity): java.io.File =
        repository.getPyqFile(entity)

    fun saveExamPaper(paper: com.unideck.app.data.local.ExamPaperEntity) {
        viewModelScope.launch {
            repository.saveExamPaper(paper)
        }
    }

    fun deleteExamPaper(paper: com.unideck.app.data.local.ExamPaperEntity) {
        viewModelScope.launch {
            repository.deleteExamPaper(paper)
            emitMessage("Removed \"${paper.title}\"")
        }
    }

    fun importPyqFile(
        semesterId: Long,
        courseId: Long,
        sourceUri: Uri,
        label: String,
        yearTag: String,
        onResult: (Result<com.unideck.app.data.local.PyqFileEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.importPyqFile(
                semesterId = semesterId,
                courseId = courseId,
                sourceUri = sourceUri,
                label = label,
                yearTag = yearTag
            )
            res.onSuccess {
                emitMessage("Imported PYQ: ${it.label}")
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "Failed to import PYQ file")
            }
            onResult(res)
        }
    }

    fun updatePyqFile(entity: com.unideck.app.data.local.PyqFileEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updatePyqFile(entity)
            emitMessage("PYQ updated")
        }
    }

    fun deletePyqFile(entity: com.unideck.app.data.local.PyqFileEntity) {
        viewModelScope.launch {
            repository.deletePyqFile(entity)
            emitMessage("Deleted \"${entity.label}\"")
        }
    }

    fun deleteCourse(course: CourseEntity) {
        viewModelScope.launch {
            repository.deleteCourse(course)
            ReminderScheduler.scheduleNextReminder(app)
            UniDeckWidgetUpdater.updateAll(app)
            emitMessage("Removed ${course.code}")
        }
    }

    // --- Timetable Schedule Operations ---
    fun saveSchedule(schedule: ClassScheduleEntity) {
        viewModelScope.launch {
            val semId = if (schedule.semesterId == 0L) {
                activeSemester.value?.id ?: repository.ensureInitialSemester().id
            } else {
                schedule.semesterId
            }
            repository.saveSchedule(schedule.copy(semesterId = semId))
            ReminderScheduler.scheduleNextReminder(app)
            UniDeckWidgetUpdater.updateAll(app)
        }
    }

    fun deleteSchedule(schedule: ClassScheduleEntity) {
        viewModelScope.launch {
            repository.deleteSchedule(schedule)
            ReminderScheduler.scheduleNextReminder(app)
            UniDeckWidgetUpdater.updateAll(app)
        }
    }

    // --- Attendance Logging ---
    fun markScheduledClass(
        course: CourseEntity,
        dateEpochDay: Long,
        componentType: String,
        status: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val threshold = preferences.value.minAttendanceThreshold
                val beforeLogs = allAttendanceLogs.value.filter { it.courseId == course.id }
                val beforeStats = AcademicCalculator.computeAttendanceStats(
                    logs = beforeLogs,
                    thresholdPercent = threshold,
                    initialAttended = course.initialAttended,
                    initialTotal = course.initialTotal
                )

                val previousLog = repository.snapshotScheduledSlotLog(
                    courseId = course.id,
                    dateEpochDay = dateEpochDay,
                    componentType = componentType
                )
                repository.markScheduledAttendance(course.id, dateEpochDay, componentType, status)
                pushTodayUndo(
                    dateEpochDay,
                    TodayUndoEntry.SingleSlot(
                        courseId = course.id,
                        dateEpochDay = dateEpochDay,
                        componentType = componentType,
                        previousLog = previousLog
                    )
                )
                UniDeckWidgetUpdater.updateAll(app)
                com.unideck.app.notifications.ReminderScheduler.cancelActiveClassNotifications(
                    context = app,
                    courseId = course.id,
                    epochDay = dateEpochDay
                )
                com.unideck.app.notifications.ReminderScheduler.scheduleNextReminder(app)

                if (status == AttendanceStatus.ABSENT) {
                    checkAndAlertLowAttendance(course, beforeStats.percentage, beforeStats.totalCounted, threshold)
                }
                maybeTriggerSemesterCompletionCelebration(course.semesterId, dateEpochDay)
            }
        }
    }

    fun markTimelineItem(
        item: DailyTimelineItem,
        dateEpochDay: Long,
        status: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val normalizedStatus = AttendanceStatus.normalize(status)
                val threshold = preferences.value.minAttendanceThreshold
                val beforeLogs = allAttendanceLogs.value.filter { it.courseId == item.course.id }
                val beforeStats = AcademicCalculator.computeAttendanceStats(
                    logs = beforeLogs,
                    thresholdPercent = threshold,
                    initialAttended = item.course.initialAttended,
                    initialTotal = item.course.initialTotal
                )

                when {
                    item.oneOffClassId != null -> {
                        val previousLog = repository.snapshotOneOffLog(item.oneOffClassId)
                        repository.markOneOffExtraClass(item.oneOffClassId, normalizedStatus)
                        pushTodayUndo(
                            dateEpochDay,
                            TodayUndoEntry.SingleSlot(
                                courseId = item.course.id,
                                dateEpochDay = dateEpochDay,
                                componentType = item.componentType,
                                previousLog = previousLog,
                                oneOffClassId = item.oneOffClassId
                            )
                        )
                    }
                    item.legacyExtraLogId != null -> {
                        val previousLog = repository.snapshotLogById(item.legacyExtraLogId)
                        repository.markLegacyExtraClassLog(item.legacyExtraLogId, normalizedStatus)
                        pushTodayUndo(
                            dateEpochDay,
                            TodayUndoEntry.SingleSlot(
                                courseId = item.course.id,
                                dateEpochDay = dateEpochDay,
                                componentType = item.componentType,
                                previousLog = previousLog,
                                legacyExtraLogId = item.legacyExtraLogId
                            )
                        )
                    }
                    else -> {
                        val previousLog = repository.snapshotScheduledSlotLog(
                            courseId = item.course.id,
                            dateEpochDay = dateEpochDay,
                            componentType = item.componentType,
                            partStartTime = item.startTime,
                            partEndTime = item.endTime,
                            allowLegacyFallback = item.partIndex == 0
                        )
                        repository.markScheduledAttendance(
                            courseId = item.course.id,
                            dateEpochDay = dateEpochDay,
                            componentType = item.componentType,
                            status = normalizedStatus,
                            partStartTime = item.startTime,
                            partEndTime = item.endTime,
                            allowLegacyFallback = item.partIndex == 0
                        )
                        pushTodayUndo(
                            dateEpochDay,
                            TodayUndoEntry.SingleSlot(
                                courseId = item.course.id,
                                dateEpochDay = dateEpochDay,
                                componentType = item.componentType,
                                previousLog = previousLog,
                                partStartTime = item.startTime,
                                partEndTime = item.endTime,
                                allowLegacyFallback = item.partIndex == 0
                            )
                        )
                    }
                }

                UniDeckWidgetUpdater.updateAll(app)
                ReminderScheduler.cancelActiveClassNotifications(
                    context = app,
                    courseId = item.course.id,
                    epochDay = dateEpochDay,
                    slotId = item.scheduleId ?: item.oneOffClassId?.let { -it },
                    startTime = if (item.hasCustomTime) item.startTime else null
                )
                ReminderScheduler.scheduleNextReminder(app)

                if (normalizedStatus == AttendanceStatus.ABSENT) {
                    checkAndAlertLowAttendance(item.course, beforeStats.percentage, beforeStats.totalCounted, threshold)
                }
                maybeTriggerSemesterCompletionCelebration(item.course.semesterId, dateEpochDay)
            }
        }
    }

    fun createExtraClass(
        course: CourseEntity,
        componentType: String,
        startTime: Int,
        endTime: Int,
        note: String,
        dateEpochDay: Long = _selectedEpochDay.value
    ) {
        viewModelScope.launch {
            val semId = if (course.semesterId != 0L) {
                course.semesterId
            } else {
                activeSemester.value?.id ?: repository.ensureInitialSemester().id
            }
            repository.addOneOffExtraClass(
                semesterId = semId,
                courseId = course.id,
                dateEpochDay = dateEpochDay,
                componentType = componentType,
                startTime = startTime,
                endTime = endTime,
                note = note
            )
            UniDeckWidgetUpdater.updateAll(app)
            emitMessage("Extra class added for ${course.code}")
        }
    }

    fun deleteExtraClass(item: DailyTimelineItem) {
        viewModelScope.launch {
            when {
                item.oneOffClassId != null -> repository.deleteOneOffExtraClass(item.oneOffClassId)
                item.legacyExtraLogId != null -> repository.deleteLegacyExtraClassLog(item.legacyExtraLogId)
                else -> return@launch
            }
            UniDeckWidgetUpdater.updateAll(app)
            emitMessage("Extra class removed for ${item.course.code}")
        }
    }

    fun logManualAttendance(
        course: CourseEntity,
        status: String,
        componentType: String,
        dateEpochDay: Long = _selectedEpochDay.value
    ) {
        viewModelScope.launch {
            val threshold = preferences.value.minAttendanceThreshold
            val beforeLogs = allAttendanceLogs.value.filter { it.courseId == course.id }
            val beforeStats = AcademicCalculator.computeAttendanceStats(
                logs = beforeLogs,
                thresholdPercent = threshold,
                initialAttended = course.initialAttended,
                initialTotal = course.initialTotal
            )

            repository.addManualAttendance(course.id, dateEpochDay, status, componentType)
            UniDeckWidgetUpdater.updateAll(app)
            emitMessage("${course.code} marked ${formatStatusDisplay(status)}")

            if (status == AttendanceStatus.ABSENT) {
                checkAndAlertLowAttendance(course, beforeStats.percentage, beforeStats.totalCounted, threshold)
            }
        }
    }

    fun logExtraClass(
        course: CourseEntity,
        status: String,
        componentType: String,
        startTime: Int? = null,
        endTime: Int? = null,
        note: String = "",
        dateEpochDay: Long = _selectedEpochDay.value
    ) {
        viewModelScope.launch {
            val threshold = preferences.value.minAttendanceThreshold
            val beforeLogs = allAttendanceLogs.value.filter { it.courseId == course.id }
            val beforeStats = AcademicCalculator.computeAttendanceStats(
                logs = beforeLogs,
                thresholdPercent = threshold,
                initialAttended = course.initialAttended,
                initialTotal = course.initialTotal
            )

            val normalizedStatus = AttendanceStatus.normalize(status)
            app.database.uniDeckDao().insertAttendanceLog(
                AttendanceLogEntity(
                    courseId = course.id,
                    dateEpochDay = dateEpochDay,
                    status = normalizedStatus,
                    componentType = componentType,
                    isManualEntry = true,
                    note = note.trim(),
                    isExtraClass = true,
                    customStartTime = startTime,
                    customEndTime = endTime
                )
            )
            UniDeckWidgetUpdater.updateAll(app)
            emitMessage("Extra class added for ${course.code} (${formatStatusDisplay(normalizedStatus)})")

            if (normalizedStatus == AttendanceStatus.ABSENT) {
                checkAndAlertLowAttendance(course, beforeStats.percentage, beforeStats.totalCounted, threshold)
            }
        }
    }

    fun updateAttendanceLogStatus(logId: Long, newStatus: String) {
        viewModelScope.launch {
            val snapshot = repository.updateAttendanceLogStatusWithUndo(logId, newStatus) ?: return@launch
            lastAuditUndo = snapshot
            UniDeckWidgetUpdater.updateAll(app)
            _snackbarEvents.tryEmit(
                UiSnackbarEvent(
                    message = "Log updated to ${formatStatusDisplay(newStatus)}",
                    actionLabel = "Undo",
                    undoAction = SnackbarUndoAction.AUDIT_LOG,
                    durationMs = 1100L
                )
            )
        }
    }

    fun deleteAttendanceLog(logId: Long) {
        viewModelScope.launch {
            val snapshot = repository.deleteAttendanceLogWithUndo(logId) ?: return@launch
            lastAuditUndo = snapshot
            UniDeckWidgetUpdater.updateAll(app)
            _snackbarEvents.tryEmit(
                UiSnackbarEvent(
                    message = "Log entry deleted",
                    actionLabel = "Undo",
                    undoAction = SnackbarUndoAction.AUDIT_LOG,
                    durationMs = 1100L
                )
            )
        }
    }

    fun bulkMarkSelectedDay(targetStatus: String, holidayName: String? = null) {
        viewModelScope.launch {
            val semId = activeSemester.value?.id ?: return@launch
            val epochDay = _selectedEpochDay.value
            val snapshot = repository.bulkMarkDayAttendance(
                semesterId = semId,
                dateEpochDay = epochDay,
                targetStatus = targetStatus,
                holidayName = holidayName,
                weekendDaySwaps = preferences.value.weekendDaySwaps
            )
            if (snapshot.affectedCount > 0 || snapshot.holidayModified) {
                lastBulkSnapshot = snapshot
                pushTodayUndo(epochDay, TodayUndoEntry.Bulk(snapshot))
                if (snapshot.holidayModified) {
                    ReminderScheduler.scheduleNextReminder(app)
                }
                UniDeckWidgetUpdater.updateAll(app)
                val msg = if (targetStatus == AttendanceStatus.PRESENT) {
                    "Marked ${snapshot.affectedCount} ${if (snapshot.affectedCount == 1) "class" else "classes"} Present"
                } else {
                    val label = holidayName?.trim().takeUnless { it.isNullOrBlank() } ?: "Holiday"
                    if (snapshot.affectedCount > 0) {
                        "Marked ${snapshot.affectedCount} ${if (snapshot.affectedCount == 1) "class" else "classes"} as $label"
                    } else {
                        "Marked $label"
                    }
                }
                _snackbarEvents.tryEmit(
                    UiSnackbarEvent(
                        message = msg,
                        actionLabel = "Undo",
                        undoAction = SnackbarUndoAction.BULK_MARK,
                        durationMs = 1100L
                    )
                )
                maybeTriggerSemesterCompletionCelebration(semId, epochDay)
            }
        }
    }

    // --- Exam Dates (Mid-Sem / End-Sem / Others) ---
    fun saveExamDate(exam: ExamDateEntity) {
        viewModelScope.launch {
            val semId = if (exam.semesterId == 0L) {
                activeSemester.value?.id ?: repository.ensureInitialSemester().id
            } else {
                exam.semesterId
            }
            repository.saveExamDate(exam.copy(semesterId = semId))
            ReminderScheduler.scheduleNextReminder(app)
            UniDeckWidgetUpdater.updateAll(app)
            val savedMsg = if (exam.examType == ExamType.OTHER && exam.label.isNotBlank()) {
                "${exam.label.trim()} saved"
            } else {
                "${exam.examType.shortLabel} dates saved"
            }
            emitMessage(savedMsg)
        }
    }

    fun deleteExamDate(exam: ExamDateEntity) {
        viewModelScope.launch {
            repository.deleteExamDate(exam)
            ReminderScheduler.scheduleNextReminder(app)
            UniDeckWidgetUpdater.updateAll(app)
            val removedMsg = if (exam.examType == ExamType.OTHER && exam.label.isNotBlank()) {
                "${exam.label.trim()} removed"
            } else {
                "${exam.examType.shortLabel} dates removed"
            }
            emitMessage(removedMsg)
        }
    }

    fun saveClassNote(item: DailyTimelineItem, dateEpochDay: Long, note: String) {
        viewModelScope.launch {
            when {
                item.oneOffClassId != null -> {
                    repository.updateOneOffExtraClassNote(item.oneOffClassId, note)
                }
                item.legacyExtraLogId != null -> {
                    repository.updateLegacyExtraClassNote(item.legacyExtraLogId, note)
                }
                else -> {
                    repository.saveScheduledClassNote(
                        courseId = item.course.id,
                        dateEpochDay = dateEpochDay,
                        componentType = item.componentType,
                        rawNote = note
                    )
                }
            }
            emitMessage(if (note.isBlank()) "Class note cleared" else "Class note saved")
        }
    }

    fun setWeekendDaySwap(epochDay: Long, dayOfWeek: DayOfWeek?) {
        viewModelScope.launch {
            prefsRepo.setWeekendDaySwap(epochDay, dayOfWeek)
            ReminderScheduler.scheduleNextReminder(app)
            UniDeckWidgetUpdater.updateAll(app)
        }
    }

    fun saveHolidayOrVacation(startEpochDay: Long, endEpochDay: Long, name: String) {
        viewModelScope.launch {
            val semId = activeSemester.value?.id ?: return@launch
            val lo = minOf(startEpochDay, endEpochDay)
            val hi = maxOf(startEpochDay, endEpochDay)
            val snapshot = repository.upsertHolidayRangeWithUndo(semId, lo, hi, name)
            lastBulkSnapshot = snapshot
            ReminderScheduler.scheduleNextReminder(app)
            UniDeckWidgetUpdater.updateAll(app)
            val label = name.trim().ifBlank { "Holiday" }
            val dayCount = (hi - lo + 1L).toInt()
            val msg = if (dayCount > 1) {
                "Saved $label ($dayCount days)"
            } else {
                "Marked $label"
            }
            _snackbarEvents.tryEmit(
                UiSnackbarEvent(
                    message = msg,
                    actionLabel = "Undo",
                    undoAction = SnackbarUndoAction.BULK_MARK,
                    durationMs = 1500L
                )
            )
        }
    }

    fun clearHolidayRange(startEpochDay: Long, endEpochDay: Long) {
        viewModelScope.launch {
            val semId = activeSemester.value?.id ?: return@launch
            val lo = minOf(startEpochDay, endEpochDay)
            val hi = maxOf(startEpochDay, endEpochDay)
            repository.clearHolidayRange(semId, lo, hi)
            ReminderScheduler.scheduleNextReminder(app)
            UniDeckWidgetUpdater.updateAll(app)
            val dayCount = (hi - lo + 1L).toInt()
            emitMessage(if (dayCount > 1) "Vacation removed ($dayCount days)" else "Holiday removed")
        }
    }

    fun updateSelectedDayHolidayName(holidayName: String) {
        viewModelScope.launch {
            val semId = activeSemester.value?.id ?: return@launch
            val epochDay = _selectedEpochDay.value
            repository.upsertHoliday(semId, epochDay, holidayName)
            ReminderScheduler.scheduleNextReminder(app)
            UniDeckWidgetUpdater.updateAll(app)
            val label = holidayName.trim().ifBlank { "Holiday" }
            emitMessage("Holiday updated: $label")
        }
    }

    fun clearSelectedDayHoliday() {
        viewModelScope.launch {
            val semId = activeSemester.value?.id ?: return@launch
            val epochDay = _selectedEpochDay.value
            repository.clearHoliday(semId, epochDay)
            ReminderScheduler.scheduleNextReminder(app)
            UniDeckWidgetUpdater.updateAll(app)
            emitMessage("Holiday label removed")
        }
    }

    fun performUndo(action: SnackbarUndoAction) {
        when (action) {
            SnackbarUndoAction.BULK_MARK -> undoLastBulkMark()
            SnackbarUndoAction.AUDIT_LOG -> undoLastAuditLogChange()
            SnackbarUndoAction.NONE -> Unit
        }
    }

    fun undoLastBulkMark() {
        val snapshot = lastBulkSnapshot ?: return
        lastBulkSnapshot = null
        viewModelScope.launch {
            repository.restoreBulkAttendanceSnapshot(snapshot)
            if (snapshot.holidayModified) {
                ReminderScheduler.scheduleNextReminder(app)
            }
            UniDeckWidgetUpdater.updateAll(app)
            emitMessage("Restored previous attendance")
        }
    }

    fun undoLastAuditLogChange() {
        val snapshot = lastAuditUndo ?: return
        lastAuditUndo = null
        viewModelScope.launch {
            repository.restoreAuditLogSnapshot(snapshot)
            UniDeckWidgetUpdater.updateAll(app)
            emitMessage("Attendance change undone")
        }
    }

    private suspend fun maybeTriggerSemesterCompletionCelebration(
        semesterId: Long,
        markedEpochDay: Long
    ) {
        val currentPrefs = preferences.value
        if (currentPrefs.lastCelebratedSemesterId == semesterId) return

        val sem = activeSemester.value?.takeIf { it.id == semesterId } ?: return
        val endEpoch = sem.endDateEpochDay ?: return

        val dao = app.database.uniDeckDao()
        val schedules = dao.getSchedulesBySemesterSync(sem.id)
        val examDates = dao.getExamDatesBySemesterSync(sem.id)
        val holidayEpochDays = dao.getAllHolidaysSync()
            .asSequence()
            .mapTo(HashSet()) { it.dateEpochDay }
        val weekendDaySwaps = currentPrefs.weekendDaySwaps
        val finalClassEpoch = AcademicCalculator.resolveFinalScheduledClassEpochDay(
            semester = sem,
            schedules = schedules,
            examDates = examDates,
            holidayEpochDays = holidayEpochDays,
            weekendDaySwaps = weekendDaySwaps
        ) ?: endEpoch

        if (markedEpochDay != endEpoch && markedEpochDay != finalClassEpoch) return

        val withinSemester = sem.isDateWithinSemester(markedEpochDay)
        val isExamDay = examDates.isExamEpochDay(markedEpochDay)
        val isHoliday = markedEpochDay in holidayEpochDays
        val effectiveDow = weekendDaySwaps.effectiveDayOfWeek(markedEpochDay).value
        val recurringParts = if (withinSemester && !isExamDay && !isHoliday) {
            schedules
                .filter { it.dayOfWeek == effectiveDow }
                .flatMap { it.splitByWeight() }
        } else {
            emptyList()
        }
        if (recurringParts.isEmpty()) return

        val dayLogs = dao.getAllAttendanceLogsSync().filter { it.dateEpochDay == markedEpochDay }
        val matched = matchLogsToDayScheduleParts(recurringParts, dayLogs)

        val allRecurringMarked = recurringParts.all { part ->
            (part.schedule.id to part.partIndex) in matched
        }

        if (allRecurringMarked) {
            prefsRepo.setLastCelebratedSemesterId(sem.id)
            _semesterCompleteEvents.tryEmit(sem.name)
        }
    }

    private suspend fun checkAndAlertLowAttendance(
        course: CourseEntity,
        previousPercent: Double,
        previousTotal: Int,
        threshold: Int
    ) {
        val updatedLogs = app.database.uniDeckDao().getAllAttendanceLogsSync().filter { it.courseId == course.id }
        val afterStats = AcademicCalculator.computeAttendanceStats(
            logs = updatedLogs,
            thresholdPercent = threshold,
            initialAttended = course.initialAttended,
            initialTotal = course.initialTotal
        )
        val crossedDown = (previousTotal == 0 || previousPercent >= threshold) &&
            afterStats.totalCounted > 0 && afterStats.percentage < threshold
        if (crossedDown) {
            ReminderScheduler.postLowAttendanceAlert(
                context = app,
                courseCode = course.code,
                courseName = course.name,
                currentPercent = afterStats.percentage,
                threshold = threshold,
                classesNeeded = afterStats.classesNeeded
            )
        }
    }

    // --- What-If GPA Simulator ---
    fun setWhatIfGrade(courseId: Long, grade: GradeLetter?) {
        val current = _whatIfGrades.value.toMutableMap()
        if (grade == null) current.remove(courseId) else current[courseId] = grade
        _whatIfGrades.value = current
    }

    fun resetWhatIf() {
        _whatIfGrades.value = emptyMap()
    }

    // --- Timetable PDF ---
    fun getActiveTimetablePdfFile(): File? {
        val semId = activeSemester.value?.id ?: return null
        val file = repository.getTimetablePdfFile(semId)
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun importTimetablePdf(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val semId = activeSemester.value?.id ?: repository.ensureInitialSemester().id
            repository.importTimetablePdf(semId, uri)
                .onSuccess {
                    _pdfVersion.value += 1
                    emitMessage("Timetable PDF saved offline")
                }
                .onFailure {
                    emitMessage("Failed to import PDF: ${it.localizedMessage ?: "Unknown error"}")
                }
        }
    }

    private val _pendingTimetableImport = MutableStateFlow<TimetableImportResult?>(null)
    val pendingTimetableImport: StateFlow<TimetableImportResult?> = _pendingTimetableImport.asStateFlow()

    private val _isCommittingTimetableImport = MutableStateFlow(false)
    val isCommittingTimetableImport: StateFlow<Boolean> = _isCommittingTimetableImport.asStateFlow()

    fun presentTimetableImportPreview(result: TimetableImportResult) {
        _pendingTimetableImport.value = result
    }

    fun dismissTimetableImportPreview() {
        _pendingTimetableImport.value = null
    }

    fun commitTimetableImport(
        createNewSemester: Boolean,
        newSemesterName: String,
        courses: List<ImportedCourseDraft>,
        slots: List<ImportedSlotDraft>
    ) {
        if (_isCommittingTimetableImport.value) return
        viewModelScope.launch(Dispatchers.IO) {
            _isCommittingTimetableImport.value = true
            try {
                val targetSemId = if (createNewSemester) {
                    repository.addSemester(newSemesterName, makeCurrent = true)
                } else {
                    activeSemester.value?.id ?: repository.ensureInitialSemester().id
                }

                val existingCoursesByCode = if (createNewSemester) {
                    emptyMap()
                } else {
                    allCourses.value
                        .filter { it.semesterId == targetSemId }
                        .associateBy { it.code.trim().uppercase() }
                }

                val draftIdToCourseId = HashMap<String, Long>()
                for (draft in courses) {
                    if (!draft.included) continue
                    val normCode = draft.code.trim().uppercase()
                    val existing = existingCoursesByCode[normCode]
                    val resolvedInstructor = draft.instructor.ifBlank { draft.professorName }.trim()
                    val savedId = if (existing != null) {
                        val updatedCourse = existing.copy(
                            name = draft.name.trim().ifBlank { existing.name },
                            shortName = draft.shortName.trim().ifBlank { null } ?: existing.shortName,
                            professorName = resolvedInstructor.ifBlank { existing.professorName },
                            instructor = resolvedInstructor.ifBlank { existing.instructor },
                            credits = draft.credits.coerceAtLeast(0.0),
                            isLab = draft.isLab
                        )
                        if (updatedCourse != existing) {
                            repository.saveCourse(updatedCourse)
                        }
                        existing.id
                    } else {
                        repository.saveCourse(
                            CourseEntity(
                                semesterId = targetSemId,
                                code = draft.code.trim(),
                                name = draft.name.trim().ifBlank { draft.code.trim() },
                                shortName = draft.shortName.trim().ifBlank { null },
                                professorName = resolvedInstructor,
                                instructor = resolvedInstructor,
                                credits = draft.credits.coerceAtLeast(0.0),
                                isLab = draft.isLab
                            )
                        )
                    }
                    draftIdToCourseId[draft.id] = savedId
                }

                val existingSlotsByKey = if (createNewSemester) {
                    mutableMapOf()
                } else {
                    allSchedules.value
                        .filter { it.semesterId == targetSemId }
                        .associateBy { "${it.courseId}|${it.dayOfWeek}|${it.startTime}|${it.endTime}|${it.componentType.uppercase()}" }
                        .toMutableMap()
                }

                var importedSlotCount = 0
                for (slot in slots) {
                    val courseId = draftIdToCourseId[slot.courseDraftId] ?: continue
                    val key = "$courseId|${slot.dayOfWeek}|${slot.startTime}|${slot.endTime}|${slot.componentType.uppercase()}"
                    val existingSlot = existingSlotsByKey[key]
                    if (existingSlot != null) {
                        val updatedSlot = existingSlot.copy(
                            roomNumber = slot.roomNumber.trim().ifBlank { existingSlot.roomNumber },
                            instructor = slot.instructor.trim().ifBlank { existingSlot.instructor }
                        )
                        if (updatedSlot != existingSlot) {
                            repository.saveSchedule(updatedSlot)
                            existingSlotsByKey[key] = updatedSlot
                        }
                    } else {
                        val inserted = ClassScheduleEntity(
                            courseId = courseId,
                            semesterId = targetSemId,
                            dayOfWeek = slot.dayOfWeek,
                            startTime = slot.startTime,
                            endTime = slot.endTime,
                            roomNumber = slot.roomNumber.trim(),
                            instructor = slot.instructor.trim(),
                            componentType = slot.componentType
                        )
                        val newSlotId = repository.saveSchedule(inserted)
                        existingSlotsByKey[key] = inserted.copy(id = newSlotId)
                        importedSlotCount++
                    }
                }

                if (createNewSemester) {
                    _whatIfGrades.value = emptyMap()
                }
                _browsingSemesterId.value = targetSemId
                ReminderScheduler.scheduleNextReminder(app)
                UniDeckWidgetUpdater.updateAll(app)
                _pendingTimetableImport.value = null
                emitMessage("Imported ${draftIdToCourseId.size} courses & $importedSlotCount slots")
            } catch (t: Throwable) {
                emitMessage("Failed to save imported timetable: ${t.localizedMessage ?: "Unknown error"}")
            } finally {
                _isCommittingTimetableImport.value = false
            }
        }
    }

    fun removeTimetablePdf() {
        viewModelScope.launch(Dispatchers.IO) {
            val semId = activeSemester.value?.id ?: return@launch
            repository.removeTimetablePdf(semId)
            _pdfVersion.value += 1
            emitMessage("Timetable PDF removed")
        }
    }

    // --- Timetable Image (.jpg / .jpeg / .png, additive to PDF) ---
    fun importTimetableImage(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val semId = activeSemester.value?.id ?: repository.ensureInitialSemester().id
            repository.importTimetableImage(semId, uri)
                .onSuccess { saved ->
                    _imageVersion.value += 1
                    emitMessage("Timetable image (${saved.extension.uppercase()}) saved offline")
                }
                .onFailure {
                    emitMessage(it.localizedMessage ?: "Failed to import image")
                }
        }
    }

    fun removeTimetableImage() {
        viewModelScope.launch(Dispatchers.IO) {
            val semId = activeSemester.value?.id ?: return@launch
            repository.removeTimetableImage(semId)
            _imageVersion.value += 1
            emitMessage("Timetable image removed")
        }
    }

    // --- Preferences ---
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        runCatching {
            prefsRepo.setThemeMode(mode)
            UniDeckWidgetUpdater.updateAll(app)
        }
    }
    fun setPitchBlack(enabled: Boolean) = viewModelScope.launch {
        runCatching {
            prefsRepo.setPitchBlack(enabled)
            UniDeckWidgetUpdater.updateAll(app)
        }
    }
    fun setDynamicMonet(enabled: Boolean) = viewModelScope.launch {
        runCatching {
            prefsRepo.setDynamicMonet(enabled)
            UniDeckWidgetUpdater.updateAll(app)
        }
    }
    fun setAccentKey(key: String) = viewModelScope.launch {
        runCatching {
            prefsRepo.setAccentKey(key, disableDynamicMonet = true)
            UniDeckWidgetUpdater.updateAll(app)
        }
    }
    fun setPaletteIndex(index: Int) = viewModelScope.launch {
        runCatching {
            prefsRepo.setPaletteIndex(index)
            UniDeckWidgetUpdater.updateAll(app)
        }
    }
    fun setCutCorners(enabled: Boolean) = viewModelScope.launch {
        runCatching { prefsRepo.setCutCorners(enabled) }
    }
    fun setPaletteStyle(style: String) = viewModelScope.launch {
        runCatching {
            prefsRepo.setPaletteStyle(style)
            UniDeckWidgetUpdater.updateAll(app)
        }
    }
    fun setUseSystemFont(useSystem: Boolean) = viewModelScope.launch {
        runCatching { prefsRepo.setUseSystemFont(useSystem) }
    }
    fun setDefaultAttendanceTab(tabIndex: Int) = viewModelScope.launch {
        runCatching { prefsRepo.setDefaultAttendanceTab(tabIndex) }
    }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch {
        runCatching { prefsRepo.setHapticsEnabled(enabled) }
    }
    fun setFontFamily(fontKey: String) = viewModelScope.launch {
        runCatching { prefsRepo.setFontFamily(fontKey) }
    }
    fun setCompanionEnabled(enabled: Boolean) = viewModelScope.launch {
        runCatching { prefsRepo.setCompanionEnabled(enabled) }
    }
    fun setSelectedCompanion(companion: String) = viewModelScope.launch {
        runCatching {
            prefsRepo.setSelectedCompanion(companion)
            UniDeckWidgetUpdater.updateAll(app)
        }
    }
    fun completeOnboarding() = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.setOnboardingCompleted(true)
        }
    }

    fun markJumpToTodayTutorialSeen() = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.setJumpToTodayTutorialSeen(true)
        }
    }

    fun markWhatIfTutorialSeen() = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.setWhatIfTutorialSeen(true)
        }
    }

    fun markAiImportTutorialSeen() = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.setAiImportTutorialSeen(true)
        }
    }

    fun markAutoParseTutorialSeen() = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.setAutoParseTutorialSeen(true)
        }
    }

    fun markCramModeTutorialSeen() = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.setCramModeTutorialSeen(true)
        }
    }

    fun markSyllabusTutorialSeen(alsoMarkCramMode: Boolean = false) = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.setSyllabusTutorialSeen(true)
            if (alsoMarkCramMode) {
                prefsRepo.setCramModeTutorialSeen(true)
            }
        }
    }

    fun markWaybackTutorialSeen() = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.setWaybackTutorialSeen(true)
        }
    }

    fun markBaselineTutorialSeen() = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.setBaselineTutorialSeen(true)
        }
    }

    fun markSnapBoardTutorialSeen() = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.setSnapBoardTutorialSeen(true)
        }
    }

    fun markBoardMultiSelectTutorialSeen() = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.setBoardMultiSelectTutorialSeen(true)
        }
    }

    fun resetTutorials() = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.resetAllTutorials()
            emitMessage("Tutorials reset. Re-open tabs to preview.")
        }
    }

    fun markUndoSingleEntryHintShown() = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.setUndoSingleEntryHintShown(true)
        }
    }

    fun setTargetCgpa(target: Float?) = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.setTargetCgpa(target)
            UniDeckWidgetUpdater.updateAll(getApplication())
        }
    }

    fun refreshDetectedOnboardingBackup() = viewModelScope.launch(Dispatchers.IO) {
        refreshDetectedOnboardingBackupSync()
    }

    private fun refreshDetectedOnboardingBackupSync() {
        _detectedOnboardingBackupUri.value = detectLatestOnboardingBackupUri()
    }

    private fun detectLatestOnboardingBackupUri(): Uri? {
        // (a) Configured auto-backup folder via DocumentFile
        val folderUriStr = preferences.value.autoBackupFolderUri
        if (!folderUriStr.isNullOrBlank()) {
            val treeUri = runCatching { Uri.parse(folderUriStr) }.getOrNull()
            val hasPersistedWritePermission = treeUri != null &&
                app.contentResolver.persistedUriPermissions.any { perm ->
                    perm.uri == treeUri && perm.isWritePermission
                }
            if (treeUri != null && hasPersistedWritePermission) {
                val latestTreeDoc = runCatching {
                    DocumentFile.fromTreeUri(app, treeUri)
                        ?.takeIf { it.exists() }
                        ?.listFiles()
                        ?.asSequence()
                        ?.filter { doc ->
                            doc.isFile &&
                                doc.name?.endsWith(".unideck", ignoreCase = true) == true &&
                                doc.length() > 0L
                        }
                        ?.maxByOrNull { it.lastModified() }
                        ?.uri
                }.getOrNull()
                if (latestTreeDoc != null) return latestTreeDoc
            }
        }

        // (b) MediaStore.Downloads (API 29+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val mediaStoreUri = runCatching {
                val projection = arrayOf(
                    MediaStore.Downloads._ID,
                    MediaStore.Downloads.DISPLAY_NAME,
                    MediaStore.Downloads.SIZE
                )
                app.contentResolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${MediaStore.Downloads.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.SIZE)
                    while (cursor.moveToNext()) {
                        val name = cursor.getString(nameCol).orEmpty()
                        val size = cursor.getLong(sizeCol)
                        if (name.endsWith(".unideck", ignoreCase = true) && size > 0L) {
                            val id = cursor.getLong(idCol)
                            return@use ContentUris.withAppendedId(
                                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                                id
                            )
                        }
                    }
                    null
                }
            }.getOrNull()
            if (mediaStoreUri != null) return mediaStoreUri
        }

        // (c) App internal filesDir / cacheDir
        val localFile = runCatching {
            listOf(app.filesDir, app.cacheDir)
                .asSequence()
                .flatMap { dir -> dir.walkTopDown().maxDepth(2) }
                .filter { file ->
                    file.isFile &&
                        file.name.endsWith(".unideck", ignoreCase = true) &&
                        file.length() > 0L
                }
                .maxByOrNull { it.lastModified() }
        }.getOrNull()
        return localFile?.let { Uri.fromFile(it) }
    }

    fun completeOnboardingSetup(
        semesterName: String,
        startEpochDay: Long?,
        endEpochDay: Long?,
        minAttendancePercent: Int,
        courseName: String,
        courseCode: String,
        initialStatus: String?
    ) = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.setMinAttendanceThreshold(minAttendancePercent.coerceIn(50, 95))

            val existing = activeSemester.value ?: repository.ensureInitialSemester()
            val updatedSemester = existing.copy(
                name = semesterName.trim().ifBlank { "Sem 1" },
                startDateEpochDay = startEpochDay,
                endDateEpochDay = endEpochDay
            )
            repository.updateSemester(updatedSemester)

            val cleanedCourseName = courseName.trim()
            if (cleanedCourseName.isNotEmpty()) {
                val cleanedCode = courseCode.trim()
                val courseId = repository.saveCourse(
                    CourseEntity(
                        semesterId = updatedSemester.id,
                        code = cleanedCode,
                        name = cleanedCourseName,
                        credits = 3.0,
                        isLab = false
                    )
                )
                val normalizedStatus = initialStatus
                    ?.trim()
                    ?.uppercase()
                    ?.let { AttendanceStatus.normalize(it) }
                if (normalizedStatus == AttendanceStatus.PRESENT ||
                    normalizedStatus == AttendanceStatus.ABSENT ||
                    normalizedStatus == AttendanceStatus.CANCELLED
                ) {
                    val today = LocalDate.now()
                    repository.saveSchedule(
                        ClassScheduleEntity(
                            courseId = courseId,
                            semesterId = updatedSemester.id,
                            dayOfWeek = today.dayOfWeek.value,
                            startTime = 540,
                            endTime = 600,
                            componentType = ComponentType.LECTURE
                        )
                    )
                    repository.markScheduledAttendance(
                        courseId = courseId,
                        dateEpochDay = today.toEpochDay(),
                        componentType = ComponentType.LECTURE,
                        status = normalizedStatus
                    )
                }
            }

            prefsRepo.setOnboardingCompleted(true)
            ReminderScheduler.scheduleNextReminder(app)
            UniDeckWidgetUpdater.updateAll(app)
        }
    }
    fun saveUserProfile(
        userName: String,
        birthMonth: Int?,
        birthDay: Int?,
        showConfirmation: Boolean = true
    ) = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.setUserProfile(userName, birthMonth, birthDay)
            if (birthMonth != null && birthDay != null) {
                BirthdayNotificationScheduler.scheduleNextBirthday(app, birthMonth, birthDay)
                if (BirthdayNotificationScheduler.isUserBirthday(birthMonth, birthDay, LocalDate.now())) {
                    _birthdayCelebrationEvents.tryEmit(Unit)
                }
            } else {
                BirthdayNotificationScheduler.cancelBirthdayNotification(app)
            }
            if (showConfirmation) {
                emitMessage("Profile saved")
            }
        }
    }
    fun clearBirthdate() = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.clearBirthdate()
            BirthdayNotificationScheduler.cancelBirthdayNotification(app)
            emitMessage("Birthdate cleared")
        }
    }
    fun dismissBirthdayBanner(year: Int = LocalDate.now().year) = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            prefsRepo.dismissBirthdayBanner(year)
        }
    }
    fun setAcademicNotes(notes: List<com.unideck.app.data.prefs.AcademicNoteItem>) = viewModelScope.launch {
        prefsRepo.setAcademicNotes(notes)
    }
    fun setAcademicTasks(tasks: List<com.unideck.app.data.prefs.AcademicTaskItem>) = viewModelScope.launch {
        prefsRepo.setAcademicTasks(tasks)
    }
    fun setAcademicMilestones(milestones: List<com.unideck.app.data.prefs.AcademicMilestoneItem>) = viewModelScope.launch {
        prefsRepo.setAcademicMilestones(milestones)
    }
    fun setMinAttendanceThreshold(threshold: Int) = viewModelScope.launch {
        prefsRepo.setMinAttendanceThreshold(threshold)
        UniDeckWidgetUpdater.updateAll(app)
    }
    fun setUse24HourFormat(use24Hour: Boolean) = viewModelScope.launch {
        prefsRepo.setUse24HourFormat(use24Hour)
        ReminderScheduler.scheduleNextReminder(app)
        UniDeckWidgetUpdater.updateAll(app)
    }
    fun setCourseGradingConfig(courseId: Long, config: com.unideck.app.data.prefs.CourseGradingConfig?) = viewModelScope.launch {
        runCatching {
            prefsRepo.setCourseGradingConfig(courseId, config)
            UniDeckWidgetUpdater.updateAll(app)
        }
    }

    fun setGradeCutoffs(cutoffs: GradeCutoffs) = viewModelScope.launch {
        prefsRepo.setGradeCutoffs(cutoffs)
        UniDeckWidgetUpdater.updateAll(app)
        emitMessage("Grading scale updated")
    }

    fun setTheoryComponents(components: List<com.unideck.app.data.prefs.AssessmentComponent>) = viewModelScope.launch {
        prefsRepo.setTheoryComponents(components)
        UniDeckWidgetUpdater.updateAll(app)
        emitMessage("Theory marking scheme updated")
    }

    fun setLabComponents(components: List<com.unideck.app.data.prefs.AssessmentComponent>) = viewModelScope.launch {
        prefsRepo.setLabComponents(components)
        UniDeckWidgetUpdater.updateAll(app)
        emitMessage("Lab marking scheme updated")
    }

    fun resetTheoryComponents() = viewModelScope.launch {
        prefsRepo.resetTheoryComponents()
        UniDeckWidgetUpdater.updateAll(app)
        emitMessage("Theory scheme reset to 50/50 default")
    }

    fun resetLabComponents() = viewModelScope.launch {
        prefsRepo.resetLabComponents()
        UniDeckWidgetUpdater.updateAll(app)
        emitMessage("Lab scheme reset to 60/40 default")
    }

    fun saveCourseCustomScheme(
        course: CourseEntity,
        components: List<com.unideck.app.data.prefs.AssessmentComponent>
    ) = viewModelScope.launch {
        val updated = course.withCustomScheme(components)
        repository.saveCourse(updated)
        UniDeckWidgetUpdater.updateAll(app)
        emitMessage("${course.code.ifBlank { course.name }} marking scheme updated")
    }

    fun resetCourseCustomScheme(course: CourseEntity) = viewModelScope.launch {
        val updated = course.withCustomScheme(null)
        repository.saveCourse(updated)
        UniDeckWidgetUpdater.updateAll(app)
        emitMessage("${course.code.ifBlank { course.name }} reset to default scheme")
    }
    fun setReminderLeadMinutes(minutes: Int) = viewModelScope.launch {
        val safeMinutes = minutes.coerceAtLeast(0)
        prefsRepo.setReminderLeadMinutes(safeMinutes)
        ReminderScheduler.scheduleNextReminder(app)
        val label = if (safeMinutes == 0) "Class reminders turned off" else "Reminders set to $safeMinutes min before class"
        emitMessage(label)
    }
    fun setLiveClassNotificationEnabled(@Suppress("UNUSED_PARAMETER") enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setLiveClassNotificationEnabled(false)
        ReminderScheduler.cancelLiveOngoingClassNotification(app)
    }
    fun setSkipTomorrowAlertEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setSkipTomorrowAlertEnabled(enabled)
        if (enabled) {
            com.unideck.app.notifications.SkipTomorrowAlertScheduler.scheduleNextCheck(app)
        } else {
            com.unideck.app.notifications.SkipTomorrowAlertScheduler.cancelScheduledCheck(app)
        }
    }
    fun setSkipTomorrowAlertMinutes(minutes: Int) = viewModelScope.launch {
        val safeMinutes = minutes.coerceIn(0, 1439)
        prefsRepo.setSkipTomorrowAlertMinutes(safeMinutes)
        com.unideck.app.notifications.SkipTomorrowAlertScheduler.scheduleNextCheck(app)
    }
    private val appIconSwitchMutex = Mutex()

    fun selectAppIcon(iconKey: String) = viewModelScope.launch {
        appIconSwitchMutex.withLock {
            val resolved = AppIconManager.resolveIcon(iconKey)
            val previousKey = runCatching { preferences.value.activeIconKey }.getOrNull()
            if (previousKey != null && resolved.key == AppIconManager.normalizeIconKey(previousKey)) {
                return@withLock
            }
            val applyResult = withContext(Dispatchers.IO) {
                AppIconManager.applyAppIcon(
                    context = app,
                    selectedKey = resolved.key,
                    previousKey = previousKey
                )
            }
            if (applyResult.isSuccess) {
                prefsRepo.setActiveIconKey(resolved.key)
            }
        }
    }

    fun unlockSecretIcon() = viewModelScope.launch {
        prefsRepo.setHasUnlockedSecretIcon(true)
    }

    suspend fun calculateVaultSizeBytes(semesterIds: Set<Long>? = null): Long =
        repository.calculateVaultSizeBytes(semesterIds)

    fun setAutoBackupIncludeMedia(includeMedia: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        prefsRepo.setAutoBackupIncludeMedia(includeMedia)
    }

    fun setBoardNotesSaveToGallery(enabled: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        prefsRepo.setBoardNotesSaveToGallery(enabled)
    }

    fun setSyllabusProgressMode(mode: com.unideck.app.domain.SyllabusProgressMode) = viewModelScope.launch(Dispatchers.IO) {
        prefsRepo.setSyllabusProgressMode(mode)
    }

    // --- Dual .unideck / .json Backup Export & Safe Merge Import ---
    fun exportBackup(
        uri: Uri,
        formatLabel: String = ".unideck",
        includeMedia: Boolean = false
    ) = viewModelScope.launch(Dispatchers.IO) {
        if (_isBackingUpNow.value) return@launch
        _isBackingUpNow.value = true
        try {
            repository.exportBackupToUri(uri, includeMedia)
                .onSuccess { emitMessage("Backup exported ($formatLabel)") }
                .onFailure { emitMessage("Export failed: ${it.localizedMessage ?: "Error"}") }
        } finally {
            _isBackingUpNow.value = false
        }
    }

    fun handleIncomingBackupUri(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        val previousStaged = _pendingBackupImport.value?.sourceUri
        _pendingImportUri.value = uri
        repository.inspectBackupUri(uri)
            .onSuccess { pending ->
                if (previousStaged != pending.sourceUri) {
                    repository.cleanupStagedBackupImport(previousStaged)
                }
                _pendingBackupImport.value = pending
            }
            .onFailure { err ->
                _pendingImportUri.value = null
                emitMessage(err.localizedMessage?.takeIf { it.isNotBlank() } ?: "Not a valid UniDeck backup file")
            }
    }

    fun dismissPendingBackupImport() {
        if (!_isImportingBackup.value) {
            val staged = _pendingBackupImport.value?.sourceUri
            _pendingImportUri.value = null
            _pendingBackupImport.value = null
            repository.cleanupStagedBackupImport(staged)
        }
    }

    fun shareCurrentSemesterTimetable() = shareTimetableForSemesters(null)

    suspend fun exportCalendarIcsForSemesters(semesterIds: List<Long>): Result<Pair<Uri, Int>> =
        repository.exportCalendarIcsForSemesters(app, semesterIds)

    fun shareTimetableForSemesters(
        semesterIds: List<Long>? = null,
        includeSyllabi: Boolean = true,
        includeMedia: Boolean = false
    ) = viewModelScope.launch(Dispatchers.IO) {
        if (_isSharingSemester.value) return@launch
        _isSharingSemester.value = true
        try {
            repository.createSharedTimetableFile(semesterIds, includeSyllabi, includeMedia)
                .onSuccess { exportFile ->
                    _shareTimetableEvents.tryEmit(exportFile)
                }
                .onFailure { err ->
                    emitMessage("Could not share semester: ${err.localizedMessage ?: "Error"}")
                }
        } finally {
            _isSharingSemester.value = false
        }
    }

    fun confirmPendingBackupImport(
        mode: ImportMode = ImportMode.MERGE,
        targetSemesterId: Long? = null,
        mergeIntoMatchingSemesters: Boolean = false
    ) = viewModelScope.launch(Dispatchers.IO) {
        val pending = _pendingBackupImport.value ?: return@launch
        if (_isImportingBackup.value) return@launch
        _isImportingBackup.value = true
        try {
            when (pending) {
                is PendingBackupImport.FullBackup -> {
                    repository.importBackupPayload(
                        payload = pending.payload,
                        mode = mode,
                        sourceUri = pending.sourceUri,
                        isZipContainer = pending.isZipContainer
                    )
                        .onSuccess { result ->
                            _pendingImportUri.value = null
                            _pendingBackupImport.value = null
                            _whatIfGrades.value = emptyMap()
                            if (!preferences.value.hasCompletedOnboarding) {
                                prefsRepo.setOnboardingCompleted(true)
                            }
                            ReminderScheduler.scheduleNextReminder(app)
                            UniDeckWidgetUpdater.updateAll(app)
                            val totalAdded = result.semestersAdded + result.coursesAdded +
                                result.schedulesAdded + result.logsAdded + result.oneOffsAdded +
                                result.examDatesAdded
                            val summary = if (mode == ImportMode.REPLACE_ALL) {
                                "Restored backup (${result.semestersAdded} sem, ${result.coursesAdded} courses)"
                            } else if (totalAdded == 0 && result.semestersMatched == 0) {
                                "Backup already up to date - existing data preserved"
                            } else {
                                val parts = buildList {
                                    if (result.semestersAdded > 0) add("${result.semestersAdded} sem")
                                    if (result.semestersMatched > 0) add("${result.semestersMatched} updated")
                                    if (result.coursesAdded > 0) add("${result.coursesAdded} courses")
                                    if (result.schedulesAdded > 0) add("${result.schedulesAdded} slots")
                                    if (result.examDatesAdded > 0) add("${result.examDatesAdded} exams")
                                    if (result.logsAdded > 0) add("${result.logsAdded} logs")
                                }.ifEmpty { listOf("$totalAdded items") }
                                "Merged into UniDeck (${parts.joinToString(", ")})"
                            }
                            emitMessage(summary)
                        }
                        .onFailure { err ->
                            _pendingImportUri.value = null
                            _pendingBackupImport.value = null
                            emitMessage("Import failed: ${err.localizedMessage ?: "Error"}")
                        }
                }

                is PendingBackupImport.TimetableShare -> {
                    repository.importSharedTimetablePayload(
                        payload = pending.payload,
                        targetSemesterId = targetSemesterId,
                        sourceUri = pending.sourceUri,
                        isZipContainer = pending.isZipContainer
                    )
                        .onSuccess { result ->
                            _pendingImportUri.value = null
                            _pendingBackupImport.value = null
                            if (!preferences.value.hasCompletedOnboarding) {
                                prefsRepo.setOnboardingCompleted(true)
                            }
                            ReminderScheduler.scheduleNextReminder(app)
                            UniDeckWidgetUpdater.updateAll(app)
                            val courseWord = if (result.coursesAdded == 1) "course" else "courses"
                            val slotWord = if (result.schedulesAdded == 1) "slot" else "slots"
                            val holidayPart = if (result.holidaysAdded > 0) {
                                val holidayWord = if (result.holidaysAdded == 1) "holiday" else "holidays"
                                ", ${result.holidaysAdded} $holidayWord"
                            } else {
                                ""
                            }
                            emitMessage(
                                "Added \"${result.semesterName}\" (${result.coursesAdded} $courseWord, ${result.schedulesAdded} $slotWord$holidayPart)"
                            )
                        }
                        .onFailure { err ->
                            _pendingImportUri.value = null
                            _pendingBackupImport.value = null
                            emitMessage("Import failed: ${err.localizedMessage ?: "Error"}")
                        }
                }

                is PendingBackupImport.MultiTimetableShare -> {
                    repository.importMultiSharedTimetablePayload(
                        payload = pending.payload,
                        mergeIntoMatchingSemesters = mergeIntoMatchingSemesters,
                        sourceUri = pending.sourceUri,
                        isZipContainer = pending.isZipContainer
                    )
                        .onSuccess { result ->
                            _pendingImportUri.value = null
                            _pendingBackupImport.value = null
                            if (!preferences.value.hasCompletedOnboarding) {
                                prefsRepo.setOnboardingCompleted(true)
                            }
                            ReminderScheduler.scheduleNextReminder(app)
                            UniDeckWidgetUpdater.updateAll(app)
                            val semWord = if (result.totalSemesters == 1) "semester" else "semesters"
                            val courseWord = if (result.totalCoursesAdded == 1) "course" else "courses"
                            val slotWord = if (result.totalSchedulesAdded == 1) "slot" else "slots"
                            val holidayPart = if (result.totalHolidaysAdded > 0) {
                                val holidayWord = if (result.totalHolidaysAdded == 1) "holiday" else "holidays"
                                ", ${result.totalHolidaysAdded} $holidayWord"
                            } else {
                                ""
                            }
                            val summary = if (mergeIntoMatchingSemesters && result.semestersMatched > 0) {
                                "Merged ${result.totalSemesters} $semWord (${result.semestersAdded} new, ${result.semestersMatched} matched · ${result.totalCoursesAdded} $courseWord, ${result.totalSchedulesAdded} $slotWord$holidayPart)"
                            } else {
                                "Imported ${result.totalSemesters} $semWord (${result.totalCoursesAdded} $courseWord, ${result.totalSchedulesAdded} $slotWord$holidayPart)"
                            }
                            emitMessage(summary)
                        }
                        .onFailure { err ->
                            _pendingImportUri.value = null
                            _pendingBackupImport.value = null
                            emitMessage("Import failed: ${err.localizedMessage ?: "Error"}")
                        }
                }
            }
        } finally {
            if (_pendingBackupImport.value == null) {
                repository.cleanupStagedBackupImport(pending.sourceUri)
            }
            _isImportingBackup.value = false
        }
    }

    fun importBackup(uri: Uri) {
        handleIncomingBackupUri(uri)
    }

    // --- Automatic Daily Local Backup (SAF + WorkManager) ---
    fun onAutoBackupFolderSelected(treeUri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val persisted = runCatching {
            app.contentResolver.takePersistableUriPermission(treeUri, flags)
        }.isSuccess
        if (!persisted) {
            emitMessage("Could not persist access to selected folder")
            return@launch
        }
        val displayName = BackupManager.resolveFolderDisplayName(app, treeUri)
        prefsRepo.setAutoBackupFolder(
            uriString = treeUri.toString(),
            displayName = displayName,
            enable = true
        )
        AutoBackupScheduler.scheduleDailyBackup(app)
        emitMessage("Auto daily backup enabled in \"$displayName\"")
    }

    fun setAutoBackupEnabled(enabled: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        if (!enabled) {
            prefsRepo.setAutoBackupEnabled(false)
            AutoBackupScheduler.cancelDailyBackup(app)
            emitMessage("Auto daily backup turned off")
            return@launch
        }
        val uriStr = preferences.value.autoBackupFolderUri
        val treeUri = uriStr?.let { runCatching { Uri.parse(it) }.getOrNull() }
        if (treeUri == null || !app.backupManager.hasPersistedWritePermission(treeUri)) {
            prefsRepo.setAutoBackupEnabled(false)
            AutoBackupScheduler.cancelDailyBackup(app)
            emitMessage("Please choose a local backup folder first")
            return@launch
        }
        prefsRepo.setAutoBackupEnabled(true)
        AutoBackupScheduler.scheduleDailyBackup(app)
        emitMessage("Auto daily backup scheduled every 24h")
    }

    fun runAutoBackupNow() = viewModelScope.launch(Dispatchers.IO) {
        if (_isBackingUpNow.value) return@launch
        val uriStr = preferences.value.autoBackupFolderUri
        val treeUri = uriStr?.let { runCatching { Uri.parse(it) }.getOrNull() }
        if (treeUri == null) {
            emitMessage("Choose a local backup folder first")
            return@launch
        }
        _isBackingUpNow.value = true
        try {
            repository.performDailyLocalBackup(
                treeUri = treeUri,
                includeMedia = preferences.value.autoBackupIncludeMedia
            )
                .onSuccess { fileName ->
                    emitMessage("Saved $fileName")
                }
                .onFailure { err ->
                    emitMessage("Backup failed: ${err.localizedMessage ?: "Error"}")
                }
        } finally {
            _isBackingUpNow.value = false
        }
    }

    companion object {
        fun isSemesterArchived(
            semester: SemesterEntity,
            completedSemesterIds: Set<Long>,
            todayEpochDay: Long = LocalDate.now().toEpochDay()
        ): Boolean = SemesterStateResolver.isArchived(semester, completedSemesterIds, todayEpochDay)

        /**
         * Unified read-only lock rule: ALL archived semesters are locked by default
         * until explicitly unlocked for the current session.
         */
        fun isSemesterReadOnlyLocked(
            semester: SemesterEntity,
            completedSemesterIds: Set<Long>,
            todayEpochDay: Long = LocalDate.now().toEpochDay(),
            unlockedSemesterIds: Set<Long> = emptySet()
        ): Boolean = SemesterStateResolver.isReadOnlyLocked(
            semester = semester,
            completedSemesterIds = completedSemesterIds,
            unlockedSemesterIds = unlockedSemesterIds,
            todayEpochDay = todayEpochDay
        )

        /**
         * Resolves the inclusive `[startEpochDay, endEpochDay]` bounds for Wayback mode,
         * strictly clamped to the selected semester's date bounds when defined.
         */
        fun resolveWaybackBounds(
            semester: SemesterEntity,
            semesterLogs: List<AttendanceLogEntity> = emptyList(),
            todayEpochDay: Long = LocalDate.now().toEpochDay()
        ): Pair<Long, Long> {
            val logMin = semesterLogs.minOfOrNull { it.dateEpochDay }
            val logMax = semesterLogs.maxOfOrNull { it.dateEpochDay }
            val start = semester.startDateEpochDay ?: logMin ?: semester.endDateEpochDay ?: todayEpochDay
            val rawEnd = semester.endDateEpochDay ?: logMax ?: start
            val end = maxOf(start, rawEnd)
            return start to end
        }

        fun resolveWaybackStartEpochDay(
            semester: SemesterEntity,
            semesterLogs: List<AttendanceLogEntity> = emptyList(),
            todayEpochDay: Long = LocalDate.now().toEpochDay()
        ): Long = resolveWaybackBounds(semester, semesterLogs, todayEpochDay).first

        fun clampEpochDayToWaybackBounds(
            epochDay: Long,
            semester: SemesterEntity,
            semesterLogs: List<AttendanceLogEntity> = emptyList(),
            todayEpochDay: Long = LocalDate.now().toEpochDay()
        ): Long {
            val (start, end) = resolveWaybackBounds(semester, semesterLogs, todayEpochDay)
            return epochDay.coerceIn(start, end)
        }

        /**
         * Calculates exact remaining classes for [course] from [todayEpochDay] through
         * [semester]'s end date, excluding holidays and exam ranges while honoring weekend day-swaps.
         */
        fun computeSubjectRemainingProjection(
            course: CourseEntity,
            semester: SemesterEntity?,
            courseSchedules: List<ClassScheduleEntity>,
            courseLogs: List<AttendanceLogEntity>,
            courseOneOffs: List<OneOffClassEntity> = emptyList(),
            examDates: List<ExamDateEntity> = emptyList(),
            holidayEpochDays: Set<Long> = emptySet(),
            holidays: List<HolidayEntity> = emptyList(),
            weekendDaySwaps: Map<Long, String> = emptyMap(),
            thresholdPercent: Int = 75,
            isSemesterCompleted: Boolean = false,
            todayEpochDay: Long = LocalDate.now().toEpochDay()
        ): SubjectRemainingProjection {
            val stats = AcademicCalculator.computeAttendanceStats(
                logs = courseLogs,
                thresholdPercent = thresholdPercent,
                initialAttended = course.initialAttended,
                initialTotal = course.initialTotal
            )
            val endEpoch = semester?.endDateEpochDay
            if (endEpoch == null) {
                return SubjectRemainingProjection(
                    remainingClasses = 0,
                    hasSemesterEndDate = false,
                    isSemesterEndedOrCompleted = isSemesterCompleted,
                    maxPossiblePercentage = stats.percentage,
                    bunkBudget = 0,
                    mustAttendToRecover = if (stats.totalCounted > 0 && stats.percentage < thresholdPercent) stats.classesNeeded else 0,
                    isRecoveryPossible = stats.totalCounted == 0 || stats.percentage >= thresholdPercent,
                    currentPercentage = stats.percentage,
                    totalCounted = stats.totalCounted,
                    targetThreshold = thresholdPercent
                )
            }

            if (isSemesterCompleted || todayEpochDay > endEpoch) {
                return SubjectRemainingProjection(
                    remainingClasses = 0,
                    hasSemesterEndDate = true,
                    isSemesterEndedOrCompleted = true,
                    maxPossiblePercentage = stats.percentage,
                    bunkBudget = 0,
                    mustAttendToRecover = 0,
                    isRecoveryPossible = stats.totalCounted == 0 || stats.percentage >= thresholdPercent,
                    currentPercentage = stats.percentage,
                    totalCounted = stats.totalCounted,
                    targetThreshold = thresholdPercent
                )
            }

            val startEpoch = maxOf(todayEpochDay, semester.startDateEpochDay ?: todayEpochDay)
            val safeEndEpoch = minOf(endEpoch, startEpoch + 366L)
            val holidayNamesByDay: Map<Long, String> = buildMap {
                holidays.forEach { holiday ->
                    val trimmed = holiday.name.trim()
                    if (trimmed.isNotEmpty() || holiday.dateEpochDay !in this) {
                        put(holiday.dateEpochDay, trimmed)
                    }
                }
            }
            val todayLoggedTimetableCount = courseLogs.count {
                it.dateEpochDay == todayEpochDay && !it.isManualEntry
            }
            val unloggedOneOffsByDay = courseOneOffs
                .filter { it.dateEpochDay in startEpoch..safeEndEpoch && it.attendanceLogId == null }
                .groupBy { it.dateEpochDay }
            val logsByDay = courseLogs
                .filter { it.dateEpochDay in startEpoch..safeEndEpoch && !it.isManualEntry }
                .groupBy { it.dateEpochDay }

            var remaining = 0
            val occurrences = mutableListOf<RemainingClassOccurrence>()
            for (epochDay in startEpoch..safeEndEpoch) {
                val effectiveDow = weekendDaySwaps.effectiveDayOfWeek(epochDay)
                val daySchedules = courseSchedules
                    .filter { it.dayOfWeek == effectiveDow.value }
                    .sortedBy { it.startTime }
                val dayOneOffs = unloggedOneOffsByDay[epochDay].orEmpty().sortedBy { it.startTime }
                val extraCount = dayOneOffs.size

                dayOneOffs.forEach { oneOff ->
                    occurrences.add(
                        RemainingClassOccurrence(
                            epochDay = epochDay,
                            effectiveDayOfWeek = effectiveDow,
                            startTime = oneOff.startTime,
                            endTime = oneOff.endTime,
                            componentType = oneOff.componentType,
                            room = oneOff.roomNumber,
                            status = RemainingClassStatus.SCHEDULED
                        )
                    )
                }

                val isHoliday = epochDay in holidayEpochDays || epochDay in holidayNamesByDay
                val isExam = examDates.isExamEpochDay(epochDay)
                if (isHoliday || isExam) {
                    val excludedStatus = if (isHoliday) {
                        RemainingClassStatus.HOLIDAY
                    } else {
                        RemainingClassStatus.EXAM_BREAK
                    }
                    val holidayLabel = if (isHoliday) {
                        holidayNamesByDay[epochDay]?.takeIf { it.isNotBlank() }
                    } else {
                        null
                    }
                    daySchedules.forEach { slot ->
                        occurrences.add(
                            RemainingClassOccurrence(
                                epochDay = epochDay,
                                effectiveDayOfWeek = effectiveDow,
                                startTime = slot.startTime,
                                endTime = slot.endTime,
                                componentType = slot.componentType,
                                room = slot.roomNumber,
                                status = excludedStatus,
                                holidayLabel = holidayLabel
                            )
                        )
                    }
                    remaining += extraCount
                    continue
                }

                val dayLogs = logsByDay[epochDay].orEmpty()
                val scheduledWeight = daySchedules.sumOf { it.weight.coerceAtLeast(1) }
                val loggedCountForDay = if (epochDay == todayEpochDay) {
                    todayLoggedTimetableCount
                } else {
                    // Exclude future pre-cancelled or already-logged scheduled classes from remaining/skip math
                    // while keeping every CANCELLED occurrence visible in `occurrences` below.
                    dayLogs.size
                }
                val adjustedScheduled = (scheduledWeight - loggedCountForDay).coerceAtLeast(0)
                remaining += adjustedScheduled + extraCount

                var cancelledToMark = dayLogs.count { it.status == AttendanceStatus.CANCELLED }
                var consumedLogs = dayLogs.count { it.status != AttendanceStatus.CANCELLED }
                daySchedules.forEach { slot ->
                    val status = when {
                        cancelledToMark > 0 -> {
                            cancelledToMark--
                            RemainingClassStatus.CANCELLED
                        }
                        consumedLogs > 0 -> {
                            consumedLogs--
                            null
                        }
                        else -> RemainingClassStatus.SCHEDULED
                    }
                    if (status != null) {
                        occurrences.add(
                            RemainingClassOccurrence(
                                epochDay = epochDay,
                                effectiveDayOfWeek = effectiveDow,
                                startTime = slot.startTime,
                                endTime = slot.endTime,
                                componentType = slot.componentType,
                                room = slot.roomNumber,
                                status = status
                            )
                        )
                    }
                }
            }
            occurrences.sortWith(compareBy<RemainingClassOccurrence>({ it.epochDay }, { it.startTime }))

            val present = stats.present
            val total = stats.totalCounted
            val finalTotal = total + remaining
            val maxPossiblePct = if (finalTotal == 0) 0.0 else ((present + remaining) * 100.0) / finalTotal
            val safeTarget = thresholdPercent.coerceIn(0, 100).toLong()
            val bunkBudget = if (finalTotal == 0 || remaining == 0 || safeTarget <= 0L) {
                0
            } else {
                val numerator = (present + remaining).toLong() * 100L - safeTarget * finalTotal.toLong()
                Math.floorDiv(numerator, 100L)
                    .toInt()
                    .coerceIn(0, remaining)
            }
            val mustAttend = if (total > 0 && stats.percentage < thresholdPercent) stats.classesNeeded else 0
            val isRecoveryPossible = total == 0 || stats.percentage >= thresholdPercent || maxPossiblePct >= thresholdPercent

            return SubjectRemainingProjection(
                remainingClasses = remaining,
                hasSemesterEndDate = true,
                isSemesterEndedOrCompleted = false,
                maxPossiblePercentage = maxPossiblePct,
                bunkBudget = bunkBudget,
                mustAttendToRecover = mustAttend,
                isRecoveryPossible = isRecoveryPossible,
                currentPercentage = stats.percentage,
                totalCounted = total,
                targetThreshold = thresholdPercent,
                occurrences = occurrences
            )
        }
    }
}
