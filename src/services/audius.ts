import { Track } from '../types/music';
import { pickTrackPalette } from '../theme/tokens';

const APP_NAME = 'SurByte';
const FALLBACK_HOSTS = [
  'https://api.audius.co',
  'https://discoveryprovider.audius.co',
  'https://discoveryprovider2.audius.co',
];

let cachedHost: string | null = null;
let cachedHostAt = 0;

interface AudiusUser {
  name?: string;
  handle?: string;
}

interface AudiusArtwork {
  '150x150'?: string;
  '480x480'?: string;
  '1000x1000'?: string;
}

interface AudiusTrack {
  id: string;
  title?: string;
  genre?: string;
  mood?: string;
  duration?: number;
  play_count?: number;
  favorite_count?: number;
  artwork?: AudiusArtwork | null;
  user?: AudiusUser;
}

// Smart category-to-search mapping so virtual categories like Phonk, Hindi,
// Punjabi, Bollywood & All-Time Hits always return rich, full-length songs.
const SEARCH_CATEGORIES: Record<string, string> = {
  Phonk: 'phonk drift phonk',
  'Brazilian Phonk': 'brazilian phonk funk',
  Hindi: 'hindi song',
  Bollywood: 'bollywood hindi mashup',
  Punjabi: 'punjabi song',
  'Lo-Fi': 'lofi chill beats',
  Workout: 'gym workout phonk bass',
  Romantic: 'romantic love hindi',
  Synthwave: 'synthwave retrowave',
  'Deep House': 'deep house mix',
};

const REAL_AUDIUS_GENRES = new Set([
  'Electronic',
  'Rock',
  'Metal',
  'Alternative',
  'Hip-Hop/Rap',
  'Experimental',
  'Punk',
  'Folk',
  'Pop',
  'Ambient',
  'Soundtrack',
  'World',
  'Jazz',
  'Acoustic',
  'Funk',
  'R&B/Soul',
  'Devotional',
  'Classical',
  'Reggae',
  'Indie',
  'Trap',
  'Dubstep',
  'Drum & Bass',
  'House',
]);

async function resolveAudiusHost(): Promise<string> {
  if (cachedHost && Date.now() - cachedHostAt < 10 * 60 * 1000) {
    return cachedHost;
  }

  try {
    const res = await fetch('https://api.audius.co');
    if (res.ok) {
      const json = (await res.json()) as { data?: string[] };
      if (Array.isArray(json.data) && json.data.length > 0) {
        cachedHost = json.data[0];
        cachedHostAt = Date.now();
        return cachedHost;
      }
    }
  } catch {
    // Fall back to known discovery hosts
  }

  return FALLBACK_HOSTS[0];
}

function mapAudiusTrack(item: AudiusTrack, host: string): Track {
  const title = item.title?.trim() || 'Untitled';
  const artist = item.user?.name?.trim() || item.user?.handle || 'Independent Artist';
  const artworkUrl =
    item.artwork?.['480x480'] || item.artwork?.['1000x1000'] || item.artwork?.['150x150'];

  return {
    id: `audius_${item.id}`,
    title,
    artist,
    genre: item.genre || undefined,
    mood: item.mood || undefined,
    duration: typeof item.duration === 'number' ? item.duration : 0,
    artworkUrl,
    streamUrl: `${host}/v1/tracks/${encodeURIComponent(item.id)}/stream?app_name=${APP_NAME}`,
    source: 'audius',
    playCount: item.play_count,
    favoriteCount: item.favorite_count,
    palette: pickTrackPalette(`${item.id}-${title}-${artist}`),
  };
}

