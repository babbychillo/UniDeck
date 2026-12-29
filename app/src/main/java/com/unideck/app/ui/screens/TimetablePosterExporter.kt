package com.unideck.app.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.graphics.ColorUtils
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.SubjectNameFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

enum class TimetableLabelMode(val label: String) {
    SHORT_NAME("Short names"),
    COURSE_CODE("Course codes")
}

data class TimetablePosterDay(
    val dayOfWeek: Int,
    val label: String
)

data class TimetablePosterMetrics(
    val scale: Float,
    val logicalWidth: Float,
    val logicalHeight: Float,
    val pixelWidth: Int,
    val pixelHeight: Int,
    val outerPad: Float,
    val columnGutter: Float,
    val columnWidth: Float,
    val headerTop: Float,
    val headerHeight: Float,
    val dayHeaderTop: Float,
    val dayHeaderHeight: Float,
    val cardsTop: Float,
    val cardHeight: Float,
    val cardGap: Float,
    val cardRadius: Float,
    val footerTop: Float,
    val footerHeight: Float
)

data class TimetablePosterThemeColors(
    val bgColor: Int,
    val cardColor: Int,
    val accentColor: Int,
    val onAccentColor: Int,
    val textColor: Int,
    val subTextColor: Int,
    val borderColor: Int
)

private val POSTER_WEEKDAYS = listOf(
    TimetablePosterDay(1, "MON"),
    TimetablePosterDay(2, "TUE"),
    TimetablePosterDay(3, "WED"),
    TimetablePosterDay(4, "THU"),
    TimetablePosterDay(5, "FRI")
)

private val POSTER_ACCENT_SWATCHES_LIGHT = intArrayOf(
    0xFF4F6DF5.toInt(), // Cobalt
    0xFF0E9F8B.toInt(), // Teal
    0xFFD97706.toInt(), // Amber
    0xFF9333EA.toInt(), // Violet
    0xFFDB2777.toInt(), // Rose
    0xFF2563EB.toInt(), // Royal Blue
    0xFF059669.toInt(), // Emerald
    0xFFEA580C.toInt()  // Terracotta
)

private val POSTER_ACCENT_SWATCHES_DARK = intArrayOf(
    0xFF8AA4FF.toInt(),
    0xFF5EEAD4.toInt(),
    0xFFFBBF24.toInt(),
    0xFFC084FC.toInt(),
    0xFFF472B6.toInt(),
    0xFF60A5FA.toInt(),
    0xFF34D399.toInt(),
    0xFFFB923C.toInt()
)

/**
 * Formats the poster subtitle strictly without any label-mode suffix:
 * e.g. `5-day schedule · 18 classes · 7 subjects`.
 */
fun formatPosterSubtitle(
    dayCount: Int,
    classCount: Int,
    subjectCount: Int
): String {
    val dayWord = "$dayCount-day schedule"
    val classWord = if (classCount == 1) "1 class" else "$classCount classes"
    val subjectWord = if (subjectCount == 1) "1 subject" else "$subjectCount subjects"
    return "$dayWord · $classWord · $subjectWord"
}

/**
 * Always returns the 5 weekday columns (Mon-Fri) so every exported poster has a balanced,
 * equal-width 5-column layout; appends Sat or Sun only when a class is actually scheduled there.
 */
fun resolveTimetablePosterDays(schedules: List<ClassScheduleEntity>): List<TimetablePosterDay> {
    val days = POSTER_WEEKDAYS.toMutableList()
    if (schedules.any { it.dayOfWeek == 6 }) {
        days.add(TimetablePosterDay(6, "SAT"))
    }
    if (schedules.any { it.dayOfWeek == 7 }) {
        days.add(TimetablePosterDay(7, "SUN"))
    }
    return days
}

/**
 * Resolves the primary label rendered on each timetable poster card.
 * Defaults to short name (custom shortName -> auto-abbreviated title -> course code fallback).
 */
