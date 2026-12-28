import AsyncStorage from '@react-native-async-storage/async-storage';
import { AppSettings, Playlist, Track } from '../types/music';

const KEYS = {
  favorites: '@surbyte/favorites_v1',
  playlists: '@surbyte/playlists_v1',
  history: '@surbyte/history_v1',
  recentSearches: '@surbyte/recent_searches_v1',
  settings: '@surbyte/settings_v1',
  localTracks: '@surbyte/local_tracks_v1',
  lastQueue: '@surbyte/last_queue_v1',
  playCounts: '@surbyte/play_counts_v1',
};

export const DEFAULT_SETTINGS: AppSettings = {
  accentMode: 'dynamic',
  amoledBlack: false,
  motionCanvas: true,
  compactRows: false,
  defaultSpeed: 1.0,
  preservePitch: true,
  eqPreset: 'flat',
  crossfadeSeconds: 0,
  audioQualityWifi: 'high',
  audioQualityMobile: 'balanced',
  skipSilence: false,
  showStatsOnPlayer: true,
  autoFetchLyrics: true,
  lyricsSize: 'md',
  defaultHomeGenre: 'All',
  autoCheckUpdates: true,
  autoplay: true,
  hapticsEnabled: true,
  showSourceBadge: true,
  enabledSources: ['audius', 'jamendo', 'local'],
  jamendoClientId: '',
};

async function readJson<T>(key: string, fallback: T): Promise<T> {
  try {
    const raw = await AsyncStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

async function writeJson<T>(key: string, value: T): Promise<void> {
  try {
    await AsyncStorage.setItem(key, JSON.stringify(value));
  } catch {
    // Ignore storage quota errors gracefully
  }
}

export const storage = {
  loadFavorites: () => readJson<Track[]>(KEYS.favorites, []),
  saveFavorites: (tracks: Track[]) => writeJson(KEYS.favorites, tracks),

  loadPlaylists: () => readJson<Playlist[]>(KEYS.playlists, []),
  savePlaylists: (playlists: Playlist[]) => writeJson(KEYS.playlists, playlists),

  loadHistory: () => readJson<Track[]>(KEYS.history, []),
  saveHistory: (tracks: Track[]) => writeJson(KEYS.history, tracks.slice(0, 40)),

  loadRecentSearches: () => readJson<string[]>(KEYS.recentSearches, []),
  saveRecentSearches: (terms: string[]) => writeJson(KEYS.recentSearches, terms.slice(0, 12)),

  loadSettings: async (): Promise<AppSettings> => {
    const stored = await readJson<Partial<AppSettings>>(KEYS.settings, {});
    return { ...DEFAULT_SETTINGS, ...stored };
  },
  saveSettings: (settings: AppSettings) => writeJson(KEYS.settings, settings),

  loadLocalTracks: () => readJson<Track[]>(KEYS.localTracks, []),
  saveLocalTracks: (tracks: Track[]) => writeJson(KEYS.localTracks, tracks),

  loadLastQueue: () =>
    readJson<{ queue: Track[]; index: number; position: number }>(KEYS.lastQueue, {
      queue: [],
      index: -1,
      position: 0,
    }),
  saveLastQueue: (queue: Track[], index: number, position: number) =>
    writeJson(KEYS.lastQueue, { queue: queue.slice(0, 60), index, position }),

  loadPlayCounts: () => readJson<Record<string, number>>(KEYS.playCounts, {}),
  savePlayCounts: (counts: Record<string, number>) => writeJson(KEYS.playCounts, counts),
};
