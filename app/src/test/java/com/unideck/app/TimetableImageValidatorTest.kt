package com.unideck.app

import com.unideck.app.domain.TimetableImageFormat
import com.unideck.app.domain.TimetableImageValidationResult
import com.unideck.app.domain.TimetableImageValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TimetableImageValidatorTest {

    private val jpegHeader = byteArrayOf(
        0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10
    )
    private val pngHeader = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00
    )
    private val webpHeader = "RIFF\u0000\u0000\u0000\u0000WEBP".toByteArray(Charsets.US_ASCII)
    private val gifHeader = "GIF89a".toByteArray(Charsets.US_ASCII)

    @Test
    fun supportsJpgJpegAndPngCaseInsensitively() {
        assertTrue(TimetableImageValidator.isSupportedExtension("jpg"))
        assertTrue(TimetableImageValidator.isSupportedExtension("JPG"))
        assertTrue(TimetableImageValidator.isSupportedExtension("jpeg"))
        assertTrue(TimetableImageValidator.isSupportedExtension("JPEG"))
        assertTrue(TimetableImageValidator.isSupportedExtension("png"))
        assertTrue(TimetableImageValidator.isSupportedExtension("PnG"))

        assertFalse(TimetableImageValidator.isSupportedExtension("webp"))
        assertFalse(TimetableImageValidator.isSupportedExtension("heic"))
        assertFalse(TimetableImageValidator.isSupportedExtension("gif"))
        assertFalse(TimetableImageValidator.isSupportedExtension("pdf"))

        assertTrue(TimetableImageValidator.isSupportedMimeType("image/jpeg"))
        assertTrue(TimetableImageValidator.isSupportedMimeType("IMAGE/PNG"))
        assertFalse(TimetableImageValidator.isSupportedMimeType("image/webp"))
        assertFalse(TimetableImageValidator.isSupportedMimeType("image/heic"))
        assertFalse(TimetableImageValidator.isSupportedMimeType("image/gif"))
    }

    @Test
    fun validatesJpgJpegAndPngHeadersAndNormalizesExtensions() {
        val jpgResult = TimetableImageValidator.validateHeaderAndResolveExtension(
            header = jpegHeader,
            byteCount = jpegHeader.size,
            displayName = "schedule.JPG",
            mimeType = "image/jpeg"
        )
        assertEquals(
            TimetableImageValidationResult.Valid(TimetableImageFormat.JPEG, "jpg"),
            jpgResult
        )

        val jpegResult = TimetableImageValidator.validateHeaderAndResolveExtension(
            header = jpegHeader,
            byteCount = jpegHeader.size,
            displayName = "schedule.jpeg",
            mimeType = "image/jpeg"
        )
        assertEquals(
            TimetableImageValidationResult.Valid(TimetableImageFormat.JPEG, "jpeg"),
            jpegResult
        )

        val pngResult = TimetableImageValidator.validateHeaderAndResolveExtension(
            header = pngHeader,
            byteCount = pngHeader.size,
            displayName = "timetable.PNG",
            mimeType = "image/png"
        )
        assertEquals(
            TimetableImageValidationResult.Valid(TimetableImageFormat.PNG, "png"),
            pngResult
        )
    }

    @Test
    fun rejectsUnsupportedOrSpoofedFiles() {
        val webpRenamed = TimetableImageValidator.validateHeaderAndResolveExtension(
            header = webpHeader,
            byteCount = webpHeader.size,
            displayName = "fake.jpg",
            mimeType = "image/jpeg"
        )
        assertTrue(webpRenamed is TimetableImageValidationResult.Invalid)

        val gifRenamed = TimetableImageValidator.validateHeaderAndResolveExtension(
            header = gifHeader,
            byteCount = gifHeader.size,
            displayName = "fake.png",
            mimeType = "image/png"
        )
        assertTrue(gifRenamed is TimetableImageValidationResult.Invalid)

        val heicMeta = TimetableImageValidator.precheckMetadata("photo.heic", "image/heic")
        assertEquals(TimetableImageValidator.UNSUPPORTED_FORMAT_MESSAGE, heicMeta)
        assertNull(TimetableImageValidator.precheckMetadata("photo.jpeg", "image/jpeg"))
    }

    @Test
    fun routesSavedFilenamesPerSemesterWithoutTouchingPdf() {
        assertEquals("sem_7.jpg", TimetableImageValidator.savedFileName(7L, "JPG"))
        assertEquals("sem_7.jpeg", TimetableImageValidator.savedFileName(7L, "jpeg"))
        assertEquals("sem_7.png", TimetableImageValidator.savedFileName(7L, "PNG"))
        assertTrue(TimetableImageValidator.isSupportedImageFile(File("sem_7.jpg")))
        assertTrue(TimetableImageValidator.isSupportedImageFile(File("sem_7.jpeg")))
        assertTrue(TimetableImageValidator.isSupportedImageFile(File("sem_7.png")))
        assertFalse(TimetableImageValidator.isSupportedImageFile(File("sem_7.pdf")))
    }
}
