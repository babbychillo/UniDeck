package com.unideck.app.domain

import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.resolveLiveSemester
import java.time.LocalDate

/**
 * Cleanly separates the three semester state concepts:
 * 1. [currentSemester]: the REAL current semester (active by dates covering today, or user selection / fallback).
 * 2. [viewedSemester]: the semester currently being viewed in the UI (falls back to [currentSemester]).
 * 3. [isViewedArchived] / [isViewedLocked]: whether the viewed semester is archived (ended in the past
 *    or explicitly marked completed) and whether it is currently read-only locked.
 */
data class SemesterUiState(
    val currentSemester: SemesterEntity?,
    val viewedSemester: SemesterEntity?,
    val isViewedArchived: Boolean,
    val isViewedLocked: Boolean
) {
    val isViewingDifferentSemester: Boolean
        get() = viewedSemester != null && currentSemester != null && viewedSemester.id != currentSemester.id

    /** True only when [semesterId] is the REAL current semester (never a viewed archived semester). */
    fun isRealCurrent(semesterId: Long): Boolean = currentSemester?.id == semesterId
}

object SemesterStateResolver {

    /** Resolves the REAL current semester (never affected by which semester is being viewed). */
    fun resolveCurrentSemester(
        semesters: List<SemesterEntity>,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): SemesterEntity? = semesters.resolveLiveSemester(todayEpochDay)

    /** Resolves the semester currently being viewed, falling back to [currentSemester]. */
    fun resolveViewedSemester(
        semesters: List<SemesterEntity>,
        viewedSemesterId: Long?,
        currentSemester: SemesterEntity? = resolveCurrentSemester(semesters)
    ): SemesterEntity? {
        if (viewedSemesterId == null) return currentSemester
        return semesters.firstOrNull { it.id == viewedSemesterId } ?: currentSemester
    }

    /** True iff [semester] ended before [todayEpochDay] or is explicitly marked completed/archived. */
    fun isArchived(
        semester: SemesterEntity,
        completedSemesterIds: Set<Long>,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): Boolean {
        val endedInPast = semester.endDateEpochDay != null && semester.endDateEpochDay < todayEpochDay
        return endedInPast || semester.id in completedSemesterIds
    }

    /**
     * Unified lock rule shared by ALL archived semesters:
     * - Archived and not in [unlockedSemesterIds] -> read-only locked (`true`).
     * - Archived and explicitly in [unlockedSemesterIds] -> unlocked for the session (`false`).
     * - Non-archived -> always editable (`false`).
     */
    fun isReadOnlyLocked(
        semester: SemesterEntity,
        completedSemesterIds: Set<Long>,
        unlockedSemesterIds: Set<Long> = emptySet(),
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): Boolean {
        if (!isArchived(semester, completedSemesterIds, todayEpochDay)) return false
        return semester.id !in unlockedSemesterIds
    }

    /** Resolves the full separated [SemesterUiState]. */
    fun resolve(
        semesters: List<SemesterEntity>,
        viewedSemesterId: Long?,
        completedSemesterIds: Set<Long>,
        unlockedSemesterIds: Set<Long> = emptySet(),
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): SemesterUiState {
        val current = resolveCurrentSemester(semesters, todayEpochDay)
        val viewed = resolveViewedSemester(semesters, viewedSemesterId, current)
        val archived = viewed != null && isArchived(viewed, completedSemesterIds, todayEpochDay)
        val locked = viewed != null && isReadOnlyLocked(viewed, completedSemesterIds, unlockedSemesterIds, todayEpochDay)
        return SemesterUiState(
            currentSemester = current,
            viewedSemester = viewed,
            isViewedArchived = archived,
            isViewedLocked = locked
        )
    }
}
