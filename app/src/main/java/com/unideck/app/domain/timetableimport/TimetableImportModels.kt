package com.unideck.app.domain.timetableimport

import android.graphics.RectF
import androidx.compose.runtime.Immutable
import com.unideck.app.data.local.ComponentType
import java.util.UUID

/**
 * Unified coordinate-tagged text unit extracted from either a digital PDF (PDFBox)
 * or an image / scanned PDF (on-device ML Kit OCR).
 */
data class TextToken(
    val text: String,
    val bounds: RectF,
    val pageIndex: Int = 0
)

enum class ImportSourceType(val label: String) {
    DIGITAL_PDF("Digital PDF"),
    SCANNED_PDF_OCR("Scanned PDF (On-Device OCR)"),
    IMAGE_OCR("Image (On-Device OCR)"),
    AI_JSON("AI JSON")
}

@Immutable
data class ImportedCourseDraft(
    val id: String = UUID.randomUUID().toString(),
    val code: String,
    val name: String,
    val shortName: String,
    val credits: Double = 3.0,
    val professorName: String = "",
    val isLab: Boolean = false,
    val included: Boolean = true,
    val needsReview: Boolean = false,
    val reviewReasons: List<String> = emptyList()
)

@Immutable
data class ImportedSlotDraft(
    val id: String = UUID.randomUUID().toString(),
    val courseDraftId: String,
    val courseCode: String,
    val courseName: String,
    val dayOfWeek: Int, // 1 = Monday .. 7 = Sunday
    val startTime: Int, // Minutes from midnight
    val endTime: Int,   // Minutes from midnight
    val roomNumber: String = "",
    val componentType: String = ComponentType.LECTURE,
    val needsReview: Boolean = false,
    val reviewReasons: List<String> = emptyList()
)

@Immutable
data class TimetableImportResult(
    val courses: List<ImportedCourseDraft>,
    val slots: List<ImportedSlotDraft>,
    val globalRoom: String? = null,
    val suggestedSemesterName: String? = null,
    val sourceType: ImportSourceType,
    val pageCount: Int = 1,
    val warnings: List<String> = emptyList()
) {
    val reviewCount: Int
        get() = courses.count { it.needsReview } + slots.count { it.needsReview }
}
