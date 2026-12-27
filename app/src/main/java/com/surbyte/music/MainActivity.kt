package com.surbyte.music

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.surbyte.music.media.SurBytePlaybackService
import com.surbyte.music.model.AppTab
import com.surbyte.music.state.SurByteViewModel
import com.surbyte.music.ui.components.FloatingMiniPlayer
import com.surbyte.music.ui.components.YouTubeEmbedDialog
import com.surbyte.music.ui.screens.ExploreScreen
import com.surbyte.music.ui.screens.HomeScreen
import com.surbyte.music.ui.screens.LibraryScreen
import com.surbyte.music.ui.screens.NowPlayingScreen
import com.surbyte.music.ui.screens.SearchScreen
import com.surbyte.music.ui.screens.SettingsScreen
import com.surbyte.music.ui.theme.SurByteColors
import com.surbyte.music.ui.theme.SurByteTheme

class MainActivity : ComponentActivity() {
    private val vm: SurByteViewModel by viewModels()

    private val notifLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private val audioPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.refreshLocalLibrary()
    }

    fun requestAudioPermission() {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        audioPermLauncher.launch(perm)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (intent?.getBooleanExtra(SurBytePlaybackService.EXTRA_OPEN_NOW_PLAYING, false) == true) {
            vm.setNowPlayingOpen(true)
        }
        setContent {
            val state by vm.state.collectAsState()
            SurByteTheme(accent = state.accentColor, amoled = state.settings.amoledBlack) {
                SurByteRoot(vm = vm, onRequestAudioPermission = ::requestAudioPermission)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(SurBytePlaybackService.EXTRA_OPEN_NOW_PLAYING, false)) {
            vm.setNowPlayingOpen(true)
        }
    }
}

