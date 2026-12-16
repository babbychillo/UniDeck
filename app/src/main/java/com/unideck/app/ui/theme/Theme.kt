package com.unideck.app.ui.theme

import android.app.Activity
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.unideck.app.data.prefs.ThemeMode
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.ui.components.LocalHapticsEnabled

val UniDeckRoundedShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val UniDeckCutShapes = Shapes(
    extraSmall = CutCornerShape(4.dp),
    small = CutCornerShape(7.dp),
    medium = CutCornerShape(11.dp),
    large = CutCornerShape(15.dp),
    extraLarge = CutCornerShape(22.dp)
)

@Suppress("UNUSED_PARAMETER")
fun buildUniDeckShapes(cutCorners: Boolean = false): Shapes = UniDeckRoundedShapes


/**
 * Boosts/clamps accent chroma in HSV space so low-saturation or dull wallpapers never produce
 * muddy or grey Material You accents, while preserving the wallpaper's hue when chromatic.
 */
private fun colorToHsv(color: Color, hsv: FloatArray) {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val hue = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val sat = if (max == 0f) 0f else delta / max
    hsv[0] = hue
    hsv[1] = sat
    hsv[2] = max
}

fun boostAccentChroma(
    color: Color,
    isDark: Boolean,
    minSaturation: Float = if (isDark) 0.56f else 0.58f,
    maxSaturation: Float = 0.94f,
    fallbackHue: Float = 212f
): Color {
    val hsv = FloatArray(3)
    colorToHsv(color, hsv)
    if (hsv[1] < 0.14f) {
        // Near-achromatic / grey wallpaper accent -> rescue to crisp electric cobalt hue
        hsv[0] = fallbackHue
        hsv[1] = minSaturation.coerceAtLeast(0.68f)
    } else {
        hsv[1] = (hsv[1] * 1.24f).coerceIn(minSaturation, maxSaturation)
    }
    hsv[2] = if (isDark) {
        hsv[2].coerceIn(0.86f, 0.99f)
    } else {
        hsv[2].coerceIn(0.50f, 0.74f)
    }
    return Color.hsv(hsv[0].coerceIn(0f, 360f), hsv[1].coerceIn(0f, 1f), hsv[2].coerceIn(0f, 1f))
}

private fun extractHue(color: Color, fallbackHue: Float = 212f): Float {
    val hsv = FloatArray(3)
    colorToHsv(color, hsv)
    return if (hsv[1] < 0.08f) fallbackHue else hsv[0]
}

private fun hsvColor(hue: Float, saturation: Float, value: Float): Color =
    Color.hsv(((hue % 360f) + 360f) % 360f, saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f))

private fun contrastingOnAccent(accent: Color): Color =
    if (accent.luminance() > 0.42f) Color(0xFF041322) else Color.White

private fun buildChromaticDarkContainer(accent: Color, weight: Float = 0.30f): Color =
    lerp(Color(0xFF060B12), accent, weight)

/**
 * Applies chroma clamping/boosting to an Android 12+ Wallpaper Dynamic ColorScheme so accents stay
 * punchy and legible while preserving true #000000 AMOLED backgrounds when pitchBlack is enabled.
 * When paletteStyle == "Vibrant", applies the same high-chroma hue-tinted surfaces & containers.
 */
