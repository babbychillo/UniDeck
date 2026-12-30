package com.unideck.app.domain

import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.HolidayEntity
import com.unideck.app.data.local.OneOffClassEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.containsEpochDay
import com.unideck.app.data.local.isDateWithinSemester
import com.unideck.app.data.local.resolveAttendanceTarget
import com.unideck.app.data.local.splitByWeight
import com.unideck.app.data.prefs.UserPreferences
import java.time.LocalDate

enum class SkipTomorrowSuppressReason {
    NONE,
    NO_ACTIVE_SEMESTER,
    OUTSIDE_SEMESTER,
    HOLIDAY,
    EXAM_DAY,
    NO_CLASSES,
    ALL_CANCELLED
}

enum class SkipTomorrowSeverity {
    SAFE,
    TIGHT_BUFFER,
    DANGER
}

data class SkipTomorrowCourseRisk(
    val course: CourseEntity,
    val displayLabel: String,
    val tomorrowClassCount: Int,
    val currentPercent: Double,
    val projectedPercent: Double,
    val deltaPercent: Double,
    val targetPercent: Int,
    val safeSkipsAfter: Int,
    val classesNeededAfter: Int,
    val dropsBelowTarget: Boolean,
    val reachesZeroSafeSkips: Boolean
)

data class SkipTomorrowEvaluation(
    val selectedDate: LocalDate,
    val targetDate: LocalDate,
    val isActualTomorrow: Boolean,
    val suppressReason: SkipTomorrowSuppressReason,
    val totalScheduledClasses: Int,
    val courseRisks: List<SkipTomorrowCourseRisk>,
    val severity: SkipTomorrowSeverity
) {
    val isVisible: Boolean
        get() = suppressReason == SkipTomorrowSuppressReason.NONE && courseRisks.isNotEmpty()

    val atRiskCourses: List<SkipTomorrowCourseRisk>
        get() = courseRisks.filter { it.dropsBelowTarget }

    val tightBufferCourses: List<SkipTomorrowCourseRisk>
        get() = courseRisks.filter { it.reachesZeroSafeSkips }

    val shouldNotify: Boolean
        get() = suppressReason == SkipTomorrowSuppressReason.NONE && atRiskCourses.isNotEmpty()
}

/**
 * Pure-Kotlin evaluator for the "Skip tomorrow?" evening alert and Today screen forecast.
 * Reactively evaluates targetDate = selectedDate.plusDays(1) against activeSemester, timetable,
 * holidays, exam dates, and attendance logs.
 */
object SkipTomorrowEvaluator {

