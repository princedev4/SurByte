import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';
import {
  setAudioModeAsync,
  setIsAudioActiveAsync,
  useAudioPlayer,
  useAudioPlayerStatus,
} from 'expo-audio';
import * as DocumentPicker from 'expo-document-picker';
import * as Haptics from 'expo-haptics';
import {
  AppSettings,
  LyricsResult,
  Playlist,
  RepeatMode,
  Track,
} from '../types/music';
import { DEFAULT_SETTINGS, storage } from '../services/storage';
import { fetchLyrics } from '../services/lyrics';
import { FIXED_ACCENTS, pickTrackPalette } from '../theme/tokens';
import { cleanAudioFileName } from '../utils/format';

const EMPTY_LYRICS: LyricsResult = {
  synced: [],
  plain: null,
  source: 'none',
};

interface PlayerContextValue {
  currentTrack: Track | null;
  queue: Track[];
  currentIndex: number;
  isPlaying: boolean;
  isLoading: boolean;
  isLoaded: boolean;
  isBuffering: boolean;
  position: number;
  duration: number;
  shuffle: boolean;
  repeatMode: RepeatMode;
  playbackRate: number;
  volume: number;
  muted: boolean;
  sleepMinutesRemaining: number | null;
  stopAfterTrack: boolean;
  accentColor: string;
  playbackError: string | null;

  nowPlayingVisible: boolean;
  openNowPlaying: () => void;
  closeNowPlaying: () => void;
  playlistSheetTrack: Track | null;
  playlistSheetVisible: boolean;
  openPlaylistSheet: (track: Track | null) => void;
  closePlaylistSheet: () => void;
  settingsVisible: boolean;
  openSettings: () => void;
  closeSettings: () => void;

  lyrics: LyricsResult;
  lyricsLoading: boolean;
  reloadLyrics: () => void;

  favorites: Track[];
  playlists: Playlist[];
  localTracks: Track[];
  history: Track[];
  recentSearches: string[];
  settings: AppSettings;

  playTrack: (track: Track, newQueue?: Track[]) => void;
  togglePlayPause: () => void;
  seekTo: (seconds: number) => void;
  skipNext: () => void;
  skipPrevious: () => void;
  toggleShuffle: () => void;
  cycleRepeat: () => void;
  setPlaybackRate: (rate: number) => void;
  setVolume: (vol: number) => void;
  toggleMute: () => void;
  setSleepTimer: (minutes: number) => void;
  setStopAfterTrack: (enabled: boolean) => void;
  jumpToQueueIndex: (index: number) => void;
  addToQueueNext: (track: Track) => void;
  removeFromQueue: (index: number) => void;
  moveInQueue: (from: number, to: number) => void;
  clearUpcomingQueue: () => void;

  isFavorite: (trackId: string) => boolean;
  toggleFavorite: (track: Track) => void;
  createPlaylist: (name: string, initialTrack?: Track) => void;
  deletePlaylist: (playlistId: string) => void;
  addTrackToPlaylist: (playlistId: string, track: Track) => void;
  removeTrackFromPlaylist: (playlistId: string, trackId: string) => void;
  importLocalAudio: () => Promise<number>;
  removeLocalTrack: (trackId: string) => void;
  addRecentSearch: (term: string) => void;
  clearRecentSearches: () => void;
  clearHistory: () => void;
  updateSettings: (patch: Partial<AppSettings>) => void;
}

const PlayerContext = createContext<PlayerContextValue | null>(null);

