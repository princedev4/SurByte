package com.surbyte.music.data

import com.surbyte.music.model.LyricLine
import com.surbyte.music.model.LyricsResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

object LyricsApi {
    private const val BASE = "https://lrclib.net/api"
    private val TIMESTAMP_PATTERN = Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?]")
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private fun clean(s: String): String =
        s.replace(Regex("\\(.*?(official|audio|video|remix|prod\\.?|feat\\.?|ft\\.?).*?\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\[.*?]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun parseLrc(lrc: String): List<LyricLine> {
        val lines = ArrayList<LyricLine>()
        for (raw in lrc.lineSequence()) {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) continue
            val matcher = TIMESTAMP_PATTERN.matcher(trimmed)
            val times = ArrayList<Double>()
            while (matcher.find()) {
                val mins = matcher.group(1)?.toIntOrNull() ?: 0
                val secs = matcher.group(2)?.toIntOrNull() ?: 0
                val fracStr = matcher.group(3) ?: "0"
                val frac = fracStr.toDouble() / Math.pow(10.0, fracStr.length.toDouble())
                times.add(mins * 60.0 + secs + frac)
            }
            if (times.isEmpty()) continue
            val text = TIMESTAMP_PATTERN.matcher(trimmed).replaceAll("").trim().ifEmpty { "♪" }
            for (t in times) lines.add(LyricLine(t, text))
        }
        return lines.sortedBy { it.timeSec }
    }

    suspend fun fetch(title: String, artist: String, durationSec: Int): LyricsResult =
        withContext(Dispatchers.IO) {
            val cTitle = clean(title)
            val cArtist = clean(artist)
            try {
                if (cTitle.isNotEmpty() && cArtist.isNotEmpty()) {
                    val dur = if (durationSec > 0) "&duration=$durationSec" else ""
                    val url = "$BASE/get?track_name=${URLEncoder.encode(cTitle, "UTF-8")}&artist_name=${URLEncoder.encode(cArtist, "UTF-8")}$dur"
                    val req = Request.Builder().url(url).header("User-Agent", "SurByte/2.0").build()
                    client.newCall(req).execute().use { res ->
                        if (res.isSuccessful) {
                            val obj = JSONObject(res.body?.string().orEmpty())
                            val synced = obj.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
                            val plain = obj.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
                            if (synced != null || plain != null) {
                                return@withContext LyricsResult(
                                    synced = synced?.let { parseLrc(it) } ?: emptyList(),
                                    plain = plain,
                                )
                            }
                        }
                    }
                }

                val q = listOf(cTitle, cArtist).filter { it.isNotEmpty() }.joinToString(" ")
                if (q.isNotEmpty()) {
                    val req = Request.Builder()
                        .url("$BASE/search?q=${URLEncoder.encode(q, "UTF-8")}")
                        .header("User-Agent", "SurByte/2.0")
                        .build()
                    client.newCall(req).execute().use { res ->
                        if (res.isSuccessful) {
                            val arr = JSONArray(res.body?.string().orEmpty())
                            var fallbackPlain: String? = null
                            for (i in 0 until arr.length()) {
                                val obj = arr.optJSONObject(i) ?: continue
                                val synced = obj.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
                                val plain = obj.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
                                if (synced != null) {
                                    return@withContext LyricsResult(parseLrc(synced), plain)
                                }
                                if (fallbackPlain == null && plain != null) fallbackPlain = plain
                            }
                            if (fallbackPlain != null) {
                                return@withContext LyricsResult(emptyList(), fallbackPlain)
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
            LyricsResult()
        }
}
