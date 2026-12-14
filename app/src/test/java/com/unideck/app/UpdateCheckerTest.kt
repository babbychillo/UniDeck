package com.unideck.app

import com.unideck.app.system.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun isNewerVersion_comparesSemanticVersionsCorrectly() {
        assertTrue(UpdateChecker.isNewerVersion("v2.1", "2.0"))
        assertTrue(UpdateChecker.isNewerVersion("2.0.1", "2.0"))
        assertTrue(UpdateChecker.isNewerVersion("V3.0.0-beta1", "2.9.9"))
        assertFalse(UpdateChecker.isNewerVersion("v2.0", "2.0"))
        assertFalse(UpdateChecker.isNewerVersion("2.0.0", "2.0"))
        assertFalse(UpdateChecker.isNewerVersion("v1.9.9", "2.0"))
        assertFalse(UpdateChecker.isNewerVersion("", "2.0"))
        assertFalse(UpdateChecker.isNewerVersion("invalid", "2.0"))
    }

    @Test
    fun parseLatestReleaseJson_extractsFieldsAndHandlesFallbacks() {
        val sample = """
            {
              "tag_name": "v2.1.0",
              "html_url": "https://github.com/babbychillo/UniDeck/releases/tag/v2.1.0",
              "body": "Bug fixes and polish."
            }
        """.trimIndent()
        val parsed = UpdateChecker.parseLatestReleaseJson(sample)
        assertNotNull(parsed)
        assertEquals("v2.1.0", parsed?.tagName)
        assertEquals("Bug fixes and polish.", parsed?.releaseNotes)
        assertEquals("https://github.com/babbychillo/UniDeck/releases/tag/v2.1.0", parsed?.htmlUrl)

        val missingOptional = """{"tag_name": "v2.2"}"""
        val parsedFallback = UpdateChecker.parseLatestReleaseJson(missingOptional)
        assertNotNull(parsedFallback)
        assertEquals("v2.2", parsedFallback?.tagName)
        assertEquals("", parsedFallback?.releaseNotes)
        assertEquals(UpdateChecker.RELEASES_PAGE_FALLBACK_URL, parsedFallback?.htmlUrl)

        assertNull(UpdateChecker.parseLatestReleaseJson("not json"))
        assertNull(UpdateChecker.parseLatestReleaseJson("{}"))
    }
}
