package com.unideck.app.widget

import android.appwidget.AppWidgetManager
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
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.widget.core.SafeGlanceAppWidgetReceiver
import com.unideck.app.widget.core.UniDeckGlanceTheme
import com.unideck.app.widget.core.UniDeckWidgetNeutralPlaceholder
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.UniDeckWidgetSnapshot
import com.unideck.app.widget.core.WidgetDestination
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.widget.core.WidgetExpressiveGraphics
import com.unideck.app.widget.core.WidgetScheduleClass
import com.unideck.app.widget.core.WidgetStateKeys
import com.unideck.app.widget.core.formatDoneNextClassText
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.openSubjectDetailAction
import com.unideck.app.widget.core.resolveColorArgb
import com.unideck.app.widget.core.widgetBoldStyle
import com.unideck.app.widget.core.widgetMediumStyle
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime

class LiveClassWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    companion object {
        private val PILL_4X1 = DpSize(280.dp, 72.dp)
        private val PILL_5X1 = DpSize(340.dp, 72.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(PILL_4X1, PILL_5X1))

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
                        LiveClassPillContent(context = context, snapshot = currentSnapshot)
                    }
                }
            } else {
                UniDeckWidgetNeutralPlaceholder(context = context, cornerRadiusDp = 18)
            }
        }
    }
}

@Composable
private fun LiveClassPillContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot
) {
    val classes = snapshot.todayClasses
    val allMarkedDone = classes.isNotEmpty() && classes.all { it.attendanceStatus != null }
    val liveClass = if (!allMarkedDone) classes.firstOrNull { it.isLive } else null
    val nextClass = if (!allMarkedDone && liveClass == null) classes.firstOrNull { it.isUpcoming } else null
    val use24Hour = snapshot.preferences.use24HourFormat
    val nowTime = LocalTime.now()
    val nowMinutes = nowTime.hour * 60 + nowTime.minute
    val nowLabel = AcademicCalculator.formatMinutes(nowMinutes, use24Hour)

    // Tapping the pill marks nothing - it only opens Today.
    val tapAction = openAppDestinationAction(context, WidgetDestination.TODAY)

    val containerBg = GlanceTheme.colors.primaryContainer
    val containerFg = GlanceTheme.colors.onPrimaryContainer

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(48.dp)
            .background(GlanceTheme.colors.outline)
            .padding(1.dp)
    ) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(47.dp)
                .background(containerBg)
                .clickable(tapAction)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            when {
                liveClass != null -> LiveInProgressRow(
                    liveClass = liveClass,
                    use24Hour = use24Hour,
                    nowLabel = nowLabel,
                    containerFg = containerFg
                )
                nextClass != null -> UpcomingBreakRow(
                    nextClass = nextClass,
                    allClasses = classes,
                    nowMinutes = nowMinutes,
                    nowLabel = nowLabel,
                    use24Hour = use24Hour,
                    containerFg = containerFg
                )
                else -> FreeOrDoneRow(
                    snapshot = snapshot,
                    containerFg = containerFg
                )
            }
        }
    }
}

