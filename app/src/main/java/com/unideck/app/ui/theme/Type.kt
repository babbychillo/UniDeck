package com.unideck.app.ui.theme

import androidx.annotation.FontRes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.unideck.app.R

private val UniDeckPlatformTextStyle = PlatformTextStyle(includeFontPadding = false)
private val UniDeckLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both
)

enum class UniDeckFontCategory(val label: String) {
    PAIRINGS("Pairings"),
    MODERN_UI("Modern UI"),
    EXPRESSIVE("Expressive")
}

/**
 * Multi-weight static TTF family registering real 400/500/600/700 font files,
 * with ExtraBold (800) mapped cleanly to Bold (700) to avoid faux-bolding.
 */
private fun staticMultiWeightFontFamily(
    @FontRes regular: Int,
    @FontRes medium: Int,
    @FontRes semibold: Int,
    @FontRes bold: Int
): FontFamily = FontFamily(
    Font(resId = regular, weight = FontWeight.Normal),
    Font(resId = medium, weight = FontWeight.Medium),
    Font(resId = semibold, weight = FontWeight.SemiBold),
    Font(resId = bold, weight = FontWeight.Bold),
    Font(resId = bold, weight = FontWeight.ExtraBold)
)

/**
 * Variable TTF family registering explicit FontVariation.Settings for Normal (400),
 * Medium (500), SemiBold (600), Bold (700), and ExtraBold (800), clamped to [maxWeight]
 * for fonts whose `wght` axis ends at 700, with optional `opsz` optical sizing.
 */
@OptIn(ExperimentalTextApi::class)
private fun variableFontFamily(
    @FontRes resId: Int,
    opticalSize: Float? = null,
    maxWeight: Int = 800
): FontFamily = FontFamily(
    listOf(
        FontWeight.Normal,
        FontWeight.Medium,
        FontWeight.SemiBold,
        FontWeight.Bold,
        FontWeight.ExtraBold
    ).map { w ->
        val clampedWeight = w.weight.coerceAtMost(maxWeight)
        val settings = if (opticalSize != null) {
            FontVariation.Settings(
                FontVariation.weight(clampedWeight),
                FontVariation.opticalSizing(opticalSize.sp)
            )
        } else {
            FontVariation.Settings(FontVariation.weight(clampedWeight))
        }
        Font(
            resId = resId,
            weight = w,
            variationSettings = settings
        )
    }
)

val GoogleSansFamily: FontFamily = FontFamily(
    Font(DeviceFontFamilyName("google-sans"), weight = FontWeight.Normal),
    Font(DeviceFontFamilyName("google-sans"), weight = FontWeight.Medium),
    Font(DeviceFontFamilyName("google-sans"), weight = FontWeight.SemiBold),
    Font(DeviceFontFamilyName("google-sans"), weight = FontWeight.Bold),
    Font(resId = R.font.inter_regular, weight = FontWeight.Normal),
    Font(resId = R.font.inter_medium, weight = FontWeight.Medium),
    Font(resId = R.font.inter_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.inter_bold, weight = FontWeight.Bold)
)

// Multi-weight static families (upgraded from single-weight static inter.ttf & space_grotesk.ttf;
// all legacy TTF files in res/font/ remain untouched).
val InterFamily: FontFamily = staticMultiWeightFontFamily(
    regular = R.font.inter_regular,
    medium = R.font.inter_medium,
    semibold = R.font.inter_semibold,
    bold = R.font.inter_bold
)
val SpaceGroteskFamily: FontFamily = staticMultiWeightFontFamily(
    regular = R.font.space_grotesk_regular,
    medium = R.font.space_grotesk_medium,
    semibold = R.font.space_grotesk_semibold,
    bold = R.font.space_grotesk_bold
)
val BarlowCondensedFamily: FontFamily = staticMultiWeightFontFamily(
    regular = R.font.barlow_condensed_regular,
    medium = R.font.barlow_condensed_medium,
    semibold = R.font.barlow_condensed_semibold,
    bold = R.font.barlow_condensed_bold
)

// True variable font families wired directly via R.font.* and FontVariation.Settings.
// UI/body families clamp maxWeight to 700 so UI chrome stays crisp and matches static families;
// BricolageGrotesqueDisplayFamily keeps 800 for hero metrics.
val GeistFamily: FontFamily = variableFontFamily(R.font.geist, maxWeight = 700)
val InstrumentSansFamily: FontFamily = variableFontFamily(R.font.instrument_sans, maxWeight = 700)
val ManropeFamily: FontFamily = variableFontFamily(R.font.manrope, maxWeight = 700)
val BricolageGrotesqueFamily: FontFamily = variableFontFamily(R.font.bricolage_grotesque, opticalSize = 24f, maxWeight = 700)
val BricolageGrotesqueDisplayFamily: FontFamily = variableFontFamily(R.font.bricolage_grotesque, opticalSize = 36f)
val SoraFamily: FontFamily = variableFontFamily(R.font.sora, maxWeight = 700)
val FamiljenGroteskFamily: FontFamily = variableFontFamily(R.font.familjen_grotesk, maxWeight = 700)

