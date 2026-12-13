package com.unideck.app.domain

import androidx.compose.runtime.Immutable
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.AttendanceStatusRules
import com.unideck.app.data.local.displayShortName
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.ExamType
import com.unideck.app.data.local.OneOffClassEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.isExamEpochDay
import com.unideck.app.data.local.resolvedComponents
import com.unideck.app.data.local.scoreForComponent
import com.unideck.app.data.prefs.AssessmentCategory
import com.unideck.app.data.prefs.AssessmentComponent
import com.unideck.app.data.prefs.CourseGradingConfig
import com.unideck.app.data.prefs.GradeCutoffs
import com.unideck.app.data.prefs.MarkingSchemeDefaults
import com.unideck.app.data.prefs.effectiveDayOfWeek
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor

enum class AttendanceHealth {
    SAFE, MARGIN, DANGER, NONE
}

enum class GradeLetter(val label: String, val points: Int) {
    A_PLUS("A+", 10),
    A("A", 9),
    B("B", 8),
    C("C", 7),
    D("D", 6),
    E("E", 5),
    F("F", 0);

    companion object {
        val selectablePills = listOf(A_PLUS, A, B, C, D, E)

        fun fromLabel(label: String?): GradeLetter? {
            val trimmed = label?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            return when (trimmed.uppercase()) {
                "O" -> A_PLUS
                "B+", "B_PLUS" -> C
                else -> entries.firstOrNull {
                    it.label.equals(trimmed, ignoreCase = true) ||
                        it.name.equals(trimmed, ignoreCase = true)
                }
            }
        }
    }
}

@Immutable
data class AttendanceStats(
    val present: Int,
    val absent: Int,
    val cancelled: Int,
    val totalCounted: Int,
    val percentage: Double,
    val health: AttendanceHealth,
    val safeBunks: Int,
    val classesNeeded: Int,
    val statusHint: String
)

@Immutable
data class ComponentBreakdown(
    val componentType: String,
    val timetablePresent: Int,
    val timetableTotal: Int,
    val manualPresent: Int,
    val manualTotal: Int,
    val slotWeight: Int
) {
    val totalPresent: Int get() = timetablePresent + manualPresent
    val totalCounted: Int get() = timetableTotal + manualTotal
    val percentage: Double get() = if (totalCounted == 0) 0.0 else (totalPresent * 100.0) / totalCounted
}

@Immutable
data class TrendPoint(
    val epochDay: Long,
    val date: LocalDate,
    val cumulativePercentage: Double,
    val presentCount: Int,
    val totalCount: Int
)

@Immutable
data class WeekdayAttendanceStat(
    val dayOfWeek: DayOfWeek,
    val shortLabel: String,
    val present: Int,
    val total: Int,
    val percentage: Double
)

@Immutable
data class CourseScoreSummary(
    val course: CourseEntity,
    val internalEarned: Float,
    val internalMax: Float,
    val endSemEarned: Float,
    val endSemMax: Float,
    val totalPercentage: Float,
    val resolvedGrade: GradeLetter,
    val endSemNeededForAPlus: String,
    val targetMatrix: Map<GradeLetter, String>
)

@Immutable
data class SemesterGpaPoint(
    val semester: SemesterEntity,
    val credits: Double,
    val courseCount: Int = 0,
    val sgpa: Double,
    val cumulativeCgpa: Double
)

@Immutable
data class NextClassInfo(
    val courseCode: String,
    val courseName: String,
    val professorName: String,
    val componentType: String,
    val startTime: Int,
    val endTime: Int,
    val roomNumber: String,
    val dayOffset: Int,
    val dayLabel: String,
    val isOngoing: Boolean
)

@Immutable
data class DailyAttendanceSnapshot(
    val presentCount: Int,
    val absentCount: Int,
    val cancelledCount: Int,
    val totalCounted: Int,
    val percentage: Double?,
    val scheduledTodayCount: Int
)

@Immutable
data class UpcomingExamCountdown(
    val exam: ExamDateEntity,
    val daysUntil: Int,
    val chipText: String,
    val isUrgent: Boolean
)

object AcademicCalculator {

    private data class CandidateSlot(
        val course: CourseEntity,
        val componentType: String,
        val startTime: Int,
        val endTime: Int,
        val roomNumber: String
    )

    fun computeNextClass(
        courses: List<CourseEntity>,
        schedules: List<ClassScheduleEntity>,
        oneOffClasses: List<OneOffClassEntity>,
        today: LocalDate = LocalDate.now(),
        nowMinutes: Int = LocalTime.now().let { it.hour * 60 + it.minute },
        startDateEpochDay: Long? = null,
        endDateEpochDay: Long? = null,
        examDates: List<ExamDateEntity> = emptyList(),
        holidayEpochDays: Set<Long> = emptySet(),
        weekendDaySwaps: Map<Long, String> = emptyMap()
    ): NextClassInfo? {
        val courseMap = courses.associateBy { it.id }
        if (courseMap.isEmpty()) return null

        val maxOffset = if (examDates.isEmpty() && holidayEpochDays.isEmpty() && weekendDaySwaps.isEmpty()) 6 else 30
        for (dayOffset in 0..maxOffset) {
            val targetDate = today.plusDays(dayOffset.toLong())
            val targetEpoch = targetDate.toEpochDay()
            val targetDow = weekendDaySwaps.effectiveDayOfWeek(targetEpoch).value
            val withinSemester = (startDateEpochDay == null || targetEpoch >= startDateEpochDay) &&
                (endDateEpochDay == null || targetEpoch <= endDateEpochDay)
            val isExamDay = examDates.isExamEpochDay(targetEpoch)
            val isHoliday = targetEpoch in holidayEpochDays

            val recurring = if (withinSemester && !isExamDay && !isHoliday) {
                schedules
                    .filter { it.dayOfWeek == targetDow }
                    .mapNotNull { slot ->
                        val course = courseMap[slot.courseId] ?: return@mapNotNull null
                        CandidateSlot(
                            course = course,
                            componentType = slot.componentType,
                            startTime = slot.startTime,
                            endTime = slot.endTime,
                            roomNumber = slot.roomNumber
                        )
                    }
            } else {
                emptyList()
            }

            val oneOffs = oneOffClasses
                .filter { it.dateEpochDay == targetEpoch && it.startTime >= 0 && it.endTime > it.startTime }
                .mapNotNull { extra ->
                    val course = courseMap[extra.courseId] ?: return@mapNotNull null
                    CandidateSlot(
                        course = course,
                        componentType = extra.componentType,
                        startTime = extra.startTime,
                        endTime = extra.endTime,
                        roomNumber = extra.roomNumber
                    )
                }

            val candidates = (recurring + oneOffs)
                .filter { dayOffset > 0 || it.endTime > nowMinutes }
                .sortedWith(compareBy<CandidateSlot> { it.startTime }.thenBy { it.endTime })

            val next = candidates.firstOrNull()
            if (next != null) {
                val label = when (dayOffset) {
                    0 -> "Today"
                    1 -> "Tomorrow"
                    else -> targetDate.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                }
                return NextClassInfo(
                    courseCode = next.course.code,
                    courseName = next.course.name,
                    professorName = next.course.professorName,
                    componentType = next.componentType,
                    startTime = next.startTime,
                    endTime = next.endTime,
                    roomNumber = next.roomNumber,
                    dayOffset = dayOffset,
                    dayLabel = label,
                    isOngoing = dayOffset == 0 && next.startTime <= nowMinutes
                )
            }
        }
        return null
    }

