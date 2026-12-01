package com.unideck.app.domain

import androidx.compose.runtime.Immutable
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.ui.components.DailyTimelineItem
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

enum class PipMood {
    THRIVING,
    ALERT,
    IDLE
}

enum class PipInsightKind {
    SKIP_BUFFER,
    NEXT_CLASS,
    STREAK;

    fun next(): PipInsightKind = when (this) {
        SKIP_BUFFER -> NEXT_CLASS
        NEXT_CLASS -> STREAK
        STREAK -> SKIP_BUFFER
    }
}

@Immutable
data class PipCompanionState(
    val mood: PipMood,
    val headline: String,
    val bufferInsight: String,
    val nextClassInsight: String,
    val streakInsight: String,
    val currentStreak: Int,
    val isStreakMilestone: Boolean,
    val isTargetMilestone: Boolean,
    val overallPercentage: Double,
    val thresholdPercent: Int,
    val safeBunks: Int,
    val classesNeeded: Int
) {
    fun insightFor(kind: PipInsightKind): String = when (kind) {
        PipInsightKind.SKIP_BUFFER -> bufferInsight
        PipInsightKind.NEXT_CLASS -> nextClassInsight
        PipInsightKind.STREAK -> streakInsight
    }
}

fun computePipCompanionState(
    overallStats: AttendanceStats,
    thresholdPercent: Int,
    allLogs: List<AttendanceLogEntity>,
    timelineItems: List<DailyTimelineItem>,
    use24Hour: Boolean,
    lowCoursesCount: Int = 0,
    selectedDate: LocalDate = LocalDate.now(),
    today: LocalDate = LocalDate.now(),
    nowMinutes: Int = LocalTime.now().let { it.hour * 60 + it.minute },
    isHoliday: Boolean = false,
    isExamDay: Boolean = false
): PipCompanionState {
    val currentStreak = AcademicCalculator.computeCurrentStreak(allLogs)
    val isStreakMilestone = currentStreak >= 3 && (currentStreak == 3 || currentStreak % 5 == 0)
    val isTargetMilestone = overallStats.totalCounted > 0 &&
        overallStats.health == AttendanceHealth.SAFE &&
        overallStats.percentage >= thresholdPercent + 5.0

    val isToday = selectedDate == today
    val allTodayDone = isToday && timelineItems.isNotEmpty() &&
        timelineItems.all { it.activeStatus != null || nowMinutes > it.endTime }

    val mood = when {
        overallStats.totalCounted == 0 -> PipMood.IDLE
        overallStats.health == AttendanceHealth.DANGER ||
            overallStats.health == AttendanceHealth.MARGIN -> PipMood.ALERT
        isHoliday || isExamDay -> PipMood.IDLE
        overallStats.health == AttendanceHealth.SAFE -> PipMood.THRIVING
        else -> PipMood.IDLE
    }

    val bufferInsight = when {
        overallStats.totalCounted == 0 -> "Log classes to see skip buffer"
        overallStats.percentage < thresholdPercent -> {
            val n = overallStats.classesNeeded
            "Attend next $n to stay >= $thresholdPercent%"
        }
        overallStats.safeBunks == 0 -> "On the edge — don't miss next"
        else -> {
            val b = overallStats.safeBunks
            "Buffer: +$b ${if (b == 1) "class" else "classes"}"
        }
    }

    val nextClassInsight = computeNextClassInsight(
        timelineItems = timelineItems,
        use24Hour = use24Hour,
        isToday = isToday,
        nowMinutes = nowMinutes,
        isHoliday = isHoliday,
        isExamDay = isExamDay
    )

    val streakInsight = when {
        currentStreak <= 0 -> "Streak: 0 classes — start today"
        currentStreak == 1 -> "Streak: 1 class attended"
        else -> "Streak: $currentStreak classes in a row"
    }

    val formattedPct = String.format(Locale.getDefault(), "%.0f%%", overallStats.percentage)
    val headline = when {
        isHoliday -> "Holiday — take a breather"
        isExamDay -> "Exam day — stay focused"
        mood == PipMood.ALERT && overallStats.percentage < thresholdPercent ->
            "Below $thresholdPercent% target ($formattedPct)"
        mood == PipMood.ALERT ->
            if (lowCoursesCount > 0) {
                "$lowCoursesCount ${if (lowCoursesCount == 1) "course" else "courses"} near $thresholdPercent%"
            } else {
                "Close to $thresholdPercent% target ($formattedPct)"
            }
        allTodayDone -> "All done for today"
        mood == PipMood.THRIVING -> "Thriving at $formattedPct"
        isToday && timelineItems.isEmpty() -> "All done for today"
        else -> "Ready to track"
    }

    return PipCompanionState(
        mood = mood,
        headline = headline,
        bufferInsight = bufferInsight,
        nextClassInsight = nextClassInsight,
        streakInsight = streakInsight,
        currentStreak = currentStreak,
        isStreakMilestone = isStreakMilestone,
        isTargetMilestone = isTargetMilestone,
        overallPercentage = overallStats.percentage,
        thresholdPercent = thresholdPercent,
        safeBunks = overallStats.safeBunks,
        classesNeeded = overallStats.classesNeeded
    )
}

private fun computeNextClassInsight(
    timelineItems: List<DailyTimelineItem>,
    use24Hour: Boolean,
    isToday: Boolean,
    nowMinutes: Int,
    isHoliday: Boolean,
    isExamDay: Boolean
): String {
    if (isHoliday) return "No classes — holiday"
    if (isExamDay) return "Exam schedule active"
    if (timelineItems.isEmpty()) {
        return if (isToday) "All done for today" else "No classes scheduled"
    }

    if (!isToday) {
        val first = timelineItems.minByOrNull { it.startTime } ?: return "No classes scheduled"
        val startStr = AcademicCalculator.formatMinutes(first.startTime, use24Hour)
        return "First: ${first.course.code} at $startStr"
    }

    val ongoing = timelineItems.firstOrNull {
        it.activeStatus == null && nowMinutes in it.startTime until it.endTime
    }
    if (ongoing != null) {
        val endStr = AcademicCalculator.formatMinutes(ongoing.endTime, use24Hour)
        return "Live: ${ongoing.course.code} until $endStr"
    }

    val upcoming = timelineItems
        .filter { it.activeStatus == null && it.startTime > nowMinutes }
        .minByOrNull { it.startTime }

    if (upcoming != null) {
        val diff = upcoming.startTime - nowMinutes
        val countdown = if (diff >= 60) {
            val h = diff / 60
            val m = diff % 60
            if (m == 0) "${h}h" else "${h}h ${m}m"
        } else {
            "${diff}m"
        }
        val startStr = AcademicCalculator.formatMinutes(upcoming.startTime, use24Hour)
        return "Next: ${upcoming.course.code} in $countdown ($startStr)"
    }

    return "All done for today"
}
