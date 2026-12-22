package com.unideck.app

import com.unideck.app.backup.ShareCodeRelayClient
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareCodeRelayTest {

    @Test
    fun normalizeShareCode_acceptsValidCodesWithSpacesAndHyphens() {
        assertEquals("K7M49P", ShareCodeRelayClient.normalizeShareCode("k7m-49p"))
        assertEquals("G8J2S9", ShareCodeRelayClient.normalizeShareCode("  g8j 2s9 "))
        assertEquals("ABCDEF", ShareCodeRelayClient.normalizeShareCode("AbC-DeF"))
        assertEquals("234567", ShareCodeRelayClient.normalizeShareCode("234 567"))
    }

    @Test
    fun normalizeShareCode_rejectsInvalidLengthAndAmbiguousCharacters() {
        assertNull(ShareCodeRelayClient.normalizeShareCode(""))
        assertNull(ShareCodeRelayClient.normalizeShareCode("K7M49"))
        assertNull(ShareCodeRelayClient.normalizeShareCode("K7M49PQ"))
        assertNull(ShareCodeRelayClient.normalizeShareCode("K7M490")) // contains 0
        assertNull(ShareCodeRelayClient.normalizeShareCode("K7M49O")) // contains O
        assertNull(ShareCodeRelayClient.normalizeShareCode("K7M491")) // contains 1
        assertNull(ShareCodeRelayClient.normalizeShareCode("K7M49I")) // contains I
        assertNull(ShareCodeRelayClient.normalizeShareCode("K7M49L")) // contains L
        assertNull(ShareCodeRelayClient.normalizeShareCode("K7M*9P")) // non-alphanumeric
    }

    @Test
    fun formatShareCode_formatsSixCharCodeWithHyphen() {
        assertEquals("K7M-49P", ShareCodeRelayClient.formatShareCode("K7M49P"))
        assertEquals("G8J-2S9", ShareCodeRelayClient.formatShareCode("g8j 2s9"))
        assertEquals("ABC", ShareCodeRelayClient.formatShareCode("abc"))
    }

    @Test
    fun uploadSharePayload_enforcesLocalUtf8ByteLimit() = runTest {
        val exactLimit = "A".repeat(ShareCodeRelayClient.MAX_PAYLOAD_BYTES)
        assertTrue(ShareCodeRelayClient.isWithinPayloadLimit(exactLimit))

        val oversizedAscii = "A".repeat(ShareCodeRelayClient.MAX_PAYLOAD_BYTES + 1)
        assertFalse(ShareCodeRelayClient.isWithinPayloadLimit(oversizedAscii))

        val resultAscii = ShareCodeRelayClient.uploadSharePayload(oversizedAscii)
        assertTrue(resultAscii.isFailure)
        assertEquals(
            ShareCodeRelayClient.ERROR_OVERSIZED_UPLOAD,
            resultAscii.exceptionOrNull()?.message
        )

        // Multi-byte UTF-8 check: 'é' is 2 bytes in UTF-8, so (MAX_PAYLOAD_BYTES / 2) + 1 chars exceeds limit
        val multiByteCount = (ShareCodeRelayClient.MAX_PAYLOAD_BYTES / 2) + 1
        assertTrue(multiByteCount < ShareCodeRelayClient.MAX_PAYLOAD_BYTES)
        val oversizedUtf8 = "é".repeat(multiByteCount)
        assertFalse(ShareCodeRelayClient.isWithinPayloadLimit(oversizedUtf8))

        val resultUtf8 = ShareCodeRelayClient.uploadSharePayload(oversizedUtf8)
        assertTrue(resultUtf8.isFailure)
        assertEquals(
            ShareCodeRelayClient.ERROR_OVERSIZED_UPLOAD,
            resultUtf8.exceptionOrNull()?.message
        )
    }

    @Test
    fun fetchSharePayload_rejectsInvalidCodeLocally() = runTest {
        val result = ShareCodeRelayClient.fetchSharePayload("0O1IL2")
        assertTrue(result.isFailure)
        assertEquals(
            ShareCodeRelayClient.ERROR_INVALID_FORMAT,
            result.exceptionOrNull()?.message
        )
    }
}