    /**
     * Projects upcoming weekly classes for a single course while strictly respecting
     * the parent semester's start/end dates, exam date ranges, and completed status:
     * - Returns empty if the semester is completed or today is already past endDate.
     * - If today is before startDate, projects starting from startDate.
     * - Skips any date falling inside a Mid-Sem or End-Sem exam range.
     * - Never emits any class date past endDate.
     */
    fun computeUpcomingCourseClasses(
        schedules: List<ClassScheduleEntity>,
        startDateEpochDay: Long? = null,
        endDateEpochDay: Long? = null,
        isSemesterCompleted: Boolean = false,
        today: LocalDate = LocalDate.now(),
        limit: Int = 5,
        examDates: List<ExamDateEntity> = emptyList(),
        holidayEpochDays: Set<Long> = emptySet(),
        weekendDaySwaps: Map<Long, String> = emptyMap()
    ): List<Pair<LocalDate, ClassScheduleEntity>> {
        if (isSemesterCompleted || schedules.isEmpty() || limit <= 0) return emptyList()
        val endDate = endDateEpochDay?.let { LocalDate.ofEpochDay(it) }
        if (endDate != null && today.isAfter(endDate)) return emptyList()
        val startDate = startDateEpochDay?.let { LocalDate.ofEpochDay(it) }
        val baseDate = if (startDate != null && today.isBefore(startDate)) startDate else today

        val results = mutableListOf<Pair<LocalDate, ClassScheduleEntity>>()
        val maxOffset = if (examDates.isEmpty() && holidayEpochDays.isEmpty() && weekendDaySwaps.isEmpty()) 6 else 30
        for (offset in 0..maxOffset) {
            val date = baseDate.plusDays(offset.toLong())
            if (endDate != null && date.isAfter(endDate)) break
            val epochDay = date.toEpochDay()
            if (epochDay in holidayEpochDays) continue
            if (examDates.isExamEpochDay(epochDay)) continue
            val effectiveDow = weekendDaySwaps.effectiveDayOfWeek(epochDay).value
            val matching = schedules
                .filter { it.dayOfWeek == effectiveDow }
                .sortedBy { it.startTime }
            for (slot in matching) {
                results.add(date to slot)
                if (results.size >= limit) return results
            }
        }
        return results
    }

    fun computeDailyAttendance(
        courses: List<CourseEntity>,
        schedules: List<ClassScheduleEntity>,
        oneOffClasses: List<OneOffClassEntity>,
        logs: List<AttendanceLogEntity>,
        today: LocalDate = LocalDate.now(),
        startDateEpochDay: Long? = null,
        endDateEpochDay: Long? = null,
        examDates: List<ExamDateEntity> = emptyList(),
        holidayEpochDays: Set<Long> = emptySet(),
        weekendDaySwaps: Map<Long, String> = emptyMap()
    ): DailyAttendanceSnapshot {
        val todayEpoch = today.toEpochDay()
        val courseIds = courses.map { it.id }.toSet()
        val todayLogs = logs.filter { it.dateEpochDay == todayEpoch && it.courseId in courseIds }
        val present = todayLogs.count { AttendanceStatus.isAttended(it.status) }
        val absent = todayLogs.count { it.status == AttendanceStatus.ABSENT }
        val cancelled = todayLogs.count { it.status == AttendanceStatus.CANCELLED }
        val total = present + absent
        val pct = if (total == 0) null else (present * 100.0) / total
        val withinSemester = (startDateEpochDay == null || todayEpoch >= startDateEpochDay) &&
            (endDateEpochDay == null || todayEpoch <= endDateEpochDay)
        val isExamDay = examDates.isExamEpochDay(todayEpoch)
        val isHoliday = todayEpoch in holidayEpochDays
        val effectiveDow = weekendDaySwaps.effectiveDayOfWeek(todayEpoch).value
        val recurringToday = if (withinSemester && !isExamDay && !isHoliday) {
            schedules
                .filter { it.dayOfWeek == effectiveDow && it.courseId in courseIds }
                .sumOf { it.weight.coerceAtLeast(1) }
        } else 0
        val scheduledToday = recurringToday +
            oneOffClasses.count { it.dateEpochDay == todayEpoch && it.courseId in courseIds }

        return DailyAttendanceSnapshot(
            presentCount = present,
            absentCount = absent,
            cancelledCount = cancelled,
            totalCounted = total,
            percentage = pct,
            scheduledTodayCount = scheduledToday
        )
    }