fun resolveTimetableCardLabel(
    course: CourseEntity?,
    mode: TimetableLabelMode = TimetableLabelMode.SHORT_NAME
): String {
    if (course == null) return "Class"
    val cleanCode = course.code.trim()
    val cleanShort = course.shortName?.trim().orEmpty()
    val cleanName = course.name.trim()
    return when (mode) {
        TimetableLabelMode.SHORT_NAME -> {
            when {
                cleanShort.isNotEmpty() -> cleanShort
                cleanName.isNotEmpty() -> SubjectNameFormatter.toShortName(cleanName)
                    .ifBlank { cleanCode.ifBlank { "Class" } }
                cleanCode.isNotEmpty() -> cleanCode
                else -> "Class"
            }
        }
        TimetableLabelMode.COURSE_CODE -> {
            when {
                cleanCode.isNotEmpty() -> cleanCode
                cleanShort.isNotEmpty() -> cleanShort
                cleanName.isNotEmpty() -> SubjectNameFormatter.toShortName(cleanName)
                    .ifBlank { "Class" }
                else -> "Class"
            }
        }
    }
}

/**
 * Formats a class slot's time range cleanly with standard hyphens "-" for tabular alignment.
 * In 12h mode, drops the duplicate AM/PM suffix when both times share the same meridiem.
 */
fun formatPosterTimeRange(
    startMinutes: Int,
    endMinutes: Int,
    use24Hour: Boolean
): String {
    val startText = AcademicCalculator.formatMinutes(startMinutes, use24Hour)
    if (endMinutes <= startMinutes) return startText
    val endText = AcademicCalculator.formatMinutes(endMinutes, use24Hour)
    if (use24Hour) return "$startText-$endText"

    val startParts = startText.split(" ")
    val endParts = endText.split(" ")
    return if (startParts.size == 2 && endParts.size == 2 && startParts[1] == endParts[1]) {
        "${startParts[0]}-${endParts[0]} ${endParts[1]}"
    } else {
        "$startText-$endText"
    }
}

/**
 * Computes consistent 2x-scaled (2160px wide) layout geometry for equal-width columns
 * and standardized subject card sizing.
 */
fun computeTimetablePosterMetrics(
    dayCount: Int,
    maxSlotsPerDay: Int,
    scale: Float = 2f
): TimetablePosterMetrics {
    val safeDays = dayCount.coerceAtLeast(1)
    val safeRows = maxSlotsPerDay.coerceAtLeast(1)
    val logicalWidth = 1080f
    val outerPad = 40f
    val columnGutter = 14f
    val columnWidth = (logicalWidth - outerPad * 2f - columnGutter * (safeDays - 1)) / safeDays

    val headerTop = 34f
    val headerHeight = 114f
    val dayHeaderTop = headerTop + headerHeight + 16f
    val dayHeaderHeight = 42f
    val cardsTop = dayHeaderTop + dayHeaderHeight + 14f
    val cardHeight = 98f
    val cardGap = 12f
    val cardsTotalHeight = safeRows * cardHeight + (safeRows - 1) * cardGap
    val footerTop = cardsTop + cardsTotalHeight + 24f
    val footerHeight = 56f
    val logicalHeight = (footerTop + footerHeight + 18f).coerceAtLeast(460f)

    return TimetablePosterMetrics(
        scale = scale,
        logicalWidth = logicalWidth,
        logicalHeight = logicalHeight,
        pixelWidth = (logicalWidth * scale).toInt(),
        pixelHeight = (logicalHeight * scale).toInt(),
        outerPad = outerPad,
        columnGutter = columnGutter,
        columnWidth = columnWidth,
        headerTop = headerTop,
        headerHeight = headerHeight,
        dayHeaderTop = dayHeaderTop,
        dayHeaderHeight = dayHeaderHeight,
        cardsTop = cardsTop,
        cardHeight = cardHeight,
        cardGap = cardGap,
        cardRadius = 16f,
        footerTop = footerTop,
        footerHeight = footerHeight
    )
}

