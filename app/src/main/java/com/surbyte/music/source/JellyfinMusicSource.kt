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
 * Native Jellyfin Audio REST API source for SurByte (self-hosted personal music library).
 * Streams full-length FLAC/MP3/M4A/Opus directly into Media3 ExoPlayer with artwork & lyrics.
 */
class JellyfinMusicSource : MusicSource {
    override val id: String = "jellyfin"
    override val displayName: String = "Jellyfin Server"
    override val description: String = "Native self-hosted Jellyfin audio library (FLAC/MP3)"
    override val kind: SourceKind = SourceKind.SELF_HOSTED

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    override fun isEnabled(settings: AppSettings): Boolean = settings.jellyfinSourceEnabled

    override fun isConfigured(settings: AppSettings): Boolean =
        settings.jellyfinServerUrl.isNotBlank() && settings.jellyfinApiKey.isNotBlank()

    private fun baseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
    }

    private fun parseItems(settings: AppSettings, arr: JSONArray?): List<Track> {
        if (arr == null) return emptyList()
        val base = baseUrl(settings.jellyfinServerUrl)
        val key = URLEncoder.encode(settings.jellyfinApiKey.trim(), "UTF-8")
        val out = ArrayList<Track>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val itemId = o.optString("Id").trim()
            if (itemId.isBlank()) continue
            val title = o.optString("Name").trim().ifBlank { "Untitled" }
            val artistsArr = o.optJSONArray("Artists")
            val artist = if (artistsArr != null && artistsArr.length() > 0) {
                artistsArr.optString(0).trim()
            } else {
                o.optString("AlbumArtist").trim().ifBlank { "Unknown Artist" }
            }
            val album = o.optString("Album").trim()
            val genresArr = o.optJSONArray("Genres")
            val genre = if (genresArr != null && genresArr.length() > 0) genresArr.optString(0) else "Jellyfin"
            val ticks = o.optLong("RunTimeTicks", 0L)
            val durationSec = if (ticks > 0L) (ticks / 10_000_000L).toInt() else 0
            val streamUrl = "$base/Audio/$itemId/stream?static=true&api_key=$key"
            val artUrl = "$base/Items/$itemId/Images/Primary?maxWidth=600&quality=90&api_key=$key"
            val (accent, secondary) = AppCatalog.paletteFor("jellyfin-$itemId-$title")
            out.add(
                Track(
                    id = "jellyfin_$itemId",
                    title = title,
                    artist = artist,
                    album = album,
                    genre = genre,
                    durationSec = durationSec,
                    artworkUrl = artUrl,
                    streamUrl = streamUrl,
                    sourceId = id,
                    accentHex = accent,
                    secondaryHex = secondary,
                )
            )
        }
        return out
    }

    private fun itemsEndpoint(settings: AppSettings, query: String, limit: Int, offset: Int, sortBy: String): String {
        val base = baseUrl(settings.jellyfinServerUrl)
        val userSeg = settings.jellyfinUserId.trim().takeIf { it.isNotBlank() }?.let { "/Users/$it" } ?: ""
        val qParam = if (query.isNotBlank()) "&SearchTerm=${URLEncoder.encode(query.trim(), "UTF-8")}" else ""
        return "$base$userSeg/Items?IncludeItemTypes=Audio&Recursive=true&Fields=Genres&SortBy=$sortBy&Limit=$limit&StartIndex=$offset$qParam"
    }

    override suspend fun getTrending(
        settings: AppSettings,
        genre: String,
        limit: Int,
        time: String,
    ): List<Track> = withContext(Dispatchers.IO) {
        if (!isEnabled(settings) || !isConfigured(settings)) return@withContext emptyList()
        val sort = if (time == "allTime") "PlayCount,SortName" else "Random"
        val url = itemsEndpoint(settings, "", limit.coerceIn(1, 50), 0, sort)
        runCatching {
            val req = Request.Builder()
                .url(url)
                .header("X-Emby-Token", settings.jellyfinApiKey.trim())
                .header("User-Agent", "SurByte/3.1")
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext emptyList()
                val arr = JSONObject(res.body?.string().orEmpty()).optJSONArray("Items")
                parseItems(settings, arr)
            }
        }.getOrDefault(emptyList())
    }

    override suspend fun search(
        settings: AppSettings,
        query: String,
        limit: Int,
        offset: Int,
    ): List<Track> = withContext(Dispatchers.IO) {
        if (!isEnabled(settings) || !isConfigured(settings) || query.isBlank()) return@withContext emptyList()
        val url = itemsEndpoint(settings, query, limit.coerceIn(1, 50), offset, "SortName")
        runCatching {
            val req = Request.Builder()
                .url(url)
                .header("X-Emby-Token", settings.jellyfinApiKey.trim())
                .header("User-Agent", "SurByte/3.1")
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext emptyList()
                val arr = JSONObject(res.body?.string().orEmpty()).optJSONArray("Items")
                parseItems(settings, arr)
            }
        }.getOrDefault(emptyList())
    }

    override suspend fun healthCheck(settings: AppSettings): SourceHealth {
        if (!isEnabled(settings)) {
            return SourceHealth(id, displayName, kind, SourceHealthState.DISABLED, "Disabled in settings")
        }
        if (!isConfigured(settings)) {
            return SourceHealth(id, displayName, kind, SourceHealthState.NEEDS_SETUP, "Set HTTPS Server URL & API Key")
        }
        val t0 = System.currentTimeMillis()
        return withContext(Dispatchers.IO) {
            runCatching {
                val base = baseUrl(settings.jellyfinServerUrl)
                val infoReq = Request.Builder()
                    .url("$base/Items?IncludeItemTypes=Audio&Recursive=true&Limit=1")
                    .header("X-Emby-Token", settings.jellyfinApiKey.trim())
                    .header("User-Agent", "SurByte/3.1")
                    .build()
                client.newCall(infoReq).execute().use { res ->
                    val ms = System.currentTimeMillis() - t0
                    if (res.isSuccessful) {
                        val total = JSONObject(res.body?.string().orEmpty()).optInt("TotalRecordCount", 0)
                        SourceHealth(id, displayName, kind, SourceHealthState.READY, "Connected • $total audio tracks", ms)
                    } else {
                        SourceHealth(id, displayName, kind, SourceHealthState.ERROR, "HTTP ${res.code} (check API key)", ms)
                    }
                }
            }.getOrElse { e ->
                SourceHealth(id, displayName, kind, SourceHealthState.ERROR, e.message ?: "Unreachable")
            }
        }
    }
}
