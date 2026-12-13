package com.unideck.app.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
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
import java.time.format.TextStyle
import java.util.Locale

/**
 * Renders a shareable 1080x1350 "Semester Wrapped" PNG card on-device and opens the system share sheet.
 */
object SemesterWrappedGenerator {

    private const val WIDTH = 1080
    private const val HEIGHT = 1350

    fun exportAndShare(
        context: Context,
        semester: SemesterEntity,
        courses: List<CourseEntity>,
        allLogs: List<AttendanceLogEntity>,
        preferences: UserPreferences,
        sgpa: Double? = null,
        sgpaDelta: Double? = null
    ) {
        val rules = preferences.attendanceStatusRules
        val courseIds = courses.map { it.id }.toSet()
        val semLogs = allLogs.filter { it.courseId in courseIds }
        val overall = AcademicCalculator.computeSemesterAttendanceStats(
            courses = courses,
            allLogs = semLogs,
            thresholdPercent = preferences.minAttendanceThreshold,
            statusRules = rules
        )

        // Compute best streak across semester logs
        val sorted = semLogs.filter { AttendanceStatus.isCounted(it.status, rules) }
            .sortedWith(compareBy<AttendanceLogEntity> { it.dateEpochDay }.thenBy { it.id })
        var bestStreak = 0
        var run = 0
        for (l in sorted) {
            if (AttendanceStatus.isAttended(l.status, rules)) {
                run++
                if (run > bestStreak) bestStreak = run
            } else {
                run = 0
            }
        }

        // Most-missed weekday
        val worstDay = AcademicCalculator.computeWeekdayBreakdown(semLogs, rules)
            .filter { it.total > 0 }
            .minByOrNull { it.percentage }
            ?.dayOfWeek
            ?.getDisplayName(TextStyle.FULL, Locale.getDefault())
            ?: "None"

        // Best course
        val logsByCourse = semLogs.groupBy { it.courseId }
        val bestCourse = courses.mapNotNull { c ->
            val st = AcademicCalculator.computeAttendanceStats(
                logs = logsByCourse[c.id].orEmpty(),
                thresholdPercent = preferences.effectiveMinAttendanceForCourse(c),
                initialAttended = c.initialAttended,
                initialTotal = c.initialTotal,
                statusRules = rules
            )
            if (st.totalCounted > 0) c to st.percentage else null
        }.maxByOrNull { it.second }

        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background gradient
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(Color.parseColor("#0F172A"), Color.parseColor("#1E3A8A"), Color.parseColor("#0F766E")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#93C5FD")
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 74f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 32f
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 255, 255, 255)
        }
        val statValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 62f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val statLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BFDBFE")
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val pad = 72f
        canvas.drawText("UNIDECK • SEMESTER WRAPPED", pad, 128f, labelPaint)
        canvas.drawText(semester.name, pad, 224f, titlePaint)
        canvas.drawText(semester.formatDateRange(), pad, 280f, subPaint)

        fun drawStatCard(top: Float, label: String, value: String) {
            val rect = RectF(pad, top, WIDTH - pad, top + 150f)
            canvas.drawRoundRect(rect, 32f, 32f, cardPaint)
            canvas.drawText(label.uppercase(Locale.ROOT), pad + 40f, top + 54f, statLabelPaint)
            canvas.drawText(value, pad + 40f, top + 118f, statValuePaint)
        }

        val overallText = if (overall.totalCounted == 0) "--" else "${"%.1f".format(overall.percentage)}%"
        val bestCourseText = bestCourse?.let { "${it.first.displayShortName()} (${"%.1f".format(it.second)}%)" } ?: "--"
        val sgpaText = when {
            sgpa == null -> "--"
            sgpaDelta != null -> {
                val sign = if (sgpaDelta >= 0) "+" else ""
                "${"%.2f".format(sgpa)} ($sign${"%.2f".format(sgpaDelta)})"
            }
            else -> "%.2f".format(sgpa)
        }

        drawStatCard(340f, "Overall Attendance", overallText)
        drawStatCard(520f, "Best Streak", "$bestStreak classes")
        drawStatCard(700f, "Most-Missed Weekday", worstDay)
        drawStatCard(880f, "Best Course", bestCourseText)
        drawStatCard(1060f, "SGPA & Change", sgpaText)

        canvas.drawText("Generated offline with UniDeck", pad, HEIGHT - 56f, subPaint)

        val dir = File(context.cacheDir, "attendance_reports").apply { mkdirs() }
        val file = File(dir, "UniDeck_${semester.name.replace(Regex("[^A-Za-z0-9_-]+"), "_")}_Wrapped.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${semester.name} Wrapped")
            clipData = ClipData.newRawUri("${semester.name} Wrapped", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Share ${semester.name} Wrapped").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            })
        }
    }
}
