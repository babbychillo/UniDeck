package com.unideck.app.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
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
    0xFF1D64E8.toInt(), // Cobalt Blue
    0xFF0E7490.toInt(), // Electric Cyan
    0xFF047857.toInt(), // Emerald
    0xFF6D28D9.toInt(), // Royal Violet
    0xFFA15B07.toInt(), // Amber Gold
    0xFFBE123C.toInt(), // Coral Rose
    0xFF0369A1.toInt(), // Glacier Sky
    0xFF0F7A5D.toInt(), // Mint
    0xFFC2410C.toInt(), // Tangerine Orange
    0xFFA81D7E.toInt()  // Magenta
)

private val POSTER_ACCENT_SWATCHES_DARK = intArrayOf(
    0xFF4DA6FF.toInt(), // Cobalt Blue
    0xFF22D3EE.toInt(), // Electric Cyan
    0xFF34D399.toInt(), // Emerald
    0xFFA78BFA.toInt(), // Royal Violet
    0xFFFBBF24.toInt(), // Amber Gold
    0xFFFF7A93.toInt(), // Coral Rose
    0xFF67C8FF.toInt(), // Glacier Sky
    0xFF6EE7B7.toInt(), // Mint
    0xFFFB923C.toInt(), // Tangerine Orange
    0xFFF472D0.toInt()  // Magenta
)

private const val MAX_ALIGNED_TIME_ROWS = 12

