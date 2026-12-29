package com.unideck.app

import com.unideck.app.domain.BoardNotesExportAction
import com.unideck.app.domain.BoardNotesManager
import com.unideck.app.domain.BoardNotesTutorialInputs
import com.unideck.app.domain.BoardNotesTutorialOverlayType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

class BoardNotesManagerTest {

    @Test
    fun exportActionRouting_outsideSelectionMode() {
        assertEquals(
            BoardNotesExportAction.ShowEmptyMessage("No images or snapshots"),
            BoardNotesManager.resolveBoardNotesExportAction(
                totalPhotoCount = 0,
                isSelectionMode = false,
                selectedCount = 0
            )
        )
        assertEquals(
            BoardNotesExportAction.SaveSingleToGallery,
            BoardNotesManager.resolveBoardNotesExportAction(
                totalPhotoCount = 1,
                isSelectionMode = false,
                selectedCount = 0
            )
        )
        assertEquals(
            BoardNotesExportAction.EnterSelectionMode("Tap photos to select (3+ export as PDF)"),
            BoardNotesManager.resolveBoardNotesExportAction(
                totalPhotoCount = 2,
                isSelectionMode = false,
                selectedCount = 0
            )
        )
        assertEquals(
            BoardNotesExportAction.EnterSelectionMode("Tap photos to select (3+ export as PDF)"),
            BoardNotesManager.resolveBoardNotesExportAction(
                totalPhotoCount = 5,
                isSelectionMode = false,
                selectedCount = 0
            )
        )
    }

    @Test
    fun exportActionRouting_insideSelectionMode() {
        assertEquals(
            BoardNotesExportAction.SelectionDisabled,
            BoardNotesManager.resolveBoardNotesExportAction(
                totalPhotoCount = 4,
                isSelectionMode = true,
                selectedCount = 0
            )
        )
        assertEquals(
            BoardNotesExportAction.SaveSelectedToGallerySingle,
            BoardNotesManager.resolveBoardNotesExportAction(
                totalPhotoCount = 4,
                isSelectionMode = true,
                selectedCount = 1
            )
        )
        assertEquals(
            BoardNotesExportAction.SaveSelectedToGalleryMultiple(2),
            BoardNotesManager.resolveBoardNotesExportAction(
                totalPhotoCount = 4,
                isSelectionMode = true,
                selectedCount = 2
            )
        )
        assertEquals(
            BoardNotesExportAction.ExportSelectedAsPdf(3),
            BoardNotesManager.resolveBoardNotesExportAction(
                totalPhotoCount = 4,
                isSelectionMode = true,
                selectedCount = 3
            )
        )
        assertEquals(
            BoardNotesExportAction.ExportSelectedAsPdf(7),
            BoardNotesManager.resolveBoardNotesExportAction(
                totalPhotoCount = 7,
                isSelectionMode = true,
                selectedCount = 7
            )
        )
    }

    @Test
    fun pdfFileName_singleDateAndDateRangeAndSanitization() {
        val singleDate = LocalDate.of(2026, 12, 22)
        assertEquals(
            "MN210_BoardNotes_22Dec2026_3pages.pdf",
            BoardNotesManager.buildBoardNotesPdfFileName(
                shortCourse = "MN210",
                dates = listOf(singleDate, singleDate, singleDate),
                pageCount = 3
            )
        )

        val rangeDates = listOf(
            LocalDate.of(2026, 12, 25),
            LocalDate.of(2026, 12, 22),
            LocalDate.of(2026, 12, 24)
        )
        assertEquals(
            "MN-210_CS_BoardNotes_22Dec-25Dec2026_3pages.pdf",
            BoardNotesManager.buildBoardNotesPdfFileName(
                shortCourse = " MN-210 / CS! ",
                dates = rangeDates,
                pageCount = 3
            )
        )

        assertEquals(
            "Course_BoardNotes_22Dec2026_1page.pdf",
            BoardNotesManager.buildBoardNotesPdfFileName(
                shortCourse = "///",
                dates = listOf(singleDate),
                pageCount = 1
            )
        )
    }

    @Test
    fun deduplicateFileName_appendsIncrementingSuffix() {
        val existing = setOf(
            "MN210_BoardNotes_22Dec2026_3pages.pdf",
            "MN210_BoardNotes_22Dec2026_3pages_2.pdf"
        )
        assertEquals(
            "MN210_BoardNotes_22Dec2026_3pages_3.pdf",
            BoardNotesManager.deduplicateFileName("MN210_BoardNotes_22Dec2026_3pages.pdf", existing)
        )
        assertEquals(
            "MN210_Tue_22Dec_Class1.jpg",
            BoardNotesManager.deduplicateFileName("MN210_Tue_22Dec_Class1.jpg", existing)
        )
    }

