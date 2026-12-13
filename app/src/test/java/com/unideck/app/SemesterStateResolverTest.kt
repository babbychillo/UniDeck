package com.unideck.app

import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.domain.SemesterStateResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SemesterStateResolverTest {

    private val today = LocalDate.of(2026, 12, 13).toEpochDay()

    private val prevYearArchived = SemesterEntity(
        id = 1L,
        name = "Sem 1 (2025)",
        isCurrent = false,
        startDateEpochDay = LocalDate.of(2025, 1, 10).toEpochDay(),
        endDateEpochDay = LocalDate.of(2025, 5, 20).toEpochDay()
    )

    private val sameYearArchived = SemesterEntity(
        id = 2L,
        name = "Sem 2 (2026)",
        isCurrent = false,
        startDateEpochDay = LocalDate.of(2026, 1, 10).toEpochDay(),
        endDateEpochDay = LocalDate.of(2026, 5, 20).toEpochDay()
    )

    private val realCurrent = SemesterEntity(
        id = 3L,
        name = "Sem 3 (Fall 2026)",
        isCurrent = true,
        startDateEpochDay = LocalDate.of(2026, 8, 1).toEpochDay(),
        endDateEpochDay = LocalDate.of(2026, 12, 20).toEpochDay()
    )

    private val allSemesters = listOf(prevYearArchived, sameYearArchived, realCurrent)

    @Test
    fun viewingRealCurrentSemesterIsActiveAndEditable() {
        val state = SemesterStateResolver.resolve(
            semesters = allSemesters,
            viewedSemesterId = null,
            completedSemesterIds = emptySet(),
            unlockedSemesterIds = emptySet(),
            todayEpochDay = today
        )

        assertEquals(realCurrent, state.currentSemester)
        assertEquals(realCurrent, state.viewedSemester)
        assertFalse(state.isViewingDifferentSemester)
        assertFalse(state.isViewedArchived)
        assertFalse(state.isViewedLocked)
        assertTrue(state.isRealCurrent(realCurrent.id))
        assertFalse(state.isRealCurrent(sameYearArchived.id))
    }

    @Test
    fun viewingArchivedSemesterNeverChangesRealCurrentSemester() {
        val state = SemesterStateResolver.resolve(
            semesters = allSemesters,
            viewedSemesterId = sameYearArchived.id,
            completedSemesterIds = emptySet(),
            unlockedSemesterIds = emptySet(),
            todayEpochDay = today
        )

        assertEquals(realCurrent, state.currentSemester)
        assertEquals(sameYearArchived, state.viewedSemester)
        assertTrue(state.isViewingDifferentSemester)
        assertTrue(state.isRealCurrent(realCurrent.id))
        assertFalse(state.isRealCurrent(sameYearArchived.id))
        assertTrue(state.isViewedArchived)
        assertTrue(state.isViewedLocked)
    }

    @Test
    fun allArchivedSemestersShareSameDefaultLockStateRegardlessOfYear() {
        val prevYearLocked = SemesterStateResolver.isReadOnlyLocked(
            semester = prevYearArchived,
            completedSemesterIds = emptySet(),
            unlockedSemesterIds = emptySet(),
            todayEpochDay = today
        )
        val sameYearLocked = SemesterStateResolver.isReadOnlyLocked(
            semester = sameYearArchived,
            completedSemesterIds = emptySet(),
            unlockedSemesterIds = emptySet(),
            todayEpochDay = today
        )
        val manuallyCompletedLocked = SemesterStateResolver.isReadOnlyLocked(
            semester = realCurrent,
            completedSemesterIds = setOf(realCurrent.id),
            unlockedSemesterIds = emptySet(),
            todayEpochDay = today
        )

        assertTrue(prevYearLocked)
        assertTrue(sameYearLocked)
        assertTrue(manuallyCompletedLocked)
    }

    @Test
    fun unlockingArchivedSemesterEnablesEditingWhileKeepingArchivedStatus() {
        val unlockedState = SemesterStateResolver.resolve(
            semesters = allSemesters,
            viewedSemesterId = sameYearArchived.id,
            completedSemesterIds = emptySet(),
            unlockedSemesterIds = setOf(sameYearArchived.id),
            todayEpochDay = today
        )

        assertTrue(unlockedState.isViewedArchived)
        assertFalse(unlockedState.isViewedLocked)
        assertFalse(unlockedState.isRealCurrent(sameYearArchived.id))
        assertTrue(unlockedState.isRealCurrent(realCurrent.id))

        // Unlocking one archived semester does not unlock another archived semester
        val otherArchivedState = SemesterStateResolver.resolve(
            semesters = allSemesters,
            viewedSemesterId = prevYearArchived.id,
            completedSemesterIds = emptySet(),
            unlockedSemesterIds = setOf(sameYearArchived.id),
            todayEpochDay = today
        )
        assertTrue(otherArchivedState.isViewedArchived)
        assertTrue(otherArchivedState.isViewedLocked)
    }

    @Test
    fun deletingOrMissingViewedSemesterFallsBackToRealCurrent() {
        val state = SemesterStateResolver.resolve(
            semesters = allSemesters,
            viewedSemesterId = 999L,
            completedSemesterIds = emptySet(),
            unlockedSemesterIds = emptySet(),
            todayEpochDay = today
        )

        assertEquals(realCurrent, state.currentSemester)
        assertEquals(realCurrent, state.viewedSemester)
        assertFalse(state.isViewingDifferentSemester)
        assertFalse(state.isViewedArchived)
        assertFalse(state.isViewedLocked)
    }

    @Test
    fun dateBoundCurrentSemesterWinsOverStaleIsCurrentFlag() {
        val staleFlagged = prevYearArchived.copy(isCurrent = true)
        val liveByDate = realCurrent.copy(isCurrent = false)
        val current = SemesterStateResolver.resolveCurrentSemester(
            semesters = listOf(staleFlagged, liveByDate),
            todayEpochDay = today
        )

        assertEquals(liveByDate, current)
    }

    @Test
    fun manuallyCompletingAndReopeningTransitionsArchivedAndLockState() {
        val completed = SemesterStateResolver.resolve(
            semesters = allSemesters,
            viewedSemesterId = realCurrent.id,
            completedSemesterIds = setOf(realCurrent.id),
            unlockedSemesterIds = emptySet(),
            todayEpochDay = today
        )
        assertTrue(completed.isViewedArchived)
        assertTrue(completed.isViewedLocked)

        val reopened = SemesterStateResolver.resolve(
            semesters = allSemesters,
            viewedSemesterId = realCurrent.id,
            completedSemesterIds = emptySet(),
            unlockedSemesterIds = emptySet(),
            todayEpochDay = today
        )
        assertFalse(reopened.isViewedArchived)
        assertFalse(reopened.isViewedLocked)
    }
}
