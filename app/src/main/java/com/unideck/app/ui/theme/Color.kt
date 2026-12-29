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
 * Curated 20-accent Material 3 Expressive palettes designed for crisp contrast across both
 * Light and Dark modes (with optional Pure AMOLED black when explicitly enabled).
 * Ordered Blue -> Purple -> Warm -> Green -> Neutral, with Cobalt Blue as the default hero accent.
 */
val UniDeckPalettes: List<UniDeckPalette> = listOf(
    // Blues / Teals (4)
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
        name = "Electric Cyan",
        swatchColor = Color(0xFF00C2E0),
        darkPrimary = Color(0xFF22D3EE),
        darkSecondary = Color(0xFF38BDF8),
        darkTertiary = Color(0xFF2DD4BF),
        darkContainer = Color(0xFF083344),
        lightPrimary = Color(0xFF0E7490),
        onDarkPrimary = Color(0xFF002026),
        lightSecondary = Color(0xFF0284C7),
        lightTertiary = Color(0xFF0D9488)
    ),
    UniDeckPalette(
        index = 2,
        key = "teal",
        name = "Deep Teal",
        swatchColor = Color(0xFF0D9488),
        darkPrimary = Color(0xFF2DD4BF),
        darkSecondary = Color(0xFF34D399),
        darkTertiary = Color(0xFF22D3EE),
        darkContainer = Color(0xFF063834),
        lightPrimary = Color(0xFF0F766E),
        onDarkPrimary = Color(0xFF00211E)
    ),
    UniDeckPalette(
        index = 3,
        key = "sky",
        name = "Glacier Sky",
        swatchColor = Color(0xFF38BDF8),
        darkPrimary = Color(0xFF67C8FF),
        darkSecondary = Color(0xFF22D3EE),
        darkTertiary = Color(0xFF818CF8),
        darkContainer = Color(0xFF0A2E47),
        lightPrimary = Color(0xFF0369A1),
        onDarkPrimary = Color(0xFF001E2E)
    ),

    // Purples / Berries (4)
    UniDeckPalette(
        index = 4,
        key = "indigo",
        name = "Indigo",
        swatchColor = Color(0xFF6366F1),
        darkPrimary = Color(0xFF818CF8),
        darkSecondary = Color(0xFF60A5FA),
        darkTertiary = Color(0xFFC084FC),
        darkContainer = Color(0xFF1B1F54),
        lightPrimary = Color(0xFF4338CA),
        onDarkPrimary = Color(0xFF0D1142)
    ),
    UniDeckPalette(
        index = 5,
        key = "violet",
        name = "Royal Violet",
        swatchColor = Color(0xFF7C3AED),
        darkPrimary = Color(0xFFA78BFA),
        darkSecondary = Color(0xFFC084FC),
        darkTertiary = Color(0xFF818CF8),
        darkContainer = Color(0xFF2B1B54),
        lightPrimary = Color(0xFF6D28D9),
        onDarkPrimary = Color(0xFF1B0942),
        lightSecondary = Color(0xFF9333EA),
        lightTertiary = Color(0xFF2563EB)
    ),
    UniDeckPalette(
        index = 6,
        key = "purple",
        name = "Orchid Lavender",
        swatchColor = Color(0xFFB469F5),
        darkPrimary = Color(0xFFD8A4FF),
        darkSecondary = Color(0xFFE879F9),
        darkTertiary = Color(0xFFA78BFA),
        darkContainer = Color(0xFF361752),
        lightPrimary = Color(0xFF8619B5),
        onDarkPrimary = Color(0xFF280842)
    ),
    UniDeckPalette(
        index = 7,
        key = "magenta",
        name = "Magenta",
        swatchColor = Color(0xFFDB27A8),
        darkPrimary = Color(0xFFF472D0),
        darkSecondary = Color(0xFFFB7185),
        darkTertiary = Color(0xFFE879F9),
        darkContainer = Color(0xFF471138),
        lightPrimary = Color(0xFFA81D7E),
        onDarkPrimary = Color(0xFF330426)
    ),

    // Warm (6)
    UniDeckPalette(
        index = 8,
        key = "crimson",
        name = "Crimson Red",
        swatchColor = Color(0xFFDC2626),
        darkPrimary = Color(0xFFF87171),
        darkSecondary = Color(0xFFFB7185),
        darkTertiary = Color(0xFFFB923C),
        darkContainer = Color(0xFF450F12),
        lightPrimary = Color(0xFFB91C1C),
        onDarkPrimary = Color(0xFF3B0606)
    ),
    UniDeckPalette(
        index = 9,
        key = "coral",
        name = "Coral Rose",
        swatchColor = Color(0xFFFF5A79),
        darkPrimary = Color(0xFFFF7A93),
        darkSecondary = Color(0xFFFB7185),
        darkTertiary = Color(0xFFFFA07A),
        darkContainer = Color(0xFF47121E),
        lightPrimary = Color(0xFFBE123C),
        onDarkPrimary = Color(0xFF33040E),
        lightSecondary = Color(0xFFDB2777),
        lightTertiary = Color(0xFFEA580C)
    ),
    UniDeckPalette(
        index = 10,
        key = "terracotta",
        name = "Terracotta",
        swatchColor = Color(0xFFC25E3A),
        darkPrimary = Color(0xFFE08A6B),
        darkSecondary = Color(0xFFF4A261),
        darkTertiary = Color(0xFFD4A373),
        darkContainer = Color(0xFF3F1C10),
        lightPrimary = Color(0xFF9A3412),
        onDarkPrimary = Color(0xFF2E1006)
    ),
    UniDeckPalette(
        index = 11,
        key = "orange",
        name = "Tangerine Orange",
        swatchColor = Color(0xFFF97316),
        darkPrimary = Color(0xFFFB923C),
        darkSecondary = Color(0xFFFBBF24),
        darkTertiary = Color(0xFFFB7185),
        darkContainer = Color(0xFF472006),
        lightPrimary = Color(0xFFC2410C),
        onDarkPrimary = Color(0xFF2E1200)
    ),
    UniDeckPalette(
        index = 12,
        key = "amber",
        name = "Amber Gold",
        swatchColor = Color(0xFFF59E0B),
        darkPrimary = Color(0xFFFBBF24),
        darkSecondary = Color(0xFFFB923C),
        darkTertiary = Color(0xFFFDE047),
        darkContainer = Color(0xFF3F2605),
        lightPrimary = Color(0xFFA15B07),
        onDarkPrimary = Color(0xFF291600),
        lightSecondary = Color(0xFFEA580C),
        lightTertiary = Color(0xFFCA8A04)
    ),
    UniDeckPalette(
        index = 13,
        key = "mustard",
        name = "Honey Mustard",
        swatchColor = Color(0xFFD4A017),
        darkPrimary = Color(0xFFE5C158),
        darkSecondary = Color(0xFFF59E0B),
        darkTertiary = Color(0xFFC9D94C),
        darkContainer = Color(0xFF362A05),
        lightPrimary = Color(0xFF7D6200),
        onDarkPrimary = Color(0xFF281F02)
    ),

    // Greens (4)
    UniDeckPalette(
        index = 14,
        key = "emerald",
        name = "Emerald",
        swatchColor = Color(0xFF10B981),
        darkPrimary = Color(0xFF34D399),
        darkSecondary = Color(0xFF2DD4BF),
        darkTertiary = Color(0xFFA3E635),
        darkContainer = Color(0xFF063827),
        lightPrimary = Color(0xFF047857),
        onDarkPrimary = Color(0xFF002417),
        lightSecondary = Color(0xFF0D9488),
        lightTertiary = Color(0xFF65A30D)
    ),
    UniDeckPalette(
        index = 15,
        key = "mint",
        name = "Mint",
        swatchColor = Color(0xFF34E0A1),
        darkPrimary = Color(0xFF6EE7B7),
        darkSecondary = Color(0xFF5EEAD4),
        darkTertiary = Color(0xFF7DD3FC),
        darkContainer = Color(0xFF0A3829),
        lightPrimary = Color(0xFF0F7A5D),
        onDarkPrimary = Color(0xFF002618)
    ),
    UniDeckPalette(
        index = 16,
        key = "sage",
        name = "Sage",
        swatchColor = Color(0xFF6F9A7B),
        darkPrimary = Color(0xFF9CC4A6),
        darkSecondary = Color(0xFF86B39A),
        darkTertiary = Color(0xFFB8BFA2),
        darkContainer = Color(0xFF1C3124),
        lightPrimary = Color(0xFF3E664B),
        onDarkPrimary = Color(0xFF0E2215)
    ),
    UniDeckPalette(
        index = 17,
        key = "lime",
        name = "Acid Chartreuse",
        swatchColor = Color(0xFFA3E635),
        darkPrimary = Color(0xFFBEF264),
        darkSecondary = Color(0xFF84CC16),
        darkTertiary = Color(0xFFFDE047),
        darkContainer = Color(0xFF243807),
        lightPrimary = Color(0xFF4D7C0F),
        onDarkPrimary = Color(0xFF162402)
    ),

    // Neutrals (2)
    UniDeckPalette(
        index = 18,
        key = "slate",
        name = "Slate Steel",
        swatchColor = Color(0xFF64748B),
        darkPrimary = Color(0xFF94A3B8),
        darkSecondary = Color(0xFF7C93B0),
        darkTertiary = Color(0xFF8FA1B8),
        darkContainer = Color(0xFF1E293B),
        lightPrimary = Color(0xFF334155),
        onDarkPrimary = Color(0xFF0F172A)
    ),
    UniDeckPalette(
        index = 19,
        key = "sand",
        name = "Warm Sand",
        swatchColor = Color(0xFFB59A78),
        darkPrimary = Color(0xFFD6C0A2),
        darkSecondary = Color(0xFFC4A986),
        darkTertiary = Color(0xFFBFA594),
        darkContainer = Color(0xFF33291C),
        lightPrimary = Color(0xFF6E583D),
        onDarkPrimary = Color(0xFF281F12)
    )
)

/**
 * Legacy and removed near-duplicate accent keys mapped safely to active canonical keys
 * so existing DataStore preferences and restored `.unideck` backups never crash or reset abruptly.
 */
private val LegacyAccentKeyFallbacks: Map<String, String> = mapOf(
    "green" to "emerald",
    "pink" to "coral",
    "rose" to "coral",
    "mint_teal" to "cyan",
    "violet_lavender" to "violet",
    "royal_violet" to "violet",
    "orchid_lavender" to "purple",
    "cobalt" to "blue",
    "cobalt_blue" to "blue",
    "vibrant_blue" to "blue",
    "vibrant_solar" to "blue",
    "default" to "blue"
)

/**
 * Resolves a saved accent key gracefully (including legacy aliases), falling back to Cobalt Blue if unmatched.
 */
fun resolveUniDeckPalette(accentKey: String?): UniDeckPalette {
    val normalized = accentKey?.trim()?.lowercase()
    val canonicalKey = LegacyAccentKeyFallbacks[normalized] ?: normalized
    return UniDeckPalettes.firstOrNull { it.key == canonicalKey } ?: UniDeckPalettes.first()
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
