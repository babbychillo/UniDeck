package com.unideck.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Centered Material 3 Expressive empty state for days with no scheduled classes,
 * holidays, or dates outside/after the active semester window.
 * Strictly dedicated to warm moral support and companionship — zero utility buttons
 * or attendance-target calculators.
 */
@Composable
fun NoClassesEmptyState(
    titleText: String,
    subtitleText: String,
    isOutsideSemester: Boolean = false,
    companionEnabled: Boolean = true,
    selectedCompanion: String = AnimalCompanionSpecies.RABBIT.key,
    supportLines: List<String> = emptyList(),
    hapticsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val globalHapticsEnabled = LocalHapticsEnabled.current
    val haptics = remember(view, hapticsEnabled, globalHapticsEnabled) {
        UniDeckHaptics(view, enabled = hapticsEnabled && globalHapticsEnabled)
    }

    val species = remember(selectedCompanion) { AnimalCompanionSpecies.fromKey(selectedCompanion) }
    var lineIndex by remember(supportLines, selectedCompanion) { mutableIntStateOf(0) }
    var activeMood by remember(selectedCompanion) { mutableStateOf(CompanionMood.IDLE) }

    val cycleSupportLine = remember(supportLines) {
        {
            if (supportLines.isNotEmpty()) {
                lineIndex = (lineIndex + 1) % supportLines.size
            }
        }
    }

    val liveReactionLine = remember(activeMood, species) {
        when (activeMood) {
            CompanionMood.IDLE -> null
            CompanionMood.HAPPY -> when (species) {
                AnimalCompanionSpecies.RABBIT -> "Hop-hop! Glad you stopped by!"
                AnimalCompanionSpecies.BEE -> "Bzzz! Sending sweet energy your way!"
                AnimalCompanionSpecies.PENGUIN -> "Happy waddle! You're doing great!"
                AnimalCompanionSpecies.CAT -> "Mrrrow~ cozy vibes only today!"
            }
            CompanionMood.PETTED -> when (species) {
                AnimalCompanionSpecies.RABBIT -> "Hehe, gentle ear rubs are the best!"
                AnimalCompanionSpecies.BEE -> "Bzzz~ pure honey bliss!"
                AnimalCompanionSpecies.PENGUIN -> "Warm flipper flaps! Thank you!"
                AnimalCompanionSpecies.CAT -> "Purrrr~ right behind the ears!"
            }
            CompanionMood.ANGRY -> when (species) {
                AnimalCompanionSpecies.RABBIT -> "Hmph! Careful, you'll drop my carrot!"
                AnimalCompanionSpecies.BEE -> "Hey! Easy on the buzz-pokes!"
                AnimalCompanionSpecies.PENGUIN -> "Brrr! Too many pokes, human!"
                AnimalCompanionSpecies.CAT -> "Hiss! Personal space, please!"
            }
            CompanionMood.PEEKING -> when (species) {
                AnimalCompanionSpecies.RABBIT -> "Peeking back... truce? Tap to coax me!"
                AnimalCompanionSpecies.BEE -> "Still buzzing over here... gentle pats?"
                AnimalCompanionSpecies.PENGUIN -> "Peeking from the ice... all good now?"
                AnimalCompanionSpecies.CAT -> "Staring from the corner... pet me nicely!"
            }
            CompanionMood.DRAGGING -> when (species) {
                AnimalCompanionSpecies.RABBIT -> "Whoa—bunny lift-off!"
                AnimalCompanionSpecies.BEE -> "Wheee! Flying without my wings!"
                AnimalCompanionSpecies.PENGUIN -> "Ack! Penguins aren't meant to fly!"
                AnimalCompanionSpecies.CAT -> "Hey! Put all four paws back down!"
            }
        }
    }

    val activePillText = liveReactionLine
        ?: supportLines.getOrNull(lineIndex.coerceIn(0, (supportLines.lastIndex).coerceAtLeast(0)))

    val fallbackIcon = if (isOutsideSemester) {
        Icons.Rounded.CalendarToday
    } else {
        Icons.Rounded.EventAvailable
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 290.dp)
            .padding(horizontal = 24.dp, vertical = 28.dp)
            .testTag("empty_schedule_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (companionEnabled) {
                AnimalCompanionView(
                    species = selectedCompanion,
                    modifier = Modifier.size(136.dp),
                    interactive = true,
                    showBackdrop = true,
                    hapticsEnabled = hapticsEnabled,
                    onTap = cycleSupportLine,
                    onMoodChange = { activeMood = it }
                )
            } else {
                Surface(
                    shape = CircleShape,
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
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = titleText,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = cs.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = subtitleText,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (!activePillText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = CircleShape,
                color = when (activeMood) {
                    CompanionMood.ANGRY, CompanionMood.PEEKING -> cs.errorContainer.copy(alpha = 0.85f)
                    CompanionMood.PETTED, CompanionMood.HAPPY -> cs.primaryContainer.copy(alpha = 0.88f)
                    else -> cs.secondaryContainer.copy(alpha = 0.78f)
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        haptics.tick()
                        cycleSupportLine()
                    }
                    .testTag("empty_state_insight_pill")
            ) {
                AnimatedContent(
                    targetState = activePillText,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "empty_state_moral_support"
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = when (activeMood) {
                            CompanionMood.ANGRY, CompanionMood.PEEKING -> cs.onErrorContainer
                            CompanionMood.PETTED, CompanionMood.HAPPY -> cs.onPrimaryContainer
                            else -> cs.onSecondaryContainer
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}