data class UniDeckFontOption(
    val key: String,
    val label: String,
    val family: FontFamily,
    val displayFamily: FontFamily = family,
    val category: UniDeckFontCategory = UniDeckFontCategory.MODERN_UI,
    val subtitle: String = "",
    val pairingLabel: String? = null
) {
    val isPairing: Boolean
        get() = category == UniDeckFontCategory.PAIRINGS
}

/**
 * Complete 16-style offline typography catalog organized into 3 categories:
 * - Modern UI (6): System Default, Google Sans, Inter, Geist, Instrument Sans, Manrope
 * - Expressive (5): Bricolage Grotesque, Sora, Familjen Grotesk, Space Grotesk, Barlow Condensed
 * - Pairings (5): UniDeck Signature, Campus Condensed, Tech Minimal, Neo Modern, Editorial Grotesk
 *
 * Index 0 remains `"system"` so unknown legacy DataStore keys always fall back safely.
 */
val UniDeckFontOptions: List<UniDeckFontOption> = listOf(
    // Modern UI (6) - preserved original keys
    UniDeckFontOption(
        key = "system",
        label = "System Default",
        family = FontFamily.Default,
        category = UniDeckFontCategory.MODERN_UI,
        subtitle = "Matches device system font"
    ),
    UniDeckFontOption(
        key = "google_sans",
        label = "Google Sans",
        family = GoogleSansFamily,
        category = UniDeckFontCategory.MODERN_UI,
        subtitle = "Clean Material You classic"
    ),
    UniDeckFontOption(
        key = "inter",
        label = "Inter",
        family = InterFamily,
        category = UniDeckFontCategory.MODERN_UI,
        subtitle = "Crisp classic UI standard"
    ),
    UniDeckFontOption(
        key = "geist",
        label = "Geist",
        family = GeistFamily,
        category = UniDeckFontCategory.MODERN_UI,
        subtitle = "Precision modern product sans"
    ),
    UniDeckFontOption(
        key = "instrument_sans",
        label = "Instrument Sans",
        family = InstrumentSansFamily,
        category = UniDeckFontCategory.MODERN_UI,
        subtitle = "Sharp studio-grade grotesque"
    ),
    UniDeckFontOption(
        key = "manrope",
        label = "Manrope",
        family = ManropeFamily,
        category = UniDeckFontCategory.MODERN_UI,
        subtitle = "Smooth neo-grotesque numerals"
    ),

    // Expressive (5) - preserved original keys
    UniDeckFontOption(
        key = "bricolage_grotesque",
        label = "Bricolage Grotesque",
        family = BricolageGrotesqueFamily,
        displayFamily = BricolageGrotesqueDisplayFamily,
        category = UniDeckFontCategory.EXPRESSIVE,
        subtitle = "Playful optical display grotesque"
    ),
    UniDeckFontOption(
        key = "sora",
        label = "Sora",
        family = SoraFamily,
        category = UniDeckFontCategory.EXPRESSIVE,
        subtitle = "Wide futuristic tech sans"
    ),
    UniDeckFontOption(
        key = "familjen_grotesk",
        label = "Familjen Grotesk",
        family = FamiljenGroteskFamily,
        category = UniDeckFontCategory.EXPRESSIVE,
        subtitle = "Compact editorial neo-grotesk"
    ),
    UniDeckFontOption(
        key = "space_grotesk",
        label = "Space Grotesk",
        family = SpaceGroteskFamily,
        category = UniDeckFontCategory.EXPRESSIVE,
        subtitle = "Sharp geometric display sans"
    ),
    UniDeckFontOption(
        key = "barlow_condensed",
        label = "Barlow Condensed",
        family = BarlowCondensedFamily,
        category = UniDeckFontCategory.EXPRESSIVE,
        subtitle = "Tall condensed timetable stats"
    ),

    // Pairings (5) - curated display + body harmonies
    UniDeckFontOption(
        key = "pairing_bricolage_inter",
        label = "UniDeck Signature",
        family = InterFamily,
        displayFamily = BricolageGrotesqueDisplayFamily,
        category = UniDeckFontCategory.PAIRINGS,
        subtitle = "Expressive headers, crisp UI",
        pairingLabel = "Bricolage + Inter"
    ),
    UniDeckFontOption(
        key = "pairing_barlow_inter",
        label = "Campus Condensed",
        family = InterFamily,
        displayFamily = BarlowCondensedFamily,
        category = UniDeckFontCategory.PAIRINGS,
        subtitle = "Punchy timetable stats, clean body",
        pairingLabel = "Barlow Condensed + Inter"
    ),
    UniDeckFontOption(
        key = "pairing_space_geist",
        label = "Tech Minimal",
        family = GeistFamily,
        displayFamily = SpaceGroteskFamily,
        category = UniDeckFontCategory.PAIRINGS,
        subtitle = "Sharp geometric headers, precision sans",
        pairingLabel = "Space Grotesk + Geist"
    ),
    UniDeckFontOption(
        key = "pairing_sora_manrope",
        label = "Neo Modern",
        family = ManropeFamily,
        displayFamily = SoraFamily,
        category = UniDeckFontCategory.PAIRINGS,
        subtitle = "Futuristic display, smooth readable body",
        pairingLabel = "Sora + Manrope"
    ),
    UniDeckFontOption(
        key = "pairing_familjen_instrument",
        label = "Editorial Grotesk",
        family = InstrumentSansFamily,
        displayFamily = FamiljenGroteskFamily,
        category = UniDeckFontCategory.PAIRINGS,
        subtitle = "Clean grotesk headlines, balanced UI",
        pairingLabel = "Familjen + Instrument"
    )
)

