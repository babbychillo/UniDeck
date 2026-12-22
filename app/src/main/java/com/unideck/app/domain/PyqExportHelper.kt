package com.unideck.app.domain

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.OutputStream

object PyqExportHelper {
    const val STREAM_BUFFER_BYTES = 8192
    private val INVALID_CHARS_REGEX = Regex("""[^A-Za-z0-9._-]+""")
    private val INVALID_DIR_CHARS_REGEX = Regex("""[^A-Za-z0-9_-]+""")

    fun sanitizeCourseFolder(raw: String): String {
        val cleaned = INVALID_DIR_CHARS_REGEX.replace(raw.trim(), "")
            .take(24)
        return cleaned.ifBlank { "General" }
    }

    fun resolveMimeType(fileName: String, fileType: String = ""): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "pdf" -> "application/pdf"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            else -> if (fileType.equals("PDF", ignoreCase = true)) "application/pdf" else "image/jpeg"
        }
    }

    fun buildExportFileName(
        title: String,
        yearTag: String,
        sourceFileName: String
    ): String {
        val ext = sourceFileName.substringAfterLast('.', "pdf")
            .lowercase()
            .takeIf { it in setOf("pdf", "jpg", "jpeg", "png") }
            ?: "pdf"
        val cleanTitle = INVALID_CHARS_REGEX
            .replace(title.trim().replace(' ', '_'), "_")
            .replace(Regex("_+"), "_")
            .trim('_', '.')
            .take(48)
            .ifBlank { "PYQ_Paper" }
        val cleanYear = INVALID_CHARS_REGEX
            .replace(yearTag.trim().replace(' ', '_'), "")
            .trim('_', '.')
            .take(16)
        val baseName = if (cleanYear.isNotEmpty() && !cleanTitle.contains(cleanYear, ignoreCase = true)) {
            "${cleanTitle}_${cleanYear}"
        } else {
            cleanTitle
        }
        return "$baseName.$ext"
    }

    suspend fun exportToDownloads(
        context: Context,
        sourceFile: File,
        courseCode: String,
        title: String,
        yearTag: String,
        fileType: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(sourceFile.isFile && sourceFile.length() > 0L) {
                "Source PYQ file is missing on this device"
            }
            require(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "Use SAF picker on Android 9 and below"
            }
            val safeFolder = sanitizeCourseFolder(courseCode)
            val exportName = buildExportFileName(title, yearTag, sourceFile.name)
            val mimeType = resolveMimeType(sourceFile.name, fileType)
            val relPath = "${Environment.DIRECTORY_DOWNLOADS}/UniDeck/$safeFolder/"

            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, exportName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, relPath)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val targetUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create file in Downloads")
            try {
                resolver.openOutputStream(targetUri)?.use { out ->
                    streamFile(sourceFile, out)
                } ?: error("Could not open Downloads output stream")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(targetUri, values, null, null)
                "Downloads/UniDeck/$safeFolder"
            } catch (e: Throwable) {
                runCatching { resolver.delete(targetUri, null, null) }
                throw e
            }
        }
    }

    suspend fun exportToUri(
        context: Context,
        sourceFile: File,
        destinationUri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(sourceFile.isFile && sourceFile.length() > 0L) {
                "Source PYQ file is missing on this device"
            }
            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                streamFile(sourceFile, out)
            } ?: error("Could not open destination file")
        }
    }

    private fun streamFile(sourceFile: File, outputStream: OutputStream) {
        val buffer = ByteArray(STREAM_BUFFER_BYTES)
        FileInputStream(sourceFile).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                outputStream.write(buffer, 0, read)
            }
            outputStream.flush()
        }
    }
}
