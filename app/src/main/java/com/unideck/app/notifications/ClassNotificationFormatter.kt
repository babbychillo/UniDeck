package com.unideck.app.notifications

import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ComponentType
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.AttendanceStats
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.domain.SubjectNameFormatter

data class FormattedClassNotification(
    val subText: String,
    val title: String,
    val contentText: String,
    val bigText: String
)

/**
 * Pure-Kotlin formatter for UniDeck's class attendance notifications.
 * Reuses [SubjectNameFormatter.resolveDisplayShortName] and [PercentageFormatter]
 * so notifications stay single-line, scannable, and consistent with dashboard cards.
 */
object ClassNotificationFormatter {

    fun componentShortLabel(component: String): String = when (component.uppercase()) {
        ComponentType.LECTURE -> "Lec"
        ComponentType.TUTORIAL -> "Tut"
        ComponentType.LAB -> "Lab"
        else -> component.trim().lowercase().replaceFirstChar { it.uppercase() }
    }

    fun formatPercentCompact(percentage: Double): String {
        val raw = PercentageFormatter.formatDecimalValue(percentage, 1)
        return "${raw.removeSuffix(".0")}%"
    }

    fun formatSubText(
        startTime: Int,
        use24Hour: Boolean,
        fallbackTimeWindow: String,
        room: String?
    ): String {
        val startStr = if (startTime >= 0) {
            AcademicCalculator.formatMinutes(startTime, use24Hour)
        } else {
            fallbackTimeWindow.substringBefore("–").substringBefore("-").trim()
        }
        val cleanRoom = room?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals("Room TBA", ignoreCase = true)
        }
        return buildString {
            if (startStr.isNotEmpty()) append(startStr)
            if (cleanRoom != null) {
                if (isNotEmpty()) append(" • ")
                append(cleanRoom)
            }
        }.ifEmpty { "Class" }
    }

    fun formatShortTitle(
        shortName: String?,
        courseName: String,
        courseCode: String,
        component: String
    ): String {
        val base = SubjectNameFormatter.resolveDisplayShortName(
            shortName = shortName,
            courseName = courseName,
            fallbackCode = courseCode
        ).ifBlank { courseName.trim().ifBlank { "Upcoming Class" } }

        val shortComp = componentShortLabel(component)
        if (component.equals(ComponentType.LECTURE, ignoreCase = true)) {
            return base
        }
        if (shortComp.isBlank()) return base
        val alreadyHasComp = Regex("""\b${Regex.escape(shortComp)}\b""", RegexOption.IGNORE_CASE)
            .containsMatchIn(base)
        return if (alreadyHasComp) base else "$base $shortComp"
    }

    fun formatStatusLine(
        stats: AttendanceStats,
        targetPercent: Int
    ): String {
        if (stats.totalCounted <= 0) {
            return "First class • Tap to mark"
        }
        val pctText = formatPercentCompact(stats.percentage)
        return when {
            stats.safeBunks > 0 -> "$pctText • Can miss ${stats.safeBunks}"
            stats.percentage >= targetPercent.toDouble() -> "$pctText • 0 safe skips left"
            stats.classesNeeded > 0 -> "$pctText • Attend next ${stats.classesNeeded}"
            else -> "$pctText • Target $targetPercent%"
        }
    }

    fun formatMarkedSummary(
        status: String,
        stats: AttendanceStats,
        targetPercent: Int
    ): String {
        val actionLabel = when (AttendanceStatus.normalize(status)) {
            AttendanceStatus.PRESENT -> "Marked Present"
            AttendanceStatus.ABSENT -> "Marked Absent"
            AttendanceStatus.CANCELLED -> "Marked Cancelled"
            else -> "Marked"
        }
        if (stats.totalCounted <= 0) {
            return "$actionLabel • No counted classes yet"
        }
        val pctText = formatPercentCompact(stats.percentage)
        val detail = when {
            stats.safeBunks > 0 -> "Can miss ${stats.safeBunks}"
            stats.percentage >= targetPercent.toDouble() -> "0 safe skips left"
            stats.classesNeeded > 0 -> "Attend next ${stats.classesNeeded}"
            else -> "Target $targetPercent%"
        }
        return "$actionLabel • $pctText ($detail)"
    }

    fun buildNotificationContent(
        shortName: String?,
        courseName: String,
        courseCode: String,
        component: String,
        professor: String?,
        startTime: Int,
        use24Hour: Boolean,
        timeWindow: String,
        room: String?,
        stats: AttendanceStats,
        targetPercent: Int
    ): FormattedClassNotification {
        val subText = formatSubText(
            startTime = startTime,
            use24Hour = use24Hour,
            fallbackTimeWindow = timeWindow,
            room = room
        )
        val title = formatShortTitle(
            shortName = shortName,
            courseName = courseName,
            courseCode = courseCode,
            component = component
        )
        val contentText = formatStatusLine(stats = stats, targetPercent = targetPercent)

        val cleanCourse = courseName.trim().ifBlank { title }
        val compFull = when (component.uppercase()) {
            ComponentType.LECTURE -> "Lecture"
            ComponentType.TUTORIAL -> "Tutorial"
            ComponentType.LAB -> "Lab"
            else -> componentShortLabel(component)
        }
        val cleanProfessor = professor?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals("Instructor TBA", ignoreCase = true)
        }
        val expandedDetails = buildString {
            append(cleanCourse)
            if (compFull.isNotBlank()) append(" • $compFull")
            if (cleanProfessor != null) append(" by $cleanProfessor")
            if (timeWindow.isNotBlank()) append(" ($timeWindow)")
        }
        val bigText = "$contentText\n$expandedDetails"

        return FormattedClassNotification(
            subText = subText,
            title = title,
            contentText = contentText,
            bigText = bigText
        )
    }
}
