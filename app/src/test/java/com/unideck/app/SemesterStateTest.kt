package com.unideck.app

import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.ui.UniDeckViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SemesterStateTest {

    @Test
    fun archivedSemesterInSameCalendarYear_isStillReadOnlyLocked() {
        val today = LocalDate.of(2026, 12, 13).toEpochDay()
        val sem2EndedThisYear = SemesterEntity(
            id = 2L,
            name = "Sem II",
            isCurrent = false,
            startDateEpochDay = LocalDate.of(2026, 1, 10).toEpochDay(),
            endDateEpochDay = LocalDate.of(2026, 5, 20).toEpochDay()
        )
        assertTrue(UniDeckViewModel.isSemesterArchived(sem2EndedThisYear, emptySet(), today))
        assertTrue(UniDeckViewModel.isSemesterReadOnlyLocked(sem2EndedThisYear, emptySet(), today))
    }

    @Test
    fun realCurrentSemester_neverPointsToArchivedOrViewedPastSemester() {
        val today = LocalDate.of(2026, 12, 13).toEpochDay()
        val sem1 = SemesterEntity(
            id = 1L,
            name = "Sem I",
            isCurrent = true, // stale flag from viewing past semester
            startDateEpochDay = LocalDate.of(2025, 8, 1).toEpochDay(),
            endDateEpochDay = LocalDate.of(2025, 12, 15).toEpochDay()
        )
        val sem2 = SemesterEntity(
            id = 2L,
            name = "Sem II",
            isCurrent = false,
            startDateEpochDay = LocalDate.of(2026, 1, 10).toEpochDay(),
            endDateEpochDay = LocalDate.of(2026, 5, 20).toEpochDay()
        )
        val sem3Live = SemesterEntity(
            id = 3L,
            name = "Sem III",
            isCurrent = false,
            startDateEpochDay = LocalDate.of(2026, 8, 1).toEpochDay(),
            endDateEpochDay = LocalDate.of(2026, 12, 20).toEpochDay()
        )
        val realCurrentId = UniDeckViewModel.resolveRealCurrentSemesterId(
            semesters = listOf(sem1, sem2, sem3Live),
            completedSemesterIds = setOf(1L),
            todayEpochDay = today
        )
        assertEquals(3L, realCurrentId)
        assertFalse(UniDeckViewModel.isSemesterReadOnlyLocked(sem3Live, setOf(1L), today))
    }
}