    /**
     * Finds the nearest upcoming exam for the active semester strictly within 1..14 days from [today].
     * Automatically returns null whenever [today] falls inside any active exam date range.
     */
    fun computeUpcomingExamCountdown(
        examDates: List<ExamDateEntity>,
        today: LocalDate = LocalDate.now()
    ): UpcomingExamCountdown? {
        if (examDates.isEmpty()) return null
        val todayEpoch = today.toEpochDay()
        if (examDates.isExamEpochDay(todayEpoch)) return null

        val nearest = examDates
            .map { exam -> exam to minOf(exam.startDateEpochDay, exam.endDateEpochDay) }
            .filter { (_, startEpoch) -> startEpoch > todayEpoch }
            .minByOrNull { (_, startEpoch) -> startEpoch }
            ?: return null

        val (exam, startEpoch) = nearest
        val daysUntil = (startEpoch - todayEpoch).toInt()
        if (daysUntil !in 1..14) return null

        val label = if (exam.examType == ExamType.OTHER) {
            exam.label.trim().ifBlank { "Upcoming Event" }
        } else {
            exam.examType.shortLabel
        }
        val chipText = if (daysUntil == 1) "$label tomorrow" else "$label in ${daysUntil}d"
        return UpcomingExamCountdown(
            exam = exam,
            daysUntil = daysUntil,
            chipText = chipText,
            isUrgent = daysUntil <= 3
        )
    }

    /**
     * Resolves the final scheduled class day on or before the semester's end date
     * (excluding exam ranges). Returns null if the semester has no end date configured.
     */
    fun resolveFinalScheduledClassEpochDay(
        semester: SemesterEntity?,
        schedules: List<ClassScheduleEntity>,
        examDates: List<ExamDateEntity> = emptyList(),
        holidayEpochDays: Set<Long> = emptySet(),
        weekendDaySwaps: Map<Long, String> = emptyMap()
    ): Long? {
        val endEpoch = semester?.endDateEpochDay ?: return null
        val startEpoch = semester.startDateEpochDay
        val scheduledDays = schedules.mapTo(HashSet()) { it.dayOfWeek }
        if (scheduledDays.isEmpty()) return endEpoch

        val maxBackOffset = if (examDates.isEmpty() && holidayEpochDays.isEmpty() && weekendDaySwaps.isEmpty()) 14L else 30L
        for (backOffset in 0L..maxBackOffset) {
            val candidateEpoch = endEpoch - backOffset
            if (startEpoch != null && candidateEpoch < startEpoch) break
            if (candidateEpoch in holidayEpochDays) continue
            if (examDates.isExamEpochDay(candidateEpoch)) continue
            val dow = weekendDaySwaps.effectiveDayOfWeek(candidateEpoch).value
            if (dow in scheduledDays) {
                return candidateEpoch
            }
        }
        return endEpoch
    }

    /**
     * Equal-weight attendance math (confirmed): every logged PRESENT or ABSENT session counts as 1.
     * CANCELLED classes are excluded from the denominator.
     * Optional mid-semester starting offsets (initialAttended / initialTotal) are folded seamlessly into totals.
     */
    fun computeAttendanceStats(
        logs: List<AttendanceLogEntity>,
        thresholdPercent: Int,
        initialAttended: Int = 0,
        initialTotal: Int = 0,
        statusRules: AttendanceStatusRules = AttendanceStatusRules.DEFAULT
    ): AttendanceStats {
        val safeInitTotal = initialTotal.coerceAtLeast(0)
        val safeInitAttended = initialAttended.coerceIn(0, safeInitTotal)
        val safeInitAbsent = safeInitTotal - safeInitAttended

        val present = safeInitAttended + logs.count { AttendanceStatus.isAttended(it.status, statusRules) }
        val absent = safeInitAbsent + logs.count { AttendanceStatus.isAbsent(it.status, statusRules) }
        val cancelled = logs.count { !AttendanceStatus.isCounted(it.status, statusRules) }
        val total = present + absent
        if (total == 0) {
            return AttendanceStats(
                present = 0,
                absent = 0,
                cancelled = cancelled,
                totalCounted = 0,
                percentage = 0.0,
                health = AttendanceHealth.NONE,
                safeBunks = 0,
                classesNeeded = 0,
                statusHint = "No classes logged yet"
            )
        }
        val pct = (present * 100.0) / total
        val target = thresholdPercent / 100.0

        val health = when {
            pct < thresholdPercent -> AttendanceHealth.DANGER
            pct < thresholdPercent + 5.0 -> AttendanceHealth.MARGIN
            else -> AttendanceHealth.SAFE
        }

        val safeBunks = if (pct >= thresholdPercent && target > 0.0) {
            floor((present / target) - total).toInt().coerceAtLeast(0)
        } else 0

        val classesNeeded = if (pct < thresholdPercent && target < 1.0) {
            ceil((target * total - present) / (1.0 - target)).toInt().coerceAtLeast(1)
        } else 0

        val hint = when {
            pct < thresholdPercent -> "Attend next $classesNeeded ${if (classesNeeded == 1) "class" else "classes"} for $thresholdPercent%"
            safeBunks == 0 -> "On the edge — don't miss the next class"
            else -> "Can safely miss $safeBunks ${if (safeBunks == 1) "class" else "classes"}"
        }

        return AttendanceStats(
            present = present,
            absent = absent,
            cancelled = cancelled,
            totalCounted = total,
            percentage = pct,
            health = health,
            safeBunks = safeBunks,
            classesNeeded = classesNeeded,
            statusHint = hint
        )
    }

    /**
     * Computes aggregated equal-weight attendance across all courses belonging to a single semester,
     * folding in each course's starting mid-semester attendance offsets.
     */
    fun computeSemesterAttendanceStats(
        courses: List<CourseEntity>,
        allLogs: List<AttendanceLogEntity>,
        thresholdPercent: Int,
        statusRules: AttendanceStatusRules = AttendanceStatusRules.DEFAULT
    ): AttendanceStats {
        if (courses.isEmpty()) {
            return computeAttendanceStats(emptyList(), thresholdPercent, statusRules = statusRules)
        }
        val courseIds = courses.map { it.id }.toSet()
        val semesterLogs = allLogs.filter { it.courseId in courseIds }
        val totalInitAttended = courses.sumOf { it.initialAttended.coerceAtLeast(0) }
        val totalInitClasses = courses.sumOf { it.initialTotal.coerceAtLeast(0) }
        return computeAttendanceStats(
            logs = semesterLogs,
            thresholdPercent = thresholdPercent,
            initialAttended = totalInitAttended,
            initialTotal = totalInitClasses,
            statusRules = statusRules
        )
    }

