package com.surbyte.music.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.StarBorder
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.surbyte.music.data.DownloadStatus
import com.surbyte.music.media.AudioDeviceHelper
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
    onLoadSongDna: (Track) -> Unit = {},
) {
    val track = state.currentTrack ?: return
    val context = LocalContext.current
    val accent = state.accentColor
    val deepTint = state.auraSecondaryColor ?: track.secondaryColor
    var panel by remember { mutableStateOf("art") } // art | lyrics | queue | audio
    var scrubbing by remember { mutableStateOf<Float?>(null) }
    var sleepDialogOpen by remember { mutableStateOf(false) }
    var moreMenuOpen by remember { mutableStateOf(false) }
    var songDnaOpen by remember { mutableStateOf(false) }

    BackHandler {
        when {
            songDnaOpen -> songDnaOpen = false
            moreMenuOpen -> moreMenuOpen = false
            sleepDialogOpen -> sleepDialogOpen = false
            panel != "art" -> panel = "art"
            else -> onDismiss()
        }
    }

    val durMs = maxOf(state.durationMs, 1000L)
    val posMs = scrubbing?.toLong() ?: state.positionMs
    val remainingMs = (durMs - posMs).coerceAtLeast(0L)
    val progress = (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f)

    val sourceLabel = when (track.sourceId) {
        "local" -> "Local Library"
        "jellyfin" -> "Jellyfin"
        "subsonic" -> "Personal Server"
        "custom" -> "Plugin"
        "itunes" -> "30s Preview"
        "jamendo" -> "Jamendo"
        else -> "Audius HD"
    }

    // Current live synced lyric preview line (for inline Apple-style lyric teaser!)
    val posSec = posMs / 1000.0
    val activeLyricIdx = remember(state.lyrics.synced, posSec) {
        if (state.lyrics.synced.isEmpty()) -1
        else state.lyrics.synced.indexOfLast { it.timeSec <= posSec + 0.25 }
    }
    val liveLyricPreview: String = when {
        state.lyrics.synced.isNotEmpty() -> {
            val line = state.lyrics.synced.getOrNull(activeLyricIdx.coerceAtLeast(0))?.text
            line?.takeIf { it.isNotBlank() && it != "♪" } ?: "♪ Lyrics"
        }
        else -> "♪ Lyrics"
    }
    val outputDeviceName = remember(track.id, state.isPlaying) {
        AudioDeviceHelper.getActiveOutputName(context)
    }

    // 100% OPAQUE container + touch-swallow so HomeScreen behind NEVER shows or scrolls
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (state.settings.amoledBlack) Color.Black else Color(0xFF09090E))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ -> change.consume() }
            },
    ) {
        // Ambient aura base underneath
        MotionAuraBackground(
            accent = accent,
            secondary = deepTint,
            amoled = state.settings.amoledBlack,
            isPlaying = state.isPlaying,
            intensity = 1f,
        )

        // Full-bleed edge-to-edge artwork melting downward on "art" panel!
        if (panel == "art" && !track.artworkUrl.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.68f)
                    .align(Alignment.TopCenter),
            ) {
                AsyncImage(
                    model = track.artworkUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                // Smooth cinematic vertical melt gradient into extracted dark color
                val meltTarget = if (state.settings.amoledBlack) Color.Black else deepTint
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.25f),
                                0.35f to Color.Transparent,
                                0.68f to meltTarget.copy(alpha = 0.65f),
                                1.0f to if (state.settings.amoledBlack) Color.Black else meltTarget.copy(alpha = 0.98f),
                            )
                        )
                )
            }
        }

        // Bottom solid color grounding under melted artwork
        if (panel == "art") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.36f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                if (state.settings.amoledBlack) Color.Black else deepTint.copy(alpha = 0.98f),
                                if (state.settings.amoledBlack) Color.Black else Color(0xFF0A0A10),
                            )
                        )
                    )
            )
        }

        AnimatedContent(
            targetState = panel,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
            label = "npPanel",
        ) { activePanel ->
            when (activePanel) {
                "art" -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Top drag handle + "Playing from..." (swipe-down anywhere on top minimizes)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onDismiss)
                                .padding(top = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.6f))
                            )
                            Spacer(Modifier.height(7.dp))
                            Text(
                                "Playing from $sourceLabel",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        // Spacer lets the full-bleed artwork breathe cleanly
                        Spacer(Modifier.weight(1f))

                        if (state.playbackError != null) {
                            Text(
                                state.playbackError,
                                color = Color(0xFFFFCBD3),
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .padding(bottom = 8.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0x55FF334B))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }

                        // Title + Artist (left) + Circular Frosted Star & More Buttons (right)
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
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 15.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            val liked = state.favorites.any { it.id == track.id }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x2EFFFFFF))
                                    .border(1.dp, Color(0x24FFFFFF), CircleShape)
                                    .clickable { onToggleFav(track) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (liked) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "Favorite",
                                    tint = if (liked) Color.White else Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x2EFFFFFF))
                                    .border(1.dp, Color(0x24FFFFFF), CircleShape)
                                    .clickable { moreMenuOpen = true },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreHoriz,
                                    contentDescription = "More",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Always show "♪ Lyrics >" or active synced lyric line!
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { panel = "lyrics" }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = liveLyricPreview,
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open Lyrics",
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(16.dp),
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        // Sleek slim seek bar
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(20.dp)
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
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x38FFFFFF)),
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
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(formatDuration(posMs), color = Color.White.copy(alpha = 0.7f), fontSize = 11.5.sp)
                            Text("-${formatDuration(remainingMs)}", color = Color.White.copy(alpha = 0.7f), fontSize = 11.5.sp)
                        }

                        Spacer(Modifier.height(14.dp))

                        // Bold Clean Transport Controls: <<  ||  >>
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = onPrev, modifier = Modifier.size(56.dp)) {
                                Icon(Icons.Filled.FastRewind, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(40.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onTogglePlay),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (state.isBuffering) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
                                } else {
                                    Icon(
                                        imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = "Play/Pause",
                                        tint = Color.White,
                                        modifier = Modifier.size(50.dp),
                                    )
                                }
                            }
                            IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                                Icon(Icons.Filled.FastForward, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(40.dp))
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Ultra-slim inline Volume Bar (matches sleek seek bar — no thick thumb!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.VolumeDown,
                                contentDescription = "Volume down",
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(17.dp),
                            )
                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(20.dp)
                                    .pointerInput(Unit) {
                                        detectTapGestures { offset ->
                                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                            onVolumeChange(frac)
                                        }
                                    }
                                    .pointerInput(Unit) {
                                        detectHorizontalDragGestures { change, _ ->
                                            change.consume()
                                            val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                            onVolumeChange(frac)
                                        }
                                    },
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x36FFFFFF)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(state.volume.coerceIn(0f, 1f))
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.92f)),
                                    )
                                }
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Volume up",
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(17.dp),
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        // Ultra-clean 3-Icon Bottom Row + Live Connected Output Device Name
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(onClick = { panel = "lyrics" }) {
                                    Icon(Icons.Filled.FormatQuote, contentDescription = "Lyrics", tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(22.dp))
                                }
                                IconButton(onClick = { panel = "audio" }) {
                                    Icon(Icons.Filled.Headphones, contentDescription = "Audio & Output", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
                                }
                                IconButton(onClick = { panel = "queue" }) {
                                    Icon(Icons.Filled.QueueMusic, contentDescription = "Queue", tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(22.dp))
                                }
                            }
                            val footerLabel = if (state.sleepSecondsLeft > 0) {
                                "$outputDeviceName • Sleep %d:%02d".format(state.sleepSecondsLeft / 60, state.sleepSecondsLeft % 60)
                            } else if (state.stopAfterTrack) {
                                "$outputDeviceName • Stop after track"
                            } else {
                                outputDeviceName
                            }
                            Text(
                                text = footerLabel,
                                color = Color.White.copy(alpha = 0.62f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }

                "lyrics" -> {
                    // Left Phone Style: Full-Screen Giant Bold Synced Lyrics!
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.72f))
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 22.dp, vertical = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TrackArtwork(track = track, size = 44.dp, cornerRadius = 10.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artist, color = Color.White.copy(alpha = 0.65f), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(
                                onClick = { panel = "art" },
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(0x24FFFFFF)),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close Lyrics", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }

                        val fontNormal = when (state.settings.lyricsFontSize) {
                            "sm" -> 21.sp; "lg" -> 29.sp; else -> 25.sp
                        }
                        val fontActive = when (state.settings.lyricsFontSize) {
                            "sm" -> 24.sp; "lg" -> 33.sp; else -> 28.sp
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (state.lyricsLoading) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = Color.White)
                                }
                            } else if (state.lyrics.synced.isNotEmpty()) {
                                val listState = rememberLazyListState()
                                LaunchedEffect(activeLyricIdx) {
                                    if (activeLyricIdx >= 0) {
                                        listState.animateScrollToItem((activeLyricIdx - 1).coerceAtLeast(0))
                                    }
                                }
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(vertical = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(18.dp),
                                ) {
                                    itemsIndexed(state.lyrics.synced) { idx, line ->
                                        val isActive = idx == activeLyricIdx
                                        if (isActive) {
                                            val nextTime = state.lyrics.synced.getOrNull(idx + 1)?.timeSec ?: (line.timeSec + 4.0)
                                            val span = (nextTime - line.timeSec).coerceIn(0.8, 8.0)
                                            val lineFrac = ((posSec - line.timeSec) / span).toFloat().coerceIn(0f, 1f)
                                            val words = line.text.split(" ")
                                            val litCount = kotlin.math.ceil(words.size * lineFrac.toDouble()).toInt().coerceIn(1, words.size)
                                            val styled = buildAnnotatedString {
                                                words.forEachIndexed { wIdx, word ->
                                                    withStyle(
                                                        SpanStyle(
                                                            color = if (wIdx < litCount) Color.White else Color.White.copy(alpha = 0.45f)
                                                        )
                                                    ) {
                                                        append(word)
                                                        if (wIdx < words.lastIndex) append(" ")
                                                    }
                                                }
                                            }
                                            Text(
                                                text = styled,
                                                fontSize = fontActive,
                                                fontWeight = FontWeight.ExtraBold,
                                                lineHeight = (fontActive.value + 7).sp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onSeek((line.timeSec * 1000).toLong()) }
                                                    .padding(vertical = 2.dp),
                                            )
                                        } else {
                                            Text(
                                                text = line.text,
                                                color = Color.White.copy(alpha = 0.34f),
                                                fontSize = fontNormal,
                                                fontWeight = FontWeight.ExtraBold,
                                                lineHeight = (fontNormal.value + 6).sp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onSeek((line.timeSec * 1000).toLong()) }
                                                    .padding(vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                            } else if (!state.lyrics.plain.isNullOrBlank()) {
                                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                                    Text(state.lyrics.plain, color = Color.White.copy(alpha = 0.85f), fontSize = 18.sp, lineHeight = 28.sp)
                                }
                            } else {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("No lyrics found on LRCLIB for this track.", color = Color.White.copy(alpha = 0.65f), fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }

                "queue" -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.78f))
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Up Next • ${state.queue.size} tracks", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (state.queue.size > 1) {
                                    Text("Clear", color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onClearUpcoming))
                                }
                                IconButton(
                                    onClick = { panel = "art" },
                                    modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(0x24FFFFFF)),
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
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
                                        Text(qTrack.title, color = if (current) Color.White else Color.White.copy(alpha = 0.88f), fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(qTrack.artist, color = Color.White.copy(alpha = 0.6f), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (idx > 0) {
                                        IconButton(onClick = { onMoveQueue(idx, idx - 1) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Up", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    if (idx < state.queue.lastIndex) {
                                        IconButton(onClick = { onMoveQueue(idx, idx + 1) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Down", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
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
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.82f))
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Audio, EQ & Effects", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            IconButton(
                                onClick = { panel = "art" },
                                modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(0x24FFFFFF)),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0x18FFFFFF)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("Volume (${(state.volume * 100).toInt()}%)", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                            Slider(value = state.volume, onValueChange = onVolumeChange, valueRange = 0f..1f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White))
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0x18FFFFFF)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("Hardware Equalizer (Media3 DSP)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("Real Android AudioEffect engine", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                                }
                                Switch(checked = state.settings.eqEnabled, onCheckedChange = { en -> onUpdateSettings { it.copy(eqEnabled = en) } }, colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color.White))
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                EqPreset.entries.forEach { preset ->
                                    val active = state.settings.eqPreset == preset.id
                                    Box(
                                        modifier = Modifier.clip(CircleShape).background(if (active) Color.White else Color(0x1CFFFFFF)).clickable { onUpdateSettings { it.copy(eqPreset = preset.id, eqEnabled = preset != EqPreset.FLAT) } }.padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text(preset.label, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text("Bass Boost: ${(state.settings.bassBoostStrength / 10)}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Slider(value = state.settings.bassBoostStrength.toFloat(), onValueChange = { v -> onUpdateSettings { it.copy(bassBoostStrength = v.toInt()) } }, valueRange = 0f..1000f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White))
                            Text("Spatial Virtualizer: ${(state.settings.virtualizerStrength / 10)}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Slider(value = state.settings.virtualizerStrength.toFloat(), onValueChange = { v -> onUpdateSettings { it.copy(virtualizerStrength = v.toInt()) } }, valueRange = 0f..1000f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White))
                            Text("Reverb Environment", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                listOf(0 to "None", 1 to "Room", 3 to "Hall", 5 to "Large Hall", 6 to "Plate").forEach { (pid, lbl) ->
                                    val active = state.settings.reverbPreset == pid
                                    Box(
                                        modifier = Modifier.clip(CircleShape).background(if (active) Color.White else Color(0x1CFFFFFF)).clickable { onUpdateSettings { it.copy(reverbPreset = pid) } }.padding(horizontal = 11.dp, vertical = 5.dp),
                                    ) {
                                        Text(lbl, color = if (active) Color.Black else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0x18FFFFFF)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Playback Speed (${state.settings.playbackSpeed}×)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                    val active = kotlin.math.abs(state.settings.playbackSpeed - spd) < 0.01f
                                    Box(modifier = Modifier.clip(CircleShape).background(if (active) Color.White else Color(0x1CFFFFFF)).clickable { onSpeedChange(spd) }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                        Text("${spd}×", color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (state.settings.showStats) {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0x18FFFFFF)).padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("Stats for Nerds", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                StatLine("Source", sourceLabel)
                                StatLine("Audio Output", state.activeAudioFormat)
                                StatLine("Engine", "Jetpack Media3 (ExoPlayer)")
                                StatLine("Track ID", track.id)
                            }
                        }
                    }
                }
            }
        }
    }

    if (moreMenuOpen) {
        val dl = state.downloads[track.id]
        val canDownload = track.sourceId in setOf("audius", "jamendo", "subsonic", "jellyfin", "custom") && track.streamUrl.startsWith("http")
        AlertDialog(
            onDismissRequest = { moreMenuOpen = false },
            containerColor = Color(0xFF171821),
            title = {
                Column {
                    Text(track.title, color = Color.White, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${track.artist} • $sourceLabel", color = Color(0xFF9EA2B3), fontSize = 12.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (state.shuffle) Color.White else Color(0x18FFFFFF))
                                .clickable { onToggleShuffle() }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Shuffle", color = if (state.shuffle) Color.Black else Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (state.repeatMode != RepeatMode.OFF) Color.White else Color(0x18FFFFFF))
                                .clickable { onCycleRepeat() }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                when (state.repeatMode) {
                                    RepeatMode.ONE -> "Repeat: One"
                                    RepeatMode.ALL -> "Repeat: All"
                                    else -> "Repeat: Off"
                                },
                                color = if (state.repeatMode != RepeatMode.OFF) Color.Black else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        }
                    }
                    MoreRow(Icons.Filled.Info, "Song DNA & Artist Credits") {
                        moreMenuOpen = false
                        onLoadSongDna(track)
                        songDnaOpen = true
                    }
                    MoreRow(Icons.Filled.Add, "Add to Playlist / Queue") {
                        moreMenuOpen = false
                        onOpenPlaylist(track)
                    }
                    if (canDownload) {
                        MoreRow(
                            if (dl?.status == DownloadStatus.COMPLETED) Icons.Filled.DownloadDone else Icons.Filled.Download,
                            if (dl?.status == DownloadStatus.COMPLETED) "Downloaded Offline" else "Download Offline",
                        ) {
                            moreMenuOpen = false
                            if (dl == null) onDownloadTrack(track)
                        }
                    }
                    MoreRow(Icons.Filled.Share, "Share Track") {
                        moreMenuOpen = false
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Listening to \"${track.title}\" by ${track.artist} on SurByte!")
                        }
                        runCatching { context.startActivity(Intent.createChooser(send, "Share Track")) }
                    }
                    MoreRow(Icons.Filled.Tune, "Equalizer, Speed & Stats") {
                        moreMenuOpen = false
                        panel = "audio"
                    }
                    MoreRow(Icons.Filled.Bedtime, "Sleep Timer") {
                        moreMenuOpen = false
                        sleepDialogOpen = true
                    }
                    MoreRow(Icons.Filled.PlayCircle, "Open in YouTube Music") {
                        moreMenuOpen = false
                        val q = URLEncoder.encode("${track.title} ${track.artist}", "UTF-8")
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/search?q=$q"))) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { moreMenuOpen = false }) { Text("Close", color = Color.White, fontWeight = FontWeight.Bold) }
            },
        )
    }

    if (songDnaOpen) {
        AlertDialog(
            onDismissRequest = { songDnaOpen = false },
            containerColor = Color(0xFF171821),
            title = {
                Column {
                    Text("Song DNA", color = Color.White, fontWeight = FontWeight.ExtraBold)
                    Text("${track.title} • ${track.artist}", color = Color(0xFF9EA2B3), fontSize = 12.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatLine("Source", sourceLabel)
                    if (track.album.isNotBlank()) StatLine("Album", track.album)
                    if (track.genre.isNotBlank()) StatLine("Genre", track.genre)
                    StatLine("Audio Output", state.activeAudioFormat)
                    StatLine("Device", outputDeviceName)
                    Spacer(Modifier.height(4.dp))
                    Text("About ${track.artist}", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    if (state.songDnaLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else if (state.songDna != null) {
                        Text(state.songDna.artistSummary, color = Color(0xFFD2D5E0), fontSize = 12.5.sp, lineHeight = 18.sp)
                    } else {
                        Text("No public artist bio found on Wikipedia for \"${track.artist}\".", color = Color(0xFF8C90A1), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { songDnaOpen = false }) { Text("Close", color = Color.White, fontWeight = FontWeight.Bold) }
            },
        )
    }

    if (sleepDialogOpen) {
        val statusText = when {
            state.stopAfterTrack -> "Will pause at end of this track"
            state.sleepSecondsLeft > 0 -> "Stopping in %d:%02d".format(state.sleepSecondsLeft / 60, state.sleepSecondsLeft % 60)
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
                        val active = (mins == 0 && state.sleepSecondsLeft == 0 && !state.stopAfterTrack) || (mins > 0 && state.sleepMinutesLeft == mins)
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (active) Color.White else Color(0x22FFFFFF)).clickable { onSleepTimer(mins); sleepDialogOpen = false }.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(lbl, color = if (active) Color.Black else Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (state.stopAfterTrack) Color.White else Color(0x22FFFFFF)).clickable { onStopAfterTrack(!state.stopAfterTrack); sleepDialogOpen = false }.padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text("End of track", color = if (state.stopAfterTrack) Color.Black else Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { sleepDialogOpen = false }) { Text("Close", color = Color.White, fontWeight = FontWeight.Bold) }
            },
        )
    }
}

@Composable
private fun MoreRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x14FFFFFF)).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
        Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StatLine(key: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(key, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
