package com.unideck.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.unideck.app.widget.core.SafeGlanceAppWidgetReceiver
import com.unideck.app.widget.core.UniDeckGlanceTheme
import com.unideck.app.widget.core.UniDeckWidgetNeutralPlaceholder
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.UniDeckWidgetSnapshot
import com.unideck.app.widget.core.WidgetDestination
import com.unideck.app.widget.core.WidgetExpressiveGraphics
import com.unideck.app.widget.core.WidgetGpaTargetState
import com.unideck.app.widget.core.WidgetStateKeys
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.resolveColorArgb
import com.unideck.app.widget.core.widgetBoldStyle
import com.unideck.app.widget.core.widgetMediumStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class GpaTargetWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    companion object {
        private val COMPACT_2X2 = DpSize(140.dp, 140.dp)
        private val EXPANDED_2X2 = DpSize(180.dp, 180.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(COMPACT_2X2, EXPANDED_2X2))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initialSnapshot = UniDeckWidgetRepository.loadSnapshotSafely(context)
        provideContent {
            val prefsState = currentState<Preferences>()
            val lastUpdatedMs = runCatching {
                prefsState[WidgetStateKeys.LAST_UPDATED_MS] ?: 0L
            }.getOrDefault(0L)
            val snapshot by produceState<UniDeckWidgetSnapshot?>(
                initialValue = initialSnapshot,
                key1 = lastUpdatedMs
            ) {
                if (lastUpdatedMs != 0L || value == null) {
                    val loaded = UniDeckWidgetRepository.loadSnapshotSafely(context)
                    if (loaded != null) {
                        value = loaded
                    }
                }
            }
            val currentSnapshot = snapshot
            if (currentSnapshot != null) {
                key(lastUpdatedMs) {
                    UniDeckGlanceTheme(context = context, preferences = currentSnapshot.preferences) {
                        GpaTargetContent(context = context, snapshot = currentSnapshot)
                    }
                }
            } else {
                UniDeckWidgetNeutralPlaceholder(context = context)
            }
        }
    }
}

@Composable
private fun GpaTargetContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot
) {
    val state = snapshot.gpaTarget ?: WidgetGpaTargetState(
        primaryLabel = "CGPA",
        primaryValue = null,
        secondaryLabel = "SGPA",
        secondaryValue = null,
        targetValue = null,
        deltaToTarget = null,
        statusText = "Log scores to track",
        progress = 0f,
        isAheadOrOnTarget = false,
        hasScores = false
    )

    val density = LocalContext.current.resources.displayMetrics.density
    val onContainerColor = resolveColorArgb(GlanceTheme.colors.onPrimaryContainer)
    val primaryColor = resolveColorArgb(GlanceTheme.colors.primary)
    val trackColor = ColorUtils.setAlphaComponent(primaryColor, 64)

    val heroText = if (state.hasScores && state.primaryValue != null) {
        String.format(Locale.US, "%.2f", state.primaryValue)
    } else {
        "—"
    }

    val heroBitmap = WidgetExpressiveGraphics.renderTabularGpaTextBitmap(
        text = heroText,
        textColor = onContainerColor,
        textSizePx = 34f * density
    )

    val barBitmap = WidgetExpressiveGraphics.renderGpaTargetBarBitmap(
        widthPx = (140f * density).toInt(),
        heightPx = (10f * density).toInt(),
        progress = if (state.hasScores) state.progress else 0f,
        targetFraction = if (state.hasScores && state.targetValue != null) {
            (state.targetValue / 10.0).toFloat().coerceIn(0f, 1f)
        } else {
            null
        },
        activeColor = primaryColor,
        trackColor = trackColor,
        markerColor = onContainerColor
    )

    val secondaryText = if (state.hasScores && state.secondaryValue != null) {
        String.format(Locale.US, "%s %.2f", state.secondaryLabel, state.secondaryValue)
    } else if (state.hasScores) {
        "Target ${String.format(Locale.US, "%.2f", state.targetValue ?: 10.0)}"
    } else {
        "Tap to add grades"
    }

    val headerLabel = if (state.hasScores) {
        state.primaryLabel
    } else {
        "GPA & TARGET"
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .background(GlanceTheme.colors.outline)
            .padding(1.dp)
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(27.dp)
                .background(GlanceTheme.colors.primaryContainer)
                .clickable(openAppDestinationAction(context, WidgetDestination.SCORES))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headerLabel,
                    style = widgetBoldStyle(GlanceTheme.colors.primary, 11.sp),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                if (state.hasScores && state.targetValue != null) {
                    Text(
                        text = String.format(Locale.US, "Tgt %.1f", state.targetValue),
                        style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 10.sp),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(4.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Image(
                    provider = ImageProvider(heroBitmap),
                    contentDescription = "$headerLabel $heroText out of 10",
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.height(38.dp)
                )
                Spacer(modifier = GlanceModifier.width(3.dp))
                Text(
                    text = "/10",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = GlanceModifier.padding(bottom = 5.dp),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            Image(
                provider = ImageProvider(barBitmap),
                contentDescription = state.statusText,
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(10.dp)
            )

            Spacer(modifier = GlanceModifier.height(6.dp))

            Text(
                text = state.statusText,
                style = widgetBoldStyle(
                    color = if (state.isAheadOrOnTarget) {
                        GlanceTheme.colors.primary
                    } else {
                        GlanceTheme.colors.onPrimaryContainer
                    },
                    fontSize = 11.sp
                ),
                maxLines = 1
            )

            Text(
                text = secondaryText,
                style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 10.sp),
                maxLines = 1
            )
        }
    }
}

class GpaTargetWidgetReceiver : SafeGlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GpaTargetWidget()
}
