package com.surbyte.music.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.surbyte.music.data.DownloadStatus
import com.surbyte.music.model.AppSettings
import com.surbyte.music.model.EqPreset
import com.surbyte.music.model.RepeatMode
import com.surbyte.music.model.Track
import com.surbyte.music.state.UiState
import com.surbyte.music.ui.components.EqBars
import com.surbyte.music.ui.components.MotionAuraBackground
import com.surbyte.music.ui.components.PulseVisualizer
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
    onDownloadTrack: (Track) -> Unit = {},
) {
    val track = state.currentTrack ?: return
    val context = LocalContext.current
    val accent = state.accentColor
    var panel by remember { mutableStateOf("art") } // art | lyrics | queue | audio
    var scrubbing by remember { mutableStateOf<Float?>(null) }
    var sleepDialogOpen by remember { mutableStateOf(false) }

    // Swipe-back closes dialogs / sub-panels first, then collapses Now Playing to MiniPlayer
    BackHandler {
        when {
            sleepDialogOpen -> sleepDialogOpen = false
            panel != "art" -> panel = "art"
            else -> onDismiss()
        }
    }

    val artScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.96f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "artScale",
    )

    val durMs = maxOf(state.durationMs, 1000L)
    val posMs = scrubbing?.toLong() ?: state.positionMs
    val progress = (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f)

    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    fun cycleSpeed() {
        val curIdx = speeds.indexOfFirst { kotlin.math.abs(it - state.settings.playbackSpeed) < 0.05f }
        val next = speeds[(curIdx + 1) % speeds.size]
        onSpeedChange(next)
    }
    fun formatSpeed(s: Float): String = if (kotlin.math.abs(s - s.toInt()) < 0.01f) "${s.toInt()}x" else "${s}x"

    val sourceLabel = when (track.sourceId) {
        "local" -> "Local Audio"
        "jellyfin" -> "Jellyfin Server"
        "subsonic" -> "Personal Server"
        "custom" -> "Custom Plugin"
        "itunes" -> "30s Preview"
        "jamendo" -> "Jamendo CC"
        else -> "Audius HD"
    }

    // 100% OPAQUE living radial aura background (ZERO Home page bleed-through!)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (state.settings.amoledBlack) Color.Black else Color(0xFF0A0A10))
            // Swallow ALL taps, presses & vertical drags so HomeScreen behind NEVER scrolls!
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ -> change.consume() }
            },
    ) {
        MotionAuraBackground(
            accent = track.accentColor,
            secondary = track.secondaryColor,
            amoled = state.settings.amoledBlack,
            isPlaying = state.isPlaying,
            intensity = 1.0f,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Minimal header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0x22FFFFFF))
                        .clickable {
                            if (panel != "art") panel = "art" else onDismiss()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Minimize",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Text(
                    if (panel == "art") "Now Playing" else panel.replaceFirstChar { it.uppercase() },
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.size(38.dp))
            }

            // Main center stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (panel) {
                    "art" -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            TrackArtwork(
                                track = track,
                                size = 312.dp,
                                cornerRadius = 22.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .scale(artScale),
                            )
                            if (state.playbackError != null) {
                                Text(
                                    state.playbackError,
                                    color = Color(0xFFFFCBD3),
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x44FF5C6C))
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
                                CircularProgressIndicator(color = Color.White)
                                Text("Searching synced lyrics...", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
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
                                        color = if (isActive) Color.White else Color.White.copy(alpha = if (idx < activeIdx) 0.44f else 0.34f),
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
                                Text(state.lyrics.plain, color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp, lineHeight = 26.sp)
                            }
                        } else {
                            Text("No lyrics found on LRCLIB for this track.", color = Color.White.copy(alpha = 0.65f), fontSize = 13.5.sp)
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
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (state.queue.size > 1) {
                                    Text(
                                        "Clear Up Next",
                                        color = Color.White,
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
                                            .background(if (current) Color(0x2AFFFFFF) else Color(0x14FFFFFF))
                                            .border(1.dp, if (current) Color.White.copy(alpha = 0.45f) else Color.Transparent, RoundedCornerShape(14.dp))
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
                                            Text(qTrack.title, color = if (current) Color.White else Color.White.copy(alpha = 0.9f), fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(qTrack.artist, color = Color.White.copy(alpha = 0.6f), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (idx > 0) {
                                            IconButton(onClick = { onMoveQueue(idx, idx - 1) }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        if (idx < state.queue.lastIndex) {
                                            IconButton(onClick = { onMoveQueue(idx, idx + 1) }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        if (!current) {
                                            IconButton(onClick = { onRemoveQueue(idx) }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Filled.Close, contentDescription = "Remove", tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(16.dp))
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
                            // Volume control cleanly tucked inside Audio panel
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0x18FFFFFF))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("Volume (${(state.volume * 100).toInt()}%)", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                Slider(
                                    value = state.volume,
                                    onValueChange = onVolumeChange,
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White),
                                )
                            }

                            // Hardware Equalizer
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0x18FFFFFF))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text("Hardware Equalizer (Media3 DSP)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("Real Android AudioEffect engine", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                                    }
                                    Switch(
                                        checked = state.settings.eqEnabled,
                                        onCheckedChange = { en -> onUpdateSettings { it.copy(eqEnabled = en) } },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color.White),
                                    )
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    EqPreset.entries.forEach { preset ->
                                        val active = state.settings.eqPreset == preset.id
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (active) Color.White else Color(0x1CFFFFFF))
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
                                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White),
                                )
                                Text("Spatial Virtualizer: ${(state.settings.virtualizerStrength / 10)}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Slider(
                                    value = state.settings.virtualizerStrength.toFloat(),
                                    onValueChange = { v -> onUpdateSettings { it.copy(virtualizerStrength = v.toInt()) } },
                                    valueRange = 0f..1000f,
                                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White),
                                )
                                Text("Reverb Environment", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    listOf(0 to "None", 1 to "Room", 3 to "Hall", 5 to "Large Hall", 6 to "Plate").forEach { (pid, lbl) ->
                                        val active = state.settings.reverbPreset == pid
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (active) Color.White else Color(0x1CFFFFFF))
                                                .clickable { onUpdateSettings { it.copy(reverbPreset = pid) } }
                                                .padding(horizontal = 11.dp, vertical = 5.dp),
                                        ) {
                                            Text(lbl, color = if (active) Color.Black else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            // Speed & Sleep Timer
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0x18FFFFFF))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Playback Speed (${formatSpeed(state.settings.playbackSpeed)})", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                        val active = kotlin.math.abs(state.settings.playbackSpeed - spd) < 0.01f
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (active) Color.White else Color(0x1CFFFFFF))
                                                .clickable { onSpeedChange(spd) }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Text(formatSpeed(spd), color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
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
                                                .background(if (active) Color.White else Color(0x1CFFFFFF))
                                                .clickable { onSleepTimer(m) }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Text(label, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (state.stopAfterTrack) Color.White else Color(0x1CFFFFFF))
                                            .clickable { onStopAfterTrack(!state.stopAfterTrack) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text("End of track", color = if (state.stopAfterTrack) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (state.settings.showStats) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color(0x18FFFFFF))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text("Stats for Nerds", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                    StatLine("Source", sourceLabel)
                                    StatLine("Audio Output", state.activeAudioFormat)
                                    StatLine("Engine", "Jetpack Media3 (ExoPlayer)")
                                    StatLine("Speed", formatSpeed(state.settings.playbackSpeed))
                                    StatLine("Track ID", track.id)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0x2EFF334B))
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
                                        Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Source pill right below artwork (matches screenshot 2)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x24FFFFFF))
                        .clickable {
                            if (track.sourceId == "itunes") {
                                val q = URLEncoder.encode("${track.title} ${track.artist}", "UTF-8")
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/search?q=$q")))
                                }
                            } else {
                                panel = if (panel == "lyrics") "art" else "lyrics"
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GraphicEq,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        if (track.sourceId == "itunes") "30s Preview • Full on YT Music" else "$sourceLabel • SurByte",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                // Live Sleep Timer countdown pill whenever active!
                if (state.sleepSecondsLeft > 0 || state.stopAfterTrack) {
                    val m = state.sleepSecondsLeft / 60
                    val sec = state.sleepSecondsLeft % 60
                    val label = if (state.stopAfterTrack) "End of track" else "%d:%02d".format(m, sec)
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { sleepDialogOpen = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Filled.Bedtime, contentDescription = null, tint = Color.Black, modifier = Modifier.size(13.dp))
                        Text(label, color = Color.Black, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            // Track Title + Artist (left) + White Rounded-Square Action Buttons (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        track.title,
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        track.artist,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x28FFFFFF))
                        .clickable {
                            val shareText = "Listening to \"${track.title}\" by ${track.artist} on SurByte!"
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching { context.startActivity(Intent.createChooser(send, "Share Track")) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Share", tint = Color.White, modifier = Modifier.size(19.dp))
                }
                val dl = state.downloads[track.id]
                val canDownload = track.sourceId in setOf("audius", "jamendo", "subsonic", "jellyfin", "custom") && track.streamUrl.startsWith("http")
                if (canDownload) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (dl?.status == DownloadStatus.COMPLETED) Color(0xFF34D399) else Color(0x28FFFFFF))
                            .clickable { if (dl == null) onDownloadTrack(track) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (dl?.status == DownloadStatus.COMPLETED) Icons.Filled.DownloadDone else Icons.Filled.Download,
                            contentDescription = "Download",
                            tint = if (dl?.status == DownloadStatus.COMPLETED) Color.Black else Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .clickable { onOpenPlaylist(track) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add to playlist", tint = Color.Black, modifier = Modifier.size(21.dp))
                }
                val liked = state.favorites.any { it.id == track.id }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .clickable { onToggleFav(track) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (liked) SurByteColors.Red else Color.Black,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            if (state.settings.showVisualizer) {
                Spacer(Modifier.height(10.dp))
                PulseVisualizer(isPlaying = state.isPlaying, color = Color.White)
                Spacer(Modifier.height(6.dp))
            } else {
                Spacer(Modifier.height(16.dp))
            }

            // Sleek slim custom seek bar (NO clunky vertical-bar Material3 thumb!)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .pointerInput(durMs) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onSeek((frac * durMs).toLong())
                        }
                    }
                    .pointerInput(durMs) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                scrubbing?.let { onSeek(it.toLong()) }
                                scrubbing = null
                            },
                            onDragCancel = { scrubbing = null },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                scrubbing = frac * durMs.toFloat()
                            },
                        )
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Color(0x36FFFFFF)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Color.White),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(formatDuration(posMs), color = Color.White.copy(alpha = 0.85f), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                Text(formatDuration(durMs), color = Color.White.copy(alpha = 0.85f), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            }

            Spacer(Modifier.height(16.dp))

            // -15s | Speed | +30s strip (matches Screenshot 2!)
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "-15s",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSeek((posMs - 15_000L).coerceAtLeast(0L)) }
                        .padding(vertical = 6.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Text(
                    formatSpeed(state.settings.playbackSpeed),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .weight(1.12f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { cycleSpeed() }
                        .padding(vertical = 6.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Text(
                    "+30s",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSeek((posMs + 30_000L).coerceAtMost(durMs)) }
                        .padding(vertical = 6.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }

            // Big chunky rounded-square Transport Buttons (exact signature style of Screenshot 2!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(74.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0x30FFFFFF))
                        .clickable(onClick = onPrev),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(32.dp))
                }
                Box(
                    modifier = Modifier
                        .weight(1.12f)
                        .height(82.dp)
                        .clip(RoundedCornerShape(28.dp))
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
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(74.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0x30FFFFFF))
                        .clickable(onClick = onNext),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(32.dp))
                }
            }

            Spacer(Modifier.height(18.dp))

            // Clean bottom circular icon bar (matches Screenshot 2!)
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    BottomRoundIcon(
                        icon = Icons.Filled.QueueMusic,
                        contentDescription = "Queue",
                        active = panel == "queue",
                        onClick = { panel = if (panel == "queue") "art" else "queue" },
                    )
                    BottomRoundIcon(
                        icon = Icons.Filled.FormatQuote,
                        contentDescription = "Lyrics",
                        active = panel == "lyrics",
                        onClick = { panel = if (panel == "lyrics") "art" else "lyrics" },
                    )
                    BottomRoundIcon(
                        icon = Icons.Filled.Bedtime,
                        contentDescription = "Sleep Timer",
                        active = state.sleepSecondsLeft > 0 || state.stopAfterTrack,
                        onClick = { sleepDialogOpen = true },
                    )
                    BottomRoundIcon(
                        icon = Icons.Filled.Shuffle,
                        contentDescription = "Shuffle",
                        active = state.shuffle,
                        onClick = onToggleShuffle,
                    )
                    BottomRoundIcon(
                        icon = if (state.repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                        contentDescription = "Repeat",
                        active = state.repeatMode != RepeatMode.OFF,
                        onClick = onCycleRepeat,
                    )
                }

                // Crisp solid white circular "More / Audio EQ" button (matches Screenshot 2!)
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (panel == "audio") accent else Color.White)
                        .clickable { panel = if (panel == "audio") "art" else "audio" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Audio & More",
                        tint = Color.Black,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }

    if (sleepDialogOpen) {
        val statusText = when {
            state.stopAfterTrack -> "Will pause at end of this track"
            state.sleepSecondsLeft > 0 -> {
                val m = state.sleepSecondsLeft / 60
                val sec = state.sleepSecondsLeft % 60
                "Stopping in %d:%02d".format(m, sec)
            }
            else -> "Pause playback automatically"
        }
        AlertDialog(
            onDismissRequest = { sleepDialogOpen = false },
            containerColor = Color(0xFF171821),
            title = {
                Column {
                    Text("Sleep Timer", color = Color.White, fontWeight = FontWeight.ExtraBold)
                    Text(statusText, color = Color(0xFF9EA2B3), fontSize = 12.5.sp)
                }
            },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Off", 1 to "1 min", 5 to "5 min", 10 to "10 min", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "60 min").forEach { (mins, lbl) ->
                        val active = (mins == 0 && state.sleepSecondsLeft == 0 && !state.stopAfterTrack) ||
                            (mins > 0 && state.sleepMinutesLeft == mins)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) Color.White else Color(0x22FFFFFF))
                                .clickable {
                                    onSleepTimer(mins)
                                    sleepDialogOpen = false
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(lbl, color = if (active) Color.Black else Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (state.stopAfterTrack) Color.White else Color(0x22FFFFFF))
                            .clickable {
                                onStopAfterTrack(!state.stopAfterTrack)
                                sleepDialogOpen = false
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text("End of track", color = if (state.stopAfterTrack) Color.Black else Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { sleepDialogOpen = false }) {
                    Text("Close", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
private fun BottomRoundIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (active) Color(0x40FFFFFF) else Color(0x16FFFFFF))
            .border(1.dp, if (active) Color.White.copy(alpha = 0.7f) else Color(0x28FFFFFF), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun StatLine(key: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(key, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
