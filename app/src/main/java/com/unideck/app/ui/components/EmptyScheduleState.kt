package com.unideck.app.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.runtime.mutableIntStateOf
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
    val context = LocalContext.current
    val showCompanion = companionEnabled && selectedCompanion.isNotBlank()
    val lines = remember(supportLines, subtitleText) {
        supportLines.ifEmpty { listOf(subtitleText) }.filter { it.isNotBlank() }
    }
    var quoteIndex by remember(selectedCompanion, titleText, lines) { mutableIntStateOf(0) }
    val activeQuote = if (lines.isNotEmpty()) lines[quoteIndex % lines.size] else subtitleText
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
        if (showCompanion) {
            FreeDayCompanionStage(
                speciesKey = selectedCompanion,
                hapticsEnabled = hapticsEnabled,
                onTapCycleQuote = {
                    if (lines.size > 1) {
                        quoteIndex = (quoteIndex + 1) % lines.size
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
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = cs.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        )

        if (activeQuote.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            if (reducedMotion) {
                Text(
                    text = activeQuote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp)
                )
            } else {
                AnimatedContent(
                    targetState = activeQuote,
                    transitionSpec = {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    },
                    label = "companion_quote_transition"
                ) { quote ->
                    Text(
                        text = quote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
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
