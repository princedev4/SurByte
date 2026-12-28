package com.surbyte.music.model

import androidx.compose.ui.graphics.Color

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val folder: String = "",
    val genre: String = "",
    val durationSec: Int = 0,
    val artworkUrl: String? = null,
    val streamUrl: String,
    val sourceId: String = "audius",
    val externalUrl: String = "",
    val playCount: Long = 0L,
    val dateAddedSec: Long = 0L,
    val accentHex: Long = 0xFFFF334B,
    val secondaryHex: Long = 0xFF3E0F1D,
) {
    val accentColor: Color get() = Color(accentHex)
    val secondaryColor: Color get() = Color(secondaryHex)
    val sourceBadge: String get() = when (sourceId) {
        "local" -> "LOCAL"
        "jellyfin" -> "JELLYFIN"
        "subsonic" -> "SERVER"
        "custom" -> "PLUGIN"
        "itunes" -> "PREVIEW"
        "jamendo" -> "JAMENDO"
        "podcast" -> "PODCAST"
        "youtube" -> "YT VIDEO"
        else -> "HD"
    }
}

data class Playlist(
    val id: String,
    val name: String,
    val tracks: List<Track> = emptyList(),
)

data class LyricLine(
    val timeSec: Double,
    val text: String,
)

data class LyricsResult(
    val synced: List<LyricLine> = emptyList(),
    val plain: String? = null,
)

enum class EqPreset(
    val id: String,
    val label: String,
    val description: String,
    val bandsMb: List<Int>, // 5 relative bands in millibels (-1000..+1000)
) {
    FLAT("flat", "Flat", "Pure original studio sound", listOf(0, 0, 0, 0, 0)),
    BASS("bass", "Bass Boost", "Deep punchy sub-bass", listOf(650, 420, 0, -100, 50)),
    VOCAL("vocal", "Vocal", "Crisp vocals & lyrics clarity", listOf(-150, 120, 480, 380, 120)),
    ELECTRONIC("electronic", "Electronic", "V-shaped club energy", listOf(520, 260, -120, 280, 540)),
    PHONK("phonk", "Phonk", "Tight bass & crisp cowbell highs", listOf(720, 300, -100, 350, 480)),
    ACOUSTIC("acoustic", "Acoustic", "Warm mids & airy treble", listOf(240, 180, 120, 240, 360));

    companion object {
        fun fromId(id: String): EqPreset = entries.firstOrNull { it.id == id } ?: FLAT
    }
}

enum class AccentMode(val id: String, val label: String, val hex: Long) {
    DYNAMIC("dynamic", "Dynamic Art", 0xFFFF334B),
    BLUE("blue", "Liquid Blue", 0xFF3B82F6),
    RED("red", "SurByte Red", 0xFFFF334B),
    CORAL("coral", "Coral", 0xFFFF5E7E),
    VIOLET("violet", "Violet", 0xFF9B7CFF),
    CYAN("cyan", "Cyan", 0xFF38BDF8),
    EMERALD("emerald", "Emerald", 0xFF34D399);

    companion object {
        fun fromId(id: String): AccentMode = entries.firstOrNull { it.id == id } ?: DYNAMIC
    }
}

enum class ThemeMode(val id: String, val label: String) {
    DARK("dark", "Dark"),
    LIGHT("light", "Light"),
    SYSTEM("system", "System");

    companion object {
        fun fromId(id: String): ThemeMode = entries.firstOrNull { it.id == id } ?: DARK
    }
}

enum class RepeatMode { OFF, ALL, ONE }

enum class AppTab(val label: String) {
    HOME("Home"),
    EXPLORE("Explore"),
    SEARCH("Search"),
    LIBRARY("Library"),
}

data class AppSettings(
    val themeMode: String = ThemeMode.DARK.id,
    val accentMode: String = AccentMode.DYNAMIC.id,
    val amoledBlack: Boolean = false,
    val compactRows: Boolean = false,
    val eqPreset: String = EqPreset.FLAT.id,
    val eqEnabled: Boolean = false,
    val bassBoostStrength: Int = 0,     // 0..1000
    val virtualizerStrength: Int = 0,   // 0..1000
    val reverbPreset: Int = 0,          // 0=None, 1=SmallRoom..6=Plate
    val skipSilence: Boolean = false,
    val crossfadeSeconds: Int = 0,      // 0..12
    val playbackSpeed: Float = 1.0f,
    val showVisualizer: Boolean = true,
    val autoFetchLyrics: Boolean = true,
    val lyricsFontSize: String = "md",  // sm | md | lg
    val autoCheckUpdates: Boolean = true,
    val showStats: Boolean = true,
    val resumeOnLaunch: Boolean = true,
    val analyticsOptIn: Boolean = false,
    val defaultHomeGenre: String = "All",
    val listenBrainzToken: String = "",
    // Pluggable Music Source Architecture settings (Echo-style modular priority order)
    val sourcePriority: List<String> = DEFAULT_SOURCE_PRIORITY,
    val localSourceEnabled: Boolean = true,
    val jellyfinSourceEnabled: Boolean = false,
    val jellyfinServerUrl: String = "",
    val jellyfinApiKey: String = "",
    val jellyfinUserId: String = "",
    val customSourceEnabled: Boolean = false,
    val customSourceName: String = "My Catalog",
    val customSourceUrl: String = "",
    val itunesSourceEnabled: Boolean = false, // Full-length songs only by default (toggle on anytime for 30s previews)
    val audiusSourceEnabled: Boolean = true,
    val jamendoSourceEnabled: Boolean = true,
    val jamendoClientId: String = "",
    val subsonicSourceEnabled: Boolean = false,
    val subsonicServerUrl: String = "",
    val subsonicUsername: String = "",
    val subsonicPassword: String = "",
    val youtubeSourceEnabled: Boolean = true,
    val youtubeApiKey: String = "",
    val excludedFolders: Set<String> = emptySet(),
) {
    companion object {
        val DEFAULT_SOURCE_PRIORITY = listOf(
            "local",
            "jellyfin",
            "subsonic",
            "custom",
            "audius",
            "jamendo",
            "youtube",
            "itunes",
        )
    }
}

