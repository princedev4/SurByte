import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';
import { Platform } from 'react-native';
import {
  setAudioModeAsync,
  setIsAudioActiveAsync,
  useAudioPlayer,
  useAudioPlayerStatus,
} from 'expo-audio';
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
import { unifiedSearch, unifiedTrending } from '../services/sources';
import { FIXED_ACCENTS } from '../theme/tokens';

const EMPTY_LYRICS: LyricsResult = {
  synced: [],
  plain: null,
  source: 'none',
};

// Gentle headroom on Android avoids 0 dBFS clipping/crackling ("phata hua")
// on heavily mastered Phonk/Trap tracks while keeping volume strong & clean.
const OUTPUT_HEADROOM = Platform.OS === 'android' ? 0.86 : 1.0;

function toOutputVolume(sliderVol: number, isMuted: boolean): number {
  if (isMuted) return 0;
  return Math.max(0, Math.min(1, sliderVol)) * OUTPUT_HEADROOM;
}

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
  searchLyricsManually: (title: string, artist: string) => Promise<void>;

  favorites: Track[];
  playlists: Playlist[];
  history: Track[];
  localTracks: Track[];
  playCounts: Record<string, number>;
  mostPlayed: Track[];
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
  addToQueueLast: (track: Track) => void;
  removeFromQueue: (index: number) => void;
  moveInQueue: (from: number, to: number) => void;
  clearUpcomingQueue: () => void;
  saveQueueAsPlaylist: (name: string) => void;

  isFavorite: (trackId: string) => boolean;
  toggleFavorite: (track: Track) => void;
  createPlaylist: (name: string, initialTrack?: Track) => void;
  renamePlaylist: (playlistId: string, newName: string) => void;
  deletePlaylist: (playlistId: string) => void;
  addTrackToPlaylist: (playlistId: string, track: Track) => void;
  removeTrackFromPlaylist: (playlistId: string, trackId: string) => void;
  addLocalTrack: (track: Track) => void;
  removeLocalTrack: (trackId: string) => void;
  addRecentSearch: (term: string) => void;
  clearRecentSearches: () => void;
  clearHistory: () => void;
  updateSettings: (patch: Partial<AppSettings>) => void;
  resetSettings: () => void;
}

const PlayerContext = createContext<PlayerContextValue | null>(null);

