package com.unideck.app.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.displayShortName
import com.unideck.app.data.local.formatDateRange
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * Generates clean, printable A4 light-theme attendance report PDFs on-device using [PdfDocument]
 * and shares them via the Android system share sheet (zero network usage).
 */
object AttendancePdfReportGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    fun exportAndShareCourseReport(
        context: Context,
        course: CourseEntity,
        semester: SemesterEntity?,
        logs: List<AttendanceLogEntity>,
        preferences: UserPreferences
    ) {
        val file = writePdf(
            context = context,
            fileName = "UniDeck_${sanitize(course.code)}_Attendance.pdf",
            title = "Attendance Report — ${course.displayShortName()}",
            semester = semester,
            courses = listOf(course),
            logs = logs.filter { it.courseId == course.id },
            preferences = preferences
        )
        sharePdf(context, file, "${course.displayShortName()} Attendance Report")
    }

    fun exportAndShareSemesterReport(
        context: Context,
        semester: SemesterEntity,
        courses: List<CourseEntity>,
        allLogs: List<AttendanceLogEntity>,
        preferences: UserPreferences
    ) {
        val courseIds = courses.map { it.id }.toSet()
        val file = writePdf(
            context = context,
            fileName = "UniDeck_${sanitize(semester.name)}_Attendance.pdf",
            title = "Semester Attendance Report — ${semester.name}",
            semester = semester,
            courses = courses,
            logs = allLogs.filter { it.courseId in courseIds },
            preferences = preferences
        )
        sharePdf(context, file, "${semester.name} Attendance Report")
    }

    private fun writePdf(
        context: Context,
        fileName: String,
        title: String,
        semester: SemesterEntity?,
        courses: List<CourseEntity>,
        logs: List<AttendanceLogEntity>,
        preferences: UserPreferences
    ): File {
        val rules = preferences.attendanceStatusRules
        val doc = PdfDocument()
        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN

        val bgPaint = Paint().apply { color = Color.WHITE }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D4ED8")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 10f
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4B5563")
            textSize = 9.5f
        }
        val dangerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B91C1C")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#D1D5DB")
            strokeWidth = 0.8f
        }
        val boxPaint = Paint().apply {
            color = Color.parseColor("#F3F4F6")
        }

        fun paintPageBackground() {
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_HEIGHT - MARGIN) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                paintPageBackground()
                y = MARGIN
            }
        }

        paintPageBackground()

        // Header
        canvas.drawText(title, MARGIN, y + 16f, titlePaint)
        y += 28f
        val studentName = preferences.userName.trim().ifBlank { "Student" }
        val dateFmt = DateTimeFormatter.ofPattern("MMM d, yyyy")
        val semMeta = if (semester != null) "${semester.name} (${semester.formatDateRange()})" else "All Semesters"
        canvas.drawText("Student: $studentName", MARGIN, y + 10f, bodyBoldPaint)
        y += 15f
        canvas.drawText("Semester: $semMeta", MARGIN, y + 10f, mutedPaint)
        y += 14f
        canvas.drawText("Generated: ${LocalDate.now().format(dateFmt)} • UniDeck Offline Report", MARGIN, y + 10f, mutedPaint)
        y += 22f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 16f

        // Overall Summary Box
        val overallStats = AcademicCalculator.computeSemesterAttendanceStats(
            courses = courses,
            allLogs = logs,
            thresholdPercent = preferences.minAttendanceThreshold,
            statusRules = rules
        )
        canvas.drawRoundRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + 48f, 6f, 6f, boxPaint)
        val overallPctText = if (overallStats.totalCounted == 0) "--" else "${"%.1f".format(overallStats.percentage)}%"
        canvas.drawText("Overall Attendance: $overallPctText", MARGIN + 12f, y + 20f, titlePaint.apply { textSize = 14f })
        canvas.drawText(
            "${overallStats.present} present / ${overallStats.totalCounted} counted • ${overallStats.absent} absent • ${overallStats.cancelled} excluded",
            MARGIN + 12f,
            y + 37f,
            mutedPaint
        )
        y += 66f

        // Per-Course Attendance Table
        ensureSpace(44f)
        canvas.drawText("Per-Course Summary", MARGIN, y, headingPaint)
        y += 14f
        canvas.drawText("Course", MARGIN, y, bodyBoldPaint)
        canvas.drawText("Present/Total", MARGIN + 220f, y, bodyBoldPaint)
        canvas.drawText("Percentage", MARGIN + 330f, y, bodyBoldPaint)
        canvas.drawText("Target", MARGIN + 430f, y, bodyBoldPaint)
        y += 6f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 13f

        val logsByCourse = logs.groupBy { it.courseId }
        val courseMap = courses.associateBy { it.id }
        for (course in courses) {
            ensureSpace(20f)
            val target = preferences.effectiveMinAttendanceForCourse(course)
            val stats = AcademicCalculator.computeAttendanceStats(
                logs = logsByCourse[course.id].orEmpty(),
                thresholdPercent = target,
                initialAttended = course.initialAttended,
                initialTotal = course.initialTotal,
                statusRules = rules
            )
            val label = "${course.code} — ${course.displayShortName()}".take(36)
            val pctStr = if (stats.totalCounted == 0) "--" else "${"%.1f".format(stats.percentage)}%"
            val pctPaint = if (stats.totalCounted > 0 && stats.percentage < target) dangerPaint else bodyBoldPaint
            canvas.drawText(label, MARGIN, y, bodyPaint)
            canvas.drawText("${stats.present}/${stats.totalCounted}", MARGIN + 220f, y, bodyPaint)
            canvas.drawText(pctStr, MARGIN + 330f, y, pctPaint)
            canvas.drawText("$target%", MARGIN + 430f, y, mutedPaint)
            y += 16f
        }
        y += 14f

        // Month-wise Breakdown Table
        val logsByMonth = logs.groupBy { YearMonth.from(LocalDate.ofEpochDay(it.dateEpochDay)) }.toSortedMap()
        if (logsByMonth.isNotEmpty()) {
            ensureSpace(48f)
            canvas.drawText("Month-wise Breakdown", MARGIN, y, headingPaint)
            y += 14f
            canvas.drawText("Month", MARGIN, y, bodyBoldPaint)
            canvas.drawText("Present", MARGIN + 150f, y, bodyBoldPaint)
            canvas.drawText("Absent", MARGIN + 230f, y, bodyBoldPaint)
            canvas.drawText("Excluded", MARGIN + 310f, y, bodyBoldPaint)
            canvas.drawText("Rate", MARGIN + 410f, y, bodyBoldPaint)
            y += 6f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 13f

            val monthFmt = DateTimeFormatter.ofPattern("MMM yyyy")
            for ((ym, mLogs) in logsByMonth) {
                ensureSpace(18f)
                val p = mLogs.count { AttendanceStatus.isAttended(it.status, rules) }
                val a = mLogs.count { AttendanceStatus.isAbsent(it.status, rules) }
                val ex = mLogs.count { !AttendanceStatus.isCounted(it.status, rules) }
                val counted = p + a
                val rate = if (counted == 0) "--" else "${"%.1f".format((p * 100.0) / counted)}%"
                canvas.drawText(ym.format(monthFmt), MARGIN, y, bodyPaint)
                canvas.drawText("$p", MARGIN + 150f, y, bodyPaint)
                canvas.drawText("$a", MARGIN + 230f, y, bodyPaint)
                canvas.drawText("$ex", MARGIN + 310f, y, mutedPaint)
                canvas.drawText(rate, MARGIN + 410f, y, bodyBoldPaint)
                y += 16f
            }
            y += 14f
        }

        // Absences & Leave Entries
        val nonRegularLogs = logs
            .filter { AttendanceStatus.normalize(it.status) != AttendanceStatus.PRESENT }
            .sortedWith(compareByDescending<AttendanceLogEntity> { it.dateEpochDay }.thenByDescending { it.id })

        ensureSpace(48f)
        canvas.drawText("Absences & Leave Log (${nonRegularLogs.size})", MARGIN, y, headingPaint)
        y += 14f
        if (nonRegularLogs.isEmpty()) {
            canvas.drawText("No absences or leave entries recorded.", MARGIN, y, mutedPaint)
            y += 16f
        } else {
            canvas.drawText("Date", MARGIN, y, bodyBoldPaint)
            canvas.drawText("Course", MARGIN + 100f, y, bodyBoldPaint)
            canvas.drawText("Type", MARGIN + 200f, y, bodyBoldPaint)
            canvas.drawText("Status / Leave", MARGIN + 300f, y, bodyBoldPaint)
            y += 6f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 13f

            for (entry in nonRegularLogs) {
                ensureSpace(18f)
                val dateStr = LocalDate.ofEpochDay(entry.dateEpochDay).format(dateFmt)
                val courseCode = courseMap[entry.courseId]?.code ?: "--"
                val statusLabel = AttendanceStatus.displayLabel(entry.status)
                val isAbsentLike = AttendanceStatus.isAbsent(entry.status, rules)
                canvas.drawText(dateStr, MARGIN, y, bodyPaint)
                canvas.drawText(courseCode, MARGIN + 100f, y, bodyPaint)
                canvas.drawText(entry.componentType, MARGIN + 200f, y, mutedPaint)
                canvas.drawText(statusLabel, MARGIN + 300f, y, if (isAbsentLike) dangerPaint else bodyPaint)
                y += 15f
            }
        }

        doc.finishPage(page)

        val dir = File(context.cacheDir, "attendance_reports").apply { mkdirs() }
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use { stream -> doc.writeTo(stream) }
        doc.close()
        return outFile
    }

    private fun sharePdf(context: Context, file: File, shareTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, shareTitle)
            clipData = ClipData.newRawUri(shareTitle, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, shareTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(chooser) }
    }

    private fun sanitize(raw: String): String =
        raw.trim().replace(Regex("[^A-Za-z0-9_-]+"), "_").ifBlank { "Report" }
}
