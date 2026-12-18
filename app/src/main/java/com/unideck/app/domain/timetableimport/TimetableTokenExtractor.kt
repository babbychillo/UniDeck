package com.unideck.app.domain.timetableimport

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max
import kotlin.math.min

data class ExtractedDocument(
    val tokens: List<TextToken>,
    val sourceType: ImportSourceType,
    val pageCount: Int
)

/**
 * 100% offline PDF & Image token extractor.
 * - Digital PDFs: PDFBox-Android exact coordinate extraction.
 * - Scanned/Image-only PDFs: automatic fallback to PdfRenderer + bundled on-device ML Kit OCR.
 * - Images (PNG/JPG/WebP): EXIF-aware safe Bitmap decoding + bundled on-device ML Kit OCR.
 */
object TimetableTokenExtractor {

    private const val MIN_DIGITAL_PDF_CHARS = 40
    private const val MIN_DIGITAL_PDF_TOKENS = 5
    private const val MAX_RENDER_PAGES = 5
    private const val MAX_BITMAP_DIMENSION = 2400

    private val pdfBoxInitialized = AtomicBoolean(false)

    private fun ensurePdfBoxInitialized(context: Context) {
        if (pdfBoxInitialized.compareAndSet(false, true)) {
            PDFBoxResourceLoader.init(context.applicationContext)
        }
    }

    suspend fun extractTokens(context: Context, uri: Uri): ExtractedDocument = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val isPdf = detectIsPdf(appContext, uri)

        if (isPdf) {
            val tempPdf = copyUriToTempFile(appContext, uri, "timetable_import.pdf")
            try {
                val digitalResult = runCatching { extractDigitalPdfTokens(appContext, tempPdf) }.getOrNull()
                if (digitalResult != null && hasMeaningfulDigitalText(digitalResult.tokens)) {
                    return@withContext digitalResult
                }
                return@withContext extractScannedPdfTokens(tempPdf)
            } finally {
                tempPdf.delete()
            }
        } else {
            val bitmap = decodeOrientedBitmap(appContext, uri)
                ?: throw IllegalArgumentException("Could not decode the selected image.")
            try {
                val tokens = recognizeBitmapTokens(bitmap, pageIndex = 0)
                return@withContext ExtractedDocument(
                    tokens = tokens,
                    sourceType = ImportSourceType.IMAGE_OCR,
                    pageCount = 1
                )
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    private fun detectIsPdf(context: Context, uri: Uri): Boolean {
        val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
        if (mime == "application/pdf") return true
        if (mime.startsWith("image/")) return false

        val path = uri.lastPathSegment?.lowercase().orEmpty()
        if (path.endsWith(".pdf")) return true

        // Fallback: sniff %PDF magic header
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val header = ByteArray(4)
                val read = stream.read(header)
                read == 4 &&
                    header[0] == '%'.code.toByte() &&
                    header[1] == 'P'.code.toByte() &&
                    header[2] == 'D'.code.toByte() &&
                    header[3] == 'F'.code.toByte()
            } ?: false
        }.getOrDefault(false)
    }

    private fun copyUriToTempFile(context: Context, uri: Uri, name: String): File {
        val outFile = File(context.cacheDir, name)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalArgumentException("Unable to open selected file.")
        return outFile
    }

    private fun hasMeaningfulDigitalText(tokens: List<TextToken>): Boolean {
        if (tokens.size < MIN_DIGITAL_PDF_TOKENS) return false
        val totalNonWhitespace = tokens.sumOf { token -> token.text.count { !it.isWhitespace() } }
        return totalNonWhitespace >= MIN_DIGITAL_PDF_CHARS
    }

    private fun extractDigitalPdfTokens(context: Context, pdfFile: File): ExtractedDocument {
        ensurePdfBoxInitialized(context)
        val collected = mutableListOf<TextToken>()
        var pageCount = 1

        PDDocument.load(pdfFile).use { document ->
            pageCount = document.numberOfPages.coerceAtLeast(1)
            val pagesToScan = min(pageCount, MAX_RENDER_PAGES)
            for (pageIdx in 0 until pagesToScan) {
                val stripper = CoordinateTokenStripper(pageIndex = pageIdx)
                stripper.sortByPosition = true
                stripper.startPage = pageIdx + 1
                stripper.endPage = pageIdx + 1
                stripper.getText(document)
                collected.addAll(stripper.tokens)
            }
        }

        return ExtractedDocument(
            tokens = collected,
            sourceType = ImportSourceType.DIGITAL_PDF,
            pageCount = pageCount
        )
    }

    private class CoordinateTokenStripper(
        private val pageIndex: Int
    ) : PDFTextStripper() {

        val tokens = mutableListOf<TextToken>()

        override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
            if (text.isNullOrBlank() || textPositions.isNullOrEmpty()) return

            // Split a PDFTextStripper line/chunk on large horizontal gaps so adjacent table cells stay separate.
            var groupStart = 0
            for (i in 1 until textPositions.size) {
                val prev = textPositions[i - 1]
                val curr = textPositions[i]
                val prevRight = prev.xDirAdj + prev.widthDirAdj
                val gap = curr.xDirAdj - prevRight
                val spaceThreshold = max(prev.widthOfSpace * 1.8f, prev.fontSizeInPt * 0.65f)
                if (gap > spaceThreshold) {
                    emitGroup(textPositions, groupStart, i)
                    groupStart = i
                }
            }
            emitGroup(textPositions, groupStart, textPositions.size)
        }

