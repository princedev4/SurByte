package com.surbyte.music.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.surbyte.music.model.AppSettings
import com.surbyte.music.model.EqPreset
import com.surbyte.music.model.RepeatMode
import com.surbyte.music.model.Track
import com.surbyte.music.state.UiState
import com.surbyte.music.ui.components.EqBars
import com.surbyte.music.ui.components.TrackArtwork
import com.surbyte.music.ui.components.formatDuration
import com.surbyte.music.ui.theme.SurByteColors
import java.net.URLEncoder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NowPlayingScreen(
    state: UiState,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFav: (Track) -> Unit,
    onOpenPlaylist: (Track) -> Unit,
    onJumpQueue: (Int) -> Unit,
    onMoveQueue: (Int, Int) -> Unit,
    onRemoveQueue: (Int) -> Unit,
    onClearUpcoming: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSleepTimer: (Int) -> Unit,
    onStopAfterTrack: (Boolean) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val track = state.currentTrack ?: return
    val context = LocalContext.current
    val accent = state.accentColor
    var panel by remember { mutableStateOf("art") } // art | lyrics | queue | audio
    var scrubbing by remember { mutableStateOf<Float?>(null) }

    val artScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.92f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "artScale",
    )

    val durMs = maxOf(state.durationMs, 1000L)
    val posMs = scrubbing?.toLong() ?: state.positionMs
    val remainingMs = (durMs - posMs).coerceAtLeast(0L)

    val bgColors = if (state.settings.amoledBlack) {
        listOf(track.secondaryColor.copy(alpha = 0.72f), Color.Black, Color.Black)
    } else {
        listOf(track.accentColor.copy(alpha = 0.55f), track.secondaryColor, Color(0xFF0A0A10), Color(0xFF06060A))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(bgColors))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0x1EFFFFFF)),
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("NOW PLAYING", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
                val sourceLabel = when (track.sourceId) {
                    "local" -> "SurByte • Local Device"
                    "itunes" -> "SurByte • 30s Official Preview"
                    "jamendo" -> "SurByte • Jamendo CC"
                    "subsonic" -> "SurByte • Personal Server"
                    else -> "SurByte • Audius HD"
                }
                Text(sourceLabel, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(
                onClick = { onOpenPlaylist(track) },
                modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0x1EFFFFFF)),
            ) {
                Icon(Icons.Filled.AddCircleOutline, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }

        // Main stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            when (panel) {
                "art" -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TrackArtwork(
                            track = track,
                            size = 296.dp,
                            cornerRadius = 26.dp,
                            modifier = Modifier.scale(artScale),
                        )
                        if (track.sourceId == "itunes") {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0x30F4B942))
                                    .border(1.dp, Color(0x66F4B942), CircleShape)
                                    .clickable {
                                        val q = URLEncoder.encode("${track.title} ${track.artist}", "UTF-8")
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/search?q=$q")))
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("30s Official Preview • Full on YT Music", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = Color(0xFFF4B942), modifier = Modifier.size(13.dp))
                            }
                        }
                        if (state.playbackError != null) {
                            Text(
                                state.playbackError,
                                color = Color(0xFFFFCBD3),
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x33FF5C6C))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                "lyrics" -> {
                    val fontNormal = when (state.settings.lyricsFontSize) {
                        "sm" -> 18.sp; "lg" -> 25.sp; else -> 21.sp
                    }
                    val fontActive = when (state.settings.lyricsFontSize) {
                        "sm" -> 22.sp; "lg" -> 30.sp; else -> 25.sp
                    }
                    if (state.lyricsLoading) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(color = accent)
                            Text("Searching synced lyrics...", color = SurByteColors.TextSecondary, fontSize = 13.sp)
                        }
                    } else if (state.lyrics.synced.isNotEmpty()) {
                        val posSec = posMs / 1000.0
                        val activeIdx = state.lyrics.synced.indexOfLast { it.timeSec <= posSec + 0.25 }
                        val listState = rememberLazyListState()
                        LaunchedEffect(activeIdx) {
                            if (activeIdx >= 0) {
                                listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
                            }
                        }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            itemsIndexed(state.lyrics.synced) { idx, line ->
                                val isActive = idx == activeIdx
                                Text(
                                    text = line.text,
                                    color = if (isActive) Color.White else Color.White.copy(alpha = if (idx < activeIdx) 0.42f else 0.34f),
                                    fontSize = if (isActive) fontActive else fontNormal,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = if (isActive) (fontActive.value + 7).sp else (fontNormal.value + 6).sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSeek((line.timeSec * 1000).toLong()) }
                                        .padding(vertical = 2.dp),
                                )
                            }
                        }
                    } else if (!state.lyrics.plain.isNullOrBlank()) {
                        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
                            Text(state.lyrics.plain, color = SurByteColors.TextSecondary, fontSize = 16.sp, lineHeight = 26.sp)
                        }
                    } else {
                        Text("No lyrics found on LRCLIB for this track.", color = SurByteColors.TextSecondary, fontSize = 13.5.sp)
                    }
                }

                "queue" -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Up Next • ${state.queue.size} tracks",
                                color = SurByteColors.TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            if (state.queue.size > 1) {
                                Text(
                                    "Clear Up Next",
                                    color = accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable(onClick = onClearUpcoming),
                                )
                            }
                        }
                        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(state.queue) { idx, qTrack ->
                                val current = idx == state.currentIndex
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (current) Color(0x22FFFFFF) else Color(0x10FFFFFF))
                                        .border(1.dp, if (current) accent else Color(0x12FFFFFF), RoundedCornerShape(14.dp))
                                        .clickable { onJumpQueue(idx) }
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        TrackArtwork(track = qTrack, size = 42.dp, cornerRadius = 10.dp)
                                        if (current) EqBars(playing = state.isPlaying, color = Color.White)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(qTrack.title, color = if (current) accent else Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(qTrack.artist, color = SurByteColors.TextSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (idx > 0) {
                                        IconButton(onClick = { onMoveQueue(idx, idx - 1) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", tint = SurByteColors.TextSecondary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    if (idx < state.queue.lastIndex) {
                                        IconButton(onClick = { onMoveQueue(idx, idx + 1) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", tint = SurByteColors.TextSecondary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    if (!current) {
                                        IconButton(onClick = { onRemoveQueue(idx) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Filled.Close, contentDescription = "Remove", tint = SurByteColors.TextMuted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "audio" -> {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // REAL Hardware Equalizer Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0x16FFFFFF))
                                .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(20.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text("Hardware Equalizer (Media3 DSP)", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("Real Android AudioEffect engine", color = SurByteColors.TextMuted, fontSize = 11.sp)
                                }
                                Switch(
                                    checked = state.settings.eqEnabled,
                                    onCheckedChange = { en -> onUpdateSettings { it.copy(eqEnabled = en) } },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent),
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                EqPreset.entries.forEach { preset ->
                                    val active = state.settings.eqPreset == preset.id
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (active) accent else Color(0x16FFFFFF))
                                            .clickable { onUpdateSettings { it.copy(eqPreset = preset.id, eqEnabled = preset != EqPreset.FLAT) } }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text(preset.label, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text("Bass Boost: ${(state.settings.bassBoostStrength / 10)}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Slider(
                                value = state.settings.bassBoostStrength.toFloat(),
                                onValueChange = { v -> onUpdateSettings { it.copy(bassBoostStrength = v.toInt()) } },
                                valueRange = 0f..1000f,
                                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accent),
                            )
                            Text("Spatial Virtualizer: ${(state.settings.virtualizerStrength / 10)}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Slider(
                                value = state.settings.virtualizerStrength.toFloat(),
                                onValueChange = { v -> onUpdateSettings { it.copy(virtualizerStrength = v.toInt()) } },
                                valueRange = 0f..1000f,
                                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accent),
                            )
                        }

                        // Speed & Sleep Timer
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0x16FFFFFF))
                                .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(20.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Playback Speed (${state.settings.playbackSpeed}×)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                    val active = kotlin.math.abs(state.settings.playbackSpeed - spd) < 0.01f
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (active) accent else Color(0x16FFFFFF))
                                            .clickable { onSpeedChange(spd) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text("${spd}×", color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Sleep Timer (${when { state.stopAfterTrack -> "End of track"; state.sleepMinutesLeft != null -> "${state.sleepMinutesLeft}m left"; else -> "Off" }})",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                listOf(0 to "Off", 10 to "10m", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (m, label) ->
                                    val active = (m == 0 && state.sleepMinutesLeft == null && !state.stopAfterTrack) || (m > 0 && state.sleepMinutesLeft == m)
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (active) accent else Color(0x16FFFFFF))
                                            .clickable { onSleepTimer(m) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text(label, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (state.stopAfterTrack) accent else Color(0x16FFFFFF))
                                        .clickable { onStopAfterTrack(!state.stopAfterTrack) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text("End of track", color = if (state.stopAfterTrack) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Stats for Nerds + Official YT Music Shortcut
                        if (state.settings.showStats) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0x16FFFFFF))
                                    .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(20.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("Stats for Nerds", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                StatLine("Engine", "Native Jetpack Media3 (ExoPlayer)")
                                StatLine("Source", "Audius Public API")
                                StatLine("Format", "MP3 (audio/mpeg)")
                                StatLine("DSP EQ", if (state.settings.eqEnabled) state.settings.eqPreset.uppercase() else "Pure Bypass")
                                StatLine("Speed", "${state.settings.playbackSpeed}×")
                                StatLine("Track ID", track.id)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x28FF334B))
                                        .border(1.dp, Color(0x4CFF334B), RoundedCornerShape(12.dp))
                                        .clickable {
                                            val q = URLEncoder.encode("${track.title} ${track.artist}", "UTF-8")
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/search?q=$q")))
                                            }
                                        }
                                        .padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = SurByteColors.Red, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text("Open in YouTube Music", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = SurByteColors.TextMuted, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Track title + Favorite
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (track.genre.isNotBlank()) "${track.artist} • ${track.genre}" else track.artist,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val liked = state.favorites.any { it.id == track.id }
            IconButton(
                onClick = { onToggleFav(track) },
                modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0x18FFFFFF)),
            ) {
                Icon(
                    imageVector = if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (liked) accent else Color.White,
                )
            }
        }

        // Seek bar
        Column {
            Slider(
                value = posMs.toFloat().coerceIn(0f, durMs.toFloat()),
                onValueChange = { scrubbing = it },
                onValueChangeFinished = {
                    scrubbing?.let { onSeek(it.toLong()) }
                    scrubbing = null
                },
                valueRange = 0f..durMs.toFloat(),
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0x38FFFFFF)),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDuration(posMs), color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                Text("-${formatDuration(remainingMs)}", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
            }
        }

        // Transport
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggleShuffle) {
                Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = if (state.shuffle) accent else Color.White.copy(alpha = 0.65f))
            }
            IconButton(onClick = onPrev) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(34.dp))
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center,
            ) {
                if (state.isBuffering) {
                    CircularProgressIndicator(color = Color.Black, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
                } else {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.Black,
                        modifier = Modifier.size(38.dp),
                    )
                }
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(34.dp))
            }
            IconButton(onClick = onCycleRepeat) {
                Icon(
                    imageVector = if (state.repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    contentDescription = "Repeat",
                    tint = if (state.repeatMode != RepeatMode.OFF) accent else Color.White.copy(alpha = 0.65f),
                )
            }
        }

        // Compact Volume slider
        Slider(
            value = state.volume,
            onValueChange = onVolumeChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White.copy(alpha = 0.85f), inactiveTrackColor = Color(0x30FFFFFF)),
            modifier = Modifier.height(26.dp),
        )

        Spacer(Modifier.height(6.dp))

        // Mode switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0x16FFFFFF))
                .border(1.dp, Color(0x18FFFFFF), RoundedCornerShape(20.dp))
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                Triple("art", "Player", Icons.Outlined.GraphicEq),
                Triple("lyrics", "Lyrics", Icons.Outlined.FormatQuote),
                Triple("queue", "Queue", Icons.Outlined.QueueMusic),
                Triple("audio", "Audio", Icons.Outlined.Tune),
            ).forEach { (id, label, icon) ->
                val active = panel == id
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) Color(0x2EFFFFFF) else Color.Transparent)
                        .clickable { panel = id }
                        .padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, contentDescription = label, tint = if (active) Color.White else Color.White.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(label, color = if (active) Color.White else Color.White.copy(alpha = 0.6f), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StatLine(key: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(key, color = SurByteColors.TextMuted, fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
