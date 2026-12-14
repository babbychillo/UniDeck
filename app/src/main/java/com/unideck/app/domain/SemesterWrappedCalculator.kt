package com.unideck.app.domain

import androidx.compose.runtime.Immutable
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.formatDateRange
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Immutable
data class BestCourseMetric(
    val courseId: Long,
    val displayName: String,
    val fullName: String,
    val code: String,
    val attended: Int,
    val totalCounted: Int,
    val percentage: Double
) {
    val percentageLabel: String
        get() = PercentageFormatter.formatDecimal(percentage, decimals = 1)
}

@Immutable
data class SemesterWrappedSummary(
    val semesterId: Long,
    val semesterName: String,
    val dateRangeLabel: String,
    val attendedClasses: Int,
    val absentClasses: Int,
    val cancelledClasses: Int,
    val totalCountedClasses: Int,
    val overallPercentage: Double?,
    val bestStreak: Int,
    val mostMissedWeekday: String?,
    val mostMissedWeekdayAbsences: Int,
    val bestCourse: BestCourseMetric?,
    val thresholdPercent: Int,
    val courseCount: Int
) {
    val hasLogs: Boolean
        get() = totalCountedClasses > 0

    val overallPercentageLabel: String
        get() = overallPercentage?.let { PercentageFormatter.formatDecimal(it, decimals = 1) } ?: "--"

    val mostMissedWeekdayLabel: String
        get() = mostMissedWeekday ?: "None yet"

    val bestCourseLabel: String
        get() = bestCourse?.let { "${it.displayName} · ${it.percentageLabel}" } ?: "--"

    val totalSummaryLabel: String
        get() = "$attendedClasses / $totalCountedClasses classes"
}

/**
 * Pure, offline, attendance-only calculator for the Semester Wrapped recap card.
 * Intentionally excludes SGPA, CGPA, end-sem grade estimates, and date-trigger logic.
 */
object SemesterWrappedCalculator {

    fun compute(
        semester: SemesterEntity,
        allCourses: List<CourseEntity>,
        allLogs: List<AttendanceLogEntity>,
        thresholdPercent: Int = 75,
        locale: Locale = Locale.getDefault()
    ): SemesterWrappedSummary {
        val semesterCourses = allCourses.filter { it.semesterId == semester.id }
        val courseIds = semesterCourses.map { it.id }.toSet()
        val semesterLogs = if (courseIds.isEmpty()) {
            emptyList()
        } else {
            allLogs.filter { it.courseId in courseIds }
        }

        val overallStats = AcademicCalculator.computeSemesterAttendanceStats(
            courses = semesterCourses,
            allLogs = semesterLogs,
            thresholdPercent = thresholdPercent
        )

        val bestStreak = computeBestStreak(semesterLogs)
        val (mostMissedWeekday, mostMissedCount) = computeMostMissedWeekday(semesterLogs, locale)
        val bestCourse = computeBestCourse(semesterCourses, semesterLogs, thresholdPercent)

        return SemesterWrappedSummary(
            semesterId = semester.id,
            semesterName = semester.name,
            dateRangeLabel = semester.formatDateRange(),
            attendedClasses = overallStats.present,
            absentClasses = overallStats.absent,
            cancelledClasses = overallStats.cancelled,
            totalCountedClasses = overallStats.totalCounted,
            overallPercentage = if (overallStats.totalCounted > 0) overallStats.percentage else null,
            bestStreak = bestStreak,
            mostMissedWeekday = mostMissedWeekday,
            mostMissedWeekdayAbsences = mostMissedCount,
            bestCourse = bestCourse,
            thresholdPercent = thresholdPercent,
            courseCount = semesterCourses.size
        )
    }

    /**
     * Computes the longest consecutive run of attended classes in chronological order.
     * Cancelled classes are skipped so they neither break nor extend a streak.
     */
    fun computeBestStreak(logs: List<AttendanceLogEntity>): Int {
        if (logs.isEmpty()) return 0
        val counted = logs
            .filter { AttendanceStatus.normalize(it.status) != AttendanceStatus.CANCELLED }
            .sortedWith(
                compareBy<AttendanceLogEntity> { it.dateEpochDay }
                    .thenBy { it.customStartTime ?: Int.MAX_VALUE }
                    .thenBy { it.id }
            )
        var best = 0
        var current = 0
        for (log in counted) {
            if (AttendanceStatus.isAttended(log.status)) {
                current++
                if (current > best) best = current
            } else {
                current = 0
            }
        }
        return best
    }

    /**
     * Finds the weekday with the highest count of ABSENT logs.
     * Ties are broken deterministically by ISO day-of-week order (Monday..Sunday).
     */
    fun computeMostMissedWeekday(
        logs: List<AttendanceLogEntity>,
        locale: Locale = Locale.getDefault()
    ): Pair<String?, Int> {
        val absencesByDay = logs
            .filter { AttendanceStatus.normalize(it.status) == AttendanceStatus.ABSENT }
            .groupingBy { LocalDate.ofEpochDay(it.dateEpochDay).dayOfWeek }
            .eachCount()

        if (absencesByDay.isEmpty()) return null to 0

        val worst = absencesByDay.entries
            .sortedWith(
                compareByDescending<Map.Entry<DayOfWeek, Int>> { it.value }
                    .thenBy { it.key.value }
            )
            .first()

        val label = worst.key.getDisplayName(TextStyle.FULL, locale)
        return label to worst.value
    }

    /**
     * Finds the course with the highest attendance percentage among courses with counted classes.
     * Ties break by highest total counted classes, then display name ascending.
     */
    fun computeBestCourse(
        courses: List<CourseEntity>,
        semesterLogs: List<AttendanceLogEntity>,
        thresholdPercent: Int = 75
    ): BestCourseMetric? {
        if (courses.isEmpty()) return null
        val logsByCourse = semesterLogs.groupBy { it.courseId }

        return courses.mapNotNull { course ->
            val stats = AcademicCalculator.computeAttendanceStats(
                logs = logsByCourse[course.id].orEmpty(),
                thresholdPercent = thresholdPercent,
                initialAttended = course.initialAttended,
                initialTotal = course.initialTotal
            )
            if (stats.totalCounted <= 0) return@mapNotNull null

            val displayName = SubjectNameFormatter.resolveDisplayShortName(
                shortName = course.shortName,
                courseName = course.name,
                fallbackCode = course.code
            ).ifBlank { course.name.ifBlank { "Course" } }

            BestCourseMetric(
                courseId = course.id,
                displayName = displayName,
                fullName = course.name,
                code = course.code,
                attended = stats.present,
                totalCounted = stats.totalCounted,
                percentage = stats.percentage
            )
        }.sortedWith(
            compareByDescending<BestCourseMetric> { it.percentage }
                .thenByDescending { it.totalCounted }
                .thenBy { it.displayName.lowercase(Locale.ROOT) }
        ).firstOrNull()
    }
}
