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
import java.util.regex.Pattern

/**
 * Full-length legal Podcast RSS source via public Apple Podcasts directory + RSS <enclosure> audio.
 * Every episode streams at full length (no 30s preview cap).
 */
object PodcastApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val ITEM_PATTERN = Pattern.compile("<item>(.*?)</item>", Pattern.DOTALL)
    private val TITLE_PATTERN = Pattern.compile("<title>(?:<!\\[CDATA\\[)?(.*?)(?:\\]\\]>)?</title>", Pattern.DOTALL)
    private val ENCLOSURE_PATTERN = Pattern.compile("<enclosure[^>]+url=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE)

    suspend fun searchEpisodes(query: String, limit: Int = 12): List<Track> = withContext(Dispatchers.IO) {
        val q = query.trim().ifBlank { "music history" }
        val searchUrl = "https://itunes.apple.com/search?term=${URLEncoder.encode(q, "UTF-8")}&media=podcast&entity=podcast&limit=4"
        val feeds = runCatching {
            val req = Request.Builder().url(searchUrl).header("User-Agent", "SurByte/3.5").build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use emptyList<Triple<String, String, String?>>()
                val arr = JSONObject(res.body?.string().orEmpty()).optJSONArray("results") ?: JSONArray()
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val feedUrl = o.optString("feedUrl").trim()
                    if (!feedUrl.startsWith("https://")) return@mapNotNull null
                    Triple(
                        feedUrl,
                        o.optString("collectionName").trim().ifBlank { "Podcast" },
                        o.optString("artworkUrl600").takeIf { it.isNotBlank() },
                    )
                }
            }
        }.getOrDefault(emptyList())

        val out = ArrayList<Track>()
        for ((feedUrl, showName, art) in feeds) {
            if (out.size >= limit) break
            runCatching {
                val req = Request.Builder().url(feedUrl).header("User-Agent", "SurByte/3.5").build()
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@use
                    val xml = res.body?.string().orEmpty().take(250_000)
                    val m = ITEM_PATTERN.matcher(xml)
                    var count = 0
                    while (m.find() && count < 3 && out.size < limit) {
                        val itemXml = m.group(1) ?: continue
                        val encM = ENCLOSURE_PATTERN.matcher(itemXml)
                        if (!encM.find()) continue
                        val audioUrl = encM.group(1)?.trim().orEmpty()
                        if (!audioUrl.startsWith("https://")) continue
                        val titleM = TITLE_PATTERN.matcher(itemXml)
                        val epTitle = if (titleM.find()) titleM.group(1)?.trim().orEmpty() else "Episode"
                        val (accent, secondary) = AppCatalog.paletteFor("pod-$epTitle-$showName")
                        out.add(
                            Track(
                                id = "pod_${audioUrl.hashCode()}",
                                title = epTitle.ifBlank { showName },
                                artist = showName,
                                genre = "Podcast",
                                durationSec = 0,
                                artworkUrl = art,
                                streamUrl = audioUrl,
                                sourceId = "podcast",
                                accentHex = accent,
                                secondaryHex = secondary,
                            )
                        )
                        count++
                    }
                }
            }
        }
        out
    }
}
