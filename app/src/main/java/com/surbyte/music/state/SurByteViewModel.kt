package com.surbyte.music.state

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.surbyte.music.data.AudiusApi
import com.surbyte.music.data.DownloadEntry
import com.surbyte.music.data.DownloadManager
import com.surbyte.music.data.LyricsApi
import com.surbyte.music.data.PrefsStore
import com.surbyte.music.data.ScrobbleApi
import com.surbyte.music.data.SongDnaApi
import com.surbyte.music.data.SongDnaInfo
import com.surbyte.music.data.UpdaterApi
import com.surbyte.music.media.SurBytePlaybackService
import com.surbyte.music.model.AccentMode
import com.surbyte.music.model.AppSettings
import com.surbyte.music.model.AppTab
import com.surbyte.music.model.EqPreset
import com.surbyte.music.model.HomeShelves
import com.surbyte.music.model.LyricsResult
import com.surbyte.music.model.Playlist
import com.surbyte.music.model.RepeatMode
import com.surbyte.music.model.ReplayStats
import com.surbyte.music.model.Track
import com.surbyte.music.model.UpdateInfo
import com.surbyte.music.source.PodcastApi
import com.surbyte.music.source.SourceHealth
import com.surbyte.music.source.SourceRegistry
import com.surbyte.music.ui.components.ArtworkPaletteExtractor
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch

data class UiState(
    val activeTab: AppTab = AppTab.HOME,
    val selectedHomeGenre: String = "All",
    val homeShelves: HomeShelves = HomeShelves(),
    val homeGenreTracks: List<Track> = emptyList(),
    val homeLoading: Boolean = true,
    val homeRefreshing: Boolean = false,
    val homeError: String? = null,

    val exploreTime: String = "week",
    val exploreGenre: String = "All",
    val exploreMoodLabel: String? = null,
    val exploreTracks: List<Track> = emptyList(),
    val exploreLoading: Boolean = false,
    val exploreRefreshing: Boolean = false,
    val exploreError: String? = null,

    val searchQuery: String = "",
    val searchFilter: String = "All",
    val searchResults: List<Track> = emptyList(),
    val searchLoading: Boolean = false,
    val searchLoadingMore: Boolean = false,
    val searchHasMore: Boolean = false,
    val searchError: String? = null,

    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val volume: Float = 0.94f,
    val playbackError: String? = null,
    val activeAudioFormat: String = "Auto",
    val auraAccentColor: Color? = null,
    val auraSecondaryColor: Color? = null,

    val sleepMinutesLeft: Int? = null,
    val sleepSecondsLeft: Int = 0,
    val stopAfterTrack: Boolean = false,

    val lyrics: LyricsResult = LyricsResult(),
    val lyricsLoading: Boolean = false,
    val songDna: SongDnaInfo? = null,
    val songDnaLoading: Boolean = false,
    val importingPlaylist: Boolean = false,

    val favorites: List<Track> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val history: List<Track> = emptyList(),
    val localTracks: List<Track> = emptyList(),
    val localFolders: List<String> = emptyList(),
    val hasLocalPermission: Boolean = false,
    val localScanning: Boolean = false,
    val sourceHealth: List<SourceHealth> = emptyList(),
    val checkingSources: Boolean = false,
    val downloads: Map<String, DownloadEntry> = emptyMap(),
    val downloadStorageBytes: Long = 0L,
    val playCounts: Map<String, Int> = emptyMap(),
    val recentSearches: List<String> = emptyList(),
    val settings: AppSettings = AppSettings(),

    val nowPlayingOpen: Boolean = false,
    val settingsOpen: Boolean = false,
    val playlistSheetTrack: Track? = null,
    val playlistSheetOpen: Boolean = false,
    val youtubeEmbedTrack: Track? = null,

    val availableUpdate: UpdateInfo? = null,
    val updatePopupOpen: Boolean = false,
    val checkingUpdate: Boolean = false,
    val updateStatusMsg: String? = null,
) {
    val currentTrack: Track?
        get() = queue.getOrNull(currentIndex)

    val accentColor: Color
        get() = if (settings.accentMode == AccentMode.DYNAMIC.id) {
            auraAccentColor ?: currentTrack?.accentColor ?: Color(0xFFFF334B)
        } else {
            Color(AccentMode.fromId(settings.accentMode).hex)
        }

    val mostPlayed: List<Track>
        get() = (history + favorites)
            .distinctBy { it.id }
            .filter { (playCounts[it.id] ?: 0) > 0 }
            .sortedByDescending { playCounts[it.id] ?: 0 }

    val replayStats: ReplayStats
        get() {
            val all = (history + favorites).distinctBy { it.id }
            val topTrack = all.maxByOrNull { playCounts[it.id] ?: 0 }
                ?.takeIf { (playCounts[it.id] ?: 0) > 0 }
            val artistScores = mutableMapOf<String, Int>()
            val genreScores = mutableMapOf<String, Int>()
            all.forEach { t ->
                val c = playCounts[t.id] ?: 0
                if (c > 0) {
                    artistScores[t.artist] = (artistScores[t.artist] ?: 0) + c
                    if (t.genre.isNotBlank()) {
                        genreScores[t.genre] = (genreScores[t.genre] ?: 0) + c
                    }
                }
            }
            return ReplayStats(
                totalPlays = playCounts.values.sum(),
                topTrack = topTrack,
                topArtist = artistScores.maxByOrNull { it.value }?.key.orEmpty(),
                topGenre = genreScores.maxByOrNull { it.value }?.key.orEmpty(),
                playCounts = playCounts,
            )
        }
}

