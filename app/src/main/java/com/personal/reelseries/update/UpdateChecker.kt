package com.personal.reelseries.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AvailableUpdate(
    val versionName: String,
    val tagName: String,
    val downloadUrl: String,
    val releaseNotes: String,
    val htmlUrl: String
)

sealed class UpdateCheckResult {
    data class Available(val update: AvailableUpdate) : UpdateCheckResult()
    data object UpToDate : UpdateCheckResult()
    data object Error : UpdateCheckResult()
}

/**
 * Lightweight, read-only GitHub Releases update checker (zero extra permissions).
 * Fetches only the latest public release JSON and never sends any user/account data.
 */
object UpdateChecker {

    const val LATEST_RELEASE_API =
        "https://api.github.com/repos/ash-negee/reelseries-android/releases/latest"
    const val FALLBACK_APK_URL =
        "https://github.com/ash-negee/reelseries-android/releases/latest/download/ReelSeries.apk"
    const val FALLBACK_RELEASE_URL =
        "https://github.com/ash-negee/reelseries-android/releases/latest"
    const val CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L

    suspend fun checkForUpdate(currentVersion: String): AvailableUpdate? =
        (checkForUpdateResult(currentVersion) as? UpdateCheckResult.Available)?.update

    suspend fun checkForUpdateResult(currentVersion: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "ReelSeries-Android/$currentVersion")
                }
                try {
                    if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                        return@withContext UpdateCheckResult.Error
                    }
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val update = parseReleaseJson(body, currentVersion)
                    if (update != null) {
                        UpdateCheckResult.Available(update)
                    } else {
                        val root = JSONObject(body)
                        if (root.optString("tag_name").isBlank()) {
                            UpdateCheckResult.Error
                        } else {
                            UpdateCheckResult.UpToDate
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrElse { UpdateCheckResult.Error }
        }

    fun parseReleaseJson(jsonText: String, currentVersion: String): AvailableUpdate? {
        return runCatching {
            val root = JSONObject(jsonText)
            if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) {
                return null
            }
            val tagName = root.optString("tag_name").trim()
            if (tagName.isBlank() || !isNewerVersion(tagName, currentVersion)) {
                return null
            }
            val apkUrl = findApkDownloadUrl(root) ?: FALLBACK_APK_URL
            val htmlUrl = root.optString("html_url").trim().ifBlank { FALLBACK_RELEASE_URL }
            val notes = formatNotes(root.optString("body", ""))
            AvailableUpdate(
                versionName = tagName.removePrefix("v").removePrefix("V"),
                tagName = tagName,
                downloadUrl = apkUrl,
                releaseNotes = notes,
                htmlUrl = htmlUrl
            )
        }.getOrNull()
    }

    fun isNewerVersion(remote: String, current: String): Boolean {
        val remoteParts = parseVersionParts(remote) ?: return false
        val currentParts = parseVersionParts(current) ?: return false
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int>? {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (cleaned.isBlank()) return null
        val parts = cleaned.split('.')
        val numbers = parts.map { it.toIntOrNull() ?: return null }
        return if (numbers.any { it < 0 }) null else numbers
    }

    private fun findApkDownloadUrl(root: JSONObject): String? {
        val assets = root.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url").trim()
            if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                return url
            }
        }
        return null
    }

    private fun formatNotes(rawBody: String): String {
        val lines = rawBody.lines()
            .map { it.trim() }
            .filter {
                it.isNotEmpty() &&
                    !it.startsWith("**Full Changelog**") &&
                    !it.startsWith("## ")
            }
            .map { line ->
                line.removePrefix("* ").removePrefix("- ").removePrefix("• ").trim()
            }
            .filter { it.isNotEmpty() }
            .take(4)
        return lines.joinToString("\n") { "• $it" }.take(320)
    }
}
