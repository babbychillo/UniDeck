package com.unideck.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import com.unideck.app.R
import com.unideck.app.ui.components.AnimalCompanionSpecies
import com.unideck.app.widget.core.CycleWidgetItemAction
import com.unideck.app.widget.core.UniDeckGlanceTheme
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.UniDeckWidgetSnapshot
import com.unideck.app.widget.core.WidgetActionParams
import com.unideck.app.widget.core.WidgetDestination
import com.unideck.app.widget.core.WidgetExpressiveGraphics
import com.unideck.app.widget.core.WidgetStateKeys
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.resolveColorArgb
import com.unideck.app.widget.core.widgetBoldStyle
import com.unideck.app.widget.core.widgetMediumStyle

class ExamCompanionWidget : GlanceAppWidget() {

    companion object {
        private val SQUARE_2X2 = DpSize(110.dp, 110.dp)
    }

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SQUARE_2X2))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = UniDeckWidgetRepository.loadSnapshot(context)
        provideContent {
            val prefs = currentState<Preferences>()
            val examIdx = prefs[WidgetStateKeys.EXAM_INDEX] ?: 0
            UniDeckGlanceTheme(context = context, preferences = snapshot.preferences) {
                ExamCompanionContent(context = context, snapshot = snapshot, examIndex = examIdx)
            }
        }
    }
}

@Composable
private fun ExamCompanionContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot,
    examIndex: Int
) {
    val exams = snapshot.upcomingExams
    val isFreeOrHoliday = snapshot.isHoliday ||
        snapshot.isOutsideSemester ||
        (snapshot.todayClasses.isEmpty() && !snapshot.isExamDay) ||
        exams.isEmpty()

    val density = LocalContext.current.resources.displayMetrics.density

    if (isFreeOrHoliday) {
        val species = AnimalCompanionSpecies.fromKey(snapshot.companionSpecies)
        val mascotDrawableRes = when (species) {
            AnimalCompanionSpecies.BEE -> R.drawable.ic_fg_bee
            AnimalCompanionSpecies.PENGUIN -> R.drawable.ic_fg_penguin
            AnimalCompanionSpecies.CAT -> R.drawable.ic_fg_cat
            AnimalCompanionSpecies.RABBIT -> R.drawable.ic_fg_rabbit
        }
        val companionBitmap = WidgetExpressiveGraphics.renderCompanionDrawableBitmap(
            context = context,
            drawableResId = mascotDrawableRes,
            sizePx = (96f * density).toInt()
        )
        val statusLabel = when {
            snapshot.isHoliday -> snapshot.holidayName ?: "Holiday"
            snapshot.isOutsideSemester -> "Semester Break"
            exams.isEmpty() && snapshot.todayClasses.isEmpty() -> "Free Day"
            snapshot.todayClasses.isEmpty() -> "Free Day"
            else -> "No Upcoming Exams"
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(26.dp)
                .background(GlanceTheme.colors.surface)
                .clickable(openAppDestinationAction(context, WidgetDestination.TODAY))
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(64.dp)
                    .cornerRadius(20.dp)
                    .background(GlanceTheme.colors.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(companionBitmap),
                    contentDescription = species.label,
                    modifier = GlanceModifier.size(56.dp)
                )
            }
            Spacer(modifier = GlanceModifier.height(6.dp))
            Text(
                text = statusLabel,
                style = widgetBoldStyle(GlanceTheme.colors.onSurface, 13.sp).copy(textAlign = TextAlign.Center),
                maxLines = 1
            )
            Text(
                text = "${species.label} • ${snapshot.dayLabel}",
                style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 11.sp).copy(textAlign = TextAlign.Center),
                maxLines = 1
            )
        }
        return
    }

    val safeMod = exams.size.coerceAtLeast(1)
    val exam = exams[((examIndex % safeMod) + safeMod) % safeMod]
    val countdownLabel = when (exam.daysRemaining) {
        0 -> "Exam Today"
        1 -> "Next Exam in 1d"
        else -> "Next Exam in ${exam.daysRemaining}d"
    }

    val scallopBitmap = WidgetExpressiveGraphics.renderScallopedBadgeBitmap(
        sizePx = (160f * density).toInt(),
        fillColor = resolveColorArgb(GlanceTheme.colors.tertiaryContainer),
        lobes = 12
    )

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(26.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(
                actionRunCallback<CycleWidgetItemAction>(
                    actionParametersOf(
                        WidgetActionParams.STATE_KEY to WidgetStateKeys.EXAM_INDEX.name,
                        WidgetActionParams.DELTA to 1,
                        WidgetActionParams.MODULO to safeMod
                    )
                )
            )
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(scallopBitmap),
            contentDescription = "Exam countdown",
            modifier = GlanceModifier.size(124.dp)
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = GlanceModifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = countdownLabel,
                style = widgetBoldStyle(GlanceTheme.colors.onTertiaryContainer, 12.sp).copy(textAlign = TextAlign.Center),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(3.dp))
            Text(
                text = exam.title,
                style = widgetBoldStyle(GlanceTheme.colors.onTertiaryContainer, 14.sp).copy(textAlign = TextAlign.Center),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = "${exam.formattedDate} • ${exam.examTypeLabel}",
                style = widgetMediumStyle(GlanceTheme.colors.onTertiaryContainer, 10.sp).copy(textAlign = TextAlign.Center),
                maxLines = 1
            )
        }
    }
}

class ExamCompanionWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ExamCompanionWidget()
}