@Composable
private fun LiveInProgressRow(
    liveClass: WidgetScheduleClass,
    use24Hour: Boolean,
    nowLabel: String,
    containerFg: androidx.glance.unit.ColorProvider
) {
    val density = LocalContext.current.resources.displayMetrics.density
    val activeArgb = resolveColorArgb(GlanceTheme.colors.primary)
    val trackArgb = ColorUtils.setAlphaComponent(activeArgb, 68)
    val waveBitmap = WidgetExpressiveGraphics.renderWavyProgressBitmap(
        widthPx = 420,
        heightPx = 32,
        progress = liveClass.progressFraction,
        activeColor = activeArgb,
        trackColor = trackArgb,
        thumbColor = activeArgb,
        density = density
    )

    val heroCode = liveClass.code.ifBlank { liveClass.name.take(6) }
    val heroSub = liveClass.room.ifBlank { nowLabel }
    val pct = PercentageFormatter.roundFractionToInt(liveClass.progressFraction)
    val startText = AcademicCalculator.formatMinutes(liveClass.startMinutes, use24Hour)
    val endText = AcademicCalculator.formatMinutes(liveClass.endMinutes, use24Hour)

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = GlanceModifier.width(78.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = heroCode,
                style = widgetBoldStyle(containerFg, 20.sp),
                maxLines = 1
            )
            Text(
                text = heroSub,
                style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 11.sp),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.width(12.dp))

        Column(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${liveClass.minutesRemaining}m left • ${liveClass.name}",
                    style = widgetBoldStyle(containerFg, 12.sp),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = "$pct%",
                    style = widgetBoldStyle(GlanceTheme.colors.primary, 12.sp),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.height(3.dp))

            Image(
                provider = ImageProvider(waveBitmap),
                contentDescription = "Class progress $pct%",
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(14.dp)
            )

            Spacer(modifier = GlanceModifier.height(3.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = startText,
                    style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 10.sp),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                Text(
                    text = endText,
                    style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 10.sp),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun UpcomingBreakRow(
    nextClass: WidgetScheduleClass,
    allClasses: List<WidgetScheduleClass>,
    nowMinutes: Int,
    nowLabel: String,
    use24Hour: Boolean,
    containerFg: androidx.glance.unit.ColorProvider
) {
    val prevEndMinutes = allClasses
        .filter { it.endMinutes <= nextClass.startMinutes }
        .maxOfOrNull { it.endMinutes }
        ?: (nextClass.startMinutes - 60).coerceAtLeast(360)
    val span = (nextClass.startMinutes - prevEndMinutes).coerceAtLeast(1)
    val progress = ((nowMinutes - prevEndMinutes).toFloat() / span.toFloat()).coerceIn(0.04f, 0.96f)

    val density = LocalContext.current.resources.displayMetrics.density
    val activeArgb = resolveColorArgb(GlanceTheme.colors.primary)
    val trackArgb = ColorUtils.setAlphaComponent(activeArgb, 64)
    val waveBitmap = WidgetExpressiveGraphics.renderWavyProgressBitmap(
        widthPx = 420,
        heightPx = 32,
        progress = progress,
        activeColor = activeArgb,
        trackColor = trackArgb,
        thumbColor = activeArgb,
        density = density
    )

    val nextStartText = AcademicCalculator.formatMinutes(nextClass.startMinutes, use24Hour)
    val heroSub = nextClass.room.ifBlank { "Up next" }

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = GlanceModifier.width(78.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${nextClass.minutesUntilStart}m",
                style = widgetBoldStyle(containerFg, 22.sp),
                maxLines = 1
            )
            Text(
                text = heroSub,
                style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 11.sp),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.width(12.dp))

        Column(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Up next: ${nextClass.name}",
                    style = widgetBoldStyle(containerFg, 12.sp),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = "In ${nextClass.minutesUntilStart}m",
                    style = widgetBoldStyle(GlanceTheme.colors.primary, 12.sp),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.height(3.dp))

            Image(
                provider = ImageProvider(waveBitmap),
                contentDescription = "Starts in ${nextClass.minutesUntilStart} minutes",
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(14.dp)
            )

            Spacer(modifier = GlanceModifier.height(3.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = nowLabel,
                    style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 10.sp),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                Text(
                    text = nextStartText,
                    style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 10.sp),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FreeOrDoneRow(
    snapshot: UniDeckWidgetSnapshot,
    containerFg: androidx.glance.unit.ColorProvider
) {
    val classes = snapshot.todayClasses
    val isFreeOrHoliday = classes.isEmpty()
    val markedCount = classes.count { it.attendanceStatus != null }
    val density = LocalContext.current.resources.displayMetrics.density

    val title = when {
        isFreeOrHoliday -> "No classes today"
        else -> formatDoneNextClassText(snapshot.nextScheduledClass)
    }
    val subtitle = when {
        snapshot.isHoliday -> snapshot.holidayName?.ifBlank { "Holiday • Tap to open Today" } ?: "Holiday • Tap to open Today"
        snapshot.isExamDay -> "Exam day • Tap to open Today"
        isFreeOrHoliday -> "Tap to open Today"
        markedCount == classes.size -> "All ${classes.size} marked • Tap to open Today"
        else -> "$markedCount/${classes.size} marked • Tap to open Today"
    }
    val badgeText = when {
        isFreeOrHoliday -> if (snapshot.isHoliday) "Holiday" else if (snapshot.isExamDay) "Exam" else "Free day"
        else -> "$markedCount/${classes.size}"
    }

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isFreeOrHoliday) {
            val bodyArgb = resolveColorArgb(GlanceTheme.colors.surface)
            val accentArgb = resolveColorArgb(GlanceTheme.colors.primary)
            val detailArgb = resolveColorArgb(GlanceTheme.colors.onSurface)
            val companionBitmap = WidgetExpressiveGraphics.renderCompanionIllustrationBitmap(
                sizePx = (44f * density).toInt(),
                species = snapshot.companionSpecies,
                bodyColor = bodyArgb,
                accentColor = accentArgb,
                detailColor = detailArgb
            )
            Image(
                provider = ImageProvider(companionBitmap),
                contentDescription = "Companion",
                modifier = GlanceModifier.width(42.dp).height(42.dp)
            )
            Spacer(modifier = GlanceModifier.width(10.dp))
        }
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = title,
                style = widgetBoldStyle(containerFg, 14.sp),
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 11.sp),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        Box(
            modifier = GlanceModifier
                .cornerRadius(16.dp)
                .background(GlanceTheme.colors.surface)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badgeText,
                style = widgetBoldStyle(GlanceTheme.colors.onSurface, 11.sp),
                maxLines = 1
            )
        }
    }
}

class LiveClassWidgetReceiver : SafeGlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LiveClassWidget()

    override fun onEnabled(context: Context) {
        runCatching { super.onEnabled(context) }
        scheduleNextTickSafely(context.applicationContext)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        runCatching { super.onUpdate(context, appWidgetManager, appWidgetIds) }
        scheduleNextTickSafely(context.applicationContext)
    }

    override fun onDisabled(context: Context) {
        runCatching { super.onDisabled(context) }
        runCatching { LiveClassWidgetScheduler.cancelAll(context.applicationContext) }
    }

    private fun scheduleNextTickSafely(appContext: Context) {
        // Do NOT call goAsync() here: GlanceAppWidgetReceiver.onReceive already manages goAsync()
        // for widget broadcasts, and a nested goAsync() risks IllegalStateException on HyperOS/Android.
        val exceptionHandler = CoroutineExceptionHandler { _, _ -> }
        CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler).launch {
            runCatching { LiveClassWidgetScheduler.scheduleNextTick(appContext) }
        }
    }
}
