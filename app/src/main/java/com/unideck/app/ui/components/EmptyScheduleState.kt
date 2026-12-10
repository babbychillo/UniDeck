package com.unideck.app.ui.components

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.unideck.app.ui.companions.freeday.FreeDayCompanionStage

/**
 * Minimal Material 3 Expressive empty state for days with no scheduled classes,
 * holidays, or dates outside/after the active semester window.
 * Renders only the Free Day companion (pure animation on tap) and the factual state title.
 */
@Composable
fun NoClassesEmptyState(
    titleText: String,
    @Suppress("UNUSED_PARAMETER") subtitleText: String,
    isOutsideSemester: Boolean = false,
    companionEnabled: Boolean = true,
    selectedCompanion: String = AnimalCompanionSpecies.RABBIT.key,
    @Suppress("UNUSED_PARAMETER") supportLines: List<String> = emptyList(),
    hapticsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val showCompanion = companionEnabled && selectedCompanion.isNotBlank()

    val fallbackIcon = if (isOutsideSemester) {
        Icons.Rounded.CalendarToday
    } else {
        Icons.Rounded.EventAvailable
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 16.dp)
            .testTag("empty_schedule_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        if (showCompanion) {
            FreeDayCompanionStage(
                speciesKey = selectedCompanion,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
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
                .padding(horizontal = 32.dp)
        )
    }
}