fun boostDynamicColorScheme(
    base: ColorScheme,
    useDark: Boolean,
    pitchBlack: Boolean,
    pureTheme: Boolean,
    paletteStyle: String = "Vibrant"
): ColorScheme {
    val isVibrant = paletteStyle == "Vibrant"
    val minSat = if (isVibrant) 0.64f else if (useDark) 0.56f else 0.58f
    val primary = boostAccentChroma(base.primary, isDark = useDark, minSaturation = minSat, fallbackHue = 212f)
    val secondary = boostAccentChroma(base.secondary, isDark = useDark, minSaturation = minSat, fallbackHue = 198f)
    val tertiary = boostAccentChroma(base.tertiary, isDark = useDark, minSaturation = minSat, fallbackHue = 236f)
    val hue = extractHue(primary, fallbackHue = 212f)

    return if (useDark) {
        val bg = when {
            pitchBlack -> PitchBlackBackground
            isVibrant -> hsvColor(hue, 0.28f, 0.085f)
            else -> lerp(StandardDarkBackground, primary, 0.05f)
        }
        val surfaceLow = when {
            isVibrant -> hsvColor(hue, if (pitchBlack) 0.34f else 0.32f, if (pitchBlack) 0.095f else 0.125f)
            pitchBlack -> PitchBlackCard
            else -> lerp(StandardDarkCard, primary, 0.08f)
        }
        val surfaceContainer = if (isVibrant) {
            hsvColor(hue, if (pitchBlack) 0.38f else 0.36f, if (pitchBlack) 0.125f else 0.155f)
        } else {
            lerp(surfaceLow, primary, if (pitchBlack) 0.06f else 0.08f)
        }
        val surfaceHigh = if (isVibrant) {
            hsvColor(hue, if (pitchBlack) 0.42f else 0.40f, if (pitchBlack) 0.165f else 0.195f)
        } else {
            lerp(surfaceLow, primary, if (pitchBlack) 0.11f else 0.13f)
        }
        val surfaceHighest = if (isVibrant) {
            hsvColor(hue, if (pitchBlack) 0.46f else 0.44f, if (pitchBlack) 0.21f else 0.24f)
        } else {
            lerp(surfaceLow, primary, if (pitchBlack) 0.17f else 0.19f)
        }
        val outline = if (isVibrant) {
            hsvColor(hue, 0.45f, 0.38f)
        } else {
            lerp(if (pitchBlack) PitchBlackBorder else StandardDarkBorder, primary, 0.28f)
        }
        val outlineVariant = if (isVibrant) {
            hsvColor(hue, 0.38f, 0.26f)
        } else {
            outline.copy(alpha = 0.72f)
        }

        base.copy(
            primary = primary,
            onPrimary = contrastingOnAccent(primary),
            primaryContainer = buildChromaticDarkContainer(primary, if (isVibrant) 0.34f else 0.30f),
            onPrimaryContainer = lerp(primary, Color.White, 0.80f),
            secondary = secondary,
            onSecondary = contrastingOnAccent(secondary),
            secondaryContainer = buildChromaticDarkContainer(secondary, if (isVibrant) 0.32f else 0.24f),
            onSecondaryContainer = lerp(secondary, Color.White, 0.82f),
            tertiary = tertiary,
            onTertiary = contrastingOnAccent(tertiary),
            tertiaryContainer = buildChromaticDarkContainer(tertiary, if (isVibrant) 0.34f else 0.26f),
            onTertiaryContainer = lerp(tertiary, Color.White, 0.82f),
            background = bg,
            onBackground = Color(0xFFF3F7FF),
            surface = bg,
            onSurface = Color(0xFFF3F7FF),
            surfaceVariant = surfaceContainer,
            onSurfaceVariant = if (isVibrant) hsvColor(hue, 0.24f, 0.80f) else lerp(Color(0xFFA6B4CC), primary, 0.16f),
            surfaceContainerLowest = bg,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHighest,
            outline = outline,
            outlineVariant = outlineVariant,
            error = DangerCoral,
            onError = Color(0xFF2B060D),
            errorContainer = Color(0xFF420D1A),
            onErrorContainer = Color(0xFFFFB2C0)
        )
    } else {
        val bg = when {
            pureTheme -> PureWhiteBackground
            isVibrant -> hsvColor(hue, 0.06f, 0.955f)
            else -> lerp(Color(0xFFF2F4F9), primary, 0.03f)
        }
        val surfaceLow = when {
            pureTheme -> PureWhiteCard
            isVibrant -> hsvColor(hue, 0.02f, 0.998f)
            else -> Color.White
        }
        val lightOutline = if (isVibrant) hsvColor(hue, 0.26f, 0.62f) else lerp(Color(0xFF94A0B8), primary, 0.18f)
        val lightOutlineVariant = if (isVibrant) hsvColor(hue, 0.18f, 0.79f) else lerp(Color(0xFFC5CEE0), primary, 0.12f)
        val lightOnSurfaceVariant = if (isVibrant) hsvColor(hue, 0.22f, 0.28f) else lerp(Color(0xFF394256), primary, 0.10f)
        if (isVibrant) {
            base.copy(
                primary = primary,
                onPrimary = Color.White,
                primaryContainer = lerp(Color.White, primary, 0.30f),
                onPrimaryContainer = lerp(primary, Color.Black, 0.45f),
                secondary = secondary,
                onSecondary = Color.White,
                secondaryContainer = lerp(Color.White, secondary, 0.26f),
                onSecondaryContainer = lerp(secondary, Color.Black, 0.48f),
                tertiary = tertiary,
                onTertiary = Color.White,
                tertiaryContainer = lerp(Color.White, tertiary, 0.28f),
                onTertiaryContainer = lerp(tertiary, Color.Black, 0.45f),
                background = bg,
                surface = bg,
                surfaceVariant = hsvColor(hue, 0.11f, 0.93f),
                onSurfaceVariant = lightOnSurfaceVariant,
                surfaceContainerLowest = PureWhiteBackground,
                surfaceContainerLow = surfaceLow,
                surfaceContainer = hsvColor(hue, 0.11f, 0.93f),
                surfaceContainerHigh = hsvColor(hue, 0.15f, 0.89f),
                surfaceContainerHighest = hsvColor(hue, 0.19f, 0.85f),
                outline = lightOutline,
                outlineVariant = lightOutlineVariant,
                error = Color(0xFFD9143B),
                onError = Color.White,
                errorContainer = Color(0xFFFFD6DF),
                onErrorContainer = Color(0xFF8C0924)
            )
        } else {
            val nonVibrantContainer = lerp(Color(0xFFEBEFF7), primary, 0.05f)
            val nonVibrantHigh = lerp(Color(0xFFE1E6F2), primary, 0.08f)
            val nonVibrantHighest = lerp(Color(0xFFD5DCEC), primary, 0.11f)
            base.copy(
                primary = primary,
                onPrimary = Color.White,
                primaryContainer = lerp(Color.White, primary, 0.20f),
                onPrimaryContainer = lerp(primary, Color.Black, 0.45f),
                secondary = secondary,
                onSecondary = Color.White,
                secondaryContainer = lerp(Color.White, secondary, 0.16f),
                onSecondaryContainer = lerp(secondary, Color.Black, 0.48f),
                tertiary = tertiary,
                onTertiary = Color.White,
                tertiaryContainer = lerp(Color.White, tertiary, 0.18f),
                onTertiaryContainer = lerp(tertiary, Color.Black, 0.45f),
                background = bg,
                surface = bg,
                surfaceVariant = nonVibrantContainer,
                onSurfaceVariant = lightOnSurfaceVariant,
                surfaceContainerLowest = PureWhiteBackground,
                surfaceContainerLow = surfaceLow,
                surfaceContainer = nonVibrantContainer,
                surfaceContainerHigh = nonVibrantHigh,
                surfaceContainerHighest = nonVibrantHighest,
                outline = lightOutline,
                outlineVariant = lightOutlineVariant,
                error = Color(0xFFE51943),
                onError = Color.White,
                errorContainer = Color(0xFFFFDCE3),
                onErrorContainer = Color(0xFF8C0924)
            )
        }
    }
}

