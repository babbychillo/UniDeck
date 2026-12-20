package com.unideck.app.domain

import java.io.File

enum class TimetableImageFormat(val mimeType: String, val canonicalExtension: String) {
    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png")
}

sealed class TimetableImageValidationResult {
    data class Valid(
        val format: TimetableImageFormat,
        val normalizedExtension: String
    ) : TimetableImageValidationResult()

    data class Invalid(val message: String) : TimetableImageValidationResult()
}

/**
 * Pure-Kotlin validator for UniDeck's offline per-semester official timetable images.
 * Explicitly supports `.jpg`, `.jpeg`, and `.png` (case-insensitive) and rejects
 * unsupported or spoofed formats before anything is persisted.
 */
object TimetableImageValidator {
    val SUPPORTED_EXTENSIONS: Set<String> = setOf("jpg", "jpeg", "png")
    val SUPPORTED_MIME_TYPES: Set<String> = setOf("image/jpeg", "image/png")

    const val UNSUPPORTED_FORMAT_MESSAGE =
        "Unsupported image format. Please choose a valid JPG, JPEG, or PNG image."
    const val CORRUPTED_FILE_MESSAGE =
        "Selected image could not be decoded or appears corrupted."

    private val PNG_MAGIC = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )

    fun extractExtension(displayName: String?): String? {
        val name = displayName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val dotIndex = name.lastIndexOf('.')
        if (dotIndex < 0 || dotIndex == name.lastIndex) return null
        return name.substring(dotIndex + 1).lowercase()
    }

    fun isSupportedExtension(extension: String?): Boolean =
        extension != null && extension.lowercase() in SUPPORTED_EXTENSIONS

    fun isSupportedMimeType(mimeType: String?): Boolean {
        val normalized = mimeType?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return false
        return normalized in SUPPORTED_MIME_TYPES
    }

    fun isSupportedImageFile(file: File): Boolean =
        isSupportedExtension(file.extension)

    /**
     * Checks whether the header bytes match a JPEG (`FF D8 FF`) or PNG
     * (`89 50 4E 47 0D 0A 1A 0A`) signature.
     */
    fun detectFormatFromHeader(header: ByteArray, byteCount: Int = header.size): TimetableImageFormat? {
        if (byteCount >= 3 &&
            header[0] == 0xFF.toByte() &&
            header[1] == 0xD8.toByte() &&
            header[2] == 0xFF.toByte()
        ) {
            return TimetableImageFormat.JPEG
        }
        if (byteCount >= PNG_MAGIC.size && PNG_MAGIC.indices.all { header[it] == PNG_MAGIC[it] }) {
            return TimetableImageFormat.PNG
        }
        return null
    }

    /**
     * Pre-checks the user-supplied filename extension and MIME type.
     * Rejects explicitly unsupported values (e.g., `.webp`, `.heic`, `.gif`, `image/webp`).
     */
    fun precheckMetadata(displayName: String?, mimeType: String?): String? {
        val ext = extractExtension(displayName)
        if (ext != null && !isSupportedExtension(ext)) {
            return UNSUPPORTED_FORMAT_MESSAGE
        }
        val normalizedMime = mimeType?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        if (normalizedMime != null && normalizedMime != "application/octet-stream" && !isSupportedMimeType(normalizedMime)) {
            return UNSUPPORTED_FORMAT_MESSAGE
        }
        return null
    }

    /**
     * Validates actual file magic bytes and resolves the normalized extension (`.jpg`, `.jpeg`, or `.png`).
     */
    fun validateHeaderAndResolveExtension(
        header: ByteArray,
        byteCount: Int,
        displayName: String?,
        mimeType: String?
    ): TimetableImageValidationResult {
        val metaError = precheckMetadata(displayName, mimeType)
        if (metaError != null) {
            return TimetableImageValidationResult.Invalid(metaError)
        }
        val detected = detectFormatFromHeader(header, byteCount)
            ?: return TimetableImageValidationResult.Invalid(UNSUPPORTED_FORMAT_MESSAGE)
        val ext = extractExtension(displayName)
        val normalizedExt = when (detected) {
            TimetableImageFormat.JPEG -> if (ext == "jpeg") "jpeg" else "jpg"
            TimetableImageFormat.PNG -> "png"
        }
        return TimetableImageValidationResult.Valid(
            format = detected,
            normalizedExtension = normalizedExt
        )
    }

    fun savedFileName(semesterId: Long, extension: String): String =
        "sem_$semesterId.${extension.lowercase()}"
}
