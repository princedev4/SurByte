package com.surbyte.music.source

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.surbyte.music.model.AppCatalog
import com.surbyte.music.model.AppSettings
import com.surbyte.music.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * First-class on-device Android MediaStore scanner for SurByte.
 * Supports MP3, FLAC, M4A, WAV, OGG, AAC, and Opus files with album art,
 * folder grouping, excluded-folder controls, and duplicate filtering.
 */
class LocalMusicSource(private val context: Context) : MusicSource {
    override val id: String = "local"
    override val displayName: String = "Local Device Music"
    override val description: String = "MP3, FLAC, M4A, WAV & OGG stored on your phone"
    override val kind: SourceKind = SourceKind.LOCAL

    private val supportedExtensions = setOf("mp3", "flac", "m4a", "wav", "ogg", "aac", "opus")

    override fun isEnabled(settings: AppSettings): Boolean = settings.localSourceEnabled

    override fun isConfigured(settings: AppSettings): Boolean = hasPermission()

    fun hasPermission(): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun scanAll(settings: AppSettings): Pair<List<Track>, List<String>> =
        withContext(Dispatchers.IO) {
            if (!hasPermission()) return@withContext emptyList<Track>() to emptyList()

            val tracks = ArrayList<Track>()
            val allFolders = linkedSetOf<String>()
            val seenPaths = HashSet<String>()
            val excludedLower = settings.excludedFolders.map { it.lowercase() }.toSet()

            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

            val projection = buildList {
                add(MediaStore.Audio.Media._ID)
                add(MediaStore.Audio.Media.TITLE)
                add(MediaStore.Audio.Media.ARTIST)
                add(MediaStore.Audio.Media.ALBUM)
                add(MediaStore.Audio.Media.ALBUM_ID)
                add(MediaStore.Audio.Media.DURATION)
                add(MediaStore.Audio.Media.DATE_ADDED)
                add(MediaStore.Audio.Media.DISPLAY_NAME)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    @Suppress("DEPRECATION")
                    add(MediaStore.Audio.Media.DATA)
                }
            }.toTypedArray()

            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            val albumArtBase = Uri.parse("content://media/external/audio/albumart")

            runCatching {
                context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                    val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                    val pathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                    } else {
                        @Suppress("DEPRECATION")
                        cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                    }

                    while (cursor.moveToNext()) {
                        val durMs = cursor.getLong(durCol)
                        if (durMs < 5_000L) continue // Skip tiny notification/ringtone clips

                        val displayName = cursor.getString(nameCol).orEmpty()
                        val ext = displayName.substringAfterLast('.', "").lowercase()
                        if (ext.isNotEmpty() && ext !in supportedExtensions) continue

                        val mediaId = cursor.getLong(idCol)
                        val rawPath = if (pathCol >= 0) cursor.getString(pathCol).orEmpty() else ""
                        val folder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            rawPath.trim('/').ifBlank { "Internal Storage" }
                        } else {
                            File(rawPath).parent?.substringAfterLast(File.separator).orEmpty()
                                .ifBlank { "Internal Storage" }
                        }
                        allFolders.add(folder)

                        // Respect user-excluded folders
                        if (folder.lowercase() in excludedLower) continue

                        val dedupeKey = "$folder/$displayName/$durMs".lowercase()
                        if (!seenPaths.add(dedupeKey)) continue

                        val title = cursor.getString(titleCol)?.trim().orEmpty()
                            .ifBlank { displayName.substringBeforeLast('.') }
                            .ifBlank { "Unknown Track" }
                        val rawArtist = cursor.getString(artistCol)?.trim().orEmpty()
                        val artist = if (rawArtist.isBlank() || rawArtist == "<unknown>") "Local Artist" else rawArtist
                        val album = cursor.getString(albumCol)?.trim().orEmpty()
                        val albumId = cursor.getLong(albumIdCol)
                        val dateAdded = cursor.getLong(addedCol)

                        val contentUri = ContentUris.withAppendedId(collection, mediaId).toString()
                        val artUri = if (albumId > 0L) {
                            ContentUris.withAppendedId(albumArtBase, albumId).toString()
                        } else null

                        val (accent, secondary) = AppCatalog.paletteFor("local-$mediaId-$title")
                        tracks.add(
                            Track(
                                id = "local_$mediaId",
                                title = title,
                                artist = artist,
                                album = album,
                                folder = folder,
                                genre = "Local",
                                durationSec = (durMs / 1000L).toInt(),
                                artworkUrl = artUri,
                                streamUrl = contentUri,
                                sourceId = id,
                                dateAddedSec = dateAdded,
                                accentHex = accent,
                                secondaryHex = secondary,
                            )
                        )
                    }
                }
            }

            tracks to allFolders.sorted()
        }

    override suspend fun search(
        settings: AppSettings,
        query: String,
        limit: Int,
        offset: Int,
    ): List<Track> {
        val q = query.trim().lowercase()
        if (q.isEmpty() || !hasPermission()) return emptyList()
        val (tracks, _) = scanAll(settings)
        return tracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q) ||
                it.folder.lowercase().contains(q)
        }.drop(offset).take(limit)
    }

    override suspend fun healthCheck(settings: AppSettings): SourceHealth {
        if (!isEnabled(settings)) {
            return SourceHealth(id, displayName, kind, SourceHealthState.DISABLED, "Disabled in settings")
        }
        if (!hasPermission()) {
            return SourceHealth(id, displayName, kind, SourceHealthState.NEEDS_SETUP, "Grant Audio permission in Library → Local")
        }
        val t0 = System.currentTimeMillis()
        val (tracks, folders) = scanAll(settings)
        val ms = System.currentTimeMillis() - t0
        return SourceHealth(
            id,
            displayName,
            kind,
            SourceHealthState.READY,
            "Ready • ${tracks.size} tracks across ${folders.size} folders",
            ms,
        )
    }
}
