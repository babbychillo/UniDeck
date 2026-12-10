package com.unideck.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.unideck.app.ui.companions.freeday.FreeDayCompanionStage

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
    val showCompanion = companionEnabled && selectedCompanion.isNotBlank()

    var storyBeatIndex by remember(selectedCompanion) { mutableIntStateOf(0) }
    var storyCaption by remember(selectedCompanion) { mutableStateOf("") }
    var isSpecialCaption by remember(selectedCompanion) { mutableStateOf(false) }

    val fallbackIcon = if (isOutsideSemester) {
        Icons.Rounded.CalendarToday
    } else {
        Icons.Rounded.EventAvailable
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 20.dp)
            .testTag("empty_schedule_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        if (showCompanion) {
            FreeDayCompanionStage(
                speciesKey = selectedCompanion,
                hapticsEnabled = hapticsEnabled,
                onStoryBeatChange = { beatIndex, captionText, special ->
                    storyBeatIndex = beatIndex
                    storyCaption = captionText
                    isSpecialCaption = special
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
            Spacer(modifier = Modifier.height(16.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = cs.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 260.dp)
            )

            if (showCompanion && storyCaption.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSpecialCaption) {
                        cs.errorContainer.copy(alpha = 0.85f)
                    } else {
                        cs.secondaryContainer.copy(alpha = 0.78f)
                    },
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .testTag("empty_state_insight_pill")
                ) {
                    AnimatedContent(
                        targetState = storyCaption,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 4 }) togetherWith
                                (fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 4 })
                        },
                        label = "empty_state_story_beat"
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isSpecialCaption) {
                                cs.onErrorContainer
                            } else {
                                cs.onSecondaryContainer
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("empty_state_story_dots")
                ) {
                    repeat(5) { index ->
                        val isActive = index == storyBeatIndex.coerceIn(0, 4)
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (isActive) 16.dp else 6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isActive) {
                                        cs.primary
                                    } else {
                                        cs.onSurfaceVariant.copy(alpha = 0.25f)
                                    }
                                )
                        )
                    }
                }
            } else if (!showCompanion && supportLines.isNotEmpty()) {
                val minimalLine = supportLines.firstOrNull().orEmpty()
                if (minimalLine.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = minimalLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
