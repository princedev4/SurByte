package com.surbyte.music.data

import android.content.Context
import com.surbyte.music.model.AppSettings
import com.surbyte.music.model.Playlist
import com.surbyte.music.model.Track
import org.json.JSONArray
import org.json.JSONObject

class PrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("surbyte_store", Context.MODE_PRIVATE)

    private fun trackToJson(t: Track): JSONObject = JSONObject()
        .put("id", t.id)
        .put("title", t.title)
        .put("artist", t.artist)
        .put("album", t.album)
        .put("folder", t.folder)
        .put("genre", t.genre)
        .put("durationSec", t.durationSec)
        .put("artworkUrl", t.artworkUrl ?: "")
        .put("streamUrl", t.streamUrl)
        .put("sourceId", t.sourceId)
        .put("externalUrl", t.externalUrl)
        .put("playCount", t.playCount)
        .put("dateAddedSec", t.dateAddedSec)
        .put("accentHex", t.accentHex)
        .put("secondaryHex", t.secondaryHex)

    private fun jsonToTrack(o: JSONObject): Track = Track(
        id = o.optString("id"),
        title = o.optString("title"),
        artist = o.optString("artist"),
        album = o.optString("album"),
        folder = o.optString("folder"),
        genre = o.optString("genre"),
        durationSec = o.optInt("durationSec", 0),
        artworkUrl = o.optString("artworkUrl").takeIf { it.isNotBlank() },
        streamUrl = o.optString("streamUrl"),
        sourceId = o.optString("sourceId", "audius"),
        externalUrl = o.optString("externalUrl"),
        playCount = o.optLong("playCount", 0L),
        dateAddedSec = o.optLong("dateAddedSec", 0L),
        accentHex = o.optLong("accentHex", 0xFFFF334B),
        secondaryHex = o.optLong("secondaryHex", 0xFF3E0F1D),
    )

    private fun saveTracks(key: String, list: List<Track>) {
        val arr = JSONArray()
        list.take(80).forEach { arr.put(trackToJson(it)) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun loadTracks(key: String): List<Track> = runCatching {
        val raw = prefs.getString(key, null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::jsonToTrack) }
    }.getOrDefault(emptyList())

    fun loadFavorites(): List<Track> = loadTracks("favorites")
    fun saveFavorites(list: List<Track>) = saveTracks("favorites", list)

    fun loadHistory(): List<Track> = loadTracks("history")
    fun saveHistory(list: List<Track>) = saveTracks("history", list.take(40))

    fun loadRecentSearches(): List<String> = runCatching {
        val raw = prefs.getString("searches", null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
    }.getOrDefault(emptyList())

    fun saveRecentSearches(terms: List<String>) {
        val arr = JSONArray()
        terms.take(12).forEach { arr.put(it) }
        prefs.edit().putString("searches", arr.toString()).apply()
    }

    fun loadPlaylists(): List<Playlist> = runCatching {
        val raw = prefs.getString("playlists", null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val tArr = o.optJSONArray("tracks") ?: JSONArray()
            val tracks = (0 until tArr.length()).mapNotNull { tArr.optJSONObject(it)?.let(::jsonToTrack) }
            Playlist(o.optString("id"), o.optString("name"), tracks)
        }
    }.getOrDefault(emptyList())

    fun savePlaylists(playlists: List<Playlist>) {
        val arr = JSONArray()
        playlists.forEach { pl ->
            val tArr = JSONArray()
            pl.tracks.forEach { tArr.put(trackToJson(it)) }
            arr.put(JSONObject().put("id", pl.id).put("name", pl.name).put("tracks", tArr))
        }
        prefs.edit().putString("playlists", arr.toString()).apply()
    }

    fun loadSettings(): AppSettings = runCatching {
        val raw = prefs.getString("settings", null) ?: return AppSettings()
        val o = JSONObject(raw)
        AppSettings(
            themeMode = o.optString("themeMode", "dark"),
            accentMode = o.optString("accentMode", "dynamic"),
            amoledBlack = o.optBoolean("amoledBlack", false),
            compactRows = o.optBoolean("compactRows", false),
            eqPreset = o.optString("eqPreset", "flat"),
            eqEnabled = o.optBoolean("eqEnabled", false),
            bassBoostStrength = o.optInt("bassBoostStrength", 0),
            virtualizerStrength = o.optInt("virtualizerStrength", 0),
            reverbPreset = o.optInt("reverbPreset", 0),
            skipSilence = o.optBoolean("skipSilence", false),
            crossfadeSeconds = o.optInt("crossfadeSeconds", 0),
            playbackSpeed = o.optDouble("playbackSpeed", 1.0).toFloat(),
            showVisualizer = o.optBoolean("showVisualizer", true),
            autoFetchLyrics = o.optBoolean("autoFetchLyrics", true),
            lyricsFontSize = o.optString("lyricsFontSize", "md"),
            autoCheckUpdates = o.optBoolean("autoCheckUpdates", true),
            showStats = o.optBoolean("showStats", true),
            resumeOnLaunch = o.optBoolean("resumeOnLaunch", true),
            analyticsOptIn = o.optBoolean("analyticsOptIn", false),
            defaultHomeGenre = o.optString("defaultHomeGenre", "All"),
            listenBrainzToken = o.optString("listenBrainzToken", ""),
            sourcePriority = o.optJSONArray("sourcePriority")?.let { arr ->
                val saved = (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
                (saved + AppSettings.DEFAULT_SOURCE_PRIORITY).distinct()
            } ?: AppSettings.DEFAULT_SOURCE_PRIORITY,
            localSourceEnabled = o.optBoolean("localSourceEnabled", true),
            jellyfinSourceEnabled = o.optBoolean("jellyfinSourceEnabled", false),
            jellyfinServerUrl = o.optString("jellyfinServerUrl", ""),
            jellyfinApiKey = o.optString("jellyfinApiKey", ""),
            jellyfinUserId = o.optString("jellyfinUserId", ""),
            customSourceEnabled = o.optBoolean("customSourceEnabled", false),
            customSourceName = o.optString("customSourceName", "My Catalog"),
            customSourceUrl = o.optString("customSourceUrl", ""),
            itunesSourceEnabled = o.optBoolean("itunesPreviewsEnabled_v26", false),
            audiusSourceEnabled = o.optBoolean("audiusSourceEnabled", true),
            jamendoSourceEnabled = o.optBoolean("jamendoSourceEnabled", true),
            jamendoClientId = o.optString("jamendoClientId", ""),
            subsonicSourceEnabled = o.optBoolean("subsonicSourceEnabled", false),
            subsonicServerUrl = o.optString("subsonicServerUrl", ""),
            subsonicUsername = o.optString("subsonicUsername", ""),
            subsonicPassword = o.optString("subsonicPassword", ""),
            youtubeSourceEnabled = o.optBoolean("youtubeSourceEnabled", true),
            youtubeApiKey = o.optString("youtubeApiKey", ""),
            excludedFolders = o.optJSONArray("excludedFolders")?.let { arr ->
                (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }.toSet()
            } ?: emptySet(),
        )
    }.getOrDefault(AppSettings())

    fun saveSettings(s: AppSettings) {
        val excl = JSONArray()
        s.excludedFolders.forEach { excl.put(it) }
        val prioArr = JSONArray()
        s.sourcePriority.forEach { prioArr.put(it) }
        val o = JSONObject()
            .put("sourcePriority", prioArr)
            .put("themeMode", s.themeMode)
            .put("accentMode", s.accentMode)
            .put("amoledBlack", s.amoledBlack)
            .put("compactRows", s.compactRows)
            .put("eqPreset", s.eqPreset)
            .put("eqEnabled", s.eqEnabled)
            .put("bassBoostStrength", s.bassBoostStrength)
            .put("virtualizerStrength", s.virtualizerStrength)
            .put("reverbPreset", s.reverbPreset)
            .put("skipSilence", s.skipSilence)
            .put("crossfadeSeconds", s.crossfadeSeconds)
            .put("playbackSpeed", s.playbackSpeed.toDouble())
            .put("showVisualizer", s.showVisualizer)
            .put("autoFetchLyrics", s.autoFetchLyrics)
            .put("lyricsFontSize", s.lyricsFontSize)
            .put("autoCheckUpdates", s.autoCheckUpdates)
            .put("showStats", s.showStats)
            .put("resumeOnLaunch", s.resumeOnLaunch)
            .put("analyticsOptIn", s.analyticsOptIn)
            .put("defaultHomeGenre", s.defaultHomeGenre)
            .put("listenBrainzToken", s.listenBrainzToken)
            .put("localSourceEnabled", s.localSourceEnabled)
            .put("jellyfinSourceEnabled", s.jellyfinSourceEnabled)
            .put("jellyfinServerUrl", s.jellyfinServerUrl)
            .put("jellyfinApiKey", s.jellyfinApiKey)
            .put("jellyfinUserId", s.jellyfinUserId)
            .put("customSourceEnabled", s.customSourceEnabled)
            .put("customSourceName", s.customSourceName)
            .put("customSourceUrl", s.customSourceUrl)
            .put("itunesPreviewsEnabled_v26", s.itunesSourceEnabled)
            .put("audiusSourceEnabled", s.audiusSourceEnabled)
            .put("jamendoSourceEnabled", s.jamendoSourceEnabled)
            .put("jamendoClientId", s.jamendoClientId)
            .put("subsonicSourceEnabled", s.subsonicSourceEnabled)
            .put("subsonicServerUrl", s.subsonicServerUrl)
            .put("subsonicUsername", s.subsonicUsername)
            .put("subsonicPassword", s.subsonicPassword)
            .put("youtubeSourceEnabled", s.youtubeSourceEnabled)
            .put("youtubeApiKey", s.youtubeApiKey)
            .put("excludedFolders", excl)
        prefs.edit().putString("settings", o.toString()).apply()
    }

    // Persistent playback queue & last position (Resume on app launch)
    fun saveLastQueue(queue: List<Track>, index: Int, positionMs: Long) {
        saveTracks("last_queue", queue.take(60))
        prefs.edit()
            .putInt("last_index", index)
            .putLong("last_pos_ms", positionMs.coerceAtLeast(0L))
            .apply()
    }

    fun loadLastQueue(): Triple<List<Track>, Int, Long> =
        Triple(
            loadTracks("last_queue"),
            prefs.getInt("last_index", -1),
            prefs.getLong("last_pos_ms", 0L),
        )

    // Play counts for Most Played & SurByte Replay
    fun savePlayCounts(counts: Map<String, Int>) {
        val o = JSONObject()
        counts.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString("play_counts", o.toString()).apply()
    }

    fun loadPlayCounts(): Map<String, Int> = runCatching {
        val raw = prefs.getString("play_counts", null) ?: return emptyMap()
        val o = JSONObject(raw)
        val map = LinkedHashMap<String, Int>()
        o.keys().forEach { k -> map[k] = o.optInt(k, 0) }
        map
    }.getOrDefault(emptyMap())

    fun saveHomeTrendingCache(list: List<Track>) = saveTracks("home_trending_cache", list.take(40))
    fun loadHomeTrendingCache(): List<Track> = loadTracks("home_trending_cache")

    // JSON Backup & Restore for playlists, favorites & settings
    fun exportBackupJson(): String = JSONObject()
        .put("version", 1)
        .put("favorites", prefs.getString("favorites", "[]"))
        .put("playlists", prefs.getString("playlists", "[]"))
        .put("settings", prefs.getString("settings", "{}"))
        .put("play_counts", prefs.getString("play_counts", "{}"))
        .toString(2)

    fun importBackupJson(json: String): Boolean = runCatching {
        val o = JSONObject(json)
        val editor = prefs.edit()
        if (o.has("favorites")) editor.putString("favorites", o.getString("favorites"))
        if (o.has("playlists")) editor.putString("playlists", o.getString("playlists"))
        if (o.has("settings")) editor.putString("settings", o.getString("settings"))
        if (o.has("play_counts")) editor.putString("play_counts", o.getString("play_counts"))
        editor.apply()
        true
    }.getOrDefault(false)
}
