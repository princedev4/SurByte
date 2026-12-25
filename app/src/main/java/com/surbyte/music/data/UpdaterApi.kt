package com.surbyte.music.data

import com.surbyte.music.BuildConfig
import com.surbyte.music.model.AppCatalog
import com.surbyte.music.model.UpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object UpdaterApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private fun parseVersion(raw: String): List<Int> =
        raw.trim().removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .split(".")
            .map { it.toIntOrNull() ?: 0 }

    private fun isNewer(current: String, candidate: String): Boolean {
        val c = parseVersion(current)
        val n = parseVersion(candidate)
        val len = maxOf(c.size, n.size)
        for (i in 0 until len) {
            val a = c.getOrElse(i) { 0 }
            val b = n.getOrElse(i) { 0 }
            if (b > a) return true
            if (b < a) return false
        }
        return false
    }

    suspend fun checkLatest(): UpdateInfo = withContext(Dispatchers.IO) {
        val current = BuildConfig.VERSION_NAME
        val req = Request.Builder()
            .url(AppCatalog.REPO_LATEST_RELEASE_API)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "SurByte/$current")
            .build()

        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw RuntimeException("GitHub HTTP ${res.code}")
            val json = JSONObject(res.body?.string().orEmpty())
            val tag = json.optString("tag_name").removePrefix("v").removePrefix("V").ifBlank { current }
            var apkUrl: String? = null
            var apkSize = 0L
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    if (a.optString("name").lowercase().endsWith(".apk")) {
                        apkUrl = a.optString("browser_download_url")
                        apkSize = a.optLong("size", 0L)
                        break
                    }
                }
            }
            UpdateInfo(
                currentVersion = current,
                latestVersion = tag,
                releaseNotes = json.optString("body").trim(),
                releaseUrl = json.optString("html_url").ifBlank { AppCatalog.RELEASES_PAGE },
                apkDownloadUrl = apkUrl,
                apkSizeBytes = apkSize,
                hasUpdate = isNewer(current, tag),
            )
        }
    }
}
