package com.unideck.app

import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.AttendanceStatusRule
import com.unideck.app.data.local.AttendanceStatusRules
import com.unideck.app.data.local.ComponentType
import com.unideck.app.domain.AcademicCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class AttendanceStatusRulesTest {

    private fun log(id: Long, epochDay: Long, status: String, component: String = ComponentType.LECTURE) =
        AttendanceLogEntity(
            id = id,
            courseId = 1L,
            dateEpochDay = epochDay,
            status = status,
            componentType = component
        )

    @Test
    fun normalize_preservesExtendedAndLegacyDutyLeaveStatuses() {
        assertEquals(AttendanceStatus.DUTY_LEAVE, AttendanceStatus.normalize("DUTY_LEAVE"))
        assertEquals(AttendanceStatus.DUTY_LEAVE, AttendanceStatus.normalize("duty_leave"))
        assertEquals(AttendanceStatus.MEDICAL_LEAVE, AttendanceStatus.normalize("medical_leave"))
        assertEquals(AttendanceStatus.EXTRA_CLASS, AttendanceStatus.normalize("extra_class"))
        assertEquals(AttendanceStatus.LATE_PARTIAL, AttendanceStatus.normalize("late_partial"))
    }

    @Test
    fun defaultRules_dutyCountsAsPresent_medicalExcluded_extraAddsAndCountsAsPresent() {
        val rules = AttendanceStatusRules.DEFAULT
        assertTrue(AttendanceStatus.isAttended(AttendanceStatus.DUTY_LEAVE, rules))
        assertTrue(AttendanceStatus.isCounted(AttendanceStatus.DUTY_LEAVE, rules))
        assertFalse(AttendanceStatus.isCounted(AttendanceStatus.MEDICAL_LEAVE, rules))
        assertTrue(AttendanceStatus.isAttended(AttendanceStatus.EXTRA_CLASS, rules))
        assertTrue(AttendanceStatus.isCounted(AttendanceStatus.EXTRA_CLASS, rules))

        val day = LocalDate.of(2026, 11, 2).toEpochDay()
        val logs = listOf(
            log(1, day, AttendanceStatus.PRESENT),
            log(2, day + 1, AttendanceStatus.DUTY_LEAVE),
            log(3, day + 2, AttendanceStatus.MEDICAL_LEAVE), // excluded
            log(4, day + 3, AttendanceStatus.EXTRA_CLASS),
            log(5, day + 4, AttendanceStatus.ABSENT)
        )
        val stats = AcademicCalculator.computeAttendanceStats(
            logs = logs,
            thresholdPercent = 75,
            statusRules = rules
        )
        // Present=3 (PRE + DL + EXT), Absent=1, Excluded=1 (MED), Total=4 -> 75.0%
        assertEquals(3, stats.present)
        assertEquals(1, stats.absent)
        assertEquals(1, stats.cancelled)
        assertEquals(4, stats.totalCounted)
        assertEquals(75.0, stats.percentage, 0.001)
        assertEquals(0, stats.safeBunks)
        assertEquals(0, stats.classesNeeded)
    }

    @Test
    fun customRules_medicalAsAbsent_dutyExcluded_lateAsAbsent() {
        val rules = AttendanceStatusRules(
            medicalLeave = AttendanceStatusRule.COUNTS_AS_ABSENT,
            dutyLeave = AttendanceStatusRule.EXCLUDED,
            extraClass = AttendanceStatusRule.COUNTS_AS_PRESENT,
            latePartial = AttendanceStatusRule.COUNTS_AS_ABSENT,
            enableLatePartial = true
        )
        val day = LocalDate.of(2026, 11, 2).toEpochDay()
        val logs = listOf(
            log(1, day, AttendanceStatus.PRESENT),
            log(2, day + 1, AttendanceStatus.DUTY_LEAVE),     // excluded
            log(3, day + 2, AttendanceStatus.MEDICAL_LEAVE),  // absent
            log(4, day + 3, AttendanceStatus.LATE_PARTIAL),   // absent
            log(5, day + 4, AttendanceStatus.EXTRA_CLASS)     // present
        )
        val stats = AcademicCalculator.computeAttendanceStats(
            logs = logs,
            thresholdPercent = 75,
            statusRules = rules
        )
        // Present=2 (PRE + EXT), Absent=2 (MED + LATE), Excluded=1 (DL), Total=4 -> 50.0%
        assertEquals(2, stats.present)
        assertEquals(2, stats.absent)
        assertEquals(1, stats.cancelled)
        assertEquals(4, stats.totalCounted)
        assertEquals(50.0, stats.percentage, 0.001)
        assertEquals(4, stats.classesNeeded)
    }

    @Test
    fun streak_skipsExcludedAndBreaksOnAbsentRule() {
        val day = LocalDate.of(2026, 11, 1).toEpochDay()
        val logs = listOf(
            log(1, day, AttendanceStatus.ABSENT),
            log(2, day + 1, AttendanceStatus.PRESENT),
            log(3, day + 2, AttendanceStatus.MEDICAL_LEAVE), // excluded -> skipped
            log(4, day + 3, AttendanceStatus.DUTY_LEAVE),    // present -> +1
            log(5, day + 4, AttendanceStatus.CANCELLED),     // excluded -> skipped
            log(6, day + 5, AttendanceStatus.EXTRA_CLASS)    // present -> +1
        )
        assertEquals(3, AcademicCalculator.computeCurrentStreak(logs, AttendanceStatusRules.DEFAULT))

        val strictRules = AttendanceStatusRules(extraClass = AttendanceStatusRule.COUNTS_AS_ABSENT)
        assertEquals(0, AcademicCalculator.computeCurrentStreak(logs, strictRules))
    }

    @Test
    fun monthlyTrendWeekdayAndComponentRespectRules() {
        val date = LocalDate.of(2026, 11, 2) // Monday
        val logs = listOf(
            log(1, date.toEpochDay(), AttendanceStatus.DUTY_LEAVE, ComponentType.LECTURE),
            log(2, date.plusDays(1).toEpochDay(), AttendanceStatus.MEDICAL_LEAVE, ComponentType.LECTURE),
            log(3, date.plusDays(2).toEpochDay(), AttendanceStatus.ABSENT, ComponentType.LECTURE)
        )
        val monthPct = AcademicCalculator.computeMonthlyPercentage(
            logs = logs,
            month = YearMonth.of(2026, 11),
            statusRules = AttendanceStatusRules.DEFAULT
        )
        assertEquals(50.0, monthPct ?: -1.0, 0.001)

        val trend = AcademicCalculator.computeTrendPoints(logs, statusRules = AttendanceStatusRules.DEFAULT)
        assertEquals(2, trend.size)
        assertEquals(100.0, trend.first().cumulativePercentage, 0.001)
        assertEquals(50.0, trend.last().cumulativePercentage, 0.001)

        val breakdowns = AcademicCalculator.computeComponentBreakdowns(logs, emptyList(), AttendanceStatusRules.DEFAULT)
        val lecture = breakdowns.first { it.componentType == ComponentType.LECTURE }
        assertEquals(1, lecture.timetablePresent)
        assertEquals(2, lecture.timetableTotal)
    }
}
