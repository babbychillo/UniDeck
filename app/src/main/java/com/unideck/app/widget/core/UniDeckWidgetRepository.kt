package com.unideck.app.widget.core

import android.content.Context
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamType
import com.unideck.app.data.local.UniDeckDatabase
import com.unideck.app.data.local.isDateWithinSemester
import com.unideck.app.data.local.isExamEpochDay
import com.unideck.app.data.local.matchLogsToDayScheduleParts
import com.unideck.app.data.local.resolveLiveSemester
import com.unideck.app.data.local.splitByWeight
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.data.prefs.UserPreferencesRepository
import com.unideck.app.data.repository.UniDeckRepository
import com.unideck.app.domain.AcademicCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale
import kotlin.math.roundToInt

data class WidgetScheduleClass(
    val scheduleId: Long,
    val oneOffId: Long?,
    val courseId: Long,
    val code: String,
    val name: String,
    val faculty: String,
    val room: String,
    val typeLabel: String,
    val componentType: String,
    val dateEpochDay: Long,
    val startMinutes: Int,
    val endMinutes: Int,
    val timeRange: String,
    val startLabel: String,
    val attendanceStatus: String?,
    val isLive: Boolean,
    val isUpcoming: Boolean,
    val isCompleted: Boolean,
    val progressFraction: Float,
    val minutesRemaining: Int,
    val minutesUntilStart: Int
)

data class WidgetCourseAttendance(
    val courseId: Long,
    val code: String,
    val name: String,
    val present: Int,
    val total: Int,
    val percentage: Double,
    val percentageRounded: Int,
    val canSkipCount: Int,
    val mustAttendCount: Int,
    val isAboveTarget: Boolean
)

data class WidgetCourseScore(
    val courseId: Long,
    val code: String,
    val name: String,
    val totalScore: Float,
    val gradeLabel: String
)

data class WidgetExamItem(
    val examId: Long,
    val title: String,
    val examTypeLabel: String,
    val dateEpochDay: Long,
    val daysRemaining: Int,
    val formattedDate: String
)

data class WidgetCalendarDay(
    val epochDay: Long,
    val dayOfMonth: Int,
    val dayOfWeekShort: String,
    val isToday: Boolean,
    val hasExam: Boolean,
    val isHoliday: Boolean,
    val hasLoggedClass: Boolean,
    val isOutsideSemester: Boolean
)

data class UniDeckWidgetSnapshot(
    val semesterId: Long?,
    val semesterName: String,
    val todayEpochDay: Long,
    val dayLabel: String,
    val isOutsideSemester: Boolean,
    val isHoliday: Boolean,
    val holidayName: String?,
    val isExamDay: Boolean,
    val use24HourFormat: Boolean,
    val attendanceTargetPercent: Int,
    val companionSpecies: String,
    val todayClasses: List<WidgetScheduleClass>,
    val liveOrNextClass: WidgetScheduleClass?,
    val overallPresent: Int,
    val overallTotal: Int,
    val overallPercentage: Double?,
    val overallPercentageRounded: Int,
    val lowestCourse: WidgetCourseAttendance?,
    val courseAttendances: List<WidgetCourseAttendance>,
    val estimatedSgpa: Double?,
    val avgScorePercent: Double?,
    val bestScoreCourse: WidgetCourseScore?,
    val lowestScoreCourse: WidgetCourseScore?,
    val upcomingExams: List<WidgetExamItem>,
    val twoWeekDays: List<WidgetCalendarDay> = emptyList(),
    val preferences: UserPreferences
)

object UniDeckWidgetRepository {