data class TimetablePosterTimeRow(
    val startTime: Int,
    val endTime: Int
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

private fun argbRelativeLuminance(argb: Int): Double {
    fun linearize(channel: Int): Double {
        val c = (channel and 0xFF) / 255.0
        return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    }
    val r = linearize(argb shr 16)
    val g = linearize(argb shr 8)
    val b = linearize(argb)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

/**
 * Resolves a crisp, blue-led navy poster palette (dark) or cool slate-white palette (light)
 * so warm accents or wallpaper tints never turn the exported poster brown/espresso.
 */
fun resolveTimetablePosterPalette(colors: TimetablePosterThemeColors): TimetablePosterThemeColors {
    val isDark = argbRelativeLuminance(colors.bgColor) < 0.45
    return if (isDark) {
        TimetablePosterThemeColors(
            bgColor = 0xFF0B1220.toInt(),        // Crisp dark navy canvas
            cardColor = 0xFF131C2E.toInt(),      // Subtle elevated navy card surface
            accentColor = 0xFF2979FF.toInt(),    // Cobalt Blue hero/badge accent
            onAccentColor = 0xFFFFFFFF.toInt(),  // Pure white text on Cobalt Blue
            textColor = 0xFFF1F5F9.toInt(),      // High-contrast cool white typography
            subTextColor = 0xFF94A3B8.toInt(),   // Crisp muted slate secondary text
            borderColor = 0xFF26354D.toInt()     // Subtle hairline navy border
        )
    } else {
        TimetablePosterThemeColors(
            bgColor = 0xFFF4F7FC.toInt(),        // Crisp cool slate-white canvas
            cardColor = 0xFFFFFFFF.toInt(),      // Clean white card surface
            accentColor = 0xFF1D64E8.toInt(),    // Cobalt Blue hero/badge accent
            onAccentColor = 0xFFFFFFFF.toInt(),  // Pure white text on Cobalt Blue
            textColor = 0xFF0F172A.toInt(),      // High-contrast ink navy typography
            subTextColor = 0xFF475569.toInt(),   // Crisp muted slate secondary text
            borderColor = 0xFFD6E0EE.toInt()     // Subtle cool hairline border
        )
    }
}

/**
 * Builds the canonical accent-color lookup key for a schedule card using the course's
 * normalized short name (falling back to code/name) so a given course keeps the exact same
 * left accent bar across every day column without per-day hue drift.
 */
fun resolvePosterCourseAccentKey(
    course: CourseEntity?,
    fallbackCourseId: Long = 0L
): String {
    val normalizedLabel = resolveTimetableCardLabel(course, TimetableLabelMode.SHORT_NAME)
        .trim()
        .uppercase(Locale.ROOT)
    return if (normalizedLabel.isNotEmpty() && normalizedLabel != "CLASS") {
        normalizedLabel
    } else {
        course?.code?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
            ?: "COURSE_$fallbackCourseId"
    }
}

/**
 * Deterministically assigns one locked accent color per normalized course/short-name key
 * across the entire weekly poster (sorted alphabetically to avoid order or hash drift).
 */
fun buildPosterCourseAccentMap(
    schedules: List<ClassScheduleEntity>,
    coursesById: Map<Long, CourseEntity>,
    isDark: Boolean
): Map<String, Int> {
    val palette = if (isDark) POSTER_ACCENT_SWATCHES_DARK else POSTER_ACCENT_SWATCHES_LIGHT
    val distinctKeys = schedules
        .map { slot -> resolvePosterCourseAccentKey(coursesById[slot.courseId], slot.courseId) }
        .distinct()
        .sorted()
    return distinctKeys.mapIndexed { idx, key ->
        key to palette[idx % palette.size]
    }.toMap()
}

/**
 * Returns chronological unique (startTime, endTime) rows when the schedule fits within
 * [MAX_ALIGNED_TIME_ROWS], enabling intentional aligned gap markers across columns.
 * Returns an empty list for highly irregular schedules (> 12 unique slots) to stay compact.
 */
fun computePosterTimeRows(
    schedules: List<ClassScheduleEntity>
): List<TimetablePosterTimeRow> {
    val uniqueSlots = schedules
        .map { TimetablePosterTimeRow(it.startTime, it.endTime) }
        .distinct()
        .sortedWith(compareBy({ it.startTime }, { it.endTime }))
    return if (uniqueSlots.size in 1..MAX_ALIGNED_TIME_ROWS) uniqueSlots else emptyList()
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
    val headerHeight = 108f
    val dayHeaderTop = headerTop + headerHeight + 14f
    val dayHeaderHeight = 40f
    val cardsTop = dayHeaderTop + dayHeaderHeight + 12f
    val cardHeight = 90f
    val cardGap = 10f
    val cardsTotalHeight = safeRows * cardHeight + (safeRows - 1) * cardGap
    val footerTop = cardsTop + cardsTotalHeight + 22f
    val footerHeight = 52f
    val logicalHeight = (footerTop + footerHeight + 18f).coerceAtLeast(440f)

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
    val paletteColors = resolveTimetablePosterPalette(colors)
    val isDark = argbRelativeLuminance(paletteColors.bgColor) < 0.45
    val days = resolveTimetablePosterDays(schedules)
    val alignedTimeRows = computePosterTimeRows(schedules)
    val useAlignedRows = alignedTimeRows.isNotEmpty()
    val maxSlots = if (useAlignedRows) {
        alignedTimeRows.size
    } else {
        days.maxOfOrNull { day ->
            schedules.count { it.dayOfWeek == day.dayOfWeek }
        } ?: 1
    }
    val metrics = computeTimetablePosterMetrics(
        dayCount = days.size,
        maxSlotsPerDay = maxSlots,
        scale = 2f
    )
    val courseAccentMap = buildPosterCourseAccentMap(schedules, coursesById, isDark)

    val bitmap = Bitmap.createBitmap(metrics.pixelWidth, metrics.pixelHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.scale(metrics.scale, metrics.scale)
    canvas.drawColor(paletteColors.bgColor)

    val pad = metrics.outerPad
    val contentRight = metrics.logicalWidth - pad
    val distinctCourseCount = schedules.map { it.courseId }.distinct().size
    val cleanSemester = semesterName.trim().ifBlank { "Semester" }

    // Paints
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = paletteColors.borderColor
        style = Paint.Style.STROKE
        strokeWidth = 1.0f
    }
    val gapBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(paletteColors.borderColor, if (isDark) 130 else 150)
        style = Paint.Style.STROKE
        strokeWidth = 1.0f
        pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f)
    }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(paletteColors.borderColor, if (isDark) 170 else 185)
        strokeWidth = 1f
    }
    val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = paletteColors.accentColor
        style = Paint.Style.FILL
    }
    val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = paletteColors.onAccentColor
        textSize = 11f
        letterSpacing = 0.09f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = paletteColors.textColor
        textSize = 31f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = paletteColors.subTextColor
        textSize = 15f
        fontFeatureSettings = "tnum"
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    val dayPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDark) 0xFF162238.toInt() else 0xFFE6EEFB.toInt()
        style = Paint.Style.FILL
    }
    val dayPillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(paletteColors.accentColor, if (isDark) 145 else 120)
        style = Paint.Style.STROKE
        strokeWidth = 1.0f
    }
    val dayPillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDark) 0xFFDBEAFE.toInt() else 0xFF1E3A8A.toInt()
        textSize = 13.5f
        letterSpacing = 0.09f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = paletteColors.cardColor
        style = Paint.Style.FILL
    }
    val accentStripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    val emptyCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(paletteColors.cardColor, if (isDark) 85 else 115)
        style = Paint.Style.FILL
    }
    val emptyTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(paletteColors.subTextColor, if (isDark) 140 else 155)
        textSize = 12f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    val gapSlotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(paletteColors.cardColor, if (isDark) 42 else 72)
        style = Paint.Style.FILL
    }
    val gapTimePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(paletteColors.subTextColor, if (isDark) 96 else 115)
        textSize = if (days.size >= 6) 9.5f else 10f
        textAlign = Paint.Align.CENTER
        fontFeatureSettings = "tnum"
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    val cardTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = paletteColors.textColor
        textSize = if (days.size >= 6) 14f else 15.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val cardMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = paletteColors.subTextColor
        textSize = if (days.size >= 6) 10.5f else 11f
        fontFeatureSettings = "tnum"
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    val cardTimePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDark) 0xFF9FB3CE.toInt() else paletteColors.subTextColor
        textSize = if (days.size >= 6) 10.5f else 11f
        fontFeatureSettings = "tnum"
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val footerBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = paletteColors.textColor
        textSize = 13f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val footerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = paletteColors.subTextColor
        textSize = 12.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }

    // Cobalt Blue hero badge
    val badgeText = "WEEKLY TIMETABLE"
    val badgeW = badgeTextPaint.measureText(badgeText) + 24f
    val badgeRect = RectF(pad, metrics.headerTop, pad + badgeW, metrics.headerTop + 25f)
    canvas.drawRoundRect(badgeRect, 12.5f, 12.5f, badgeBgPaint)
    val badgeBaseline = badgeRect.centerY() - (badgeTextPaint.descent() + badgeTextPaint.ascent()) / 2f
    canvas.drawText(badgeText, badgeRect.left + 12f, badgeBaseline, badgeTextPaint)

    // Header title & cleaned subtitle (standard hyphen "-")
    val rawTitle = "UniDeck - $cleanSemester Timetable"
    val maxHeaderTextW = metrics.logicalWidth - pad * 2f
    val fittedTitle = TextUtils.ellipsize(
        rawTitle,
        titlePaint,
        maxHeaderTextW,
        TextUtils.TruncateAt.END
    ).toString()
    canvas.drawText(fittedTitle, pad, metrics.headerTop + 63f, titlePaint)

    val subtitleText = formatPosterSubtitle(
        dayCount = days.size,
        classCount = schedules.size,
        subjectCount = distinctCourseCount
    )
    canvas.drawText(subtitleText, pad, metrics.headerTop + 89f, subtitlePaint)

    // Subtle header separator
    canvas.drawLine(pad, metrics.dayHeaderTop - 10f, contentRight, metrics.dayHeaderTop - 10f, dividerPaint)

    // Helper to draw a single balanced schedule card with locked per-course accent bar
    fun drawScheduleCard(x: Float, y: Float, w: Float, slot: ClassScheduleEntity) {
        val cardRect = RectF(x, y, x + w, y + metrics.cardHeight)
        canvas.drawRoundRect(cardRect, metrics.cardRadius, metrics.cardRadius, cardPaint)
        canvas.drawRoundRect(cardRect, metrics.cardRadius, metrics.cardRadius, borderPaint)

        // Left accent bar locked deterministically by normalized course/short-name
        val accentKey = resolvePosterCourseAccentKey(coursesById[slot.courseId], slot.courseId)
        val stripColor = courseAccentMap[accentKey] ?: resolvePosterCourseAccent(slot.courseId, isDark)
        accentStripPaint.color = stripColor
        val stripRect = RectF(x + 9f, y + 11f, x + 13.5f, y + metrics.cardHeight - 11f)
        canvas.drawRoundRect(stripRect, 2.5f, 2.5f, accentStripPaint)

        val textLeft = x + 22f
        val textWidth = (w - 32f).toInt().coerceAtLeast(40)
        val course = coursesById[slot.courseId]
        val primaryLabel = resolveTimetableCardLabel(course, labelMode)
        val metaLine = formatPosterMetaLine(slot)
        val timeStr = formatPosterTimeRange(slot.startTime, slot.endTime, use24Hour)

        val titleLayout = StaticLayout.Builder
            .obtain(primaryLabel, 0, primaryLabel.length, cardTitlePaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(1.5f, 1.0f)
            .setIncludePad(false)
            .setMaxLines(2)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

        val fittedTime = TextUtils.ellipsize(
            timeStr,
            TextPaint(cardTimePaint),
            textWidth.toFloat(),
            TextUtils.TruncateAt.END
        ).toString()

        if (metaLine.isNotEmpty()) {
            canvas.save()
            canvas.translate(textLeft, y + 12f)
            titleLayout.draw(canvas)
            canvas.restore()

            val fittedMeta = TextUtils.ellipsize(
                metaLine,
                TextPaint(cardMetaPaint),
                textWidth.toFloat(),
                TextUtils.TruncateAt.END
            ).toString()
            canvas.drawText(fittedMeta, textLeft, y + metrics.cardHeight - 28f, cardMetaPaint)
            canvas.drawText(fittedTime, textLeft, y + metrics.cardHeight - 12f, cardTimePaint)
        } else {
            // Balance title + time vertically when there is no room/meta line
            val timeMetricsHeight = cardTimePaint.fontSpacing
            val gapBetween = 6f
            val totalBlockHeight = titleLayout.height + gapBetween + timeMetricsHeight
            val blockTop = (y + (metrics.cardHeight - totalBlockHeight) / 2f).coerceAtLeast(y + 10f)

            canvas.save()
            canvas.translate(textLeft, blockTop)
            titleLayout.draw(canvas)
            canvas.restore()

            val timeBaseline = blockTop + titleLayout.height + gapBetween - cardTimePaint.ascent()
            canvas.drawText(fittedTime, textLeft, timeBaseline, cardTimePaint)
        }
    }

    // Equal-width columns (Mon-Fri, plus Sat/Sun only if scheduled)
    days.forEachIndexed { colIdx, day ->
        val x = pad + colIdx * (metrics.columnWidth + metrics.columnGutter)
        val w = metrics.columnWidth

        // Refined navy day header pill with subtle Cobalt Blue border
        val pillRect = RectF(x, metrics.dayHeaderTop, x + w, metrics.dayHeaderTop + metrics.dayHeaderHeight)
        canvas.drawRoundRect(pillRect, 11f, 11f, dayPillPaint)
        canvas.drawRoundRect(pillRect, 11f, 11f, dayPillBorderPaint)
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
        } else if (useAlignedRows) {
            val slotsByRow = daySlots.groupBy { TimetablePosterTimeRow(it.startTime, it.endTime) }
            val lastOccupiedRowIdx = alignedTimeRows.indexOfLast { it in slotsByRow }
            alignedTimeRows.forEachIndexed { rowIdx, timeRow ->
                val y = metrics.cardsTop + rowIdx * (metrics.cardHeight + metrics.cardGap)
                val matchingSlots = slotsByRow[timeRow]
                if (!matchingSlots.isNullOrEmpty()) {
                    drawScheduleCard(x, y, w, matchingSlots.first())
                } else if (rowIdx < lastOccupiedRowIdx) {
                    // Subtle dashed time-slot marker so multi-row gaps look intentional
                    val gapRect = RectF(x, y, x + w, y + metrics.cardHeight)
                    canvas.drawRoundRect(gapRect, metrics.cardRadius, metrics.cardRadius, gapSlotPaint)
                    canvas.drawRoundRect(gapRect, metrics.cardRadius, metrics.cardRadius, gapBorderPaint)
                    val gapTimeLabel = formatPosterTimeRange(timeRow.startTime, timeRow.endTime, use24Hour)
                    val gapBaseline = gapRect.centerY() - (gapTimePaint.descent() + gapTimePaint.ascent()) / 2f
                    canvas.drawText(gapTimeLabel, gapRect.centerX(), gapBaseline, gapTimePaint)
                }
            }
        } else {
            daySlots.forEachIndexed { rowIdx, slot ->
                val y = metrics.cardsTop + rowIdx * (metrics.cardHeight + metrics.cardGap)
                drawScheduleCard(x, y, w, slot)
            }
        }
    }

    // Subtle bottom divider & compact footer ("Made with UniDeck")
    canvas.drawLine(pad, metrics.footerTop, contentRight, metrics.footerTop, dividerPaint)
    val footerCenterY = metrics.footerTop + metrics.footerHeight / 2f + 2f
    accentStripPaint.color = if (isDark) POSTER_ACCENT_SWATCHES_DARK[0] else POSTER_ACCENT_SWATCHES_LIGHT[0]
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

    // Right-aligned subtle semester tag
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
