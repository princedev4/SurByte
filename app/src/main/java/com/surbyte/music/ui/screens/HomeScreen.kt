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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.surbyte.music.model.AppCatalog
import com.surbyte.music.model.Track
import com.surbyte.music.state.UiState
import com.surbyte.music.ui.components.TrackArtwork
import com.surbyte.music.ui.components.TrackRow
import com.surbyte.music.ui.components.glassRimBrush
import com.surbyte.music.ui.theme.SurByteColors
import java.util.Calendar

private fun greeting(): String {
    val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        h < 12 -> "Good morning"
        h < 17 -> "Good afternoon"
        h < 21 -> "Good evening"
        else -> "Late night vibes"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: UiState,
    onSelectGenre: (String) -> Unit,
    onPlay: (Track, List<Track>) -> Unit,
    onToggleFav: (Track) -> Unit,
    onOpenPlaylist: (Track) -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit = onRetry,
) {
    val accent = state.accentColor
    val primaryList = if (state.selectedHomeGenre == "All") state.homeShelves.trending else state.homeGenreTracks
    val hero = primaryList.firstOrNull()
    val trendingShelf = primaryList.drop(1).take(10)
    val quickPicks = primaryList.drop(11)

    PullToRefreshBox(
        isRefreshing = state.homeRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = if (state.currentTrack != null) 168.dp else 104.dp),
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Text(
                            "SurByte",
                            color = SurByteColors.TextPrimary,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.8).sp,
                        )
                    }
                    Text(greeting(), color = SurByteColors.TextSecondary, fontSize = 13.sp)
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x18FFFFFF))
                        .border(1.dp, Color(0x18FFFFFF), CircleShape),
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Genre Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(AppCatalog.GENRES) { genre ->
                    val active = genre == state.selectedHomeGenre
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) accent else Color(0x14FFFFFF))
                            .border(1.dp, if (active) accent else Color(0x18FFFFFF), CircleShape)
                            .clickable { onSelectGenre(genre) }
                            .padding(horizontal = 15.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = genre,
                            color = if (active) Color.Black else SurByteColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        if (state.homeLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 64.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(color = accent)
                        Text("Loading fresh tracks...", color = SurByteColors.TextSecondary, fontSize = 13.sp)
                    }
                }
            }
        } else if (state.homeError != null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0x1FFF5C6C))
                        .border(1.dp, Color(0x44FF5C6C), RoundedCornerShape(22.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Couldn't load music catalog", color = Color.White, fontWeight = FontWeight.Bold)
                    Text(state.homeError, color = SurByteColors.TextSecondary, fontSize = 12.sp)
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                    ) {
                        Text("Retry", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Hero Card
            if (hero != null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(hero.accentColor.copy(alpha = 0.85f), hero.secondaryColor, Color(0xFF12121B))
                                )
                            )
                            .border(1.dp, glassRimBrush(Color.White, 0.34f), RoundedCornerShape(26.dp))
                            .clickable { onPlay(hero, primaryList) }
                            .padding(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            TrackArtwork(track = hero, size = 108.dp, cornerRadius = 18.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.35f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                                    Text(
                                        text = if (hero.genre.isNotBlank()) "FEATURED • ${hero.genre.uppercase()}" else "FEATURED",
                                        color = Color.White,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                                Text(
                                    hero.title,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    hero.artist,
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(top = 4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White)
                                            .padding(horizontal = 13.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                        Text("Play Now", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    val liked = state.favorites.any { it.id == hero.id }
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.28f))
                                            .clickable { onToggleFav(hero) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = "Favorite",
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Jump Back In
            if (state.history.isNotEmpty()) {
                item {
                    TrackShelf(
                        title = "Jump Back In",
                        tracks = state.history.take(10),
                        currentId = state.currentTrack?.id,
                        isPlaying = state.isPlaying,
                        accent = accent,
                        cardSize = 112,
                        onPlay = onPlay,
                    )
                }
            }

            // Trending
            if (trendingShelf.isNotEmpty()) {
                item {
                    TrackShelf(
                        title = if (state.selectedHomeGenre == "All") "Trending Now" else "${state.selectedHomeGenre} Picks",
                        tracks = trendingShelf,
                        currentId = state.currentTrack?.id,
                        isPlaying = state.isPlaying,
                        accent = accent,
                        onPlay = { t, _ -> onPlay(t, primaryList) },
                    )
                }
            }

            // Curated Shelves on All
            if (state.selectedHomeGenre == "All") {
                if (state.homeShelves.bhojpuri.isNotEmpty()) {
                    item {
                        TrackShelf("Bhojpuri Hits (Pawan, Khesari & More)", state.homeShelves.bhojpuri, state.currentTrack?.id, state.isPlaying, accent, onPlay = onPlay)
                    }
                }
                if (state.homeShelves.hindi.isNotEmpty()) {
                    item {
                        TrackShelf("Latest Hindi & Bollywood", state.homeShelves.hindi, state.currentTrack?.id, state.isPlaying, accent, onPlay = onPlay)
                    }
                }
                if (state.homeShelves.punjabi.isNotEmpty()) {
                    item {
                        TrackShelf("Punjabi Hits", state.homeShelves.punjabi, state.currentTrack?.id, state.isPlaying, accent, onPlay = onPlay)
                    }
                }
                if (state.homeShelves.oldHindi.isNotEmpty()) {
                    item {
                        TrackShelf("Old Hindi Classics", state.homeShelves.oldHindi, state.currentTrack?.id, state.isPlaying, accent, onPlay = onPlay)
                    }
                }
                if (state.homeShelves.haryanvi.isNotEmpty()) {
                    item {
                        TrackShelf("Haryanvi Hits", state.homeShelves.haryanvi, state.currentTrack?.id, state.isPlaying, accent, onPlay = onPlay)
                    }
                }
                if (state.homeShelves.phonk.isNotEmpty()) {
                    item {
                        TrackShelf("Phonk & Drift Beats", state.homeShelves.phonk, state.currentTrack?.id, state.isPlaying, accent, onPlay = onPlay)
                    }
                }
                if (state.homeShelves.south.isNotEmpty()) {
                    item {
                        TrackShelf("South Indian Hits", state.homeShelves.south, state.currentTrack?.id, state.isPlaying, accent, onPlay = onPlay)
                    }
                }
                if (state.homeShelves.bhajan.isNotEmpty()) {
                    item {
                        TrackShelf("Bhajan & Devotional", state.homeShelves.bhajan, state.currentTrack?.id, state.isPlaying, accent, onPlay = onPlay)
                    }
                }
                if (state.homeShelves.allTime.isNotEmpty()) {
                    item {
                        TrackShelf("90s & All-Time Legends", state.homeShelves.allTime, state.currentTrack?.id, state.isPlaying, accent, onPlay = onPlay)
                    }
                }
            }

            // Quick Picks
            if (quickPicks.isNotEmpty()) {
                item {
                    Text(
                        "More Songs (${quickPicks.size})",
                        color = SurByteColors.TextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
                itemsIndexed(quickPicks, key = { _, t -> "qp-${t.id}" }) { idx, track ->
                    Box(modifier = Modifier.padding(horizontal = 10.dp)) {
                        TrackRow(
                            track = track,
                            isActive = state.currentTrack?.id == track.id,
                            isPlaying = state.currentTrack?.id == track.id && state.isPlaying,
                            isFavorite = state.favorites.any { it.id == track.id },
                            accent = accent,
                            compact = state.settings.compactRows,
                            index = idx,
                            onClick = { onPlay(track, primaryList) },
                            onToggleFavorite = { onToggleFav(track) },
                            onMore = { onOpenPlaylist(track) },
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun TrackShelf(
    title: String,
    tracks: List<Track>,
    currentId: String?,
    isPlaying: Boolean,
    accent: Color,
    cardSize: Int = 148,
    onPlay: (Track, List<Track>) -> Unit,
) {
    Column(modifier = Modifier.padding(top = 18.dp)) {
        Text(
            title,
            color = SurByteColors.TextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(tracks, key = { "$title-${it.id}" }) { item ->
                val active = item.id == currentId
                Column(
                    modifier = Modifier
                        .width(cardSize.dp)
                        .clickable { onPlay(item, tracks) },
                ) {
                    Box {
                        TrackArtwork(track = item, size = cardSize.dp, cornerRadius = 18.dp)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(7.dp)
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (active) accent else Color(0xCC0D0D14)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (active && isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = if (active) Color.Black else Color.White,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(item.title, color = SurByteColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(item.artist, color = SurByteColors.TextSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    }
}