    fun computeMonthlyPercentage(
        logs: List<AttendanceLogEntity>,
        month: YearMonth = YearMonth.now(),
        statusRules: AttendanceStatusRules = AttendanceStatusRules.DEFAULT
    ): Double? {
        val monthLogs = logs.filter {
            val d = LocalDate.ofEpochDay(it.dateEpochDay)
            d.year == month.year &&
                d.month == month.month &&
                AttendanceStatus.isCounted(it.status, statusRules)
        }
        if (monthLogs.isEmpty()) return null
        val present = monthLogs.count { AttendanceStatus.isAttended(it.status, statusRules) }
        return (present * 100.0) / monthLogs.size
    }

    fun computeTrendPoints(
        logs: List<AttendanceLogEntity>,
        initialAttended: Int = 0,
        initialTotal: Int = 0,
        statusRules: AttendanceStatusRules = AttendanceStatusRules.DEFAULT
    ): List<TrendPoint> {
        val safeInitTotal = initialTotal.coerceAtLeast(0)
        val safeInitAttended = initialAttended.coerceIn(0, safeInitTotal)
        val counted = logs.filter { AttendanceStatus.isCounted(it.status, statusRules) }
            .sortedWith(compareBy<AttendanceLogEntity> { it.dateEpochDay }.thenBy { it.id })
        if (counted.isEmpty()) return emptyList()

        val groupedByDay = counted.groupBy { it.dateEpochDay }.toSortedMap()
        var runningPresent = safeInitAttended
        var runningTotal = safeInitTotal
        return groupedByDay.map { (epochDay, dayLogs) ->
            runningPresent += dayLogs.count { AttendanceStatus.isAttended(it.status, statusRules) }
            runningTotal += dayLogs.size
            TrendPoint(
                epochDay = epochDay,
                date = LocalDate.ofEpochDay(epochDay),
                cumulativePercentage = (runningPresent * 100.0) / runningTotal,
                presentCount = runningPresent,
                totalCount = runningTotal
            )
        }
    }

    fun computeWeekdayBreakdown(
        logs: List<AttendanceLogEntity>,
        statusRules: AttendanceStatusRules = AttendanceStatusRules.DEFAULT
    ): List<WeekdayAttendanceStat> {
        val counted = logs.filter { AttendanceStatus.isCounted(it.status, statusRules) }
        val days = listOf(
            DayOfWeek.MONDAY to "Mon",
            DayOfWeek.TUESDAY to "Tue",
            DayOfWeek.WEDNESDAY to "Wed",
            DayOfWeek.THURSDAY to "Thu",
            DayOfWeek.FRIDAY to "Fri",
            DayOfWeek.SATURDAY to "Sat"
        )
        return days.map { (day, label) ->
            val dayLogs = counted.filter { LocalDate.ofEpochDay(it.dateEpochDay).dayOfWeek == day }
            val present = dayLogs.count { AttendanceStatus.isAttended(it.status, statusRules) }
            val total = dayLogs.size
            WeekdayAttendanceStat(
                dayOfWeek = day,
                shortLabel = label,
                present = present,
                total = total,
                percentage = if (total == 0) 0.0 else (present * 100.0) / total
            )
        }
    }

    fun computeCurrentStreak(
        logs: List<AttendanceLogEntity>,
        statusRules: AttendanceStatusRules = AttendanceStatusRules.DEFAULT
    ): Int {
        val counted = logs.filter { AttendanceStatus.isCounted(it.status, statusRules) }
            .sortedWith(compareByDescending<AttendanceLogEntity> { it.dateEpochDay }.thenByDescending { it.id })
        var streak = 0
        for (log in counted) {
            if (AttendanceStatus.isAttended(log.status, statusRules)) streak++ else break
        }
        return streak
    }

    fun projectAttendance(present: Int, total: Int, deltaClasses: Int): Double {
        if (deltaClasses == 0) return if (total == 0) 0.0 else (present * 100.0) / total
        val newTotal = total + kotlin.math.abs(deltaClasses)
        val newPresent = if (deltaClasses > 0) present + deltaClasses else present
        return if (newTotal == 0) 0.0 else (newPresent * 100.0) / newTotal
    }

    fun computeComponentBreakdowns(
        logs: List<AttendanceLogEntity>,
        schedules: List<ClassScheduleEntity>,
        statusRules: AttendanceStatusRules = AttendanceStatusRules.DEFAULT
    ): List<ComponentBreakdown> {
        return ComponentType.all.map { type ->
            val typeLogs = logs.filter { it.componentType == type && AttendanceStatus.isCounted(it.status, statusRules) }
            val ttLogs = typeLogs.filter { !it.isManualEntry }
            val manLogs = typeLogs.filter { it.isManualEntry }
            val weight = schedules.firstOrNull { it.componentType == type }?.weight ?: 1
            ComponentBreakdown(
                componentType = type,
                timetablePresent = ttLogs.count { AttendanceStatus.isAttended(it.status, statusRules) },
                timetableTotal = ttLogs.size,
                manualPresent = manLogs.count { AttendanceStatus.isAttended(it.status, statusRules) },
                manualTotal = manLogs.size,
                slotWeight = weight
            )
        }
    }

    // --- Scores & 10-Point Grade Engine ---

    /**
     * University half-up rounding for total scores: .5 rounds up to the next whole number
     * (e.g. 69.5 -> 70, 89.5 -> 90). Pre-rounds to 2 decimal places to eliminate binary float noise.
     */
    fun roundUniversityScore(rawScore: Float): Int {
        val clamped = rawScore.coerceIn(0f, 100f)
        val cleanHundredths = kotlin.math.round(clamped.toDouble() * 100.0) / 100.0
        return BigDecimal.valueOf(cleanHundredths)
            .setScale(0, RoundingMode.HALF_UP)
            .toInt()
            .coerceIn(0, 100)
    }

    fun gradeForScore(totalScore: Float, cutoffs: GradeCutoffs): GradeLetter {
        val rounded = roundUniversityScore(totalScore)
        return when {
            rounded >= cutoffs.aPlusMin -> GradeLetter.A_PLUS
            rounded >= cutoffs.aMin -> GradeLetter.A
            rounded >= cutoffs.bMin -> GradeLetter.B
            rounded >= cutoffs.cMin -> GradeLetter.C
            rounded >= cutoffs.dMin -> GradeLetter.D
            rounded >= cutoffs.eMin -> GradeLetter.E
            else -> GradeLetter.F
        }
    }

