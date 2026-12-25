import { AccentMode, EqPreset, TrackPalette } from '../types/music';

export const COLORS = {
  bg: '#09090E',
  bgElevated: '#12121A',
  card: 'rgba(255, 255, 255, 0.06)',
  cardStrong: 'rgba(255, 255, 255, 0.11)',
  border: 'rgba(255, 255, 255, 0.10)',
  borderSubtle: 'rgba(255, 255, 255, 0.06)',
  textPrimary: '#F7F7FA',
  textSecondary: 'rgba(247, 247, 250, 0.68)',
  textMuted: 'rgba(247, 247, 250, 0.44)',
  danger: '#FF5C6C',
  success: '#34D399',
  black: '#000000',
  white: '#FFFFFF',
};

export const FIXED_ACCENTS: Record<Exclude<AccentMode, 'dynamic'>, string> = {
  red: '#FF334B',
  coral: '#FF5E7E',
  violet: '#9B7CFF',
  cyan: '#38BDF8',
  emerald: '#34D399',
};

const PALETTE_SWATCHES: TrackPalette[] = [
  {
    primary: '#FF4F79',
    secondary: '#5B193C',
    glow: 'rgba(255, 79, 121, 0.42)',
    surface: '#1F1119',
    accent: '#FF7A99',
  },
  {
    primary: '#7C5CFF',
    secondary: '#261B5C',
    glow: 'rgba(124, 92, 255, 0.42)',
    surface: '#151226',
    accent: '#A18AFF',
  },
  {
    primary: '#19C3E6',
    secondary: '#0E3A4A',
    glow: 'rgba(25, 195, 230, 0.38)',
    surface: '#0E1C22',
    accent: '#57D5EF',
  },
  {
    primary: '#FF8A3D',
    secondary: '#4E2410',
    glow: 'rgba(255, 138, 61, 0.40)',
    surface: '#1F140E',
    accent: '#FFA86B',
  },
  {
    primary: '#2DD4A0',
    secondary: '#0E3D31',
    glow: 'rgba(45, 212, 160, 0.38)',
    surface: '#0E1E1A',
    accent: '#5BE2B8',
  },
  {
    primary: '#E056FD',
    secondary: '#3D154E',
    glow: 'rgba(224, 86, 253, 0.38)',
    surface: '#1C1121',
    accent: '#EA86FF',
  },
  {
    primary: '#F4B942',
    secondary: '#4A340B',
    glow: 'rgba(244, 185, 66, 0.38)',
    surface: '#1F190D',
    accent: '#F7CD75',
  },
  {
    primary: '#4F8CFF',
    secondary: '#122959',
    glow: 'rgba(79, 140, 255, 0.42)',
    surface: '#101829',
    accent: '#7FAAFF',
  },
];

export const DEFAULT_PALETTE: TrackPalette = PALETTE_SWATCHES[0];

/**
 * Deterministically picks a rich ambient palette for a track so album art
 * dynamically drives the frosted-glass glow across the entire app.
 */
export function pickTrackPalette(seed: string): TrackPalette {
  let hash = 0;
  for (let i = 0; i < seed.length; i++) {
    hash = (hash * 31 + seed.charCodeAt(i)) | 0;
  }
  const index = Math.abs(hash) % PALETTE_SWATCHES.length;
  return PALETTE_SWATCHES[index];
}

export const GENRES = [
  'All',
  'Trending',
  'All-Time Hits',
  'Phonk',
  'Brazilian Phonk',
  'Hindi',
  'Bollywood',
  'Punjabi',
  'Hip-Hop/Rap',
  'Electronic',
  'Pop',
  'Lo-Fi',
  'Rock',
  'R&B/Soul',
  'Trap',
  'House',
  'Deep House',
  'Synthwave',
  'Workout',
  'Romantic',
  'Acoustic',
  'Indie',
  'Ambient',
  'Metal',
  'Jazz',
  'Classical',
  'Soundtrack',
] as const;

export const MOOD_CARDS = [
  { id: 'phonk', label: 'Phonk & Drift', query: 'phonk drift', colors: ['#7F1D1D', '#1E1B4B'] as const, icon: 'skull-outline' as const },
  { id: 'brphonk', label: 'Brazilian Phonk', query: 'brazilian phonk', colors: ['#9D174D', '#4C1D95'] as const, icon: 'flash-outline' as const },
  { id: 'hindi', label: 'Hindi & Bollywood', query: 'hindi bollywood', colors: ['#B45309', '#831843'] as const, icon: 'sparkles-outline' as const },
  { id: 'punjabi', label: 'Punjabi Hits', query: 'punjabi', colors: ['#C2410C', '#7C2D12'] as const, icon: 'mic-outline' as const },
  { id: 'chill', label: 'Chill & Lo-Fi', query: 'lofi chill', colors: ['#1E3A8A', '#312E81'] as const, icon: 'moon-outline' as const },
  { id: 'electronic', label: 'Electronic / EDM', query: 'electronic edm', colors: ['#6D28D9', '#BE185D'] as const, icon: 'radio-outline' as const },
  { id: 'hiphop', label: 'Hip-Hop & Trap', query: 'hip hop trap', colors: ['#3F3F46', '#78350F'] as const, icon: 'disc-outline' as const },
  { id: 'workout', label: 'Gym & Energy', query: 'gym bass workout', colors: ['#991B1B', '#701A75'] as const, icon: 'flame-outline' as const },
  { id: 'focus', label: 'Deep Focus', query: 'ambient focus', colors: ['#065F46', '#134E4A'] as const, icon: 'headset-outline' as const },
  { id: 'indie', label: 'Indie Vibes', query: 'indie', colors: ['#155E75', '#1E40AF'] as const, icon: 'musical-notes-outline' as const },
  { id: 'rnb', label: 'Late Night R&B', query: 'r&b soul', colors: ['#4C1D95', '#0F172A'] as const, icon: 'heart-outline' as const },
  { id: 'synth', label: 'Synthwave', query: 'synthwave retrowave', colors: ['#BE185D', '#1D4ED8'] as const, icon: 'planet-outline' as const },
];

export const SPEED_OPTIONS = [0.5, 0.75, 1.0, 1.25, 1.5, 2.0];

export const SLEEP_TIMER_OPTIONS = [
  { label: 'Off', minutes: 0 },
  { label: '10m', minutes: 10 },
  { label: '15m', minutes: 15 },
  { label: '30m', minutes: 30 },
  { label: '60m', minutes: 60 },
];

export const EQ_PRESETS: EqPreset[] = [
  { id: 'flat', label: 'Flat', description: 'Original balanced studio response', bands: [0, 0, 0, 0, 0] },
  { id: 'bass', label: 'Bass Boost', description: 'Deeper sub-bass and warm punch', bands: [7, 5, 0, -1, 0] },
  { id: 'vocal', label: 'Vocal', description: 'Clearer mids for lyrics & podcasts', bands: [-2, 1, 5, 4, 1] },
  { id: 'electronic', label: 'Electronic', description: 'V-shaped punchy club sound', bands: [6, 3, -1, 3, 6] },
  { id: 'acoustic', label: 'Acoustic', description: 'Warm strings and airy sparkle', bands: [3, 2, 1, 3, 4] },
  { id: 'treble', label: 'Treble Air', description: 'Bright shimmer and crisp hi-hats', bands: [-1, 0, 1, 4, 7] },
];

export const EQ_BAND_LABELS = ['60Hz', '230Hz', '910Hz', '3.6kHz', '14kHz'];