export const PlayerProvider: React.FC<{ children: React.ReactNode }> = ({
  children,
}) => {
  const player = useAudioPlayer(null, { updateInterval: 250 });
  const status = useAudioPlayerStatus(player);

  const [queue, setQueue] = useState<Track[]>([]);
  const [currentIndex, setCurrentIndex] = useState<number>(-1);
  const [shuffle, setShuffle] = useState(false);
  const [repeatMode, setRepeatMode] = useState<RepeatMode>('off');
  const [playbackRate, setPlaybackRateState] = useState(1.0);
  const [volume, setVolumeState] = useState(1.0);
  const [muted, setMuted] = useState(false);
  const [playbackError, setPlaybackError] = useState<string | null>(null);

  const [sleepDeadline, setSleepDeadline] = useState<number | null>(null);
  const [sleepMinutesRemaining, setSleepMinutesRemaining] = useState<number | null>(null);
  const [stopAfterTrack, setStopAfterTrackState] = useState(false);

  const [nowPlayingVisible, setNowPlayingVisible] = useState(false);
  const [playlistSheetTrack, setPlaylistSheetTrack] = useState<Track | null>(null);
  const [playlistSheetVisible, setPlaylistSheetVisible] = useState(false);
  const [settingsVisible, setSettingsVisible] = useState(false);

  const [lyrics, setLyrics] = useState<LyricsResult>(EMPTY_LYRICS);
  const [lyricsLoading, setLyricsLoading] = useState(false);

  const [favorites, setFavorites] = useState<Track[]>([]);
  const [playlists, setPlaylists] = useState<Playlist[]>([]);
  const [localTracks, setLocalTracks] = useState<Track[]>([]);
  const [history, setHistory] = useState<Track[]>([]);
  const [recentSearches, setRecentSearches] = useState<string[]>([]);
  const [settings, setSettings] = useState<AppSettings>(DEFAULT_SETTINGS);
  const [hydrated, setHydrated] = useState(false);

  const loadedTrackIdRef = useRef<string | null>(null);
  const finishHandledRef = useRef(false);
  const fadeIntervalRef = useRef<ReturnType<typeof setInterval> | null>(null);
  const fadeOutTriggeredRef = useRef(false);

  const currentTrack =
    currentIndex >= 0 && currentIndex < queue.length ? queue[currentIndex] : null;

  const accentColor = useMemo(() => {
    if (settings.accentMode === 'dynamic') {
      return currentTrack?.palette.accent ?? '#FF6B8B';
    }
    return FIXED_ACCENTS[settings.accentMode];
  }, [settings.accentMode, currentTrack?.palette.accent]);

  const haptic = useCallback(
    (style: Haptics.ImpactFeedbackStyle = Haptics.ImpactFeedbackStyle.Light) => {
      if (settings.hapticsEnabled) {
        Haptics.impactAsync(style).catch(() => undefined);
      }
    },
    [settings.hapticsEnabled]
  );

  // Configure audio session once for background music playback + lock screen controls
  useEffect(() => {
    setIsAudioActiveAsync(true).catch(() => undefined);
    setAudioModeAsync({
      playsInSilentMode: true,
      shouldPlayInBackground: true,
      interruptionMode: 'doNotMix',
      allowsRecording: false,
      shouldRouteThroughEarpiece: false,
    }).catch(() => undefined);
  }, []);

  // Hydrate persisted library & settings
  useEffect(() => {
    let active = true;
    (async () => {
      const [favs, pls, locals, hist, searches, savedSettings] =
        await Promise.all([
          storage.loadFavorites(),
          storage.loadPlaylists(),
          storage.loadLocalTracks(),
          storage.loadHistory(),
          storage.loadRecentSearches(),
          storage.loadSettings(),
        ]);
      if (!active) return;
      setFavorites(favs);
      setPlaylists(pls);
      setLocalTracks(locals);
      setHistory(hist);
      setRecentSearches(searches);
      setSettings(savedSettings);
      setPlaybackRateState(savedSettings.defaultSpeed);
      setHydrated(true);
    })();
    return () => {
      active = false;
    };
  }, []);

  // Persist changes after initial hydration
  useEffect(() => {
    if (hydrated) storage.saveFavorites(favorites);
  }, [favorites, hydrated]);
  useEffect(() => {
    if (hydrated) storage.savePlaylists(playlists);
  }, [playlists, hydrated]);
  useEffect(() => {
    if (hydrated) storage.saveLocalTracks(localTracks);
  }, [localTracks, hydrated]);
  useEffect(() => {
    if (hydrated) storage.saveHistory(history);
  }, [history, hydrated]);
  useEffect(() => {
    if (hydrated) storage.saveRecentSearches(recentSearches);
  }, [recentSearches, hydrated]);
  useEffect(() => {
    if (hydrated) storage.saveSettings(settings);
  }, [settings, hydrated]);

  // Keep player loop + pitch correction synced
  useEffect(() => {
    try {
      player.loop = repeatMode === 'one';
    } catch {
      // Ignore if player not initialized yet
    }
  }, [repeatMode, player]);

  useEffect(() => {
    try {
      player.shouldCorrectPitch = settings.preservePitch;
    } catch {
      // Ignore
    }
  }, [settings.preservePitch, player]);

  // Track surface error from native player
  useEffect(() => {
    if (status.error) {
      setPlaybackError(status.error);
    }
  }, [status.error]);

  const recordHistory = useCallback((track: Track) => {
    setHistory((prev) => [
      track,
      ...prev.filter((item) => item.id !== track.id),
    ].slice(0, 40));
  }, []);

  const clearFade = useCallback(() => {
    if (fadeIntervalRef.current) {
      clearInterval(fadeIntervalRef.current);
      fadeIntervalRef.current = null;
    }
  }, []);

  const runFadeIn = useCallback(
    (targetVol: number, seconds: number) => {
      clearFade();
      if (seconds <= 0 || muted || targetVol <= 0) {
        try {
          player.muted = muted;
          player.volume = muted ? 0 : targetVol;
        } catch {
          // Ignore
        }
        return;
      }
      const steps = Math.max(8, Math.round(seconds * 10));
      let step = 0;
      try {
        player.muted = false;
        player.volume = 0.04 * targetVol;
      } catch {
        return;
      }
      fadeIntervalRef.current = setInterval(() => {
        step += 1;
        const ratio = Math.min(1, step / steps);
        try {
          player.volume = targetVol * ratio;
        } catch {
          clearFade();
          return;
        }
        if (step >= steps) {
          clearFade();
        }
      }, 100);
    },
    [player, muted, clearFade]
  );

  useEffect(() => clearFade, [clearFade]);

  const loadAndPlay = useCallback(
    (track: Track) => {
      setPlaybackError(null);
      finishHandledRef.current = false;
      fadeOutTriggeredRef.current = false;
      loadedTrackIdRef.current = track.id;
      clearFade();

      try {
        setIsAudioActiveAsync(true).catch(() => undefined);
        player.replace({ uri: track.streamUrl });
        const fadeSec = settings.crossfadeSeconds > 0 ? Math.min(settings.crossfadeSeconds, 4) : 0;
        player.muted = muted;
        player.volume = muted ? 0 : fadeSec > 0 ? 0.05 * volume : volume;
        player.shouldCorrectPitch = settings.preservePitch;
        if (Math.abs(playbackRate - 1.0) > 0.01) {
          player.setPlaybackRate(playbackRate);
        }
        player.loop = repeatMode === 'one';
        player.setActiveForLockScreen(
          true,
          {
            title: track.title,
            artist: track.artist,
            albumTitle: track.album ?? (track.source === 'local' ? 'Local Library' : 'SurByte'),
            artworkUrl: track.artworkUrl,
          },
          {
            showSeekForward: true,
            showSeekBackward: true,
          }
        );
        player.play();
        if (fadeSec > 0 && !muted) {
          runFadeIn(volume, fadeSec);
        }
        recordHistory(track);
      } catch (err) {
        setPlaybackError(
          err instanceof Error ? err.message : 'Unable to start audio playback.'
        );
      }
    },
    [player, playbackRate, volume, muted, repeatMode, settings.preservePitch, settings.crossfadeSeconds, recordHistory, clearFade, runFadeIn]
  );

  // Synced lyrics fetcher
  const loadLyricsForTrack = useCallback(async (track: Track | null) => {
    if (!track) {
      setLyrics(EMPTY_LYRICS);
      return;
    }
    setLyricsLoading(true);
    setLyrics(EMPTY_LYRICS);
    const result = await fetchLyrics(track.title, track.artist, track.duration);
    if (loadedTrackIdRef.current === track.id) {
      setLyrics(result);
      setLyricsLoading(false);
    }
  }, []);

  useEffect(() => {
    loadLyricsForTrack(currentTrack);
  }, [currentTrack?.id, loadLyricsForTrack]);

  // Core transport actions
  const playTrack = useCallback(
    (track: Track, newQueue?: Track[]) => {
      haptic(Haptics.ImpactFeedbackStyle.Light);
      const nextQueue =
        newQueue && newQueue.length > 0
          ? newQueue
          : queue.length > 0
          ? queue
          : [track];

      let idx = nextQueue.findIndex((t) => t.id === track.id);
      let finalQueue = nextQueue;
      if (idx === -1) {
        finalQueue = [track, ...nextQueue];
        idx = 0;
      }

      setQueue(finalQueue);
      setCurrentIndex(idx);
      loadAndPlay(track);
    },
    [queue, loadAndPlay, haptic]
  );

  const skipNext = useCallback(() => {
    if (queue.length === 0) return;
    haptic(Haptics.ImpactFeedbackStyle.Light);

    if (shuffle && queue.length > 1) {
      let randIdx = currentIndex;
      while (randIdx === currentIndex) {
        randIdx = Math.floor(Math.random() * queue.length);
      }
      setCurrentIndex(randIdx);
      loadAndPlay(queue[randIdx]);
      return;
    }

    const nextIdx = currentIndex + 1;
    if (nextIdx < queue.length) {
      setCurrentIndex(nextIdx);
      loadAndPlay(queue[nextIdx]);
    } else if (repeatMode === 'all') {
      setCurrentIndex(0);
      loadAndPlay(queue[0]);
    } else {
      player.pause();
    }
  }, [queue, currentIndex, shuffle, repeatMode, loadAndPlay, player, haptic]);

  const skipPrevious = useCallback(() => {
    if (queue.length === 0) return;
    haptic(Haptics.ImpactFeedbackStyle.Light);

    if (status.currentTime > 3.5) {
      player.seekTo(0).catch(() => undefined);
      return;
    }

    const prevIdx = currentIndex - 1;
    if (prevIdx >= 0) {
      setCurrentIndex(prevIdx);
      loadAndPlay(queue[prevIdx]);
    } else if (repeatMode === 'all') {
      const lastIdx = queue.length - 1;
      setCurrentIndex(lastIdx);
      loadAndPlay(queue[lastIdx]);
    } else {
      player.seekTo(0).catch(() => undefined);
    }
  }, [queue, currentIndex, status.currentTime, repeatMode, loadAndPlay, player, haptic]);

  // Smooth crossfade volume fade-out as track approaches its end
  useEffect(() => {
    const fadeSec = settings.crossfadeSeconds;
    if (
      fadeSec <= 0 ||
      !status.playing ||
      muted ||
      repeatMode === 'one' ||
      stopAfterTrack ||
      fadeOutTriggeredRef.current
    ) {
      return;
    }
    const dur = status.duration > 0 ? status.duration : currentTrack?.duration ?? 0;
    if (dur <= fadeSec + 3) return;
    const remaining = dur - (status.currentTime ?? 0);
    if (remaining > 0 && remaining <= fadeSec) {
      const ratio = Math.max(0.05, remaining / fadeSec);
      try {
        player.volume = volume * ratio;
      } catch {
        // Ignore
      }
      if (remaining <= 0.35) {
        fadeOutTriggeredRef.current = true;
      }
    }
  }, [status.currentTime, status.duration, status.playing, settings.crossfadeSeconds, muted, repeatMode, stopAfterTrack, currentTrack?.duration, volume, player]);

  // Handle end-of-track auto-advance & "Stop after this track"
  useEffect(() => {
    if (status.didJustFinish && !finishHandledRef.current) {
      finishHandledRef.current = true;
      if (stopAfterTrack) {
        setStopAfterTrackState(false);
        player.pause();
        return;
      }
      if (repeatMode === 'one') {
        finishHandledRef.current = false;
        return;
      }
      if (settings.autoplay) {
        skipNext();
      }
    } else if (!status.didJustFinish) {
      finishHandledRef.current = false;
    }
  }, [status.didJustFinish, stopAfterTrack, repeatMode, settings.autoplay, skipNext, player]);

  // Sleep timer countdown
  useEffect(() => {
    if (!sleepDeadline) {
      setSleepMinutesRemaining(null);
      return;
    }

    const tick = () => {
      const diffMs = sleepDeadline - Date.now();
      if (diffMs <= 0) {
        setSleepDeadline(null);
        setSleepMinutesRemaining(null);
        player.pause();
      } else {
        setSleepMinutesRemaining(Math.max(1, Math.ceil(diffMs / 60000)));
      }
    };

    tick();
    const interval = setInterval(tick, 15000);
    return () => clearInterval(interval);
  }, [sleepDeadline, player]);

  const togglePlayPause = useCallback(() => {
    if (!currentTrack) return;
    haptic(Haptics.ImpactFeedbackStyle.Medium);
    try {
      if (status.playing) {
        player.pause();
      } else {
        setIsAudioActiveAsync(true).catch(() => undefined);
        player.muted = muted;
        player.volume = muted ? 0 : volume;
        if (status.didJustFinish && status.duration > 0) {
          player.seekTo(0).catch(() => undefined);
        }
        player.play();
      }
    } catch (err) {
      setPlaybackError(
        err instanceof Error ? err.message : 'Playback control error.'
      );
    }
  }, [currentTrack, status.playing, status.didJustFinish, status.duration, muted, volume, player, haptic]);

  const seekTo = useCallback(
    (seconds: number) => {
      const safe = Math.max(0, seconds);
      player.seekTo(safe).catch(() => undefined);
    },
    [player]
  );

  const toggleShuffle = useCallback(() => {
    haptic(Haptics.ImpactFeedbackStyle.Light);
    setShuffle((prev) => !prev);
  }, [haptic]);

  const cycleRepeat = useCallback(() => {
    haptic(Haptics.ImpactFeedbackStyle.Light);
    setRepeatMode((prev) =>
      prev === 'off' ? 'all' : prev === 'all' ? 'one' : 'off'
    );
  }, [haptic]);

  const setPlaybackRate = useCallback(
    (rate: number) => {
      haptic(Haptics.ImpactFeedbackStyle.Light);
      setPlaybackRateState(rate);
      try {
        player.setPlaybackRate(rate);
      } catch {
        // Applied on next load
      }
    },
    [player, haptic]
  );

  const setVolume = useCallback(
    (nextVol: number) => {
      const clamped = Math.max(0, Math.min(1, nextVol));
      setVolumeState(clamped);
      const shouldMute = clamped <= 0.001;
      setMuted(shouldMute);
      try {
        player.muted = shouldMute;
        player.volume = clamped;
      } catch {
        // Applied on next load
      }
    },
    [player]
  );

  const toggleMute = useCallback(() => {
    haptic(Haptics.ImpactFeedbackStyle.Light);
    setMuted((prev) => {
      const nextMuted = !prev;
      const restoreVol = volume <= 0.001 ? 1.0 : volume;
      if (!nextMuted && volume <= 0.001) {
        setVolumeState(1.0);
      }
      try {
        player.muted = nextMuted;
        player.volume = nextMuted ? 0 : restoreVol;
      } catch {
        // Applied on next load
      }
      return nextMuted;
    });
  }, [player, volume, haptic]);

  const setSleepTimer = useCallback(
    (minutes: number) => {
      haptic(Haptics.ImpactFeedbackStyle.Light);
      if (minutes <= 0) {
        setSleepDeadline(null);
        setSleepMinutesRemaining(null);
      } else {
        setStopAfterTrackState(false);
        setSleepDeadline(Date.now() + minutes * 60 * 1000);
        setSleepMinutesRemaining(minutes);
      }
    },
    [haptic]
  );

  const setStopAfterTrack = useCallback(
    (enabled: boolean) => {
      haptic(Haptics.ImpactFeedbackStyle.Light);
      setStopAfterTrackState(enabled);
      if (enabled) {
        setSleepDeadline(null);
        setSleepMinutesRemaining(null);
      }
    },
    [haptic]
  );

  const jumpToQueueIndex = useCallback(
    (index: number) => {
      if (index < 0 || index >= queue.length) return;
      setCurrentIndex(index);
      loadAndPlay(queue[index]);
    },
    [queue, loadAndPlay]
  );

  const addToQueueNext = useCallback(
    (track: Track) => {
      haptic(Haptics.ImpactFeedbackStyle.Light);
      if (queue.length === 0) {
        playTrack(track, [track]);
        return;
      }
      const next = [...queue];
      next.splice(Math.max(0, currentIndex + 1), 0, track);
      setQueue(next);
    },
    [queue, currentIndex, playTrack, haptic]
  );

  const removeFromQueue = useCallback(
    (index: number) => {
      if (index === currentIndex || index < 0 || index >= queue.length) return;
      const next = queue.filter((_, i) => i !== index);
      setQueue(next);
      if (index < currentIndex) {
        setCurrentIndex((prev) => Math.max(0, prev - 1));
      }
    },
    [queue, currentIndex]
  );

  const moveInQueue = useCallback(
    (from: number, to: number) => {
      if (
        from === to ||
        from < 0 ||
        to < 0 ||
        from >= queue.length ||
        to >= queue.length
      ) {
        return;
      }
      const activeId = queue[currentIndex]?.id;
      const next = [...queue];
      const [moved] = next.splice(from, 1);
      next.splice(to, 0, moved);
      setQueue(next);
      if (activeId) {
        const updatedIdx = next.findIndex((t) => t.id === activeId);
        if (updatedIdx >= 0) setCurrentIndex(updatedIdx);
      }
    },
    [queue, currentIndex]
  );

  const clearUpcomingQueue = useCallback(() => {
    if (!currentTrack) return;
    setQueue([currentTrack]);
    setCurrentIndex(0);
  }, [currentTrack]);

  // Library actions
  const isFavorite = useCallback(
    (trackId: string) => favorites.some((t) => t.id === trackId),
    [favorites]
  );

  const toggleFavorite = useCallback(
    (track: Track) => {
      haptic(Haptics.ImpactFeedbackStyle.Light);
      setFavorites((prev) =>
        prev.some((t) => t.id === track.id)
          ? prev.filter((t) => t.id !== track.id)
          : [track, ...prev]
      );
    },
    [haptic]
  );

  const createPlaylist = useCallback(
    (name: string, initialTrack?: Track) => {
      const now = Date.now();
      const playlist: Playlist = {
        id: `pl_${now}_${Math.random().toString(36).slice(2, 6)}`,
        name,
        tracks: initialTrack ? [initialTrack] : [],
        createdAt: now,
        updatedAt: now,
      };
      setPlaylists((prev) => [playlist, ...prev]);
    },
    []
  );

  const deletePlaylist = useCallback((playlistId: string) => {
    setPlaylists((prev) => prev.filter((p) => p.id !== playlistId));
  }, []);

  const addTrackToPlaylist = useCallback((playlistId: string, track: Track) => {
    setPlaylists((prev) =>
      prev.map((pl) => {
        if (pl.id !== playlistId) return pl;
        if (pl.tracks.some((t) => t.id === track.id)) return pl;
        return {
          ...pl,
          tracks: [...pl.tracks, track],
          updatedAt: Date.now(),
        };
      })
    );
  }, []);

  const removeTrackFromPlaylist = useCallback(
    (playlistId: string, trackId: string) => {
      setPlaylists((prev) =>
        prev.map((pl) => {
          if (pl.id !== playlistId) return pl;
          return {
            ...pl,
            tracks: pl.tracks.filter((t) => t.id !== trackId),
            updatedAt: Date.now(),
          };
        })
      );
    },
    []
  );

  const importLocalAudio = useCallback(async (): Promise<number> => {
    try {
      const result = await DocumentPicker.getDocumentAsync({
        type: ['audio/*'],
        multiple: true,
        copyToCacheDirectory: true,
      });
      if (result.canceled || !result.assets || result.assets.length === 0) {
        return 0;
      }

      const added: Track[] = result.assets.map((asset, idx) => {
        const { title, artist } = cleanAudioFileName(asset.name || `Track ${idx + 1}`);
        const id = `local_${asset.name}_${asset.size ?? idx}`;
        return {
          id,
          title,
          artist,
          album: 'Device Audio',
          duration: 0,
          streamUrl: asset.uri,
          source: 'local',
          palette: pickTrackPalette(id),
          addedAt: Date.now(),
        };
      });

      setLocalTracks((prev) => {
        const existingIds = new Set(prev.map((t) => t.id));
        const unique = added.filter((t) => !existingIds.has(t.id));
        return [...unique, ...prev];
      });

      // Immediately play first imported file if nothing is playing
      if (!currentTrack && added.length > 0) {
        playTrack(added[0], added);
      }

      return added.length;
    } catch {
      return 0;
    }
  }, [currentTrack, playTrack]);

  const removeLocalTrack = useCallback((trackId: string) => {
    setLocalTracks((prev) => prev.filter((t) => t.id !== trackId));
  }, []);

  const addRecentSearch = useCallback((term: string) => {
    const clean = term.trim();
    if (!clean) return;
    setRecentSearches((prev) =>
      [clean, ...prev.filter((t) => t.toLowerCase() !== clean.toLowerCase())].slice(0, 10)
    );
  }, []);

  const clearRecentSearches = useCallback(() => setRecentSearches([]), []);
  const clearHistory = useCallback(() => setHistory([]), []);

  const updateSettings = useCallback(
    (patch: Partial<AppSettings>) => {
      setSettings((prev) => {
        const next = { ...prev, ...patch };
        if (typeof patch.defaultSpeed === 'number') {
          setPlaybackRateState(patch.defaultSpeed);
          try {
            player.setPlaybackRate(patch.defaultSpeed);
          } catch {
            // Ignore
          }
        }
        return next;
      });
    },
    [player]
  );

  const effectiveDuration =
    status.duration > 0 ? status.duration : currentTrack?.duration ?? 0;

  const value: PlayerContextValue = {
    currentTrack,
    queue,
    currentIndex,
    isPlaying: status.playing,
    isLoading: Boolean(currentTrack) && (!status.isLoaded || status.isBuffering),
    isLoaded: Boolean(status.isLoaded),
    isBuffering: Boolean(status.isBuffering),
    position: status.currentTime ?? 0,
    duration: effectiveDuration,
    shuffle,
    repeatMode,
    playbackRate,
    volume,
    muted,
    sleepMinutesRemaining,
    stopAfterTrack,
    accentColor,
    playbackError,

    nowPlayingVisible,
    openNowPlaying: () => setNowPlayingVisible(true),
    closeNowPlaying: () => setNowPlayingVisible(false),
    playlistSheetTrack,
    playlistSheetVisible,
    openPlaylistSheet: (track) => {
      setPlaylistSheetTrack(track);
      setPlaylistSheetVisible(true);
    },
    closePlaylistSheet: () => setPlaylistSheetVisible(false),
    settingsVisible,
    openSettings: () => setSettingsVisible(true),
    closeSettings: () => setSettingsVisible(false),

    lyrics,
    lyricsLoading,
    reloadLyrics: () => loadLyricsForTrack(currentTrack),

    favorites,
    playlists,
    localTracks,
    history,
    recentSearches,
    settings,

    playTrack,
    togglePlayPause,
    seekTo,
    skipNext,
    skipPrevious,
    toggleShuffle,
    cycleRepeat,
    setPlaybackRate,
    setVolume,
    toggleMute,
    setSleepTimer,
    setStopAfterTrack,
    jumpToQueueIndex,
    addToQueueNext,
    removeFromQueue,
    moveInQueue,
    clearUpcomingQueue,

    isFavorite,
    toggleFavorite,
    createPlaylist,
    deletePlaylist,
    addTrackToPlaylist,
    removeTrackFromPlaylist,
    importLocalAudio,
    removeLocalTrack,
    addRecentSearch,
    clearRecentSearches,
    clearHistory,
    updateSettings,
  };

  return (
    <PlayerContext.Provider value={value}>{children}</PlayerContext.Provider>
  );
};

export function usePlayer(): PlayerContextValue {
  const ctx = useContext(PlayerContext);
  if (!ctx) {
    throw new Error('usePlayer must be used inside a PlayerProvider');
  }
  return ctx;
}
