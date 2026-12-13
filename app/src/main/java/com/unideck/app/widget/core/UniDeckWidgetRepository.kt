package com.unideck.app.widget.core

import android.content.Context
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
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
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.domain.SubjectNameFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

data class WidgetScheduleClass(
    val scheduleId: Long,
    val oneOffId: Long?,
    val courseId: Long,
    val code: String,
    val name: String,
    val shortName: String? = null,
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
    val gradeLabel: String,
    val hasMarks: Boolean = false
)

data class WidgetExamItem(
    val examId: Long,
    val title: String,
    val examTypeLabel: String,
    val dateEpochDay: Long,
    val daysRemaining: Int,
    val formattedDate: String
)

data class WidgetExamRadarState(
    val headline: String,
    val subtext: String,
    val progress: Float,
    val hasDates: Boolean
)

data class WidgetSubjectExamRadarState(
    val courseId: Long?,
    val headline: String,
    val countdownText: String,
    val subLabel: String,
    val progress: Float,
    val hasSubjectExam: Boolean,
    val hasSemesterExamDates: Boolean
)

data class WidgetNextClassInfo(
    val courseId: Long,
    val code: String,
    val name: String,
    val shortName: String? = null,
    val dateEpochDay: Long,
    val startMinutes: Int,
    val startLabel: String,
    val dayShortLabel: String,
    val daysAhead: Int
)

