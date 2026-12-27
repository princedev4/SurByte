package com.surbyte.music.data

import com.surbyte.music.model.AppCatalog
import com.surbyte.music.model.HomeShelves
import com.surbyte.music.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object AudiusApi {
    private const val APP_NAME = "SurByte"
    private val FALLBACK_HOSTS = listOf(
        "https://api.audius.co",
        "https://discoveryprovider.audius.co",
        "https://discoveryprovider2.audius.co",
    )

    @Volatile
    private var cachedHost: String? = null
    @Volatile
    private var cachedAt: Long = 0L

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val SEARCH_CATEGORIES = mapOf(
        "Bhojpuri" to "bhojpuri song",
        "Haryanvi" to "haryanvi song",
        "Old Hindi" to "old hindi classic song",
        "90s Hits" to "90s hindi bollywood song",
        "South Indian" to "tamil telugu song",
        "Bhajan" to "bhajan devotional hindi",
        "Party / DJ" to "bollywood dj remix",
        "Phonk" to "phonk drift phonk",
        "Brazilian Phonk" to "brazilian phonk funk",
        "Hindi" to "hindi song",
        "Bollywood" to "bollywood hindi mashup",
        "Punjabi" to "punjabi song",
        "Lo-Fi" to "lofi chill beats",
        "Workout" to "gym workout phonk bass",
        "Romantic" to "romantic love hindi",
        "Synthwave" to "synthwave retrowave",
        "Deep House" to "deep house mix",
    )

    private val REAL_GENRES = setOf(
        "Electronic", "Rock", "Metal", "Alternative", "Hip-Hop/Rap",
        "Experimental", "Punk", "Folk", "Pop", "Ambient", "Soundtrack",
        "World", "Jazz", "Acoustic", "Funk", "R&B/Soul", "Devotional",
        "Classical", "Reggae", "Indie", "Trap", "Dubstep", "Drum & Bass", "House"
    )

    private fun resolveHost(): String {
        val now = System.currentTimeMillis()
        cachedHost?.let {
            if (now - cachedAt < 10 * 60 * 1000L) return it
        }
        try {
            val req = Request.Builder()
                .url("https://api.audius.co")
                .header("User-Agent", "SurByte/2.0")
                .build()
            client.newCall(req).execute().use { res ->
                if (res.isSuccessful) {
                    val data = JSONObject(res.body?.string().orEmpty()).optJSONArray("data")
                    if (data != null && data.length() > 0) {
                        val host = data.getString(0)
                        cachedHost = host
                        cachedAt = now
                        return host
                    }
                }
            }
        } catch (_: Exception) {
        }
        return FALLBACK_HOSTS.first()
    }

    private fun fetchArray(path: String): Pair<JSONArray, String> {
        val primary = resolveHost()
        val candidates = listOf(primary) + FALLBACK_HOSTS.filter { it != primary }
        var lastErr: Exception? = null
        for (host in candidates) {
            try {
                val sep = if (path.contains("?")) "&" else "?"
                val url = "$host$path${sep}app_name=$APP_NAME"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "SurByte/2.0")
                    .build()
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) throw RuntimeException("HTTP ${res.code}")
                    val body = res.body?.string().orEmpty()
                    val arr = JSONObject(body).optJSONArray("data") ?: JSONArray()
                    cachedHost = host
                    cachedAt = System.currentTimeMillis()
                    return arr to host
                }
            } catch (e: Exception) {
                lastErr = e
            }
        }
        throw lastErr ?: RuntimeException("Unable to reach Audius catalog.")
    }

    private fun mapTracks(arr: JSONArray, host: String): List<Track> {
        val seen = HashSet<String>()
        val result = ArrayList<Track>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val rawId = obj.optString("id")
            if (rawId.isBlank()) continue
            val id = "audius_$rawId"
            if (!seen.add(id)) continue

            val title = obj.optString("title").trim().ifBlank { "Untitled" }
            val user = obj.optJSONObject("user")
            val artist = user?.optString("name")?.trim().orEmpty()
                .ifBlank { user?.optString("handle")?.trim().orEmpty() }
                .ifBlank { "Independent Artist" }
            val artworkObj = obj.optJSONObject("artwork")
            val artwork = artworkObj?.optString("480x480")?.takeIf { it.isNotBlank() }
                ?: artworkObj?.optString("1000x1000")?.takeIf { it.isNotBlank() }
                ?: artworkObj?.optString("150x150")?.takeIf { it.isNotBlank() }
            val (accent, secondary) = AppCatalog.paletteFor("$rawId-$title-$artist")

            result.add(
                Track(
                    id = id,
                    title = title,
                    artist = artist,
                    genre = obj.optString("genre"),
                    durationSec = obj.optInt("duration", 0),
                    artworkUrl = artwork,
                    streamUrl = "$host/v1/tracks/${URLEncoder.encode(rawId, "UTF-8")}/stream?app_name=$APP_NAME",
                    playCount = obj.optLong("play_count", 0L),
                    accentHex = accent,
                    secondaryHex = secondary,
                )
            )
        }
        return result
    }

    suspend fun getTrending(
        genre: String = "All",
        limit: Int = 50,
        time: String = "week",
    ): List<Track> = withContext(Dispatchers.IO) {
        if (genre == "All-Time Hits") {
            val (arr, host) = fetchArray("/v1/tracks/trending?limit=$limit&time=allTime")
            return@withContext mapTracks(arr, host)
        }
        SEARCH_CATEGORIES[genre]?.let { query ->
            return@withContext search(query, limit, 0)
        }
        val genreParam = if (genre != "All" && genre != "Trending" && REAL_GENRES.contains(genre)) {
            "&genre=${URLEncoder.encode(genre, "UTF-8")}"
        } else ""
        val (arr, host) = fetchArray("/v1/tracks/trending?limit=$limit&time=$time$genreParam")
        mapTracks(arr, host)
    }

    suspend fun search(query: String, limit: Int = 50, offset: Int = 0): List<Track> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext emptyList()
            val enc = URLEncoder.encode(trimmed, "UTF-8")
            val (arr, host) = fetchArray("/v1/tracks/search?query=$enc&limit=$limit&offset=$offset")
            mapTracks(arr, host)
        }

    suspend fun getHomeShelves(): HomeShelves = coroutineScope {
        val trendingD = async { runCatching { getTrending("All", 45, "week") }.getOrDefault(emptyList()) }
        val bhojpuriD = async { runCatching { search("bhojpuri song", 20, 0) }.getOrDefault(emptyList()) }
        val phonkD = async { runCatching { search("phonk drift", 20, 0) }.getOrDefault(emptyList()) }
        val hindiD = async { runCatching { search("hindi bollywood song", 20, 0) }.getOrDefault(emptyList()) }
        val oldHindiD = async { runCatching { search("old hindi classic", 20, 0) }.getOrDefault(emptyList()) }
        val punjabiD = async { runCatching { search("punjabi song", 20, 0) }.getOrDefault(emptyList()) }
        val haryanviD = async { runCatching { search("haryanvi song", 15, 0) }.getOrDefault(emptyList()) }
        val allTimeD = async { runCatching { getTrending("All-Time Hits", 20, "allTime") }.getOrDefault(emptyList()) }

        val trending = trendingD.await()
        val bhojpuri = bhojpuriD.await()
        val phonk = phonkD.await()
        val hindi = hindiD.await()
        val oldHindi = oldHindiD.await()
        val punjabi = punjabiD.await()
        val haryanvi = haryanviD.await()
        val allTime = allTimeD.await()

        if (trending.isEmpty() && phonk.isEmpty() && hindi.isEmpty() && bhojpuri.isEmpty()) {
            throw RuntimeException("Unable to load music catalog. Check your internet connection.")
        }
        HomeShelves(
            trending = trending,
            bhojpuri = bhojpuri,
            phonk = phonk,
            hindi = hindi,
            oldHindi = oldHindi,
            punjabi = punjabi,
            haryanvi = haryanvi,
            allTime = allTime,
        )
    }
}
