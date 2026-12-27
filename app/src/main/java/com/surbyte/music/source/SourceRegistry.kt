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
    val jamendoSource = JamendoMusicSource()
    val audiusSource = AudiusMusicSource()
    val plannedSlots: List<MusicSource> = PlannedProviders.ALL

    val activeSources: List<MusicSource> = listOf(localSource, jamendoSource, audiusSource)
    val allSources: List<MusicSource> = activeSources + plannedSlots

    suspend fun searchAll(
        settings: AppSettings,
        query: String,
        limitPerSource: Int = 30,
        offset: Int = 0,
    ): List<Track> = coroutineScope {
        val enabled = activeSources.filter { it.isEnabled(settings) && it.isConfigured(settings) }
        val results = enabled.map { src ->
            async {
                runCatching { src.search(settings, query, limitPerSource, offset) }
                    .getOrDefault(emptyList())
            }
        }.awaitAll().flatten()

        // Deduplicate cleanly by ID
        val seen = HashSet<String>()
        results.filter { seen.add(it.id) }
    }

    suspend fun getTrendingAll(
        settings: AppSettings,
        genre: String = "All",
        limitPerSource: Int = 30,
        time: String = "week",
    ): List<Track> = coroutineScope {
        val online = listOf(jamendoSource, audiusSource)
            .filter { it.isEnabled(settings) && it.isConfigured(settings) }
        val lists = online.map { src ->
            async {
                runCatching { src.getTrending(settings, genre, limitPerSource, time) }
                    .getOrDefault(emptyList())
            }
        }.awaitAll()

        // Interleave results smoothly so both Jamendo & Audius shine in discovery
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
