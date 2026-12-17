package com.unideck.app

import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.ExamType
import com.unideck.app.data.local.OneOffClassEntity
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.IcsCalendarExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IcsAndWhatIfTest {

    @Test
    fun `ics exporter generates valid VCALENDAR with exam and extra class events`() {
        val course = CourseEntity(id = 5L, semesterId = 1L, code = "CS204", name = "Data Structures")
        val exams = listOf(
            ExamDateEntity(
                id = 1L,
                semesterId = 1L,
                startDateEpochDay = 20500L,
                endDateEpochDay = 20500L,
                type = ExamType.MID_SEM.name,
                label = "CS204"
            )
        )
        val extras = listOf(
            OneOffClassEntity(
                id = 2L,
                semesterId = 1L,
                courseId = 5L,
                dateEpochDay = 20490L,
                startTime = 600,
                endTime = 660,
                note = "Makeup lab"
            )
        )

        val ics = IcsCalendarExporter.buildIcsContent(
            calendarName = "Spring 2026",
            exams = exams,
            extraClasses = extras,
            coursesById = mapOf(5L to course)
        )
        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("SUMMARY:Mid-Sem: CS204"))
        assertTrue(ics.contains("SUMMARY:Extra Class: CS204 • Data Structures"))
        assertTrue(ics.contains("DESCRIPTION:Makeup lab"))
        assertTrue(ics.contains("END:VCALENDAR"))
    }

    @Test
    fun `what-if score target calculator computes achievable, secured, and unreachable targets`() {
        val achievable = AcademicCalculator.computeWhatIfScoreTarget(
            earnedMarks = 35f,
            completedWeightMax = 50f,
            remainingWeightMax = 50f,
            targetOverallPercent = 80f
        )
        assertTrue(achievable.isAchievable)
        assertFalse(achievable.isAlreadySecured)
        assertEquals(45f, achievable.requiredMarksOnRemaining, 0.01f)
        assertEquals(90f, achievable.requiredPercentOnRemaining, 0.01f)

        val secured = AcademicCalculator.computeWhatIfScoreTarget(
            earnedMarks = 45f,
            completedWeightMax = 50f,
            remainingWeightMax = 50f,
            targetOverallPercent = 40f
        )
        assertTrue(secured.isAlreadySecured)
        assertTrue(secured.isAchievable)

        val unreachable = AcademicCalculator.computeWhatIfScoreTarget(
            earnedMarks = 20f,
            completedWeightMax = 50f,
            remainingWeightMax = 50f,
            targetOverallPercent = 90f
        )
        assertFalse(unreachable.isAchievable)
        assertEquals(70f, unreachable.maxPossiblePercent, 0.01f)
    }
}
