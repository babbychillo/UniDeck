package com.unideck.app

import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.ui.screens.TimetableLabelMode
import com.unideck.app.ui.screens.TimetablePosterThemeColors
import com.unideck.app.ui.screens.TimetablePosterTimeRow
import com.unideck.app.ui.screens.buildPosterCourseAccentMap
import com.unideck.app.ui.screens.computePosterTimeRows
import com.unideck.app.ui.screens.computeTimetablePosterMetrics
import com.unideck.app.ui.screens.formatPosterSubtitle
import com.unideck.app.ui.screens.formatPosterTimeRange
import com.unideck.app.ui.screens.resolvePosterCourseAccentKey
import com.unideck.app.ui.screens.resolveTimetableCardLabel
import com.unideck.app.ui.screens.resolveTimetablePosterDays
import com.unideck.app.ui.screens.resolveTimetablePosterPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetablePosterExporterTest {

    @Test
    fun `card label prefers shortName then auto-abbreviated title then code fallback`() {
        val customShort = CourseEntity(
            id = 1,
            semesterId = 1,
            code = "CS201",
            name = "Data Structures and Algorithms",
            shortName = "Data Struct"
        )
        assertEquals("Data Struct", resolveTimetableCardLabel(customShort, TimetableLabelMode.SHORT_NAME))
        assertEquals("CS201", resolveTimetableCardLabel(customShort, TimetableLabelMode.COURSE_CODE))

        val autoAbbr = CourseEntity(
            id = 2,
            semesterId = 1,
            code = "EC301",
            name = "Signals and Systems",
            shortName = null
        )
        assertEquals("SS", resolveTimetableCardLabel(autoAbbr, TimetableLabelMode.SHORT_NAME))
        assertEquals("EC301", resolveTimetableCardLabel(autoAbbr, TimetableLabelMode.COURSE_CODE))

        val codeOnly = CourseEntity(
            id = 3,
            semesterId = 1,
            code = "HUM101",
            name = " ",
            shortName = " "
        )
        assertEquals("HUM101", resolveTimetableCardLabel(codeOnly, TimetableLabelMode.SHORT_NAME))
        assertEquals("HUM101", resolveTimetableCardLabel(codeOnly, TimetableLabelMode.COURSE_CODE))

        assertEquals("Class", resolveTimetableCardLabel(null, TimetableLabelMode.SHORT_NAME))
    }

    @Test
    fun `poster defaults to equal 5-column Mon-Fri grid and appends weekend only when scheduled`() {
        val monWed = listOf(
            ClassScheduleEntity(id = 1, courseId = 1, semesterId = 1, dayOfWeek = 1, startTime = 540, endTime = 600),
            ClassScheduleEntity(id = 2, courseId = 2, semesterId = 1, dayOfWeek = 3, startTime = 600, endTime = 660)
        )
        val weekdayDays = resolveTimetablePosterDays(monWed)
        assertEquals(listOf("MON", "TUE", "WED", "THU", "FRI"), weekdayDays.map { it.label })

        val withSat = monWed + ClassScheduleEntity(
            id = 3,
            courseId = 3,
            semesterId = 1,
            dayOfWeek = 6,
            startTime = 600,
            endTime = 660
        )
        assertEquals(6, resolveTimetablePosterDays(withSat).size)

        val metrics5 = computeTimetablePosterMetrics(dayCount = 5, maxSlotsPerDay = 4, scale = 2f)
        assertEquals(2160, metrics5.pixelWidth)
        val totalSpan = metrics5.outerPad * 2f + 5 * metrics5.columnWidth + 4 * metrics5.columnGutter
        assertEquals(metrics5.logicalWidth, totalSpan, 0.01f)
        assertTrue(metrics5.cardHeight >= 90f)
    }

    @Test
    fun `poster time range uses standard hyphens and compact meridiem`() {
        assertEquals("09:00-10:00", formatPosterTimeRange(540, 600, use24Hour = true))
        assertEquals("9:00-10:00 AM", formatPosterTimeRange(540, 600, use24Hour = false))
        assertEquals("11:30 AM-12:30 PM", formatPosterTimeRange(690, 750, use24Hour = false))
        assertEquals("09:00", formatPosterTimeRange(540, 540, use24Hour = true))

        val sample = formatPosterTimeRange(540, 600, use24Hour = false)
        assertFalse(sample.contains("\u2013"))
        assertFalse(sample.contains("\u2014"))
    }

    @Test
    fun `poster subtitle omits Short names or any mode suffix`() {
        val subtitle = formatPosterSubtitle(dayCount = 5, classCount = 18, subjectCount = 7)
        assertEquals("5-day schedule · 18 classes · 7 subjects", subtitle)
        assertFalse(subtitle.contains("Short names", ignoreCase = true))
        assertFalse(subtitle.contains("Course codes", ignoreCase = true))

        assertEquals(
            "5-day schedule · 1 class · 1 subject",
            formatPosterSubtitle(dayCount = 5, classCount = 1, subjectCount = 1)
        )
    }

    @Test
    fun `poster palette uses crisp dark navy with Cobalt Blue hero even for warm inputs`() {
        val warmDarkInput = TimetablePosterThemeColors(
            bgColor = 0xFF1F140E.toInt(),
            cardColor = 0xFF2D1E16.toInt(),
            accentColor = 0xFFD97706.toInt(),
            onAccentColor = 0xFF291600.toInt(),
            textColor = 0xFFFFF7ED.toInt(),
            subTextColor = 0xFFD6B59C.toInt(),
            borderColor = 0xFF4A3327.toInt()
        )
        val resolvedDark = resolveTimetablePosterPalette(warmDarkInput)
        assertEquals(0xFF0B1220.toInt(), resolvedDark.bgColor)
        assertEquals(0xFF131C2E.toInt(), resolvedDark.cardColor)
        assertEquals(0xFF2979FF.toInt(), resolvedDark.accentColor)
        assertEquals(0xFFFFFFFF.toInt(), resolvedDark.onAccentColor)
        assertEquals(0xFF26354D.toInt(), resolvedDark.borderColor)

        val lightInput = warmDarkInput.copy(bgColor = 0xFFFDF6EE.toInt())
        val resolvedLight = resolveTimetablePosterPalette(lightInput)
        assertEquals(0xFFF4F7FC.toInt(), resolvedLight.bgColor)
        assertEquals(0xFF1D64E8.toInt(), resolvedLight.accentColor)
        assertEquals(0xFFFFFFFF.toInt(), resolvedLight.onAccentColor)
    }

    @Test
    fun `poster course accent bar stays deterministic by short name across days and IDs`() {
        val lamMon = CourseEntity(id = 1, semesterId = 1, code = "LAM101", name = "Linear Algebra", shortName = "LAM")
        val lamThuDup = CourseEntity(id = 99, semesterId = 1, code = "LAM101L", name = "Linear Algebra Lab", shortName = "lam")
        val bfm = CourseEntity(id = 2, semesterId = 1, code = "BFM201", name = "Business Finance", shortName = "BFM")
        val sdm = CourseEntity(id = 3, semesterId = 1, code = "SDM301", name = "System Design", shortName = "SDM")

        val schedules = listOf(
            ClassScheduleEntity(id = 1, courseId = 1, semesterId = 1, dayOfWeek = 1, startTime = 540, endTime = 590),
            ClassScheduleEntity(id = 2, courseId = 2, semesterId = 1, dayOfWeek = 2, startTime = 600, endTime = 650),
            ClassScheduleEntity(id = 3, courseId = 3, semesterId = 1, dayOfWeek = 3, startTime = 930, endTime = 980),
            ClassScheduleEntity(id = 4, courseId = 99, semesterId = 1, dayOfWeek = 4, startTime = 540, endTime = 590)
        )
        val coursesById = mapOf(1L to lamMon, 2L to bfm, 3L to sdm, 99L to lamThuDup)
        val accentMap = buildPosterCourseAccentMap(schedules, coursesById, isDark = true)

        assertEquals(3, accentMap.size)
        val lamKey1 = resolvePosterCourseAccentKey(lamMon, 1L)
        val lamKey2 = resolvePosterCourseAccentKey(lamThuDup, 99L)
        assertEquals("LAM", lamKey1)
        assertEquals(lamKey1, lamKey2)
        assertEquals(accentMap[lamKey1], accentMap[lamKey2])
        assertTrue(accentMap["LAM"] != accentMap["BFM"])
        assertTrue(accentMap["BFM"] != accentMap["SDM"])
        assertTrue(accentMap["LAM"] != accentMap["SDM"])
    }

    @Test
    fun `poster time rows align multi-gap columns chronologically`() {
        val schedules = listOf(
            ClassScheduleEntity(id = 1, courseId = 1, semesterId = 1, dayOfWeek = 1, startTime = 540, endTime = 590),
            ClassScheduleEntity(id = 2, courseId = 2, semesterId = 1, dayOfWeek = 3, startTime = 930, endTime = 980),
            ClassScheduleEntity(id = 3, courseId = 3, semesterId = 1, dayOfWeek = 2, startTime = 600, endTime = 650)
        )
        val rows = computePosterTimeRows(schedules)
        assertEquals(
            listOf(
                TimetablePosterTimeRow(540, 590),
                TimetablePosterTimeRow(600, 650),
                TimetablePosterTimeRow(930, 980)
            ),
            rows
        )
    }
}