    fun cutoffForGrade(grade: GradeLetter, cutoffs: GradeCutoffs): Int = when (grade) {
        GradeLetter.A_PLUS -> cutoffs.aPlusMin
        GradeLetter.A -> cutoffs.aMin
        GradeLetter.B -> cutoffs.bMin
        GradeLetter.C -> cutoffs.cMin
        GradeLetter.D -> cutoffs.dMin
        GradeLetter.E -> cutoffs.eMin
        GradeLetter.F -> 0
    }

    fun nextGradeUp(current: GradeLetter): GradeLetter? = when (current) {
        GradeLetter.F -> GradeLetter.E
        GradeLetter.E -> GradeLetter.D
        GradeLetter.D -> GradeLetter.C
        GradeLetter.C -> GradeLetter.B
        GradeLetter.B -> GradeLetter.A
        GradeLetter.A -> GradeLetter.A_PLUS
        GradeLetter.A_PLUS -> null
    }

    sealed interface EndSemRequirement {
        data class Needed(
            val requiredMarks: Int,
            val maxMarks: Int,
            val targetGrade: GradeLetter
        ) : EndSemRequirement

        data class AlreadySecured(val targetGrade: GradeLetter) : EndSemRequirement
        data class NotReachable(val targetGrade: GradeLetter, val maxPossiblePercent: Int) : EndSemRequirement
        data object Hidden : EndSemRequirement
    }

    /**
     * Computes minimum whole-number End-Sem marks required to hit [targetGrade].
     * Returns [EndSemRequirement.Hidden] when:
     * - Course is Audit/Pass-Fail or uses Relative Grading
     * - End-Sem marks are already entered (> 0)
     * - Any internal component with maxMarks > 0 is still unentered (<= 0)
     */
    fun computeEndSemRequirement(
        course: CourseEntity,
        targetGrade: GradeLetter,
        cutoffs: GradeCutoffs,
        isAuditOrPassFail: Boolean = false,
        theoryComponents: List<AssessmentComponent> = MarkingSchemeDefaults.DEFAULT_THEORY_COMPONENTS,
        labComponents: List<AssessmentComponent> = MarkingSchemeDefaults.DEFAULT_LAB_COMPONENTS
    ): EndSemRequirement {
        if (isAuditOrPassFail || course.relativeGradingEnabled) return EndSemRequirement.Hidden
        val components = course.resolvedComponents(theoryComponents, labComponents)
            .filter { it.maxMarks > 0.0 }
        if (components.isEmpty()) return EndSemRequirement.Hidden

        val endSemComponents = components.filter {
            it.id == "end_sem" || it.id == "lab_end_sem" || it.label.contains("end", ignoreCase = true)
        }
        val internalComponents = components.filter { it !in endSemComponents }
        if (endSemComponents.isEmpty()) return EndSemRequirement.Hidden

        val endSemMax = endSemComponents.sumOf { it.maxMarks }.toFloat()
        val endSemEarned = endSemComponents.sumOf { course.scoreForComponent(it.id).toDouble() }.toFloat()
        // Only show End-Sem expectation when End-Sem is NOT yet entered
        if (endSemMax <= 0f || endSemEarned > 0f) return EndSemRequirement.Hidden

        // Only show End-Sem expectation when ALL internal components are filled
        if (internalComponents.isNotEmpty() && internalComponents.any { course.scoreForComponent(it.id) <= 0f }) {
            return EndSemRequirement.Hidden
        }

        val internalMax = internalComponents.sumOf { it.maxMarks }.toFloat()
        val internalEarned = internalComponents.sumOf { course.scoreForComponent(it.id).toDouble() }.toFloat()
        val totalMax = (internalMax + endSemMax).coerceAtLeast(1f)
        val cutoff = cutoffForGrade(targetGrade, cutoffs)

        if (roundUniversityScore((internalEarned / totalMax) * 100f) >= cutoff) {
            return EndSemRequirement.AlreadySecured(targetGrade)
        }

        val maxEndSemInt = endSemMax.toInt()
        for (req in 0..maxEndSemInt) {
            val pct = ((internalEarned + req) / totalMax) * 100f
            if (roundUniversityScore(pct) >= cutoff) {
                return EndSemRequirement.Needed(
                    requiredMarks = req,
                    maxMarks = maxEndSemInt,
                    targetGrade = targetGrade
                )
            }
        }
        val maxPossible = roundUniversityScore(((internalEarned + endSemMax) / totalMax) * 100f)
        return EndSemRequirement.NotReachable(targetGrade, maxPossible)
    }

    data class SkipTomorrowCourseImpact(
        val course: CourseEntity,
        val currentPct: Double,
        val afterSkipPct: Double,
        val targetThreshold: Int,
        val skippedClasses: Int,
        val dropsBelowTarget: Boolean
    )

    data class SkipTomorrowForecast(
        val targetDate: LocalDate,
        val impacts: List<SkipTomorrowCourseImpact>,
        val isHolidayOrExam: Boolean
    ) {
        val lowestImpact: SkipTomorrowCourseImpact?
            get() = impacts.minByOrNull { it.afterSkipPct }

        val riskyImpacts: List<SkipTomorrowCourseImpact>
            get() = impacts.filter { it.dropsBelowTarget }.sortedBy { it.afterSkipPct }

        val isSafe: Boolean
            get() = riskyImpacts.isEmpty()

        fun headline(): String {
            if (isHolidayOrExam) return "No classes tomorrow (holiday / exam break)"
            val worstRisk = riskyImpacts.firstOrNull()
            if (worstRisk != null) {
                return "Risky: ${worstRisk.course.displayShortName()} falls below ${worstRisk.targetThreshold}%"
            }
            val lowest = lowestImpact ?: return "No classes scheduled tomorrow"
            return "Skip all: lowest drops to ${"%.1f".format(lowest.afterSkipPct)}% (${lowest.course.displayShortName()}) - safe"
        }
    }

