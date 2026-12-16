package com.unideck.app

import com.unideck.app.ui.theme.TABULAR_NUMS
import com.unideck.app.ui.theme.UniDeckFontOptions
import com.unideck.app.ui.theme.buildUniDeckTypography
import com.unideck.app.ui.theme.resolveUniDeckFontOption
import com.unideck.app.ui.theme.uniDeckFontScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UniDeckTypographyTest {

    @Test
    fun `all 11 font options are registered and resolve`() {
        val expectedKeys = listOf(
            "system",
            "google_sans",
            "plus_jakarta",
            "inter",
            "lexend",
            "manrope",
            "bricolage_grotesque",
            "space_grotesk",
            "outfit",
            "dm_sans",
            "jetbrains_mono"
        )
        assertEquals(expectedKeys, UniDeckFontOptions.map { it.key })
        expectedKeys.forEach { key ->
            assertEquals(key, resolveUniDeckFontOption(key).key)
        }
    }

    @Test
    fun `jetbrains mono applies calibrated optical scaling and retains tnum`() {
        val mono = buildUniDeckTypography("jetbrains_mono")
        val inter = buildUniDeckTypography("inter")

        assertEquals(0.86f, uniDeckFontScale("jetbrains_mono", isHeading = true), 0.0001f)
        assertEquals(0.92f, uniDeckFontScale("jetbrains_mono", isHeading = false), 0.0001f)

        assertEquals(inter.displayLarge.fontSize.value * 0.86f, mono.displayLarge.fontSize.value, 0.01f)
        assertEquals(inter.headlineMedium.fontSize.value * 0.86f, mono.headlineMedium.fontSize.value, 0.01f)
        assertEquals(inter.bodyMedium.fontSize.value * 0.92f, mono.bodyMedium.fontSize.value, 0.01f)
        assertEquals(inter.labelLarge.fontSize.value * 0.92f, mono.labelLarge.fontSize.value, 0.01f)
        assertEquals(TABULAR_NUMS, mono.displayLarge.fontFeatureSettings)
        assertEquals(TABULAR_NUMS, mono.labelMedium.fontFeatureSettings)
    }

    @Test
    fun `proportional fonts stay at 1_0x scale`() {
        val base = buildUniDeckTypography("system")
        listOf("google_sans", "lexend", "manrope", "bricolage_grotesque", "plus_jakarta", "inter").forEach { key ->
            assertEquals(1.0f, uniDeckFontScale(key, isHeading = true), 0.0001f)
            assertEquals(1.0f, uniDeckFontScale(key, isHeading = false), 0.0001f)
            val typo = buildUniDeckTypography(key)
            assertTrue(typo.displayLarge.fontSize == base.displayLarge.fontSize)
            assertTrue(typo.bodyMedium.fontSize == base.bodyMedium.fontSize)
        }
    }
}
