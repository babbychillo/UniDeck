package com.unideck.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unideck.app.data.prefs.ThemeMode
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.ui.components.IconAnimationType
import com.unideck.app.ui.components.expressiveIconTap
import com.unideck.app.ui.components.rememberUniDeckHaptics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SettingsHubItem(
    val key: String,
    val icon: ImageVector,
    val iconAnimationType: IconAnimationType = IconAnimationType.CHECK_POP,
    val title: String,
    val subtitle: String,
    val statusText: String,
    val highlightStatus: Boolean = false,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    semesterCount: Int = 1,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenAcademic: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenShareTimetable: () -> Unit = {},
    onOpenBackup: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onSaveUserProfile: (String, Int?, Int?) -> Unit = { _, _, _ -> },
    onReplayTutorial: () -> Unit
) {
    val haptics = rememberUniDeckHaptics()

    val themeSummary = remember(preferences.themeMode, preferences.dynamicMonetEnabled) {
        when (preferences.themeMode) {
            ThemeMode.DARK -> "Dark"
            ThemeMode.LIGHT -> "Light"
            ThemeMode.SYSTEM -> "Auto"
        } + if (preferences.dynamicMonetEnabled) " · Dynamic" else ""
    }

    val academicSummary = remember(preferences.minAttendanceThreshold, preferences.completedSemesterIds) {
        buildString {
            append("${preferences.minAttendanceThreshold}% target")
            if (preferences.completedSemesterIds.isNotEmpty()) {
                append(" · ${preferences.completedSemesterIds.size} done")
            }
        }
    }

    val reminderStatus = remember(preferences.use24HourFormat, preferences.reminderLeadMinutes) {
        val clockLabel = if (preferences.use24HourFormat) "24h" else "12h"
        if (preferences.reminderLeadMinutes > 0) {
            "${preferences.reminderLeadMinutes}m · $clockLabel"
        } else {
            "Off · $clockLabel"
        }
    }

    val backupStatus = remember(preferences.autoBackupEnabled) {
        if (preferences.autoBackupEnabled) "Auto-save on" else "Manual"
    }

    val personalizationItems = remember(
        themeSummary,
        preferences.dynamicMonetEnabled,
        haptics,
        onOpenAppearance
    ) {
        listOf(
            SettingsHubItem(
                key = "settings_row_appearance",
                icon = Icons.Filled.Palette,
                iconAnimationType = IconAnimationType.PALETTE_TILT,
                title = "Look & Feel",
                subtitle = "Theme colors, dark mode, font & app icon",
                statusText = themeSummary,
                highlightStatus = preferences.dynamicMonetEnabled,
                testTag = "settings_row_appearance",
                onClick = {
                    haptics.tick()
                    onOpenAppearance()
                }
            )
        )
    }

    val academicItems = remember(
        academicSummary,
        reminderStatus,
        preferences.reminderLeadMinutes,
        haptics,
        onOpenAcademic,
        onOpenReminders
    ) {
        listOf(
            SettingsHubItem(
                key = "settings_row_academic",
                icon = Icons.Filled.School,
                iconAnimationType = IconAnimationType.CAP_TOSS,
                title = "Academic & Semesters",
                subtitle = "Attendance target, semesters & profile",
                statusText = academicSummary,
                highlightStatus = true,
                testTag = "settings_row_academic",
                onClick = {
                    haptics.tick()
                    onOpenAcademic()
                }
            ),
            SettingsHubItem(
                key = "settings_row_reminders",
                icon = Icons.Filled.NotificationsActive,
                iconAnimationType = IconAnimationType.BELL_RING,
                title = "Reminders & Time",
                subtitle = "Class alerts, lead time & 24-hour clock",
                statusText = reminderStatus,
                highlightStatus = preferences.reminderLeadMinutes > 0,
                testTag = "settings_row_reminders",
                onClick = {
                    haptics.tick()
                    onOpenReminders()
                }
            )
        )
    }

    val shareTimetableItems = remember(semesterCount, haptics, onOpenShareTimetable) {
        val badgeText = if (semesterCount > 1) "$semesterCount Sem" else "Multi-Sem"
        listOf(
            SettingsHubItem(
                key = "settings_row_share_timetable",
                icon = Icons.Filled.CalendarMonth,
                iconAnimationType = IconAnimationType.FOLDER_OPEN,
                title = "Share Timetable",
                subtitle = "Share separate, all, or selected semesters",
                statusText = badgeText,
                highlightStatus = true,
                testTag = "settings_row_share_timetable",
                onClick = {
                    haptics.tick()
                    onOpenShareTimetable()
                }
            )
        )
    }

    val storageItems = remember(
        backupStatus,
        preferences.autoBackupEnabled,
        haptics,
        onOpenBackup
    ) {
        listOf(
            SettingsHubItem(
                key = "settings_row_backup",
                icon = Icons.Filled.Backup,
                iconAnimationType = IconAnimationType.SHIELD_PULSE,
                title = "Backup & Restore",
                subtitle = "Local .unideck backups & auto-save",
                statusText = backupStatus,
                highlightStatus = preferences.autoBackupEnabled,
                testTag = "settings_row_backup",
                onClick = {
                    haptics.tick()
                    onOpenBackup()
                }
            )
        )
    }

    val setupItems = remember(preferences.hasCompletedOnboarding, haptics, onReplayTutorial) {
        listOf(
            SettingsHubItem(
                key = "settings_row_replay_tutorial",
                icon = Icons.Filled.AutoAwesome,
                iconAnimationType = IconAnimationType.STAR_TWINKLE,
                title = "Setup Wizard",
                subtitle = "Revisit the interactive companion setup",
                statusText = if (preferences.hasCompletedOnboarding) "Completed" else "Pending",
                highlightStatus = !preferences.hasCompletedOnboarding,
                testTag = "settings_row_replay_tutorial",
                onClick = {
                    haptics.tick()
                    onReplayTutorial()
                }
            )
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                val backInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        haptics.tick()
                        onBack()
                    },
                    interactionSource = backInteraction,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.expressiveIconTap(
                            type = IconAnimationType.BACK_NUDGE,
                            interactionSource = backInteraction
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "settings_display_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    InterlockingGearsHeaderCanvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(88.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tweak your experience",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            item(key = "settings_group_personalization") {
                SettingsGroupCard(
                    title = "Personalization",
                    items = personalizationItems
                )
            }

            item(key = "settings_group_academics") {
                SettingsGroupCard(
                    title = "Academics & Schedule",
                    items = academicItems
                )
            }

            item(key = "settings_group_share_timetable") {
                SettingsGroupCard(
                    title = "Share Timetable",
                    items = shareTimetableItems
                )
            }

            item(key = "settings_group_storage") {
                SettingsGroupCard(
                    title = "Storage & Backups",
                    items = storageItems
                )
            }

            item(key = "settings_group_setup") {
                SettingsGroupCard(
                    title = "Setup & Companion",
                    items = setupItems
                )
            }
        }
    }
}

