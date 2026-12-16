package com.unideck.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

@Immutable
data class UniDeckPalette(
    val index: Int,
    val key: String,
    val name: String,
    val swatchColor: Color,
    val darkPrimary: Color,
    val darkSecondary: Color,
    val darkTertiary: Color,
    val darkContainer: Color,
    val lightPrimary: Color,
    val onDarkPrimary: Color = Color(0xFFFFFFFF),
    val lightSecondary: Color = lerp(darkSecondary, Color(0xFF0A0F1A), 0.34f),
    val lightTertiary: Color = lerp(darkTertiary, Color(0xFF0A0F1A), 0.32f)
)

/**
 * Curated high-chroma Material 3 Expressive palettes designed for crisp contrast across both
 * Light and Dark modes (with optional Pure AMOLED black when explicitly enabled).
 * Featured flagship swatches lead the list:
 * Cobalt Blue, Mint Teal, Violet Lavender, Emerald, Amber Gold, and Coral Rose.
 */
val UniDeckPalettes: List<UniDeckPalette> = listOf(
    // Featured Curated High-Chroma Expressive Swatches
    UniDeckPalette(
        index = 0,
        key = "blue",
        name = "Cobalt Blue",
        swatchColor = Color(0xFF2979FF),
        darkPrimary = Color(0xFF4DA6FF),
        darkSecondary = Color(0xFF38BDF8),
        darkTertiary = Color(0xFF818CF8),
        darkContainer = Color(0xFF0D2A4A),
        lightPrimary = Color(0xFF1D64E8),
        onDarkPrimary = Color(0xFF001B3A),
        lightSecondary = Color(0xFF0284C7),
        lightTertiary = Color(0xFF4F46E5)
    ),
    UniDeckPalette(
        index = 1,
        key = "cyan",
        name = "Mint Teal",
        swatchColor = Color(0xFF06B6D4),
        darkPrimary = Color(0xFF22D3EE),
        darkSecondary = Color(0xFF2DD4BF),
        darkTertiary = Color(0xFF38BDF8),
        darkContainer = Color(0xFF083344),
        lightPrimary = Color(0xFF0891B2),
        onDarkPrimary = Color(0xFF002026),
        lightSecondary = Color(0xFF0D9488),
        lightTertiary = Color(0xFF0284C7)
    ),
    UniDeckPalette(
        index = 2,
        key = "violet",
        name = "Violet Lavender",
        swatchColor = Color(0xFF7C4DFF),
        darkPrimary = Color(0xFFB39DFF),
        darkSecondary = Color(0xFFD0A2FF),
        darkTertiary = Color(0xFF7AB8FF),
        darkContainer = Color(0xFF2B1B54),
        lightPrimary = Color(0xFF6B3FD6),
        onDarkPrimary = Color(0xFF1B0942),
        lightSecondary = Color(0xFF9333EA),
        lightTertiary = Color(0xFF2563EB)
    ),
    UniDeckPalette(
        index = 3,
        key = "emerald",
        name = "Emerald",
        swatchColor = Color(0xFF10B981),
        darkPrimary = Color(0xFF34D399),
        darkSecondary = Color(0xFF2DD4BF),
        darkTertiary = Color(0xFFA3E635),
        darkContainer = Color(0xFF063827),
        lightPrimary = Color(0xFF059669),
        onDarkPrimary = Color(0xFF002417),
        lightSecondary = Color(0xFF0D9488),
        lightTertiary = Color(0xFF65A30D)
    ),
    UniDeckPalette(
        index = 4,
        key = "amber",
        name = "Amber Gold",
        swatchColor = Color(0xFFF59E0B),
        darkPrimary = Color(0xFFFBBF24),
        darkSecondary = Color(0xFFFB923C),
        darkTertiary = Color(0xFFFDE047),
        darkContainer = Color(0xFF3F2605),
        lightPrimary = Color(0xFFD97706),
        onDarkPrimary = Color(0xFF291600),
        lightSecondary = Color(0xFFEA580C),
        lightTertiary = Color(0xFFCA8A04)
    ),
    UniDeckPalette(
        index = 5,
        key = "coral",
        name = "Coral Rose",
        swatchColor = Color(0xFFFF5A79),
        darkPrimary = Color(0xFFFF6B81),
        darkSecondary = Color(0xFFFB7185),
        darkTertiary = Color(0xFFFFA07A),
        darkContainer = Color(0xFF47121E),
        lightPrimary = Color(0xFFE11D48),
        onDarkPrimary = Color(0xFF33040E),
        lightSecondary = Color(0xFFDB2777),
        lightTertiary = Color(0xFFEA580C)
    ),
    // Extended Curated Swatches
    UniDeckPalette(
        index = 6,
        key = "indigo",
        name = "Indigo",
        swatchColor = Color(0xFF6366F1),
        darkPrimary = Color(0xFF818CF8),
        darkSecondary = Color(0xFF60A5FA),
        darkTertiary = Color(0xFFC084FC),
        darkContainer = Color(0xFF1B1F54),
        lightPrimary = Color(0xFF4F46E5),
        onDarkPrimary = Color(0xFF0D1142)
    ),
    UniDeckPalette(
        index = 7,
        key = "sky",
        name = "Sky",
        swatchColor = Color(0xFF0EA5E9),
        darkPrimary = Color(0xFF38BDF8),
        darkSecondary = Color(0xFF22D3EE),
        darkTertiary = Color(0xFF60A5FA),
        darkContainer = Color(0xFF0A2E47),
        lightPrimary = Color(0xFF0284C7),
        onDarkPrimary = Color(0xFF001E2E)
    ),
    UniDeckPalette(
        index = 8,
        key = "teal",
        name = "Teal",
        swatchColor = Color(0xFF14B8A6),
        darkPrimary = Color(0xFF2DD4BF),
        darkSecondary = Color(0xFF34D399),
        darkTertiary = Color(0xFF22D3EE),
        darkContainer = Color(0xFF083834),
        lightPrimary = Color(0xFF0D9488),
        onDarkPrimary = Color(0xFF00211E)
    ),
    UniDeckPalette(
        index = 9,
        key = "green",
        name = "Green",
        swatchColor = Color(0xFF22C55E),
        darkPrimary = Color(0xFF4ADE80),
        darkSecondary = Color(0xFF34D399),
        darkTertiary = Color(0xFFA3E635),
        darkContainer = Color(0xFF09381D),
        lightPrimary = Color(0xFF16A34A),
        onDarkPrimary = Color(0xFF02240F)
    ),
    UniDeckPalette(
        index = 10,
        key = "lime",
        name = "Lime",
        swatchColor = Color(0xFF84CC16),
        darkPrimary = Color(0xFFA3E635),
        darkSecondary = Color(0xFF4ADE80),
        darkTertiary = Color(0xFFFACC15),
        darkContainer = Color(0xFF243807),
        lightPrimary = Color(0xFF65A30D),
        onDarkPrimary = Color(0xFF142202)
    ),
    UniDeckPalette(
        index = 11,
        key = "purple",
        name = "Purple",
        swatchColor = Color(0xFFA855F7),
        darkPrimary = Color(0xFFC084FC),
        darkSecondary = Color(0xFFE879F9),
        darkTertiary = Color(0xFF818CF8),
        darkContainer = Color(0xFF33154D),
        lightPrimary = Color(0xFF9333EA),
        onDarkPrimary = Color(0xFF22073A)
    ),
    UniDeckPalette(
        index = 12,
        key = "magenta",
        name = "Magenta",
        swatchColor = Color(0xFFD946EF),
        darkPrimary = Color(0xFFE879F9),
        darkSecondary = Color(0xFFF472B6),
        darkTertiary = Color(0xFFA78BFA),
        darkContainer = Color(0xFF44114B),
        lightPrimary = Color(0xFFC026D3),
        onDarkPrimary = Color(0xFF2D0433)
    ),
    UniDeckPalette(
        index = 13,
        key = "pink",
        name = "Pink",
        swatchColor = Color(0xFFEC4899),
        darkPrimary = Color(0xFFF472B6),
        darkSecondary = Color(0xFFFB7185),
        darkTertiary = Color(0xFFE879F9),
        darkContainer = Color(0xFF4A1030),
        lightPrimary = Color(0xFFDB2777),
        onDarkPrimary = Color(0xFF33041D)
    ),
    UniDeckPalette(
        index = 14,
        key = "rose",
        name = "Rose",
        swatchColor = Color(0xFFF43F5E),
        darkPrimary = Color(0xFFFB7185),
        darkSecondary = Color(0xFFFF6B81),
        darkTertiary = Color(0xFFFB923C),
        darkContainer = Color(0xFF4A1120),
        lightPrimary = Color(0xFFE11D48),
        onDarkPrimary = Color(0xFF330410)
    ),
    UniDeckPalette(
        index = 15,
        key = "orange",
        name = "Orange",
        swatchColor = Color(0xFFF97316),
        darkPrimary = Color(0xFFFB923C),
        darkSecondary = Color(0xFFFBBF24),
        darkTertiary = Color(0xFFFB7185),
        darkContainer = Color(0xFF472006),
        lightPrimary = Color(0xFFEA580C),
        onDarkPrimary = Color(0xFF2E1200)
    )
)