private data class PaletteAccentTriplet(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color
)

/**
 * Tunes primary, secondary, and tertiary chroma/hue based on Material 3 Palette Style:
 * - Vibrant (default): High-chroma punchy curated tones
 * - TonalSpot: Balanced Material You harmony
 * - Expressive: Bold complementary hue shift
 */
private fun resolveStyledAccents(
    palette: UniDeckPalette,
    paletteStyle: String,
    isDark: Boolean
): PaletteAccentTriplet {
    if (isDark) {
        return when (paletteStyle) {
            "Expressive" -> {
                val hsvP = FloatArray(3).also { colorToHsv(palette.darkPrimary, it) }
                val hsvT = FloatArray(3).also { colorToHsv(palette.darkTertiary, it) }
                hsvP[0] = (hsvP[0] + 14f) % 360f
                hsvP[1] = (hsvP[1] * 1.08f).coerceIn(0.62f, 0.96f)
                hsvT[0] = (hsvP[0] + 108f) % 360f
                hsvT[1] = (hsvT[1] * 1.05f).coerceIn(0.58f, 0.94f)
                hsvT[2] = hsvT[2].coerceIn(0.86f, 0.98f)
                PaletteAccentTriplet(
                    primary = hsvColor(hsvP[0], hsvP[1], hsvP[2]),
                    secondary = palette.darkSecondary,
                    tertiary = hsvColor(hsvT[0], hsvT[1], hsvT[2])
                )
            }
            "TonalSpot" -> PaletteAccentTriplet(
                primary = lerp(palette.darkPrimary, Color(0xFFE2E8F0), 0.08f),
                secondary = lerp(palette.darkSecondary, Color(0xFFD8E4F2), 0.14f),
                tertiary = lerp(palette.darkTertiary, Color(0xFFE2E8F0), 0.10f)
            )
            else -> { // Vibrant (Default)
                PaletteAccentTriplet(
                    primary = palette.darkPrimary,
                    secondary = palette.darkSecondary,
                    tertiary = palette.darkTertiary
                )
            }
        }
    } else {
        return when (paletteStyle) {
            "Expressive" -> {
                val pHsv = FloatArray(3).also { colorToHsv(palette.lightPrimary, it) }
                val sHsv = FloatArray(3).also { colorToHsv(palette.lightSecondary, it) }
                val tHsv = FloatArray(3).also { colorToHsv(palette.lightTertiary, it) }
                pHsv[0] = (pHsv[0] + 14f) % 360f
                tHsv[0] = (pHsv[0] + 108f) % 360f
                sHsv[2] = sHsv[2].coerceIn(0.48f, 0.72f)
                tHsv[2] = tHsv[2].coerceIn(0.48f, 0.72f)
                PaletteAccentTriplet(
                    primary = hsvColor(pHsv[0], pHsv[1], pHsv[2]),
                    secondary = hsvColor(sHsv[0], sHsv[1], sHsv[2]),
                    tertiary = hsvColor(tHsv[0], tHsv[1], tHsv[2])
                )
            }
            "TonalSpot" -> PaletteAccentTriplet(
                primary = lerp(palette.lightPrimary, Color(0xFF334155), 0.10f),
                secondary = lerp(palette.lightSecondary, Color(0xFF334155), 0.14f),
                tertiary = lerp(palette.lightTertiary, Color(0xFF334155), 0.12f)
            )
            else -> PaletteAccentTriplet(
                primary = palette.lightPrimary,
                secondary = palette.lightSecondary,
                tertiary = palette.lightTertiary
            )
        }
    }
}

