package com.surbyte.music.data

import android.content.Context
import com.surbyte.music.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class DownloadStatus {
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
}

data class DownloadEntry(
    val track: Track,
    val localPath: String,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.DOWNLOADING,
    val error: String? = null,
) {
    val progress: Float
        get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

/**
 * Legal offline download manager for SurByte.
 * Strictly permits downloads ONLY from open-license or user-owned sources
 * (Audius, Jamendo, Subsonic, Jellyfin, Custom JSON). Blocks DRM/restricted
 * sources (YouTube, iTunes 30s previews).
 */
class DownloadManager(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val allowedSources = setOf("audius", "jamendo", "subsonic", "jellyfin", "custom")
    private val prefs = context.getSharedPreferences("surbyte_downloads", Context.MODE_PRIVATE)
    private val downloadDir: File by lazy {
        File(context.getExternalFilesDir(null) ?: context.filesDir, "offline_tracks").apply { mkdirs() }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val _downloads = MutableStateFlow<Map<String, DownloadEntry>>(emptyMap())
    val downloads: StateFlow<Map<String, DownloadEntry>> = _downloads.asStateFlow()

    init {
        loadSaved()
    }

    fun isDownloadAllowed(track: Track): Boolean = track.sourceId in allowedSources && track.streamUrl.startsWith("http")

    fun offlineTrackFor(trackId: String): Track? {
        val entry = _downloads.value[trackId] ?: return null
        if (entry.status != DownloadStatus.COMPLETED) return null
        val file = File(entry.localPath)
        if (!file.exists() || file.length() < 1024L) return null
        return entry.track.copy(streamUrl = file.toURI().toString(), sourceId = "local")
    }

    fun totalStorageBytes(): Long =
        downloadDir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L

    fun startDownload(track: Track) {
        if (!isDownloadAllowed(track)) return
        activeJobs[track.id]?.cancel()

        val safeName = track.id.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".mp3"
        val destFile = File(downloadDir, safeName)

        val initial = DownloadEntry(
            track = track,
            localPath = destFile.absolutePath,
            bytesDownloaded = if (destFile.exists()) destFile.length() else 0L,
            status = DownloadStatus.DOWNLOADING,
        )
        _downloads.update { it + (track.id to initial) }
        persist()

        val job = scope.launch(Dispatchers.IO) {
            runCatching {
                val existingLen = if (destFile.exists()) destFile.length() else 0L
                val reqBuilder = Request.Builder()
                    .url(track.streamUrl)
                    .header("User-Agent", "SurByte/3.2")
                if (existingLen > 0L) {
                    reqBuilder.header("Range", "bytes=$existingLen-")
                }
                client.newCall(reqBuilder.build()).execute().use { res ->
                    if (!res.isSuccessful && res.code != 206) {
                        throw RuntimeException("HTTP ${res.code}")
                    }
                    val append = res.code == 206 && existingLen > 0L
                    val body = res.body ?: throw RuntimeException("Empty stream")
                    val contentLen = body.contentLength()
                    val total = if (contentLen > 0L) (if (append) existingLen + contentLen else contentLen) else 0L
                    var downloaded = if (append) existingLen else 0L

                    val buf = ByteArray(16 * 1024)
                    body.byteStream().use { input ->
                        FileOutputStream(destFile, append).use { out ->
                            var lastUiAt = 0L
                            while (true) {
                                val read = input.read(buf)
                                if (read == -1) break
                                out.write(buf, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastUiAt > 250L) {
                                    lastUiAt = now
                                    _downloads.update { map ->
                                        val cur = map[track.id] ?: initial
                                        map + (track.id to cur.copy(bytesDownloaded = downloaded, totalBytes = total, status = DownloadStatus.DOWNLOADING, error = null))
                                    }
                                }
                            }
                        }
                    }

                    _downloads.update { map ->
                        map + (track.id to initial.copy(
                            bytesDownloaded = destFile.length(),
                            totalBytes = destFile.length(),
                            status = DownloadStatus.COMPLETED,
                            error = null,
                        ))
                    }
                    persist()
                }
            }.onFailure { e ->
                if (e is kotlinx.coroutines.CancellationException) return@onFailure
                _downloads.update { map ->
                    val cur = map[track.id] ?: initial
                    map + (track.id to cur.copy(status = DownloadStatus.FAILED, error = e.message ?: "Download failed"))
                }
                persist()
            }
        }
        activeJobs[track.id] = job
    }

    fun pauseDownload(trackId: String) {
        activeJobs.remove(trackId)?.cancel()
        _downloads.update { map ->
            val cur = map[trackId] ?: return@update map
            map + (trackId to cur.copy(status = DownloadStatus.PAUSED))
        }
        persist()
    }

    fun resumeDownload(trackId: String) {
        val entry = _downloads.value[trackId] ?: return
        startDownload(entry.track)
    }

    fun retryDownload(trackId: String) {
        val entry = _downloads.value[trackId] ?: return
        runCatching { File(entry.localPath).delete() }
        startDownload(entry.track)
    }

    fun deleteDownload(trackId: String) {
        activeJobs.remove(trackId)?.cancel()
        val entry = _downloads.value[trackId]
        if (entry != null) {
            runCatching { File(entry.localPath).delete() }
        }
        _downloads.update { it - trackId }
        persist()
    }

    private fun persist() {
        val arr = JSONArray()
        _downloads.value.values.forEach { d ->
            val t = d.track
            val tJson = JSONObject()
                .put("id", t.id)
                .put("title", t.title)
                .put("artist", t.artist)
                .put("album", t.album)
                .put("genre", t.genre)
                .put("durationSec", t.durationSec)
                .put("artworkUrl", t.artworkUrl ?: "")
                .put("streamUrl", t.streamUrl)
                .put("sourceId", t.sourceId)
                .put("accentHex", t.accentHex)
                .put("secondaryHex", t.secondaryHex)
            arr.put(
                JSONObject()
                    .put("track", tJson)
                    .put("localPath", d.localPath)
                    .put("bytesDownloaded", d.bytesDownloaded)
                    .put("totalBytes", d.totalBytes)
                    .put("status", d.status.name)
            )
        }
        prefs.edit().putString("entries", arr.toString()).apply()
    }

    private fun loadSaved() {
        runCatching {
            val raw = prefs.getString("entries", null) ?: return
            val arr = JSONArray(raw)
            val map = LinkedHashMap<String, DownloadEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val to = o.optJSONObject("track") ?: continue
                val t = Track(
                    id = to.optString("id"),
                    title = to.optString("title"),
                    artist = to.optString("artist"),
                    album = to.optString("album"),
                    genre = to.optString("genre"),
                    durationSec = to.optInt("durationSec", 0),
                    artworkUrl = to.optString("artworkUrl").takeIf { it.isNotBlank() },
                    streamUrl = to.optString("streamUrl"),
                    sourceId = to.optString("sourceId", "audius"),
                    accentHex = to.optLong("accentHex", 0xFFFF334B),
                    secondaryHex = to.optLong("secondaryHex", 0xFF3E0F1D),
                )
                val statusStr = o.optString("status", DownloadStatus.PAUSED.name)
                val parsedStatus = runCatching { DownloadStatus.valueOf(statusStr) }.getOrDefault(DownloadStatus.PAUSED)
                val status = if (parsedStatus == DownloadStatus.DOWNLOADING) DownloadStatus.PAUSED else parsedStatus
                map[t.id] = DownloadEntry(
                    track = t,
                    localPath = o.optString("localPath"),
                    bytesDownloaded = o.optLong("bytesDownloaded", 0L),
                    totalBytes = o.optLong("totalBytes", 0L),
                    status = status,
                )
            }
            _downloads.value = map
        }
    }
}