@Composable
private fun SurByteRoot(
    vm: SurByteViewModel,
    onRequestAudioPermission: () -> Unit,
) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val accent = state.accentColor
    val ambientTop = if (state.settings.amoledBlack) Color.Black else (state.currentTrack?.secondaryColor ?: Color(0xFF280E18))
    val baseBg = if (state.settings.amoledBlack) Color.Black else SurByteColors.Bg

    // Fix: Android edge-swipe / back button no longer kills the whole app!
    BackHandler {
        when {
            state.playlistSheetOpen -> vm.closePlaylistSheet()
            state.updatePopupOpen -> vm.closeUpdatePopup()
            state.youtubeEmbedTrack != null -> vm.closeYouTubeEmbed()
            state.settingsOpen -> vm.setSettingsOpen(false)
            state.nowPlayingOpen -> vm.setNowPlayingOpen(false)
            state.activeTab != AppTab.HOME -> vm.setTab(AppTab.HOME)
            state.isPlaying -> activity?.moveTaskToBack(true)
            else -> activity?.moveTaskToBack(true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ambientTop, baseBg, baseBg)))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            when (state.activeTab) {
                AppTab.HOME -> HomeScreen(
                    state = state,
                    onSelectGenre = vm::selectHomeGenre,
                    onPlay = vm::playTrack,
                    onToggleFav = vm::toggleFavorite,
                    onOpenPlaylist = vm::openPlaylistSheet,
                    onOpenSettings = { vm.setSettingsOpen(true) },
                    onRetry = { vm.loadHome() },
                )

                AppTab.EXPLORE -> ExploreScreen(
                    state = state,
                    onLoadExplore = vm::loadExplore,
                    onPlay = vm::playTrack,
                    onToggleFav = vm::toggleFavorite,
                    onOpenPlaylist = vm::openPlaylistSheet,
                    onOpenSettings = { vm.setSettingsOpen(true) },
                )

                AppTab.SEARCH -> SearchScreen(
                    state = state,
                    onQueryChange = vm::updateSearchQuery,
                    onSubmitSearch = vm::addRecentSearch,
                    onRemoveRecent = vm::removeRecentSearch,
                    onClearRecent = vm::clearRecentSearches,
                    onTogglePreviews = vm::setIncludePreviews,
                    onLoadMore = vm::loadMoreSearch,
                    onPlay = vm::playTrack,
                    onToggleFav = vm::toggleFavorite,
                    onOpenPlaylist = vm::openPlaylistSheet,
                    onOpenYouTubeEmbed = { vid -> vm.openYouTubeVideo(vid) },
                    onBack = { vm.setTab(AppTab.HOME) },
                )

                AppTab.LIBRARY -> LibraryScreen(
                    state = state,
                    onPlay = vm::playTrack,
                    onToggleFav = vm::toggleFavorite,
                    onOpenPlaylistSheet = vm::openPlaylistSheet,
                    onRenamePlaylist = vm::renamePlaylist,
                    onDeletePlaylist = vm::deletePlaylist,
                    onRemoveFromPlaylist = vm::toggleTrackInPlaylist,
                    onOpenSettings = { vm.setSettingsOpen(true) },
                    onRequestAudioPermission = onRequestAudioPermission,
                    onRefreshLocal = vm::refreshLocalLibrary,
                    onToggleExcludeFolder = vm::toggleExcludedFolder,
                )
            }
        }

        // Bottom dock: fade scrim + MiniPlayer + 4-tab bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, baseBg.copy(alpha = 0.92f), baseBg)
                    )
                )
                .navigationBarsPadding()
                .padding(bottom = 8.dp, top = 16.dp),
        ) {
            state.currentTrack?.let { track ->
                FloatingMiniPlayer(
                    track = track,
                    isPlaying = state.isPlaying,
                    isBuffering = state.isBuffering,
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    accent = accent,
                    errorText = state.playbackError,
                    onOpen = { vm.setNowPlayingOpen(true) },
                    onTogglePlay = vm::togglePlayPause,
                    onNext = vm::skipNext,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(62.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xF0101019))
                    .border(1.dp, Color(0x1EFFFFFF), RoundedCornerShape(24.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(
                    Triple(AppTab.HOME, Icons.Filled.Home, Icons.Outlined.Home),
                    Triple(AppTab.EXPLORE, Icons.Filled.Explore, Icons.Outlined.Explore),
                    Triple(AppTab.SEARCH, Icons.Filled.Search, Icons.Outlined.Search),
                    Triple(AppTab.LIBRARY, Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
                ).forEach { (tab, activeIcon, icon) ->
                    val selected = state.activeTab == tab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { vm.setTab(tab) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = if (selected) activeIcon else icon,
                            contentDescription = tab.label,
                            tint = if (selected) accent else SurByteColors.TextMuted,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = tab.label,
                            color = if (selected) accent else SurByteColors.TextMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Full-screen Now Playing
        if (state.nowPlayingOpen && state.currentTrack != null) {
            NowPlayingScreen(
                state = state,
                onDismiss = { vm.setNowPlayingOpen(false) },
                onTogglePlay = vm::togglePlayPause,
                onNext = vm::skipNext,
                onPrev = vm::skipPrevious,
                onSeek = vm::seekTo,
                onToggleShuffle = vm::toggleShuffle,
                onCycleRepeat = vm::cycleRepeat,
                onToggleFav = vm::toggleFavorite,
                onOpenPlaylist = vm::openPlaylistSheet,
                onJumpQueue = vm::jumpToQueue,
                onMoveQueue = vm::moveInQueue,
                onRemoveQueue = vm::removeFromQueue,
                onClearUpcoming = vm::clearUpcomingQueue,
                onVolumeChange = vm::setVolume,
                onSpeedChange = vm::setPlaybackSpeed,
                onSleepTimer = vm::setSleepTimer,
                onStopAfterTrack = vm::setStopAfterTrack,
                onUpdateSettings = vm::updateSettings,
            )
        }

        // Full Settings Screen
        if (state.settingsOpen) {
            SettingsScreen(
                state = state,
                onDismiss = { vm.setSettingsOpen(false) },
                onUpdateSettings = vm::updateSettings,
                onClearHistory = vm::clearHistory,
                onClearSearches = vm::clearRecentSearches,
                onResetSettings = vm::resetSettings,
                onCheckUpdates = { vm.checkForUpdates(silent = false) },
                onExportBackup = vm::exportBackupJson,
                onImportBackup = vm::importBackupJson,
                onCheckSources = vm::runSourceHealthChecks,
                onOpenLocalLibrary = { vm.setTab(AppTab.LIBRARY) },
            )
        }

        // Add-to-Playlist Dialog
        if (state.playlistSheetOpen) {
            var newName by remember { mutableStateOf("") }
            val targetTrack = state.playlistSheetTrack
            AlertDialog(
                onDismissRequest = vm::closePlaylistSheet,
                containerColor = Color(0xFF151521),
                title = {
                    Text(if (targetTrack != null) "Add to Playlist" else "New Playlist", color = Color.White, fontWeight = FontWeight.ExtraBold)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            placeholder = { Text("Playlist name...", color = SurByteColors.TextMuted) },
                            singleLine = true,
                        )
                        Button(
                            onClick = {
                                if (newName.isNotBlank()) {
                                    vm.createPlaylist(newName, targetTrack)
                                    newName = ""
                                    if (targetTrack == null) vm.closePlaylistSheet()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Create Playlist", fontWeight = FontWeight.Bold)
                        }
                        if (targetTrack != null) {
                            state.playlists.forEach { pl ->
                                val included = pl.tracks.any { it.id == targetTrack.id }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0x14FFFFFF))
                                        .clickable { vm.toggleTrackInPlaylist(pl.id, targetTrack) }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("${pl.name} (${pl.tracks.size})", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    if (included) Icon(Icons.Filled.Check, contentDescription = null, tint = accent)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = vm::closePlaylistSheet) {
                        Text("Done", color = accent, fontWeight = FontWeight.Bold)
                    }
                },
            )
        }

        // Official YouTube Embedded Player Dialog
        state.youtubeEmbedTrack?.let { yt ->
            val vid = yt.id.removePrefix("yt_")
            YouTubeEmbedDialog(
                videoId = vid,
                title = yt.title,
                subtitle = yt.artist,
                onDismiss = vm::closeYouTubeEmbed,
            )
        }

        // In-App GitHub Update Dialog
        if (state.updatePopupOpen && state.availableUpdate != null) {
            val upd = state.availableUpdate!!
            AlertDialog(
                onDismissRequest = vm::closeUpdatePopup,
                containerColor = Color(0xFF151521),
                title = { Text("SurByte v${upd.latestVersion} Available!", color = Color.White, fontWeight = FontWeight.ExtraBold) },
                text = {
                    Text(
                        "Current: v${upd.currentVersion} → New: v${upd.latestVersion}\n\n${upd.releaseNotes.take(400)}",
                        color = SurByteColors.TextSecondary,
                        fontSize = 13.sp,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(upd.apkDownloadUrl ?: upd.releaseUrl)))
                            }
                            vm.closeUpdatePopup()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                    ) {
                        Text("Download APK", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = vm::closeUpdatePopup) { Text("Later", color = SurByteColors.TextSecondary) }
                },
            )
        }
    }
}
