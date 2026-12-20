package com.unideck.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.unideck.app.R

/**
 * Bundled single-weight TTFs registered at FontWeight.Normal only so Compose applies
 * FontSynthesis.All (synthetic bold/italic) whenever SemiBold/Bold/ExtraBold/Italic is requested.
 */
private fun staticFontFamily(resId: Int): FontFamily = FontFamily(
    Font(resId = resId, weight = FontWeight.Normal)
)

@OptIn(ExperimentalTextApi::class)
private fun variableFontFamily(resId: Int): FontFamily = FontFamily(
    listOf(
        FontWeight.Normal,
        FontWeight.Medium,
        FontWeight.SemiBold,
        FontWeight.Bold,
        FontWeight.ExtraBold
    ).map { w ->
        Font(
            resId = resId,
            weight = w,
            variationSettings = FontVariation.Settings(FontVariation.weight(w.weight))
        )
    }
)

val GoogleSansFamily: FontFamily = FontFamily(
    Font(DeviceFontFamilyName("google-sans"), weight = FontWeight.Normal),
    Font(DeviceFontFamilyName("google-sans"), weight = FontWeight.Medium),
    Font(DeviceFontFamilyName("google-sans"), weight = FontWeight.SemiBold),
    Font(DeviceFontFamilyName("google-sans"), weight = FontWeight.Bold),
    Font(resId = R.font.inter, weight = FontWeight.Normal)
)

val InterFamily = staticFontFamily(R.font.inter)
val GeistFamily = variableFontFamily(R.font.geist)
val InstrumentSansFamily = variableFontFamily(R.font.instrument_sans)
val ManropeFamily = variableFontFamily(R.font.manrope)
val BricolageGrotesqueFamily = variableFontFamily(R.font.bricolage_grotesque)
val SoraFamily = variableFontFamily(R.font.sora)
val FamiljenGroteskFamily = variableFontFamily(R.font.familjen_grotesk)
val SpaceGroteskFamily = staticFontFamily(R.font.space_grotesk)
val BarlowCondensedFamily: FontFamily = FontFamily(
    Font(resId = R.font.barlow_condensed_regular, weight = FontWeight.Normal),
    Font(resId = R.font.barlow_condensed_medium, weight = FontWeight.Medium),
    Font(resId = R.font.barlow_condensed_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.barlow_condensed_bold, weight = FontWeight.Bold)
)

data class UniDeckFontOption(
    val key: String,
    val label: String,
    val family: FontFamily
)

val UniDeckFontOptions: List<UniDeckFontOption> = listOf(
    UniDeckFontOption(key = "system", label = "System Default", family = FontFamily.Default),
    UniDeckFontOption(key = "google_sans", label = "Google Sans", family = GoogleSansFamily),
    UniDeckFontOption(key = "inter", label = "Inter", family = InterFamily),
    UniDeckFontOption(key = "geist", label = "Geist", family = GeistFamily),
    UniDeckFontOption(key = "instrument_sans", label = "Instrument Sans", family = InstrumentSansFamily),
    UniDeckFontOption(key = "manrope", label = "Manrope", family = ManropeFamily),
    UniDeckFontOption(key = "bricolage_grotesque", label = "Bricolage Grotesque", family = BricolageGrotesqueFamily),
    UniDeckFontOption(key = "sora", label = "Sora", family = SoraFamily),
    UniDeckFontOption(key = "familjen_grotesk", label = "Familjen Grotesk", family = FamiljenGroteskFamily),
    UniDeckFontOption(key = "space_grotesk", label = "Space Grotesk", family = SpaceGroteskFamily),
    UniDeckFontOption(key = "barlow_condensed", label = "Barlow Condensed", family = BarlowCondensedFamily)
)

fun resolveUniDeckFontOption(fontKey: String): UniDeckFontOption {
    val normalizedKey = if (fontKey == "syne") "sora" else fontKey
    return UniDeckFontOptions.firstOrNull { it.key == normalizedKey } ?: UniDeckFontOptions.first()
}

fun resolveUniDeckFontFamily(fontKey: String): FontFamily =
    resolveUniDeckFontOption(fontKey).family

fun uniDeckFontScale(fontKey: String, isHeading: Boolean = false): Float = 1.0f

const val TABULAR_NUMS = "tnum"

fun buildUniDeckTypography(useSystemFont: Boolean): Typography =
    buildUniDeckTypography(if (useSystemFont) "system" else "google_sans")

fun buildUniDeckTypography(fontKey: String = "system"): Typography {
    val activeFamily = resolveUniDeckFontFamily(fontKey)
    val headingScale = uniDeckFontScale(fontKey, isHeading = true)
    val bodyScale = uniDeckFontScale(fontKey, isHeading = false)
    return Typography(
        // Hero Metrics (100.00%, 2.73, 27.3%): ExtraBold (800) + tnum
        displayLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (44f * headingScale).sp,
            lineHeight = (50f * headingScale).sp,
            letterSpacing = (-0.8).sp,
            fontFeatureSettings = TABULAR_NUMS
        ),
        displayMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (34f * headingScale).sp,
            lineHeight = (40f * headingScale).sp,
            letterSpacing = (-0.75).sp,
            fontFeatureSettings = TABULAR_NUMS
        ),
        displaySmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (28f * headingScale).sp,
            lineHeight = (34f * headingScale).sp,
            letterSpacing = (-0.5).sp,
            fontFeatureSettings = TABULAR_NUMS
        ),
        // Headings & Top Bar Wordmark: ExtraBold (800)
        headlineLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (24f * headingScale).sp,
            lineHeight = (30f * headingScale).sp,
            letterSpacing = (-0.35).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (20f * headingScale).sp,
            lineHeight = (26f * headingScale).sp,
            letterSpacing = (-0.25).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (18f * headingScale).sp,
            lineHeight = (24f * headingScale).sp,
            letterSpacing = (-0.2).sp
        ),
        // Section Headers & Course Titles: ExtraBold (800)
        titleLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (17f * headingScale).sp,
            lineHeight = (22f * headingScale).sp,
            letterSpacing = (-0.15).sp
        ),
        titleMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (15f * headingScale).sp,
            lineHeight = (20f * headingScale).sp
        ),
        titleSmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (13.5f * headingScale).sp,
            lineHeight = (18f * headingScale).sp
        ),
        // Body, Chips & Buttons: Bold (700)
        bodyLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (15f * bodyScale).sp,
            lineHeight = (22f * bodyScale).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (14f * bodyScale).sp,
            lineHeight = (20f * bodyScale).sp
        ),
        // Subtitles & Metadata: SemiBold (600) so static TTFs trigger FontSynthesis.All
        bodySmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (12f * bodyScale).sp,
            lineHeight = (17f * bodyScale).sp
        ),
        labelLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (13f * bodyScale).sp,
            lineHeight = (18f * bodyScale).sp,
            fontFeatureSettings = TABULAR_NUMS
        ),
        labelMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (12f * bodyScale).sp,
            lineHeight = (16f * bodyScale).sp,
            fontFeatureSettings = TABULAR_NUMS
        ),
        labelSmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (11f * bodyScale).sp,
            lineHeight = (14f * bodyScale).sp,
            fontFeatureSettings = TABULAR_NUMS
        )
    )
}

val UniDeckTypography: Typography = buildUniDeckTypography(useSystemFont = true)
