package com.surbyte.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.surbyte.music.data.DownloadStatus
import com.surbyte.music.model.Track
import com.surbyte.music.state.UiState
import com.surbyte.music.ui.components.TrackArtwork
import com.surbyte.music.ui.components.TrackRow
import com.surbyte.music.ui.theme.SurByteColors

@Composable
fun LibraryScreen(
    state: UiState,
    onPlay: (Track, List<Track>) -> Unit,
    onToggleFav: (Track) -> Unit,
    onOpenPlaylistSheet: (Track?) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRemoveFromPlaylist: (String, Track) -> Unit,
    onOpenSettings: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onRefreshLocal: () -> Unit,
    onToggleExcludeFolder: (String) -> Unit,
    onPauseDownload: (String) -> Unit = {},
    onResumeDownload: (String) -> Unit = {},
    onRetryDownload: (String) -> Unit = {},
    onDeleteDownload: (String) -> Unit = {},
    onDuplicatePlaylist: (String) -> Unit = {},
    onMovePlaylistTrack: (String, Int, Int) -> Unit = { _, _, _ -> },
    onImportPlaylist: (String, String, (Int) -> Unit) -> Unit = { _, _, _ -> },
) {
    var tab by remember { mutableStateOf("favorites") }
    var sortBy by remember { mutableStateOf("default") } // default | title | artist | duration
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var importPlaylistOpen by remember { mutableStateOf(false) }

    val activePlaylist = selectedPlaylistId?.let { id -> state.playlists.firstOrNull { it.id == id } }
    val accent = state.accentColor
    val replay = state.replayStats

    fun applySort(list: List<Track>): List<Track> = when (sortBy) {
        "title" -> list.sortedBy { it.title.lowercase() }
        "artist" -> list.sortedBy { it.artist.lowercase() }
        "duration" -> list.sortedByDescending { it.durationSec }
        else -> list
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 14.dp,
            bottom = if (state.currentTrack != null) 168.dp else 104.dp,
        ),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Your Library", color = SurByteColors.TextPrimary, fontSize = 29.sp, fontWeight = FontWeight.Black)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { onOpenPlaylistSheet(null) },
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0x18FFFFFF)),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "New playlist", tint = Color.White)
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0x18FFFFFF)),
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            // SurByte Replay Recap Card
            if (replay.totalPlays > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(accent.copy(alpha = 0.42f), Color(0xFF1A1428), Color(0xFF111119))
                            )
                        )
                        .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(20.dp))
                        .padding(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Text("SURBYTE REPLAY", color = accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                        }
                        Text(
                            "${replay.totalPlays} total plays" +
                                if (replay.topArtist.isNotBlank()) " • Top: ${replay.topArtist}" else "",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        replay.topTrack?.let { top ->
                            Text(
                                "Most replayed: ${top.title}" +
                                    if (replay.topGenre.isNotBlank()) " (${replay.topGenre})" else "",
                                color = SurByteColors.TextSecondary,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }

            // Tabs
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        "offline" to "Offline (${state.downloads.count { it.value.status == DownloadStatus.COMPLETED }})",
                        "local" to "Local (${state.localTracks.size})",
                        "folders" to "Folders (${state.localFolders.size})",
                        "albums" to "Albums",
                        "artists" to "Artists",
                        "favorites" to "Favorites (${state.favorites.size})",
                        "playlists" to "Playlists (${state.playlists.size})",
                        "mostplayed" to "Most Played (${state.mostPlayed.size})",
                        "history" to "History (${state.history.size})",
                    )
                ) { (id, label) ->
                    val active = tab == id
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) accent else Color(0x14FFFFFF))
                            .clickable {
                                tab = id
                                selectedPlaylistId = null
                            }
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                    ) {
                        Text(label, color = if (active) Color.Black else Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            // Sort pills (for track lists)
            if (tab != "playlists" || activePlaylist != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                    Text("Sort:", color = SurByteColors.TextMuted, fontSize = 11.5.sp, modifier = Modifier.align(Alignment.CenterVertically))
                    listOf("default" to "Default", "title" to "Title", "artist" to "Artist", "duration" to "Duration").forEach { (id, lbl) ->
                        val active = sortBy == id
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) Color(0x28FFFFFF) else Color(0x0EFFFFFF))
                                .border(1.dp, if (active) accent else Color.Transparent, CircleShape)
                                .clickable { sortBy = id }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(lbl, color = if (active) accent else SurByteColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        when {
            tab == "offline" -> {
                val entries = state.downloads.values.toList()
                val completedTracks = entries.filter { it.status == DownloadStatus.COMPLETED }.map { it.track }
                val mb = state.downloadStorageBytes / (1024f * 1024f)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Offline Storage: %.1f MB".format(mb),
                            color = SurByteColors.TextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (completedTracks.isNotEmpty()) {
                            Button(
                                onClick = { onPlay(completedTracks.first(), completedTracks) },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                            ) {
                                Text("Play Offline", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (entries.isEmpty()) {
                    item {
                        Text(
                            "No offline downloads yet. Tap the Download icon on permitted songs (Audius, Jamendo, Subsonic, Jellyfin) in Now Playing.",
                            color = SurByteColors.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                } else {
                    items(entries, key = { "dl-${it.track.id}" }) { entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(Color(0x14FFFFFF))
                                .clickable(enabled = entry.status == DownloadStatus.COMPLETED) {
                                    onPlay(entry.track, completedTracks)
                                }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                TrackArtwork(track = entry.track, size = 44.dp, cornerRadius = 10.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.track.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text(
                                        "${entry.track.artist} • ${entry.status.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                        color = SurByteColors.TextSecondary,
                                        fontSize = 11.5.sp,
                                    )
                                }
                                when (entry.status) {
                                    DownloadStatus.DOWNLOADING -> IconButton(onClick = { onPauseDownload(entry.track.id) }) {
                                        Icon(Icons.Filled.Pause, contentDescription = "Pause", tint = Color.White)
                                    }
                                    DownloadStatus.PAUSED -> IconButton(onClick = { onResumeDownload(entry.track.id) }) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Resume", tint = accent)
                                    }
                                    DownloadStatus.FAILED -> IconButton(onClick = { onRetryDownload(entry.track.id) }) {
                                        Icon(Icons.Filled.Refresh, contentDescription = "Retry", tint = accent)
                                    }
                                    DownloadStatus.COMPLETED -> {}
                                }
                                IconButton(onClick = { onDeleteDownload(entry.track.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = SurByteColors.TextMuted)
                                }
                            }
                            if (entry.status == DownloadStatus.DOWNLOADING || entry.status == DownloadStatus.PAUSED) {
                                LinearProgressIndicator(
                                    progress = { entry.progress },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = accent,
                                    trackColor = Color(0x22FFFFFF),
                                )
                            }
                        }
                    }
                }
            }

            tab == "albums" -> {
                val allKnown = (state.localTracks + state.favorites + state.history).distinctBy { it.id }
                val grouped = allKnown.filter { it.album.isNotBlank() }.groupBy { it.album }
                if (grouped.isEmpty()) {
                    item {
                        Text("No album metadata indexed yet. Scan Local Music or play tracks.", color = SurByteColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(vertical = 24.dp))
                    }
                } else {
                    items(grouped.entries.toList(), key = { "alb-${it.key}" }) { (album, tracks) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(Color(0x12FFFFFF))
                                .clickable { onPlay(tracks.first(), tracks) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TrackArtwork(track = tracks.firstOrNull(), size = 48.dp, cornerRadius = 11.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(album, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                                Text("${tracks.first().artist} • ${tracks.size} tracks", color = SurByteColors.TextSecondary, fontSize = 12.sp)
                            }
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play album", tint = accent)
                        }
                    }
                }
            }

            tab == "artists" -> {
                val allKnown = (state.localTracks + state.favorites + state.history).distinctBy { it.id }
                val grouped = allKnown.filter { it.artist.isNotBlank() }.groupBy { it.artist }
                if (grouped.isEmpty()) {
                    item {
                        Text("No artists indexed yet. Scan Local Music or play tracks.", color = SurByteColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(vertical = 24.dp))
                    }
                } else {
                    items(grouped.entries.toList(), key = { "art-${it.key}" }) { (artist, tracks) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(Color(0x12FFFFFF))
                                .clickable { onPlay(tracks.first(), tracks) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TrackArtwork(track = tracks.firstOrNull(), size = 48.dp, cornerRadius = 24.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(artist, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                                Text("${tracks.size} tracks", color = SurByteColors.TextSecondary, fontSize = 12.sp)
                            }
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play artist", tint = accent)
                        }
                    }
                }
            }

            tab == "local" -> {
                if (!state.hasLocalPermission) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0x14FFFFFF))
                                .border(1.dp, Color(0x1DFFFFFF), RoundedCornerShape(18.dp))
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("Allow Access to Phone Music", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Scan MP3, FLAC, M4A, WAV & OGG files stored on your Android device directly inside SurByte.", color = SurByteColors.TextSecondary, fontSize = 12.5.sp)
                            Button(
                                onClick = onRequestAudioPermission,
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                            ) {
                                Text("Grant Audio Permission", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    val sorted = applySort(state.localTracks)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { if (sorted.isNotEmpty()) onPlay(sorted.first(), sorted) },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                                modifier = Modifier.weight(1f),
                                enabled = sorted.isNotEmpty(),
                            ) {
                                Text("Play Local", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onRefreshLocal,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0x22FFFFFF), contentColor = Color.White),
                            ) {
                                Text(if (state.localScanning) "Scanning..." else "Refresh", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (sorted.isEmpty()) {
                        item {
                            Text("No local audio files found (check excluded folders or add MP3/FLAC files to your phone).", color = SurByteColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(vertical = 24.dp))
                        }
                    } else {
                        items(sorted, key = { "loc-${it.id}" }) { track ->
                            TrackRow(
                                track = track,
                                isActive = state.currentTrack?.id == track.id,
                                isPlaying = state.currentTrack?.id == track.id && state.isPlaying,
                                isFavorite = state.favorites.any { it.id == track.id },
                                accent = accent,
                                compact = state.settings.compactRows,
                                onClick = { onPlay(track, sorted) },
                                onToggleFavorite = { onToggleFav(track) },
                                onMore = { onOpenPlaylistSheet(track) },
                            )
                        }
                    }
                }
            }

            tab == "folders" -> {
                if (!state.hasLocalPermission) {
                    item {
                        Button(
                            onClick = onRequestAudioPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                        ) {
                            Text("Grant Audio Permission to Browse Folders", fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (state.localFolders.isEmpty()) {
                    item {
                        Text("No audio folders scanned yet. Tap Local → Refresh.", color = SurByteColors.TextSecondary, fontSize = 13.sp)
                    }
                } else {
                    items(state.localFolders, key = { "fld-$it" }) { folder ->
                        val excluded = state.settings.excludedFolders.any { it.equals(folder, ignoreCase = true) }
                        val count = state.localTracks.count { it.folder.equals(folder, ignoreCase = true) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(Color(0x12FFFFFF))
                                .border(1.dp, if (excluded) Color(0x44FF5C6C) else Color(0x16FFFFFF), RoundedCornerShape(15.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(folder, color = if (excluded) SurByteColors.TextMuted else Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(if (excluded) "Excluded from library" else "$count tracks", color = SurByteColors.TextSecondary, fontSize = 11.5.sp)
                            }
                            TextButton(onClick = { onToggleExcludeFolder(folder) }) {
                                Text(if (excluded) "Include" else "Exclude", color = if (excluded) accent else SurByteColors.Danger, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            tab == "favorites" -> {
                val sorted = applySort(state.favorites)
                if (sorted.isEmpty()) {
                    item {
                        Text("Tap the heart icon on any song to save it here.", color = SurByteColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(vertical = 36.dp))
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(accent)
                                .clickable { onPlay(sorted.first(), sorted) }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.Black)
                            Spacer(Modifier.width(6.dp))
                            Text("Play All Favorites", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    items(sorted, key = { "fav-${it.id}" }) { track ->
                        TrackRow(
                            track = track,
                            isActive = state.currentTrack?.id == track.id,
                            isPlaying = state.currentTrack?.id == track.id && state.isPlaying,
                            isFavorite = true,
                            accent = accent,
                            compact = state.settings.compactRows,
                            onClick = { onPlay(track, sorted) },
                            onToggleFavorite = { onToggleFav(track) },
                            onMore = { onOpenPlaylistSheet(track) },
                        )
                    }
                }
            }

            tab == "mostplayed" -> {
                val sorted = applySort(state.mostPlayed)
                if (sorted.isEmpty()) {
                    item {
                        Text("Play songs to build your Most Played ranking.", color = SurByteColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(vertical = 36.dp))
                    }
                } else {
                    items(sorted, key = { "mp-${it.id}" }) { track ->
                        TrackRow(
                            track = track,
                            isActive = state.currentTrack?.id == track.id,
                            isPlaying = state.currentTrack?.id == track.id && state.isPlaying,
                            isFavorite = state.favorites.any { it.id == track.id },
                            accent = accent,
                            compact = state.settings.compactRows,
                            onClick = { onPlay(track, sorted) },
                            onToggleFavorite = { onToggleFav(track) },
                            onMore = { onOpenPlaylistSheet(track) },
                        )
                    }
                }
            }

            tab == "playlists" && activePlaylist != null -> {
                val sorted = applySort(activePlaylist.tracks)
                item {
                    Row(
                        modifier = Modifier.clickable { selectedPlaylistId = null }.padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Text("All Playlists", color = accent, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(activePlaylist.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                        if (sorted.isNotEmpty()) {
                            IconButton(onClick = {
                                val sh = sorted.shuffled()
                                onPlay(sh.first(), sh)
                            }) {
                                Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle playlist", tint = accent)
                            }
                        }
                        IconButton(onClick = { onDuplicatePlaylist(activePlaylist.id) }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate", tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = { renameTarget = activePlaylist.id to activePlaylist.name }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Rename", tint = accent)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                items(sorted, key = { "plt-${it.id}" }) { track ->
                    val origIdx = activePlaylist.tracks.indexOfFirst { it.id == track.id }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f)) {
                            TrackRow(
                                track = track,
                                isActive = state.currentTrack?.id == track.id,
                                isPlaying = state.currentTrack?.id == track.id && state.isPlaying,
                                isFavorite = state.favorites.any { it.id == track.id },
                                accent = accent,
                                compact = state.settings.compactRows,
                                onClick = { onPlay(track, sorted) },
                                onToggleFavorite = { onToggleFav(track) },
                                onMore = { onRemoveFromPlaylist(activePlaylist.id, track) },
                            )
                        }
                        if (sortBy == "default" && origIdx >= 0) {
                            if (origIdx > 0) {
                                IconButton(onClick = { onMovePlaylistTrack(activePlaylist.id, origIdx, origIdx - 1) }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Up", tint = SurByteColors.TextMuted, modifier = Modifier.size(15.dp))
                                }
                            }
                            if (origIdx < activePlaylist.tracks.lastIndex) {
                                IconButton(onClick = { onMovePlaylistTrack(activePlaylist.id, origIdx, origIdx + 1) }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Down", tint = SurByteColors.TextMuted, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }

            tab == "playlists" -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0x14FFFFFF))
                            .border(1.dp, Color(0x1DFFFFFF), RoundedCornerShape(18.dp))
                            .clickable { onOpenPlaylistSheet(null) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)).background(accent.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = accent)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Create New Playlist", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Organize & rename your playlists", color = SurByteColors.TextSecondary, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0x14FFFFFF))
                            .border(1.dp, Color(0x1DFFFFFF), RoundedCornerShape(18.dp))
                            .clickable { importPlaylistOpen = true }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)).background(Color(0x22FFFFFF)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.FileDownload, contentDescription = null, tint = Color.White)
                        }
                        Column {
                            Text("Import Playlist (M3U / Text)", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Paste song names or .m3u stream links", color = SurByteColors.TextSecondary, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                items(state.playlists, key = { it.id }) { pl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x12FFFFFF))
                            .clickable { selectedPlaylistId = pl.id }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TrackArtwork(track = pl.tracks.firstOrNull(), size = 50.dp, cornerRadius = 12.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pl.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("${pl.tracks.size} tracks", color = SurByteColors.TextSecondary, fontSize = 12.sp)
                        }
                        IconButton(onClick = { renameTarget = pl.id to pl.name }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Rename", tint = SurByteColors.TextSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = SurByteColors.TextMuted)
                        }
                    }
                }
            }

            else -> {
                val sorted = applySort(state.history)
                if (sorted.isEmpty()) {
                    item {
                        Text("Songs you play will appear here.", color = SurByteColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(vertical = 36.dp))
                    }
                } else {
                    items(sorted, key = { "hist-${it.id}" }) { track ->
                        TrackRow(
                            track = track,
                            isActive = state.currentTrack?.id == track.id,
                            isPlaying = state.currentTrack?.id == track.id && state.isPlaying,
                            isFavorite = state.favorites.any { it.id == track.id },
                            accent = accent,
                            compact = state.settings.compactRows,
                            onClick = { onPlay(track, sorted) },
                            onToggleFavorite = { onToggleFav(track) },
                            onMore = { onOpenPlaylistSheet(track) },
                        )
                    }
                }
            }
        }
    }

    if (importPlaylistOpen) {
        var plName by remember { mutableStateOf("Imported Mix") }
        var plRaw by remember { mutableStateOf("") }
        var resultMsg by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { importPlaylistOpen = false },
            containerColor = Color(0xFF151521),
            title = { Text("Import Playlist", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = plName,
                        onValueChange = { plName = it },
                        placeholder = { Text("Playlist Name", color = SurByteColors.TextMuted) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = plRaw,
                        onValueChange = { plRaw = it },
                        placeholder = { Text("Paste Song - Artist lines or M3U links...", color = SurByteColors.TextMuted) },
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    resultMsg?.let { Text(it, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            },
            confirmButton = {
                Button(
                    enabled = !state.importingPlaylist && plRaw.isNotBlank(),
                    onClick = {
                        onImportPlaylist(plName, plRaw) { count ->
                            resultMsg = if (count > 0) "Imported $count tracks!" else "No matching tracks found."
                            if (count > 0) importPlaylistOpen = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                ) {
                    Text(if (state.importingPlaylist) "Importing..." else "Import", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { importPlaylistOpen = false }) { Text("Cancel", color = SurByteColors.TextSecondary) }
            },
        )
    }

    renameTarget?.let { (plId, oldName) ->
        var newName by remember(plId) { mutableStateOf(oldName) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = Color(0xFF151521),
            title = { Text("Rename Playlist", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenamePlaylist(plId, newName)
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = SurByteColors.TextSecondary) }
            },
        )
    }
}
