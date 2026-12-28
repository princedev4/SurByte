package com.surbyte.music.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class SongDnaInfo(
    val artistName: String,
    val artistSummary: String,
    val thumbnailUrl: String? = null,
    val wikipediaUrl: String? = null,
)

/**
 * Fetches real public artist biography & context from Wikipedia REST API
 * for SurByte's "Song DNA" sheet (no API key required, zero fake bios).
 */
object SongDnaApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun fetchArtistDna(artist: String): SongDnaInfo? = withContext(Dispatchers.IO) {
        val clean = artist
            .substringBefore(",")
            .substringBefore("&")
            .substringBefore("feat.")
            .substringBefore("ft.")
            .trim()
        if (clean.isBlank() || clean.equals("Unknown Artist", true) || clean.equals("Local Artist", true)) {
            return@withContext null
        }

        val candidates = listOf(
            clean,
            "$clean (singer)",
            "$clean (musician)",
        )
        for (title in candidates) {
            val enc = URLEncoder.encode(title.replace(" ", "_"), "UTF-8")
            val url = "https://en.wikipedia.org/api/rest_v1/page/summary/$enc"
            val result = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "SurByte/3.5 (Android Music Player)")
                    .build()
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@use null
                    val o = JSONObject(res.body?.string().orEmpty())
                    val type = o.optString("type")
                    if (type == "disambiguation") return@use null
                    val extract = o.optString("extract").trim()
                    if (extract.isBlank()) return@use null
                    SongDnaInfo(
                        artistName = o.optString("title", clean),
                        artistSummary = extract,
                        thumbnailUrl = o.optJSONObject("thumbnail")?.optString("source")?.takeIf { it.isNotBlank() },
                        wikipediaUrl = o.optJSONObject("content_urls")?.optJSONObject("desktop")?.optString("page"),
                    )
                }
            }.getOrNull()
            if (result != null) return@withContext result
        }
        null
    }
}