    suspend fun loadSnapshot(context: Context): UniDeckWidgetSnapshot = withContext(Dispatchers.IO) {
        val dao = UniDeckDatabase.getInstance(context).uniDeckDao()
        val prefs = UserPreferencesRepository(context).getPreferencesSync()
        val sem = dao.getAllSemestersSync().resolveLiveSemester()
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val nowMinutes = LocalTime.now().let { it.hour * 60 + it.minute }
        val shortDay = today.dayOfWeek.getDisplayName(DateTextStyle.SHORT, Locale.getDefault())
        val shortMonth = today.month.getDisplayName(DateTextStyle.SHORT, Locale.getDefault())
        val dayLabel = "$shortDay, ${today.dayOfMonth} $shortMonth"
        val companion = normalizeCompanionLabel(prefs.selectedCompanion)

        if (sem == null) {
            return@withContext UniDeckWidgetSnapshot(
                semesterId = null,
                semesterName = "UniDeck",
                todayEpochDay = todayEpoch,
                dayLabel = dayLabel,
                isOutsideSemester = false,
                isHoliday = false,
                holidayName = null,
                isExamDay = false,
                use24HourFormat = prefs.use24HourFormat,
                attendanceTargetPercent = prefs.minAttendanceThreshold,
                companionSpecies = companion,
                todayClasses = emptyList(),
                liveOrNextClass = null,
                overallPresent = 0,
                overallTotal = 0,
                overallPercentage = null,
                overallPercentageRounded = 0,
                lowestCourse = null,
                courseAttendances = emptyList(),
                estimatedSgpa = null,
                avgScorePercent = null,
                bestScoreCourse = null,
                lowestScoreCourse = null,
                upcomingExams = emptyList(),
                preferences = prefs
            )
        }

        val isCompleted = sem.id in prefs.completedSemesterIds
        val withinSemester = !isCompleted && sem.isDateWithinSemester(todayEpoch)
        val courses = dao.getCoursesBySemesterSync(sem.id)
        val coursesById = courses.associateBy { it.id }
        val schedules = dao.getSchedulesBySemesterSync(sem.id)
        val allLogs = dao.getAllAttendanceLogsSync()
        val oneOffs = dao.getAllOneOffClassesSync().filter { it.semesterId == sem.id && it.dateEpochDay == todayEpoch }
        val holiday = dao.findHolidayByDate(todayEpoch)
        val allHolidaysEpochDays = dao.getAllHolidaysSync().mapTo(HashSet()) { it.dateEpochDay }
        val exams = dao.getExamDatesBySemesterSync(sem.id)
        val isExamDay = exams.isExamEpochDay(todayEpoch)

        val todayLogs = allLogs.filter { it.dateEpochDay == todayEpoch }
        val effectiveDow = prefs.effectiveDayOfWeek(todayEpoch).value

        val recurringToday = if (withinSemester && !isExamDay && holiday == null) {
            val todayParts = schedules
                .filter { it.dayOfWeek == effectiveDow }
                .flatMap { it.splitByWeight() }
            val matchedPartLogs = matchLogsToDayScheduleParts(todayParts, todayLogs)
            todayParts.mapNotNull { part ->
                val course = coursesById[part.schedule.courseId] ?: return@mapNotNull null
                buildWidgetClass(
                    scheduleId = part.schedule.id,
                    oneOffId = null,
                    course = course,
                    componentType = part.schedule.componentType,
                    roomRaw = part.schedule.roomNumber,
                    startMinutes = part.startTime,
                    endMinutes = part.endTime,
                    dateEpochDay = todayEpoch,
                    nowMinutes = nowMinutes,
                    use24Hour = prefs.use24HourFormat,
                    log = matchedPartLogs[part.schedule.id to part.partIndex]
                )
            }
        } else {
            emptyList()
        }

        val oneOffToday = if (!isCompleted && holiday == null) {
            oneOffs.mapNotNull { extra ->
                val course = coursesById[extra.courseId] ?: return@mapNotNull null
                val matchedLog = extra.attendanceLogId?.let { logId ->
                    allLogs.firstOrNull { it.id == logId }
                } ?: todayLogs.firstOrNull {
                    it.isManualEntry &&
                        it.courseId == course.id &&
                        it.componentType == extra.componentType &&
                        (it.customStartTime == null ||
                            (it.customStartTime == extra.startTime && it.customEndTime == extra.endTime))
                }
                buildWidgetClass(
                    scheduleId = 0L,
                    oneOffId = extra.id,
                    course = course,
                    componentType = extra.componentType,
                    roomRaw = extra.roomNumber,
                    startMinutes = extra.startTime,
                    endMinutes = extra.endTime,
                    dateEpochDay = todayEpoch,
                    nowMinutes = nowMinutes,
                    use24Hour = prefs.use24HourFormat,
                    log = matchedLog
                )
            }
        } else {
            emptyList()
        }

        val todayClasses = (recurringToday + oneOffToday)
            .sortedWith(compareBy<WidgetScheduleClass> { it.startMinutes }.thenBy { it.endMinutes })

        val liveOrNext = todayClasses.firstOrNull { it.isLive }
            ?: todayClasses.firstOrNull { it.isUpcoming }

        val overallStats = AcademicCalculator.computeSemesterAttendanceStats(
            courses = courses,
            allLogs = allLogs,
            thresholdPercent = prefs.minAttendanceThreshold
        )
        val overallPct: Double? = if (overallStats.totalCounted > 0) overallStats.percentage else null

        val logsByCourse = allLogs.groupBy { it.courseId }
        val courseAttendances = courses
            .map { course ->
                val stats = AcademicCalculator.computeAttendanceStats(
                    logs = logsByCourse[course.id].orEmpty(),
                    thresholdPercent = prefs.minAttendanceThreshold,
                    initialAttended = course.initialAttended,
                    initialTotal = course.initialTotal
                )
                WidgetCourseAttendance(
                    courseId = course.id,
                    code = course.code.ifBlank { course.name },
                    name = course.name,
                    present = stats.present,
                    total = stats.totalCounted,
                    percentage = stats.percentage,
                    percentageRounded = stats.percentage.roundToInt(),
                    canSkipCount = stats.safeBunks,
                    mustAttendCount = stats.classesNeeded,
                    isAboveTarget = stats.totalCounted == 0 || stats.percentage >= prefs.minAttendanceThreshold
                )
            }
            .sortedWith(compareBy<WidgetCourseAttendance> { it.percentage }.thenBy { it.code })

        val lowestCourse = courseAttendances.firstOrNull { it.total > 0 } ?: courseAttendances.firstOrNull()

        val scoreSummaries = courses.map { course ->
            AcademicCalculator.summarizeCourseScore(
                course = course,
                cutoffs = prefs.gradeCutoffs,
                gradingConfig = prefs.courseGradingConfigs[course.id],
                theoryComponents = prefs.theoryComponents,
                labComponents = prefs.labComponents
            )
        }
        val estimatedSgpa = if (courses.isNotEmpty()) {
            AcademicCalculator.computeSgpa(
                courses = courses,
                cutoffs = prefs.gradeCutoffs,
                courseConfigs = prefs.courseGradingConfigs,
                theoryComponents = prefs.theoryComponents,
                labComponents = prefs.labComponents
            )
        } else {
            null
        }
        val avgScorePercent = if (scoreSummaries.isNotEmpty()) {
            scoreSummaries.map { it.totalPercentage.toDouble() }.average()
        } else {
            null
        }
        val bestScoreCourse = scoreSummaries
            .maxByOrNull { it.totalPercentage }
            ?.let {
                WidgetCourseScore(
                    courseId = it.course.id,
                    code = it.course.code.ifBlank { it.course.name },
                    name = it.course.name,
                    totalScore = it.totalPercentage,
                    gradeLabel = it.resolvedGrade.label
                )
            }
        val lowestScoreCourse = scoreSummaries
            .minByOrNull { it.totalPercentage }
            ?.let {
                WidgetCourseScore(
                    courseId = it.course.id,
                    code = it.course.code.ifBlank { it.course.name },
                    name = it.course.name,
                    totalScore = it.totalPercentage,
                    gradeLabel = it.resolvedGrade.label
                )
            }

        val examDateFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
        val upcomingExams = exams
            .mapNotNull { exam ->
                val startEpoch = minOf(exam.startDateEpochDay, exam.endDateEpochDay)
                val endEpoch = maxOf(exam.startDateEpochDay, exam.endDateEpochDay)
                val targetEpoch = when {
                    todayEpoch in startEpoch..endEpoch -> todayEpoch
                    startEpoch >= todayEpoch -> startEpoch
                    else -> return@mapNotNull null
                }
                val daysRemaining = (targetEpoch - todayEpoch).toInt().coerceAtLeast(0)
                val examDate = LocalDate.ofEpochDay(targetEpoch)
                WidgetExamItem(
                    examId = exam.id,
                    title = exam.label.ifBlank {
                        if (exam.examType == ExamType.OTHER) "Upcoming Event" else exam.examType.displayLabel
                    },
                    examTypeLabel = exam.examType.shortLabel,
                    dateEpochDay = targetEpoch,
                    daysRemaining = daysRemaining,
                    formattedDate = examDate.format(examDateFmt)
                )
            }
            .sortedBy { it.dateEpochDay }

        val weekStart = today.minusDays((today.dayOfWeek.value - 1).toLong())
        val semesterCourseIds = coursesById.keys
        val loggedEpochDays = allLogs
            .asSequence()
            .filter { it.courseId in semesterCourseIds }
            .mapTo(HashSet()) { it.dateEpochDay }
        val twoWeekDays = (0 until 14).map { offset ->
            val d = weekStart.plusDays(offset.toLong())
            val ep = d.toEpochDay()
            WidgetCalendarDay(
                epochDay = ep,
                dayOfMonth = d.dayOfMonth,
                dayOfWeekShort = d.dayOfWeek.getDisplayName(DateTextStyle.NARROW, Locale.getDefault()),
                isToday = ep == todayEpoch,
                hasExam = exams.isExamEpochDay(ep),
                isHoliday = ep in allHolidaysEpochDays,
                hasLoggedClass = ep in loggedEpochDays,
                isOutsideSemester = !sem.isDateWithinSemester(ep)
            )
        }

        UniDeckWidgetSnapshot(
            semesterId = sem.id,
            semesterName = sem.name,
            todayEpochDay = todayEpoch,
            dayLabel = dayLabel,
            isOutsideSemester = !withinSemester,
            isHoliday = holiday != null,
            holidayName = holiday?.name?.ifBlank { null },
            isExamDay = isExamDay,
            use24HourFormat = prefs.use24HourFormat,
            attendanceTargetPercent = prefs.minAttendanceThreshold,
            companionSpecies = companion,
            todayClasses = todayClasses,
            liveOrNextClass = liveOrNext,
            overallPresent = overallStats.present,
            overallTotal = overallStats.totalCounted,
            overallPercentage = overallPct,
            overallPercentageRounded = overallPct?.roundToInt() ?: 0,
            lowestCourse = lowestCourse,
            courseAttendances = courseAttendances,
            estimatedSgpa = estimatedSgpa,
            avgScorePercent = avgScorePercent,
            bestScoreCourse = bestScoreCourse,
            lowestScoreCourse = lowestScoreCourse,
            upcomingExams = upcomingExams,
            twoWeekDays = twoWeekDays,
            preferences = prefs
        )
    }

