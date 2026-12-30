package com.unideck.app.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.unideck.app.ui.companions.freeday.CompanionCaptionState
import com.unideck.app.ui.companions.freeday.CompanionCaptionTone
import com.unideck.app.ui.companions.freeday.FreeDayCompanionStage

/**
 * Balanced Material 3 Expressive empty state for days with no scheduled classes,
 * holidays, or dates outside/after the active semester window.
 * Displays the interactive Free Day companion stage (generous non-clipping canvas),
 * date-paired heading, and single-source AnimatedContent caption keyed on
 * (captionId, text) so rapid taps cleanly replace subtitles with zero overlap.
 */
@Composable
fun NoClassesEmptyState(
    titleText: String,
    subtitleText: String,
    isOutsideSemester: Boolean = false,
    companionEnabled: Boolean = true,
    selectedCompanion: String = AnimalCompanionSpecies.RABBIT.key,
    supportLines: List<String> = emptyList(),
    situation: CompanionSituation = CompanionSituation.NORMAL_DAY,
    hapticsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val showCompanion = companionEnabled && selectedCompanion.isNotBlank()

    val calmLines = remember(selectedCompanion, situation, supportLines, subtitleText) {
        val catalogLines = CompanionPersonalityCatalog.linesForSituation(selectedCompanion, situation)
        supportLines.ifEmpty { catalogLines.ifEmpty { listOf(subtitleText) } }.filter { it.isNotBlank() }
    }
    val defaultCaption = calmLines.firstOrNull() ?: subtitleText
    var liveCaption by remember(selectedCompanion, titleText, defaultCaption) {
        mutableStateOf(
            CompanionCaptionState(
                captionId = 0L,
                text = defaultCaption,
                tone = CompanionCaptionTone.CALM
            )
        )
    }
    var lastFallbackId by remember(selectedCompanion, titleText) { mutableLongStateOf(0L) }

    val activeCaption = remember(liveCaption, defaultCaption) {
        if (liveCaption.text.isNotBlank()) {
            liveCaption
        } else {
            CompanionCaptionState(
                captionId = liveCaption.captionId.coerceAtLeast(lastFallbackId),
                text = defaultCaption,
                tone = CompanionCaptionTone.CALM
            )
        }
    }

    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val fallbackIcon = if (isOutsideSemester) {
        Icons.Rounded.CalendarToday
    } else {
        Icons.Rounded.EventAvailable
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 12.dp)
            .testTag("empty_schedule_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (showCompanion) {
            FreeDayCompanionStage(
                speciesKey = selectedCompanion,
                hapticsEnabled = hapticsEnabled,
                onCaptionChange = { caption ->
                    if (caption.text.isBlank()) {
                        lastFallbackId = caption.captionId
                        liveCaption = CompanionCaptionState(
                            captionId = caption.captionId,
                            text = defaultCaption,
                            tone = CompanionCaptionTone.CALM
                        )
                    } else {
                        liveCaption = caption
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
        } else {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.primaryContainer,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = titleText,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        Text(
            text = titleText,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        )

        val quoteColor = when (activeCaption.tone) {
            CompanionCaptionTone.FRUSTRATED_2 -> cs.error
            CompanionCaptionTone.FRUSTRATED_1 -> cs.onSurface
            CompanionCaptionTone.POUTING -> cs.onSurfaceVariant.copy(alpha = 0.92f)
            CompanionCaptionTone.HERO -> cs.primary
            CompanionCaptionTone.FORGIVE -> cs.tertiary
            CompanionCaptionTone.PLAYFUL,
            CompanionCaptionTone.CALM -> cs.onSurfaceVariant
        }

        if (activeCaption.text.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                if (reducedMotion) {
                    Text(
                        text = activeCaption.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = quoteColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    AnimatedContent(
                        targetState = activeCaption.captionId to activeCaption.text,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(140)) +
                                slideInVertically(animationSpec = tween(140)) { it / 3 }) togetherWith
                                fadeOut(animationSpec = tween(100)) using
                                SizeTransform(clip = false)
                        },
                        label = "companion_caption_transition"
                    ) { (_, text) ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = quoteColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