    /**
     * Computes per-course attendance impact if the student skips all of tomorrow's classes.
     * Respects holidays, exam ranges, weekend day swaps, semester date bounds, status rules,
     * and per-course/per-component target overrides.
     */
    fun computeSkipTomorrowForecast(
        courses: List<CourseEntity>,
        schedules: List<ClassScheduleEntity>,
        allLogs: List<AttendanceLogEntity>,
        targetDate: LocalDate = LocalDate.now().plusDays(1),
        semesterStartEpochDay: Long? = null,
        semesterEndEpochDay: Long? = null,
        holidayEpochDays: Set<Long> = emptySet(),
        examDates: List<ExamDateEntity> = emptyList(),
        weekendDaySwaps: Map<Long, String> = emptyMap(),
        statusRules: AttendanceStatusRules = AttendanceStatusRules.DEFAULT,
        thresholdProvider: (CourseEntity, Set<String>) -> Int
    ): SkipTomorrowForecast {
        val targetEpoch = targetDate.toEpochDay()
        val outsideBounds = (semesterStartEpochDay != null && targetEpoch < semesterStartEpochDay) ||
            (semesterEndEpochDay != null && targetEpoch > semesterEndEpochDay)
        val isBreak = targetEpoch in holidayEpochDays || examDates.isExamEpochDay(targetEpoch)
        if (outsideBounds || isBreak || courses.isEmpty() || schedules.isEmpty()) {
            return SkipTomorrowForecast(
                targetDate = targetDate,
                impacts = emptyList(),
                isHolidayOrExam = isBreak
            )
        }

        val effectiveDow = weekendDaySwaps.effectiveDayOfWeek(targetEpoch).value
        val tomorrowSlots = schedules.filter { it.dayOfWeek == effectiveDow }
        if (tomorrowSlots.isEmpty()) {
            return SkipTomorrowForecast(
                targetDate = targetDate,
                impacts = emptyList(),
                isHolidayOrExam = false
            )
        }

        val slotsByCourse = tomorrowSlots.groupBy { it.courseId }
        val logsByCourse = allLogs.groupBy { it.courseId }
        val courseMap = courses.associateBy { it.id }

        val impacts = slotsByCourse.mapNotNull { (courseId, courseSlots) ->
            val course = courseMap[courseId] ?: return@mapNotNull null
            val skippedCount = courseSlots.sumOf { it.weight.coerceAtLeast(1) }
            if (skippedCount <= 0) return@mapNotNull null
            val compTypes = courseSlots.map { it.componentType }.toSet()
            val target = thresholdProvider(course, compTypes)
            val before = computeAttendanceStats(
                logs = logsByCourse[courseId].orEmpty(),
                thresholdPercent = target,
                initialAttended = course.initialAttended,
                initialTotal = course.initialTotal,
                statusRules = statusRules
            )
            val afterTotal = before.totalCounted + skippedCount
            val afterPct = if (afterTotal == 0) 0.0 else (before.present * 100.0) / afterTotal
            SkipTomorrowCourseImpact(
                course = course,
                currentPct = before.percentage,
                afterSkipPct = afterPct,
                targetThreshold = target,
                skippedClasses = skippedCount,
                dropsBelowTarget = afterPct < target
            )
        }.sortedBy { it.afterSkipPct }

        return SkipTomorrowForecast(
            targetDate = targetDate,
            impacts = impacts,
            isHolidayOrExam = false
        )
    }