    fun evaluate(
        activeSemester: SemesterEntity?,
        courses: List<CourseEntity>,
        schedules: List<ClassScheduleEntity>,
        oneOffClasses: List<OneOffClassEntity>,
        allLogs: List<AttendanceLogEntity>,
        holidays: List<HolidayEntity>,
        preferences: UserPreferences,
        selectedDate: LocalDate = LocalDate.now(),
        referenceToday: LocalDate = LocalDate.now(),
        examDates: List<ExamDateEntity> = emptyList()
    ): SkipTomorrowEvaluation {
        val selectedEpoch = selectedDate.toEpochDay()
        val tomorrow = selectedDate.plusDays(1)
        val tomorrowEpoch = tomorrow.toEpochDay()
        val isActualTomorrow = selectedDate == referenceToday

        fun suppressed(
            reason: SkipTomorrowSuppressReason,
            totalScheduled: Int = 0
        ) = SkipTomorrowEvaluation(
            selectedDate = selectedDate,
            targetDate = tomorrow,
            isActualTomorrow = isActualTomorrow,
            suppressReason = reason,
            totalScheduledClasses = totalScheduled,
            courseRisks = emptyList(),
            severity = SkipTomorrowSeverity.SAFE
        )

        if (activeSemester == null) {
            return suppressed(SkipTomorrowSuppressReason.NO_ACTIVE_SEMESTER)
        }

        if (!activeSemester.isDateWithinSemester(selectedEpoch) ||
            !activeSemester.isDateWithinSemester(tomorrowEpoch)
        ) {
            return suppressed(SkipTomorrowSuppressReason.OUTSIDE_SEMESTER)
        }

        val isHoliday = holidays.any {
            it.semesterId == activeSemester.id && it.dateEpochDay == tomorrowEpoch
        }
        if (isHoliday) {
            return suppressed(SkipTomorrowSuppressReason.HOLIDAY)
        }

        val coursesById = courses.filter { it.semesterId == activeSemester.id }.associateBy { it.id }
        val isExamDay = examDates.any {
            it.semesterId == activeSemester.id && it.containsEpochDay(tomorrowEpoch)
        }
        val effectiveDow = preferences.effectiveDayOfWeek(tomorrowEpoch).value

        // Count scheduled units per course (recurring split by weight + one-off classes).
        // Regular recurring classes are paused on exam days.
        val scheduledCounts = LinkedHashMap<Long, Int>()
        if (!isExamDay) {
            val recurringTomorrow = schedules.filter {
                it.semesterId == activeSemester.id &&
                    it.dayOfWeek == effectiveDow &&
                    it.courseId in coursesById
            }
            recurringTomorrow.forEach { slot ->
                val parts = slot.splitByWeight().size.coerceAtLeast(1)
                scheduledCounts[slot.courseId] = (scheduledCounts[slot.courseId] ?: 0) + parts
            }
        }

        val oneOffsTomorrow = oneOffClasses.filter {
            it.semesterId == activeSemester.id &&
                it.dateEpochDay == tomorrowEpoch &&
                it.courseId in coursesById &&
                it.attendanceLogId == null
        }
        oneOffsTomorrow.forEach { extra ->
            scheduledCounts[extra.courseId] = (scheduledCounts[extra.courseId] ?: 0) + 1
        }

        val totalScheduled = scheduledCounts.values.sum()
        if (totalScheduled == 0) {
            return suppressed(
                if (isExamDay) SkipTomorrowSuppressReason.EXAM_DAY else SkipTomorrowSuppressReason.NO_CLASSES
            )
        }

        // Subtract any recurring classes on tomorrow already pre-marked (PRESENT, ABSENT, or CANCELLED)
        // so already-recorded sessions are never double-counted.
        val tomorrowLogs = allLogs.filter {
            it.dateEpochDay == tomorrowEpoch && it.courseId in coursesById && !it.isManualEntry
        }
        val excludedCounts = HashMap<Long, Int>()
        var cancelledCountTotal = 0
        tomorrowLogs.forEach { log ->
            excludedCounts[log.courseId] = (excludedCounts[log.courseId] ?: 0) + 1
            if (AttendanceStatus.normalize(log.status) == AttendanceStatus.CANCELLED) {
                cancelledCountTotal++
            }
        }

        val effectiveCounts = LinkedHashMap<Long, Int>()
        scheduledCounts.forEach { (courseId, count) ->
            val remaining = (count - (excludedCounts[courseId] ?: 0)).coerceAtLeast(0)
            if (remaining > 0) {
                effectiveCounts[courseId] = remaining
            }
        }

        val totalRemaining = effectiveCounts.values.sum()
        if (totalRemaining == 0) {
            return suppressed(
                reason = if (cancelledCountTotal > 0) {
                    SkipTomorrowSuppressReason.ALL_CANCELLED
                } else {
                    SkipTomorrowSuppressReason.NO_CLASSES
                },
                totalScheduled = totalScheduled
            )
        }

        val logsByCourse = allLogs.groupBy { it.courseId }
        val globalTargetPercent = preferences.minAttendanceThreshold
        val risks = effectiveCounts.mapNotNull { (courseId, missCount) ->
            val course = coursesById[courseId] ?: return@mapNotNull null
            val targetPercent = resolveAttendanceTarget(course, globalTargetPercent)
            val stats = AcademicCalculator.computeAttendanceStats(
                logs = logsByCourse[courseId].orEmpty(),
                thresholdPercent = targetPercent,
                initialAttended = course.initialAttended,
                initialTotal = course.initialTotal
            )
            val afterTotal = stats.totalCounted + missCount
            val projected = AcademicCalculator.projectAttendance(
                present = stats.present,
                total = stats.totalCounted,
                deltaClasses = -missCount
            )
            val dropsBelow = afterTotal > 0 &&
                !AcademicCalculator.meetsAttendanceTarget(stats.present, afterTotal, targetPercent)
            val safeSkipsAfter = if (afterTotal > 0 && !dropsBelow && targetPercent > 0) {
                AcademicCalculator.computeSafeBunks(stats.present, afterTotal, targetPercent)
            } else {
                0
            }
            val classesNeededAfter = if (dropsBelow) {
                AcademicCalculator.computeClassesNeeded(stats.present, afterTotal, targetPercent)
            } else {
                0
            }
            val reachesZeroSafeSkips = !dropsBelow && safeSkipsAfter == 0

            SkipTomorrowCourseRisk(
                course = course,
                displayLabel = SubjectNameFormatter.resolveDisplayShortName(
                    shortName = course.shortName,
                    courseName = course.name,
                    fallbackCode = course.code
                ),
                tomorrowClassCount = missCount,
                currentPercent = stats.percentage,
                projectedPercent = projected,
                deltaPercent = projected - stats.percentage,
                targetPercent = targetPercent,
                safeSkipsAfter = safeSkipsAfter,
                classesNeededAfter = classesNeededAfter,
                dropsBelowTarget = dropsBelow,
                reachesZeroSafeSkips = reachesZeroSafeSkips
            )
        }.sortedWith(
            compareByDescending<SkipTomorrowCourseRisk> { it.dropsBelowTarget }
                .thenByDescending { it.reachesZeroSafeSkips }
                .thenBy { it.projectedPercent }
        )

        val severity = when {
            risks.any { it.dropsBelowTarget } -> SkipTomorrowSeverity.DANGER
            risks.any { it.reachesZeroSafeSkips } -> SkipTomorrowSeverity.TIGHT_BUFFER
            else -> SkipTomorrowSeverity.SAFE
        }

        return SkipTomorrowEvaluation(
            selectedDate = selectedDate,
            targetDate = tomorrow,
            isActualTomorrow = isActualTomorrow,
            suppressReason = SkipTomorrowSuppressReason.NONE,
            totalScheduledClasses = totalRemaining,
            courseRisks = risks,
            severity = severity
        )
    }
}