    @Test
    fun sortPhotosChronologically_ordersOldestToNewest() {
        val tempDir = kotlin.io.path.createTempDirectory(prefix = "board_notes_sort_test_").toFile()
        try {
            val d1 = LocalDate.of(2026, 12, 20)
            val d2 = LocalDate.of(2026, 12, 22)
            val d3 = LocalDate.of(2026, 12, 25)
            val f1 = File(tempDir, "MN210_Sun_20Dec_Class1.jpg").apply {
                writeBytes(byteArrayOf(1))
                setLastModified(d1.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
            }
            val f2 = File(tempDir, "MN210_Tue_22Dec_Class1.jpg").apply {
                writeBytes(byteArrayOf(2))
                setLastModified(d2.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
            }
            val f3 = File(tempDir, "MN210_Fri_25Dec_Class1.jpg").apply {
                writeBytes(byteArrayOf(3))
                setLastModified(d3.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
            }
            val sorted = BoardNotesManager.sortPhotosChronologically(listOf(f3, f1, f2))
            assertEquals(listOf(f1, f2, f3), sorted)
            assertTrue(sorted.first().name.contains("20Dec"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun baseTutorialInputs() = BoardNotesTutorialInputs(
        isOverviewTab = true,
        isReadOnly = false,
        isAuditLogVisible = false,
        isOtherSpotlightActive = false,
        hasSeenBaselineTutorial = true,
        isBaselineTutorialEligible = true,
        hasSeenSnapBoardTutorial = false,
        isSnapBoardTutorialActive = false,
        hasSeenBoardMultiSelectTutorial = false,
        isSelectionMode = false,
        isModalOrSheetOpen = false,
        photoCount = 0,
        introStep = 0,
        snapBoardTargetVisible = true,
        saveGalleryTargetVisible = true,
        firstThumbnailTargetVisible = true
    )

    @Test
    fun tutorialGating_blockedWhileBaselineUnseenOrNotOptedIn() {
        assertEquals(
            BoardNotesTutorialOverlayType.NONE,
            BoardNotesManager.resolveBoardNotesTutorialOverlay(
                baseTutorialInputs().copy(
                    hasSeenBaselineTutorial = false,
                    isBaselineTutorialEligible = true,
                    isSnapBoardTutorialActive = true
                )
            )
        )
        assertEquals(
            BoardNotesTutorialOverlayType.NONE,
            BoardNotesManager.resolveBoardNotesTutorialOverlay(
                baseTutorialInputs().copy(
                    isOtherSpotlightActive = true,
                    isSnapBoardTutorialActive = true
                )
            )
        )
        // Must NOT auto-launch after Baseline finishes unless user explicitly taps the trigger icon.
        assertEquals(
            BoardNotesTutorialOverlayType.NONE,
            BoardNotesManager.resolveBoardNotesTutorialOverlay(
                baseTutorialInputs().copy(
                    hasSeenBaselineTutorial = true,
                    isBaselineTutorialEligible = false,
                    isSnapBoardTutorialActive = false
                )
            )
        )
        assertEquals(
            BoardNotesTutorialOverlayType.SNAP_BOARD_INTRO_STEP_1,
            BoardNotesManager.resolveBoardNotesTutorialOverlay(
                baseTutorialInputs().copy(
                    hasSeenBaselineTutorial = false,
                    isBaselineTutorialEligible = false,
                    isSnapBoardTutorialActive = true
                )
            )
        )
    }

    @Test
    fun tutorialGating_introStepsAndMultiSelectDeferredTip() {
        assertEquals(
            BoardNotesTutorialOverlayType.SNAP_BOARD_INTRO_STEP_1,
            BoardNotesManager.resolveBoardNotesTutorialOverlay(
                baseTutorialInputs().copy(introStep = 0, isSnapBoardTutorialActive = true)
            )
        )
        assertEquals(
            BoardNotesTutorialOverlayType.SNAP_BOARD_INTRO_STEP_2,
            BoardNotesManager.resolveBoardNotesTutorialOverlay(
                baseTutorialInputs().copy(introStep = 1, isSnapBoardTutorialActive = true)
            )
        )
        assertEquals(
            BoardNotesTutorialOverlayType.NONE,
            BoardNotesManager.resolveBoardNotesTutorialOverlay(
                baseTutorialInputs().copy(
                    hasSeenSnapBoardTutorial = true,
                    hasSeenBoardMultiSelectTutorial = false,
                    photoCount = 1
                )
            )
        )
        assertEquals(
            BoardNotesTutorialOverlayType.HOLD_TO_SELECT_TIP,
            BoardNotesManager.resolveBoardNotesTutorialOverlay(
                baseTutorialInputs().copy(
                    hasSeenSnapBoardTutorial = true,
                    hasSeenBoardMultiSelectTutorial = false,
                    photoCount = 2
                )
            )
        )
        assertEquals(
            BoardNotesTutorialOverlayType.NONE,
            BoardNotesManager.resolveBoardNotesTutorialOverlay(
                baseTutorialInputs().copy(
                    hasSeenSnapBoardTutorial = true,
                    hasSeenBoardMultiSelectTutorial = true,
                    photoCount = 4
                )
            )
        )
    }

    @Test
    fun tutorialGating_blockedWhenSelectionModeModalOrOffscreen() {
        assertEquals(
            BoardNotesTutorialOverlayType.NONE,
            BoardNotesManager.resolveBoardNotesTutorialOverlay(
                baseTutorialInputs().copy(isSelectionMode = true)
            )
        )
        assertEquals(
            BoardNotesTutorialOverlayType.NONE,
            BoardNotesManager.resolveBoardNotesTutorialOverlay(
                baseTutorialInputs().copy(isModalOrSheetOpen = true)
            )
        )
        assertEquals(
            BoardNotesTutorialOverlayType.NONE,
            BoardNotesManager.resolveBoardNotesTutorialOverlay(
                baseTutorialInputs().copy(
                    snapBoardTargetVisible = false,
                    isSnapBoardTutorialActive = true
                )
            )
        )
        assertEquals(
            BoardNotesTutorialOverlayType.NONE,
            BoardNotesManager.resolveBoardNotesTutorialOverlay(
                baseTutorialInputs().copy(
                    introStep = 1,
                    saveGalleryTargetVisible = false,
                    isSnapBoardTutorialActive = true
                )
            )
        )
    }
}
