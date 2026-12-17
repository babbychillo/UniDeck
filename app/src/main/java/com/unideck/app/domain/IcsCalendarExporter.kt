package com.unideck.app.domain

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.OneOffClassEntity
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Generates RFC 5545 `.ics` calendar files for exam dates and extra/rescheduled classes.
 */
object IcsCalendarExporter {

    private val ICS_DATE_FMT: DateTimeFormatter = DateTimeFormatter.BASIC_ISO_DATE
    private val ICS_DATETIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
    private val ICS_UTC_STAMP_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")

    fun buildIcsContent(
        calendarName: String,
        exams: List<ExamDateEntity>,
        extraClasses: List<OneOffClassEntity>,
        coursesById: Map<Long, CourseEntity>
    ): String {
        val sb = StringBuilder()
        val nowStamp = LocalDateTime.now(ZoneOffset.UTC).format(ICS_UTC_STAMP_FMT)

        sb.appendLine("BEGIN:VCALENDAR")
        sb.appendLine("VERSION:2.0")
        sb.appendLine("PRODID:-//UniDeck//Academic Calendar//EN")
        sb.appendLine("CALSCALE:GREGORIAN")
        sb.appendLine("METHOD:PUBLISH")
        sb.appendLine("X-WR-CALNAME:${escapeIcsText(calendarName)}")

        exams.forEach { exam ->
            val startDay = minOf(exam.startDateEpochDay, exam.endDateEpochDay)
            val endDayExclusive = maxOf(exam.startDateEpochDay, exam.endDateEpochDay) + 1L
            val startDateStr = LocalDate.ofEpochDay(startDay).format(ICS_DATE_FMT)
            val endDateStr = LocalDate.ofEpochDay(endDayExclusive).format(ICS_DATE_FMT)
            val summary = if (exam.label.isNotBlank()) {
                "${exam.examType.shortLabel}: ${exam.label.trim()}"
            } else {
                exam.examType.displayLabel
            }
            sb.appendLine("BEGIN:VEVENT")
            sb.appendLine("UID:unideck-exam-${exam.id}@unideck.app")
            sb.appendLine("DTSTAMP:$nowStamp")
            sb.appendLine("DTSTART;VALUE=DATE:$startDateStr")
            sb.appendLine("DTEND;VALUE=DATE:$endDateStr")
            sb.appendLine("SUMMARY:${escapeIcsText(summary)}")
            sb.appendLine("DESCRIPTION:${escapeIcsText("Scheduled via UniDeck (${exam.examType.displayLabel})")}")
            sb.appendLine("END:VEVENT")
        }

        extraClasses.forEach { extra ->
            val date = LocalDate.ofEpochDay(extra.dateEpochDay)
            val startMin = extra.startTime.coerceIn(0, 1439)
            val endMin = extra.endTime.coerceIn(startMin + 15, 1440)
            val startDt = LocalDateTime.of(date, LocalTime.of(startMin / 60, startMin % 60))
            val endDt = if (endMin >= 1440) {
                LocalDateTime.of(date.plusDays(1), LocalTime.MIDNIGHT)
            } else {
                LocalDateTime.of(date, LocalTime.of(endMin / 60, endMin % 60))
            }
            val course = coursesById[extra.courseId]
            val courseLabel = when {
                course == null -> "Extra Class"
                course.code.isNotBlank() -> "${course.code} • ${course.name}"
                else -> course.name
            }
            sb.appendLine("BEGIN:VEVENT")
            sb.appendLine("UID:unideck-extra-${extra.id}@unideck.app")
            sb.appendLine("DTSTAMP:$nowStamp")
            sb.appendLine("DTSTART:${startDt.format(ICS_DATETIME_FMT)}")
            sb.appendLine("DTEND:${endDt.format(ICS_DATETIME_FMT)}")
            sb.appendLine("SUMMARY:${escapeIcsText("Extra Class: $courseLabel")}")
            if (extra.note.isNotBlank()) {
                sb.appendLine("DESCRIPTION:${escapeIcsText(extra.note)}")
            }
            sb.appendLine("END:VEVENT")
        }

        sb.appendLine("END:VCALENDAR")
        return sb.toString()
    }

    fun writeIcsFileUri(
        context: Context,
        fileNamePrefix: String,
        icsContent: String
    ): Uri? = runCatching {
        val dir = File(context.cacheDir, "shared_timetables").apply {
            if (!exists()) mkdirs()
        }
        val safePrefix = fileNamePrefix.replace(Regex("""[^A-Za-z0-9_-]+"""), "_").trim('_').ifBlank { "unideck" }
        val file = File(dir, "${safePrefix}_events.ics")
        file.writeText(icsContent, Charsets.UTF_8)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()

    private fun escapeIcsText(raw: String): String =
        raw.replace("\\", "\\\\")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
            .replace(",", "\\,")
            .replace(";", "\\;")
}