class SurByteViewModel(application: Application) : AndroidViewModel(application) {
    private val store = PrefsStore(application)
    val sources = SourceRegistry(application)
    val downloadManager = DownloadManager(application, viewModelScope)
    private val initialSettings = store.loadSettings()

    private val _state = MutableStateFlow(
        UiState(
            selectedHomeGenre = initialSettings.defaultHomeGenre.ifBlank { "All" },
            favorites = store.loadFavorites(),
            playlists = store.loadPlaylists(),
            history = store.loadHistory(),
            playCounts = store.loadPlayCounts(),
            recentSearches = store.loadRecentSearches(),
            settings = initialSettings,
        )
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var searchJob: Job? = null
    private var lyricsJob: Job? = null
    private var radioJob: Job? = null
    private var tickerJob: Job? = null
    private var sleepJob: Job? = null
    private var lastScrobbledId: String? = null

    init {
        connectController()
        // Instant 0ms Home render from cached tracks while fresh catalog loads in background
        val cachedHome = store.loadHomeTrendingCache()
        if (cachedHome.isNotEmpty()) {
            _state.update {
                it.copy(
                    homeShelves = it.homeShelves.copy(trending = cachedHome),
                    homeLoading = false,
                )
            }
        }
        viewModelScope.launch {
            downloadManager.downloads.collect { map ->
                _state.update { it.copy(downloads = map, downloadStorageBytes = downloadManager.totalStorageBytes()) }
            }
        }
        loadHome(initialSettings.defaultHomeGenre.ifBlank { "All" })
        loadExplore("All", "week", null)
        refreshLocalLibrary()
        if (initialSettings.autoCheckUpdates) {
            viewModelScope.launch {
                delay(2800)
                checkForUpdates(silent = true)
            }
        }
    }

    private fun connectController() {
        viewModelScope.launch {
            runCatching {
                val app = getApplication<Application>()
                val token = SessionToken(app, ComponentName(app, SurBytePlaybackService::class.java))
                val ctrl = MediaController.Builder(app, token).buildAsync().await()
                controller = ctrl
                ctrl.volume = _state.value.volume
                ctrl.addListener(playerListener)
                // Restore last played queue & position when enabled (never auto-blasts audio)
                if (_state.value.settings.resumeOnLaunch && _state.value.queue.isEmpty()) {
                    val (savedQ, savedIdx, savedPos) = store.loadLastQueue()
                    if (savedQ.isNotEmpty() && savedIdx in savedQ.indices) {
                        _state.update {
                            it.copy(
                                queue = savedQ,
                                currentIndex = savedIdx,
                                positionMs = savedPos,
                                durationMs = savedQ[savedIdx].durationSec * 1000L,
                            )
                        }
                        ctrl.setMediaItems(savedQ.map { it.toMediaItem() }, savedIdx, savedPos)
                        ctrl.prepare()
                    }
                }
                startPositionTicker()
            }.onFailure { e ->
                _state.update { it.copy(playbackError = e.message) }
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val ctrl = controller
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING && !(ctrl?.isPlaying ?: false),
                    durationMs = ctrl?.duration?.takeIf { d -> d > 0 } ?: it.durationMs,
                )
            }
            if (playbackState == Player.STATE_ENDED && _state.value.stopAfterTrack) {
                _state.update { it.copy(stopAfterTrack = false) }
                controller?.pause()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val ctrl = controller ?: return
            val stopNow = _state.value.stopAfterTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
            if (stopNow) {
                _state.update { it.copy(stopAfterTrack = false) }
                ctrl.pause()
                return
            }
            val newIdx = ctrl.currentMediaItemIndex
            val track = _state.value.queue.getOrNull(newIdx)
            _state.update {
                it.copy(
                    currentIndex = newIdx,
                    durationMs = (track?.durationSec ?: 0) * 1000L,
                    positionMs = 0L,
                    playbackError = null,
                )
            }
            if (track != null) {
                recordHistory(track)
                fetchLyricsFor(track)
                extractAuraPalette(track)
                if (newIdx >= _state.value.queue.size - 2) {
                    appendDiverseRadio(track)
                }
                val token = _state.value.settings.listenBrainzToken
                if (token.isNotBlank()) {
                    viewModelScope.launch { ScrobbleApi.submitNowPlaying(track, token) }
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update { it.copy(playbackError = error.localizedMessage ?: "Audio stream error") }
        }
    }

    private fun startPositionTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            var tickCount = 0
            while (true) {
                val ctrl = controller
                if (ctrl != null) {
                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    val dur = ctrl.duration.takeIf { it > 0 } ?: ((_state.value.currentTrack?.durationSec ?: 0) * 1000L)
                    val sleepSecs = SurBytePlaybackService.remainingSleepSeconds()
                    val sleepStop = SurBytePlaybackService.sleepStopAfterTrack
                    _state.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            isPlaying = ctrl.isPlaying,
                            activeAudioFormat = SurBytePlaybackService.activeAudioFormatSummary,
                            sleepSecondsLeft = sleepSecs,
                            sleepMinutesLeft = if (sleepSecs > 0) ((sleepSecs + 59) / 60) else null,
                            stopAfterTrack = sleepStop,
                        )
                    }
                    // Periodically persist playback position every 5s
                    tickCount += 1
                    if (tickCount % 10 == 0 && _state.value.queue.isNotEmpty()) {
                        store.saveLastQueue(_state.value.queue, _state.value.currentIndex, pos)
                    }
                    // Submit ListenBrainz scrobble after 35s of listening
                    val t = _state.value.currentTrack
                    val token = _state.value.settings.listenBrainzToken
                    if (t != null && token.isNotBlank() && pos > 35_000L && lastScrobbledId != t.id) {
                        lastScrobbledId = t.id
                        launch { ScrobbleApi.submitListen(t, token) }
                    }
                }
                delay(500)
            }
        }
    }

    private fun Track.toMediaItem(): MediaItem =
        MediaItem.Builder()
            .setMediaId(id)
            .setUri(streamUrl)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setGenre(genre)
                    .setArtworkUri(artworkUrl?.let(Uri::parse))
                    .build()
            )
            .build()

    fun setTab(tab: AppTab) {
        _state.update { it.copy(activeTab = tab) }
    }

    fun selectHomeGenre(genre: String) {
        _state.update { it.copy(selectedHomeGenre = genre) }
        loadHome(genre)
    }

    fun loadHome(genre: String = _state.value.selectedHomeGenre, isRefresh: Boolean = false) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    homeLoading = !isRefresh && it.homeShelves.trending.isEmpty() && it.homeGenreTracks.isEmpty(),
                    homeRefreshing = isRefresh,
                    homeError = null,
                )
            }
            runCatching {
                if (genre == "All") {
                    val s = _state.value.settings
                    coroutineScope {
                        val shelvesD = async { if (s.audiusSourceEnabled) AudiusApi.getHomeShelves() else HomeShelves() }
                        val jamendoD = async { if (s.jamendoSourceEnabled && s.jamendoClientId.isNotBlank()) sources.jamendoSource.getTrending(s, "All", 16, "week") else emptyList() }
                        val subsonicD = async { if (s.subsonicSourceEnabled && sources.subsonicSource.isConfigured(s)) sources.subsonicSource.getTrending(s, "All", 15, "week") else emptyList() }
                        val jellyfinD = async { if (s.jellyfinSourceEnabled && sources.jellyfinSource.isConfigured(s)) sources.jellyfinSource.getTrending(s, "All", 15, "week") else emptyList() }

                        // Skip all iTunes preview requests completely when iTunes Previews are OFF (huge speedup!)
                        val itunesTopD = async { if (s.itunesSourceEnabled) sources.itunesSource.getTrending(s, "All", 18, "week") else emptyList() }
                        val bhojpuriD = async { if (s.itunesSourceEnabled) sources.itunesSource.getTrending(s, "Bhojpuri", 16, "week") else emptyList() }
                        val hindiD = async { if (s.itunesSourceEnabled) sources.itunesSource.getTrending(s, "Bollywood", 16, "week") else emptyList() }
                        val oldHindiD = async { if (s.itunesSourceEnabled) sources.itunesSource.getTrending(s, "Old Hindi", 16, "allTime") else emptyList() }
                        val punjabiD = async { if (s.itunesSourceEnabled) sources.itunesSource.getTrending(s, "Punjabi", 16, "week") else emptyList() }
                        val haryanviD = async { if (s.itunesSourceEnabled) sources.itunesSource.getTrending(s, "Haryanvi", 14, "week") else emptyList() }
                        val phonkD = async { if (s.itunesSourceEnabled) sources.itunesSource.getTrending(s, "Phonk", 14, "week") else emptyList() }
                        val southD = async { if (s.itunesSourceEnabled) sources.itunesSource.getTrending(s, "South Indian", 14, "week") else emptyList() }
                        val bhajanD = async { if (s.itunesSourceEnabled) sources.itunesSource.getTrending(s, "Bhajan", 14, "week") else emptyList() }
                        val allTimeD = async { if (s.itunesSourceEnabled) sources.itunesSource.getTrending(s, "90s Hits", 16, "allTime") else emptyList() }

                        val shelves = shelvesD.await()
                        val merged = (shelves.trending + jamendoD.await() + subsonicD.await() + jellyfinD.await() + itunesTopD.await()).distinctBy { it.id }
                        store.saveHomeTrendingCache(merged)
                        val bhojpuriI = bhojpuriD.await()
                        val hindiI = hindiD.await()
                        val oldHindiI = oldHindiD.await()
                        val punjabiI = punjabiD.await()
                        val haryanviI = haryanviD.await()
                        val phonkI = phonkD.await()
                        val southI = southD.await()
                        val bhajanI = bhajanD.await()
                        val allTimeI = allTimeD.await()

                        _state.update {
                            it.copy(
                                homeShelves = shelves.copy(
                                    trending = merged,
                                    bhojpuri = (shelves.bhojpuri + bhojpuriI).distinctBy { t -> t.id },
                                    hindi = (shelves.hindi + hindiI).distinctBy { t -> t.id },
                                    oldHindi = (shelves.oldHindi + oldHindiI).distinctBy { t -> t.id },
                                    punjabi = (shelves.punjabi + punjabiI).distinctBy { t -> t.id },
                                    haryanvi = (shelves.haryanvi + haryanviI).distinctBy { t -> t.id },
                                    phonk = (shelves.phonk + phonkI).distinctBy { t -> t.id },
                                    south = southI.distinctBy { t -> t.id },
                                    bhajan = bhajanI.distinctBy { t -> t.id },
                                    allTime = (shelves.allTime + allTimeI).distinctBy { t -> t.id },
                                ),
                                homeGenreTracks = emptyList(),
                                homeLoading = false,
                                homeRefreshing = false,
                            )
                        }
                    }
                } else if (genre == "Podcasts") {
                    val pods = PodcastApi.searchEpisodes("music", 18)
                    _state.update {
                        it.copy(homeGenreTracks = pods, homeLoading = false, homeRefreshing = false)
                    }
                } else {
                    val list = sources.getTrendingAll(_state.value.settings, genre, 35, "week")
                    _state.update {
                        it.copy(homeGenreTracks = list, homeLoading = false, homeRefreshing = false)
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(homeLoading = false, homeRefreshing = false, homeError = e.message ?: "Failed to load catalog") }
            }
        }
    }

    fun loadExplore(genre: String, time: String, moodLabel: String?, moodQuery: String? = null, isRefresh: Boolean = false) {
        _state.update {
            it.copy(
                exploreGenre = genre,
                exploreTime = time,
                exploreMoodLabel = moodLabel,
                exploreLoading = !isRefresh,
                exploreRefreshing = isRefresh,
                exploreError = null,
            )
        }
        viewModelScope.launch {
            runCatching {
                when {
                    moodQuery == "podcasts" || genre == "Podcasts" -> PodcastApi.searchEpisodes("music", 18)
                    !moodQuery.isNullOrBlank() -> sources.searchAll(_state.value.settings, moodQuery, 30, 0)
                    else -> sources.getTrendingAll(_state.value.settings, genre, 30, time)
                }
            }.onSuccess { list ->
                _state.update { it.copy(exploreTracks = list, exploreLoading = false, exploreRefreshing = false) }
            }.onFailure { e ->
                _state.update { it.copy(exploreLoading = false, exploreRefreshing = false, exploreError = e.message ?: "Failed to load charts") }
            }
        }
    }

    fun setSearchFilter(filter: String) {
        _state.update { it.copy(searchFilter = filter) }
    }

    fun updateSearchQuery(q: String) {
        _state.update { it.copy(searchQuery = q, searchError = null) }
        searchJob?.cancel()
        val trimmed = q.trim()
        if (trimmed.isEmpty()) {
            _state.update { it.copy(searchResults = emptyList(), searchLoading = false, searchHasMore = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(420)
            _state.update { it.copy(searchLoading = true) }
            runCatching { sources.searchAll(_state.value.settings, trimmed, 30, 0) }
                .onSuccess { list ->
                    _state.update {
                        it.copy(
                            searchResults = list,
                            searchLoading = false,
                            searchHasMore = list.size >= 25,
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(searchLoading = false, searchError = e.message) }
                }
        }
    }

    fun refreshLocalLibrary() {
        val hasPerm = sources.localSource.hasPermission()
        _state.update { it.copy(hasLocalPermission = hasPerm) }
        if (!hasPerm) return
        viewModelScope.launch {
            _state.update { it.copy(localScanning = true) }
            val (tracks, folders) = sources.localSource.scanAll(_state.value.settings)
            _state.update {
                it.copy(
                    localTracks = tracks,
                    localFolders = folders,
                    localScanning = false,
                    hasLocalPermission = true,
                )
            }
        }
    }

    fun toggleExcludedFolder(folder: String) {
        updateSettings { s ->
            val next = s.excludedFolders.toMutableSet()
            if (!next.add(folder)) next.remove(folder)
            s.copy(excludedFolders = next)
        }
        refreshLocalLibrary()
    }

    fun runSourceHealthChecks() {
        viewModelScope.launch {
            _state.update { it.copy(checkingSources = true) }
            val results = sources.runHealthChecks(_state.value.settings)
            _state.update { it.copy(sourceHealth = results, checkingSources = false) }
        }
    }

    fun moveSourcePriority(sourceId: String, delta: Int) {
        updateSettings { s ->
            val current = (s.sourcePriority + AppSettings.DEFAULT_SOURCE_PRIORITY).distinct().toMutableList()
            val idx = current.indexOf(sourceId)
            val target = idx + delta
            if (idx >= 0 && target in current.indices) {
                val item = current.removeAt(idx)
                current.add(target, item)
            }
            s.copy(sourcePriority = current)
        }
    }

    fun resetSourcePriority() {
        updateSettings { it.copy(sourcePriority = AppSettings.DEFAULT_SOURCE_PRIORITY) }
    }

    fun loadMoreSearch() {
        val st = _state.value
        val trimmed = st.searchQuery.trim()
        if (trimmed.isEmpty() || st.searchLoadingMore) return
        viewModelScope.launch {
            _state.update { it.copy(searchLoadingMore = true) }
            runCatching { sources.searchAll(_state.value.settings, trimmed, 30, st.searchResults.size) }
                .onSuccess { more ->
                    val existingIds = st.searchResults.map { it.id }.toSet()
                    val merged = st.searchResults + more.filter { it.id !in existingIds }
                    _state.update {
                        it.copy(
                            searchResults = merged,
                            searchLoadingMore = false,
                            searchHasMore = more.size >= 30,
                        )
                    }
                }
                .onFailure {
                    _state.update { it.copy(searchLoadingMore = false, searchHasMore = false) }
                }
        }
    }

    fun addRecentSearch(term: String) {
        val clean = term.trim()
        if (clean.isEmpty()) return
        val next = (listOf(clean) + _state.value.recentSearches.filterNot { it.equals(clean, true) }).take(10)
        _state.update { it.copy(recentSearches = next) }
        store.saveRecentSearches(next)
    }

    fun clearRecentSearches() {
        _state.update { it.copy(recentSearches = emptyList()) }
        store.saveRecentSearches(emptyList())
    }

    fun removeRecentSearch(term: String) {
        val next = _state.value.recentSearches.filterNot { it.equals(term, true) }
        _state.update { it.copy(recentSearches = next) }
        store.saveRecentSearches(next)
    }

    fun setIncludePreviews(enabled: Boolean) {
        updateSettings { it.copy(itunesSourceEnabled = enabled) }
        loadHome(_state.value.selectedHomeGenre)
        val q = _state.value.searchQuery.trim()
        if (q.isNotEmpty()) updateSearchQuery(q)
    }

    private fun resolveOfflineFirst(t: Track): Track =
        downloadManager.offlineTrackFor(t.id) ?: t

    fun playTrack(track: Track, list: List<Track> = listOf(track)) {
        if (track.sourceId == "youtube") {
            controller?.pause()
            _state.update { it.copy(youtubeEmbedTrack = track) }
            recordHistory(track)
            return
        }
        val audioList = list.filter { it.sourceId != "youtube" }.map(::resolveOfflineFirst)
        val resolvedTrack = resolveOfflineFirst(track)
        val seedArtist = resolvedTrack.artist.trim().lowercase()
        val sameArtistCount = audioList.count { it.artist.trim().lowercase() == seedArtist }
        val isSingleOrSameArtist = audioList.size <= 1 || (sameArtistCount * 2 >= audioList.size)

        val queue = if (audioList.isEmpty()) {
            listOf(resolvedTrack)
        } else if (isSingleOrSameArtist) {
            // Keep selected track first + any different-artist tracks from list, then fill with diverse radio
            val otherArtists = diversifyByArtist(resolvedTrack, audioList, emptySet())
            listOf(resolvedTrack) + otherArtists
        } else {
            audioList
        }
        val idx = queue.indexOfFirst { it.id == resolvedTrack.id }.takeIf { it >= 0 } ?: 0
        _state.update {
            it.copy(
                queue = queue,
                currentIndex = idx,
                durationMs = resolvedTrack.durationSec * 1000L,
                positionMs = 0L,
                playbackError = null,
            )
        }
        val ctrl = controller
        if (ctrl != null) {
            ctrl.setMediaItems(queue.map { it.toMediaItem() }, idx, 0L)
            val spd = _state.value.settings.playbackSpeed
            if (kotlin.math.abs(spd - 1.0f) > 0.01f) {
                ctrl.playbackParameters = PlaybackParameters(spd, 1.0f)
            } else {
                ctrl.playbackParameters = PlaybackParameters.DEFAULT
            }
            ctrl.prepare()
            ctrl.play()
        }
        recordHistory(resolvedTrack)
        fetchLyricsFor(resolvedTrack)
        extractAuraPalette(resolvedTrack)
        if (isSingleOrSameArtist || queue.size - idx <= 3) {
            appendDiverseRadio(resolvedTrack)
        }
    }

    private fun detectRadioGenre(track: Track): String {
        val hay = "${track.genre} ${track.title} ${track.album} ${track.artist}".lowercase()
        return when {
            "bhojpuri" in hay || "pawan singh" in hay || "khesari" in hay || "neelkamal" in hay || "shilpi raj" in hay -> "Bhojpuri"
            "punjabi" in hay || "aujla" in hay || "diljit" in hay || "sidhu" in hay || "ap dhillon" in hay -> "Punjabi"
            "haryanvi" in hay || "sapna" in hay -> "Haryanvi"
            "phonk" in hay || "brazilian" in hay || "drift" in hay || "montagem" in hay -> "Phonk"
            "bhajan" in hay || "aarti" in hay || "chalisa" in hay -> "Bhajan"
            "hindi" in hay || "bollywood" in hay || "arijit" in hay || "shreya" in hay || "kumar sanu" in hay || "alka" in hay || "kishore" in hay -> "Bollywood"
            "south" in hay || "tamil" in hay || "telugu" in hay || "malayalam" in hay -> "South Indian"
            "lofi" in hay || "lo-fi" in hay || "chill" in hay -> "Lo-Fi"
            "electronic" in hay || "edm" in hay || "house" in hay -> "Electronic"
            "hip" in hay || "rap" in hay -> "Hip-Hop/Rap"
            else -> track.genre.takeIf { it.isNotBlank() && !it.equals("Music", ignoreCase = true) } ?: "All"
        }
    }

    private fun diversifyByArtist(
        seed: Track,
        candidates: List<Track>,
        existingIds: Set<String>
    ): List<Track> {
        val seedArtist = seed.artist.trim().lowercase()
        val seenArtists = mutableSetOf(seedArtist)
        val picked = mutableListOf<Track>()
        for (c in candidates.shuffled()) {
            if (c.id == seed.id || c.id in existingIds || c.sourceId == "youtube") continue
            val normArtist = c.artist.trim().lowercase()
            if (normArtist.isNotBlank() && normArtist in seenArtists) continue
            if (normArtist.isNotBlank()) seenArtists.add(normArtist)
            picked.add(resolveOfflineFirst(c))
            if (picked.size >= 15) break
        }
        return picked
    }

    private fun appendDiverseRadio(seedTrack: Track) {
        radioJob?.cancel()
        radioJob = viewModelScope.launch {
            val s = _state.value.settings
            val genre = detectRadioGenre(seedTrack)
            val trending = runCatching { sources.getTrendingAll(s, genre, 26, "week") }.getOrDefault(emptyList())
            val searchMix = if (genre != "All") {
                runCatching { sources.searchAll(s, "$genre hits", 20, 0).tracks }.getOrDefault(emptyList())
            } else emptyList()

            val currentQueue = _state.value.queue
            val existingIds = currentQueue.map { it.id }.toSet()
            val diverse = diversifyByArtist(seedTrack, trending + searchMix, existingIds)
            if (diverse.isEmpty()) return@launch

            val updatedQueue = _state.value.queue + diverse
            _state.update { it.copy(queue = updatedQueue) }
            controller?.addMediaItems(diverse.map { it.toMediaItem() })
            store.saveLastQueue(updatedQueue, _state.value.currentIndex, _state.value.positionMs)
        }
    }

    private fun extractAuraPalette(track: Track) {
        viewModelScope.launch {
            val extracted = ArtworkPaletteExtractor.extract(getApplication(), track.artworkUrl)
            _state.update {
                it.copy(
                    auraAccentColor = extracted?.first,
                    auraSecondaryColor = extracted?.second,
                )
            }
        }
    }

    fun togglePlayPause() {
        val ctrl = controller ?: return
        if (ctrl.isPlaying) ctrl.pause() else ctrl.play()
    }

    fun skipNext() {
        val ctrl = controller ?: return
        if (ctrl.hasNextMediaItem()) ctrl.seekToNextMediaItem()
    }

    fun skipPrevious() {
        val ctrl = controller ?: return
        if (ctrl.currentPosition > 3500L) ctrl.seekTo(0L)
        else if (ctrl.hasPreviousMediaItem()) ctrl.seekToPreviousMediaItem()
        else ctrl.seekTo(0L)
    }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = ms.coerceAtLeast(0L)) }
    }

    fun jumpToQueue(index: Int) {
        val ctrl = controller ?: return
        if (index in _state.value.queue.indices) {
            ctrl.seekToDefaultPosition(index)
            ctrl.play()
        }
    }

    fun playNextInQueue(track: Track) {
        val ctrl = controller
        val q = _state.value.queue
        if (q.isEmpty() || ctrl == null) {
            playTrack(track, listOf(track))
            return
        }
        val insertIdx = (_state.value.currentIndex + 1).coerceIn(0, q.size)
        val updated = q.toMutableList().apply { add(insertIdx, resolveOfflineFirst(track)) }
        _state.update { it.copy(queue = updated) }
        ctrl.addMediaItem(insertIdx, resolveOfflineFirst(track).toMediaItem())
        store.saveLastQueue(updated, _state.value.currentIndex, _state.value.positionMs)
    }

    fun playLastInQueue(track: Track) {
        val ctrl = controller
        val q = _state.value.queue
        if (q.isEmpty() || ctrl == null) {
            playTrack(track, listOf(track))
            return
        }
        val resolved = resolveOfflineFirst(track)
        val updated = q + resolved
        _state.update { it.copy(queue = updated) }
        ctrl.addMediaItem(resolved.toMediaItem())
        store.saveLastQueue(updated, _state.value.currentIndex, _state.value.positionMs)
    }

    fun removeFromQueue(index: Int) {
        val q = _state.value.queue
        if (index == _state.value.currentIndex || index !in q.indices) return
        val updated = q.toMutableList().apply { removeAt(index) }
        val newCur = if (index < _state.value.currentIndex) (_state.value.currentIndex - 1).coerceAtLeast(0) else _state.value.currentIndex
        _state.update { it.copy(queue = updated, currentIndex = newCur) }
        controller?.removeMediaItem(index)
        store.saveLastQueue(updated, newCur, _state.value.positionMs)
    }

    fun moveInQueue(from: Int, to: Int) {
        val q = _state.value.queue
        if (from == to || from !in q.indices || to !in q.indices) return
        val activeId = _state.value.currentTrack?.id
        val updated = q.toMutableList()
        val item = updated.removeAt(from)
        updated.add(to, item)
        val newCur = activeId?.let { id -> updated.indexOfFirst { it.id == id } } ?: _state.value.currentIndex
        _state.update { it.copy(queue = updated, currentIndex = newCur.coerceAtLeast(0)) }
        controller?.moveMediaItem(from, to)
        store.saveLastQueue(updated, newCur.coerceAtLeast(0), _state.value.positionMs)
    }

    fun clearUpcomingQueue() {
        val cur = _state.value.currentTrack ?: return
        val curIdx = _state.value.currentIndex
        val ctrl = controller
        if (ctrl != null && ctrl.mediaItemCount > curIdx + 1) {
            ctrl.removeMediaItems(curIdx + 1, ctrl.mediaItemCount)
        }
        val kept = _state.value.queue.take(curIdx + 1).ifEmpty { listOf(cur) }
        _state.update { it.copy(queue = kept) }
        store.saveLastQueue(kept, curIdx.coerceAtLeast(0), _state.value.positionMs)
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffle
        _state.update { it.copy(shuffle = next) }
        controller?.shuffleModeEnabled = next
    }

    fun cycleRepeat() {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _state.update { it.copy(repeatMode = next) }
        controller?.repeatMode = when (next) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
    }

    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        _state.update { it.copy(volume = clamped) }
        controller?.volume = clamped
    }

    fun setPlaybackSpeed(speed: Float) {
        val s = speed.coerceIn(0.5f, 2.0f)
        updateSettings { it.copy(playbackSpeed = s) }
        controller?.playbackParameters = if (kotlin.math.abs(s - 1.0f) > 0.01f) {
            PlaybackParameters(s, 1.0f)
        } else {
            PlaybackParameters.DEFAULT
        }
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            SurBytePlaybackService.cancelSleepTimer()
            _state.update { it.copy(sleepMinutesLeft = null, sleepSecondsLeft = 0, stopAfterTrack = false) }
            return
        }
        SurBytePlaybackService.scheduleSleepTimer(minutes)
        _state.update {
            it.copy(
                sleepMinutesLeft = minutes,
                sleepSecondsLeft = minutes * 60,
                stopAfterTrack = false,
            )
        }
    }

    fun setStopAfterTrack(enabled: Boolean) {
        sleepJob?.cancel()
        SurBytePlaybackService.setStopAfterTrack(enabled)
        _state.update {
            it.copy(
                stopAfterTrack = enabled,
                sleepMinutesLeft = null,
                sleepSecondsLeft = 0,
            )
        }
    }

    private fun recordHistory(track: Track) {
        val next = (listOf(track) + _state.value.history.filterNot { it.id == track.id }).take(40)
        val nextCounts = _state.value.playCounts.toMutableMap().apply {
            this[track.id] = (this[track.id] ?: 0) + 1
        }
        _state.update { it.copy(history = next, playCounts = nextCounts) }
        store.saveHistory(next)
        store.savePlayCounts(nextCounts)
        store.saveLastQueue(_state.value.queue, _state.value.currentIndex, _state.value.positionMs)
    }

    fun clearHistory() {
        _state.update { it.copy(history = emptyList(), playCounts = emptyMap()) }
        store.saveHistory(emptyList())
        store.savePlayCounts(emptyMap())
    }

    fun isFavorite(id: String): Boolean = _state.value.favorites.any { it.id == id }

    fun toggleFavorite(track: Track) {
        val current = _state.value.favorites
        val next = if (current.any { it.id == track.id }) {
            current.filterNot { it.id == track.id }
        } else {
            listOf(track) + current
        }
        _state.update { it.copy(favorites = next) }
        store.saveFavorites(next)
    }

    fun createPlaylist(name: String, initialTrack: Track? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val pl = Playlist(
            id = "pl_${System.currentTimeMillis()}",
            name = clean,
            tracks = if (initialTrack != null) listOf(initialTrack) else emptyList(),
        )
        val next = listOf(pl) + _state.value.playlists
        _state.update { it.copy(playlists = next) }
        store.savePlaylists(next)
    }

    fun renamePlaylist(id: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        val next = _state.value.playlists.map { if (it.id == id) it.copy(name = clean) else it }
        _state.update { it.copy(playlists = next) }
        store.savePlaylists(next)
    }

    fun deletePlaylist(id: String) {
        val next = _state.value.playlists.filterNot { it.id == id }
        _state.update { it.copy(playlists = next) }
        store.savePlaylists(next)
    }

    fun toggleTrackInPlaylist(playlistId: String, track: Track) {
        val next = _state.value.playlists.map { pl ->
            if (pl.id != playlistId) pl
            else if (pl.tracks.any { it.id == track.id }) pl.copy(tracks = pl.tracks.filterNot { it.id == track.id })
            else pl.copy(tracks = pl.tracks + track)
        }
        _state.update { it.copy(playlists = next) }
        store.savePlaylists(next)
    }

    fun duplicatePlaylist(id: String) {
        val orig = _state.value.playlists.firstOrNull { it.id == id } ?: return
        val copyPl = orig.copy(id = "pl_${System.currentTimeMillis()}", name = "${orig.name} (Copy)")
        val next = listOf(copyPl) + _state.value.playlists
        _state.update { it.copy(playlists = next) }
        store.savePlaylists(next)
    }

    fun moveTrackInPlaylist(playlistId: String, from: Int, to: Int) {
        val next = _state.value.playlists.map { pl ->
            if (pl.id != playlistId || from !in pl.tracks.indices || to !in pl.tracks.indices) pl
            else {
                val list = pl.tracks.toMutableList()
                val item = list.removeAt(from)
                list.add(to, item)
                pl.copy(tracks = list)
            }
        }
        _state.update { it.copy(playlists = next) }
        store.savePlaylists(next)
    }

    fun loadSongDna(track: Track) {
        viewModelScope.launch {
            _state.update { it.copy(songDnaLoading = true, songDna = null) }
            val dna = SongDnaApi.fetchArtistDna(track.artist)
            _state.update { it.copy(songDna = dna, songDnaLoading = false) }
        }
    }

    fun importPlaylistFromText(name: String, rawText: String, onDone: (Int) -> Unit) {
        val cleanName = name.trim().ifBlank { "Imported Playlist" }
        val lines = rawText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("#EXTM3U") }
            .toList()
        if (lines.isEmpty()) {
            onDone(0)
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(importingPlaylist = true) }
            val matched = ArrayList<Track>()
            var pendingTitle: String? = null
            for (line in lines.take(40)) {
                if (line.startsWith("#EXTINF:")) {
                    pendingTitle = line.substringAfter(",", "").trim().ifBlank { null }
                    continue
                }
                if (line.startsWith("http://") || line.startsWith("https://")) {
                    val t = pendingTitle ?: line.substringAfterLast("/").substringBefore("?")
                    matched.add(
                        Track(
                            id = "m3u_${line.hashCode()}",
                            title = t.ifBlank { "Imported Stream" },
                            artist = "M3U Stream",
                            streamUrl = line,
                            sourceId = "custom",
                        )
                    )
                    pendingTitle = null
                } else if (!line.startsWith("#")) {
                    val found = sources.searchAll(_state.value.settings, line, 3, 0)
                        .firstOrNull { it.sourceId != "youtube" }
                    if (found != null) matched.add(found)
                }
            }
            if (matched.isNotEmpty()) {
                val pl = Playlist(
                    id = "pl_${System.currentTimeMillis()}",
                    name = cleanName,
                    tracks = matched.distinctBy { it.id },
                )
                val next = listOf(pl) + _state.value.playlists
                _state.update { it.copy(playlists = next, importingPlaylist = false) }
                store.savePlaylists(next)
            } else {
                _state.update { it.copy(importingPlaylist = false) }
            }
            onDone(matched.size)
        }
    }

    fun downloadTrack(track: Track) = downloadManager.startDownload(track)
    fun pauseDownload(trackId: String) = downloadManager.pauseDownload(trackId)
    fun resumeDownload(trackId: String) = downloadManager.resumeDownload(trackId)
    fun retryDownload(trackId: String) = downloadManager.retryDownload(trackId)
    fun deleteDownload(trackId: String) = downloadManager.deleteDownload(trackId)

    fun fetchLyricsFor(track: Track?) {
        lyricsJob?.cancel()
        if (track == null || !_state.value.settings.autoFetchLyrics) {
            _state.update { it.copy(lyrics = LyricsResult(), lyricsLoading = false) }
            return
        }
        lyricsJob = viewModelScope.launch {
            _state.update { it.copy(lyricsLoading = true, lyrics = LyricsResult()) }
            val result = LyricsApi.fetch(track.title, track.artist, track.durationSec)
            _state.update { it.copy(lyrics = result, lyricsLoading = false) }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_state.value.settings)
        _state.update { it.copy(settings = next) }
        store.saveSettings(next)
        SurBytePlaybackService.playerRef?.skipSilenceEnabled = next.skipSilence
        SurBytePlaybackService.fxController?.apply(
            eqEnabled = next.eqEnabled,
            preset = EqPreset.fromId(next.eqPreset),
            bassStrength = next.bassBoostStrength,
            virtualizerStrength = next.virtualizerStrength,
            reverbPreset = next.reverbPreset.toShort(),
        )
    }

    fun exportBackupJson(): String = store.exportBackupJson()

    fun importBackupJson(json: String): Boolean {
        val ok = store.importBackupJson(json)
        if (ok) {
            val s = store.loadSettings()
            _state.update {
                it.copy(
                    favorites = store.loadFavorites(),
                    playlists = store.loadPlaylists(),
                    playCounts = store.loadPlayCounts(),
                    settings = s,
                )
            }
            SurBytePlaybackService.playerRef?.skipSilenceEnabled = s.skipSilence
            SurBytePlaybackService.fxController?.apply(
                eqEnabled = s.eqEnabled,
                preset = EqPreset.fromId(s.eqPreset),
                bassStrength = s.bassBoostStrength,
                virtualizerStrength = s.virtualizerStrength,
            )
        }
        return ok
    }

    fun resetSettings() {
        val defaults = AppSettings()
        updateSettings { defaults }
        controller?.playbackParameters = PlaybackParameters.DEFAULT
    }

    fun checkForUpdates(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(checkingUpdate = true, updateStatusMsg = null) }
            runCatching { UpdaterApi.checkLatest() }
                .onSuccess { info ->
                    _state.update {
                        it.copy(
                            checkingUpdate = false,
                            availableUpdate = info,
                            updatePopupOpen = if (info.hasUpdate) true else it.updatePopupOpen,
                            updateStatusMsg = if (info.hasUpdate) {
                                "New update v${info.latestVersion} available!"
                            } else {
                                "Up to date (v${info.latestVersion})"
                            },
                        )
                    }
                }
                .onFailure {
                    if (!silent) {
                        _state.update {
                            it.copy(checkingUpdate = false, updateStatusMsg = "Could not reach GitHub Releases.")
                        }
                    }
                }
        }
    }

    fun openYouTubeVideo(videoId: String, title: String = "YouTube Music Video", subtitle: String = "YouTube") {
        controller?.pause()
        val track = Track(
            id = "yt_$videoId",
            title = title,
            artist = subtitle,
            genre = "YouTube",
            streamUrl = "https://www.youtube.com/embed/$videoId",
            sourceId = "youtube",
            externalUrl = "https://www.youtube.com/watch?v=$videoId",
        )
        _state.update { it.copy(youtubeEmbedTrack = track) }
    }

    fun closeYouTubeEmbed() = _state.update { it.copy(youtubeEmbedTrack = null) }

    fun setNowPlayingOpen(open: Boolean) = _state.update { it.copy(nowPlayingOpen = open) }
    fun setSettingsOpen(open: Boolean) = _state.update { it.copy(settingsOpen = open) }
    fun openPlaylistSheet(track: Track?) = _state.update { it.copy(playlistSheetTrack = track, playlistSheetOpen = true) }
    fun closePlaylistSheet() = _state.update { it.copy(playlistSheetOpen = false) }
    fun closeUpdatePopup() = _state.update { it.copy(updatePopupOpen = false) }

    override fun onCleared() {
        tickerJob?.cancel()
        sleepJob?.cancel()
        controller?.release()
        super.onCleared()
    }
}
