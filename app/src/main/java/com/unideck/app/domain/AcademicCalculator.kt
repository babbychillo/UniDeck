package com.unideck.app.domain

import androidx.compose.runtime.Immutable
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.canonicalProfessor
import com.unideck.app.data.local.parseCustomScores
import com.unideck.app.data.local.resolveAttendanceTarget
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
    val targetMatrix: Map<GradeLetter, String>,
    val allInternalsEntered: Boolean = false,
    val hasEndSemEntered: Boolean = false,
    val hasAnyComponentEntered: Boolean = false,
    val isAuditOrPassFail: Boolean = false,
    val endSemRequiredByGrade: Map<GradeLetter, Int?> = emptyMap(),
    val remainingMaxPercent: Int = 0
) {
    /**
     * True only when every required internal component AND End-Sem (when present in the scheme)
     * have been filled. Final grade is never shown unless this is true.
     */
    val isAllComponentsFilled: Boolean
        get() = hasAnyComponentEntered && allInternalsEntered && (endSemMax <= 0f || hasEndSemEntered)

    /**
     * End-Sem target expectations are shown ONLY when:
     * - The scheme has an End-Sem component,
     * - End-Sem marks have NOT been entered yet,
     * - ALL internal components have been entered (no missing inputs),
     * - Course is neither Audit/Pass-Fail nor Relative Grading.
     */
    val canShowEndSemTarget: Boolean
        get() = endSemMax > 0f &&
            !hasEndSemEntered &&
            allInternalsEntered &&
            !isAuditOrPassFail &&
            !(course.isRelativeGrading || course.relativeGradingEnabled)

    fun formatEndSemTargetMessage(targetGrade: GradeLetter): String? {
        if (!canShowEndSemTarget) return null
        val endMaxLabel = AcademicCalculator.formatMark(endSemMax)
        val needed = endSemRequiredByGrade[targetGrade]
        return when {
            needed == null -> "Not reachable for ${targetGrade.label}"
            needed <= 0 -> "Target already met in End-Sem"
            else -> "Need $needed/$endMaxLabel in End-Sem for ${targetGrade.label}"
        }
    }

    /**
     * Readout message for the course score card's target grade selector following the 4 states:
     * - State 1 (0 components entered): "Target: <Grade>" only.
     * - State 2 (all internals + End-Sem entered): "Final grade: <Grade> (<pct>%)".
     * - State 3 (all internals entered, End-Sem blank): remaining End-Sem marks needed or
     *   "Target already met in End-Sem" / "Not reachable for <Grade>".
     * - State 4 (partial entries, including End-Sem entered while any internal is blank):
     *   deducts currently entered marks from the target grade threshold and shows remaining
     *   marks needed. Never displays a final grade.
     */
    fun formatTargetGradeReadout(targetGrade: GradeLetter, cutoffs: GradeCutoffs): String {
        val effectiveRelative = course.isRelativeGrading || course.relativeGradingEnabled
        if (isAuditOrPassFail || effectiveRelative) {
            return endSemNeededForAPlus
        }
        // State 1: no components entered
        if (!hasAnyComponentEntered) {
            return "Target: ${targetGrade.label}"
        }
        // State 2: every component entered (internals + End-Sem)
        if (isAllComponentsFilled) {
            val roundedTotal = AcademicCalculator.roundUniversityScore(totalPercentage)
            return "Final grade: ${resolvedGrade.label} ($roundedTotal%)"
        }
        // State 3: all internals entered, End-Sem blank
        if (endSemMax > 0f && allInternalsEntered && !hasEndSemEntered) {
            return formatEndSemTargetMessage(targetGrade) ?: "Target: ${targetGrade.label}"
        }
        // State 4: partial entries (including End-Sem filled while an internal is still blank)
        val roundedTotal = AcademicCalculator.roundUniversityScore(totalPercentage)
        val needed = AcademicCalculator.cutoffForGrade(targetGrade, cutoffs) - roundedTotal
        return when {
            needed <= 0 -> "${targetGrade.label} secured"
            needed > remainingMaxPercent -> "Not reachable for ${targetGrade.label}"
            else -> "$needed marks needed for ${targetGrade.label}"
        }
    }
}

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

