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
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

/**
 * Self-hosted Subsonic / OpenSubsonic / Navidrome / Jellyfin-bridge personal music server source.
 * Uses standard Subsonic salted-MD5 token authentication (API v1.16.1) so plaintext passwords
 * are never sent in stream URLs. Streams full-length FLAC/MP3 directly in Media3 ExoPlayer.
 */
class SubsonicMusicSource : MusicSource {
    override val id: String = "subsonic"
    override val displayName: String = "Subsonic / Navidrome Server"
    override val description: String = "Stream your own personal full-length FLAC/MP3 cloud library"
    override val kind: SourceKind = SourceKind.SELF_HOSTED

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val random = SecureRandom()

    override fun isEnabled(settings: AppSettings): Boolean = settings.subsonicSourceEnabled

    override fun isConfigured(settings: AppSettings): Boolean =
        settings.subsonicServerUrl.isNotBlank() &&
            settings.subsonicUsername.isNotBlank() &&
            settings.subsonicPassword.isNotBlank()

    private fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
    }

    private fun md5(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun authQuery(settings: AppSettings): String {
        val salt = (100000 + random.nextInt(899999)).toString()
        val token = md5(settings.subsonicPassword + salt)
        val u = URLEncoder.encode(settings.subsonicUsername.trim(), "UTF-8")
        return "u=$u&t=$token&s=$salt&v=1.16.1&c=SurByte&f=json"
    }

    private fun buildUrl(settings: AppSettings, endpoint: String, extraParams: String = ""): String {
        val base = normalizeBaseUrl(settings.subsonicServerUrl)
        val extra = if (extraParams.isNotBlank()) "&$extraParams" else ""
        return "$base/rest/$endpoint.view?${authQuery(settings)}$extra"
    }

    private fun parseSongs(settings: AppSettings, arr: JSONArray?): List<Track> {
        if (arr == null) return emptyList()
        val out = ArrayList<Track>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val songId = o.optString("id").trim()
            if (songId.isBlank()) continue
            val title = o.optString("title").trim().ifBlank { "Untitled" }
            val artist = o.optString("artist").trim().ifBlank { "Unknown Artist" }
            val album = o.optString("album").trim()
            val genre = o.optString("genre").trim().ifBlank { "Server" }
            val duration = o.optInt("duration", 0)
            val coverId = o.optString("coverArt").trim()
            val streamUrl = buildUrl(settings, "stream", "id=${URLEncoder.encode(songId, "UTF-8")}")
            val artUrl = if (coverId.isNotBlank()) {
                buildUrl(settings, "getCoverArt", "id=${URLEncoder.encode(coverId, "UTF-8")}&size=600")
            } else null
            val (accent, secondary) = AppCatalog.paletteFor("subsonic-$songId-$title")
            out.add(
                Track(
                    id = "subsonic_$songId",
                    title = title,
                    artist = artist,
                    album = album,
                    genre = genre,
                    durationSec = duration,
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

    override suspend fun getTrending(
        settings: AppSettings,
        genre: String,
        limit: Int,
        time: String,
    ): List<Track> = withContext(Dispatchers.IO) {
        if (!isEnabled(settings) || !isConfigured(settings)) return@withContext emptyList()
        val extra = "size=${limit.coerceIn(1, 50)}" +
            if (genre != "All" && genre != "Trending" && genre != "All-Time Hits") {
                "&genre=${URLEncoder.encode(genre, "UTF-8")}"
            } else ""
        val url = buildUrl(settings, "getRandomSongs", extra)
        runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "SurByte/2.3").build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext emptyList()
                val root = JSONObject(res.body?.string().orEmpty()).optJSONObject("subsonic-response")
                val arr = root?.optJSONObject("randomSongs")?.optJSONArray("song")
                parseSongs(settings, arr)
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
        val extra = "query=${URLEncoder.encode(query.trim(), "UTF-8")}&songCount=${limit.coerceIn(1, 50)}&songOffset=$offset&albumCount=0&artistCount=0"
        val url = buildUrl(settings, "search3", extra)
        runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "SurByte/2.3").build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext emptyList()
                val root = JSONObject(res.body?.string().orEmpty()).optJSONObject("subsonic-response")
                val arr = root?.optJSONObject("searchResult3")?.optJSONArray("song")
                parseSongs(settings, arr)
            }
        }.getOrDefault(emptyList())
    }

    override suspend fun healthCheck(settings: AppSettings): SourceHealth {
        if (!isEnabled(settings)) {
            return SourceHealth(id, displayName, kind, SourceHealthState.DISABLED, "Disabled in settings")
        }
        if (!isConfigured(settings)) {
            return SourceHealth(
                id,
                displayName,
                kind,
                SourceHealthState.NEEDS_SETUP,
                "Set HTTPS server URL, username & password in Settings",
            )
        }
        val t0 = System.currentTimeMillis()
        return withContext(Dispatchers.IO) {
            runCatching {
                val url = buildUrl(settings, "ping")
                val req = Request.Builder().url(url).header("User-Agent", "SurByte/2.3").build()
                client.newCall(req).execute().use { res ->
                    val ms = System.currentTimeMillis() - t0
                    if (!res.isSuccessful) {
                        return@withContext SourceHealth(id, displayName, kind, SourceHealthState.ERROR, "HTTP ${res.code}", ms)
                    }
                    val root = JSONObject(res.body?.string().orEmpty()).optJSONObject("subsonic-response")
                    if (root?.optString("status") == "ok") {
                        val ver = root.optString("version", "1.16")
                        SourceHealth(id, displayName, kind, SourceHealthState.READY, "Connected • Subsonic v$ver OK", ms)
                    } else {
                        val err = root?.optJSONObject("error")?.optString("message").orEmpty().ifBlank { "Auth failed" }
                        SourceHealth(id, displayName, kind, SourceHealthState.ERROR, err, ms)
                    }
                }
            }.getOrElse { e ->
                SourceHealth(id, displayName, kind, SourceHealthState.ERROR, e.message ?: "Unreachable")
            }
        }
    }
}