private fun resolvePosterCourseAccent(courseId: Long, isDark: Boolean): Int {
    val palette = if (isDark) POSTER_ACCENT_SWATCHES_DARK else POSTER_ACCENT_SWATCHES_LIGHT
    val idx = ((courseId % palette.size) + palette.size).toInt() % palette.size
    return palette[idx]
}

private fun formatPosterMetaLine(slot: ClassScheduleEntity): String {
    val room = slot.roomNumber.trim()
    val componentTag = when {
        slot.componentType.equals(ComponentType.LAB, ignoreCase = true) -> "Lab"
        slot.componentType.equals(ComponentType.TUTORIAL, ignoreCase = true) -> "Tut"
        else -> ""
    }
    return when {
        room.isNotEmpty() && componentTag.isNotEmpty() -> "$room · $componentTag"
        room.isNotEmpty() -> room
        componentTag.isNotEmpty() -> componentTag
        else -> ""
    }
}

internal fun renderTimetablePosterBitmap(
    semesterName: String,
    schedules: List<ClassScheduleEntity>,
    coursesById: Map<Long, CourseEntity>,
    use24Hour: Boolean,
    labelMode: TimetableLabelMode,
    colors: TimetablePosterThemeColors
): Bitmap {
    val days = resolveTimetablePosterDays(schedules)
    val maxSlots = days.maxOfOrNull { day ->
        schedules.count { it.dayOfWeek == day.dayOfWeek }
    } ?: 1
    val metrics = computeTimetablePosterMetrics(
        dayCount = days.size,
        maxSlotsPerDay = maxSlots,
        scale = 2f
    )
    val isDark = ColorUtils.calculateLuminance(colors.bgColor) < 0.45

    val bitmap = Bitmap.createBitmap(metrics.pixelWidth, metrics.pixelHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.scale(metrics.scale, metrics.scale)
    canvas.drawColor(colors.bgColor)

    val pad = metrics.outerPad
    val contentRight = metrics.logicalWidth - pad
    val distinctCourseCount = schedules.map { it.courseId }.distinct().size
    val cleanSemester = semesterName.trim().ifBlank { "Semester" }

    // Paints
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.borderColor
        style = Paint.Style.STROKE
        strokeWidth = 1.25f
    }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(colors.borderColor, if (isDark) 130 else 155)
        strokeWidth = 1f
    }
    val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.accentColor
        style = Paint.Style.FILL
    }
    val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.onAccentColor
        textSize = 11.5f
        letterSpacing = 0.08f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.textColor
        textSize = 31f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.subTextColor
        textSize = 15.5f
        fontFeatureSettings = "tnum"
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    val dayPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.accentColor
        style = Paint.Style.FILL
    }
    val dayPillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.onAccentColor
        textSize = 14f
        letterSpacing = 0.08f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.cardColor
        style = Paint.Style.FILL
    }
    val accentStripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    val emptyCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(colors.cardColor, if (isDark) 90 else 120)
        style = Paint.Style.FILL
    }
    val emptyTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(colors.subTextColor, 145)
        textSize = 12.5f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    val cardTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.textColor
        textSize = if (days.size >= 6) 14f else 15.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val cardMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.subTextColor
        textSize = if (days.size >= 6) 10.5f else 11.5f
        fontFeatureSettings = "tnum"
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    val cardTimePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.subTextColor
        textSize = if (days.size >= 6) 10.5f else 11.5f
        fontFeatureSettings = "tnum"
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val footerBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.textColor
        textSize = 13f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val footerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.subTextColor
        textSize = 12.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }

    // Subtle decorative dot accent at top-left badge
    val badgeText = "WEEKLY TIMETABLE"
    val badgeW = badgeTextPaint.measureText(badgeText) + 24f
    val badgeRect = RectF(pad, metrics.headerTop, pad + badgeW, metrics.headerTop + 26f)
    canvas.drawRoundRect(badgeRect, 13f, 13f, badgeBgPaint)
    val badgeBaseline = badgeRect.centerY() - (badgeTextPaint.descent() + badgeTextPaint.ascent()) / 2f
    canvas.drawText(badgeText, badgeRect.left + 12f, badgeBaseline, badgeTextPaint)

    // Header title & subtitle (standard hyphen "-")
    val rawTitle = "UniDeck - $cleanSemester Timetable"
    val maxHeaderTextW = metrics.logicalWidth - pad * 2f
    val fittedTitle = TextUtils.ellipsize(
        rawTitle,
        titlePaint,
        maxHeaderTextW,
        TextUtils.TruncateAt.END
    ).toString()
    canvas.drawText(fittedTitle, pad, metrics.headerTop + 66f, titlePaint)

    canvas.drawText(
        formatPosterSubtitle(
            dayCount = days.size,
            classCount = schedules.size,
            subjectCount = distinctCourseCount
        ),
        pad,
        metrics.headerTop + 94f,
        subtitlePaint
    )

    // Subtle header separator
    canvas.drawLine(pad, metrics.dayHeaderTop - 10f, contentRight, metrics.dayHeaderTop - 10f, dividerPaint)

    // Equal-width columns (Mon-Fri, plus Sat/Sun only if scheduled)
    days.forEachIndexed { colIdx, day ->
        val x = pad + colIdx * (metrics.columnWidth + metrics.columnGutter)
        val w = metrics.columnWidth

        // Day Header Pill
        val pillRect = RectF(x, metrics.dayHeaderTop, x + w, metrics.dayHeaderTop + metrics.dayHeaderHeight)
        canvas.drawRoundRect(pillRect, 12f, 12f, dayPillPaint)
        val pillBaseline = pillRect.centerY() - (dayPillTextPaint.descent() + dayPillTextPaint.ascent()) / 2f
        canvas.drawText(day.label, pillRect.centerX(), pillBaseline, dayPillTextPaint)

        val daySlots = schedules
            .filter { it.dayOfWeek == day.dayOfWeek }
            .sortedBy { it.startTime }

        if (daySlots.isEmpty()) {
            val emptyRect = RectF(x, metrics.cardsTop, x + w, metrics.cardsTop + metrics.cardHeight)
            canvas.drawRoundRect(emptyRect, metrics.cardRadius, metrics.cardRadius, emptyCardPaint)
            canvas.drawRoundRect(emptyRect, metrics.cardRadius, metrics.cardRadius, borderPaint)
            val emptyBaseline = emptyRect.centerY() - (emptyTextPaint.descent() + emptyTextPaint.ascent()) / 2f
            canvas.drawText("Free", emptyRect.centerX(), emptyBaseline, emptyTextPaint)
        } else {
            daySlots.forEachIndexed { rowIdx, slot ->
                val y = metrics.cardsTop + rowIdx * (metrics.cardHeight + metrics.cardGap)
                val cardRect = RectF(x, y, x + w, y + metrics.cardHeight)
                canvas.drawRoundRect(cardRect, metrics.cardRadius, metrics.cardRadius, cardPaint)
                canvas.drawRoundRect(cardRect, metrics.cardRadius, metrics.cardRadius, borderPaint)

                // Left subject-color accent strip
                val stripColor = resolvePosterCourseAccent(slot.courseId, isDark)
                accentStripPaint.color = stripColor
                val stripRect = RectF(x + 8f, y + 12f, x + 13.5f, y + metrics.cardHeight - 12f)
                canvas.drawRoundRect(stripRect, 3f, 3f, accentStripPaint)

                val textLeft = x + 22f
                val textWidth = (w - 32f).toInt().coerceAtLeast(40)
                val course = coursesById[slot.courseId]
                val primaryLabel = resolveTimetableCardLabel(course, labelMode)

                // 2-line wrapped subject label via StaticLayout (never clips with take(12))
                val titleLayout = StaticLayout.Builder
                    .obtain(primaryLabel, 0, primaryLabel.length, cardTitlePaint, textWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(1.5f, 1.0f)
                    .setIncludePad(false)
                    .setMaxLines(2)
                    .setEllipsize(TextUtils.TruncateAt.END)
                    .build()

                canvas.save()
                canvas.translate(textLeft, y + 12f)
                titleLayout.draw(canvas)
                canvas.restore()

                // Uniform bottom-aligned time range (+ optional concise room/component tag)
                val metaLine = formatPosterMetaLine(slot)
                if (metaLine.isNotEmpty()) {
                    val fittedMeta = TextUtils.ellipsize(
                        metaLine,
                        TextPaint(cardMetaPaint),
                        textWidth.toFloat(),
                        TextUtils.TruncateAt.END
                    ).toString()
                    canvas.drawText(fittedMeta, textLeft, y + metrics.cardHeight - 30f, cardMetaPaint)
                }

                val timeStr = formatPosterTimeRange(slot.startTime, slot.endTime, use24Hour)
                val fittedTime = TextUtils.ellipsize(
                    timeStr,
                    TextPaint(cardTimePaint),
                    textWidth.toFloat(),
                    TextUtils.TruncateAt.END
                ).toString()
                canvas.drawText(fittedTime, textLeft, y + metrics.cardHeight - 13f, cardTimePaint)
            }
        }
    }

    // Subtle bottom divider & compact footer ("Made with UniDeck")
    canvas.drawLine(pad, metrics.footerTop, contentRight, metrics.footerTop, dividerPaint)
    val footerCenterY = metrics.footerTop + metrics.footerHeight / 2f + 2f
    val footerDotColor = if (isDark) POSTER_ACCENT_SWATCHES_DARK[0] else POSTER_ACCENT_SWATCHES_LIGHT[0]
    accentStripPaint.color = footerDotColor
    canvas.drawCircle(pad + 5f, footerCenterY - 4f, 4f, accentStripPaint)

    val brandText = "Made with UniDeck"
    canvas.drawText(brandText, pad + 16f, footerCenterY, footerBrandPaint)
    val brandW = footerBrandPaint.measureText(brandText)
    canvas.drawText(
        "  -  Offline Academic Companion",
        pad + 16f + brandW,
        footerCenterY,
        footerSubPaint
    )

    // Right-aligned subtle format/semester tag
    val rightTag = cleanSemester.uppercase(Locale.ROOT)
    val maxTagW = (metrics.logicalWidth * 0.34f)
    val fittedTag = TextUtils.ellipsize(
        rightTag,
        TextPaint(footerSubPaint),
        maxTagW,
        TextUtils.TruncateAt.END
    ).toString()
    val tagW = footerSubPaint.measureText(fittedTag)
    canvas.drawText(fittedTag, contentRight - tagW, footerCenterY, footerSubPaint)

    return bitmap
}

