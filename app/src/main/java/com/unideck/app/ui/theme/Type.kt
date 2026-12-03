package com.unideck.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.unideck.app.R

/**
 * Bundled single-weight TTFs with explicit fallback weight mappings (400/500/600/700)
 * paired with FontSynthesis.All on typography styles so headings, body text, pills, and
 * labels render crisply across all font choices.
 */
private fun staticFontFamily(resId: Int): FontFamily = FontFamily(
    Font(resId = resId, weight = FontWeight.Normal),
    Font(resId = resId, weight = FontWeight.Medium),
    Font(resId = resId, weight = FontWeight.SemiBold),
    Font(resId = resId, weight = FontWeight.Bold)
)

val PlusJakartaSansFamily = staticFontFamily(R.font.plus_jakarta_sans)
val InterFamily = staticFontFamily(R.font.inter)
val SpaceGroteskFamily = staticFontFamily(R.font.space_grotesk)
val OutfitFamily = staticFontFamily(R.font.outfit)
val DmSansFamily = staticFontFamily(R.font.dm_sans)
val JetBrainsMonoFamily = staticFontFamily(R.font.jetbrains_mono)

data class UniDeckFontOption(
    val key: String,
    val label: String,
    val family: FontFamily
)

val UniDeckFontOptions: List<UniDeckFontOption> = listOf(
    UniDeckFontOption(key = "system", label = "System Default", family = FontFamily.Default),
    UniDeckFontOption(key = "plus_jakarta", label = "Plus Jakarta Sans", family = PlusJakartaSansFamily),
    UniDeckFontOption(key = "inter", label = "Inter", family = InterFamily),
    UniDeckFontOption(key = "space_grotesk", label = "Space Grotesk", family = SpaceGroteskFamily),
    UniDeckFontOption(key = "outfit", label = "Outfit", family = OutfitFamily),
    UniDeckFontOption(key = "dm_sans", label = "DM Sans", family = DmSansFamily),
    UniDeckFontOption(key = "jetbrains_mono", label = "JetBrains Mono", family = JetBrainsMonoFamily)
)

fun resolveUniDeckFontOption(fontKey: String): UniDeckFontOption =
    UniDeckFontOptions.firstOrNull { it.key == fontKey } ?: UniDeckFontOptions.first()

fun resolveUniDeckFontFamily(fontKey: String): FontFamily =
    resolveUniDeckFontOption(fontKey).family

const val TABULAR_NUMS = "tnum"

fun buildUniDeckTypography(useSystemFont: Boolean): Typography =
    buildUniDeckTypography(if (useSystemFont) "system" else "plus_jakarta")

fun buildUniDeckTypography(fontKey: String = "system"): Typography {
    val activeFamily = resolveUniDeckFontFamily(fontKey)
    return Typography(
        // Hero Metrics (100.00%, 2.73, 27.3%): ExtraBold (800) + tnum
        displayLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = 44.sp,
            lineHeight = 50.sp,
            letterSpacing = (-0.8).sp,
            fontFeatureSettings = TABULAR_NUMS
        ),
        displayMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = 34.sp,
            lineHeight = 40.sp,
            letterSpacing = (-0.75).sp,
            fontFeatureSettings = TABULAR_NUMS
        ),
        displaySmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.5).sp,
            fontFeatureSettings = TABULAR_NUMS
        ),
        // Headings & Top Bar Wordmark: Bold (700)
        headlineLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSynthesis = FontSynthesis.All,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            letterSpacing = (-0.35).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSynthesis = FontSynthesis.All,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = (-0.25).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSynthesis = FontSynthesis.All,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.2).sp
        ),
        // Section Headers & Course Titles: Bold (700)
        titleLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSynthesis = FontSynthesis.All,
            fontSize = 17.sp,
            lineHeight = 22.sp,
            letterSpacing = (-0.15).sp
        ),
        titleMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSynthesis = FontSynthesis.All,
            fontSize = 15.sp,
            lineHeight = 20.sp
        ),
        titleSmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSynthesis = FontSynthesis.All,
            fontSize = 13.5.sp,
            lineHeight = 18.sp
        ),
        // Body, Chips & Buttons: SemiBold (600)
        bodyLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = 15.sp,
            lineHeight = 22.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        // Subtitles & Metadata: Medium (500)
        bodySmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Medium,
            fontSynthesis = FontSynthesis.All,
            fontSize = 12.sp,
            lineHeight = 17.sp
        ),
        labelLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontFeatureSettings = TABULAR_NUMS
        ),
        labelMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontFeatureSettings = TABULAR_NUMS
        ),
        labelSmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Medium,
            fontSynthesis = FontSynthesis.All,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontFeatureSettings = TABULAR_NUMS
        )
    )
}

val UniDeckTypography: Typography = buildUniDeckTypography(useSystemFont = true)
