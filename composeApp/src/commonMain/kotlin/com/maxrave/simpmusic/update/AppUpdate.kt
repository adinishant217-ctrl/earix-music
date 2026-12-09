package com.maxrave.simpmusic.update

import com.maxrave.simpmusic.utils.VersionManager
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import kotlinx.datetime.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

const val UPDATE_REPO_OWNER = "adinishant217-ctrl"
const val UPDATE_REPO_NAME = "earix-music"
const val UPDATE_RELEASES_URL =
    "https://api.github.com/repos/adinishant217-ctrl/earix-music/releases?per_page=10"

/** A GitHub release with a downloadable APK attached. */
data class UpdateInfo(
    val version: String,
    val apkUrl: String,
    val fileName: String,
    val releaseNotes: String,
    val releaseUrl: String,
    val publishedAt: String,
)

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class Available(val info: UpdateInfo) : UpdateCheckResult
    data object NoUpdateFound : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/** Fetch the newest public, non-draft, non-prerelease release that includes an APK. */
suspend fun fetchLatestRelease(): UpdateInfo? =
    try {
        fetchReleaseList().firstOrNull()
    } catch (_: Exception) {
        null
    }

/** Returns true only while the release is between now and 24 hours ago. */
fun isReleaseWithin24Hours(publishedAt: String): Boolean =
    try {
        val published = Instant.parse(publishedAt)
        val age = Clock.System.now() - published
        age >= kotlin.time.Duration.ZERO && age <= 24.hours
    } catch (_: Exception) {
        false
    }

/**
 * Queries the GitHub releases API and returns a release newer than the installed
 * version. The comparison uses the version name, so every public release must
 * increment version-name as well as Android's version-code.
 */
suspend fun fetchLatestUpdate(): UpdateCheckResult {
    val current = VersionManager.getVersionName()
    if (current.isBlank()) return UpdateCheckResult.Error("unknown current version")
    return try {
        val latest = fetchReleaseList().firstOrNull { isNewerVersion(it.version, current) }
        if (latest == null) UpdateCheckResult.NoUpdateFound
        else UpdateCheckResult.Available(latest)
    } catch (e: Exception) {
        UpdateCheckResult.Error(e.message.orEmpty())
    }
}

private suspend fun fetchReleaseList(): List<UpdateInfo> {
    val client = HttpClient(CIO)
    try {
        val body =
            client.get(UPDATE_RELEASES_URL) {
                header("Accept", "application/vnd.github+json")
                header("User-Agent", "Earix-App")
                header("X-GitHub-Api-Version", "2022-11-28")
            }.bodyAsText()
        return Json.parseToJsonElement(body).jsonArray.mapNotNull(::parseRelease)
    } finally {
        client.close()
    }
}

private fun parseRelease(release: JsonElement): UpdateInfo? {
    val obj = release.jsonObject
    if (obj["draft"]?.jsonPrimitive?.content == "true") return null
    if (obj["prerelease"]?.jsonPrimitive?.content == "true") return null
    val tag = obj["tag_name"]?.jsonPrimitive?.content.orEmpty()
    val version = tag.trim().removePrefix("v").trim()
    if (version.isEmpty()) return null
    val apkAssets =
        obj["assets"]?.jsonArray.orEmpty().mapNotNull { asset ->
            val name = asset.jsonObject["name"]?.jsonPrimitive?.content.orEmpty()
            val url = asset.jsonObject["browser_download_url"]?.jsonPrimitive?.content.orEmpty()
            if (name.endsWith(".apk", ignoreCase = true) && url.isNotEmpty()) name to url else null
        }
    val apk =
        apkAssets.firstOrNull { (name, _) -> name.contains("universal", ignoreCase = true) }
            ?: apkAssets.firstOrNull()
            ?: return null
    return UpdateInfo(
        version = version,
        apkUrl = apk.second,
        fileName = apk.first.ifBlank { "earix-$version.apk" },
        releaseNotes = obj["body"]?.jsonPrimitive?.content.orEmpty(),
        releaseUrl = obj["html_url"]?.jsonPrimitive?.content.orEmpty(),
        publishedAt = obj["published_at"]?.jsonPrimitive?.content.orEmpty(),
    )
}

/** True when [latest] is a strictly newer dotted version than [current]. */
fun isNewerVersion(latest: String, current: String): Boolean {
    val latestParts = latest.trim().removePrefix("v").trim().split(".", "-", "+")
    val currentParts = current.trim().removePrefix("v").trim().split(".", "-", "+")
    val size = maxOf(latestParts.size, currentParts.size)
    for (i in 0 until size) {
        val left = latestParts.getOrNull(i).orEmpty()
        val right = currentParts.getOrNull(i).orEmpty()
        val leftNum = left.toIntOrNull()
        val rightNum = right.toIntOrNull()
        if (leftNum != null && rightNum != null) {
            if (leftNum != rightNum) return leftNum > rightNum
        } else if (left != right) {
            return left > right
        }
    }
    return false
}

/**
 * Hands an APK URL to the platform downloader. Android uses DownloadManager;
 * other platforms offer the release page in a browser instead.
 */
expect fun downloadUpdateApk(url: String, fileName: String)