/**
 * Renders the timetable poster PNG off the main thread and launches the system share sheet safely
 * with explicit ClipData URI read permissions to avoid crashes or duplicate previews.
 */
internal suspend fun exportAndShareTimetablePoster(
    context: Context,
    semesterName: String,
    schedules: List<ClassScheduleEntity>,
    coursesById: Map<Long, CourseEntity>,
    use24Hour: Boolean,
    labelMode: TimetableLabelMode,
    colors: TimetablePosterThemeColors
): Result<Unit> = runCatching {
    val appContext = context.applicationContext
    val outFile = withContext(Dispatchers.IO) {
        val bitmap = renderTimetablePosterBitmap(
            semesterName = semesterName,
            schedules = schedules,
            coursesById = coursesById,
            use24Hour = use24Hour,
            labelMode = labelMode,
            colors = colors
        )
        try {
            val dir = File(appContext.cacheDir, "shared_timetables").apply { mkdirs() }
            val file = File(dir, "unideck_timetable.png")
            file.outputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            file
        } finally {
            bitmap.recycle()
        }
    }

    val uri = FileProvider.getUriForFile(
        appContext,
        "${appContext.packageName}.fileprovider",
        outFile
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "UniDeck - $semesterName Timetable")
        clipData = ClipData.newRawUri("UniDeck Timetable", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(shareIntent, "Share Timetable Poster").apply {
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(chooser)
}
