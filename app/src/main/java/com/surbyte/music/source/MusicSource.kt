package com.surbyte.music.source

import com.surbyte.music.model.AppSettings
import com.surbyte.music.model.Track

/**
 * Classifies every pluggable provider registered in SurByte.
 */
enum class SourceKind(val label: String) {
    LOCAL("On-Device Library"),
    OPEN_CATALOG("Open / Creative Commons"),
    SELF_HOSTED("Self-Hosted Server"),
    LICENSED_COMMERCIAL("Licensed Commercial Partner"),
}

enum class SourceHealthState {
    READY,
    NEEDS_SETUP,
    DISABLED,
    ERROR,
}

data class SourceHealth(
    val sourceId: String,
    val displayName: String,
    val kind: SourceKind,
    val state: SourceHealthState,
    val message: String,
    val latencyMs: Long? = null,
)

/**
 * Core pluggable music source contract for SurByte.
 * Every audio provider — Local MediaStore, Jamendo, Audius, or future licensed
 * commercial providers — implements this exact contract so playback (Media3),
 * queue management, lyrics, EQ, and UI stay 100% decoupled from provider APIs.
 */
interface MusicSource {
    val id: String
    val displayName: String
    val description: String
    val kind: SourceKind

    fun isEnabled(settings: AppSettings): Boolean
    fun isConfigured(settings: AppSettings): Boolean

    suspend fun getTrending(
        settings: AppSettings,
        genre: String = "All",
        limit: Int = 30,
        time: String = "week",
    ): List<Track> = emptyList()

    suspend fun search(
        settings: AppSettings,
        query: String,
        limit: Int = 30,
        offset: Int = 0,
    ): List<Track> = emptyList()

    suspend fun healthCheck(settings: AppSettings): SourceHealth
}
