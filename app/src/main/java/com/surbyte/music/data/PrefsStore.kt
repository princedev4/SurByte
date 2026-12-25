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
        .put("genre", t.genre)
        .put("durationSec", t.durationSec)
        .put("artworkUrl", t.artworkUrl ?: "")
        .put("streamUrl", t.streamUrl)
        .put("playCount", t.playCount)
        .put("accentHex", t.accentHex)
        .put("secondaryHex", t.secondaryHex)

    private fun jsonToTrack(o: JSONObject): Track = Track(
        id = o.optString("id"),
        title = o.optString("title"),
        artist = o.optString("artist"),
        genre = o.optString("genre"),
        durationSec = o.optInt("durationSec", 0),
        artworkUrl = o.optString("artworkUrl").takeIf { it.isNotBlank() },
        streamUrl = o.optString("streamUrl"),
        playCount = o.optLong("playCount", 0L),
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
            accentMode = o.optString("accentMode", "dynamic"),
            amoledBlack = o.optBoolean("amoledBlack", false),
            compactRows = o.optBoolean("compactRows", false),
            eqPreset = o.optString("eqPreset", "flat"),
            eqEnabled = o.optBoolean("eqEnabled", false),
            bassBoostStrength = o.optInt("bassBoostStrength", 0),
            virtualizerStrength = o.optInt("virtualizerStrength", 0),
            skipSilence = o.optBoolean("skipSilence", false),
            crossfadeSeconds = o.optInt("crossfadeSeconds", 0),
            playbackSpeed = o.optDouble("playbackSpeed", 1.0).toFloat(),
            autoFetchLyrics = o.optBoolean("autoFetchLyrics", true),
            lyricsFontSize = o.optString("lyricsFontSize", "md"),
            autoCheckUpdates = o.optBoolean("autoCheckUpdates", true),
            showStats = o.optBoolean("showStats", true),
            defaultHomeGenre = o.optString("defaultHomeGenre", "All"),
            listenBrainzToken = o.optString("listenBrainzToken", ""),
        )
    }.getOrDefault(AppSettings())

    fun saveSettings(s: AppSettings) {
        val o = JSONObject()
            .put("accentMode", s.accentMode)
            .put("amoledBlack", s.amoledBlack)
            .put("compactRows", s.compactRows)
            .put("eqPreset", s.eqPreset)
            .put("eqEnabled", s.eqEnabled)
            .put("bassBoostStrength", s.bassBoostStrength)
            .put("virtualizerStrength", s.virtualizerStrength)
            .put("skipSilence", s.skipSilence)
            .put("crossfadeSeconds", s.crossfadeSeconds)
            .put("playbackSpeed", s.playbackSpeed.toDouble())
            .put("autoFetchLyrics", s.autoFetchLyrics)
            .put("lyricsFontSize", s.lyricsFontSize)
            .put("autoCheckUpdates", s.autoCheckUpdates)
            .put("showStats", s.showStats)
            .put("defaultHomeGenre", s.defaultHomeGenre)
            .put("listenBrainzToken", s.listenBrainzToken)
        prefs.edit().putString("settings", o.toString()).apply()
    }
}