/**
 * Generates a punchy, high-contrast Material 3 Expressive Dark ColorScheme:
 * - When pureTheme == false (Default): Rich seed-tinted dark surfaces suitable for LCD & OLED displays
 * - When pureTheme == true (Opt-in): True #000000 AMOLED pitch-black canvas with elevated dark cards
 */
fun buildDarkScheme(
    palette: UniDeckPalette,
    pureTheme: Boolean,
    paletteStyle: String = "Vibrant"
): ColorScheme {
    val isVibrant = paletteStyle == "Vibrant"
    val accents = resolveStyledAccents(palette, paletteStyle, isDark = true)
    val primary = accents.primary
    val secondary = if (isVibrant) {
        boostAccentChroma(accents.secondary, isDark = true, minSaturation = 0.65f, maxSaturation = 0.96f, fallbackHue = 198f)
    } else {
        accents.secondary
    }
    val tertiary = if (isVibrant) {
        boostAccentChroma(accents.tertiary, isDark = true, minSaturation = 0.65f, maxSaturation = 0.96f, fallbackHue = 236f)
    } else {
        accents.tertiary
    }
    val hue = extractHue(primary)

    val bg = when {
        pureTheme -> PitchBlackBackground
        isVibrant -> hsvColor(hue, 0.28f, 0.085f)
        else -> lerp(StandardDarkBackground, primary, 0.055f)
    }
    val surfaceLow = when {
        isVibrant -> hsvColor(hue, if (pureTheme) 0.34f else 0.32f, if (pureTheme) 0.095f else 0.125f)
        pureTheme -> PitchBlackCard
        else -> lerp(StandardDarkCard, primary, 0.085f)
    }
    val surfaceContainer = if (isVibrant) {
        hsvColor(hue, if (pureTheme) 0.38f else 0.36f, if (pureTheme) 0.125f else 0.155f)
    } else {
        lerp(surfaceLow, primary, if (pureTheme) 0.055f else 0.075f)
    }
    val surfaceContainerHigh = if (isVibrant) {
        hsvColor(hue, if (pureTheme) 0.42f else 0.40f, if (pureTheme) 0.165f else 0.195f)
    } else {
        lerp(surfaceLow, primary, if (pureTheme) 0.105f else 0.125f)
    }
    val surfaceContainerHighest = if (isVibrant) {
        hsvColor(hue, if (pureTheme) 0.46f else 0.44f, if (pureTheme) 0.21f else 0.24f)
    } else {
        lerp(surfaceLow, primary, if (pureTheme) 0.16f else 0.185f)
    }

    val primaryContainer = if (isVibrant) {
        palette.darkContainer
    } else {
        lerp(palette.darkContainer, buildChromaticDarkContainer(primary, 0.30f), 0.5f)
    }
    val secondaryContainer = buildChromaticDarkContainer(secondary, if (isVibrant) 0.32f else 0.24f)
    val tertiaryContainer = buildChromaticDarkContainer(tertiary, if (isVibrant) 0.34f else 0.26f)
    val outline = if (isVibrant) {
        hsvColor(hue, 0.45f, 0.38f)
    } else {
        lerp(if (pureTheme) PitchBlackBorder else StandardDarkBorder, primary, 0.34f)
    }
    val outlineVariant = if (isVibrant) {
        hsvColor(hue, 0.38f, 0.26f)
    } else {
        lerp(if (pureTheme) PitchBlackBorder else StandardDarkBorder, primary, 0.18f)
    }

    return darkColorScheme(
        primary = primary,
        onPrimary = palette.onDarkPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = lerp(primary, Color.White, 0.80f),
        secondary = secondary,
        onSecondary = contrastingOnAccent(secondary),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = lerp(secondary, Color.White, 0.84f),
        tertiary = tertiary,
        onTertiary = contrastingOnAccent(tertiary),
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = lerp(tertiary, Color.White, 0.84f),
        background = bg,
        onBackground = Color(0xFFF3F8FF),
        surface = bg,
        onSurface = Color(0xFFF3F8FF),
        surfaceVariant = surfaceContainer,
        onSurfaceVariant = if (isVibrant) hsvColor(hue, 0.24f, 0.80f) else lerp(Color(0xFFA2B3CA), primary, 0.14f),
        surfaceContainerLowest = bg,
        surfaceContainerLow = surfaceLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        outline = outline,
        outlineVariant = outlineVariant,
        error = DangerCoral,
        onError = Color(0xFF2B060D),
        errorContainer = Color(0xFF420D1A),
        onErrorContainer = Color(0xFFFFB2C0)
    )
}