@Composable
private fun InterlockingGearsHeaderCanvas(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "settings_gears")
    // 12-tooth center gear: 1 rotation per 12s (clockwise)
    val angleCenter by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gear_center"
    )
    // 9-tooth upper-right gear: 12/9 = 4/3x speed -> 9s (counter-clockwise)
    val angleRight by transition.animateFloat(
        initialValue = 0f,
        targetValue = -360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gear_right"
    )
    // 6-tooth lower-left gear: 12/6 = 2x speed -> 6s (clockwise)
    val angleLeft by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gear_left"
    )

    val primary = cs.primary
    val primaryContainer = cs.primaryContainer
    val tertiary = cs.tertiary
    val tertiaryContainer = cs.tertiaryContainer
    val secondary = cs.secondary
    val secondaryContainer = cs.secondaryContainer
    val surfaceColor = cs.background

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f

        // Soft Material You tonal radial glow behind gears
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryContainer.copy(alpha = 0.42f),
                    tertiaryContainer.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.95f
            ),
            radius = size.minDimension * 0.95f,
            center = Offset(cx, cy)
        )

        // Subtle curved orbital motion arcs
        val orbitRadius = 46.dp.toPx()
        drawArc(
            color = primary.copy(alpha = 0.18f),
            startAngle = -35f + angleCenter * 0.25f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(cx - orbitRadius, cy - orbitRadius),
            size = Size(orbitRadius * 2f, orbitRadius * 2f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = tertiary.copy(alpha = 0.20f),
            startAngle = 145f + angleCenter * 0.25f,
            sweepAngle = 68f,
            useCenter = false,
            topLeft = Offset(cx - orbitRadius, cy - orbitRadius),
            size = Size(orbitRadius * 2f, orbitRadius * 2f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )

        val centerR = 23.dp.toPx()
        val rightR = 17.dp.toPx()
        val leftR = 12.5.dp.toPx()

        val pitchRight = centerR + rightR - 3.5.dp.toPx()
        val rightAngleRad = (-28f * PI / 180f).toFloat()
        val rightCenter = Offset(
            x = cx + pitchRight * cos(rightAngleRad),
            y = cy + pitchRight * sin(rightAngleRad)
        )

        val pitchLeft = centerR + leftR - 3.dp.toPx()
        val leftAngleRad = (152f * PI / 180f).toFloat()
        val leftCenter = Offset(
            x = cx + pitchLeft * cos(leftAngleRad),
            y = cy + pitchLeft * sin(leftAngleRad)
        )

        drawGear(
            center = rightCenter,
            outerRadius = rightR,
            innerRadius = rightR * 0.74f,
            hubRadius = rightR * 0.34f,
            teeth = 9,
            rotationDegrees = angleRight + 20f,
            fillColor = tertiary.copy(alpha = 0.85f),
            hubColor = tertiaryContainer,
            holeColor = surfaceColor
        )

        drawGear(
            center = leftCenter,
            outerRadius = leftR,
            innerRadius = leftR * 0.72f,
            hubRadius = leftR * 0.34f,
            teeth = 6,
            rotationDegrees = angleLeft + 30f,
            fillColor = secondary.copy(alpha = 0.85f),
            hubColor = secondaryContainer,
            holeColor = surfaceColor
        )

        drawGear(
            center = Offset(cx, cy),
            outerRadius = centerR,
            innerRadius = centerR * 0.76f,
            hubRadius = centerR * 0.36f,
            teeth = 12,
            rotationDegrees = angleCenter,
            fillColor = primary,
            hubColor = primaryContainer,
            holeColor = surfaceColor
        )
    }
}

