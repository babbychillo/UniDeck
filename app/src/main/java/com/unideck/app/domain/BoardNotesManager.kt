package com.unideck.app.domain

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.pdf.PdfDocument
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

sealed interface BoardNotesExportAction {
    data class ShowEmptyMessage(val message: String = "No images or snapshots") : BoardNotesExportAction
    data object SaveSingleToGallery : BoardNotesExportAction
    data class EnterSelectionMode(val hint: String = "Tap photos to select (3+ export as PDF)") : BoardNotesExportAction
    data object SaveSelectedToGallerySingle : BoardNotesExportAction
    data class SaveSelectedToGalleryMultiple(val count: Int) : BoardNotesExportAction
    data class ExportSelectedAsPdf(val count: Int) : BoardNotesExportAction
    data object SelectionDisabled : BoardNotesExportAction
}

enum class BoardNotesTutorialOverlayType {
    NONE,
    SNAP_BOARD_INTRO_STEP_1,
    SNAP_BOARD_INTRO_STEP_2,
    HOLD_TO_SELECT_TIP
}

data class BoardNotesTutorialInputs(
    val isOverviewTab: Boolean,
    val isReadOnly: Boolean,
    val isAuditLogVisible: Boolean,
    val isOtherSpotlightActive: Boolean,
    val hasSeenBaselineTutorial: Boolean,
    val isBaselineTutorialEligible: Boolean,
    val hasSeenSnapBoardTutorial: Boolean,
    val isSnapBoardTutorialActive: Boolean = false,
    val hasSeenBoardMultiSelectTutorial: Boolean,
    val isSelectionMode: Boolean,
    val isModalOrSheetOpen: Boolean,
    val photoCount: Int,
    val introStep: Int,
    val snapBoardTargetVisible: Boolean,
    val saveGalleryTargetVisible: Boolean,
    val firstThumbnailTargetVisible: Boolean
)

data class BoardNotesPdfExportResult(
    val fileName: String,
    val pageCount: Int,
    val folderDisplayPath: String = "Downloads/UniDeck/"
)

object BoardNotesManager {
    private const val BOARD_NOTES_DIR = "board_notes"
    private const val TEMP_CAPTURE_DIR = "board_notes_tmp"
    const val UNIDECK_SUBFOLDER = "UniDeck"
    const val MAX_PDF_IMAGE_EDGE_PX = 2000
    private val INVALID_COURSE_CHARS_REGEX = Regex("""[^A-Za-z0-9]+""")
    private val INVALID_PDF_COURSE_CHARS_REGEX = Regex("""[^A-Za-z0-9_-]+""")
    private val DATE_TOKEN_REGEX = Regex("""_([A-Za-z]{3})_(\d{2})([A-Za-z]{3})_Class\d+""")

    fun sanitizeCourseCode(raw: String): String {
        val cleaned = INVALID_COURSE_CHARS_REGEX.replace(raw.trim(), "")
            .take(16)
        return cleaned.ifBlank { "Course" }
    }

    fun sanitizePdfCourseCode(raw: String): String {
        val cleaned = INVALID_PDF_COURSE_CHARS_REGEX.replace(raw.trim().replace(' ', '_'), "")
            .replace(Regex("_+"), "_")
            .trim('_', '-')
            .take(20)
        return cleaned.ifBlank { "Course" }
    }

    fun resolveBoardNotesExportAction(
        totalPhotoCount: Int,
        isSelectionMode: Boolean,
        selectedCount: Int
    ): BoardNotesExportAction {
        if (isSelectionMode) {
            return when {
                selectedCount <= 0 -> BoardNotesExportAction.SelectionDisabled
                selectedCount == 1 -> BoardNotesExportAction.SaveSelectedToGallerySingle
                selectedCount == 2 -> BoardNotesExportAction.SaveSelectedToGalleryMultiple(2)
                else -> BoardNotesExportAction.ExportSelectedAsPdf(selectedCount)
            }
        }
        return when {
            totalPhotoCount <= 0 -> BoardNotesExportAction.ShowEmptyMessage()
            totalPhotoCount == 1 -> BoardNotesExportAction.SaveSingleToGallery
            else -> BoardNotesExportAction.EnterSelectionMode()
        }
    }

