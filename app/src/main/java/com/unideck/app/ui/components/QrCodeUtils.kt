package com.unideck.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private val QR_MODULE_DARK = Color(0xFF111111)

fun encodeQrBitMatrix(content: String): BitMatrix? = runCatching {
    val hints = mapOf(
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L,
        EncodeHintType.MARGIN to 4,
        EncodeHintType.CHARACTER_SET to "UTF-8"
    )
    QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
}.getOrNull()

/**
 * Renders a high-contrast, Google-Lens-friendly QR code:
 * solid dark square modules on a solid pure-white background with a generous white quiet zone.
 */
@Composable
fun ThemedQrCodeBox(
    content: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val matrix = remember(content) { encodeQrBitMatrix(content) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, cs.primary.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (matrix != null) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .aspectRatio(1f)
                ) {
                    val count = matrix.width
                    val moduleSize = size.minDimension / count.toFloat()
                    val startX = (size.width - moduleSize * count) / 2f
                    val startY = (size.height - moduleSize * count) / 2f
                    // Slight 0.5px overlap prevents sub-pixel hairline gaps between adjacent squares
                    val drawSize = Size(moduleSize + 0.5f, moduleSize + 0.5f)

                    for (y in 0 until count) {
                        for (x in 0 until count) {
                            if (matrix.get(x, y)) {
                                drawRect(
                                    color = QR_MODULE_DARK,
                                    topLeft = Offset(
                                        x = startX + x * moduleSize,
                                        y = startY + y * moduleSize
                                    ),
                                    size = drawSize
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun renderThemedQrBitmap(
    content: String,
    @Suppress("UNUSED_PARAMETER") backgroundColor: Color = Color.White,
    @Suppress("UNUSED_PARAMETER") moduleColor: Color = QR_MODULE_DARK,
    @Suppress("UNUSED_PARAMETER") eyeColor: Color = QR_MODULE_DARK,
    sizePx: Int = 1024
): Bitmap? {
    val matrix = encodeQrBitMatrix(content) ?: return null
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(Color.White.toArgb())

    val quietPadding = sizePx * 0.04f
    val drawArea = sizePx - quietPadding * 2f
    val count = matrix.width
    val moduleSize = drawArea / count.toFloat()

    val modulePaint = Paint().apply {
        color = QR_MODULE_DARK.toArgb()
        style = Paint.Style.FILL
        isAntiAlias = false
    }

    for (y in 0 until count) {
        for (x in 0 until count) {
            if (matrix.get(x, y)) {
                val left = quietPadding + x * moduleSize
                val top = quietPadding + y * moduleSize
                canvas.drawRect(
                    left,
                    top,
                    left + moduleSize + 0.5f,
                    top + moduleSize + 0.5f,
                    modulePaint
                )
            }
        }
    }
    return bitmap
}

suspend fun createThemedQrShareUri(
    context: Context,
    content: String,
    filePrefix: String,
    backgroundColor: Color = Color.White,
    moduleColor: Color = QR_MODULE_DARK,
    eyeColor: Color = QR_MODULE_DARK
): Uri? = withContext(Dispatchers.IO) {
    val bitmap = renderThemedQrBitmap(
        content = content,
        backgroundColor = backgroundColor,
        moduleColor = moduleColor,
        eyeColor = eyeColor
    ) ?: return@withContext null

    val cacheDir = File(context.cacheDir, "shared_timetables").apply {
        if (!exists()) mkdirs()
    }
    val safePrefix = filePrefix.replace(Regex("""[^A-Za-z0-9_-]+"""), "_").trim('_').ifBlank { "unideck" }
    val outFile = File(cacheDir, "${safePrefix}_qr.png")
    FileOutputStream(outFile).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        out.flush()
    }
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
}

fun decodeQrFromBitmap(bitmap: Bitmap): String? {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return null
    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    val source = RGBLuminanceSource(width, height, pixels)
    val hints = mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        DecodeHintType.CHARACTER_SET to "UTF-8"
    )
    return runCatching {
        QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source)), hints).text
    }.recoverCatching {
        QRCodeReader().decode(BinaryBitmap(GlobalHistogramBinarizer(source)), hints).text
    }.getOrNull()
}

suspend fun decodeQrFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > 1600) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return@runCatching null
        try {
            decodeQrFromBitmap(bitmap)
        } finally {
            bitmap.recycle()
        }
    }.getOrNull()
}
