package com.unideck.app.widget.core

import android.content.Context
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.prefs.ThemeMode
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.ui.theme.boostDynamicColorScheme
import com.unideck.app.ui.theme.buildDarkScheme
import com.unideck.app.ui.theme.buildLightScheme
import com.unideck.app.ui.theme.resolveUniDeckPalette

/**
 * Material You Expressive Glance theme adapting cleanly to Light, Dark, and wallpaper Monet palettes
 * without pitch-black (#000000) lock-in or hardcoded neon colors.
 */
@Composable
fun UniDeckGlanceTheme(
    context: Context,
    preferences: UserPreferences,
    content: @Composable () -> Unit
) {
    val pureTheme = preferences.pitchBlackEnabled
    if (preferences.dynamicMonetEnabled &&
        preferences.themeMode == ThemeMode.SYSTEM &&
        !pureTheme &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        GlanceTheme(content = content)
        return
    }

    val palette = resolveUniDeckPalette(preferences.accentKey)
    val lightScheme = if (preferences.dynamicMonetEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        boostDynamicColorScheme(
            base = dynamicLightColorScheme(context),
            useDark = false,
            pitchBlack = false,
            pureTheme = pureTheme
        )
    } else {
        buildLightScheme(palette = palette, pureTheme = pureTheme, paletteStyle = preferences.paletteStyle)
    }

    val darkScheme = if (preferences.dynamicMonetEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        boostDynamicColorScheme(
            base = dynamicDarkColorScheme(context),
            useDark = true,
            pitchBlack = pureTheme,
            pureTheme = pureTheme
        )
    } else {
        buildDarkScheme(palette = palette, pureTheme = pureTheme, paletteStyle = preferences.paletteStyle)
    }

    val providers = when (preferences.themeMode) {
        ThemeMode.LIGHT -> ColorProviders(light = lightScheme, dark = lightScheme)
        ThemeMode.DARK -> ColorProviders(light = darkScheme, dark = darkScheme)
        ThemeMode.SYSTEM -> ColorProviders(light = lightScheme, dark = darkScheme)
    }

    GlanceTheme(colors = providers, content = content)
}

@Composable
fun resolveColorArgb(colorProvider: ColorProvider): Int =
    colorProvider.getColor(LocalContext.current).toArgb()

fun widgetBoldStyle(
    color: ColorProvider,
    fontSize: TextUnit = 14.sp
): TextStyle = TextStyle(
    color = color,
    fontSize = fontSize,
    fontWeight = FontWeight.Bold
)

fun widgetMediumStyle(
    color: ColorProvider,
    fontSize: TextUnit = 12.sp
): TextStyle = TextStyle(
    color = color,
    fontSize = fontSize,
    fontWeight = FontWeight.Medium
)

@Composable
fun bloomAttendancePillColors(
    buttonStatus: String,
    activeStatus: String?
): Pair<ColorProvider, ColorProvider> {
    val normalizedButton = AttendanceStatus.normalize(buttonStatus)
    val normalizedActive = activeStatus?.let(AttendanceStatus::normalize)
    val isSelected = normalizedActive == normalizedButton
    if (isSelected) {
        return when (normalizedButton) {
            AttendanceStatus.PRESENT -> DayNightColorProvider(
                day = Color(0xFF16A34A),
                night = Color(0xFF16A34A)
            ) to DayNightColorProvider(
                day = Color(0xFFFFFFFF),
                night = Color(0xFFFFFFFF)
            )
            AttendanceStatus.ABSENT -> DayNightColorProvider(
                day = Color(0xFFDC2626),
                night = Color(0xFFDC2626)
            ) to DayNightColorProvider(
                day = Color(0xFFFFFFFF),
                night = Color(0xFFFFFFFF)
            )
            AttendanceStatus.CANCELLED -> DayNightColorProvider(
                day = Color(0xFF2563EB),
                night = Color(0xFF2563EB)
            ) to DayNightColorProvider(
                day = Color(0xFFFFFFFF),
                night = Color(0xFFFFFFFF)
            )
            else -> DayNightColorProvider(
                day = Color(0xFF475569),
                night = Color(0xFF334155)
            ) to DayNightColorProvider(
                day = Color(0xFFFFFFFF),
                night = Color(0xFFFFFFFF)
            )
        }
    }
    // Explicit DayNightColorProvider for unselected pills so HyperOS/MIUI launchers never strip tint
    return if (normalizedActive != null) {
        DayNightColorProvider(
            day = Color(0xFFE9EDF5),
            night = Color(0xFF1E2430)
        ) to DayNightColorProvider(
            day = Color(0xFF64748B),
            night = Color(0xFF94A3B8)
        )
    } else {
        DayNightColorProvider(
            day = Color(0xFFE9EDF5),
            night = Color(0xFF232936)
        ) to DayNightColorProvider(
            day = Color(0xFF334155),
            night = Color(0xFFCBD5E1)
        )
    }
}