    fun resolveBoardNotesTutorialOverlay(inputs: BoardNotesTutorialInputs): BoardNotesTutorialOverlayType {
        if (!inputs.isOverviewTab ||
            inputs.isReadOnly ||
            inputs.isAuditLogVisible ||
            inputs.isOtherSpotlightActive ||
            inputs.isSelectionMode ||
            inputs.isModalOrSheetOpen
        ) {
            return BoardNotesTutorialOverlayType.NONE
        }
        if (inputs.isBaselineTutorialEligible && !inputs.hasSeenBaselineTutorial) {
            return BoardNotesTutorialOverlayType.NONE
        }
        if (!inputs.hasSeenSnapBoardTutorial) {
            if (!inputs.isSnapBoardTutorialActive) {
                return BoardNotesTutorialOverlayType.NONE
            }
            return when (inputs.introStep.coerceIn(0, 1)) {
                0 -> if (inputs.snapBoardTargetVisible) {
                    BoardNotesTutorialOverlayType.SNAP_BOARD_INTRO_STEP_1
                } else {
                    BoardNotesTutorialOverlayType.NONE
                }
                else -> if (inputs.saveGalleryTargetVisible) {
                    BoardNotesTutorialOverlayType.SNAP_BOARD_INTRO_STEP_2
                } else {
                    BoardNotesTutorialOverlayType.NONE
                }
            }
        }
        if (!inputs.hasSeenBoardMultiSelectTutorial &&
            inputs.photoCount >= 2 &&
            inputs.firstThumbnailTargetVisible
        ) {
            return BoardNotesTutorialOverlayType.HOLD_TO_SELECT_TIP
        }
        return BoardNotesTutorialOverlayType.NONE
    }

    fun buildBoardPhotoFileName(
        shortCourse: String,
        date: LocalDate,
        classNumber: Int = 1,
        collisionIndex: Int = 1
    ): String {
        val safeCourse = sanitizeCourseCode(shortCourse)
        val dayStr = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        val dayNum = String.format(Locale.ENGLISH, "%02d", date.dayOfMonth)
        val monthStr = date.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        val safeClass = classNumber.coerceAtLeast(1)
        val suffix = if (collisionIndex <= 1) "" else "_$collisionIndex"
        return "${safeCourse}_${dayStr}_${dayNum}${monthStr}_Class${safeClass}${suffix}.jpg"
    }

    fun buildBoardNotesPdfFileName(
        shortCourse: String,
        dates: List<LocalDate>,
        pageCount: Int,
        fallbackDate: LocalDate = LocalDate.now()
    ): String {
        val safeCourse = sanitizePdfCourseCode(shortCourse)
        val safePages = pageCount.coerceAtLeast(1)
        val sortedDates = if (dates.isEmpty()) listOf(fallbackDate) else dates.sorted()
        val first = sortedDates.first()
        val last = sortedDates.last()
        val firstDay = String.format(Locale.ENGLISH, "%02d", first.dayOfMonth)
        val firstMonth = first.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        val lastDay = String.format(Locale.ENGLISH, "%02d", last.dayOfMonth)
        val lastMonth = last.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        val dateToken = if (first == last) {
            "${firstDay}${firstMonth}${first.year}"
        } else {
            "${firstDay}${firstMonth}-${lastDay}${lastMonth}${last.year}"
        }
        val pageLabel = if (safePages == 1) "1page" else "${safePages}pages"
        return "${safeCourse}_BoardNotes_${dateToken}_${pageLabel}.pdf"
    }

    fun deduplicateFileName(desiredName: String, existingNames: Set<String>): String {
        if (desiredName !in existingNames) return desiredName
        val dotIndex = desiredName.lastIndexOf('.')
        val base = if (dotIndex > 0) desiredName.substring(0, dotIndex) else desiredName
        val ext = if (dotIndex > 0) desiredName.substring(dotIndex) else ""
        var index = 2
        while (true) {
            val candidate = "${base}_${index}${ext}"
            if (candidate !in existingNames) return candidate
            index++
        }
    }

    fun sortPhotosChronologically(photos: List<File>): List<File> =
        photos.sortedWith(
            compareBy<File> { parseDateFromFileName(it.name, it.lastModified()) }
                .thenBy { it.lastModified() }
                .thenBy { it.name.lowercase(Locale.ENGLISH) }
        )

    fun nextAvailableBoardPhotoFile(
        courseDir: File,
        shortCourse: String,
        date: LocalDate,
        classNumber: Int = 1
    ): File {
        var collision = 1
        while (true) {
            val candidate = File(
                courseDir,
                buildBoardPhotoFileName(shortCourse, date, classNumber, collision)
            )
            if (!candidate.exists()) return candidate
            collision++
        }
    }

