package com.unideck.app.domain

import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.HolidayEntity
import com.unideck.app.data.local.OneOffClassEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.isDateWithinSemester
import com.unideck.app.data.local.splitByWeight
import com.unideck.app.data.prefs.UserPreferences
import java.time.LocalDate

enum class SkipTomorrowSuppressReason {
    NONE,
    NO_ACTIVE_SEMESTER,
    OUTSIDE_SEMESTER,
    HOLIDAY,
    NO_CLASSES,
    ALL_CANCELLED
}

data class SkipTomorrowCourseRisk(
    val course: CourseEntity,
    val displayLabel: String,
    val tomorrowClassCount: Int,
    val currentPercent: Double,
    val projectedPercent: Double,
    val targetPercent: Int,
    val dropsBelowTarget: Boolean
)

data class SkipTomorrowEvaluation(
    val targetDate: LocalDate,
    val suppressReason: SkipTomorrowSuppressReason,
    val totalScheduledClasses: Int,
    val courseRisks: List<SkipTomorrowCourseRisk>
) {
    val atRiskCourses: List<SkipTomorrowCourseRisk>
        get() = courseRisks.filter { it.dropsBelowTarget }

    val shouldNotify: Boolean
        get() = suppressReason == SkipTomorrowSuppressReason.NONE && atRiskCourses.isNotEmpty()
}

/**
 * Pure-Kotlin evaluator for the "Skip tomorrow?" evening alert and inline Today screen forecast.
 * Strictly evaluates tomorrow against the provided real active semester only.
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
        today: LocalDate = LocalDate.now()
    ): SkipTomorrowEvaluation {
        val tomorrow = today.plusDays(1)
        val tomorrowEpoch = tomorrow.toEpochDay()

        if (activeSemester == null) {
            return SkipTomorrowEvaluation(
                targetDate = tomorrow,
                suppressReason = SkipTomorrowSuppressReason.NO_ACTIVE_SEMESTER,
                totalScheduledClasses = 0,
                courseRisks = emptyList()
            )
        }

        if (!activeSemester.isDateWithinSemester(tomorrowEpoch)) {
            return SkipTomorrowEvaluation(
                targetDate = tomorrow,
                suppressReason = SkipTomorrowSuppressReason.OUTSIDE_SEMESTER,
                totalScheduledClasses = 0,
                courseRisks = emptyList()
            )
        }

        val isHoliday = holidays.any { it.semesterId == activeSemester.id && it.dateEpochDay == tomorrowEpoch }
        if (isHoliday) {
            return SkipTomorrowEvaluation(
                targetDate = tomorrow,
                suppressReason = SkipTomorrowSuppressReason.HOLIDAY,
                totalScheduledClasses = 0,
                courseRisks = emptyList()
            )
        }

        val coursesById = courses.filter { it.semesterId == activeSemester.id }.associateBy { it.id }
        val effectiveDow = preferences.effectiveDayOfWeek(tomorrowEpoch).value

        // Count scheduled units per course (recurring split by weight + one-off classes).
        val scheduledCounts = LinkedHashMap<Long, Int>()
        val recurringTomorrow = schedules.filter {
            it.semesterId == activeSemester.id &&
                it.dayOfWeek == effectiveDow &&
                it.courseId in coursesById
        }
        recurringTomorrow.forEach { slot ->
            val parts = slot.splitByWeight().size.coerceAtLeast(1)
            scheduledCounts[slot.courseId] = (scheduledCounts[slot.courseId] ?: 0) + parts
        }

        val oneOffsTomorrow = oneOffClasses.filter {
            it.semesterId == activeSemester.id &&
                it.dateEpochDay == tomorrowEpoch &&
                it.courseId in coursesById
        }
        oneOffsTomorrow.forEach { extra ->
            scheduledCounts[extra.courseId] = (scheduledCounts[extra.courseId] ?: 0) + 1
        }

        val totalScheduled = scheduledCounts.values.sum()
        if (totalScheduled == 0) {
            return SkipTomorrowEvaluation(
                targetDate = tomorrow,
                suppressReason = SkipTomorrowSuppressReason.NO_CLASSES,
                totalScheduledClasses = 0,
                courseRisks = emptyList()
            )
        }

        // Subtract any classes on tomorrow already marked CANCELLED.
        val tomorrowLogs = allLogs.filter { it.dateEpochDay == tomorrowEpoch && it.courseId in coursesById }
        val cancelledCounts = HashMap<Long, Int>()
        tomorrowLogs.forEach { log ->
            if (AttendanceStatus.normalize(log.status) == AttendanceStatus.CANCELLED) {
                cancelledCounts[log.courseId] = (cancelledCounts[log.courseId] ?: 0) + 1
            }
        }

        val effectiveCounts = LinkedHashMap<Long, Int>()
        scheduledCounts.forEach { (courseId, count) ->
            val remaining = (count - (cancelledCounts[courseId] ?: 0)).coerceAtLeast(0)
            if (remaining > 0) {
                effectiveCounts[courseId] = remaining
            }
        }

        val totalRemaining = effectiveCounts.values.sum()
        if (totalRemaining == 0) {
            return SkipTomorrowEvaluation(
                targetDate = tomorrow,
                suppressReason = SkipTomorrowSuppressReason.ALL_CANCELLED,
                totalScheduledClasses = totalScheduled,
                courseRisks = emptyList()
            )
        }

        val logsByCourse = allLogs.groupBy { it.courseId }
        val targetPercent = preferences.minAttendanceThreshold
        val risks = effectiveCounts.mapNotNull { (courseId, missCount) ->
            val course = coursesById[courseId] ?: return@mapNotNull null
            val stats = AcademicCalculator.computeAttendanceStats(
                logs = logsByCourse[courseId].orEmpty(),
                thresholdPercent = targetPercent,
                initialAttended = course.initialAttended,
                initialTotal = course.initialTotal
            )
            val projected = AcademicCalculator.projectAttendance(
                present = stats.present,
                total = stats.totalCounted,
                deltaClasses = -missCount
            )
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
                targetPercent = targetPercent,
                dropsBelowTarget = projected < targetPercent.toDouble()
            )
        }

        return SkipTomorrowEvaluation(
            targetDate = tomorrow,
            suppressReason = SkipTomorrowSuppressReason.NONE,
            totalScheduledClasses = totalRemaining,
            courseRisks = risks
        )
    }
}