data class WhatIfScoreTargetResult(
    val requiredMarksOnRemaining: Float,
    val requiredPercentOnRemaining: Float,
    val maxPossiblePercent: Float,
    val isAchievable: Boolean,
    val isAlreadySecured: Boolean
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
                    professorName = next.course.canonicalProfessor(),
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
     * Exact integer comparison for `present / total >= thresholdPercent / 100`.
     * Uses `Long` cross-multiplication to eliminate IEEE-754 rounding errors.
     */
    fun meetsAttendanceTarget(
        present: Int,
        total: Int,
        thresholdPercent: Int
    ): Boolean {
        if (total <= 0) return false
        val p = thresholdPercent.coerceIn(0, 100).toLong()
        return present.toLong() * 100L >= p * total.toLong()
    }

    /**
     * Exact integer count of additional classes that can be missed while keeping
     * attendance >= [thresholdPercent]%.
     * Solves `100 * present >= P * (total + k)` using exact floor division.
     */
    fun computeSafeBunks(
        present: Int,
        total: Int,
        thresholdPercent: Int
    ): Int {
        if (total <= 0 || thresholdPercent <= 0) return 0
        val p = thresholdPercent.toLong()
        val numerator = present.toLong() * 100L - p * total.toLong()
        if (numerator < 0L) return 0
        if (p >= 100L) return (numerator / 100L).toInt().coerceAtLeast(0)
        return Math.floorDiv(numerator, p).toInt().coerceAtLeast(0)
    }

    /**
     * Exact [BigDecimal] count of additional classes that can be missed while keeping
     * attendance >= [targetPercent]% (supports fractional targets such as `75.5`).
     */
    fun computeSafeBunks(
        present: Int,
        total: Int,
        targetPercent: BigDecimal
    ): Int {
        if (total <= 0 || targetPercent.compareTo(BigDecimal.ZERO) <= 0) return 0
        val hundred = BigDecimal.valueOf(100)
        val numerator = BigDecimal.valueOf(present.toLong()).multiply(hundred)
            .subtract(targetPercent.multiply(BigDecimal.valueOf(total.toLong())))
        if (numerator.compareTo(BigDecimal.ZERO) < 0) return 0
        return numerator.divide(targetPercent, 0, RoundingMode.FLOOR).toInt().coerceAtLeast(0)
    }

    /**
     * Exact integer count of consecutive classes that must be attended to reach at least
     * [thresholdPercent]%.
     * Solves `100 * (present + k) >= P * (total + k)` using exact integer ceil.
     * Returns `0` when already meeting target, when `total <= 0`, or when `P >= 100`.
     */
    fun computeClassesNeeded(
        present: Int,
        total: Int,
        thresholdPercent: Int
    ): Int {
        if (total <= 0 || thresholdPercent !in 1..99) return 0
        val p = thresholdPercent.toLong()
        val deficit = p * total.toLong() - present.toLong() * 100L
        if (deficit <= 0L) return 0
        val denom = 100L - p
        return ((deficit + denom - 1L) / denom).toInt().coerceAtLeast(1)
    }

    /**
     * Exact [BigDecimal] count of consecutive classes that must be attended to reach at least
     * [targetPercent]% (supports fractional targets such as `75.5`).
     */
    fun computeClassesNeeded(
        present: Int,
        total: Int,
        targetPercent: BigDecimal
    ): Int {
        val hundred = BigDecimal.valueOf(100)
        if (total <= 0 ||
            targetPercent.compareTo(BigDecimal.ZERO) <= 0 ||
            targetPercent.compareTo(hundred) >= 0
        ) {
            return 0
        }
        val deficit = targetPercent.multiply(BigDecimal.valueOf(total.toLong()))
            .subtract(BigDecimal.valueOf(present.toLong()).multiply(hundred))
        if (deficit.compareTo(BigDecimal.ZERO) <= 0) return 0
        val denom = hundred.subtract(targetPercent)
        return deficit.divide(denom, 0, RoundingMode.CEILING).toInt().coerceAtLeast(1)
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
        initialTotal: Int = 0
    ): AttendanceStats {
        val safeInitTotal = initialTotal.coerceAtLeast(0)
        val safeInitAttended = initialAttended.coerceIn(0, safeInitTotal)
        val safeInitAbsent = safeInitTotal - safeInitAttended

        val present = safeInitAttended + logs.count { AttendanceStatus.isAttended(it.status) }
        val absent = safeInitAbsent + logs.count { AttendanceStatus.normalize(it.status) == AttendanceStatus.ABSENT }
        val cancelled = logs.count { AttendanceStatus.normalize(it.status) == AttendanceStatus.CANCELLED }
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
        val meetsTarget = meetsAttendanceTarget(present, total, thresholdPercent)
        val meetsSafeMargin = present.toLong() * 100L >= (thresholdPercent.toLong() + 5L) * total.toLong()

        val health = when {
            !meetsTarget -> AttendanceHealth.DANGER
            !meetsSafeMargin -> AttendanceHealth.MARGIN
            else -> AttendanceHealth.SAFE
        }

        val safeBunks = if (meetsTarget) {
            computeSafeBunks(present, total, thresholdPercent)
        } else 0

        val classesNeeded = if (!meetsTarget) {
            computeClassesNeeded(present, total, thresholdPercent)
        } else 0

        val hint = when {
            !meetsTarget && thresholdPercent >= 100 -> "100% target cannot be recovered after an absence"
            !meetsTarget -> "Attend next $classesNeeded ${if (classesNeeded == 1) "class" else "classes"} for $thresholdPercent%"
            safeBunks == 0 -> "On the edge - don't miss the next class"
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
        thresholdPercent: Int
    ): AttendanceStats {
        if (courses.isEmpty()) {
            return computeAttendanceStats(emptyList(), thresholdPercent)
        }
        val courseIds = courses.map { it.id }.toSet()
        val semesterLogs = allLogs.filter { it.courseId in courseIds }
        val totalInitAttended = courses.sumOf { it.initialAttended.coerceAtLeast(0) }
        val totalInitClasses = courses.sumOf { it.initialTotal.coerceAtLeast(0) }
        return computeAttendanceStats(
            logs = semesterLogs,
            thresholdPercent = thresholdPercent,
            initialAttended = totalInitAttended,
            initialTotal = totalInitClasses
        )
    }

    fun computeMonthlyPercentage(
        logs: List<AttendanceLogEntity>,
        month: YearMonth = YearMonth.now()
    ): Double? {
        val monthLogs = logs.filter {
            val d = LocalDate.ofEpochDay(it.dateEpochDay)
            d.year == month.year &&
                d.month == month.month &&
                AttendanceStatus.normalize(it.status) != AttendanceStatus.CANCELLED
        }
        if (monthLogs.isEmpty()) return null
        val present = monthLogs.count { AttendanceStatus.isAttended(it.status) }
        return (present * 100.0) / monthLogs.size
    }

    fun computeTrendPoints(
        logs: List<AttendanceLogEntity>,
        initialAttended: Int = 0,
        initialTotal: Int = 0
    ): List<TrendPoint> {
        val safeInitTotal = initialTotal.coerceAtLeast(0)
        val safeInitAttended = initialAttended.coerceIn(0, safeInitTotal)
        val counted = logs.filter { it.status != AttendanceStatus.CANCELLED }
            .sortedWith(compareBy<AttendanceLogEntity> { it.dateEpochDay }.thenBy { it.id })
        if (counted.isEmpty()) return emptyList()

        val groupedByDay = counted.groupBy { it.dateEpochDay }.toSortedMap()
        var runningPresent = safeInitAttended
        var runningTotal = safeInitTotal
        return groupedByDay.map { (epochDay, dayLogs) ->
            runningPresent += dayLogs.count { AttendanceStatus.isAttended(it.status) }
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

    fun computeWeekdayBreakdown(logs: List<AttendanceLogEntity>): List<WeekdayAttendanceStat> {
        val counted = logs.filter { it.status != AttendanceStatus.CANCELLED }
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
            val present = dayLogs.count { AttendanceStatus.isAttended(it.status) }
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

    fun computeCurrentStreak(logs: List<AttendanceLogEntity>): Int {
        val counted = logs.filter { it.status != AttendanceStatus.CANCELLED }
            .sortedWith(compareByDescending<AttendanceLogEntity> { it.dateEpochDay }.thenByDescending { it.id })
        var streak = 0
        for (log in counted) {
            if (AttendanceStatus.isAttended(log.status)) streak++ else break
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
        schedules: List<ClassScheduleEntity>
    ): List<ComponentBreakdown> {
        return ComponentType.all.map { type ->
            val typeLogs = logs.filter { it.componentType == type && it.status != AttendanceStatus.CANCELLED }
            val ttLogs = typeLogs.filter { !it.isManualEntry }
            val manLogs = typeLogs.filter { it.isManualEntry }
            val weight = schedules.firstOrNull { it.componentType == type }?.weight ?: 1
            ComponentBreakdown(
                componentType = type,
                timetablePresent = ttLogs.count { AttendanceStatus.isAttended(it.status) },
                timetableTotal = ttLogs.size,
                manualPresent = manLogs.count { AttendanceStatus.isAttended(it.status) },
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

        val effectiveRelative = course.isRelativeGrading || course.relativeGradingEnabled
        val effectiveManualGrade = course.manualGrade?.takeIf { it.isNotBlank() }
            ?: course.customGradeOverride?.takeIf { it.isNotBlank() }
        val resolvedGrade = if (effectiveRelative && effectiveManualGrade != null) {
            GradeLetter.fromLabel(effectiveManualGrade) ?: gradeForScore(total, cutoffs)
        } else {
            gradeForScore(total, cutoffs)
        }

        val recordedScores = course.parseCustomScores()
        val hasComponentScore: (String, Float) -> Boolean = { compId, value ->
            value > 0f || recordedScores.containsKey(compId)
        }
        val hasEndSemEntered = endSemMax > 0f && (
            endSemEarned > 0f ||
                if (legacyConfig != null) {
                    recordedScores.containsKey("end_sem") || recordedScores.containsKey("lab_end_sem")
                } else {
                    activeComponents.any { it.category == AssessmentCategory.END_SEM && recordedScores.containsKey(it.id) }
                }
            )
        val hasAnyComponentEntered = internalEarned > 0f || endSemEarned > 0f ||
            if (legacyConfig != null && !course.isLab) {
                (legacyConfig.midSemMax > 0 && recordedScores.containsKey("mid_sem")) ||
                    (legacyConfig.quiz1Max > 0 && recordedScores.containsKey("quiz_1")) ||
                    (legacyConfig.quiz2Max > 0 && recordedScores.containsKey("quiz_2")) ||
                    (legacyConfig.assignmentMax > 0 && recordedScores.containsKey("assignment")) ||
                    (legacyConfig.endSemMax > 0 && recordedScores.containsKey("end_sem"))
            } else if (legacyConfig != null && course.isLab) {
                (internalMax > 0f && (recordedScores.containsKey("lab_internal") || recordedScores.containsKey("mid_sem"))) ||
                    (endSemMax > 0f && (recordedScores.containsKey("lab_end_sem") || recordedScores.containsKey("end_sem")))
            } else {
                activeComponents.any { it.maxMarks > 0.0 && recordedScores.containsKey(it.id) }
            }
        val totalSchemeMax = (internalMax + endSemMax).coerceAtLeast(1f)
        val targetGrades = listOf(GradeLetter.A_PLUS, GradeLetter.A, GradeLetter.B, GradeLetter.C, GradeLetter.D)
        val isAuditOrPassFail = course.isAudit || gradingConfig?.isAuditOrPassFail == true
        val allInternalsEntered = if (legacyConfig != null && !course.isLab) {
            (legacyConfig.midSemMax <= 0 || hasComponentScore("mid_sem", course.midSem)) &&
                (legacyConfig.quiz1Max <= 0 || hasComponentScore("quiz_1", course.quiz1)) &&
                (legacyConfig.quiz2Max <= 0 || hasComponentScore("quiz_2", course.quiz2)) &&
                (legacyConfig.assignmentMax <= 0 || hasComponentScore("assignment", course.assignment))
        } else if (legacyConfig != null && course.isLab) {
            internalMax <= 0f ||
                course.midSem > 0f ||
                recordedScores.containsKey("lab_internal") ||
                recordedScores.containsKey("mid_sem")
        } else {
            activeComponents
                .filter { it.category != AssessmentCategory.END_SEM && it.maxMarks > 0.0 }
                .all { hasComponentScore(it.id, course.scoreForComponent(it.id)) }
        }
        val isFinalized = hasAnyComponentEntered && allInternalsEntered && (endSemMax <= 0f || hasEndSemEntered)
        val remainingMax = if (isFinalized) {
            0
        } else if (legacyConfig != null) {
            val rawRem = if (course.isLab) {
                val labIntEntered = course.midSem > 0f ||
                    recordedScores.containsKey("lab_internal") ||
                    recordedScores.containsKey("mid_sem")
                val labEndEntered = course.endSem > 0f ||
                    recordedScores.containsKey("lab_end_sem") ||
                    recordedScores.containsKey("end_sem")
                (if (!labIntEntered) internalMax else 0f) + (if (!labEndEntered) endSemMax else 0f)
            } else {
                (if (!hasComponentScore("mid_sem", course.midSem)) legacyConfig.midSemMax.coerceAtLeast(0).toFloat() else 0f) +
                    (if (!hasComponentScore("quiz_1", course.quiz1)) legacyConfig.quiz1Max.coerceAtLeast(0).toFloat() else 0f) +
                    (if (!hasComponentScore("quiz_2", course.quiz2)) legacyConfig.quiz2Max.coerceAtLeast(0).toFloat() else 0f) +
                    (if (!hasComponentScore("assignment", course.assignment)) legacyConfig.assignmentMax.coerceAtLeast(0).toFloat() else 0f) +
                    (if (!hasComponentScore("end_sem", course.endSem)) endSemMax else 0f)
            }
            kotlin.math.round((rawRem / totalSchemeMax) * 100f).toInt()
        } else {
            val rawRem = activeComponents.sumOf { comp ->
                val max = comp.maxMarks.coerceAtLeast(0.0)
                if (!hasComponentScore(comp.id, course.scoreForComponent(comp.id))) max else 0.0
            }.toFloat()
            kotlin.math.round((rawRem / totalSchemeMax) * 100f).toInt()
        }

        val canComputeEndSem = endSemMax > 0f && !hasEndSemEntered && allInternalsEntered && !isAuditOrPassFail && !effectiveRelative
        val endSemRequiredByGrade = if (canComputeEndSem) {
            targetGrades.associateWith { grade ->
                computeMinEndSemMarksNeeded(
                    internalEarned = internalEarned,
                    endSemMax = endSemMax,
                    totalCap = totalSchemeMax,
                    targetCutoff = cutoffForGrade(grade, cutoffs)
                )
            }
        } else {
            emptyMap()
        }

        val matrix = targetGrades.associateWith { grade ->
            if (canComputeEndSem) {
                val neededEndSem = endSemRequiredByGrade[grade]
                when {
                    neededEndSem == null -> "Maxed"
                    neededEndSem <= 0 -> "Secured"
                    else -> "$neededEndSem/${formatMark(endSemMax)}"
                }
            } else {
                val cutoff = cutoffForGrade(grade, cutoffs)
                val needed = cutoff - roundedTotal
                when {
                    needed <= 0 -> "Secured"
                    isFinalized -> "Missed"
                    needed > remainingMax -> "Maxed"
                    else -> "+$needed"
                }
            }
        }

        val aPlusNeeded = cutoffForGrade(GradeLetter.A_PLUS, cutoffs) - roundedTotal
        val aPlusHelper = when {
            isAuditOrPassFail -> "Audit / Pass-Fail course"
            effectiveRelative -> "Relative grading active (${resolvedGrade.label})"
            isFinalized -> "Final grade: ${resolvedGrade.label} ($roundedTotal%)"
            canComputeEndSem -> {
                val neededEndSem = endSemRequiredByGrade[GradeLetter.A_PLUS]
                when {
                    neededEndSem == null -> "Not reachable for A+"
                    neededEndSem <= 0 -> "Target already met in End-Sem"
                    else -> "Need $neededEndSem/${formatMark(endSemMax)} in End-Sem for A+"
                }
            }
            !hasAnyComponentEntered -> ""
            endSemMax > 0f && !allInternalsEntered -> ""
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
            targetMatrix = matrix,
            allInternalsEntered = allInternalsEntered,
            hasEndSemEntered = hasEndSemEntered,
            hasAnyComponentEntered = hasAnyComponentEntered,
            isAuditOrPassFail = isAuditOrPassFail,
            endSemRequiredByGrade = endSemRequiredByGrade,
            remainingMaxPercent = remainingMax
        )
    }

    /**
     * Computes the minimum integer End-Sem marks needed in `0..endSemMax` so that
     * `roundUniversityScore(((internalEarned + endSem) / totalCap) * 100f) >= targetCutoff`.
     * Returns `null` if the target grade is not reachable.
     */
    fun computeMinEndSemMarksNeeded(
        internalEarned: Float,
        endSemMax: Float,
        totalCap: Float,
        targetCutoff: Int
    ): Int? {
        if (endSemMax <= 0f || totalCap <= 0f) return null
        val maxMarks = endSemMax.toInt()
        for (marks in 0..maxMarks) {
            val pct = (((internalEarned + marks) / totalCap) * 100f).coerceIn(0f, 100f)
            if (roundUniversityScore(pct) >= targetCutoff) {
                return marks
            }
        }
        return null
    }

    /**
     * Determines whether a course has an explicit mark, override, manual grade, what-if grade,
     * or recorded score entry (including explicit 0 scores saved in `customScoresJson`).
     * Unmarked courses return false so they are excluded from SGPA/CGPA credit denominators.
     */
    internal fun isCourseMarkedForGpa(
        course: CourseEntity,
        summary: CourseScoreSummary,
        whatIfOverride: GradeLetter? = null,
        activeComponentIds: Set<String>? = null
    ): Boolean {
        if (whatIfOverride != null) return true
        if (!course.customGradeOverride.isNullOrBlank()) return true
        if (!course.manualGrade.isNullOrBlank()) return true
        if (summary.hasAnyComponentEntered) return true
        val recordedScores = course.parseCustomScores()
        if (recordedScores.isNotEmpty()) {
            return activeComponentIds == null || recordedScores.keys.any { it in activeComponentIds }
        }
        return false
    }

    fun computeSgpa(
        courses: List<CourseEntity>,
        cutoffs: GradeCutoffs,
        whatIfOverrides: Map<Long, GradeLetter> = emptyMap(),
        courseConfigs: Map<Long, CourseGradingConfig> = emptyMap(),
        theoryComponents: List<AssessmentComponent> = MarkingSchemeDefaults.DEFAULT_THEORY_COMPONENTS,
        labComponents: List<AssessmentComponent> = MarkingSchemeDefaults.DEFAULT_LAB_COMPONENTS
    ): Double {
        val eligibleCourses = courses.filter { !it.isAudit && courseConfigs[it.id]?.isAuditOrPassFail != true }
        val gradedEntries = eligibleCourses.mapNotNull { course ->
            val summary = summarizeCourseScore(
                course = course,
                cutoffs = cutoffs,
                gradingConfig = courseConfigs[course.id],
                theoryComponents = theoryComponents,
                labComponents = labComponents
            )
            val override = whatIfOverrides[course.id]
            val compIds = course.resolvedComponents(theoryComponents, labComponents).mapTo(HashSet()) { it.id }
            if (!isCourseMarkedForGpa(course, summary, override, compIds)) {
                null
            } else {
                course to (override ?: summary.resolvedGrade)
            }
        }
        val totalCredits = gradedEntries.sumOf { (course, _) -> course.credits.coerceAtLeast(0.0) }
        if (totalCredits <= 0.0) return 0.0
        val weightedSum = gradedEntries.sumOf { (course, grade) ->
            grade.points.toDouble() * course.credits.coerceAtLeast(0.0)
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
            val eligibleCourses = semCourses.filter { !it.isAudit && courseConfigs[it.id]?.isAuditOrPassFail != true }
            val overrides = if (semester.id == activeSemesterId) whatIfOverrides else emptyMap()
            val gradedEntries = eligibleCourses.mapNotNull { course ->
                val summary = summarizeCourseScore(
                    course = course,
                    cutoffs = cutoffs,
                    gradingConfig = courseConfigs[course.id],
                    theoryComponents = theoryComponents,
                    labComponents = labComponents
                )
                val override = overrides[course.id]
                val compIds = course.resolvedComponents(theoryComponents, labComponents).mapTo(HashSet()) { it.id }
                if (!isCourseMarkedForGpa(course, summary, override, compIds)) {
                    null
                } else {
                    course to (override ?: summary.resolvedGrade)
                }
            }
            val semCredits = gradedEntries.sumOf { (course, _) -> course.credits.coerceAtLeast(0.0) }
            val semWeighted = gradedEntries.sumOf { (course, grade) ->
                grade.points.toDouble() * course.credits.coerceAtLeast(0.0)
            }
            val sgpa = if (semCredits <= 0.0) 0.0 else semWeighted / semCredits
            if (semCredits > 0.0) {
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
     * Computes exact accumulated grade points and completed credits across graded/completed courses,
     * matching [computeSemesterTrajectory]'s inclusion rules.
     */
    fun computeEarnedPointsAndCredits(
        semesters: List<SemesterEntity>,
        allCourses: List<CourseEntity>,
        cutoffs: GradeCutoffs,
        activeSemesterId: Long = -1L,
        whatIfOverrides: Map<Long, GradeLetter> = emptyMap(),
        courseConfigs: Map<Long, CourseGradingConfig> = emptyMap(),
        theoryComponents: List<AssessmentComponent> = MarkingSchemeDefaults.DEFAULT_THEORY_COMPONENTS,
        labComponents: List<AssessmentComponent> = MarkingSchemeDefaults.DEFAULT_LAB_COMPONENTS
    ): Pair<Double, Double> {
        var earnedPoints = 0.0
        var completedCredits = 0.0
        for (semester in semesters) {
            val semCourses = allCourses.filter { it.semesterId == semester.id }
            val eligibleCourses = semCourses.filter { !it.isAudit && courseConfigs[it.id]?.isAuditOrPassFail != true }
            val overrides = if (semester.id == activeSemesterId) whatIfOverrides else emptyMap()
            for (course in eligibleCourses) {
                val summary = summarizeCourseScore(
                    course = course,
                    cutoffs = cutoffs,
                    gradingConfig = courseConfigs[course.id],
                    theoryComponents = theoryComponents,
                    labComponents = labComponents
                )
                val override = overrides[course.id]
                val compIds = course.resolvedComponents(theoryComponents, labComponents).mapTo(HashSet()) { it.id }
                if (!isCourseMarkedForGpa(course, summary, override, compIds)) continue
                val safeCredits = course.credits.coerceAtLeast(0.0)
                if (safeCredits <= 0.0) continue
                val grade = override ?: summary.resolvedGrade
                earnedPoints += grade.points.toDouble() * safeCredits
                completedCredits += safeCredits
            }
        }
        return earnedPoints to completedCredits
    }

    /**
     * Computes the maximum reachable CGPA if the student scores a perfect 10.0 SGPA over [nextCredits].
     * Defaults safely to 10.0 when completedCredits + nextCredits == 0.
     */
    fun computeMaxReachableCgpa(
        earnedGradePoints: Double,
        completedCredits: Double,
        nextCredits: Double
    ): Double {
        val safeCompleted = completedCredits.coerceAtLeast(0.0)
        val safeNext = nextCredits.coerceAtLeast(0.0)
        val totalCredits = safeCompleted + safeNext
        if (totalCredits <= 0.0) return 10.0
        return ((earnedGradePoints.coerceAtLeast(0.0) + 10.0 * safeNext) / totalCredits).coerceIn(0.0, 10.0)
    }

    /**
     * Floors a CGPA value to 2 decimal places so the Target CGPA slider maximum never yields
     * a required SGPA greater than 10.00.
     */
    fun floorCgpaToTwoDecimals(cgpa: Double): Double {
        if (!cgpa.isFinite()) return 10.0
        return (kotlin.math.floor((cgpa + 1e-12) * 100.0) / 100.0).coerceIn(0.0, 10.0)
    }

    /**
     * Computes the SGPA required in the next [nextCredits] to achieve [targetCgpa]
     * from exact [earnedGradePoints], clamped cleanly to `0.00..10.00`.
     * Returns null when [nextCredits] <= 0.
     */
    fun computeClampedRequiredNextSgpa(
        earnedGradePoints: Double,
        completedCredits: Double,
        targetCgpa: Double,
        nextCredits: Double
    ): Double? {
        if (nextCredits <= 0.0) return null
        val safeCompleted = completedCredits.coerceAtLeast(0.0)
        val required = ((targetCgpa * (safeCompleted + nextCredits)) - earnedGradePoints.coerceAtLeast(0.0)) / nextCredits
        return required.coerceIn(0.0, 10.0)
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
        weekendDaySwaps: Map<Long, String> = emptyMap(),
        oneOffClasses: List<OneOffClassEntity> = emptyList()
    ): List<CourseLeaveImpact> {
        if (courses.isEmpty() || endDate.isBefore(startDate)) return emptyList()
        val logsByCourse = logs.groupBy { it.courseId }
        val logsById = logs.associateBy { it.id }
        val cancelledByCourseDay = logs
            .filter { AttendanceStatus.normalize(it.status) == AttendanceStatus.CANCELLED && !it.isManualEntry }
            .groupBy { it.courseId to it.dateEpochDay }
            .mapValues { (_, list) -> list.size }
        val oneOffsByDay = oneOffClasses.groupBy { it.dateEpochDay }
        val missedByCourse = mutableMapOf<Long, Int>()

        var cursor = startDate
        var safetyDays = 0
        while (!cursor.isAfter(endDate) && safetyDays < 90) {
            val epochDay = cursor.toEpochDay()
            val withinSem = (semesterStartEpochDay == null || epochDay >= semesterStartEpochDay) &&
                (semesterEndEpochDay == null || epochDay <= semesterEndEpochDay)
            if (withinSem && epochDay !in holidayEpochDays) {
                val dow = weekendDaySwaps.effectiveDayOfWeek(epochDay).value
                val dayScheduledByCourse = mutableMapOf<Long, Int>()
                if (!examDates.isExamEpochDay(epochDay)) {
                    schedules.filter { it.dayOfWeek == dow }.forEach { slot ->
                        dayScheduledByCourse[slot.courseId] =
                            (dayScheduledByCourse[slot.courseId] ?: 0) + slot.weight.coerceAtLeast(1)
                    }
                }
                for ((courseId, scheduledCount) in dayScheduledByCourse) {
                    val cancelledCount = cancelledByCourseDay[courseId to epochDay] ?: 0
                    val effective = (scheduledCount - cancelledCount).coerceAtLeast(0)
                    if (effective > 0) {
                        missedByCourse[courseId] = (missedByCourse[courseId] ?: 0) + effective
                    }
                }
                // Count scheduled extra (one-off) classes unless already marked CANCELLED
                oneOffsByDay[epochDay].orEmpty().forEach { extra ->
                    val linkedStatus = extra.attendanceLogId?.let { id -> logsById[id]?.status }
                        ?.let(AttendanceStatus::normalize)
                    if (linkedStatus != AttendanceStatus.CANCELLED) {
                        missedByCourse[extra.courseId] = (missedByCourse[extra.courseId] ?: 0) + 1
                    }
                }
            }
            cursor = cursor.plusDays(1)
            safetyDays++
        }

        return courses.mapNotNull { course ->
            val missed = missedByCourse[course.id] ?: 0
            if (missed <= 0) return@mapNotNull null
            val courseTarget = resolveAttendanceTarget(course, thresholdPercent)
            val before = computeAttendanceStats(
                logs = logsByCourse[course.id].orEmpty(),
                thresholdPercent = courseTarget,
                initialAttended = course.initialAttended,
                initialTotal = course.initialTotal
            )
            val afterTotal = before.totalCounted + missed
            val afterPct = if (afterTotal == 0) 0.0 else (before.present * 100.0) / afterTotal
            val drops = afterTotal > 0 && !meetsAttendanceTarget(before.present, afterTotal, courseTarget)
            val neededAfter = if (drops) {
                computeClassesNeeded(before.present, afterTotal, courseTarget)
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

    fun computeWhatIfScoreTarget(
        earnedMarks: Float,
        completedWeightMax: Float,
        remainingWeightMax: Float,
        targetOverallPercent: Float
    ): WhatIfScoreTargetResult {
        val safeEarned = earnedMarks.coerceAtLeast(0f)
        val safeCompleted = completedWeightMax.coerceAtLeast(0f)
        val safeRemaining = remainingWeightMax.coerceIn(0f, (100f - safeCompleted).coerceAtLeast(0f))
        val rawTotalCap = safeCompleted + safeRemaining
        val totalCap = rawTotalCap.coerceAtLeast(1f)
        val targetTotalMarks = (targetOverallPercent.coerceIn(0f, 100f) / 100f) * totalCap
        val needed = (targetTotalMarks - safeEarned).coerceAtLeast(0f)
        val maxPossible = if (rawTotalCap > 0f) {
            (((safeEarned + safeRemaining) / totalCap) * 100f).coerceIn(0f, 100f)
        } else {
            0f
        }
        val alreadySecured = rawTotalCap > 0f && needed <= 0.001f
        val achievable = safeRemaining > 0f && needed <= safeRemaining + 0.001f
        val reqPct = if (safeRemaining > 0f) (needed / safeRemaining) * 100f else 0f
        return WhatIfScoreTargetResult(
            requiredMarksOnRemaining = needed,
            requiredPercentOnRemaining = reqPct,
            maxPossiblePercent = maxPossible,
            isAchievable = alreadySecured || achievable,
            isAlreadySecured = alreadySecured
        )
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

    data class AttendanceBaselineValidation(
        val attended: Int,
        val total: Int,
        val isValid: Boolean,
        val errorMessage: String? = null
    )

    fun validateAttendanceBaseline(
        attendedRaw: String,
        totalRaw: String
    ): AttendanceBaselineValidation {
        val trimmedAtt = attendedRaw.trim()
        val trimmedTot = totalRaw.trim()
        val att = if (trimmedAtt.isEmpty()) 0 else trimmedAtt.toIntOrNull()
        val tot = if (trimmedTot.isEmpty()) 0 else trimmedTot.toIntOrNull()
        if (att == null || tot == null) {
            return AttendanceBaselineValidation(
                attended = 0,
                total = 0,
                isValid = false,
                errorMessage = "Enter whole numbers only"
            )
        }
        if (att < 0 || tot < 0) {
            return AttendanceBaselineValidation(
                attended = att,
                total = tot,
                isValid = false,
                errorMessage = "Values cannot be negative"
            )
        }
        if (att > tot) {
            return AttendanceBaselineValidation(
                attended = att,
                total = tot,
                isValid = false,
                errorMessage = "Attended cannot exceed Total"
            )
        }
        return AttendanceBaselineValidation(
            attended = att,
            total = tot,
            isValid = true,
            errorMessage = null
        )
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