export const PlayerProvider: React.FC<{ children: React.ReactNode }> = ({
  children,
}) => {
  const player = useAudioPlayer(null, {
    updateInterval: 450,
    keepAudioSessionActive: true,
    preferredForwardBufferDuration: 20,
  });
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
  const [history, setHistory] = useState<Track[]>([]);
  const [localTracks, setLocalTracks] = useState<Track[]>([]);
  const [playCounts, setPlayCounts] = useState<Record<string, number>>({});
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
      const [favs, pls, hist, searches, savedSettings, locals, counts, savedQueue] =
        await Promise.all([
          storage.loadFavorites(),
          storage.loadPlaylists(),
          storage.loadHistory(),
          storage.loadRecentSearches(),
          storage.loadSettings(),
          storage.loadLocalTracks(),
          storage.loadPlayCounts(),
          storage.loadLastQueue(),
        ]);
      if (!active) return;
      setFavorites(favs);
      setPlaylists(pls);
      setHistory(hist);
      setLocalTracks(locals);
      setPlayCounts(counts);
      setRecentSearches(searches);
      setSettings(savedSettings);
      setPlaybackRateState(savedSettings.defaultSpeed);
      if (savedQueue.queue.length > 0) {
        const safeIdx = Math.max(
          0,
          Math.min(savedQueue.index, savedQueue.queue.length - 1)
        );
        setQueue(savedQueue.queue);
        setCurrentIndex(safeIdx);
      }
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
    if (hydrated) storage.saveHistory(history);
  }, [history, hydrated]);
  useEffect(() => {
    if (hydrated) storage.saveLocalTracks(localTracks);
  }, [localTracks, hydrated]);
  useEffect(() => {
    if (hydrated) storage.savePlayCounts(playCounts);
  }, [playCounts, hydrated]);
  useEffect(() => {
    if (hydrated) storage.saveLastQueue(queue, currentIndex, 0);
  }, [queue, currentIndex, hydrated]);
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
      // Only engage Sonic pitch-correction DSP when speed differs from 1.0x
      // to keep normal 1.0x audio crystal-clear without distortion/crackling.
      const rateChanged = Math.abs(playbackRate - 1.0) > 0.01;
      player.shouldCorrectPitch = rateChanged ? settings.preservePitch : false;
    } catch {
      // Ignore
    }
  }, [settings.preservePitch, playbackRate, player]);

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
    setPlayCounts((prev) => ({
      ...prev,
      [track.id]: (prev[track.id] ?? 0) + 1,
    }));
  }, []);

  const mostPlayed = useMemo(() => {
    const map = new Map<string, Track>();
    for (const t of [...history, ...favorites, ...localTracks]) {
      if (!map.has(t.id)) map.set(t.id, t);
    }
    return Array.from(map.values())
      .filter((t) => (playCounts[t.id] ?? 0) > 0)
      .sort((a, b) => (playCounts[b.id] ?? 0) - (playCounts[a.id] ?? 0))
      .slice(0, 30);
  }, [history, favorites, localTracks, playCounts]);

  const clearFade = useCallback(() => {
    if (fadeIntervalRef.current) {
      clearInterval(fadeIntervalRef.current);
      fadeIntervalRef.current = null;
    }
  }, []);

  const runFadeIn = useCallback(
    (targetVol: number, seconds: number) => {
      clearFade();
      const outTarget = toOutputVolume(targetVol, muted);
      if (seconds <= 0 || muted || outTarget <= 0) {
        try {
          player.muted = muted;
          player.volume = outTarget;
        } catch {
          // Ignore
        }
        return;
      }
      const steps = Math.max(8, Math.round(seconds * 5));
      let step = 0;
      try {
        player.muted = false;
        player.volume = 0.08 * outTarget;
      } catch {
        return;
      }
      fadeIntervalRef.current = setInterval(() => {
        step += 1;
        const ratio = Math.min(1, step / steps);
        try {
          player.volume = outTarget * ratio;
        } catch {
          clearFade();
          return;
        }
        if (step >= steps) {
          clearFade();
        }
      }, 200);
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
        const outVol = toOutputVolume(volume, muted);
        player.muted = muted;
        player.volume = muted ? 0 : fadeSec > 0 ? 0.08 * outVol : outVol;
        const rateChanged = Math.abs(playbackRate - 1.0) > 0.01;
        player.shouldCorrectPitch = rateChanged ? settings.preservePitch : false;
        if (rateChanged) {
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

  const searchLyricsManually = useCallback(
    async (title: string, artist: string) => {
      const cleanTitle = title.trim();
      if (!cleanTitle) return;
      setLyricsLoading(true);
      const result = await fetchLyrics(cleanTitle, artist.trim(), currentTrack?.duration);
      setLyrics(result);
      setLyricsLoading(false);
    },
    [currentTrack?.duration]
  );

  useEffect(() => {
    if (settings.autoFetchLyrics) {
      loadLyricsForTrack(currentTrack);
    } else {
      setLyrics(EMPTY_LYRICS);
      setLyricsLoading(false);
    }
  }, [currentTrack?.id, settings.autoFetchLyrics, loadLyricsForTrack]);

function detectRadioGenre(track: Track): string {
  const hay = `${track.genre ?? ''} ${track.title} ${track.album ?? ''} ${track.artist}`.toLowerCase();
  if (/bhojpuri|pawan singh|khesari|neelkamal|shilpi raj/.test(hay)) return 'Bhojpuri';
  if (/punjabi|aujla|diljit|sidhu|ap dhillon/.test(hay)) return 'Punjabi';
  if (/haryanvi|sapna/.test(hay)) return 'Haryanvi';
  if (/phonk|brazilian|drift|montagem/.test(hay)) return 'Phonk';
  if (/bhajan|aarti|chalisa/.test(hay)) return 'Bhajan';
  if (/hindi|bollywood|arijit|shreya|kumar sanu|alka|kishore/.test(hay)) return 'Bollywood';
  if (/south|tamil|telugu|malayalam/.test(hay)) return 'South Indian';
  if (/lofi|lo-fi|chill/.test(hay)) return 'Lo-Fi';
  if (/electronic|edm|house/.test(hay)) return 'Electronic';
  if (/hip|rap/.test(hay)) return 'Hip-Hop/Rap';
  return track.genre && track.genre.toLowerCase() !== 'music' ? track.genre : 'All';
}

function diversifyByArtist(seed: Track, candidates: Track[], existingIds: Set<string>): Track[] {
  const seedArtist = seed.artist.trim().toLowerCase();
  const seenArtists = new Set<string>(seedArtist ? [seedArtist] : []);
  const shuffled = [...candidates].sort(() => Math.random() - 0.5);
  const picked: Track[] = [];
  for (const c of shuffled) {
    if (c.id === seed.id || existingIds.has(c.id)) continue;
    const normArtist = c.artist.trim().toLowerCase();
    if (normArtist && seenArtists.has(normArtist)) continue;
    if (normArtist) seenArtists.add(normArtist);
    picked.push(c);
    if (picked.length >= 15) break;
  }
  return picked;
}

  // Core transport actions
  const appendDiverseRadio = useCallback(
    async (seedTrack: Track, currentQueueSnapshot: Track[]) => {
      try {
        const genre = detectRadioGenre(seedTrack);
        const [trending, searchRes] = await Promise.all([
          unifiedTrending(genre, settings, 26, 'week').catch(() => []),
          genre !== 'All'
            ? unifiedSearch(`${genre} hits`, settings, localTracks, 20, 0)
                .then((r) => r.tracks)
                .catch(() => [])
            : Promise.resolve([]),
        ]);
        const existingIds = new Set(currentQueueSnapshot.map((t) => t.id));
        const diverse = diversifyByArtist(seedTrack, [...trending, ...searchRes], existingIds);
        if (diverse.length === 0) return;
        setQueue((prev) => {
          const prevIds = new Set(prev.map((t) => t.id));
          const fresh = diverse.filter((t) => !prevIds.has(t.id));
          return fresh.length > 0 ? [...prev, ...fresh] : prev;
        });
      } catch {
        // Non-fatal radio fetch
      }
    },
    [settings, localTracks]
  );

  const playTrack = useCallback(
    (track: Track, newQueue?: Track[]) => {
      haptic(Haptics.ImpactFeedbackStyle.Light);
      const rawQueue =
        newQueue && newQueue.length > 0
          ? newQueue
          : queue.length > 0
          ? queue
          : [track];

      const seedArtist = track.artist.trim().toLowerCase();
      const sameArtistCount = rawQueue.filter(
        (t) => t.artist.trim().toLowerCase() === seedArtist
      ).length;
      const isSingleOrSameArtist =
        rawQueue.length <= 1 || sameArtistCount * 2 >= rawQueue.length;

      let finalQueue = rawQueue;
      let idx = finalQueue.findIndex((t) => t.id === track.id);
      if (isSingleOrSameArtist) {
        const otherArtists = diversifyByArtist(track, rawQueue, new Set());
        finalQueue = [track, ...otherArtists];
        idx = 0;
      } else if (idx === -1) {
        finalQueue = [track, ...rawQueue];
        idx = 0;
      }

      setQueue(finalQueue);
      setCurrentIndex(idx);
      loadAndPlay(track);

      if (isSingleOrSameArtist || finalQueue.length - idx <= 3) {
        appendDiverseRadio(track, finalQueue);
      }
    },
    [queue, loadAndPlay, haptic, appendDiverseRadio]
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
        player.volume = toOutputVolume(volume, muted) * ratio;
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
      if (loadedTrackIdRef.current !== currentTrack.id) {
        loadAndPlay(currentTrack);
        return;
      }
      if (status.playing) {
        player.pause();
      } else {
        setIsAudioActiveAsync(true).catch(() => undefined);
        player.muted = muted;
        player.volume = toOutputVolume(volume, muted);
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
  }, [currentTrack, loadAndPlay, status.playing, status.didJustFinish, status.duration, muted, volume, player, haptic]);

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
        const rateChanged = Math.abs(rate - 1.0) > 0.01;
        player.shouldCorrectPitch = rateChanged ? settings.preservePitch : false;
        player.setPlaybackRate(rate);
      } catch {
        // Applied on next load
      }
    },
    [player, settings.preservePitch, haptic]
  );

  const setVolume = useCallback(
    (nextVol: number) => {
      const clamped = Math.max(0, Math.min(1, nextVol));
      setVolumeState(clamped);
      const shouldMute = clamped <= 0.001;
      setMuted(shouldMute);
      try {
        player.muted = shouldMute;
        player.volume = toOutputVolume(clamped, shouldMute);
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
        player.volume = toOutputVolume(restoreVol, nextMuted);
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

  const addToQueueLast = useCallback(
    (track: Track) => {
      haptic(Haptics.ImpactFeedbackStyle.Light);
      if (queue.length === 0) {
        playTrack(track, [track]);
        return;
      }
      setQueue((prev) => [...prev, track]);
    },
    [queue.length, playTrack, haptic]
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

  const saveQueueAsPlaylist = useCallback(
    (name: string) => {
      const trimmed = name.trim();
      if (!trimmed || queue.length === 0) return;
      haptic(Haptics.ImpactFeedbackStyle.Medium);
      const now = Date.now();
      const created: Playlist = {
        id: `pl_${now}_${Math.random().toString(36).slice(2, 6)}`,
        name: trimmed,
        tracks: [...queue],
        createdAt: now,
        updatedAt: now,
      };
      setPlaylists((prev) => [created, ...prev]);
    },
    [queue, haptic]
  );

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

  const renamePlaylist = useCallback((playlistId: string, newName: string) => {
    const trimmed = newName.trim();
    if (!trimmed) return;
    setPlaylists((prev) =>
      prev.map((p) =>
        p.id === playlistId ? { ...p, name: trimmed, updatedAt: Date.now() } : p
      )
    );
  }, []);

  const addLocalTrack = useCallback((track: Track) => {
    setLocalTracks((prev) => [
      track,
      ...prev.filter((t) => t.id !== track.id && t.streamUrl !== track.streamUrl),
    ]);
  }, []);

  const removeLocalTrack = useCallback((trackId: string) => {
    setLocalTracks((prev) => prev.filter((t) => t.id !== trackId));
  }, []);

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

  const resetSettings = useCallback(() => {
    setSettings(DEFAULT_SETTINGS);
    setPlaybackRateState(DEFAULT_SETTINGS.defaultSpeed);
    try {
      player.setPlaybackRate(DEFAULT_SETTINGS.defaultSpeed);
    } catch {
      // Ignore
    }
  }, [player]);

  const effectiveDuration =
    status.duration > 0 ? status.duration : currentTrack?.duration ?? 0;

  const value: PlayerContextValue = {
    currentTrack,
    queue,
    currentIndex,
    isPlaying: status.playing,
    isLoading:
      Boolean(currentTrack) &&
      !status.playing &&
      !playbackError &&
      !status.isLoaded,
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
    searchLyricsManually,

    favorites,
    playlists,
    history,
    localTracks,
    playCounts,
    mostPlayed,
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
    addToQueueLast,
    removeFromQueue,
    moveInQueue,
    clearUpcomingQueue,
    saveQueueAsPlaylist,

    isFavorite,
    toggleFavorite,
    createPlaylist,
    renamePlaylist,
    deletePlaylist,
    addTrackToPlaylist,
    removeTrackFromPlaylist,
    addLocalTrack,
    removeLocalTrack,
    addRecentSearch,
    clearRecentSearches,
    clearHistory,
    updateSettings,
    resetSettings,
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