    fun parseDateFromFileName(fileName: String, fallbackLastModifiedMs: Long): LocalDate {
        val fallbackDate = Instant.ofEpochMilli(fallbackLastModifiedMs)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        val match = DATE_TOKEN_REGEX.find(fileName) ?: return fallbackDate
        val dayOfMonth = match.groupValues[2].toIntOrNull() ?: return fallbackDate
        val monthToken = match.groupValues[3]
        val month = java.time.Month.entries.firstOrNull {
            it.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).equals(monthToken, ignoreCase = true)
        } ?: return fallbackDate
        return runCatching {
            LocalDate.of(fallbackDate.year, month, dayOfMonth)
        }.getOrDefault(fallbackDate)
    }

    fun getCourseDir(context: Context, subjectId: Long): File =
        File(context.filesDir, "$BOARD_NOTES_DIR/$subjectId").apply {
            if (!exists()) mkdirs()
        }

    fun createTempCaptureTarget(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, TEMP_CAPTURE_DIR).apply {
            if (!exists()) mkdirs()
        }
        val tempFile = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
        return tempFile to uri
    }

    fun listPhotosForCourse(context: Context, subjectId: Long): List<File> {
        val dir = File(context.filesDir, "$BOARD_NOTES_DIR/$subjectId")
        if (!dir.isDirectory) return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile && it.length() > 0L && it.extension.equals("jpg", ignoreCase = true) }
            ?.sortedWith(compareByDescending<File> { it.lastModified() }.thenByDescending { it.name })
            .orEmpty()
    }

    fun listPhotosForCourseOnDate(context: Context, subjectId: Long, date: LocalDate): List<File> {
        return listPhotosForCourse(context, subjectId).filter { file ->
            parseDateFromFileName(file.name, file.lastModified()) == date
        }
    }

    suspend fun commitCapturedPhoto(
        context: Context,
        tempFile: File,
        subjectId: Long,
        shortCourse: String,
        date: LocalDate,
        classNumber: Int = 1,
        saveToGallery: Boolean = false
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(tempFile.exists() && tempFile.length() > 0L) { "Captured photo is empty" }
            val courseDir = getCourseDir(context, subjectId)
            val target = nextAvailableBoardPhotoFile(courseDir, shortCourse, date, classNumber)
            FileInputStream(tempFile).use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output, bufferSize = 8192)
                    output.flush()
                }
            }
            runCatching { tempFile.delete() }
            if (saveToGallery) {
                saveImageToUniDeckAlbum(context, target).getOrThrow()
            }
            target
        }
    }

    suspend fun exportPhotosToGallery(
        context: Context,
        photos: List<File>
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            require(photos.isNotEmpty()) { "No images or snapshots" }
            val savedNames = mutableListOf<String>()
            for (photo in photos) {
                val savedName = saveImageToUniDeckAlbum(context, photo).getOrThrow()
                savedNames.add(savedName)
            }
            savedNames
        }
    }

    suspend fun exportPhotosToPdf(
        context: Context,
        photos: List<File>,
        shortCourse: String
    ): Result<BoardNotesPdfExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(photos.isNotEmpty()) { "No snapshots selected" }
            val ordered = sortPhotosChronologically(photos)
            for (file in ordered) {
                require(file.isFile && file.length() > 0L) {
                    "Missing or empty photo: ${file.name}"
                }
            }
            val dates = ordered.map { parseDateFromFileName(it.name, it.lastModified()) }
            val desiredName = buildBoardNotesPdfFileName(
                shortCourse = shortCourse,
                dates = dates,
                pageCount = ordered.size
            )
            val pdfDocument = PdfDocument()
            var pagesAdded = 0
            try {
                for ((index, photoFile) in ordered.withIndex()) {
                    val bitmap = decodeOrientedBitmapForPdf(photoFile)
                        ?: error("Could not decode image: ${photoFile.name}")
                    try {
                        val pageInfo = PdfDocument.PageInfo.Builder(
                            bitmap.width.coerceAtLeast(1),
                            bitmap.height.coerceAtLeast(1),
                            index + 1
                        ).create()
                        val page = pdfDocument.startPage(pageInfo)
                        try {
                            page.canvas.drawBitmap(bitmap, 0f, 0f, null)
                        } finally {
                            pdfDocument.finishPage(page)
                        }
                        pagesAdded++
                    } finally {
                        if (!bitmap.isRecycled) bitmap.recycle()
                    }
                }
                require(pagesAdded > 0) { "No pages could be rendered into PDF" }
                val finalName = writePdfToUniDeckDownloads(context, desiredName) { out ->
                    pdfDocument.writeTo(out)
                    out.flush()
                }
                BoardNotesPdfExportResult(
                    fileName = finalName,
                    pageCount = pagesAdded,
                    folderDisplayPath = "Downloads/UniDeck/"
                )
            } finally {
                pdfDocument.close()
            }
        }
    }

    private fun saveImageToUniDeckAlbum(context: Context, sourceFile: File): Result<String> = runCatching {
        require(sourceFile.isFile && sourceFile.length() > 0L) {
            "Photo file is missing on this device"
        }
        val desiredName = sourceFile.name.ifBlank { "BoardNote_${System.currentTimeMillis()}.jpg" }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val relPath = "${Environment.DIRECTORY_PICTURES}/$UNIDECK_SUBFOLDER"
            val existingNames = queryExistingMediaNames(
                resolver = resolver,
                collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                relativePath = relPath
            )
            val uniqueName = deduplicateFileName(desiredName, existingNames)
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, uniqueName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, relPath)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create image in Gallery")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out, bufferSize = 8192)
                    }
                    out.flush()
                } ?: error("Could not open Gallery output stream")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uniqueName
            } catch (e: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
        } else {
            @Suppress("DEPRECATION")
            val targetDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                UNIDECK_SUBFOLDER
            )
            if (!targetDir.exists() && !targetDir.mkdirs()) {
                error("Could not create Pictures/$UNIDECK_SUBFOLDER folder")
            }
            val existingNames = targetDir.list()?.toSet().orEmpty()
            val uniqueName = deduplicateFileName(desiredName, existingNames)
            val destFile = File(targetDir, uniqueName)
            try {
                FileInputStream(sourceFile).use { input ->
                    FileOutputStream(destFile).use { out ->
                        input.copyTo(out, bufferSize = 8192)
                        out.flush()
                    }
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(destFile.absolutePath),
                    arrayOf("image/jpeg"),
                    null
                )
                uniqueName
            } catch (e: Throwable) {
                runCatching { destFile.delete() }
                throw e
            }
        }
    }

    private fun writePdfToUniDeckDownloads(
        context: Context,
        desiredName: String,
        writer: (OutputStream) -> Unit
    ): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val relPath = "${Environment.DIRECTORY_DOWNLOADS}/$UNIDECK_SUBFOLDER"
            val existingNames = queryExistingMediaNames(
                resolver = resolver,
                collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                relativePath = relPath
            )
            val uniqueName = deduplicateFileName(desiredName, existingNames)
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, uniqueName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, relPath)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create PDF in Downloads/UniDeck/")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    writer(out)
                } ?: error("Could not open PDF output stream")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                return uniqueName
            } catch (e: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
        } else {
            @Suppress("DEPRECATION")
            val targetDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                UNIDECK_SUBFOLDER
            )
            if (!targetDir.exists() && !targetDir.mkdirs()) {
                error("Could not create Downloads/$UNIDECK_SUBFOLDER folder")
            }
            val existingNames = targetDir.list()?.toSet().orEmpty()
            val uniqueName = deduplicateFileName(desiredName, existingNames)
            val destFile = File(targetDir, uniqueName)
            try {
                FileOutputStream(destFile).use { out ->
                    writer(out)
                }
                if (destFile.length() <= 0L) {
                    error("Generated PDF file is empty")
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(destFile.absolutePath),
                    arrayOf("application/pdf"),
                    null
                )
                return uniqueName
            } catch (e: Throwable) {
                runCatching { destFile.delete() }
                throw e
            }
        }
    }

    private fun queryExistingMediaNames(
        resolver: android.content.ContentResolver,
        collection: Uri,
        relativePath: String
    ): Set<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return emptySet()
        return runCatching {
            val names = mutableSetOf<String>()
            val projection = arrayOf(MediaStore.MediaColumns.DISPLAY_NAME)
            val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
            val args = arrayOf(relativePath, "$relativePath/")
            resolver.query(collection, projection, selection, args, null)?.use { cursor ->
                val nameCol = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                if (nameCol >= 0) {
                    while (cursor.moveToNext()) {
                        cursor.getString(nameCol)?.let(names::add)
                    }
                }
            }
            names
        }.getOrDefault(emptySet())
    }

    private fun decodeOrientedBitmapForPdf(file: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / sample > MAX_PDF_IMAGE_EDGE_PX ||
            bounds.outHeight / sample > MAX_PDF_IMAGE_EDGE_PX
        ) {
            sample *= 2
        }

        val raw = try {
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        } catch (_: OutOfMemoryError) {
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample * 2 }
            )
        } ?: return null

        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix().apply {
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> preScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> preScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    postRotate(90f)
                    preScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    postRotate(270f)
                    preScale(-1f, 1f)
                }
                else -> return raw
            }
        }
        val transformed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (transformed !== raw) {
            raw.recycle()
        }
        return transformed
    }

    fun deletePhoto(file: File): Boolean = runCatching {
        if (file.exists()) file.delete() else false
    }.getOrDefault(false)
}
