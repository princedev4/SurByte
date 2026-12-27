package com.surbyte.music.source

import com.surbyte.music.model.AppCatalog
import com.surbyte.music.model.AppSettings
import com.surbyte.music.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Echo-inspired modular JSON catalog plugin adapter for SurByte.
 * Lets users/developers plug in ANY authorized, self-hosted, or open HTTPS JSON catalog
 * without modifying SurByte's core app or executing untrusted remote code.
 *
 * Supported JSON response shapes:
 *   - Top-level array: [ { id, title, artist, album, genre, durationSec, artworkUrl, streamUrl } ]
 *   - Object wrapper:  { "tracks": [ ... ] }
 * Optional search placeholder in URL: https://your-host.example/catalog.json?q={q}
 */
class CustomCatalogSource : MusicSource {
    override val id: String = "custom"
    override val displayName: String = "Custom JSON Plugin"
    override val description: String = "Connect your own open/authorized HTTPS JSON catalog URL"
    override val kind: SourceKind = SourceKind.OPEN_CATALOG

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    override fun isEnabled(settings: AppSettings): Boolean = settings.customSourceEnabled
    override fun isConfigured(settings: AppSettings): Boolean = settings.customSourceUrl.trim().startsWith("https://")

    private fun parseTracks(rawJson: String, sourceLabel: String): List<Track> {
        val trimmed = rawJson.trim()
        val arr = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> JSONObject(trimmed).optJSONArray("tracks") ?: JSONArray()
            else -> return emptyList()
        }
        val out = ArrayList<Track>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val stream = o.optString("streamUrl").trim()
            val title = o.optString("title").trim()
            if (stream.isBlank() || title.isBlank() || !stream.startsWith("https://")) continue
            val tid = o.optString("id").trim().ifBlank { "${i}_${title.hashCode()}" }
            val artist = o.optString("artist").trim().ifBlank { sourceLabel }
            val (accent, secondary) = AppCatalog.paletteFor("custom-$tid-$title")
            out.add(
                Track(
                    id = "custom_$tid",
                    title = title,
                    artist = artist,
                    album = o.optString("album").trim(),
                    genre = o.optString("genre").trim().ifBlank { sourceLabel },
                    durationSec = o.optInt("durationSec", 0),
                    artworkUrl = o.optString("artworkUrl").trim().takeIf { it.startsWith("https://") },
                    streamUrl = stream,
                    sourceId = id,
                    externalUrl = o.optString("externalUrl").trim(),
                    accentHex = accent,
                    secondaryHex = secondary,
                )
            )
        }
        return out
    }

    private suspend fun fetch(settings: AppSettings, query: String): List<Track> = withContext(Dispatchers.IO) {
        val rawUrl = settings.customSourceUrl.trim()
        if (!isEnabled(settings) || !rawUrl.startsWith("https://")) return@withContext emptyList()
        val url = if (rawUrl.contains("{q}")) {
            rawUrl.replace("{q}", URLEncoder.encode(query.trim(), "UTF-8"))
        } else rawUrl
        val label = settings.customSourceName.trim().ifBlank { "Plugin" }
        runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "SurByte/3.1").build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext emptyList()
                val tracks = parseTracks(res.body?.string().orEmpty(), label)
                if (query.isBlank() || rawUrl.contains("{q}")) tracks
                else {
                    val q = query.trim().lowercase()
                    tracks.filter {
                        it.title.lowercase().contains(q) ||
                            it.artist.lowercase().contains(q) ||
                            it.album.lowercase().contains(q) ||
                            it.genre.lowercase().contains(q)
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    override suspend fun getTrending(
        settings: AppSettings,
        genre: String,
        limit: Int,
        time: String,
    ): List<Track> = fetch(settings, "").take(limit)

    override suspend fun search(
        settings: AppSettings,
        query: String,
        limit: Int,
        offset: Int,
    ): List<Track> = fetch(settings, query).drop(offset).take(limit)

    override suspend fun healthCheck(settings: AppSettings): SourceHealth {
        if (!isEnabled(settings)) {
            return SourceHealth(id, displayName, kind, SourceHealthState.DISABLED, "Disabled in settings")
        }
        val rawUrl = settings.customSourceUrl.trim()
        if (rawUrl.isEmpty()) {
            return SourceHealth(id, displayName, kind, SourceHealthState.NEEDS_SETUP, "Paste an HTTPS JSON catalog URL")
        }
        if (!rawUrl.startsWith("https://")) {
            return SourceHealth(id, displayName, kind, SourceHealthState.ERROR, "URL must start with https://")
        }
        val t0 = System.currentTimeMillis()
        return runCatching {
            val tracks = fetch(settings, "")
            val ms = System.currentTimeMillis() - t0
            SourceHealth(id, displayName, kind, SourceHealthState.READY, "Connected • ${tracks.size} tracks loaded", ms)
        }.getOrElse { e ->
            SourceHealth(id, displayName, kind, SourceHealthState.ERROR, e.message ?: "Unreachable")
        }
    }
}