    suspend fun markClassAttendance(
        context: Context,
        courseId: Long,
        dateEpochDay: Long,
        componentType: String,
        targetStatus: String,
        partStartTime: Int? = null,
        partEndTime: Int? = null,
        allowLegacyFallback: Boolean = true
    ) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val dao = UniDeckDatabase.getInstance(appContext).uniDeckDao()
        val repo = UniDeckRepository(
            context = appContext,
            dao = dao,
            preferences = UserPreferencesRepository(appContext)
        )
        repo.markScheduledAttendance(
            courseId = courseId,
            dateEpochDay = dateEpochDay,
            componentType = componentType,
            status = targetStatus,
            partStartTime = partStartTime,
            partEndTime = partEndTime,
            allowLegacyFallback = allowLegacyFallback
        )
    }

    suspend fun markAllUnmarkedPresentToday(context: Context): Int = withContext(Dispatchers.IO) {
        val dao = UniDeckDatabase.getInstance(context).uniDeckDao()
        val prefs = UserPreferencesRepository(context).getPreferencesSync()
        val sem = dao.getAllSemestersSync().resolveLiveSemester() ?: return@withContext 0
        if (sem.id in prefs.completedSemesterIds) return@withContext 0

        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val effectiveDow = prefs.effectiveDayOfWeek(todayEpoch).value
        val withinSemester = sem.isDateWithinSemester(todayEpoch)
        val isExamDay = dao.getExamDatesBySemesterSync(sem.id).isExamEpochDay(todayEpoch)
        val holiday = dao.findHolidayByDate(todayEpoch)
        val courses = dao.getCoursesBySemesterSync(sem.id).associateBy { it.id }

        var marked = 0
        if (withinSemester && !isExamDay && holiday == null) {
            val todayParts = dao.getSchedulesBySemesterSync(sem.id)
                .filter { it.dayOfWeek == effectiveDow && it.courseId in courses }
                .flatMap { it.splitByWeight() }
            val dayLogs = dao.getAllAttendanceLogsSync().filter { it.dateEpochDay == todayEpoch }
            val matchedPartLogs = matchLogsToDayScheduleParts(todayParts, dayLogs)
            for (part in todayParts) {
                if (matchedPartLogs[part.schedule.id to part.partIndex] == null) {
                    val savedNote = dao.findClassNote(
                        part.schedule.courseId,
                        todayEpoch,
                        part.schedule.componentType
                    )?.note.orEmpty()
                    dao.insertAttendanceLog(
                        AttendanceLogEntity(
                            courseId = part.schedule.courseId,
                            dateEpochDay = todayEpoch,
                            status = AttendanceStatus.PRESENT,
                            componentType = part.schedule.componentType,
                            isManualEntry = false,
                            note = savedNote,
                            customStartTime = part.startTime,
                            customEndTime = part.endTime
                        )
                    )
                    marked++
                }
            }
        }
        if (holiday == null) {
            val todayOneOffs = dao.getAllOneOffClassesSync()
                .filter { it.semesterId == sem.id && it.dateEpochDay == todayEpoch && it.courseId in courses }
            for (extra in todayOneOffs) {
                val existingLog = extra.attendanceLogId?.let { dao.getAttendanceLogById(it) }
                if (existingLog == null) {
                    val newLogId = dao.insertAttendanceLog(
                        AttendanceLogEntity(
                            courseId = extra.courseId,
                            dateEpochDay = todayEpoch,
                            status = AttendanceStatus.PRESENT,
                            componentType = extra.componentType,
                            isManualEntry = true,
                            note = extra.note,
                            isExtraClass = true,
                            customStartTime = extra.startTime,
                            customEndTime = extra.endTime
                        )
                    )
                    dao.updateOneOffClass(extra.copy(attendanceLogId = newLogId))
                    marked++
                }
            }
        }
        marked
    }

    private fun buildWidgetClass(
        scheduleId: Long,
        oneOffId: Long?,
        course: CourseEntity,
        componentType: String,
        roomRaw: String,
        startMinutes: Int,
        endMinutes: Int,
        dateEpochDay: Long,
        nowMinutes: Int,
        use24Hour: Boolean,
        log: AttendanceLogEntity?
    ): WidgetScheduleClass {
        val typeLabel = when {
            componentType == ComponentType.LAB || course.isLab -> "Lab"
            componentType == ComponentType.TUTORIAL -> "Tut"
            else -> "Theory"
        }
        val cleanRoom = roomRaw.trim().takeIf {
            it.isNotBlank() && !it.equals("Room TBA", ignoreCase = true)
        }.orEmpty()
        val startStr = AcademicCalculator.formatMinutes(startMinutes, use24Hour)
        val endStr = AcademicCalculator.formatMinutes(endMinutes, use24Hour)
        val isLive = nowMinutes in startMinutes until endMinutes
        val isUpcoming = nowMinutes < startMinutes
        val isCompleted = nowMinutes >= endMinutes
        val duration = (endMinutes - startMinutes).coerceAtLeast(1)
        val progress = when {
            isCompleted -> 1f
            isLive -> ((nowMinutes - startMinutes).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
        return WidgetScheduleClass(
            scheduleId = scheduleId,
            oneOffId = oneOffId,
            courseId = course.id,
            code = course.code.ifBlank { course.name },
            name = course.name,
            faculty = course.professorName.trim(),
            room = cleanRoom,
            typeLabel = typeLabel,
            componentType = componentType,
            dateEpochDay = dateEpochDay,
            startMinutes = startMinutes,
            endMinutes = endMinutes,
            timeRange = "$startStr–$endStr",
            startLabel = startStr,
            attendanceStatus = log?.status?.let(AttendanceStatus::normalize),
            isLive = isLive,
            isUpcoming = isUpcoming,
            isCompleted = isCompleted,
            progressFraction = progress,
            minutesRemaining = if (isLive) (endMinutes - nowMinutes).coerceAtLeast(0) else 0,
            minutesUntilStart = if (isUpcoming) (startMinutes - nowMinutes).coerceAtLeast(0) else 0
        )
    }

    private fun normalizeCompanionLabel(raw: String?): String = when (raw?.trim()?.lowercase(Locale.ROOT)) {
        "bee" -> "Bee"
        "penguin" -> "Penguin"
        "cat" -> "Cat"
        else -> "Rabbit"
    }
}