    fun summarizeCourseScore(
        course: CourseEntity,
        cutoffs: GradeCutoffs,
        gradingConfig: CourseGradingConfig? = null,
        theoryComponents: List<AssessmentComponent> = MarkingSchemeDefaults.DEFAULT_THEORY_COMPONENTS,
        labComponents: List<AssessmentComponent> = MarkingSchemeDefaults.DEFAULT_LAB_COMPONENTS
    ): CourseScoreSummary {
        val internalMax: Float
        val endSemMax: Float
        val internalEarned: Float
        val endSemEarned: Float
        val rawTotal: Float
        val activeComponents: List<AssessmentComponent> = course.resolvedComponents(theoryComponents, labComponents)
        val legacyConfig = gradingConfig?.takeIf { course.customSchemeJson.isBlank() }

        if (legacyConfig != null && !course.isLab) {
            val midMax = legacyConfig.midSemMax.coerceAtLeast(0).toFloat()
            val q1Max = legacyConfig.quiz1Max.coerceAtLeast(0).toFloat()
            val q2Max = legacyConfig.quiz2Max.coerceAtLeast(0).toFloat()
            val assignMax = legacyConfig.assignmentMax.coerceAtLeast(0).toFloat()
            val endMax = legacyConfig.endSemMax.coerceAtLeast(0).toFloat()
            internalMax = (midMax + q1Max + q2Max + assignMax).coerceAtLeast(0f)
            endSemMax = endMax
            internalEarned = course.midSem.coerceIn(0f, midMax) +
                course.quiz1.coerceIn(0f, q1Max) +
                course.quiz2.coerceIn(0f, q2Max) +
                course.assignment.coerceIn(0f, assignMax)
            endSemEarned = course.endSem.coerceIn(0f, endSemMax)
            val totalCap = (internalMax + endSemMax).coerceAtLeast(1f)
            rawTotal = (((internalEarned + endSemEarned) / totalCap) * 100f).coerceIn(0f, 100f)
        } else if (legacyConfig != null && course.isLab) {
            internalMax = legacyConfig.midSemMax.coerceAtLeast(0).toFloat()
            endSemMax = legacyConfig.endSemMax.coerceAtLeast(0).toFloat()
            internalEarned = course.midSem.coerceIn(0f, internalMax)
            endSemEarned = course.endSem.coerceIn(0f, endSemMax)
            val totalCap = (internalMax + endSemMax).coerceAtLeast(1f)
            rawTotal = (((internalEarned + endSemEarned) / totalCap) * 100f).coerceIn(0f, 100f)
        } else {
            var intMaxAcc = 0f
            var endMaxAcc = 0f
            var intEarnedAcc = 0f
            var endEarnedAcc = 0f
            for (comp in activeComponents) {
                val max = comp.maxMarks.toFloat().coerceAtLeast(0f)
                val earned = course.scoreForComponent(comp.id).coerceIn(0f, max)
                if (comp.category == AssessmentCategory.END_SEM) {
                    endMaxAcc += max
                    endEarnedAcc += earned
                } else {
                    intMaxAcc += max
                    intEarnedAcc += earned
                }
            }
            internalMax = intMaxAcc
            endSemMax = endMaxAcc
            internalEarned = intEarnedAcc
            endSemEarned = endEarnedAcc
            val totalCap = (internalMax + endSemMax).coerceAtLeast(1f)
            rawTotal = (((internalEarned + endSemEarned) / totalCap) * 100f).coerceIn(0f, 100f)
        }
        val roundedTotal = roundUniversityScore(rawTotal)
        val total = roundedTotal.toFloat()

        val resolvedGrade = if (course.relativeGradingEnabled && !course.customGradeOverride.isNullOrBlank()) {
            GradeLetter.fromLabel(course.customGradeOverride) ?: gradeForScore(total, cutoffs)
        } else {
            gradeForScore(total, cutoffs)
        }

        // Once End-Sem is entered (only when scheme includes End-Sem), course is finalized
        val isFinalized = endSemMax > 0f && endSemEarned > 0f
        val totalSchemeMax = (internalMax + endSemMax).coerceAtLeast(1f)
        val remainingMax = if (isFinalized) {
            0
        } else if (legacyConfig != null) {
            val rawRem = if (course.isLab) {
                (if (course.midSem <= 0f) internalMax else 0f) + (if (course.endSem <= 0f) endSemMax else 0f)
            } else {
                (if (course.midSem <= 0f) legacyConfig.midSemMax.coerceAtLeast(0).toFloat() else 0f) +
                    (if (course.quiz1 <= 0f) legacyConfig.quiz1Max.coerceAtLeast(0).toFloat() else 0f) +
                    (if (course.quiz2 <= 0f) legacyConfig.quiz2Max.coerceAtLeast(0).toFloat() else 0f) +
                    (if (course.assignment <= 0f) legacyConfig.assignmentMax.coerceAtLeast(0).toFloat() else 0f) +
                    (if (course.endSem <= 0f) endSemMax else 0f)
            }
            kotlin.math.round((rawRem / totalSchemeMax) * 100f).toInt()
        } else {
            val rawRem = activeComponents.sumOf { comp ->
                val max = comp.maxMarks.coerceAtLeast(0.0)
                if (course.scoreForComponent(comp.id) <= 0f) max else 0.0
            }.toFloat()
            kotlin.math.round((rawRem / totalSchemeMax) * 100f).toInt()
        }

        val targetGrades = listOf(GradeLetter.A_PLUS, GradeLetter.A, GradeLetter.B, GradeLetter.C, GradeLetter.D)
        val matrix = targetGrades.associateWith { grade ->
            val cutoff = cutoffForGrade(grade, cutoffs)
            val needed = cutoff - roundedTotal
            when {
                needed <= 0 -> "Secured"
                isFinalized -> "Missed"
                needed > remainingMax -> "Maxed"
                else -> "+$needed"
            }
        }

        val aPlusNeeded = cutoffForGrade(GradeLetter.A_PLUS, cutoffs) - roundedTotal
        val aPlusHelper = when {
            course.relativeGradingEnabled -> "Relative grading active (${resolvedGrade.label})"
            isFinalized -> {
                if (resolvedGrade == GradeLetter.A_PLUS) {
                    "Final grade: A+ achieved ($roundedTotal%)"
                } else {
                    "Final grade: ${resolvedGrade.label} ($roundedTotal%)"
                }
            }
            aPlusNeeded <= 0 -> "A+ achieved ($roundedTotal%)"
            aPlusNeeded > remainingMax -> {
                val aNeeded = (cutoffForGrade(GradeLetter.A, cutoffs) - roundedTotal).coerceAtLeast(0)
                when {
                    aNeeded == 0 -> "A secured ($roundedTotal%) • A+ unreachable"
                    aNeeded <= remainingMax -> "$aNeeded required for A • A+ unreachable"
                    else -> "A+ unreachable (max possible: ${(roundedTotal + remainingMax).coerceAtMost(100)}%)"
                }
            }
            else -> "$aPlusNeeded required for A+"
        }

        return CourseScoreSummary(
            course = course,
            internalEarned = internalEarned,
            internalMax = internalMax,
            endSemEarned = endSemEarned,
            endSemMax = endSemMax,
            totalPercentage = total,
            resolvedGrade = resolvedGrade,
            endSemNeededForAPlus = aPlusHelper,
            targetMatrix = matrix
        )
    }

    fun computeSgpa(
        courses: List<CourseEntity>,
        cutoffs: GradeCutoffs,
        whatIfOverrides: Map<Long, GradeLetter> = emptyMap(),
        courseConfigs: Map<Long, CourseGradingConfig> = emptyMap(),
        theoryComponents: List<AssessmentComponent> = MarkingSchemeDefaults.DEFAULT_THEORY_COMPONENTS,
        labComponents: List<AssessmentComponent> = MarkingSchemeDefaults.DEFAULT_LAB_COMPONENTS
    ): Double {
        val gradedCourses = courses.filter { courseConfigs[it.id]?.isAuditOrPassFail != true }
        val totalCredits = gradedCourses.sumOf { it.credits.coerceAtLeast(0.0) }
        if (totalCredits <= 0.0) return 0.0
        val weightedSum = gradedCourses.sumOf { course ->
            val safeCredits = course.credits.coerceAtLeast(0.0)
            val cfg = courseConfigs[course.id]
            val grade = whatIfOverrides[course.id] ?: summarizeCourseScore(
                course = course,
                cutoffs = cutoffs,
                gradingConfig = cfg,
                theoryComponents = theoryComponents,
                labComponents = labComponents
            ).resolvedGrade
            grade.points.toDouble() * safeCredits
        }
        return weightedSum / totalCredits
    }

