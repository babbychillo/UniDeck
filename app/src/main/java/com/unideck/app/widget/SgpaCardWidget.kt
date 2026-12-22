package com.unideck.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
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
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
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
import com.unideck.app.widget.core.WidgetStateKeys
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.widgetBoldStyle
import com.unideck.app.widget.core.widgetMediumStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class SgpaCardWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    companion object {
        private val COMPACT_2X1 = DpSize(140.dp, 72.dp)
        private val COMPACT_2X2 = DpSize(140.dp, 140.dp)
        private val WIDE_3X1 = DpSize(210.dp, 72.dp)
        private val WIDE_3X2 = DpSize(210.dp, 140.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_2X1, COMPACT_2X2, WIDE_3X1, WIDE_3X2)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initialSnapshot = UniDeckWidgetRepository.loadSnapshotSafely(context)
        provideContent {
            val prefsState = currentState<Preferences>()
            val lastUpdatedMs = runCatching {
                prefsState[WidgetStateKeys.LAST_UPDATED_MS] ?: 0L
            }.getOrDefault(0L)
            val snapshot by produceState<UniDeckWidgetSnapshot?>(initialValue = initialSnapshot, key1 = lastUpdatedMs) {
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
                        SgpaCardContent(context = context, snapshot = currentSnapshot)
                    }
                }
            } else {
                UniDeckWidgetNeutralPlaceholder(context = context, cornerRadiusDp = 18)
            }
        }
    }
}

@Composable
private fun SgpaCardContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot
) {
    val widgetHeight = LocalSize.current.height
    val isCompactHeight = widgetHeight < 100.dp

    val semTitle = "EST. SGPA"
    val sgpaText = if (snapshot.hasEnteredScores && snapshot.estimatedSgpa != null) {
        String.format(Locale.US, "%.2f", snapshot.estimatedSgpa)
    } else {
        "-"
    }
    val courseCount = snapshot.courseScores.size
    val countLabel = when {
        courseCount == 0 || !snapshot.hasEnteredScores -> "Add scores"
        courseCount == 1 -> "1 course"
        else -> "$courseCount courses"
    }
    val semName = snapshot.semesterName.trim()
    val courseSubline = if (semName.isNotBlank()) "$semName • $countLabel" else countLabel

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
                .padding(
                    horizontal = 16.dp,
                    vertical = if (isCompactHeight) 10.dp else 14.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = semTitle,
                style = widgetBoldStyle(GlanceTheme.colors.primary, 12.sp),
                maxLines = 1
            )

            Spacer(modifier = GlanceModifier.height(if (isCompactHeight) 2.dp else 6.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = sgpaText,
                    style = widgetBoldStyle(
                        color = GlanceTheme.colors.onPrimaryContainer,
                        fontSize = if (isCompactHeight) 28.sp else 36.sp
                    ),
                    maxLines = 1
                )
                Text(
                    text = " / 10",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = if (isCompactHeight) 15.sp else 17.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = GlanceModifier.padding(bottom = if (isCompactHeight) 3.dp else 5.dp),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.height(if (isCompactHeight) 2.dp else 6.dp))

            Text(
                text = courseSubline,
                style = widgetMediumStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 13.sp
                ),
                maxLines = 1
            )
        }
    }
}

class SgpaCardWidgetReceiver : SafeGlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SgpaCardWidget()
}
