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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    onDeletePlaylist: (String) -> Unit,
    onRemoveFromPlaylist: (String, Track) -> Unit,
    onOpenSettings: () -> Unit,
) {
    var tab by remember { mutableStateOf("favorites") }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    val activePlaylist = selectedPlaylistId?.let { id -> state.playlists.firstOrNull { it.id == id } }
    val accent = state.accentColor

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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "favorites" to "Favorites (${state.favorites.size})",
                    "playlists" to "Playlists (${state.playlists.size})",
                    "history" to "History (${state.history.size})",
                ).forEach { (id, label) ->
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
            Spacer(Modifier.height(14.dp))
        }

        when {
            tab == "favorites" -> {
                if (state.favorites.isEmpty()) {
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
                                .clickable { onPlay(state.favorites.first(), state.favorites) }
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
                    items(state.favorites, key = { "fav-${it.id}" }) { track ->
                        TrackRow(
                            track = track,
                            isActive = state.currentTrack?.id == track.id,
                            isPlaying = state.currentTrack?.id == track.id && state.isPlaying,
                            isFavorite = true,
                            accent = accent,
                            compact = state.settings.compactRows,
                            onClick = { onPlay(track, state.favorites) },
                            onToggleFavorite = { onToggleFav(track) },
                            onMore = { onOpenPlaylistSheet(track) },
                        )
                    }
                }
            }

            tab == "playlists" && activePlaylist != null -> {
                item {
                    Row(
                        modifier = Modifier
                            .clickable { selectedPlaylistId = null }
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Text("All Playlists", color = accent, fontWeight = FontWeight.Bold)
                    }
                    Text(activePlaylist.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(10.dp))
                }
                items(activePlaylist.tracks, key = { "plt-${it.id}" }) { track ->
                    TrackRow(
                        track = track,
                        isActive = state.currentTrack?.id == track.id,
                        isPlaying = state.currentTrack?.id == track.id && state.isPlaying,
                        isFavorite = state.favorites.any { it.id == track.id },
                        accent = accent,
                        compact = state.settings.compactRows,
                        onClick = { onPlay(track, activePlaylist.tracks) },
                        onToggleFavorite = { onToggleFav(track) },
                        onMore = { onRemoveFromPlaylist(activePlaylist.id, track) },
                    )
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
                        Column {
                            Text("Create New Playlist", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Organize your favorite tracks", color = SurByteColors.TextSecondary, fontSize = 12.sp)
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
                        IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = SurByteColors.TextMuted)
                        }
                    }
                }
            }

            else -> {
                if (state.history.isEmpty()) {
                    item {
                        Text("Songs you play will appear here.", color = SurByteColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(vertical = 36.dp))
                    }
                } else {
                    items(state.history, key = { "hist-${it.id}" }) { track ->
                        TrackRow(
                            track = track,
                            isActive = state.currentTrack?.id == track.id,
                            isPlaying = state.currentTrack?.id == track.id && state.isPlaying,
                            isFavorite = state.favorites.any { it.id == track.id },
                            accent = accent,
                            compact = state.settings.compactRows,
                            onClick = { onPlay(track, state.history) },
                            onToggleFavorite = { onToggleFav(track) },
                            onMore = { onOpenPlaylistSheet(track) },
                        )
                    }
                }
            }
        }
    }
}
