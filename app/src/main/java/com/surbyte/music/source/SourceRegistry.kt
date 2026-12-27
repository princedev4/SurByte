package com.surbyte.music.source

import android.content.Context
import com.surbyte.music.model.AppSettings
import com.surbyte.music.model.Track
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * Echo-inspired central pluggable Extension / Source Registry for SurByte.
 * Respects user-configured [AppSettings.sourcePriority] across Home, Explore & Search
 * while keeping UI, queue, lyrics, EQ, and Media3 playback 100% decoupled from provider APIs.
 */
class SourceRegistry(context: Context) {
    val localSource = LocalMusicSource(context)
    val jellyfinSource = JellyfinMusicSource()
    val subsonicSource = SubsonicMusicSource()
    val customSource = CustomCatalogSource()
    val audiusSource = AudiusMusicSource()
    val jamendoSource = JamendoMusicSource()
    val youtubeSource = YouTubeOfficialSource()
    val itunesSource = ItunesCatalogSource()

    val activeSources: List<MusicSource> = listOf(
        localSource,
        jellyfinSource,
        subsonicSource,
        customSource,
        audiusSource,
        jamendoSource,
        youtubeSource,
        itunesSource,
    )
    val allSources: List<MusicSource> = activeSources

    fun orderedSources(settings: AppSettings): List<MusicSource> {
        val orderMap = settings.sourcePriority.withIndex().associate { it.value to it.index }
        return activeSources.sortedBy { orderMap[it.id] ?: 99 }
    }

    suspend fun searchAll(
        settings: AppSettings,
        query: String,
        limitPerSource: Int = 25,
        offset: Int = 0,
    ): List<Track> = coroutineScope {
        val enabled = orderedSources(settings).filter { it.isEnabled(settings) && it.isConfigured(settings) }
        val lists = enabled.map { src ->
            async {
                runCatching { src.search(settings, query, limitPerSource, offset) }
                    .getOrDefault(emptyList())
            }
        }.awaitAll()

        // Interleave strictly following user's Echo-style priority order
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
        val audioIds = setOf("jellyfin", "subsonic", "custom", "audius", "jamendo", "itunes")
        val onlineAudio = orderedSources(settings)
            .filter { it.id in audioIds && it.isEnabled(settings) && it.isConfigured(settings) }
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
        orderedSources(settings).map { src ->
            async { src.healthCheck(settings) }
        }.awaitAll()
    }
}
