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
 * Official Jamendo API v3.0 music source (legal Creative Commons full-length tracks).
 * Users configure their own free client_id from https://developer.jamendo.com
 * inside Settings → Music Sources so SurByte never ships hardcoded private keys.
 */
class JamendoMusicSource : MusicSource {
    override val id: String = "jamendo"
    override val displayName: String = "Jamendo (Creative Commons)"
    override val description: String = "600K+ legal independent full tracks via Jamendo API v3.0"
    override val kind: SourceKind = SourceKind.OPEN_CATALOG

    private val baseUrl = "https://api.jamendo.com/v3.0"
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    override fun isEnabled(settings: AppSettings): Boolean = settings.jamendoSourceEnabled

    override fun isConfigured(settings: AppSettings): Boolean = settings.jamendoClientId.isNotBlank()

    private fun genreToTag(genre: String): String = when (genre) {
        "All", "Trending", "All-Time Hits" -> ""
        "Hip-Hop/Rap" -> "hiphop"
        "R&B/Soul" -> "rnb"
        "Lo-Fi" -> "lofi"
        "Phonk", "Brazilian Phonk" -> "electronic"
        "Hindi", "Bollywood", "Punjabi" -> "world"
        else -> genre.lowercase().replace(" ", "")
    }

    private fun parseTracks(arr: JSONArray): List<Track> {
        val out = ArrayList<Track>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val rawId = o.optString("id")
            val audio = o.optString("audio")
            if (rawId.isBlank() || audio.isBlank()) continue
            val title = o.optString("name").trim().ifBlank { "Untitled" }
            val artist = o.optString("artist_name").trim().ifBlank { "Jamendo Artist" }
            val album = o.optString("album_name").trim()
            val art = o.optString("album_image").takeIf { it.isNotBlank() }
                ?: o.optString("image").takeIf { it.isNotBlank() }
            val duration = o.optInt("duration", 0)
            val (accent, secondary) = AppCatalog.paletteFor("jamendo-$rawId-$title")
            out.add(
                Track(
                    id = "jamendo_$rawId",
                    title = title,
                    artist = artist,
                    album = album,
                    genre = "Jamendo",
                    durationSec = duration,
                    artworkUrl = art,
                    streamUrl = audio,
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
        val cid = settings.jamendoClientId.trim()
        if (cid.isEmpty() || !isEnabled(settings)) return@withContext emptyList()
        val tag = genreToTag(genre)
        val tagParam = if (tag.isNotBlank()) "&tags=${URLEncoder.encode(tag, "UTF-8")}" else ""
        val order = if (time == "allTime") "popularity_total" else if (time == "month") "popularity_month" else "popularity_week"
        val url = "$baseUrl/tracks/?client_id=${URLEncoder.encode(cid, "UTF-8")}&format=json&limit=$limit&order=$order&audioformat=mp32$tagParam"
        runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "SurByte/2.2").build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext emptyList()
                val arr = JSONObject(res.body?.string().orEmpty()).optJSONArray("results") ?: JSONArray()
                parseTracks(arr)
            }
        }.getOrDefault(emptyList())
    }

    override suspend fun search(
        settings: AppSettings,
        query: String,
        limit: Int,
        offset: Int,
    ): List<Track> = withContext(Dispatchers.IO) {
        val cid = settings.jamendoClientId.trim()
        val q = query.trim()
        if (cid.isEmpty() || q.isEmpty() || !isEnabled(settings)) return@withContext emptyList()
        val url = "$baseUrl/tracks/?client_id=${URLEncoder.encode(cid, "UTF-8")}&format=json&limit=$limit&offset=$offset&audioformat=mp32&search=${URLEncoder.encode(q, "UTF-8")}"
        runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "SurByte/2.2").build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext emptyList()
                val arr = JSONObject(res.body?.string().orEmpty()).optJSONArray("results") ?: JSONArray()
                parseTracks(arr)
            }
        }.getOrDefault(emptyList())
    }

    override suspend fun healthCheck(settings: AppSettings): SourceHealth {
        if (!isEnabled(settings)) {
            return SourceHealth(id, displayName, kind, SourceHealthState.DISABLED, "Disabled in settings")
        }
        val cid = settings.jamendoClientId.trim()
        if (cid.isEmpty()) {
            return SourceHealth(
                id,
                displayName,
                kind,
                SourceHealthState.NEEDS_SETUP,
                "Add free Client ID from developer.jamendo.com",
            )
        }
        val t0 = System.currentTimeMillis()
        return withContext(Dispatchers.IO) {
            runCatching {
                val url = "$baseUrl/tracks/?client_id=${URLEncoder.encode(cid, "UTF-8")}&format=json&limit=1"
                val req = Request.Builder().url(url).header("User-Agent", "SurByte/2.2").build()
                client.newCall(req).execute().use { res ->
                    val ms = System.currentTimeMillis() - t0
                    if (!res.isSuccessful) {
                        return@withContext SourceHealth(id, displayName, kind, SourceHealthState.ERROR, "HTTP ${res.code}", ms)
                    }
                    val headers = JSONObject(res.body?.string().orEmpty()).optJSONObject("headers")
                    val status = headers?.optString("status").orEmpty()
                    if (status == "success") {
                        SourceHealth(id, displayName, kind, SourceHealthState.READY, "Connected • API v3.0 OK", ms)
                    } else {
                        val err = headers?.optString("error_message").orEmpty().ifBlank { "Invalid Client ID" }
                        SourceHealth(id, displayName, kind, SourceHealthState.ERROR, err, ms)
                    }
                }
            }.getOrElse { e ->
                SourceHealth(id, displayName, kind, SourceHealthState.ERROR, e.message ?: "Network error")
            }
        }
    }
}
