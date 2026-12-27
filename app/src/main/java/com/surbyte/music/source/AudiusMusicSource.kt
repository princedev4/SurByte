package com.surbyte.music.source

import com.surbyte.music.data.AudiusApi
import com.surbyte.music.model.AppSettings
import com.surbyte.music.model.Track

/**
 * Clean MusicSource adapter wrapping SurByte's Audius Public API client.
 */
class AudiusMusicSource : MusicSource {
    override val id: String = "audius"
    override val displayName: String = "Audius (Open Streaming)"
    override val description: String = "Free public streaming catalog • No API key required"
    override val kind: SourceKind = SourceKind.OPEN_CATALOG

    override fun isEnabled(settings: AppSettings): Boolean = settings.audiusSourceEnabled
    override fun isConfigured(settings: AppSettings): Boolean = true

    override suspend fun getTrending(
        settings: AppSettings,
        genre: String,
        limit: Int,
        time: String,
    ): List<Track> = if (isEnabled(settings)) AudiusApi.getTrending(genre, limit, time) else emptyList()

    override suspend fun search(
        settings: AppSettings,
        query: String,
        limit: Int,
        offset: Int,
    ): List<Track> = if (isEnabled(settings)) AudiusApi.search(query, limit, offset) else emptyList()

    override suspend fun healthCheck(settings: AppSettings): SourceHealth {
        if (!isEnabled(settings)) {
            return SourceHealth(id, displayName, kind, SourceHealthState.DISABLED, "Disabled in settings")
        }
        val t0 = System.currentTimeMillis()
        return runCatching {
            val sample = AudiusApi.getTrending("All", 1, "week")
            val ms = System.currentTimeMillis() - t0
            if (sample.isNotEmpty()) {
                SourceHealth(id, displayName, kind, SourceHealthState.READY, "Connected • Public API OK", ms)
            } else {
                SourceHealth(id, displayName, kind, SourceHealthState.ERROR, "Empty response", ms)
            }
        }.getOrElse { e ->
            SourceHealth(id, displayName, kind, SourceHealthState.ERROR, e.message ?: "Unreachable")
        }
    }
}
