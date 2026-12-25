import appConfig from '../../app.json';

const GITHUB_LATEST_RELEASE_URL =
  'https://api.github.com/repos/princedev4/SurByte/releases/latest';

export const RELEASES_PAGE_URL =
  'https://github.com/princedev4/SurByte/releases/latest';

export const CURRENT_APP_VERSION: string = appConfig.expo.version ?? '1.0.4';

export interface UpdateInfo {
  currentVersion: string;
  latestVersion: string;
  releaseName: string;
  releaseNotes: string;
  releaseUrl: string;
  apkDownloadUrl: string | null;
  apkName: string | null;
  apkSizeBytes: number | null;
  publishedAt: string | null;
  hasUpdate: boolean;
}

interface GitHubReleaseAsset {
  name?: string;
  size?: number;
  browser_download_url?: string;
}

interface GitHubReleaseResponse {
  tag_name?: string;
  name?: string;
  body?: string;
  html_url?: string;
  published_at?: string;
  assets?: GitHubReleaseAsset[];
}

function normalizeVersion(raw: string): number[] {
  const cleaned = raw.trim().replace(/^v/i, '').split('-')[0];
  return cleaned.split('.').map((part) => {
    const n = parseInt(part, 10);
    return Number.isFinite(n) ? n : 0;
  });
}

/**
 * Returns true if candidate version is strictly newer than current version.
 */
export function isNewerVersion(current: string, candidate: string): boolean {
  const cur = normalizeVersion(current);
  const cand = normalizeVersion(candidate);
  const maxLen = Math.max(cur.length, cand.length);
  for (let i = 0; i < maxLen; i++) {
    const a = cur[i] ?? 0;
    const b = cand[i] ?? 0;
    if (b > a) return true;
    if (b < a) return false;
  }
  return false;
}

export function formatBytes(bytes?: number | null): string {
  if (!bytes || bytes <= 0) return '';
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

export async function checkForAppUpdate(): Promise<UpdateInfo> {
  const res = await fetch(GITHUB_LATEST_RELEASE_URL, {
    headers: {
      Accept: 'application/vnd.github+json',
      'User-Agent': `SurByte/${CURRENT_APP_VERSION}`,
    },
  });

  if (!res.ok) {
    throw new Error(`GitHub returned HTTP ${res.status}`);
  }

  const data = (await res.json()) as GitHubReleaseResponse;
  const latestRaw = data.tag_name ?? '';
  const latestVersion = latestRaw.replace(/^v/i, '') || CURRENT_APP_VERSION;
  const apkAsset = (data.assets ?? []).find((a) =>
    (a.name ?? '').toLowerCase().endsWith('.apk')
  );

  return {
    currentVersion: CURRENT_APP_VERSION,
    latestVersion,
    releaseName: data.name ?? `SurByte v${latestVersion}`,
    releaseNotes: (data.body ?? '').trim(),
    releaseUrl: data.html_url ?? RELEASES_PAGE_URL,
    apkDownloadUrl: apkAsset?.browser_download_url ?? null,
    apkName: apkAsset?.name ?? null,
    apkSizeBytes: apkAsset?.size ?? null,
    publishedAt: data.published_at ?? null,
    hasUpdate: isNewerVersion(CURRENT_APP_VERSION, latestVersion),
  };
}
