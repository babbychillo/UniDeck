package com.unideck.app.backup

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class ShareCodeResponse(
    val code: String,
    val expiresIn: Long
)

/**
 * Lightweight, zero-dependency HTTP relay client for temporary 6-character semester share codes.
 * Strictly on-demand: never called in the background or during app startup.
 */
object ShareCodeRelayClient {

    const val SHARE_RELAY_BASE_URL = "https://spring-lab-0d7f.r4hullprimaryandlogins.workers.dev"
    const val MAX_PAYLOAD_BYTES = 256 * 1024
    const val SHARE_CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    const val SHARE_CODE_LENGTH = 6

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 10_000
    private const val MAX_ERROR_BODY_BYTES = 4 * 1024

    const val ERROR_OVERSIZED_UPLOAD = "Semester data exceeds 256 KB - use a .unideck file instead"
    const val ERROR_NOT_FOUND = "Code not found or expired"
    const val ERROR_INVALID_FORMAT = "Invalid code format"
    const val ERROR_PAYLOAD_LIMIT = "Payload exceeds 256 KB limit"
    const val ERROR_OFFLINE = "No internet connection - you can still import a .unideck file offline"

    /**
     * Normalizes a raw share code input: trims, uppercases, strips hyphens and spaces,
     * and validates exact length 6 with every character inside [SHARE_CODE_ALPHABET].
     * Returns `null` if invalid.
     */
    fun normalizeShareCode(rawCode: String): String? {
        val cleaned = rawCode
            .trim()
            .uppercase()
            .replace("-", "")
            .replace(" ", "")
        if (cleaned.length != SHARE_CODE_LENGTH) return null
        if (!cleaned.all { it in SHARE_CODE_ALPHABET }) return null
        return cleaned
    }

    /**
     * Formats a normalized 6-character code like `"K7M49P"` as `"K7M-49P"`.
     */
    fun formatShareCode(code: String): String {
        val cleaned = code.trim().uppercase().replace("-", "").replace(" ", "")
        return if (cleaned.length == SHARE_CODE_LENGTH) {
            "${cleaned.substring(0, 3)}-${cleaned.substring(3, 6)}"
        } else {
            cleaned
        }
    }

    /**
     * Checks whether [jsonPayload] fits within [MAX_PAYLOAD_BYTES] when UTF-8 encoded.
     */
    fun isWithinPayloadLimit(jsonPayload: String): Boolean =
        jsonPayload.toByteArray(Charsets.UTF_8).size <= MAX_PAYLOAD_BYTES

    /**
     * Uploads a text-only `TIMETABLE_SHARE` JSON payload and returns the generated 6-character code.
     */
    suspend fun uploadSharePayload(jsonPayload: String): Result<ShareCodeResponse> =
        withContext(Dispatchers.IO) {
            val payloadBytes = jsonPayload.toByteArray(Charsets.UTF_8)
            if (payloadBytes.size > MAX_PAYLOAD_BYTES) {
                return@withContext Result.failure(IllegalArgumentException(ERROR_OVERSIZED_UPLOAD))
            }

            var connection: HttpURLConnection? = null
            try {
                val url = URL("$SHARE_RELAY_BASE_URL/share")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                    setFixedLengthStreamingMode(payloadBytes.size)
                }

                connection.outputStream.use { out ->
                    out.write(payloadBytes)
                    out.flush()
                }

                val statusCode = connection.responseCode
                if (statusCode != HttpURLConnection.HTTP_OK && statusCode != HttpURLConnection.HTTP_CREATED) {
                    // Drain error stream bounded to avoid leaking sockets
                    runCatching {
                        connection.errorStream?.use { readBoundedBytes(it, MAX_ERROR_BODY_BYTES) }
                    }
                    val message = when (statusCode) {
                        400 -> ERROR_INVALID_FORMAT
                        413 -> ERROR_OVERSIZED_UPLOAD
                        else -> "Could not upload share code (HTTP $statusCode)"
                    }
                    return@withContext Result.failure(IOException(message))
                }

                val responseBody = connection.inputStream.use { input ->
                    readBoundedBytes(input, MAX_ERROR_BODY_BYTES).toString(Charsets.UTF_8)
                }
                val json = JSONObject(responseBody)
                val rawCode = json.optString("code", "")
                val normalized = normalizeShareCode(rawCode)
                    ?: return@withContext Result.failure(IOException("Relay returned an invalid share code"))
                val expiresIn = json.optLong("expiresIn", 86400L)
                Result.success(ShareCodeResponse(code = normalized, expiresIn = expiresIn))
            } catch (_: IOException) {
                Result.failure(IOException(ERROR_OFFLINE))
            } catch (e: Exception) {
                Result.failure(IOException(e.localizedMessage ?: "Failed to generate share code", e))
            } finally {
                connection?.disconnect()
            }
        }

    /**
     * Fetches the text-only `TIMETABLE_SHARE` JSON payload for [rawCode].
     */
    suspend fun fetchSharePayload(rawCode: String): Result<String> =
        withContext(Dispatchers.IO) {
            val normalizedCode = normalizeShareCode(rawCode)
                ?: return@withContext Result.failure(IllegalArgumentException(ERROR_INVALID_FORMAT))

            var connection: HttpURLConnection? = null
            try {
                val url = URL("$SHARE_RELAY_BASE_URL/share/$normalizedCode")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Accept", "application/json")
                }

                val statusCode = connection.responseCode
                if (statusCode != HttpURLConnection.HTTP_OK) {
                    runCatching {
                        connection.errorStream?.use { readBoundedBytes(it, MAX_ERROR_BODY_BYTES) }
                    }
                    val message = when (statusCode) {
                        404 -> ERROR_NOT_FOUND
                        400 -> ERROR_INVALID_FORMAT
                        413 -> ERROR_PAYLOAD_LIMIT
                        else -> "Could not fetch share code (HTTP $statusCode)"
                    }
                    return@withContext Result.failure(IOException(message))
                }

                val contentLength = connection.contentLengthLong
                if (contentLength > MAX_PAYLOAD_BYTES) {
                    return@withContext Result.failure(IOException(ERROR_PAYLOAD_LIMIT))
                }

                val bodyBytes = connection.inputStream.use { input ->
                    readBoundedBytes(input, MAX_PAYLOAD_BYTES)
                }
                Result.success(bodyBytes.toString(Charsets.UTF_8))
            } catch (e: PayloadTooLargeException) {
                Result.failure(IOException(ERROR_PAYLOAD_LIMIT, e))
            } catch (_: IOException) {
                Result.failure(IOException(ERROR_OFFLINE))
            } catch (e: Exception) {
                Result.failure(IOException(e.localizedMessage ?: "Failed to fetch share code", e))
            } finally {
                connection?.disconnect()
            }
        }

    internal class PayloadTooLargeException : IOException(ERROR_PAYLOAD_LIMIT)

    private fun readBoundedBytes(input: InputStream, maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw PayloadTooLargeException()
            }
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }
}