/**
 * Resolves a saved accent key gracefully, falling back to Vibrant Blue if unmatched.
 */
fun resolveUniDeckPalette(accentKey: String?): UniDeckPalette {
    val normalized = accentKey?.trim()?.lowercase()
    return UniDeckPalettes.firstOrNull { it.key == normalized } ?: UniDeckPalettes.first()
}


// Core surface constants
val StandardDarkBackground = Color(0xFF0E1117)
val StandardDarkCard = Color(0xFF161B24)
val StandardDarkBorder = Color(0xFF263042)

val PitchBlackBackground = Color(0xFF000000)
val PitchBlackCard = Color(0xFF0B111A)
val PitchBlackBorder = Color(0xFF1C2738)

val LightBackground = Color(0xFFF4F6FA)
val LightCard = Color(0xFFFFFFFF)
val LightBorder = Color(0xFFDCE1EC)

val PureWhiteBackground = Color(0xFFFFFFFF)
val PureWhiteCard = Color(0xFFF2F4F8)

// Semantic high-chroma status & score colors
val SafeEmerald = Color(0xFF00E676)
val MarginAmber = Color(0xFFFFB020)
val DangerCoral = Color(0xFFFF3B5C)
val CancelledBlue = Color(0xFF2979FF)

val ScoreMidColor = Color(0xFF4DA6FF)
val ScoreQuiz1Color = Color(0xFF00E676)
val ScoreQuiz2Color = Color(0xFFFFB020)
val ScoreAssignColor = Color(0xFFA78BFA)
val ScoreEndSemColor = Color(0xFF22D3EE)