fun formatDoneNextClassText(next: WidgetNextClassInfo?): String {
    if (next == null) return "Done for today"
    val shortCode = next.shortName?.trim()?.takeIf { it.isNotEmpty() }
        ?: next.code.ifBlank { SubjectNameFormatter.toShortName(next.name) }
    val whenText = when {
        next.daysAhead <= 0 -> "${next.startLabel} $shortCode"
        next.daysAhead == 1 -> "Tomorrow ${next.startLabel} $shortCode"
        else -> "${next.dayShortLabel} ${next.startLabel} $shortCode (in ${next.daysAhead}d)"
    }
    return "Done - next: $whenText"
}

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
    val nextScheduledClass: WidgetNextClassInfo? = null,
    val overallPresent: Int,
    val overallTotal: Int,
    val overallPercentage: Double?,
    val overallPercentageRounded: Int,
    val lowestCourse: WidgetCourseAttendance?,
    val courseAttendances: List<WidgetCourseAttendance>,
    val estimatedSgpa: Double?,
    val cumulativeCgpa: Double? = null,
    val hasEnteredScores: Boolean = false,
    val courseScores: List<WidgetCourseScore> = emptyList(),
    val avgScorePercent: Double?,
    val bestScoreCourse: WidgetCourseScore?,
    val lowestScoreCourse: WidgetCourseScore?,
    val upcomingExams: List<WidgetExamItem>,
    val examRadar: WidgetExamRadarState? = null,
    val subjectExamRadar: WidgetSubjectExamRadarState? = null,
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
                examRadar = WidgetExamRadarState(
                    headline = "EXAMS",
                    subtext = "Set dates",
                    progress = 0f,
                    hasDates = false
                ),
                subjectExamRadar = WidgetSubjectExamRadarState(
                    courseId = null,
                    headline = "No exams",
                    countdownText = "Tap to set dates",
                    subLabel = "",
                    progress = 0f,
                    hasSubjectExam = false,
                    hasSemesterExamDates = false
                ),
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

        val allOneOffsForSem = dao.getAllOneOffClassesSync().filter { it.semesterId == sem.id }
        val nextScheduledClass = if (!isCompleted) {
            findNextScheduledClass(
                todayEpoch = todayEpoch,
                semester = sem,
                coursesById = coursesById,
                schedules = schedules,
                oneOffs = allOneOffsForSem,
                holidayEpochDays = allHolidaysEpochDays,
                exams = exams,
                prefs = prefs
            )
        } else {
            null
        }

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
                    percentageRounded = PercentageFormatter.roundToInt(stats.present, stats.totalCounted),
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
        val courseScores = scoreSummaries.map { summary ->
            val hasMarks = !summary.course.customGradeOverride.isNullOrBlank() ||
                summary.totalPercentage > 0f
            WidgetCourseScore(
                courseId = summary.course.id,
                code = summary.course.code.ifBlank { summary.course.name },
                name = summary.course.name,
                totalScore = summary.totalPercentage,
                gradeLabel = if (hasMarks) summary.resolvedGrade.label else "—",
                hasMarks = hasMarks
            )
        }
        val hasEnteredScores = courseScores.any { it.hasMarks }
        val estimatedSgpa = if (courses.isNotEmpty() && hasEnteredScores) {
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
        val allSemesters = dao.getAllSemestersSync()
        val allCourses = dao.getAllCoursesSync()
        val trajectory = AcademicCalculator.computeSemesterTrajectory(
            semesters = allSemesters,
            allCourses = allCourses,
            cutoffs = prefs.gradeCutoffs,
            activeSemesterId = sem.id,
            courseConfigs = prefs.courseGradingConfigs,
            theoryComponents = prefs.theoryComponents,
            labComponents = prefs.labComponents
        )
        val cumulativeCgpa = trajectory.lastOrNull()?.cumulativeCgpa?.takeIf { it > 0.0 }
        val avgScorePercent = if (scoreSummaries.isNotEmpty() && hasEnteredScores) {
            scoreSummaries.map { it.totalPercentage.toDouble() }.average()
        } else {
            null
        }
        val bestScoreCourse = courseScores
            .filter { it.hasMarks }
            .maxByOrNull { it.totalScore }
        val lowestScoreCourse = courseScores
            .filter { it.hasMarks }
            .minByOrNull { it.totalScore }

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

        val examRadar = computeExamRadarState(
            semesterStartEpochDay = sem.startDateEpochDay,
            exams = exams,
            todayEpochDay = todayEpoch
        )
        val subjectExamRadar = computeSubjectExamRadarState(
            semesterStartEpochDay = sem.startDateEpochDay,
            courses = courses,
            exams = exams,
            todayEpochDay = todayEpoch
        )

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
            nextScheduledClass = nextScheduledClass,
            overallPresent = overallStats.present,
            overallTotal = overallStats.totalCounted,
            overallPercentage = overallPct,
            overallPercentageRounded = if (overallStats.totalCounted > 0) {
                PercentageFormatter.roundToInt(overallStats.present, overallStats.totalCounted)
            } else {
                0
            },
            lowestCourse = lowestCourse,
            courseAttendances = courseAttendances,
            estimatedSgpa = estimatedSgpa,
            cumulativeCgpa = cumulativeCgpa,
            hasEnteredScores = hasEnteredScores,
            courseScores = courseScores,
            avgScorePercent = avgScorePercent,
            bestScoreCourse = bestScoreCourse,
            lowestScoreCourse = lowestScoreCourse,
            upcomingExams = upcomingExams,
            examRadar = examRadar,
            subjectExamRadar = subjectExamRadar,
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

    private fun findNextScheduledClass(
        todayEpoch: Long,
        semester: com.unideck.app.data.local.SemesterEntity,
        coursesById: Map<Long, com.unideck.app.data.local.CourseEntity>,
        schedules: List<com.unideck.app.data.local.ClassScheduleEntity>,
        oneOffs: List<com.unideck.app.data.local.OneOffClassEntity>,
        holidayEpochDays: Set<Long>,
        exams: List<com.unideck.app.data.local.ExamDateEntity>,
        prefs: UserPreferences
    ): WidgetNextClassInfo? {
        for (daysAhead in 1..14) {
            val epochDay = todayEpoch + daysAhead
            if (!semester.isDateWithinSemester(epochDay)) continue
            if (epochDay in holidayEpochDays) continue
            if (exams.isExamEpochDay(epochDay)) continue

            val effectiveDow = prefs.effectiveDayOfWeek(epochDay).value
            val earliestRecurring = schedules
                .filter { it.dayOfWeek == effectiveDow }
                .flatMap { it.splitByWeight() }
                .mapNotNull { part ->
                    val course = coursesById[part.schedule.courseId] ?: return@mapNotNull null
                    Triple(part.startTime, course, part.schedule.componentType)
                }
                .minByOrNull { it.first }

            val earliestOneOff = oneOffs
                .filter { it.dateEpochDay == epochDay }
                .mapNotNull { extra ->
                    val course = coursesById[extra.courseId] ?: return@mapNotNull null
                    Triple(extra.startTime, course, extra.componentType)
                }
                .minByOrNull { it.first }

            val candidate = listOfNotNull(earliestRecurring, earliestOneOff)
                .minByOrNull { it.first }
                ?: continue

            val (startMinutes, course, _) = candidate
            val date = LocalDate.ofEpochDay(epochDay)
            return WidgetNextClassInfo(
                courseId = course.id,
                code = course.code.ifBlank { SubjectNameFormatter.toShortName(course.name) },
                name = course.name,
                shortName = course.shortName,
                dateEpochDay = epochDay,
                startMinutes = startMinutes,
                startLabel = AcademicCalculator.formatMinutes(startMinutes, prefs.use24HourFormat),
                dayShortLabel = date.dayOfWeek.getDisplayName(DateTextStyle.SHORT, Locale.getDefault()),
                daysAhead = daysAhead
            )
        }
        return null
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
            shortName = course.shortName,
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

    private fun computeExamRadarState(
        semesterStartEpochDay: Long?,
        exams: List<ExamDateEntity>,
        todayEpochDay: Long
    ): WidgetExamRadarState {
        val midSems = exams.filter { it.examType == ExamType.MID_SEM }
        val endSems = exams.filter { it.examType == ExamType.END_SEM }

        val nextMidSem = midSems
            .filter { todayEpochDay <= maxOf(it.startDateEpochDay, it.endDateEpochDay) }
            .minByOrNull { minOf(it.startDateEpochDay, it.endDateEpochDay) }

        val nextEndSem = endSems
            .filter { todayEpochDay <= maxOf(it.startDateEpochDay, it.endDateEpochDay) }
            .minByOrNull { minOf(it.startDateEpochDay, it.endDateEpochDay) }

        val target = nextMidSem ?: nextEndSem
            ?: return WidgetExamRadarState(
                headline = "EXAMS",
                subtext = "Set dates",
                progress = 0f,
                hasDates = false
            )

        val examStart = minOf(target.startDateEpochDay, target.endDateEpochDay)
        val examEnd = maxOf(target.startDateEpochDay, target.endDateEpochDay)
        val headline = if (target.examType == ExamType.MID_SEM) "MIDSEM" else "ENDSEM"
        val daysLeft = examStart - todayEpochDay

        val subtext = when {
            todayEpochDay in examStart..examEnd -> {
                val remaining = examEnd - todayEpochDay
                if (remaining > 0L) "Ends in ${remaining}d" else "In progress"
            }
            daysLeft > 1L -> "$daysLeft days left"
            daysLeft == 1L -> "1 day left"
            else -> "Starts today"
        }

        val latestPastMidSemEnd = midSems
            .map { maxOf(it.startDateEpochDay, it.endDateEpochDay) }
            .filter { it < todayEpochDay && it < examStart }
            .maxOrNull()

        val rawPhaseStart = when (target.examType) {
            ExamType.MID_SEM -> semesterStartEpochDay ?: (examStart - 45L)
            else -> latestPastMidSemEnd ?: semesterStartEpochDay ?: (examStart - 60L)
        }
        val phaseStart = if (rawPhaseStart < examStart) rawPhaseStart else examStart - 30L

        val progress = when {
            todayEpochDay >= examStart -> 1f
            todayEpochDay <= phaseStart -> 0.04f
            else -> ((todayEpochDay - phaseStart).toFloat() / (examStart - phaseStart).toFloat())
                .coerceIn(0.04f, 1f)
        }

        return WidgetExamRadarState(
            headline = headline,
            subtext = subtext,
            progress = progress,
            hasDates = true
        )
    }

    private fun computeSubjectExamRadarState(
        semesterStartEpochDay: Long?,
        courses: List<CourseEntity>,
        exams: List<ExamDateEntity>,
        todayEpochDay: Long
    ): WidgetSubjectExamRadarState {
        data class Candidate(
            val course: CourseEntity,
            val examTypeLabel: String,
            val isMidSem: Boolean,
            val epochDay: Long
        )

        val candidates = buildList {
            for (course in courses) {
                course.midSemExamEpochDay
                    ?.takeIf { it >= todayEpochDay }
                    ?.let { add(Candidate(course, "Mid-Sem", true, it)) }
                course.endSemExamEpochDay
                    ?.takeIf { it >= todayEpochDay }
                    ?.let { add(Candidate(course, "End-Sem", false, it)) }
            }
        }

        val nearest = candidates.minWithOrNull(
            compareBy<Candidate>(
                { it.epochDay },
                { it.course.code.ifBlank { it.course.name }.lowercase(Locale.getDefault()) },
                { if (it.isMidSem) 0 else 1 }
            )
        )

        val hasSemExams = exams.any {
            it.examType == ExamType.MID_SEM || it.examType == ExamType.END_SEM
        }

        if (nearest == null) {
            return if (hasSemExams) {
                WidgetSubjectExamRadarState(
                    courseId = null,
                    headline = "Exams",
                    countdownText = "Add subject dates",
                    subLabel = "",
                    progress = 0f,
                    hasSubjectExam = false,
                    hasSemesterExamDates = true
                )
            } else {
                WidgetSubjectExamRadarState(
                    courseId = null,
                    headline = "No exams",
                    countdownText = "Tap to set dates",
                    subLabel = "",
                    progress = 0f,
                    hasSubjectExam = false,
                    hasSemesterExamDates = false
                )
            }
        }

        val daysLeft = nearest.epochDay - todayEpochDay
        val countdownText = when {
            daysLeft > 1L -> "$daysLeft days left"
            daysLeft == 1L -> "1 day left"
            else -> "Exam today"
        }

        val latestPastMidSemEnd = exams
            .filter { it.examType == ExamType.MID_SEM }
            .map { maxOf(it.startDateEpochDay, it.endDateEpochDay) }
            .filter { it < todayEpochDay && it < nearest.epochDay }
            .maxOrNull()
            ?: nearest.course.midSemExamEpochDay?.takeIf { it < todayEpochDay && it < nearest.epochDay }

        val rawPhaseStart = if (nearest.isMidSem) {
            semesterStartEpochDay ?: (nearest.epochDay - 30L)
        } else {
            latestPastMidSemEnd ?: semesterStartEpochDay ?: (nearest.epochDay - 30L)
        }
        val phaseStart = if (rawPhaseStart < nearest.epochDay) rawPhaseStart else nearest.epochDay - 30L

        val progress = when {
            todayEpochDay >= nearest.epochDay -> 1f
            todayEpochDay <= phaseStart -> 0.04f
            else -> ((todayEpochDay - phaseStart).toFloat() / (nearest.epochDay - phaseStart).toFloat())
                .coerceIn(0.04f, 1f)
        }

        val code = nearest.course.code.trim()
        val name = nearest.course.name.trim()
        val headline = code.ifBlank { name.take(8) }.ifBlank { "EXAM" }.uppercase(Locale.getDefault())
        val subjectLabel = name.ifBlank { headline }

        return WidgetSubjectExamRadarState(
            courseId = nearest.course.id,
            headline = headline,
            countdownText = countdownText,
            subLabel = "$subjectLabel • ${nearest.examTypeLabel}",
            progress = progress,
            hasSubjectExam = true,
            hasSemesterExamDates = hasSemExams
        )
    }

    private fun normalizeCompanionLabel(raw: String?): String = when (raw?.trim()?.lowercase(Locale.ROOT)) {
        "bee" -> "Bee"
        "penguin" -> "Penguin"
        "cat" -> "Cat"
        else -> "Rabbit"
    }
}