async function fetchFromHost<T>(path: string): Promise<{ data: T; host: string }> {
  const primary = await resolveAudiusHost();
  const candidates = [primary, ...FALLBACK_HOSTS.filter((h) => h !== primary)];

  let lastError: unknown;
  for (const host of candidates) {
    try {
      const separator = path.includes('?') ? '&' : '?';
      const url = `${host}${path}${separator}app_name=${APP_NAME}`;
      const res = await fetch(url);
      if (!res.ok) throw new Error(`Audius HTTP ${res.status}`);
      const json = (await res.json()) as { data?: T };
      if (json.data !== undefined) {
        cachedHost = host;
        cachedHostAt = Date.now();
        return { data: json.data, host };
      }
    } catch (err) {
      lastError = err;
    }
  }

  throw lastError instanceof Error
    ? lastError
    : new Error('Unable to reach Audius music catalog right now.');
}

function dedupeTracks(tracks: Track[]): Track[] {
  const seen = new Set<string>();
  const out: Track[] = [];
  for (const t of tracks) {
    if (!seen.has(t.id)) {
      seen.add(t.id);
      out.push(t);
    }
  }
  return out;
}

export async function getTrendingTracks(
  genre?: string,
  limit = 50,
  time: 'week' | 'month' | 'allTime' = 'week'
): Promise<Track[]> {
  // Route curated virtual categories cleanly to full-song Audius search
  if (genre && genre === 'All-Time Hits') {
    const params = new URLSearchParams({ limit: String(limit), time: 'allTime' });
    const { data, host } = await fetchFromHost<AudiusTrack[]>(
      `/v1/tracks/trending?${params.toString()}`
    );
    return dedupeTracks(
      (Array.isArray(data) ? data : []).map((item) => mapAudiusTrack(item, host))
    );
  }

  if (genre && SEARCH_CATEGORIES[genre]) {
    return searchAudiusTracks(SEARCH_CATEGORIES[genre], limit, 0);
  }

  const params = new URLSearchParams({ limit: String(limit), time });
  if (genre && genre !== 'All' && genre !== 'Trending' && REAL_AUDIUS_GENRES.has(genre)) {
    params.set('genre', genre);
  }
  const { data, host } = await fetchFromHost<AudiusTrack[]>(
    `/v1/tracks/trending?${params.toString()}`
  );
  return dedupeTracks(
    (Array.isArray(data) ? data : []).map((item) => mapAudiusTrack(item, host))
  );
}

export async function searchAudiusTracks(
  query: string,
  limit = 50,
  offset = 0
): Promise<Track[]> {
  const trimmed = query.trim();
  if (!trimmed) return [];
  const params = new URLSearchParams({
    query: trimmed,
    limit: String(limit),
    offset: String(offset),
  });
  const { data, host } = await fetchFromHost<AudiusTrack[]>(
    `/v1/tracks/search?${params.toString()}`
  );
  return dedupeTracks(
    (Array.isArray(data) ? data : []).map((item) => mapAudiusTrack(item, host))
  );
}

export interface HomeShelves {
  trending: Track[];
  phonk: Track[];
  hindi: Track[];
  punjabi: Track[];
  allTime: Track[];
}

export async function getHomeDiscoveryShelves(): Promise<HomeShelves> {
  const [trendingRes, phonkRes, hindiRes, punjabiRes, allTimeRes] =
    await Promise.allSettled([
      getTrendingTracks('All', 50, 'week'),
      searchAudiusTracks('phonk drift', 20, 0),
      searchAudiusTracks('hindi bollywood song', 20, 0),
      searchAudiusTracks('punjabi song', 20, 0),
      getTrendingTracks('All-Time Hits', 20, 'allTime'),
    ]);

  const pick = (r: PromiseSettledResult<Track[]>): Track[] =>
    r.status === 'fulfilled' ? r.value : [];

  const trending = pick(trendingRes);
  if (
    trending.length === 0 &&
    phonkRes.status === 'rejected' &&
    hindiRes.status === 'rejected'
  ) {
    throw new Error('Unable to reach Audius music catalog right now.');
  }

  return {
    trending,
    phonk: pick(phonkRes),
    hindi: pick(hindiRes),
    punjabi: pick(punjabiRes),
    allTime: pick(allTimeRes),
  };
}