val UniDeckPairingFontOptions: List<UniDeckFontOption>
    get() = UniDeckFontOptions.filter { it.category == UniDeckFontCategory.PAIRINGS }

val UniDeckSingleFontOptions: List<UniDeckFontOption>
    get() = UniDeckFontOptions.filter { it.category != UniDeckFontCategory.PAIRINGS }

fun uniDeckFontOptionsForCategory(category: UniDeckFontCategory?): List<UniDeckFontOption> =
    if (category == null) {
        // Show Pairings first when browsing "All"
        UniDeckPairingFontOptions + UniDeckSingleFontOptions
    } else {
        UniDeckFontOptions.filter { it.category == category }
    }

fun resolveUniDeckFontOption(fontKey: String): UniDeckFontOption {
    val normalizedKey = if (fontKey == "syne") "sora" else fontKey
    return UniDeckFontOptions.firstOrNull { it.key == normalizedKey } ?: UniDeckFontOptions.first()
}

fun resolveUniDeckFontFamily(fontKey: String): FontFamily =
    resolveUniDeckFontOption(fontKey).family

fun resolveUniDeckDisplayFontFamily(fontKey: String): FontFamily =
    resolveUniDeckFontOption(fontKey).displayFamily

fun uniDeckFontScale(fontKey: String, isHeading: Boolean = false): Float = 1.0f

const val TABULAR_NUMS = "tnum"

fun buildUniDeckTypography(useSystemFont: Boolean): Typography =
    buildUniDeckTypography(if (useSystemFont) "system" else "google_sans")

/**
 * Material 3 Expressive dual-font typography builder:
 * - [displayFontFamily]: `displayLarge/Medium/Small`, `headlineLarge/Medium/Small`, `titleLarge`
 * - [bodyFontFamily]: `titleMedium/Small`, `bodyLarge/Medium/Small`, `labelLarge/Medium/Small`
 */
