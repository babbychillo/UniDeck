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
            "inter",
            "geist",
            "instrument_sans",
            "manrope",
            "bricolage_grotesque",
            "sora",
            "familjen_grotesk",
            "space_grotesk",
            "barlow_condensed"
        )
        assertEquals(expectedKeys, UniDeckFontOptions.map { it.key })
        expectedKeys.forEach { key ->
            assertEquals(key, resolveUniDeckFontOption(key).key)
        }
    }

    @Test
    fun `removed fonts safely fall back to expected defaults`() {
        assertEquals("sora", resolveUniDeckFontOption("syne").key)
        listOf("dm_sans", "jetbrains_mono", "plus_jakarta", "lexend", "unknown_font").forEach { oldKey ->
            assertEquals("system", resolveUniDeckFontOption(oldKey).key)
        }
    }

    @Test
    fun `all fonts stay at 1_0x scale and retain tnum`() {
        val base = buildUniDeckTypography("system")
        UniDeckFontOptions.map { it.key }.forEach { key ->
            assertEquals(1.0f, uniDeckFontScale(key, isHeading = true), 0.0001f)
            assertEquals(1.0f, uniDeckFontScale(key, isHeading = false), 0.0001f)
            val typo = buildUniDeckTypography(key)
            assertTrue(typo.displayLarge.fontSize == base.displayLarge.fontSize)
            assertTrue(typo.bodyMedium.fontSize == base.bodyMedium.fontSize)
            assertEquals(TABULAR_NUMS, typo.displayLarge.fontFeatureSettings)
            assertEquals(TABULAR_NUMS, typo.labelMedium.fontFeatureSettings)
        }
    }
}
