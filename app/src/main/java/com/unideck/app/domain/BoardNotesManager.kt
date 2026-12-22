package com.unideck.app.domain

import android.content.ContentValues
import android.content.Context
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

object BoardNotesManager {
    private const val BOARD_NOTES_DIR = "board_notes"
    private const val TEMP_CAPTURE_DIR = "board_notes_tmp"
    private val INVALID_COURSE_CHARS_REGEX = Regex("""[^A-Za-z0-9]+""")
    private val DATE_TOKEN_REGEX = Regex("""_([A-Za-z]{3})_(\d{2})([A-Za-z]{3})_Class\d+""")

    fun sanitizeCourseCode(raw: String): String {
        val cleaned = INVALID_COURSE_CHARS_REGEX.replace(raw.trim(), "")
            .take(16)
        return cleaned.ifBlank { "Course" }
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
        saveToGallery: Boolean = true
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
                copyToDeviceGallery(context, target, sanitizeCourseCode(shortCourse))
            }
            target
        }
    }

    private fun copyToDeviceGallery(context: Context, sourceFile: File, safeCourse: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        runCatching {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, sourceFile.name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/UniDeck/$safeCourse"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out, bufferSize = 8192)
                }
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
    }

    fun deletePhoto(file: File): Boolean = runCatching {
        if (file.exists()) file.delete() else false
    }.getOrDefault(false)
}
