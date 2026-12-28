import { AppSettings, Track, TrackSource } from '../types/music';
import { getTrendingTracks, searchAudiusTracks } from './audius';
import { pickTrackPalette } from '../theme/tokens';

export interface MusicSourceInfo {
  id: TrackSource;
  name: string;
  description: string;
  requiresKey?: boolean;
}

export const MUSIC_SOURCES: MusicSourceInfo[] = [
  {
    id: 'audius',
    name: 'Audius (Full-Length HD)',
    description: 'Free open streaming catalog • No API key needed',
  },
  {
    id: 'jamendo',
    name: 'Jamendo (Creative Commons)',
    description: '600K+ legal full-length tracks via API v3.0',
    requiresKey: true,
  },
  {
    id: 'podcast',
    name: 'Podcasts (Full RSS Audio)',
    description: 'Full-length audio shows via public RSS enclosures',
  },
  {
    id: 'local',
    name: 'Local Device Audio',
    description: 'Play your own offline audio files',
  },
];

async function searchJamendo(
  clientId: string,
  query: string,
  limit = 25,
  offset = 0
): Promise<Track[]> {
  const cid = clientId.trim();
  const q = query.trim();
  if (!cid || !q) return [];
  const url = `https://api.jamendo.com/v3.0/tracks/?client_id=${encodeURIComponent(
    cid
  )}&format=json&limit=${limit}&offset=${offset}&audioformat=mp32&search=${encodeURIComponent(
    q
  )}`;
  const res = await fetch(url);
  if (!res.ok) throw new Error(`Jamendo HTTP ${res.status}`);
  const json = (await res.json()) as {
    results?: Array<{
      id?: string;
      name?: string;
      artist_name?: string;
      album_name?: string;
      duration?: number;
      audio?: string;
      album_image?: string;
      image?: string;
    }>;
  };
  return (json.results ?? [])
    .filter((item) => item.id && item.audio)
    .map((item) => {
      const title = item.name?.trim() || 'Untitled';
      const artist = item.artist_name?.trim() || 'Jamendo Artist';
      return {
        id: `jamendo_${item.id}`,
        title,
        artist,
        album: item.album_name?.trim() || undefined,
        genre: 'Jamendo',
        duration: item.duration ?? 0,
        artworkUrl: item.album_image || item.image || undefined,
        streamUrl: item.audio!,
        source: 'jamendo' as const,
        palette: pickTrackPalette(`jamendo-${item.id}-${title}`),
      };
    });
}

async function getJamendoTrending(
  clientId: string,
  genre: string,
  limit = 20
): Promise<Track[]> {
  const cid = clientId.trim();
  if (!cid) return [];
  const tag =
    genre === 'All' || genre === 'Trending'
      ? ''
      : `&tags=${encodeURIComponent(genre.toLowerCase())}`;
  const url = `https://api.jamendo.com/v3.0/tracks/?client_id=${encodeURIComponent(
    cid
  )}&format=json&limit=${limit}&order=popularity_week&audioformat=mp32${tag}`;
  const res = await fetch(url);
  if (!res.ok) return [];
  const json = (await res.json()) as {
    results?: Array<{
      id?: string;
      name?: string;
      artist_name?: string;
      album_name?: string;
      duration?: number;
      audio?: string;
      album_image?: string;
      image?: string;
    }>;
  };
  return (json.results ?? [])
    .filter((item) => item.id && item.audio)
    .map((item) => {
      const title = item.name?.trim() || 'Untitled';
      const artist = item.artist_name?.trim() || 'Jamendo Artist';
      return {
        id: `jamendo_${item.id}`,
        title,
        artist,
        album: item.album_name?.trim() || undefined,
        genre: 'Jamendo',
        duration: item.duration ?? 0,
        artworkUrl: item.album_image || item.image || undefined,
        streamUrl: item.audio!,
        source: 'jamendo' as const,
        palette: pickTrackPalette(`jamendo-${item.id}-${title}`),
      };
    });
}

function dedupeKey(t: Track): string {
  const normTitle = t.title.toLowerCase().replace(/[^a-z0-9]/g, '');
  const normArtist = t.artist.toLowerCase().replace(/[^a-z0-9]/g, '');
  return normTitle.length >= 3 ? `${normTitle}_${normArtist}` : t.id;
}

export async function unifiedSearch(
  query: string,
  settings: AppSettings,
  localTracks: Track[],
  limitPerSource = 25,
  offset = 0
): Promise<{ tracks: Track[]; errors: string[] }> {
  const q = query.trim();
  if (!q) return { tracks: [], errors: [] };

  const tasks: Array<Promise<{ source: TrackSource; items: Track[]; error?: string }>> = [];
  const enabled = settings.enabledSources ?? ['audius', 'jamendo', 'local'];

  if (enabled.includes('local')) {
    const ql = q.toLowerCase();
    const matchedLocal = localTracks
      .filter(
        (t) =>
          t.title.toLowerCase().includes(ql) ||
          t.artist.toLowerCase().includes(ql) ||
          (t.album?.toLowerCase().includes(ql) ?? false)
      )
      .slice(offset, offset + limitPerSource);
    tasks.push(Promise.resolve({ source: 'local', items: matchedLocal }));
  }

  if (enabled.includes('audius')) {
    tasks.push(
      searchAudiusTracks(q, limitPerSource, offset)
        .then((items) => ({ source: 'audius' as const, items }))
        .catch((err) => ({
          source: 'audius' as const,
          items: [],
          error: err instanceof Error ? err.message : 'Audius failed',
        }))
    );
  }

  if (enabled.includes('jamendo') && settings.jamendoClientId?.trim()) {
    tasks.push(
      searchJamendo(settings.jamendoClientId, q, limitPerSource, offset)
        .then((items) => ({ source: 'jamendo' as const, items }))
        .catch((err) => ({
          source: 'jamendo' as const,
          items: [],
          error: err instanceof Error ? err.message : 'Jamendo failed',
        }))
    );
  }

  const settled = await Promise.all(tasks);
  const errors = settled.map((r) => r.error).filter((e): e is string => Boolean(e));

  // Interleave in user priority order + deduplicate across providers
  const out: Track[] = [];
  const seenIds = new Set<string>();
  const seenKeys = new Set<string>();
  const maxLen = Math.max(0, ...settled.map((r) => r.items.length));
  for (let i = 0; i < maxLen; i++) {
    for (const r of settled) {
      const t = r.items[i];
      if (!t) continue;
      if (!seenIds.has(t.id) && !seenKeys.has(dedupeKey(t))) {
        seenIds.add(t.id);
        seenKeys.add(dedupeKey(t));
        out.push(t);
      }
    }
  }

  return { tracks: out, errors };
}

export async function unifiedTrending(
  genre: string,
  settings: AppSettings,
  limit = 35,
  time: 'week' | 'month' | 'allTime' = 'week'
): Promise<Track[]> {
  const enabled = settings.enabledSources ?? ['audius', 'jamendo', 'local'];
  const lists = await Promise.all([
    enabled.includes('audius')
      ? getTrendingTracks(genre, limit, time).catch(() => [])
      : Promise.resolve([]),
    enabled.includes('jamendo') && settings.jamendoClientId?.trim()
      ? getJamendoTrending(settings.jamendoClientId, genre, 15).catch(() => [])
      : Promise.resolve([]),
  ]);
  const out: Track[] = [];
  const seen = new Set<string>();
  for (const list of lists) {
    for (const t of list) {
      if (!seen.has(t.id)) {
        seen.add(t.id);
        out.push(t);
      }
    }
  }
  return out;
}
