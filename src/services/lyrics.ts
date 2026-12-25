import { LyricLine, LyricsResult } from '../types/music';

const LRCLIB_BASE = 'https://lrclib.net/api';

interface LrcLibItem {
  id: number;
  trackName?: string;
  artistName?: string;
  syncedLyrics?: string | null;
  plainLyrics?: string | null;
}

const TIMESTAMP_REGEX = /\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?\]/g;

/**
 * Parses standard LRC timestamps like [01:23.45] into sorted LyricLine entries.
 */
export function parseLrc(lrc: string): LyricLine[] {
  const lines: LyricLine[] = [];
  const rawLines = lrc.split(/\r?\n/);

  for (const raw of rawLines) {
    const trimmed = raw.trim();
    if (!trimmed) continue;

    TIMESTAMP_REGEX.lastIndex = 0;
    const timestamps: number[] = [];
    let match: RegExpExecArray | null;
    while ((match = TIMESTAMP_REGEX.exec(trimmed)) !== null) {
      const minutes = parseInt(match[1], 10);
      const seconds = parseInt(match[2], 10);
      const fracStr = match[3] ?? '0';
      const frac = parseInt(fracStr, 10) / Math.pow(10, fracStr.length);
      timestamps.push(minutes * 60 + seconds + frac);
    }

    if (timestamps.length === 0) continue;

    const text = trimmed.replace(TIMESTAMP_REGEX, '').trim();
    for (const time of timestamps) {
      lines.push({ time, text: text || '♪' });
    }
  }

  return lines.sort((a, b) => a.time - b.time);
}

/**
 * Finds the active lyric line index for the current playback position.
 */
export function findActiveLyricIndex(lines: LyricLine[], positionSeconds: number): number {
  if (lines.length === 0) return -1;
  let active = -1;
  for (let i = 0; i < lines.length; i++) {
    if (lines[i].time <= positionSeconds + 0.25) {
      active = i;
    } else {
      break;
    }
  }
  return active;
}

function cleanQueryTerm(value: string): string {
  return value
    .replace(/\(.*?(official|audio|video|remix|prod\.?|feat\.?|ft\.?).*?\)/gi, '')
    .replace(/\[.*?\]/g, '')
    .replace(/\s+/g, ' ')
    .trim();
}

/**
 * Fetches synced (or plain) lyrics from the free open LRCLIB API.
 */
export async function fetchLyrics(
  title: string,
  artist: string,
  durationSeconds?: number
): Promise<LyricsResult> {
  const cleanTitle = cleanQueryTerm(title);
  const cleanArtist = cleanQueryTerm(artist === 'Local File' ? '' : artist);

  try {
    // 1. Exact lookup when artist is known
    if (cleanArtist && cleanTitle) {
      const params = new URLSearchParams({
        track_name: cleanTitle,
        artist_name: cleanArtist,
      });
      if (durationSeconds && durationSeconds > 0) {
        params.set('duration', String(Math.round(durationSeconds)));
      }
      const res = await fetch(`${LRCLIB_BASE}/get?${params.toString()}`, {
        headers: { 'User-Agent': 'SurByte/1.0 (Open Source Music Player)' },
      });
      if (res.ok) {
        const data = (await res.json()) as LrcLibItem;
        if (data.syncedLyrics || data.plainLyrics) {
          return {
            synced: data.syncedLyrics ? parseLrc(data.syncedLyrics) : [],
            plain: data.plainLyrics ?? null,
            source: 'lrclib',
            trackName: data.trackName,
            artistName: data.artistName,
          };
        }
      }
    }

    // 2. Fuzzy search fallback
    const q = [cleanTitle, cleanArtist].filter(Boolean).join(' ');
    if (q) {
      const res = await fetch(`${LRCLIB_BASE}/search?q=${encodeURIComponent(q)}`, {
        headers: { 'User-Agent': 'SurByte/1.0 (Open Source Music Player)' },
      });
      if (res.ok) {
        const list = (await res.json()) as LrcLibItem[];
        const best =
          list.find((item) => Boolean(item.syncedLyrics)) ??
          list.find((item) => Boolean(item.plainLyrics));
        if (best) {
          return {
            synced: best.syncedLyrics ? parseLrc(best.syncedLyrics) : [],
            plain: best.plainLyrics ?? null,
            source: 'lrclib',
            trackName: best.trackName,
            artistName: best.artistName,
          };
        }
      }
    }
  } catch {
    // Network unavailable or LRCLIB unreachable — handled gracefully
  }

  return { synced: [], plain: null, source: 'none' };
}