/**
 * Generates a vibrant, high-contrast Material 3 Expressive Light ColorScheme
 * with tinted tonal containers and crisp surface separation.
 */
fun buildLightScheme(
    palette: UniDeckPalette,
    pureTheme: Boolean,
    paletteStyle: String = "Vibrant"
): ColorScheme {
    val isVibrant = paletteStyle == "Vibrant"
    val accents = resolveStyledAccents(palette, paletteStyle, isDark = false)
    val primary = accents.primary
    val secondary = if (isVibrant) {
        boostAccentChroma(accents.secondary, isDark = false, minSaturation = 0.65f, maxSaturation = 0.95f, fallbackHue = 198f)
    } else {
        accents.secondary
    }
    val tertiary = if (isVibrant) {
        boostAccentChroma(accents.tertiary, isDark = false, minSaturation = 0.65f, maxSaturation = 0.95f, fallbackHue = 236f)
    } else {
        accents.tertiary
    }
    val hue = extractHue(primary)

    val bg = when {
        pureTheme -> PureWhiteBackground
        isVibrant -> hsvColor(hue, 0.06f, 0.955f)
        else -> lerp(Color(0xFFF2F4F9), primary, 0.03f)
    }
    val surfaceLow = when {
        pureTheme -> PureWhiteCard
        isVibrant -> hsvColor(hue, 0.02f, 0.998f)
        else -> Color.White
    }
    val surfaceContainer = if (isVibrant) hsvColor(hue, 0.11f, 0.93f) else lerp(Color(0xFFEBEFF7), primary, 0.05f)
    val surfaceContainerHigh = if (isVibrant) hsvColor(hue, 0.15f, 0.89f) else lerp(Color(0xFFE1E6F2), primary, 0.08f)
    val surfaceContainerHighest = if (isVibrant) hsvColor(hue, 0.19f, 0.85f) else lerp(Color(0xFFD5DCEC), primary, 0.11f)

    val primaryContainer = lerp(Color.White, primary, if (isVibrant) 0.30f else 0.24f)
    val secondaryContainer = lerp(Color.White, secondary, if (isVibrant) 0.26f else 0.20f)
    val tertiaryContainer = lerp(Color.White, tertiary, if (isVibrant) 0.28f else 0.22f)

    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = primaryContainer,
        onPrimaryContainer = lerp(primary, Color.Black, 0.50f),
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = lerp(secondary, Color.Black, 0.52f),
        tertiary = tertiary,
        onTertiary = Color.White,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = lerp(tertiary, Color.Black, 0.48f),
        background = bg,
        onBackground = Color(0xFF11131C),
        surface = bg,
        onSurface = Color(0xFF11131C),
        surfaceVariant = surfaceContainer,
        onSurfaceVariant = if (isVibrant) hsvColor(hue, 0.22f, 0.28f) else lerp(Color(0xFF394256), primary, 0.10f),
        surfaceContainerLowest = PureWhiteBackground,
        surfaceContainerLow = surfaceLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        outline = if (isVibrant) hsvColor(hue, 0.26f, 0.62f) else lerp(Color(0xFF94A0B8), primary, 0.18f),
        outlineVariant = if (isVibrant) hsvColor(hue, 0.18f, 0.79f) else lerp(Color(0xFFC5CEE0), primary, 0.12f),
        error = Color(0xFFE51943),
        onError = Color.White,
        errorContainer = Color(0xFFFFDCE3),
        onErrorContainer = Color(0xFF8C0924)
    )
}

