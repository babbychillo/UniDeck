package com.unideck.app.widget.core

import android.content.Context
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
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
    if (preferences.dynamicMonetEnabled &&
        preferences.themeMode == ThemeMode.SYSTEM &&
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
            pureTheme = false
        )
    } else {
        buildLightScheme(palette = palette, pureTheme = false, paletteStyle = preferences.paletteStyle)
    }

    val darkScheme = if (preferences.dynamicMonetEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        boostDynamicColorScheme(
            base = dynamicDarkColorScheme(context),
            useDark = true,
            pitchBlack = false,
            pureTheme = false
        )
    } else {
        buildDarkScheme(palette = palette, pureTheme = false, paletteStyle = preferences.paletteStyle)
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