        private fun emitGroup(positions: List<TextPosition>, start: Int, endExclusive: Int) {
            if (start >= endExclusive) return
            val sb = StringBuilder()
            var minX = Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxX = Float.MIN_VALUE
            var maxY = Float.MIN_VALUE

            for (i in start until endExclusive) {
                val pos = positions[i]
                sb.append(pos.unicode)
                val x1 = pos.xDirAdj
                val x2 = pos.xDirAdj + pos.widthDirAdj
                val y2 = pos.yDirAdj
                val y1 = pos.yDirAdj - max(pos.heightDir, pos.fontSizeInPt)
                if (x1 < minX) minX = x1
                if (y1 < minY) minY = y1
                if (x2 > maxX) maxX = x2
                if (y2 > maxY) maxY = y2
            }

            val cleaned = sb.toString().trim()
            if (cleaned.isNotEmpty() && minX < maxX && minY < maxY) {
                tokens.add(
                    TextToken(
                        text = cleaned,
                        bounds = RectF(minX, minY, maxX, maxY),
                        pageIndex = pageIndex
                    )
                )
            }
        }
    }

    private suspend fun extractScannedPdfTokens(pdfFile: File): ExtractedDocument {
        val allTokens = mutableListOf<TextToken>()
        var totalPages = 1

        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                totalPages = renderer.pageCount.coerceAtLeast(1)
                val pagesToRender = min(totalPages, MAX_RENDER_PAGES)
                for (pageIdx in 0 until pagesToRender) {
                    renderer.openPage(pageIdx).use { page ->
                        val baseWidth = page.width.coerceAtLeast(1)
                        val baseHeight = page.height.coerceAtLeast(1)
                        val scale = min(
                            2.5f,
                            MAX_BITMAP_DIMENSION.toFloat() / max(baseWidth, baseHeight).toFloat()
                        ).coerceAtLeast(1.0f)
                        val renderWidth = (baseWidth * scale).toInt().coerceAtLeast(1)
                        val renderHeight = (baseHeight * scale).toInt().coerceAtLeast(1)

                        val bitmap = Bitmap.createBitmap(renderWidth, renderHeight, Bitmap.Config.ARGB_8888)
                        try {
                            bitmap.eraseColor(android.graphics.Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val pageTokens = recognizeBitmapTokens(bitmap, pageIndex = pageIdx)
                            allTokens.addAll(pageTokens)
                        } finally {
                            if (!bitmap.isRecycled) bitmap.recycle()
                        }
                    }
                }
            }
        }

        return ExtractedDocument(
            tokens = allTokens,
            sourceType = ImportSourceType.SCANNED_PDF_OCR,
            pageCount = totalPages
        )
    }

    private fun decodeOrientedBitmap(context: Context, uri: Uri): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sampleSize = 1
        while (max(rawW / sampleSize, rawH / sampleSize) > MAX_BITMAP_DIMENSION) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return rawBitmap
        }

        val rotated = Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
        if (rotated !== rawBitmap && !rawBitmap.isRecycled) {
            rawBitmap.recycle()
        }
        return rotated
    }

    private suspend fun recognizeBitmapTokens(bitmap: Bitmap, pageIndex: Int): List<TextToken> {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val visionText: Text = suspendCancellableCoroutine { cont ->
            recognizer.process(inputImage)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result)
                }
                .addOnFailureListener { err ->
                    if (cont.isActive) cont.resumeWithException(err)
                }
        }

        val tokens = mutableListOf<TextToken>()
        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                val elements = line.elements
                if (elements.isEmpty()) {
                    val box = line.boundingBox ?: continue
                    val cleaned = line.text.trim()
                    if (cleaned.isNotEmpty()) {
                        tokens.add(TextToken(cleaned, RectF(box), pageIndex))
                    }
                    continue
                }

                // Split line on wide horizontal gaps between elements so adjacent table columns stay distinct.
                var groupStart = 0
                for (i in 1 until elements.size) {
                    val prevBox = elements[i - 1].boundingBox
                    val currBox = elements[i].boundingBox
                    if (prevBox != null && currBox != null) {
                        val gap = currBox.left - prevBox.right
                        val lineH = max(prevBox.height(), currBox.height()).coerceAtLeast(10)
                        if (gap > lineH * 1.15f) {
                            emitElementGroup(elements, groupStart, i, pageIndex, tokens)
                            groupStart = i
                        }
                    }
                }
                emitElementGroup(elements, groupStart, elements.size, pageIndex, tokens)
            }
        }
        return tokens
    }

    private fun emitElementGroup(
        elements: List<Text.Element>,
        start: Int,
        endExclusive: Int,
        pageIndex: Int,
        out: MutableList<TextToken>
    ) {
        if (start >= endExclusive) return
        val sb = StringBuilder()
        var unionRect: RectF? = null
        for (i in start until endExclusive) {
            val el = elements[i]
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(el.text)
            val box = el.boundingBox ?: continue
            val r = RectF(box)
            unionRect = if (unionRect == null) r else RectF(
                min(unionRect.left, r.left),
                min(unionRect.top, r.top),
                max(unionRect.right, r.right),
                max(unionRect.bottom, r.bottom)
            )
        }
        val text = sb.toString().trim()
        val rect = unionRect
        if (text.isNotEmpty() && rect != null) {
            out.add(TextToken(text, rect, pageIndex))
        }
    }
}
