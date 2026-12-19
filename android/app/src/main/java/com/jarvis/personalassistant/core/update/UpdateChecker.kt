package com.jarvis.personalassistant.core.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Pure semantic version comparator for GitHub Releases update checking.
 * Updates are never installed silently — users are directed to the official APK link.
 */
object SemverComparator {
    fun compare(current: String, candidate: String): Int {
        val a = parse(current)
        val b = parse(candidate)
        for (i in 0 until 3) {
            val diff = a[i].compareTo(b[i])
            if (diff != 0) return diff
        }
        return 0
    }

    fun isNewer(current: String, candidate: String): Boolean =
        compare(current, candidate) < 0

    private fun parse(raw: String): List<Int> {
        val clean = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        val parts = clean.split(".").map { it.toIntOrNull() ?: 0 }
        return listOf(
            parts.getOrElse(0) { 0 },
            parts.getOrElse(1) { 0 },
            parts.getOrElse(2) { 0 }
        )
    }
}

sealed interface UpdateCheckResult {
    data class UpdateAvailable(
        val tag: String,
        val apkUrl: String,
        val sizeBytes: Long,
        val publishedAt: String
    ) : UpdateCheckResult

    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data object NoStableReleaseYet : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object GitHubReleaseChecker {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun parseLatestStable(currentVersion: String, body: String): UpdateCheckResult {
        return try {
            val array = json.parseToJsonElement(body).jsonArray
            val stable = array
                .map { it.jsonObject }
                .firstOrNull { rel ->
                    rel["draft"]?.jsonPrimitive?.booleanOrNull != true &&
                        rel["prerelease"]?.jsonPrimitive?.booleanOrNull != true
                } ?: return UpdateCheckResult.NoStableReleaseYet

            val tag = stable["tag_name"]?.jsonPrimitive?.contentOrNull ?: return UpdateCheckResult.NoStableReleaseYet
            val assets = stable["assets"]?.jsonArray ?: return UpdateCheckResult.NoStableReleaseYet
            val apk = assets
                .map { it.jsonObject }
                .firstOrNull { asset ->
                    val name = asset["name"]?.jsonPrimitive?.contentOrNull?.lowercase().orEmpty()
                    val size = asset["size"]?.jsonPrimitive?.longOrNull ?: 0L
                    name.endsWith(".apk") && !name.endsWith("-unsigned.apk") && size > 0L
                } ?: return UpdateCheckResult.NoStableReleaseYet

            val url = apk["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: return UpdateCheckResult.NoStableReleaseYet
            if (!url.startsWith("https://github.com/") && !url.contains(".githubusercontent.com/")) {
                return UpdateCheckResult.Error("Untrusted download URL in release metadata.")
            }

            if (SemverComparator.isNewer(currentVersion, tag)) {
                UpdateCheckResult.UpdateAvailable(
                    tag = tag,
                    apkUrl = url,
                    sizeBytes = apk["size"]?.jsonPrimitive?.longOrNull ?: 0L,
                    publishedAt = stable["published_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
                )
            } else {
                UpdateCheckResult.UpToDate(currentVersion)
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Failed to parse release metadata.")
        }
    }

    suspend fun check(repoSlug: String, currentVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (!repoSlug.matches(Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$"))) {
            return@withContext UpdateCheckResult.Error("Invalid GitHub repository configured.")
        }
        try {
            val request = Request.Builder()
                .url("https://api.github.com/repos/$repoSlug/releases?per_page=10")
                .addHeader("Accept", "application/vnd.github+json")
                .build()
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    404 -> UpdateCheckResult.NoStableReleaseYet
                    403, 429 -> UpdateCheckResult.Error("GitHub rate limit reached. Try again later.")
                    in 200..299 -> parseLatestStable(currentVersion, response.body?.string().orEmpty())
                    else -> UpdateCheckResult.Error("GitHub returned HTTP ${response.code}.")
                }
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Unable to check GitHub releases.")
        }
    }
}