    fun computeSemesterTrajectory(
        semesters: List<SemesterEntity>,
        allCourses: List<CourseEntity>,
        cutoffs: GradeCutoffs,
        activeSemesterId: Long,
        whatIfOverrides: Map<Long, GradeLetter> = emptyMap(),
        courseConfigs: Map<Long, CourseGradingConfig> = emptyMap(),
        theoryComponents: List<AssessmentComponent> = MarkingSchemeDefaults.DEFAULT_THEORY_COMPONENTS,
        labComponents: List<AssessmentComponent> = MarkingSchemeDefaults.DEFAULT_LAB_COMPONENTS
    ): List<SemesterGpaPoint> {
        var cumulativeWeighted = 0.0
        var cumulativeCredits = 0.0
        return semesters.map { semester ->
            val semCourses = allCourses.filter { it.semesterId == semester.id }
            val gradedCourses = semCourses.filter { courseConfigs[it.id]?.isAuditOrPassFail != true }
            val overrides = if (semester.id == activeSemesterId) whatIfOverrides else emptyMap()
            val semCredits = gradedCourses.sumOf { it.credits.coerceAtLeast(0.0) }
            val summaries = gradedCourses.map { course ->
                course to summarizeCourseScore(
                    course = course,
                    cutoffs = cutoffs,
                    gradingConfig = courseConfigs[course.id],
                    theoryComponents = theoryComponents,
                    labComponents = labComponents
                )
            }
            val semWeighted = summaries.sumOf { (course, summary) ->
                val safeCredits = course.credits.coerceAtLeast(0.0)
                val grade = overrides[course.id] ?: summary.resolvedGrade
                grade.points.toDouble() * safeCredits
            }
            val hasEnteredMarks = summaries.any { (course, summary) ->
                overrides[course.id] != null ||
                    !course.customGradeOverride.isNullOrBlank() ||
                    summary.totalPercentage > 0f
            }
            val sgpa = if (semCredits <= 0.0 || !hasEnteredMarks) 0.0 else semWeighted / semCredits
            if (hasEnteredMarks && semCredits > 0.0) {
                cumulativeWeighted += semWeighted
                cumulativeCredits += semCredits
            }
            val cgpa = if (cumulativeCredits <= 0.0) 0.0 else cumulativeWeighted / cumulativeCredits
            SemesterGpaPoint(
                semester = semester,
                credits = semCredits,
                courseCount = semCourses.size,
                sgpa = sgpa,
                cumulativeCgpa = cgpa
            )
        }
    }

    /**
     * Computes the SGPA required in the next [nextCredits] to achieve [targetCgpa].
     * Returns null when [nextCredits] <= 0.
     */
    fun computeRequiredNextSgpa(
        currentCgpa: Double,
        completedCredits: Double,
        targetCgpa: Double,
        nextCredits: Double
    ): Double? {
        if (nextCredits <= 0.0) return null
        val safeCompleted = completedCredits.coerceAtLeast(0.0)
        val totalTargetPoints = targetCgpa * (safeCompleted + nextCredits)
        val currentPoints = currentCgpa * safeCompleted
        return (totalTargetPoints - currentPoints) / nextCredits
    }

    data class CourseLeaveImpact(
        val course: CourseEntity,
        val missedClasses: Int,
        val beforePresent: Int,
        val beforeTotal: Int,
        val beforePct: Double,
        val afterPct: Double,
        val dropsBelowTarget: Boolean,
        val classesNeededAfter: Int
    )

    fun simulateMultiDayLeave(
        courses: List<CourseEntity>,
        schedules: List<ClassScheduleEntity>,
        logs: List<AttendanceLogEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        thresholdPercent: Int,
        semesterStartEpochDay: Long? = null,
        semesterEndEpochDay: Long? = null,
        holidayEpochDays: Set<Long> = emptySet(),
        examDates: List<ExamDateEntity> = emptyList(),
        weekendDaySwaps: Map<Long, String> = emptyMap()
    ): List<CourseLeaveImpact> {
        if (courses.isEmpty() || endDate.isBefore(startDate)) return emptyList()
        val logsByCourse = logs.groupBy { it.courseId }
        val missedByCourse = mutableMapOf<Long, Int>()

        var cursor = startDate
        var safetyDays = 0
        while (!cursor.isAfter(endDate) && safetyDays < 90) {
            val epochDay = cursor.toEpochDay()
            val withinSem = (semesterStartEpochDay == null || epochDay >= semesterStartEpochDay) &&
                (semesterEndEpochDay == null || epochDay <= semesterEndEpochDay)
            if (withinSem && epochDay !in holidayEpochDays && !examDates.isExamEpochDay(epochDay)) {
                val dow = weekendDaySwaps.effectiveDayOfWeek(epochDay).value
                schedules.filter { it.dayOfWeek == dow }.forEach { slot ->
                    missedByCourse[slot.courseId] = (missedByCourse[slot.courseId] ?: 0) + slot.weight.coerceAtLeast(1)
                }
            }
            cursor = cursor.plusDays(1)
            safetyDays++
        }

        val target = thresholdPercent / 100.0
        return courses.mapNotNull { course ->
            val missed = missedByCourse[course.id] ?: 0
            if (missed <= 0) return@mapNotNull null
            val before = computeAttendanceStats(
                logs = logsByCourse[course.id].orEmpty(),
                thresholdPercent = thresholdPercent,
                initialAttended = course.initialAttended,
                initialTotal = course.initialTotal
            )
            val afterTotal = before.totalCounted + missed
            val afterPct = if (afterTotal == 0) 0.0 else (before.present * 100.0) / afterTotal
            val drops = afterTotal > 0 && afterPct < thresholdPercent
            val neededAfter = if (drops && target < 1.0) {
                ceil((target * afterTotal - before.present) / (1.0 - target)).toInt().coerceAtLeast(1)
            } else 0
            CourseLeaveImpact(
                course = course,
                missedClasses = missed,
                beforePresent = before.present,
                beforeTotal = before.totalCounted,
                beforePct = before.percentage,
                afterPct = afterPct,
                dropsBelowTarget = drops,
                classesNeededAfter = neededAfter
            )
        }.sortedWith(compareByDescending<CourseLeaveImpact> { it.dropsBelowTarget }.thenBy { it.afterPct })
    }

    fun formatCredits(credits: Double): String {
        val safe = credits.coerceAtLeast(0.0)
        val rounded = kotlin.math.round(safe * 100.0) / 100.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toLong().toString()
        } else {
            BigDecimal.valueOf(rounded).stripTrailingZeros().toPlainString()
        }
    }

    fun formatMark(value: Float): String {
        val rounded = kotlin.math.round(value * 10f) / 10f
        return if (rounded % 1f == 0f) rounded.toInt().toString() else "%.1f".format(rounded)
    }

    fun formatMinutes(minutesFromMidnight: Int, use24Hour: Boolean): String {
        val safe = minutesFromMidnight.coerceIn(0, 1439)
        val hour24 = safe / 60
        val minute = safe % 60
        return if (use24Hour) {
            "%02d:%02d".format(hour24, minute)
        } else {
            val amPm = if (hour24 < 12) "AM" else "PM"
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            "%d:%02d %s".format(hour12, minute, amPm)
        }
    }
}
