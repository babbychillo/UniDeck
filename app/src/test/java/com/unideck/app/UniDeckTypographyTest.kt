package com.unideck.app

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.unideck.app.ui.theme.BarlowCondensedFamily
import com.unideck.app.ui.theme.BricolageGrotesqueDisplayFamily
import com.unideck.app.ui.theme.BricolageGrotesqueFamily
import com.unideck.app.ui.theme.FamiljenGroteskFamily
import com.unideck.app.ui.theme.GeistFamily
import com.unideck.app.ui.theme.GoogleSansFamily
import com.unideck.app.ui.theme.InstrumentSansFamily
import com.unideck.app.ui.theme.InterFamily
import com.unideck.app.ui.theme.ManropeFamily
import com.unideck.app.ui.theme.SoraFamily
import com.unideck.app.ui.theme.SpaceGroteskFamily
import com.unideck.app.ui.theme.TABULAR_NUMS
import com.unideck.app.ui.theme.UniDeckFontCategory
import com.unideck.app.ui.theme.UniDeckFontOptions
import com.unideck.app.ui.theme.UniDeckPairingFontOptions
import com.unideck.app.ui.theme.UniDeckSingleFontOptions
import com.unideck.app.ui.theme.buildUniDeckTypography
import com.unideck.app.ui.theme.resolveUniDeckDisplayFontFamily
import com.unideck.app.ui.theme.resolveUniDeckFontFamily
import com.unideck.app.ui.theme.resolveUniDeckFontOption
import com.unideck.app.ui.theme.uniDeckFontOptionsForCategory
import com.unideck.app.ui.theme.uniDeckFontScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class UniDeckTypographyTest {

    private val preExistingFontFamilies: Map<String, FontFamily> = linkedMapOf(
        "system" to FontFamily.Default,
        "google_sans" to GoogleSansFamily,
        "inter" to InterFamily,
        "geist" to GeistFamily,
        "instrument_sans" to InstrumentSansFamily,
        "manrope" to ManropeFamily,
        "bricolage_grotesque" to BricolageGrotesqueFamily,
        "sora" to SoraFamily,
        "familjen_grotesk" to FamiljenGroteskFamily,
        "space_grotesk" to SpaceGroteskFamily,
        "barlow_condensed" to BarlowCondensedFamily
    )

    private val newPairingKeys: List<String> = listOf(
        "pairing_bricolage_inter",
        "pairing_barlow_inter",
        "pairing_space_geist",
        "pairing_sora_manrope",
        "pairing_familjen_instrument"
    )

    @Test
    fun `all 11 pre-existing font options remain intact and total count is existing plus 5`() {
        val existingCount = preExistingFontFamilies.size
        assertEquals(11, existingCount)
        assertEquals(existingCount + 5, UniDeckFontOptions.size)
        assertEquals(5, UniDeckPairingFontOptions.size)
        assertEquals(existingCount, UniDeckSingleFontOptions.size)

        assertEquals(5, uniDeckFontOptionsForCategory(UniDeckFontCategory.PAIRINGS).size)
        assertEquals(6, uniDeckFontOptionsForCategory(UniDeckFontCategory.MODERN_UI).size)
        assertEquals(5, uniDeckFontOptionsForCategory(UniDeckFontCategory.EXPRESSIVE).size)
        assertEquals(16, uniDeckFontOptionsForCategory(null).size)

        assertEquals(
            preExistingFontFamilies.keys.toList(),
            UniDeckSingleFontOptions.map { it.key }
        )
        assertEquals(
            newPairingKeys,
            UniDeckPairingFontOptions.map { it.key }
        )

        // Every pre-existing key resolves to its exact original FontFamily (no fallback, no dropped entry)
        preExistingFontFamilies.forEach { (key, expectedFamily) ->
            val resolved = resolveUniDeckFontOption(key)
            assertEquals(key, resolved.key)
            assertSame("Font key '$key' must resolve to its exact original FontFamily", expectedFamily, resolved.family)
            assertSame(expectedFamily, resolveUniDeckFontFamily(key))
        }
    }

    @Test
    fun `all 5 pairings resolve exact display and body families`() {
        assertSame(BricolageGrotesqueDisplayFamily, resolveUniDeckDisplayFontFamily("pairing_bricolage_inter"))
        assertSame(InterFamily, resolveUniDeckFontFamily("pairing_bricolage_inter"))

        assertSame(BarlowCondensedFamily, resolveUniDeckDisplayFontFamily("pairing_barlow_inter"))
        assertSame(InterFamily, resolveUniDeckFontFamily("pairing_barlow_inter"))

        assertSame(SpaceGroteskFamily, resolveUniDeckDisplayFontFamily("pairing_space_geist"))
        assertSame(GeistFamily, resolveUniDeckFontFamily("pairing_space_geist"))

        assertSame(SoraFamily, resolveUniDeckDisplayFontFamily("pairing_sora_manrope"))
        assertSame(ManropeFamily, resolveUniDeckFontFamily("pairing_sora_manrope"))

        assertSame(FamiljenGroteskFamily, resolveUniDeckDisplayFontFamily("pairing_familjen_instrument"))
        assertSame(InstrumentSansFamily, resolveUniDeckFontFamily("pairing_familjen_instrument"))

        // Verify typography builder assigns displayFamily to display/headline/titleLarge and bodyFamily to body/label
        val sigTypo = buildUniDeckTypography("pairing_bricolage_inter")
        assertSame(BricolageGrotesqueDisplayFamily, sigTypo.displayLarge.fontFamily)
        assertSame(BricolageGrotesqueDisplayFamily, sigTypo.headlineMedium.fontFamily)
        assertSame(BricolageGrotesqueDisplayFamily, sigTypo.titleLarge.fontFamily)
        assertSame(InterFamily, sigTypo.titleMedium.fontFamily)
        assertSame(InterFamily, sigTypo.bodyMedium.fontFamily)
        assertSame(InterFamily, sigTypo.labelLarge.fontFamily)
    }

    @Test
    fun `removed fonts safely fall back to expected defaults`() {
        assertEquals("sora", resolveUniDeckFontOption("syne").key)
        listOf("dm_sans", "jetbrains_mono", "plus_jakarta", "lexend", "unknown_font").forEach { oldKey ->
            assertEquals("system", resolveUniDeckFontOption(oldKey).key)
        }
    }

    @Test
    fun `all fonts stay at 1_0x scale and enforce expressive weight hierarchy and tnum`() {
        val base = buildUniDeckTypography("system")
        UniDeckFontOptions.map { it.key }.forEach { key ->
            assertEquals(1.0f, uniDeckFontScale(key, isHeading = true), 0.0001f)
            assertEquals(1.0f, uniDeckFontScale(key, isHeading = false), 0.0001f)
            val typo = buildUniDeckTypography(key)
            assertTrue(typo.displayLarge.fontSize == base.displayLarge.fontSize)
            assertTrue(typo.bodyMedium.fontSize == base.bodyMedium.fontSize)
            assertEquals(FontWeight.ExtraBold, typo.displayLarge.fontWeight)
            assertEquals(FontWeight.ExtraBold, typo.displayMedium.fontWeight)
            assertEquals(FontWeight.ExtraBold, typo.displaySmall.fontWeight)
            assertEquals(FontWeight.Bold, typo.headlineLarge.fontWeight)
            assertEquals(FontWeight.Bold, typo.headlineMedium.fontWeight)
            assertEquals(FontWeight.SemiBold, typo.titleMedium.fontWeight)
            assertEquals(FontWeight.SemiBold, typo.titleSmall.fontWeight)
            assertEquals(FontWeight.Normal, typo.bodyLarge.fontWeight)
            assertEquals(FontWeight.Normal, typo.bodyMedium.fontWeight)
            assertEquals(FontWeight.SemiBold, typo.labelLarge.fontWeight)
            assertEquals(FontWeight.SemiBold, typo.labelMedium.fontWeight)
            assertEquals(FontWeight.Medium, typo.labelSmall.fontWeight)
            assertTrue(typo.displayLarge.letterSpacing.value in -0.8f..-0.5f)
            assertTrue(typo.headlineMedium.letterSpacing.value in -0.8f..-0.5f)
            assertEquals(TABULAR_NUMS, typo.displayLarge.fontFeatureSettings)
            assertEquals(TABULAR_NUMS, typo.labelMedium.fontFeatureSettings)
        }
    }
}
