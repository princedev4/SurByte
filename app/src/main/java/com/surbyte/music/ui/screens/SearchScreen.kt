package com.surbyte.music.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.surbyte.music.model.AppCatalog
import com.surbyte.music.model.Track
import com.surbyte.music.source.YouTubeOfficialSource
import com.surbyte.music.state.UiState
import com.surbyte.music.ui.components.TrackRow
import com.surbyte.music.ui.theme.SurByteColors
import java.net.URLEncoder

@Composable
fun SearchScreen(
    state: UiState,
    onQueryChange: (String) -> Unit,
    onSelectFilter: (String) -> Unit = {},
    onSubmitSearch: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onTogglePreviews: (Boolean) -> Unit,
    onLoadMore: () -> Unit,
    onPlay: (Track, List<Track>) -> Unit,
    onToggleFav: (Track) -> Unit,
    onOpenPlaylist: (Track) -> Unit,
    onOpenYouTubeEmbed: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val accent = state.accentColor
    val includePreviews = state.settings.itunesSourceEnabled

    fun openYouTubeMusic(query: String) {
        val q = query.trim().ifEmpty { "trending music" }
        val enc = URLEncoder.encode(q, "UTF-8")
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/search?q=$enc")))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 14.dp,
            bottom = if (state.currentTrack != null) 168.dp else 104.dp,
        ),
    ) {
        // Clean pill search bar (matching user's reference screenshot)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF232530))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        if (state.searchQuery.isNotEmpty()) onQueryChange("") else onBack()
                    },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFFD6D8E4),
                        modifier = Modifier.size(21.dp),
                    )
                }

                Box(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    if (state.searchQuery.isEmpty()) {
                        Text(
                            "Artists, Songs, Lyrics & ...",
                            color = Color(0xFF9EA2B3),
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = state.searchQuery,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 15.5.sp),
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (state.searchQuery.isNotBlank()) {
                                    onSubmitSearch(state.searchQuery)
                                }
                            }
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Clear",
                            tint = Color(0xFFB5B9CA),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                // Subtle globe icon for official YouTube Music web/app lookup (replaces big red popup card)
                IconButton(
                    onClick = { openYouTubeMusic(state.searchQuery) },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Public,
                        contentDescription = "Search on YouTube Music",
                        tint = Color(0xFFC2C8EA),
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        if (state.searchQuery.isBlank()) {
            // Clean vertical Search history list (exact match to reference screenshot)
            if (state.recentSearches.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Search history",
                            color = Color(0xFFB6C6FA),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Clear",
                            color = Color(0xFF8C90A1),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable(onClick = onClearRecent),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }

                items(state.recentSearches, key = { "hist-q-$it" }) { term ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onSubmitSearch(term)
                                onQueryChange(term)
                            }
                            .padding(start = 8.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = Color(0xFF8C90A1),
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.size(16.dp))
                        Text(
                            text = term,
                            color = Color(0xFFE7E9F2),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { onRemoveRecent(term) },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove",
                                tint = Color(0xFF8C90A1),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        IconButton(
                            onClick = { onQueryChange(term) },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NorthWest,
                                contentDescription = "Fill search",
                                tint = Color(0xFF8C90A1),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(18.dp))
                }
            }

            item {
                Text(
                    "Browse Moods & Genres",
                    color = SurByteColors.TextPrimary,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppCatalog.MOODS.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { mood ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(78.dp)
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
                                    Text(mood.label, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Compact Full-Songs vs +30s Previews chip row + Search Category Filter Tabs
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(listOf("All", "Songs", "Artists", "Albums", "Local")) { filter ->
                        val active = state.searchFilter == filter
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) Color.White else Color(0x18FFFFFF))
                                .clickable { onSelectFilter(filter) }
                                .padding(horizontal = 13.dp, vertical = 6.dp),
                        ) {
                            Text(
                                filter,
                                color = if (active) Color.Black else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    item {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (includePreviews) accent else Color(0x18FFFFFF))
                                .clickable { onTogglePreviews(!includePreviews) }
                                .padding(horizontal = 13.dp, vertical = 6.dp),
                        ) {
                            Text(
                                if (includePreviews) "30s Previews: ON" else "Full Songs Only",
                                color = if (includePreviews) Color.Black else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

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

            val qLower = state.searchQuery.trim().lowercase()
            val displayedResults = when (state.searchFilter) {
                "Artists" -> state.searchResults.filter { it.artist.lowercase().contains(qLower) }
                "Albums" -> state.searchResults.filter { it.album.lowercase().contains(qLower) }
                "Local" -> state.localTracks.filter {
                    it.title.lowercase().contains(qLower) ||
                        it.artist.lowercase().contains(qLower) ||
                        it.album.lowercase().contains(qLower)
                }
                else -> state.searchResults
            }

            if (state.searchLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accent)
                    }
                }
            } else if (displayedResults.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            state.searchError ?: "No full-length songs found for \"${state.searchQuery.trim()}\".",
                            color = SurByteColors.TextSecondary,
                            fontSize = 13.sp,
                        )
                        if (!includePreviews) {
                            Text(
                                "Tap 'Include 30s Previews' above or the globe icon 🌐 to open on YouTube Music.",
                                color = Color(0xFF8C90A1),
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            } else {
                items(displayedResults, key = { "sr-${it.id}" }) { track ->
                    TrackRow(
                        track = track,
                        isActive = state.currentTrack?.id == track.id,
                        isPlaying = state.currentTrack?.id == track.id && state.isPlaying,
                        isFavorite = state.favorites.any { it.id == track.id },
                        accent = accent,
                        compact = state.settings.compactRows,
                        onClick = {
                            onSubmitSearch(state.searchQuery)
                            onPlay(track, displayedResults)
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
