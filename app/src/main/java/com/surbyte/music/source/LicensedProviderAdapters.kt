package com.surbyte.music.source

import com.surbyte.music.model.AppSettings

/**
 * Clean, documented pluggable slot for future authorized/licensed providers
 * (e.g. Self-Hosted Navidrome/Subsonic/Jellyfin or Official Commercial Music SDKs).
 *
 * No unauthorized scraping, ad-bypassing, or fake streams are implemented here.
 * Adding a new partner later only requires implementing [MusicSource] and
 * registering it in [SourceRegistry].
 */
class PlannedProviderSlot(
    override val id: String,
    override val displayName: String,
    override val description: String,
    override val kind: SourceKind,
    private val setupMessage: String,
) : MusicSource {
    override fun isEnabled(settings: AppSettings): Boolean = false
    override fun isConfigured(settings: AppSettings): Boolean = false

    override suspend fun healthCheck(settings: AppSettings): SourceHealth = SourceHealth(
        sourceId = id,
        displayName = displayName,
        kind = kind,
        state = SourceHealthState.NEEDS_SETUP,
        message = setupMessage,
    )
}

object PlannedProviders {
    val ALL: List<MusicSource> = listOf(
        PlannedProviderSlot(
            id = "subsonic",
            displayName = "Subsonic / Navidrome / Jellyfin",
            description = "Stream your own personal lossless FLAC/MP3 server",
            kind = SourceKind.SELF_HOSTED,
            setupMessage = "Adapter slot ready • Add server URL & auth in next phase",
        ),
        PlannedProviderSlot(
            id = "licensed_commercial",
            displayName = "Licensed Commercial Provider Slot",
            description = "Plug in authorized commercial music API/SDK credentials",
            kind = SourceKind.LICENSED_COMMERCIAL,
            setupMessage = "Requires official partner licensing & API credentials",
        ),
    )
}