data class UpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val releaseNotes: String,
    val releaseUrl: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long,
    val hasUpdate: Boolean,
)

data class ReplayStats(
    val totalPlays: Int = 0,
    val topTrack: Track? = null,
    val topArtist: String = "",
    val topGenre: String = "",
    val playCounts: Map<String, Int> = emptyMap(),
)

data class HomeShelves(
    val trending: List<Track> = emptyList(),
    val bhojpuri: List<Track> = emptyList(),
    val phonk: List<Track> = emptyList(),
    val hindi: List<Track> = emptyList(),
    val oldHindi: List<Track> = emptyList(),
    val punjabi: List<Track> = emptyList(),
    val haryanvi: List<Track> = emptyList(),
    val south: List<Track> = emptyList(),
    val bhajan: List<Track> = emptyList(),
    val allTime: List<Track> = emptyList(),
)

data class MoodCard(
    val id: String,
    val label: String,
    val query: String,
    val startHex: Long,
    val endHex: Long,
)

object AppCatalog {
    val GENRES = listOf(
        "All", "Trending", "Bhojpuri", "Bollywood", "Hindi", "Old Hindi",
        "90s Hits", "Punjabi", "Haryanvi", "Phonk", "Brazilian Phonk",
        "South Indian", "Bhajan", "Party / DJ", "Podcasts", "All-Time Hits", "Hip-Hop/Rap",
        "Electronic", "Pop", "Lo-Fi", "Rock", "R&B/Soul", "Trap", "House",
        "Deep House", "Synthwave", "Workout", "Romantic",
        "Acoustic", "Indie", "Ambient", "Metal", "Jazz", "Classical", "Soundtrack"
    )

    val MOODS = listOf(
        MoodCard("bhojpuri", "Bhojpuri Hits", "bhojpuri", 0xFFDC2626, 0xFF9A3412),
        MoodCard("latest_hindi", "Latest Bollywood", "bollywood", 0xFFBE185D, 0xFF4C1D95),
        MoodCard("old_hindi", "Old Hindi Classics", "old hindi", 0xFF92400E, 0xFF451A03),
        MoodCard("90s_hindi", "90s Bollywood", "90s hindi", 0xFFB45309, 0xFF831843),
        MoodCard("punjabi", "Punjabi Hits", "punjabi", 0xFFC2410C, 0xFF7C2D12),
        MoodCard("haryanvi", "Haryanvi Beats", "haryanvi", 0xFF0F766E, 0xFF1E3A8A),
        MoodCard("phonk", "Phonk & Drift", "phonk drift", 0xFF7F1D1D, 0xFF1E1B4B),
        MoodCard("brphonk", "Brazilian Phonk", "brazilian phonk", 0xFF9D174D, 0xFF4C1D95),
        MoodCard("south", "South Indian Hits", "tamil telugu hit songs anirudh", 0xFF1D4ED8, 0xFF581C87),
        MoodCard("bhajan", "Bhajan & Devotional", "hindi bhajan devotional aarti", 0xFFEA580C, 0xFF78350F),
        MoodCard("lofi", "Chill & Lo-Fi", "hindi lofi chill", 0xFF1E3A8A, 0xFF312E81),
        MoodCard("gym", "Gym & Energy", "gym bass workout", 0xFF991B1B, 0xFF701A75),
        MoodCard("hiphop", "Hip-Hop & Trap", "indian hip hop rap trap", 0xFF3F3F46, 0xFF78350F),
        MoodCard("edm", "Party & DJ Mix", "bollywood dj remix party", 0xFF6D28D9, 0xFFBE185D),
        MoodCard("podcasts", "Podcasts & Shows", "podcasts", 0xFF0F766E, 0xFF312E81),
    )

    private val SWATCHES = listOf(
        0xFFFF4F79L to 0xFF54162EL,
        0xFF9B7CFFL to 0xFF28195CL,
        0xFF22D3EEL to 0xFF0E3A4AL,
        0xFFFF8A3DL to 0xFF4E2410L,
        0xFF34D399L to 0xFF0E3D31L,
        0xFFE056FDL to 0xFF3D154EL,
        0xFFF4B942L to 0xFF4A340BL,
        0xFF4F8CFFL to 0xFF122959L,
    )

    fun paletteFor(seed: String): Pair<Long, Long> {
        var hash = 0
        for (c in seed) {
            hash = 31 * hash + c.code
        }
        return SWATCHES[kotlin.math.abs(hash) % SWATCHES.size]
    }

    const val DEVELOPER_GITHUB = "https://github.com/princedev4"
    const val DEVELOPER_LINKEDIN = "https://www.linkedin.com/in/prince-kumar-7916383a1/"
    const val REPO_LATEST_RELEASE_API = "https://api.github.com/repos/princedev4/SurByte/releases/latest"
    const val RELEASES_PAGE = "https://github.com/princedev4/SurByte/releases/latest"
}