private fun DrawScope.drawGear(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    hubRadius: Float,
    teeth: Int,
    rotationDegrees: Float,
    fillColor: Color,
    hubColor: Color,
    holeColor: Color
) {
    rotate(degrees = rotationDegrees, pivot = center) {
        val path = Path()
        val step = (2.0 * PI) / teeth
        val toothHalf = step * 0.24
        val valleyHalf = step * 0.26

        for (i in 0 until teeth) {
            val a0 = i * step
            val a1 = a0 + valleyHalf * 0.5
            val a2 = a0 + valleyHalf
            val a3 = a2 + toothHalf * 0.3
            val a4 = a3 + toothHalf * 0.7
            val a5 = a4 + toothHalf * 0.3

            fun pt(angle: Double, r: Float): Offset = Offset(
                x = center.x + r * cos(angle).toFloat(),
                y = center.y + r * sin(angle).toFloat()
            )

            val p1 = pt(a1, innerRadius)
            val p2 = pt(a2, innerRadius)
            val p3 = pt(a3, outerRadius)
            val p4 = pt(a4, outerRadius)
            val p5 = pt(a5, innerRadius)

            if (i == 0) {
                path.moveTo(p1.x, p1.y)
            } else {
                path.lineTo(p1.x, p1.y)
            }
            path.lineTo(p2.x, p2.y)
            path.lineTo(p3.x, p3.y)
            path.lineTo(p4.x, p4.y)
            path.lineTo(p5.x, p5.y)
        }
        path.close()
        drawPath(path = path, color = fillColor)
        drawCircle(color = hubColor, radius = hubRadius * 1.35f, center = center)
        drawCircle(color = holeColor, radius = hubRadius * 0.7f, center = center)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsGroupCard(
    title: String,
    items: List<SettingsHubItem>
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 10.dp, bottom = 6.dp)
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { index, item ->
                    val rowInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = rowInteraction,
                                indication = LocalIndication.current,
                                onClick = item.onClick
                            )
                            .testTag(item.testTag)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(24.dp)
                                .expressiveIconTap(
                                    type = item.iconAnimationType,
                                    interactionSource = rowInteraction
                                )
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                SettingsStatusPill(
                                    text = item.statusText,
                                    highlighted = item.highlightStatus
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (index < items.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsStatusPill(
    text: String,
    highlighted: Boolean
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (highlighted) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
