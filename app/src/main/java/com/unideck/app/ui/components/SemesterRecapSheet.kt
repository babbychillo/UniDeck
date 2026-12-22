package com.unideck.app.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.graphics.ColorUtils
import com.unideck.app.domain.SemesterRecapSummary
import com.unideck.app.ui.theme.TABULAR_NUMS
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Snapshot of the user's active [MaterialTheme.colorScheme] used to render the
 * shareable Recap PNG off the main thread so the exported card always matches
 * the active theme (dynamic Material You, custom accent, dark M3, or pure AMOLED).
 */
@Immutable
private data class RecapThemePalette(
    val background: Int,
    val surfaceContainer: Int,
    val surfaceContainerHigh: Int,
    val primaryContainer: Int,
    val primary: Int,
    val onSurface: Int,
    val onSurfaceVariant: Int,
    val outlineVariant: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SemesterRecapBottomSheet(
    summary: SemesterRecapSummary,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberUniDeckHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isExporting by remember { mutableStateOf(false) }

    val themePalette = remember(
        cs.background,
        cs.surfaceContainer,
        cs.surfaceContainerHigh,
        cs.primaryContainer,
        cs.primary,
        cs.onSurface,
        cs.onSurfaceVariant,
        cs.outlineVariant
    ) {
        RecapThemePalette(
            background = cs.background.toArgb(),
            surfaceContainer = cs.surfaceContainer.toArgb(),
            surfaceContainerHigh = cs.surfaceContainerHigh.toArgb(),
            primaryContainer = cs.primaryContainer.toArgb(),
            primary = cs.primary.toArgb(),
            onSurface = cs.onSurface.toArgb(),
            onSurfaceVariant = cs.onSurfaceVariant.toArgb(),
            outlineVariant = cs.outlineVariant.toArgb()
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets.statusBars },
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = cs.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = SemesterRecapIcon,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${summary.semesterName} Recap",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Attendance summary · Styled with your active theme",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            SemesterRecapCard(
                summary = summary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("semester_recap_card")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        haptics.tick()
                        onDismiss()
                    },
                    enabled = !isExporting,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = "Close",
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Button(
                    onClick = {
                        if (isExporting) return@Button
                        haptics.confirm()
                        isExporting = true
                        scope.launch {
                            val result = SemesterRecapExporter.renderAndShare(
                                context = context,
                                summary = summary,
                                palette = themePalette
                            )
                            isExporting = false
                            if (result.isFailure) {
                                Toast.makeText(
                                    context,
                                    "Could not export Recap image",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_recap_button")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = cs.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Preparing…",
                            maxLines = 1,
                            softWrap = false
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Share Recap",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SemesterRecapCard(
    summary: SemesterRecapSummary,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val cardShape = RoundedCornerShape(28.dp)

    val topGlowBrush = Brush.linearGradient(
        colors = listOf(
            Color(ColorUtils.blendARGB(cs.background.toArgb(), cs.primaryContainer.toArgb(), 0.42f)),
            Color(ColorUtils.blendARGB(cs.background.toArgb(), cs.primaryContainer.toArgb(), 0.16f)),
            cs.background
        ),
        start = Offset(0f, 0f),
        end = Offset(900f, 1100f)
    )

    val radialAccent = Brush.radialGradient(
        colors = listOf(
            cs.primary.copy(alpha = 0.24f),
            Color.Transparent
        ),
        center = Offset(760f, 140f),
        radius = 560f
    )

    Surface(
        shape = cardShape,
        color = cs.background,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.75f)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(topGlowBrush)
                .background(radialAccent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header pill + Date range
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = cs.surfaceContainerHigh.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = SemesterRecapIcon,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "SEMESTER RECAP",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.9.sp
                                ),
                                color = cs.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Text(
                        text = summary.dateRangeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                // Semester title & hero overall attendance metric
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = summary.semesterName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = summary.overallPercentageLabel,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Black,
                                fontFeatureSettings = TABULAR_NUMS,
                                letterSpacing = (-1.5).sp
                            ),
                            color = cs.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = if (summary.hasLogs) "overall" else "no logs yet",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = cs.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Text(
                        text = if (summary.hasLogs) {
                            "${summary.attendedClasses} / ${summary.totalCountedClasses} classes attended"
                        } else {
                            "Log attendance to build your semester recap"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 2x2 Stat Pills Grid
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RecapStatPill(
                            label = "BEST STREAK",
                            value = if (summary.bestStreak > 0) "${summary.bestStreak}" else "0",
                            supporting = if (summary.bestStreak == 1) "class in a row" else "classes in a row",
                            modifier = Modifier.weight(1f)
                        )
                        RecapStatPill(
                            label = "MOST MISSED",
                            value = summary.mostMissedWeekdayLabel,
                            supporting = if (summary.mostMissedWeekdayAbsences > 0) {
                                "${summary.mostMissedWeekdayAbsences} ${if (summary.mostMissedWeekdayAbsences == 1) "absence" else "absences"}"
                            } else {
                                "no absences"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RecapStatPill(
                            label = "BEST COURSE",
                            value = summary.bestCourse?.displayName ?: "--",
                            supporting = summary.bestCourse?.percentageLabel ?: "no logs yet",
                            modifier = Modifier.weight(1f)
                        )
                        RecapStatPill(
                            label = "CLASSES",
                            value = "${summary.attendedClasses} / ${summary.totalCountedClasses}",
                            supporting = if (summary.cancelledClasses > 0) {
                                "${summary.cancelledClasses} cancelled"
                            } else {
                                "counted total"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Footer with classic two-tone UniDeck wordmark + Target pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UniDeckWordmark(
                        fontSize = 15.sp,
                        weight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Target ${summary.thresholdPercent}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = cs.primary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun RecapStatPill(
    label: String,
    value: String,
    supporting: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerHigh.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                ),
                color = cs.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = TABULAR_NUMS
                ),
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = TABULAR_NUMS
                ),
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private object SemesterRecapExporter {
    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1350
    private const val CACHE_SUBDIR = "shared_recap"

    suspend fun renderAndShare(
        context: Context,
        summary: SemesterRecapSummary,
        palette: RecapThemePalette
    ): Result<Unit> {
        val pngFileResult = withContext(Dispatchers.Default) {
            var cardBitmap: Bitmap? = null
            var glowBitmap: Bitmap? = null
            try {
                cardBitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
                glowBitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)

                // Draw background accent glow into intermediate bitmap then composite cleanly
                val glowCanvas = Canvas(glowBitmap)
                val radialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        CARD_WIDTH * 0.82f,
                        CARD_HEIGHT * 0.14f,
                        CARD_WIDTH * 0.65f,
                        intArrayOf(
                            ColorUtils.setAlphaComponent(palette.primary, 72),
                            ColorUtils.setAlphaComponent(palette.primaryContainer, 28),
                            android.graphics.Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                glowCanvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), radialPaint)

                val canvas = Canvas(cardBitmap)
                drawRecapCard(canvas, glowBitmap, summary, palette)

                val dir = File(context.cacheDir, CACHE_SUBDIR).apply { mkdirs() }
                // Clean up older exported cards to keep cache lean
                dir.listFiles()?.forEach { old ->
                    if (old.isFile) runCatching { old.delete() }
                }

                val safeSlug = summary.semesterName
                    .lowercase()
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                    .ifBlank { "semester" }
                val outFile = File(dir, "semester_recap_${safeSlug}.png")

                FileOutputStream(outFile).use { stream ->
                    check(cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        "PNG compression failed"
                    }
                    stream.flush()
                }
                Result.success(outFile)
            } catch (t: Throwable) {
                Result.failure(t)
            } finally {
                glowBitmap?.let { if (!it.isRecycled) it.recycle() }
                cardBitmap?.let { if (!it.isRecycled) it.recycle() }
            }
        }

        val outFile = pngFileResult.getOrElse { return Result.failure(it) }

        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "${summary.semesterName} Recap - ${summary.overallPercentageLabel} attendance (${summary.totalSummaryLabel})"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Semester Recap").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        }
    }

    private fun drawRecapCard(
        canvas: Canvas,
        glowLayer: Bitmap,
        summary: SemesterRecapSummary,
        palette: RecapThemePalette
    ) {
        val pad = 72f
        val cardRadius = 64f
        val fullRect = RectF(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat())

        // Base backdrop blending active dark/AMOLED surface with primaryContainer
        val bgTop = ColorUtils.blendARGB(palette.background, palette.primaryContainer, 0.45f)
        val bgMid = ColorUtils.blendARGB(palette.background, palette.primaryContainer, 0.16f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f,
                CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(),
                intArrayOf(bgTop, bgMid, palette.background),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawColor(palette.background)
        val clipPath = Path().apply {
            addRoundRect(fullRect, cardRadius, cardRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawRect(fullRect, bgPaint)
        canvas.drawBitmap(glowLayer, 0f, 0f, null)

        // Subtle outer border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = ColorUtils.setAlphaComponent(palette.outlineVariant, 190)
        }
        canvas.drawRoundRect(
            RectF(1.5f, 1.5f, CARD_WIDTH - 1.5f, CARD_HEIGHT - 1.5f),
            cardRadius,
            cardRadius,
            borderPaint
        )

        val boldTypeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val regularTypeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

        // Top badge pill: icon + "SEMESTER RECAP"
        val badgeRect = RectF(pad, 84f, pad + 360f, 150f)
        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(palette.surfaceContainerHigh, 200)
        }
        val badgeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = ColorUtils.setAlphaComponent(palette.outlineVariant, 180)
        }
        canvas.drawRoundRect(badgeRect, 33f, 33f, badgeFill)
        canvas.drawRoundRect(badgeRect, 33f, 33f, badgeBorder)

        drawRecapGlyph(canvas, pad + 38f, 117f, 18f, palette.primary)

        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primary
            textSize = 24f
            typeface = boldTypeface
            letterSpacing = 0.08f
        }
        canvas.drawText("SEMESTER RECAP", pad + 72f, 125f, badgeTextPaint)

        // Date range on top right
        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurfaceVariant
            textSize = 26f
            typeface = regularTypeface
            fontFeatureSettings = "tnum"
            textAlign = Paint.Align.RIGHT
        }
        val clippedDate = TextUtils.ellipsize(
            summary.dateRangeLabel,
            datePaint,
            CARD_WIDTH - pad - (badgeRect.right + 28f),
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(clippedDate, CARD_WIDTH - pad, 125f, datePaint)

        // Semester name
        val semNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurfaceVariant
            textSize = 44f
            typeface = boldTypeface
        }
        val clippedSemName = TextUtils.ellipsize(
            summary.semesterName,
            semNamePaint,
            CARD_WIDTH - pad * 2,
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(clippedSemName, pad, 268f, semNamePaint)

        // Hero overall attendance %
        val heroPctPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurface
            textSize = 186f
            typeface = boldTypeface
            fontFeatureSettings = "tnum"
            letterSpacing = -0.04f
        }
        val pctText = summary.overallPercentageLabel
        canvas.drawText(pctText, pad - 6f, 466f, heroPctPaint)

        val pctWidth = heroPctPaint.measureText(pctText)
        val heroSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primary
            textSize = 40f
            typeface = boldTypeface
        }
        canvas.drawText(
            if (summary.hasLogs) "overall" else "no logs",
            pad + pctWidth + 16f,
            446f,
            heroSubPaint
        )

        val totalLinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurfaceVariant
            textSize = 34f
            typeface = regularTypeface
            fontFeatureSettings = "tnum"
        }
        val totalLine = if (summary.hasLogs) {
            "${summary.attendedClasses} / ${summary.totalCountedClasses} classes attended"
        } else {
            "Log attendance to build your semester recap"
        }
        val clippedTotalLine = TextUtils.ellipsize(
            totalLine,
            totalLinePaint,
            CARD_WIDTH - pad * 2,
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(clippedTotalLine, pad, 536f, totalLinePaint)

        // 2x2 Stat Pills
        val gap = 28f
        val pillWidth = (CARD_WIDTH - pad * 2 - gap) / 2f
        val pillHeight = 260f
        val row1Top = 626f
        val row2Top = row1Top + pillHeight + gap

        drawStatPill(
            canvas = canvas,
            rect = RectF(pad, row1Top, pad + pillWidth, row1Top + pillHeight),
            label = "BEST STREAK",
            value = if (summary.bestStreak > 0) "${summary.bestStreak}" else "0",
            supporting = if (summary.bestStreak == 1) "class in a row" else "classes in a row",
            palette = palette,
            boldTypeface = boldTypeface,
            regularTypeface = regularTypeface
        )
        drawStatPill(
            canvas = canvas,
            rect = RectF(pad + pillWidth + gap, row1Top, CARD_WIDTH - pad, row1Top + pillHeight),
            label = "MOST MISSED",
            value = summary.mostMissedWeekdayLabel,
            supporting = if (summary.mostMissedWeekdayAbsences > 0) {
                "${summary.mostMissedWeekdayAbsences} ${if (summary.mostMissedWeekdayAbsences == 1) "absence" else "absences"}"
            } else {
                "no absences"
            },
            palette = palette,
            boldTypeface = boldTypeface,
            regularTypeface = regularTypeface
        )
        drawStatPill(
            canvas = canvas,
            rect = RectF(pad, row2Top, pad + pillWidth, row2Top + pillHeight),
            label = "BEST COURSE",
            value = summary.bestCourse?.displayName ?: "--",
            supporting = summary.bestCourse?.percentageLabel ?: "no logs yet",
            palette = palette,
            boldTypeface = boldTypeface,
            regularTypeface = regularTypeface
        )
        drawStatPill(
            canvas = canvas,
            rect = RectF(pad + pillWidth + gap, row2Top, CARD_WIDTH - pad, row2Top + pillHeight),
            label = "CLASSES",
            value = "${summary.attendedClasses} / ${summary.totalCountedClasses}",
            supporting = if (summary.cancelledClasses > 0) {
                "${summary.cancelledClasses} cancelled"
            } else {
                "counted total"
            },
            palette = palette,
            boldTypeface = boldTypeface,
            regularTypeface = regularTypeface
        )

        // Subtle divider before footer
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(palette.outlineVariant, 120)
            strokeWidth = 2f
        }
        canvas.drawLine(pad, 1218f, CARD_WIDTH - pad, 1218f, dividerPaint)

        // Footer: classic two-tone "UniDeck" wordmark ("Uni" in white/onSurface + "Deck" in primary)
        val uniPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurface
            textSize = 36f
            typeface = boldTypeface
            letterSpacing = -0.02f
        }
        val deckPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primary
            textSize = 36f
            typeface = boldTypeface
            letterSpacing = -0.02f
        }
        canvas.drawText("Uni", pad, 1280f, uniPaint)
        val uniWidth = uniPaint.measureText("Uni")
        canvas.drawText("Deck", pad + uniWidth, 1280f, deckPaint)

        val targetPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primary
            textSize = 28f
            typeface = boldTypeface
            fontFeatureSettings = "tnum"
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Target ${summary.thresholdPercent}%", CARD_WIDTH - pad, 1278f, targetPaint)

        canvas.restore()
    }

    private fun drawStatPill(
        canvas: Canvas,
        rect: RectF,
        label: String,
        value: String,
        supporting: String,
        palette: RecapThemePalette,
        boldTypeface: Typeface,
        regularTypeface: Typeface
    ) {
        val radius = 36f
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(palette.surfaceContainerHigh, 190)
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = palette.outlineVariant
        }
        canvas.drawRoundRect(rect, radius, radius, fillPaint)
        canvas.drawRoundRect(rect, radius, radius, strokePaint)

        val innerLeft = rect.left + 36f
        val maxTextWidth = rect.width() - 72f

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primary
            textSize = 24f
            typeface = boldTypeface
            letterSpacing = 0.08f
        }
        canvas.drawText(label, innerLeft, rect.top + 66f, labelPaint)

        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurface
            textSize = 54f
            typeface = boldTypeface
            fontFeatureSettings = "tnum"
        }
        val clippedValue = TextUtils.ellipsize(
            value,
            valuePaint,
            maxTextWidth,
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(clippedValue, innerLeft, rect.top + 150f, valuePaint)

        val supportingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurfaceVariant
            textSize = 28f
            typeface = regularTypeface
            fontFeatureSettings = "tnum"
        }
        val clippedSupport = TextUtils.ellipsize(
            supporting,
            supportingPaint,
            maxTextWidth,
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(clippedSupport, innerLeft, rect.top + 206f, supportingPaint)
    }

    private fun drawRecapGlyph(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        color: Int
    ) {
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = 4.5f
            strokeCap = Paint.Cap.ROUND
        }
        val baseY = cy + radius * 0.55f
        canvas.drawLine(cx - radius * 0.6f, baseY, cx - radius * 0.6f, cy + radius * 0.05f, barPaint)
        canvas.drawLine(cx, baseY, cx, cy - radius * 0.35f, barPaint)
        canvas.drawLine(cx + radius * 0.6f, baseY, cx + radius * 0.6f, cy - radius * 0.72f, barPaint)
    }
}
