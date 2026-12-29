package com.unideck.app.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.unideck.app.ui.companions.freeday.FreeDayCompanionStage

/**
 * Balanced Material 3 Expressive empty state for days with no scheduled classes,
 * holidays, or dates outside/after the active semester window.
 * Displays the ~140dp Free Day companion (no circular ring/card), date-paired heading,
 * and tap-to-cycle companion-matched motivational line.
 * When the companion storms off for the session (GONE_FOR_SESSION), hides the companion
 * slot and its dialogue line cleanly without flicker or layout jump; tapping the quiet
 * empty space reveals a subtle return hint.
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
    val sessionSnap = if (showCompanion) CompanionSessionStore.snapshotFor(selectedCompanion) else CompanionPokeSnapshot()
    val isGoneAndHidden = showCompanion &&
        sessionSnap.stage == CompanionAngerStage.GONE_FOR_SESSION &&
        sessionSnap.exitAnimationFinished
    var showGoneHint by remember(selectedCompanion, isGoneAndHidden) { mutableStateOf(false) }

    val calmLines = remember(selectedCompanion, situation, supportLines, subtitleText) {
        val catalogLines = CompanionPersonalityCatalog.linesForSituation(selectedCompanion, situation)
        supportLines.ifEmpty { catalogLines.ifEmpty { listOf(subtitleText) } }.filter { it.isNotBlank() }
    }
    var quoteIndex by remember(selectedCompanion, titleText, calmLines) { mutableIntStateOf(0) }
    val activeQuote = when {
        !showCompanion -> calmLines.firstOrNull().orEmpty()
        sessionSnap.stage != CompanionAngerStage.CALM -> CompanionPersonalityCatalog.resolveDialogue(
            speciesKey = selectedCompanion,
            situation = situation,
            angerStage = sessionSnap.stage,
            lineIndex = sessionSnap.lineIndex
        )
        calmLines.isNotEmpty() -> calmLines[quoteIndex % calmLines.size]
        else -> subtitleText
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
            .padding(top = 20.dp, bottom = 12.dp)
            .testTag("empty_schedule_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isGoneAndHidden) {
            // Minimal quiet slot with zero flicker; tapping reveals a subtle return hint.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showGoneHint = !showGoneHint }
                    .testTag("companion_gone_slot"),
                contentAlignment = Alignment.Center
            ) {
                if (showGoneHint) {
                    Text(
                        text = COMPANION_GONE_HINT,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                } else {
                    Text(
                        text = "...",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant.copy(alpha = 0.38f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        } else if (showCompanion) {
            FreeDayCompanionStage(
                speciesKey = selectedCompanion,
                hapticsEnabled = hapticsEnabled,
                onTapCycleQuote = {
                    if (calmLines.size > 1) {
                        quoteIndex = (quoteIndex + 1) % calmLines.size
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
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

        val quoteColor = when {
            showCompanion && sessionSnap.stage == CompanionAngerStage.FURIOUS_SECOND -> cs.error
            showCompanion && sessionSnap.stage == CompanionAngerStage.GONE_FOR_SESSION -> cs.error.copy(alpha = 0.9f)
            showCompanion && sessionSnap.stage == CompanionAngerStage.ANNOYED_FIRST -> cs.onSurface
            else -> cs.onSurfaceVariant
        }

        AnimatedVisibility(
            visible = !isGoneAndHidden && activeQuote.isNotBlank(),
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160))
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(6.dp))
                if (reducedMotion) {
                    Text(
                        text = activeQuote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = quoteColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp)
                    )
                } else {
                    AnimatedContent(
                        targetState = activeQuote,
                        transitionSpec = {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(160))
                        },
                        label = "companion_quote_transition"
                    ) { quote ->
                        Text(
                            text = quote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = quoteColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp)
                        )
                    }
                }
            }
        }
    }
}