/**
 * Resolves the exact Material 3 ColorScheme for the active preferences and dark-mode state.
 */
fun resolveUniDeckColorScheme(
    context: Context,
    preferences: UserPreferences,
    useDark: Boolean
): ColorScheme {
    val pureTheme = preferences.pitchBlackEnabled
    val pitchBlack = useDark && pureTheme
    val palette = resolveUniDeckPalette(preferences.accentKey)

    return when {
        preferences.dynamicMonetEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val base = if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            boostDynamicColorScheme(
                base = base,
                useDark = useDark,
                pitchBlack = pitchBlack,
                pureTheme = pureTheme,
                paletteStyle = preferences.paletteStyle
            )
        }
        useDark -> buildDarkScheme(palette, pureTheme, preferences.paletteStyle)
        else -> buildLightScheme(palette, pureTheme, preferences.paletteStyle)
    }
}

@Composable
fun UniDeckTheme(
    preferences: UserPreferences,
    cutCorners: Boolean = preferences.cutCorners,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (preferences.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    val pitchBlack = useDark && preferences.pitchBlackEnabled
    val context = LocalContext.current
    val colorScheme = remember(
        context,
        preferences.themeMode,
        preferences.pitchBlackEnabled,
        preferences.dynamicMonetEnabled,
        preferences.accentKey,
        preferences.paletteStyle,
        useDark
    ) {
        resolveUniDeckColorScheme(context, preferences, useDark)
    }

    val extendedColors = remember(
        colorScheme.surfaceContainerLow,
        colorScheme.primary,
        colorScheme.outlineVariant,
        useDark,
        pitchBlack
    ) {
        if (useDark) {
            darkExtendedColors(
                surfaceContainerLow = colorScheme.surfaceContainerLow,
                pitchBlack = pitchBlack,
                borderOverride = colorScheme.outlineVariant
            )
        } else {
            lightExtendedColors(
                surfaceContainerLow = colorScheme.surfaceContainerLow,
                primary = colorScheme.primary,
                borderOverride = colorScheme.outlineVariant
            )
        }
    }

    val view = LocalView.current
    val targetBgArgb = colorScheme.background.toArgb()
    if (!view.isInEditMode) {
        LaunchedEffect(view, targetBgArgb, useDark) {
            runCatching {
                val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
                window.setBackgroundDrawable(ColorDrawable(targetBgArgb))
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDark
                    isAppearanceLightNavigationBars = !useDark
                }
            }
        }
    }

    val typography = remember(preferences.fontFamily) {
        buildUniDeckTypography(preferences.fontFamily)
    }

    CompositionLocalProvider(
        LocalUniDeckColors provides extendedColors,
        LocalHapticsEnabled provides preferences.hapticsEnabled
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = buildUniDeckShapes(cutCorners),
            content = content
        )
    }
}