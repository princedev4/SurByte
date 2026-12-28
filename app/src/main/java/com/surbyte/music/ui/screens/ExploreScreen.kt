package com.surbyte.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.surbyte.music.model.AppCatalog
import com.surbyte.music.model.Track
import com.surbyte.music.state.UiState
import com.surbyte.music.ui.components.TrackRow
import com.surbyte.music.ui.components.glassRimBrush
import com.surbyte.music.ui.theme.SurByteColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    state: UiState,
    onLoadExplore: (genre: String, time: String, moodLabel: String?, moodQuery: String?) -> Unit,
    onRefreshExplore: () -> Unit = {},
    onPlay: (Track, List<Track>) -> Unit,
    onToggleFav: (Track) -> Unit,
    onOpenPlaylist: (Track) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val accent = state.accentColor
    val times = listOf("week" to "This Week", "month" to "This Month", "allTime" to "All-Time")

    PullToRefreshBox(
        isRefreshing = state.exploreRefreshing,
        onRefresh = onRefreshExplore,
        modifier = Modifier.fillMaxSize(),
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = if (state.currentTrack != null) 168.dp else 104.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Explore", color = SurByteColors.TextPrimary, fontSize = 29.sp, fontWeight = FontWeight.Black)
                    Text("Charts, moods, Phonk & new drops", color = SurByteColors.TextSecondary, fontSize = 13.sp)
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x18FFFFFF)),
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Timeframe tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x18FFFFFF))
                    .border(1.dp, glassRimBrush(Color.White, 0.25f), RoundedCornerShape(18.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                times.forEach { (id, label) ->
                    val active = state.exploreMoodLabel == null && state.exploreTime == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) accent else Color.Transparent)
                            .clickable { onLoadExplore(state.exploreGenre, id, null, null) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            color = if (active) Color.Black else SurByteColors.TextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Moods row
        item {
            Text(
                "Moods & Vibes",
                color = SurByteColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(AppCatalog.MOODS) { mood ->
                    val active = state.exploreMoodLabel == mood.label
                    Box(
                        modifier = Modifier
                            .width(126.dp)
                            .height(78.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Brush.linearGradient(listOf(Color(mood.startHex), Color(mood.endHex))))
                            .border(if (active) 2.dp else 1.dp, if (active) Color.White else Color(0x36FFFFFF), RoundedCornerShape(20.dp))
                            .clickable {
                                if (active) onLoadExplore(state.exploreGenre, state.exploreTime, null, null)
                                else onLoadExplore(state.exploreGenre, state.exploreTime, mood.label, mood.query)
                            }
                            .padding(12.dp),
                        contentAlignment = Alignment.BottomStart,
                    ) {
                        Text(mood.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 15.sp)
                    }
                }
            }
        }

        // Genre chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(AppCatalog.GENRES) { genre ->
                    val active = state.exploreMoodLabel == null && state.exploreGenre == genre
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) accent else Color(0x14FFFFFF))
                            .clickable { onLoadExplore(genre, state.exploreTime, null, null) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(genre, color = if (active) Color.Black else Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Chart title + Play / Shuffle
        item {
            val heading = state.exploreMoodLabel ?: if (state.exploreGenre == "All") {
                "Top Charts • ${times.firstOrNull { it.first == state.exploreTime }?.second ?: "This Week"}"
            } else "${state.exploreGenre} Charts"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(heading, color = SurByteColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                if (state.exploreTracks.isNotEmpty() && !state.exploreLoading) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accent)
                                .clickable { onPlay(state.exploreTracks.first(), state.exploreTracks) }
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            Text("Play", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0x1FFFFFFF))
                                .clickable {
                                    val shuffled = state.exploreTracks.shuffled()
                                    onPlay(shuffled.first(), shuffled)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        if (state.exploreLoading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent)
                }
            }
        } else {
            itemsIndexed(state.exploreTracks, key = { _, t -> "exp-${t.id}" }) { idx, track ->
                Box(modifier = Modifier.padding(horizontal = 10.dp)) {
                    TrackRow(
                        track = track,
                        isActive = state.currentTrack?.id == track.id,
                        isPlaying = state.currentTrack?.id == track.id && state.isPlaying,
                        isFavorite = state.favorites.any { it.id == track.id },
                        accent = accent,
                        compact = state.settings.compactRows,
                        index = idx,
                        onClick = { onPlay(track, state.exploreTracks) },
                        onToggleFavorite = { onToggleFav(track) },
                        onMore = { onOpenPlaylist(track) },
                    )
                }
            }
        }
    }
    }
}