fun bloomAttendancePillLabel(
    buttonStatus: String,
    activeStatus: String?
): String {
    val normalizedButton = AttendanceStatus.normalize(buttonStatus)
    val isSelected = activeStatus != null &&
        AttendanceStatus.normalize(activeStatus) == normalizedButton
    return when (normalizedButton) {
        AttendanceStatus.PRESENT -> if (isSelected) "✓ Pre" else "Pre"
        AttendanceStatus.ABSENT -> if (isSelected) "✕ Abs" else "Abs"
        AttendanceStatus.CANCELLED -> if (isSelected) "- Can" else "Can"
        else -> buttonStatus
    }
}

@Composable
fun attendanceButtonColors(
    buttonStatus: String,
    activeStatus: String?
): Pair<ColorProvider, ColorProvider> {
    val isSelected = activeStatus != null &&
        AttendanceStatus.normalize(activeStatus) == AttendanceStatus.normalize(buttonStatus)
    if (!isSelected) {
        return GlanceTheme.colors.surface to GlanceTheme.colors.onSurfaceVariant
    }
    return when (AttendanceStatus.normalize(buttonStatus)) {
        AttendanceStatus.PRESENT -> GlanceTheme.colors.primaryContainer to GlanceTheme.colors.onPrimaryContainer
        AttendanceStatus.ABSENT -> GlanceTheme.colors.errorContainer to GlanceTheme.colors.onErrorContainer
        AttendanceStatus.CANCELLED -> GlanceTheme.colors.tertiaryContainer to GlanceTheme.colors.onTertiaryContainer
        else -> GlanceTheme.colors.secondaryContainer to GlanceTheme.colors.onSecondaryContainer
    }
}

@Composable
fun attendanceRowBackground(activeStatus: String?): ColorProvider = when (activeStatus?.let(AttendanceStatus::normalize)) {
    AttendanceStatus.PRESENT -> GlanceTheme.colors.primaryContainer
    AttendanceStatus.ABSENT -> GlanceTheme.colors.errorContainer
    AttendanceStatus.CANCELLED -> GlanceTheme.colors.tertiaryContainer
    else -> GlanceTheme.colors.surfaceVariant
}

@Composable
fun attendanceRowForeground(activeStatus: String?): ColorProvider = when (activeStatus?.let(AttendanceStatus::normalize)) {
    AttendanceStatus.PRESENT -> GlanceTheme.colors.onPrimaryContainer
    AttendanceStatus.ABSENT -> GlanceTheme.colors.onErrorContainer
    AttendanceStatus.CANCELLED -> GlanceTheme.colors.onTertiaryContainer
    else -> GlanceTheme.colors.onSurface
}

/**
 * Lightweight, zero-dependency rounded neutral placeholder surface shown while
 * widget data is loading or when a transient cold-start DataStore/Room error occurs.
 */
@Composable
fun UniDeckWidgetNeutralPlaceholder(
    context: Context,
    cornerRadiusDp: Int = 20
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(cornerRadiusDp.dp)
            .background(
                DayNightColorProvider(
                    day = Color(0xFFE6E8EB),
                    night = Color(0xFF2B2F36)
                )
            )
            .clickable(openAppDestinationAction(context, WidgetDestination.TODAY))
    ) {}
}
