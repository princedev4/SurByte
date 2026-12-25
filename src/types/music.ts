export type TrackSource = 'audius' | 'local';

export type RepeatMode = 'off' | 'all' | 'one';

export type AccentMode = 'dynamic' | 'coral' | 'violet' | 'cyan' | 'emerald';

export type TabName = 'home' | 'search' | 'library';

export type EqPresetId =
  | 'flat'
  | 'bass'
  | 'vocal'
  | 'electronic'
  | 'acoustic'
  | 'treble';

export interface TrackPalette {
  primary: string;
  secondary: string;
  glow: string;
  surface: string;
  accent: string;
}

export interface Track {
  id: string;
  title: string;
  artist: string;
  album?: string;
  genre?: string;
  mood?: string;
  duration: number; // seconds
  artworkUrl?: string;
  streamUrl: string;
  source: TrackSource;
  playCount?: number;
  favoriteCount?: number;
  palette: TrackPalette;
  addedAt?: number;
}

export interface Playlist {
  id: string;
  name: string;
  description?: string;
  tracks: Track[];
  createdAt: number;
  updatedAt: number;
}

export interface LyricLine {
  time: number; // seconds
  text: string;
}

export interface LyricsResult {
  synced: LyricLine[];
  plain: string | null;
  source: 'lrclib' | 'none';
  trackName?: string;
  artistName?: string;
}

export interface EqPreset {
  id: EqPresetId;
  label: string;
  description: string;
  bands: [number, number, number, number, number]; // 60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz (-12..+12 dB)
}

export interface AppSettings {
  accentMode: AccentMode;
  defaultSpeed: number;
  preservePitch: boolean;
  eqPreset: EqPresetId;
  crossfadeSeconds: number;
  autoplay: boolean;
  hapticsEnabled: boolean;
  showSourceBadge: boolean;
}
