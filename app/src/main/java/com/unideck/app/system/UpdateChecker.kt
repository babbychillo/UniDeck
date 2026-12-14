package com.unideck.app.system

import androidx.compose.runtime.Immutable
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Immutable
data class ReleaseInfo(
    val tagName: String,
    val releaseNotes: String,
    val htmlUrl: String
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Manual, on-demand GitHub Releases update checker for `babbychillo/UniDeck`.
 * Never invoked automatically; runs solely when the user taps "Check for Updates".
 */
object UpdateChecker {

    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/babbychillo/UniDeck/releases/latest"
    const val RELEASES_PAGE_FALLBACK_URL =
        "https://github.com/babbychillo/UniDeck/releases/latest"

    private const val CONNECT_TIMEOUT_MS = 5_000
    private const val READ_TIMEOUT_MS = 5_000

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Checks GitHub Releases for a newer version than [currentVersion].
     */
    suspend fun checkLatestRelease(currentVersion: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL(LATEST_RELEASE_API_URL)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "UniDeck/$currentVersion")
                }

                val code = connection.responseCode
                if (code !in 200..299) {
                    return@withContext when (code) {
                        404 -> UpdateCheckResult.UpToDate(currentVersion)
                        403, 429 -> UpdateCheckResult.Error("GitHub rate limit reached. Try again later.")
                        else -> UpdateCheckResult.Error("Unable to check right now (HTTP $code).")
                    }
                }

                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val release = parseLatestReleaseJson(body)
                    ?: return@withContext UpdateCheckResult.Error("Received an unexpected release response.")

                if (isNewerVersion(remoteTag = release.tagName, localVersion = currentVersion)) {
                    UpdateCheckResult.UpdateAvailable(release)
                } else {
                    UpdateCheckResult.UpToDate(currentVersion)
                }
            } catch (_: UnknownHostException) {
                UpdateCheckResult.Error("No internet connection.")
            } catch (_: SocketTimeoutException) {
                UpdateCheckResult.Error("Connection timed out.")
            } catch (_: IOException) {
                UpdateCheckResult.Error("Could not reach GitHub. Check your connection.")
            } catch (_: Exception) {
                UpdateCheckResult.Error("Unable to check for updates.")
            } finally {
                connection?.disconnect()
            }
        }

    /**
     * Parses `tag_name`, `body`, and `html_url` from a GitHub latest-release JSON response.
     */
    fun parseLatestReleaseJson(rawJson: String): ReleaseInfo? {
        if (rawJson.isBlank()) return null
        return runCatching {
            val obj = json.parseToJsonElement(rawJson).jsonObject
            val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (tag.isEmpty()) return@runCatching null
            val notes = obj["body"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val htmlUrl = obj["html_url"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                ?: RELEASES_PAGE_FALLBACK_URL
            ReleaseInfo(
                tagName = tag,
                releaseNotes = notes,
                htmlUrl = htmlUrl
            )
        }.getOrNull()
    }

    /**
     * Compares a remote release tag (e.g. `"v2.1.0"`) against the local version name (e.g. `"2.0"`).
     * Returns true strictly when [remoteTag] represents a higher numeric semantic version.
     */
    fun isNewerVersion(remoteTag: String, localVersion: String): Boolean {
        val remoteParts = parseNumericVersionParts(remoteTag)
        val localParts = parseNumericVersionParts(localVersion)
        if (remoteParts.isEmpty() || localParts.isEmpty()) return false

        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    private fun parseNumericVersionParts(raw: String): List<Int> {
        val cleaned = raw
            .trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split('.').mapNotNull { segment ->
            segment.trim().takeWhile { it.isDigit() }.toIntOrNull()
        }
    }
}
