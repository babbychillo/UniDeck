package com.unideck.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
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
import androidx.compose.ui.geometry.CornerRadius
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
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private fun isFinderEyeModule(x: Int, y: Int, matrixSize: Int): Boolean {
    val inTopLeft = x < 7 && y < 7
    val inTopRight = x >= matrixSize - 7 && y < 7
    val inBottomLeft = x < 7 && y >= matrixSize - 7
    return inTopLeft || inTopRight || inBottomLeft
}

fun encodeQrBitMatrix(content: String): BitMatrix? = runCatching {
    val hints = mapOf(
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
        EncodeHintType.MARGIN to 0,
        EncodeHintType.CHARACTER_SET to "UTF-8"
    )
    QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
}.getOrNull()

/**
 * Renders a Material 3 appearance-themed QR code using the active [MaterialTheme.colorScheme]
 * (`surfaceContainerLowest` quiet zone, `onSurface` data modules, and `primary` finder eyes).
 */
@Composable
fun ThemedQrCodeBox(
    content: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val matrix = remember(content) { encodeQrBitMatrix(content) }
    val bgColor: Color = cs.surfaceContainerLowest
    val moduleColor: Color = cs.onSurface
    val eyeColor: Color = cs.primary

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = bgColor,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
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
                    val dotRadius = CornerRadius(moduleSize * 0.28f, moduleSize * 0.28f)
                    val dotGap = moduleSize * 0.08f
                    val drawSize = Size(moduleSize - dotGap, moduleSize - dotGap)
                    val startX = (size.width - moduleSize * count) / 2f
                    val startY = (size.height - moduleSize * count) / 2f

                    for (y in 0 until count) {
                        for (x in 0 until count) {
                            if (matrix.get(x, y)) {
                                val color = if (isFinderEyeModule(x, y, count)) eyeColor else moduleColor
                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset(
                                        x = startX + x * moduleSize + dotGap / 2f,
                                        y = startY + y * moduleSize + dotGap / 2f
                                    ),
                                    size = drawSize,
                                    cornerRadius = dotRadius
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
    backgroundColor: Color,
    moduleColor: Color,
    eyeColor: Color,
    sizePx: Int = 1024
): Bitmap? {
    val matrix = encodeQrBitMatrix(content) ?: return null
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(backgroundColor.toArgb())

    val quietPadding = sizePx * 0.08f
    val drawArea = sizePx - quietPadding * 2f
    val count = matrix.width
    val moduleSize = drawArea / count.toFloat()
    val dotGap = moduleSize * 0.08f
    val radius = moduleSize * 0.28f

    val modulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = moduleColor.toArgb()
        style = Paint.Style.FILL
    }
    val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = eyeColor.toArgb()
        style = Paint.Style.FILL
    }

    for (y in 0 until count) {
        for (x in 0 until count) {
            if (matrix.get(x, y)) {
                val left = quietPadding + x * moduleSize + dotGap / 2f
                val top = quietPadding + y * moduleSize + dotGap / 2f
                val rect = RectF(left, top, left + moduleSize - dotGap, top + moduleSize - dotGap)
                canvas.drawRoundRect(
                    rect,
                    radius,
                    radius,
                    if (isFinderEyeModule(x, y, count)) eyePaint else modulePaint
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
    backgroundColor: Color,
    moduleColor: Color,
    eyeColor: Color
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

fun decodeQrFromBitmap(bitmap: Bitmap): String? = runCatching {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return@runCatching null
    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    val source = RGBLuminanceSource(width, height, pixels)
    val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
    val hints = mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.CHARACTER_SET to "UTF-8"
    )
    QRCodeReader().decode(binaryBitmap, hints).text
}.getOrNull()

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