// Distinct semantic Grade Distribution colors (A+ through E)
val GradeAPlusColor = Color(0xFF00E676) // Vibrant Emerald
val GradeAColor = Color(0xFF4DA6FF)     // Vibrant Blue
val GradeBColor = Color(0xFF22D3EE)     // Cyan
val GradeCColor = Color(0xFFA78BFA)     // Violet
val GradeDColor = Color(0xFFFFB020)     // Amber
val GradeEColor = Color(0xFFFF3B5C)     // Vivid Coral

@Immutable
data class UniDeckExtendedColors(
    val isDark: Boolean,
    val isPitchBlack: Boolean,
    val cardSurface: Color,
    val cardBorder: Color,
    val safe: Color,
    val margin: Color,
    val danger: Color,
    val presentFill: Color,
    val presentContent: Color,
    val absentFill: Color,
    val absentContent: Color,
    val cancelledFill: Color,
    val cancelledContent: Color,
    val cancelledSelected: Color = CancelledBlue,
    val wordmarkLeading: Color,
    val scoreMid: Color = ScoreMidColor,
    val scoreQuiz1: Color = ScoreQuiz1Color,
    val scoreQuiz2: Color = ScoreQuiz2Color,
    val scoreAssign: Color = ScoreAssignColor,
    val scoreEndSem: Color = ScoreEndSemColor
)

fun darkExtendedColors(
    surfaceContainerLow: Color,
    pitchBlack: Boolean,
    borderOverride: Color? = null
): UniDeckExtendedColors {
    val cardSurface = if (pitchBlack) PitchBlackCard else surfaceContainerLow
    val border = borderOverride ?: if (pitchBlack) PitchBlackBorder else StandardDarkBorder
    return UniDeckExtendedColors(
        isDark = true,
        isPitchBlack = pitchBlack,
        cardSurface = cardSurface,
        cardBorder = border,
        safe = SafeEmerald,
        margin = MarginAmber,
        danger = DangerCoral,
        presentFill = if (pitchBlack) Color(0xFF003B20) else Color(0xFF043822),
        presentContent = SafeEmerald,
        absentFill = if (pitchBlack) Color(0xFF420D1A) else Color(0xFF3E0F1B),
        absentContent = DangerCoral,
        cancelledFill = if (pitchBlack) Color(0xFF0D2A4A) else Color(0xFF0E2F54),
        cancelledContent = Color(0xFF60B5FF),
        cancelledSelected = CancelledBlue,
        wordmarkLeading = Color(0xFFFFFFFF)
    )
}

fun lightExtendedColors(
    surfaceContainerLow: Color,
    primary: Color,
    borderOverride: Color? = null
): UniDeckExtendedColors {
    val tintedCard = lerp(surfaceContainerLow, primary, 0.01f)
    return UniDeckExtendedColors(
        isDark = false,
        isPitchBlack = false,
        cardSurface = tintedCard,
        cardBorder = borderOverride ?: LightBorder,
        safe = Color(0xFF009448),
        margin = Color(0xFFB36200),
        danger = Color(0xFFD9143B),
        presentFill = Color(0xFFCFF7E2),
        presentContent = Color(0xFF006D36),
        absentFill = Color(0xFFFFD6DF),
        absentContent = Color(0xFFBD1135),
        cancelledFill = Color(0xFFD6E6FF),
        cancelledContent = Color(0xFF1A46C7),
        cancelledSelected = Color(0xFF1A46C7),
        wordmarkLeading = Color(0xFF10131C)
    )
}

val LocalUniDeckColors = staticCompositionLocalOf {
    darkExtendedColors(StandardDarkCard, pitchBlack = false)
}
