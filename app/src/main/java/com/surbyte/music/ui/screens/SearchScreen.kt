package com.surbyte.music.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.surbyte.music.model.AppCatalog
import com.surbyte.music.model.Track
import com.surbyte.music.source.YouTubeOfficialSource
import com.surbyte.music.state.UiState
import com.surbyte.music.ui.components.TrackRow
import com.surbyte.music.ui.theme.SurByteColors
import java.net.URLEncoder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    state: UiState,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onClearRecent: () -> Unit,
    onLoadMore: () -> Unit,
    onPlay: (Track, List<Track>) -> Unit,
    onToggleFav: (Track) -> Unit,
    onOpenPlaylist: (Track) -> Unit,
    onOpenYouTubeEmbed: (String) -> Unit,
) {
    val context = LocalContext.current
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
            Text("Search", color = SurByteColors.TextPrimary, fontSize = 29.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x18FFFFFF))
                    .border(1.dp, Color(0x1EFFFFFF), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = SurByteColors.TextMuted)
                Box(modifier = Modifier.weight(1f)) {
                    if (state.searchQuery.isEmpty()) {
                        Text("Bollywood, Punjabi, Phonk, or YouTube URL...", color = SurByteColors.TextMuted, fontSize = 14.sp)
                    }
                    BasicTextField(
                        value = state.searchQuery,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = SurByteColors.TextPrimary, fontSize = 15.sp),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = SurByteColors.TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        if (state.searchQuery.isBlank()) {
            if (state.recentSearches.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Recent Searches", color = SurByteColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Clear",
                            color = accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable(onClick = onClearRecent),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.recentSearches.forEach { term ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0x16FFFFFF))
                                    .clickable { onQueryChange(term) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Text(term, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }

            item {
                Text("Browse Moods & Genres", color = SurByteColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppCatalog.MOODS.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { mood ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(82.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Brush.linearGradient(listOf(Color(mood.startHex), Color(mood.endHex))))
                                        .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(18.dp))
                                        .clickable {
                                            onSubmitSearch(mood.query)
                                            onQueryChange(mood.query)
                                        }
                                        .padding(14.dp),
                                    contentAlignment = Alignment.BottomStart,
                                ) {
                                    Text(mood.label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val pastedVideoId = YouTubeOfficialSource.extractVideoId(state.searchQuery)
            if (pastedVideoId != null) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurByteColors.Red)
                            .clickable { onOpenYouTubeEmbed(pastedVideoId) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Play in Official YouTube Embed", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Video ID: $pastedVideoId • Official controls & ads", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                        }
                    }
                }
            }
            // Official YouTube Music shortcut (ToS-compliant)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x1DFF334B))
                        .border(1.dp, Color(0x4CFF334B), RoundedCornerShape(16.dp))
                        .clickable {
                            val enc = URLEncoder.encode(state.searchQuery.trim(), "UTF-8")
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/search?q=$enc")))
                            }
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(SurByteColors.Red),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Search \"${state.searchQuery.trim()}\" on YouTube Music", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Opens official YouTube Music app or browser", color = SurByteColors.TextMuted, fontSize = 11.sp)
                    }
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = SurByteColors.TextMuted, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.height(12.dp))
            }

            if (state.searchLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accent)
                    }
                }
            } else if (state.searchResults.isEmpty()) {
                item {
                    Text(
                        state.searchError ?: "No songs found. Try another keyword.",
                        color = SurByteColors.TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            } else {
                items(state.searchResults, key = { "sr-${it.id}" }) { track ->
                    TrackRow(
                        track = track,
                        isActive = state.currentTrack?.id == track.id,
                        isPlaying = state.currentTrack?.id == track.id && state.isPlaying,
                        isFavorite = state.favorites.any { it.id == track.id },
                        accent = accent,
                        compact = state.settings.compactRows,
                        onClick = {
                            onSubmitSearch(state.searchQuery)
                            onPlay(track, state.searchResults)
                        },
                        onToggleFavorite = { onToggleFav(track) },
                        onMore = { onOpenPlaylist(track) },
                    )
                }
                if (state.searchHasMore) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .height(44.dp)
                                .clip(CircleShape)
                                .border(1.dp, accent, CircleShape)
                                .background(Color(0x10FFFFFF))
                                .clickable(enabled = !state.searchLoadingMore, onClick = onLoadMore),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (state.searchLoadingMore) CircularProgressIndicator(color = accent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Text("Load More Results", color = accent, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
