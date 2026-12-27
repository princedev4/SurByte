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
 * Official YouTube Data API v3 source + YouTube URL/ID helper.
 * Plays strictly inside YouTube's official embedded player (no scraping,
 * no unofficial audio extraction, no ad-bypassing).
 */
class YouTubeOfficialSource : MusicSource {
    override val id: String = "youtube"
    override val displayName: String = "YouTube (Official Embed Player)"
    override val description: String = "Official Data API v3 search + embedded player (controls & ads intact)"
    override val kind: SourceKind = SourceKind.LICENSED_COMMERCIAL

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    override fun isEnabled(settings: AppSettings): Boolean = settings.youtubeSourceEnabled
    override fun isConfigured(settings: AppSettings): Boolean = settings.youtubeApiKey.isNotBlank()

    override suspend fun search(
        settings: AppSettings,
        query: String,
        limit: Int,
        offset: Int,
    ): List<Track> = withContext(Dispatchers.IO) {
        val key = settings.youtubeApiKey.trim()
        val q = query.trim()
        if (!isEnabled(settings) || key.isEmpty() || q.isEmpty() || offset > 0) {
            return@withContext emptyList()
        }
        val url = "https://www.googleapis.com/youtube/v3/search" +
            "?part=snippet&type=video&videoCategoryId=10&maxResults=${limit.coerceIn(1, 20)}" +
            "&q=${URLEncoder.encode(q, "UTF-8")}&key=${URLEncoder.encode(key, "UTF-8")}"
        runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "SurByte/2.3").build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext emptyList()
                val items = JSONObject(res.body?.string().orEmpty()).optJSONArray("items") ?: JSONArray()
                val out = ArrayList<Track>(items.length())
                for (i in 0 until items.length()) {
                    val o = items.optJSONObject(i) ?: continue
                    val videoId = o.optJSONObject("id")?.optString("videoId").orEmpty().trim()
                    val snippet = o.optJSONObject("snippet") ?: continue
                    if (videoId.isBlank()) continue
                    val title = unescapeHtml(snippet.optString("title").trim().ifBlank { "YouTube Video" })
                    val channel = unescapeHtml(snippet.optString("channelTitle").trim().ifBlank { "YouTube" })
                    val thumbs = snippet.optJSONObject("thumbnails")
                    val art = thumbs?.optJSONObject("high")?.optString("url")
                        ?: thumbs?.optJSONObject("medium")?.optString("url")
                    val (accent, secondary) = AppCatalog.paletteFor("yt-$videoId-$title")
                    out.add(
                        Track(
                            id = "yt_$videoId",
                            title = title,
                            artist = channel,
                            genre = "YouTube",
                            durationSec = 0,
                            artworkUrl = art,
                            streamUrl = "https://www.youtube.com/embed/$videoId",
                            sourceId = id,
                            externalUrl = "https://www.youtube.com/watch?v=$videoId",
                            accentHex = accent,
                            secondaryHex = secondary,
                        )
                    )
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    override suspend fun healthCheck(settings: AppSettings): SourceHealth {
        if (!isEnabled(settings)) {
            return SourceHealth(id, displayName, kind, SourceHealthState.DISABLED, "Disabled in settings")
        }
        val key = settings.youtubeApiKey.trim()
        if (key.isEmpty()) {
            return SourceHealth(
                id,
                displayName,
                kind,
                SourceHealthState.NEEDS_SETUP,
                "Paste any YouTube URL in Search, or add free Data API v3 key",
            )
        }
        val t0 = System.currentTimeMillis()
        return withContext(Dispatchers.IO) {
            runCatching {
                val url = "https://www.googleapis.com/youtube/v3/search?part=id&type=video&maxResults=1&q=music&key=${URLEncoder.encode(key, "UTF-8")}"
                val req = Request.Builder().url(url).header("User-Agent", "SurByte/2.3").build()
                client.newCall(req).execute().use { res ->
                    val ms = System.currentTimeMillis() - t0
                    if (res.isSuccessful) {
                        SourceHealth(id, displayName, kind, SourceHealthState.READY, "Connected • Official Data API v3 OK", ms)
                    } else {
                        SourceHealth(id, displayName, kind, SourceHealthState.ERROR, "HTTP ${res.code} (check API key/quota)", ms)
                    }
                }
            }.getOrElse { e ->
                SourceHealth(id, displayName, kind, SourceHealthState.ERROR, e.message ?: "Network error")
            }
        }
    }

    companion object {
        private val VIDEO_ID_REGEX = Regex(
            "(?:youtube\\.com/(?:watch\\?.*v=|embed/|shorts/|live/)|youtu\\.be/)([A-Za-z0-9_-]{11})"
        )
        private val PLAIN_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")

        fun extractVideoId(input: String): String? {
            val s = input.trim()
            if (PLAIN_ID_REGEX.matches(s)) return s
            return VIDEO_ID_REGEX.find(s)?.groupValues?.getOrNull(1)
        }

        private fun unescapeHtml(s: String): String = s
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }
}
