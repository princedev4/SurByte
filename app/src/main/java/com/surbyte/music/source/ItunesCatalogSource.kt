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
 * Official public iTunes Search API catalog (Apple Music metadata + official 30s AAC previews).
 * No API key required. Covers millions of old & new Bollywood, Punjabi, Hindi, Phonk,
 * and global commercial releases with HD artwork and official store links.
 */
class ItunesCatalogSource : MusicSource {
    override val id: String = "itunes"
    override val displayName: String = "Global Catalog (iTunes Previews)"
    override val description: String = "All old/new Bollywood, Punjabi, Phonk & global songs • HD art + 30s official previews"
    override val kind: SourceKind = SourceKind.LICENSED_COMMERCIAL

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    override fun isEnabled(settings: AppSettings): Boolean = settings.itunesSourceEnabled
    override fun isConfigured(settings: AppSettings): Boolean = true

    private fun genreToQuery(genre: String): String = when (genre) {
        "All", "Trending" -> "latest bollywood punjabi bhojpuri hits"
        "Bhojpuri" -> "bhojpuri songs pawan singh khesari lal"
        "Old Hindi" -> "old hindi classic songs kishore kumar lata mangeshkar"
        "90s Hits" -> "90s hindi hits kumar sanu alka yagnik"
        "All-Time Hits" -> "all time best hindi classic bollywood songs"
        "Haryanvi" -> "haryanvi songs dhanda nyoliwala"
        "South Indian" -> "tamil telugu superhit songs"
        "Bhajan" -> "hindi bhajan devotional aarti"
        "Party / DJ" -> "bollywood dj remix party hits"
        "Phonk" -> "drift phonk"
        "Brazilian Phonk" -> "brazilian phonk"
        "Hindi" -> "latest arijit singh hindi songs"
        "Bollywood" -> "latest bollywood hits"
        "Punjabi" -> "latest punjabi hits sidhu moose wala"
        "Hip-Hop/Rap" -> "indian hip hop rap hits"
        "Electronic" -> "electronic dance hits"
        "Pop" -> "pop hits"
        "Lo-Fi" -> "hindi lofi chill"
        "Rock" -> "rock classics"
        "R&B/Soul" -> "r&b soul hits"
        "Romantic" -> "bollywood romantic songs"
        "Workout" -> "gym workout phonk bass"
        else -> "$genre music"
    }

    private fun parseTracks(arr: JSONArray): List<Track> {
        val out = ArrayList<Track>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val trackId = o.optLong("trackId", 0L)
            val preview = o.optString("previewUrl").trim()
            if (trackId == 0L || preview.isBlank()) continue
            val title = o.optString("trackName").trim().ifBlank { "Untitled" }
            val artist = o.optString("artistName").trim().ifBlank { "Artist" }
            val album = o.optString("collectionName").trim()
            val genre = o.optString("primaryGenreName").trim().ifBlank { "Music" }
            val artRaw = o.optString("artworkUrl100").trim()
            val artHd = if (artRaw.isNotBlank()) artRaw.replace("100x100bb", "600x600bb") else null
            val viewUrl = o.optString("trackViewUrl").trim()
            val (accent, secondary) = AppCatalog.paletteFor("itunes-$trackId-$title")
            out.add(
                Track(
                    id = "itunes_$trackId",
                    title = title,
                    artist = artist,
                    album = album,
                    genre = genre,
                    // Official preview stream is 30 seconds
                    durationSec = 30,
                    artworkUrl = artHd,
                    streamUrl = preview,
                    sourceId = id,
                    externalUrl = viewUrl,
                    accentHex = accent,
                    secondaryHex = secondary,
                )
            )
        }
        return out
    }

    private suspend fun fetchQuery(term: String, limit: Int): List<Track> = withContext(Dispatchers.IO) {
        val enc = URLEncoder.encode(term.trim(), "UTF-8")
        val url = "https://itunes.apple.com/search?term=$enc&media=music&entity=song&country=IN&limit=${limit.coerceIn(1, 50)}"
        runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "SurByte/2.3").build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext emptyList()
                val arr = JSONObject(res.body?.string().orEmpty()).optJSONArray("results") ?: JSONArray()
                parseTracks(arr)
            }
        }.getOrDefault(emptyList())
    }

    override suspend fun getTrending(
        settings: AppSettings,
        genre: String,
        limit: Int,
        time: String,
    ): List<Track> {
        if (!isEnabled(settings)) return emptyList()
        val term = if (time == "allTime" && genre == "All") {
            "all time best hindi punjabi english hits"
        } else {
            genreToQuery(genre)
        }
        return fetchQuery(term, limit)
    }

    override suspend fun search(
        settings: AppSettings,
        query: String,
        limit: Int,
        offset: Int,
    ): List<Track> {
        if (!isEnabled(settings) || query.isBlank()) return emptyList()
        // iTunes Search API doesn't use offset; only return page 0 to avoid duplicates on Load More
        if (offset > 0) return emptyList()
        return fetchQuery(query, limit)
    }

    override suspend fun healthCheck(settings: AppSettings): SourceHealth {
        if (!isEnabled(settings)) {
            return SourceHealth(id, displayName, kind, SourceHealthState.DISABLED, "Disabled in settings")
        }
        val t0 = System.currentTimeMillis()
        return runCatching {
            val sample = fetchQuery("bollywood", 1)
            val ms = System.currentTimeMillis() - t0
            if (sample.isNotEmpty()) {
                SourceHealth(id, displayName, kind, SourceHealthState.READY, "Connected • Official 30s Previews OK", ms)
            } else {
                SourceHealth(id, displayName, kind, SourceHealthState.ERROR, "Empty response", ms)
            }
        }.getOrElse { e ->
            SourceHealth(id, displayName, kind, SourceHealthState.ERROR, e.message ?: "Unreachable")
        }
    }
}
