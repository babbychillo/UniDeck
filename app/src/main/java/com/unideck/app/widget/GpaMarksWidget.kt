package com.unideck.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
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
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.itemsIndexed
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import com.unideck.app.widget.core.UniDeckGlanceTheme
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.UniDeckWidgetSnapshot
import com.unideck.app.widget.core.WidgetCourseScore
import com.unideck.app.widget.core.WidgetDestination
import com.unideck.app.widget.core.WidgetStateKeys
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.widgetBoldStyle
import com.unideck.app.widget.core.widgetMediumStyle
import java.util.Locale
import kotlin.math.roundToInt

class GpaMarksWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    companion object {
        private val COMPACT_4X2 = DpSize(250.dp, 110.dp)
        private val MEDIUM_4X3 = DpSize(250.dp, 185.dp)
        private val TALL_4X4 = DpSize(250.dp, 260.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(COMPACT_4X2, MEDIUM_4X3, TALL_4X4))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = UniDeckWidgetRepository.loadSnapshot(context)
        provideContent {
            val prefsState = currentState<Preferences>()
            val lastUpdatedMs = prefsState[WidgetStateKeys.LAST_UPDATED_MS] ?: 0L
            key(lastUpdatedMs) {
                UniDeckGlanceTheme(context = context, preferences = snapshot.preferences) {
                    GpaMarksContent(context = context, snapshot = snapshot)
                }
            }
        }
    }
}

@Composable
private fun GpaMarksContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot
) {
    val widgetHeight = LocalSize.current.height
    val maxRows = when {
        widgetHeight >= 240.dp -> 8
        widgetHeight >= 170.dp -> 5
        else -> 3
    }
    val scores = snapshot.courseScores
        .sortedWith(compareByDescending<WidgetCourseScore> { it.hasMarks }.thenByDescending { it.totalScore })
        .take(maxRows)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .background(GlanceTheme.colors.primaryContainer)
            .clickable(openAppDestinationAction(context, WidgetDestination.SCORES))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        // Hero Block: Est. SGPA + Cumulative CGPA pill + Active Semester badge
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (snapshot.hasEnteredScores && snapshot.estimatedSgpa != null) {
                Row(
                    modifier = GlanceModifier.defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(Locale.US, "%.2f", snapshot.estimatedSgpa),
                        style = widgetBoldStyle(GlanceTheme.colors.primary, 24.sp),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Column {
                        Text(
                            text = "Est. SGPA",
                            style = widgetBoldStyle(GlanceTheme.colors.onPrimaryContainer, 12.sp),
                            maxLines = 1
                        )
                        val cgpaText = snapshot.cumulativeCgpa?.let {
                            String.format(Locale.US, "CGPA %.2f", it)
                        } ?: "Tap for Scores"
                        Text(
                            text = cgpaText,
                            style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 10.sp),
                            maxLines = 1
                        )
                    }
                }
            } else {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = "Add scores to see SGPA",
                        style = widgetBoldStyle(GlanceTheme.colors.onPrimaryContainer, 13.sp),
                        maxLines = 1
                    )
                    Text(
                        text = "Tap to enter marks",
                        style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 11.sp),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .cornerRadius(12.dp)
                    .background(GlanceTheme.colors.surface)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = snapshot.semesterName,
                    style = widgetBoldStyle(GlanceTheme.colors.onSurface, 11.sp),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        if (scores.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(22.dp)
                    .background(GlanceTheme.colors.surface)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No courses in active semester",
                    style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 12.sp),
                    maxLines = 1
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                itemsIndexed(scores) { index, item ->
                    Column(modifier = GlanceModifier.fillMaxWidth()) {
                        SubjectMarkRow(item = item)
                        if (index < scores.lastIndex) {
                            Spacer(modifier = GlanceModifier.height(5.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectMarkRow(item: WidgetCourseScore) {
    val pctText = if (item.hasMarks) "${item.totalScore.roundToInt()}%" else "--%"
    val badgeBg = if (item.hasMarks) GlanceTheme.colors.primary else GlanceTheme.colors.secondaryContainer
    val badgeFg = if (item.hasMarks) GlanceTheme.colors.onPrimary else GlanceTheme.colors.onSecondaryContainer

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(22.dp)
            .background(GlanceTheme.colors.surface)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${item.code} • $pctText",
            style = widgetBoldStyle(GlanceTheme.colors.onSurface, 12.sp),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Box(
            modifier = GlanceModifier
                .cornerRadius(10.dp)
                .background(badgeBg)
                .padding(horizontal = 8.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = item.gradeLabel,
                style = widgetBoldStyle(badgeFg, 11.sp),
                maxLines = 1
            )
        }
    }
}

class GpaMarksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GpaMarksWidget()
}
