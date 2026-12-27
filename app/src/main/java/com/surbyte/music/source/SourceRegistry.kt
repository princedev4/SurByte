package com.surbyte.music.source

import android.content.Context
import com.surbyte.music.model.AppSettings
import com.surbyte.music.model.Track
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * Central pluggable registry for all SurByte music sources.
 * Keeps UI, queue, lyrics, EQ, and Media3 playback fully independent from
 * individual provider APIs so adding new licensed sources later is zero-friction.
 */
class SourceRegistry(context: Context) {
    val localSource = LocalMusicSource(context)
    val itunesSource = ItunesCatalogSource()
    val audiusSource = AudiusMusicSource()
    val jamendoSource = JamendoMusicSource()
    val subsonicSource = SubsonicMusicSource()
    val youtubeSource = YouTubeOfficialSource()

    val activeSources: List<MusicSource> = listOf(
        localSource,
        itunesSource,
        audiusSource,
        jamendoSource,
        subsonicSource,
        youtubeSource,
    )
    val allSources: List<MusicSource> = activeSources

    suspend fun searchAll(
        settings: AppSettings,
        query: String,
        limitPerSource: Int = 25,
        offset: Int = 0,
    ): List<Track> = coroutineScope {
        val enabled = activeSources.filter { it.isEnabled(settings) && it.isConfigured(settings) }
        val ordered = enabled.sortedBy { src ->
            when (src.id) {
                "local" -> 0
                "subsonic" -> 1
                "audius" -> 2
                "jamendo" -> 3
                "youtube" -> 4
                "itunes" -> 5 // 30s previews appear after full-length sources!
                else -> 6
            }
        }
        val lists = ordered.map { src ->
            async {
                runCatching { src.search(settings, query, limitPerSource, offset) }
                    .getOrDefault(emptyList())
            }
        }.awaitAll()

        // Interleave across sources so global catalog, Audius, Local, Server & YT all surface up top
        val out = ArrayList<Track>()
        val seen = HashSet<String>()
        val maxSize = lists.maxOfOrNull { it.size } ?: 0
        for (i in 0 until maxSize) {
            for (list in lists) {
                val t = list.getOrNull(i) ?: continue
                if (seen.add(t.id)) out.add(t)
            }
        }
        out
    }

    suspend fun getTrendingAll(
        settings: AppSettings,
        genre: String = "All",
        limitPerSource: Int = 25,
        time: String = "week",
    ): List<Track> = coroutineScope {
        val onlineAudio = listOf(subsonicSource, audiusSource, jamendoSource, itunesSource)
            .filter { it.isEnabled(settings) && it.isConfigured(settings) }
        val lists = onlineAudio.map { src ->
            async {
                runCatching { src.getTrending(settings, genre, limitPerSource, time) }
                    .getOrDefault(emptyList())
            }
        }.awaitAll()

        val out = ArrayList<Track>()
        val seen = HashSet<String>()
        val maxSize = lists.maxOfOrNull { it.size } ?: 0
        for (i in 0 until maxSize) {
            for (list in lists) {
                val t = list.getOrNull(i) ?: continue
                if (seen.add(t.id)) out.add(t)
            }
        }
        out
    }

    suspend fun runHealthChecks(settings: AppSettings): List<SourceHealth> = coroutineScope {
        allSources.map { src ->
            async { src.healthCheck(settings) }
        }.awaitAll()
    }
}