fun buildUniDeckTypography(fontKey: String = "system"): Typography {
    val option = resolveUniDeckFontOption(fontKey)
    val displayFontFamily = option.displayFamily
    val bodyFontFamily = option.family
    val headingScale = uniDeckFontScale(fontKey, isHeading = true)
    val bodyScale = uniDeckFontScale(fontKey, isHeading = false)
    return Typography(
        // Hero Metrics (85.7%, 9.20, +3): ExtraBold (800) + tight negative tracking + tnum
        displayLarge = TextStyle(
            fontFamily = displayFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (39f * headingScale).sp,
            lineHeight = (43f * headingScale).sp,
            letterSpacing = (-0.7).sp,
            fontFeatureSettings = TABULAR_NUMS,
            platformStyle = UniDeckPlatformTextStyle,
            lineHeightStyle = UniDeckLineHeightStyle
        ),
        displayMedium = TextStyle(
            fontFamily = displayFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (30f * headingScale).sp,
            lineHeight = (34f * headingScale).sp,
            letterSpacing = (-0.6).sp,
            fontFeatureSettings = TABULAR_NUMS,
            platformStyle = UniDeckPlatformTextStyle,
            lineHeightStyle = UniDeckLineHeightStyle
        ),
        displaySmall = TextStyle(
            fontFamily = displayFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (25f * headingScale).sp,
            lineHeight = (29f * headingScale).sp,
            letterSpacing = (-0.5).sp,
            fontFeatureSettings = TABULAR_NUMS,
            platformStyle = UniDeckPlatformTextStyle,
            lineHeightStyle = UniDeckLineHeightStyle
        ),
        // Screen Headers & Top Bar Wordmark: Bold (700) / SemiBold (600)
        headlineLarge = TextStyle(
            fontFamily = displayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (23f * headingScale).sp,
            lineHeight = (27f * headingScale).sp,
            letterSpacing = (-0.5).sp,
            fontFeatureSettings = TABULAR_NUMS,
            platformStyle = UniDeckPlatformTextStyle,
            lineHeightStyle = UniDeckLineHeightStyle
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (19.5f * headingScale).sp,
            lineHeight = (24f * headingScale).sp,
            letterSpacing = (-0.5).sp,
            fontFeatureSettings = TABULAR_NUMS,
            platformStyle = UniDeckPlatformTextStyle,
            lineHeightStyle = UniDeckLineHeightStyle
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (16.5f * headingScale).sp,
            lineHeight = (21f * headingScale).sp,
            letterSpacing = (-0.25).sp,
            platformStyle = UniDeckPlatformTextStyle,
            lineHeightStyle = UniDeckLineHeightStyle
        ),
        // Section Headers & Course Titles
        titleLarge = TextStyle(
            fontFamily = displayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (16f * headingScale).sp,
            lineHeight = (21f * headingScale).sp,
            letterSpacing = (-0.15).sp,
            platformStyle = UniDeckPlatformTextStyle,
            lineHeightStyle = UniDeckLineHeightStyle
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (14f * bodyScale).sp,
            lineHeight = (19f * bodyScale).sp,
            letterSpacing = (-0.05).sp,
            platformStyle = UniDeckPlatformTextStyle,
            lineHeightStyle = UniDeckLineHeightStyle
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (12.5f * bodyScale).sp,
            lineHeight = (17f * bodyScale).sp,
            letterSpacing = 0.sp,
            platformStyle = UniDeckPlatformTextStyle,
            lineHeightStyle = UniDeckLineHeightStyle
        ),
        // Body Copy: Normal (400) with comfortable line height
        bodyLarge = TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.Normal,
            fontSynthesis = FontSynthesis.All,
            fontSize = (13.5f * bodyScale).sp,
            lineHeight = (19.5f * bodyScale).sp,
            letterSpacing = 0.sp,
            platformStyle = UniDeckPlatformTextStyle,
            lineHeightStyle = UniDeckLineHeightStyle
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.Normal,
            fontSynthesis = FontSynthesis.All,
            fontSize = (12.5f * bodyScale).sp,
            lineHeight = (18f * bodyScale).sp,
            letterSpacing = 0.sp,
            platformStyle = UniDeckPlatformTextStyle,
            lineHeightStyle = UniDeckLineHeightStyle
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.Normal,
            fontSynthesis = FontSynthesis.All,
            fontSize = (11.5f * bodyScale).sp,
            lineHeight = (15.5f * bodyScale).sp,
            letterSpacing = 0.05.sp,
            platformStyle = UniDeckPlatformTextStyle,
            lineHeightStyle = UniDeckLineHeightStyle
        ),
        // Pills, Chips, Badges & Buttons: SemiBold (600) / Medium (500) + tnum
        labelLarge = TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (12.5f * bodyScale).sp,
            lineHeight = (16.5f * bodyScale).sp,
            letterSpacing = 0.sp,
            fontFeatureSettings = TABULAR_NUMS,
            platformStyle = UniDeckPlatformTextStyle,
            lineHeightStyle = UniDeckLineHeightStyle
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (11f * bodyScale).sp,
            lineHeight = (14.5f * bodyScale).sp,
            letterSpacing = 0.1.sp,
            fontFeatureSettings = TABULAR_NUMS,
            platformStyle = UniDeckPlatformTextStyle,
            lineHeightStyle = UniDeckLineHeightStyle
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.Medium,
            fontSynthesis = FontSynthesis.All,
            fontSize = (10.5f * bodyScale).sp,
            lineHeight = (13.5f * bodyScale).sp,
            letterSpacing = 0.15.sp,
            fontFeatureSettings = TABULAR_NUMS,
            platformStyle = UniDeckPlatformTextStyle,
            lineHeightStyle = UniDeckLineHeightStyle
        )
    )
}

val UniDeckTypography: Typography = buildUniDeckTypography(useSystemFont = true)
