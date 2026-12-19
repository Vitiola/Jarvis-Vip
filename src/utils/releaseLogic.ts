import type { CapabilityItem, CostTier } from '../data/ecosystemData';

export const DEFAULT_GITHUB_REPO = 'Vitiola/Jarvis-Vip';

export interface GitHubReleaseAsset {
  name: string;
  size: number;
  download_count?: number;
  browser_download_url: string;
  content_type?: string;
}

export interface GitHubRelease {
  id: number;
  tag_name: string;
  name: string | null;
  body: string | null;
  published_at: string | null;
  html_url: string;
  draft: boolean;
  prerelease: boolean;
  assets: GitHubReleaseAsset[];
}

export interface ValidatedApkAsset {
  name: string;
  sizeBytes: number;
  sizeLabel: string;
  downloadUrl: string;
  downloadCount: number;
}

export type ReleaseChannel = 'stable' | 'test';

export type ReleaseCheckOutcome =
  | {
      status: 'ready';
      channel: ReleaseChannel;
      release: GitHubRelease;
      apk: ValidatedApkAsset;
      checksum: { name: string; url: string } | null;
    }
  | {
      status: 'preparing';
      reason: 'no-releases' | 'no-stable' | 'missing-apk';
      release: GitHubRelease | null;
    }
  | {
      status: 'rate-limited' | 'error';
      diagnostic: string;
    };

export interface SupportFormInput {
  email: string;
  category: string;
  message: string;
}

export interface SupportFormErrors {
  email?: string;
  category?: string;
  message?: string;
}

const REPO_SLUG_PATTERN = /^[A-Za-z0-9_.-]+\/[A-Za-z0-9_.-]+$/;
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

export function resolveConfiguredRepoSlug(rawEnv?: string): string {
  const parsed = rawEnv ? parseRepoSlug(rawEnv) : null;
  return parsed ?? DEFAULT_GITHUB_REPO;
}

export function parseRepoSlug(raw: string): string | null {
  const cleaned = raw
    .trim()
    .replace(/^https?:\/\/github\.com\//i, '')
    .replace(/\.git$/i, '')
    .replace(/\/+$/, '');
  if (!REPO_SLUG_PATTERN.test(cleaned)) {
    return null;
  }
  const [owner, repo] = cleaned.split('/');
  if (!owner || !repo || owner === '.' || owner === '..' || repo === '.' || repo === '..') {
    return null;
  }
  return `${owner}/${repo}`;
}

export function compareSemver(current: string, candidate: string): number {
  const a = parseSemverTuple(current);
  const b = parseSemverTuple(candidate);
  for (let i = 0; i < 3; i += 1) {
    if (a[i] < b[i]) return -1;
    if (a[i] > b[i]) return 1;
  }
  return 0;
}

function parseSemverTuple(raw: string): [number, number, number] {
  const normalized = raw.trim().replace(/^v/i, '').split('-')[0] ?? '';
  const parts = normalized.split('.');
  const toNum = (idx: number): number => {
    const parsed = Number.parseInt(parts[idx] ?? '0', 10);
    return Number.isFinite(parsed) && parsed >= 0 ? parsed : 0;
  };
  return [toNum(0), toNum(1), toNum(2)];
}

export function selectLatestStableRelease(releases: GitHubRelease[]): GitHubRelease | null {
  const stable = releases.filter((release) => !release.draft && !release.prerelease);
  if (stable.length === 0) return null;
  return sortReleasesBySemverAndDate(stable)[0] ?? null;
}

export function selectLatestTestRelease(releases: GitHubRelease[]): GitHubRelease | null {
  const prereleases = releases.filter((release) => !release.draft && release.prerelease);
  if (prereleases.length === 0) return null;
  return sortReleasesBySemverAndDate(prereleases)[0] ?? null;
}

function sortReleasesBySemverAndDate(releases: GitHubRelease[]): GitHubRelease[] {
  return [...releases].sort((a, b) => {
    const semverDiff = compareSemver(b.tag_name, a.tag_name);
    if (semverDiff !== 0) return semverDiff;
    const dateA = a.published_at ? Date.parse(a.published_at) : 0;
    const dateB = b.published_at ? Date.parse(b.published_at) : 0;
    return dateB - dateA;
  });
}

export function isTrustedGitHubHttpsUrl(url: string): boolean {
  try {
    const parsed = new URL(url);
    if (parsed.protocol !== 'https:') return false;
    const host = parsed.hostname.toLowerCase();
    return host === 'github.com' || host.endsWith('.githubusercontent.com');
  } catch {
    return false;
  }
}

export function extractApkAsset(release: GitHubRelease | null): ValidatedApkAsset | null {
  if (!release || !Array.isArray(release.assets)) return null;
  const apk = release.assets.find((asset) => {
    const lowerName = (asset.name ?? '').toLowerCase();
    const isApkName =
      lowerName.endsWith('.apk') && !lowerName.endsWith('-unsigned.apk') && !lowerName.endsWith('.zip');
    const contentType = (asset.content_type ?? '').toLowerCase();
    const isDisallowedType = contentType === 'text/html' || contentType === 'application/zip';
    const hasPositiveSize = typeof asset.size === 'number' && asset.size > 0;
    const hasTrustedUrl = isTrustedGitHubHttpsUrl(asset.browser_download_url);
    return isApkName && !isDisallowedType && hasPositiveSize && hasTrustedUrl;
  });
  if (!apk) return null;
  return {
    name: apk.name,
    sizeBytes: apk.size,
    sizeLabel: formatBytes(apk.size),
    downloadUrl: apk.browser_download_url,
    downloadCount: typeof apk.download_count === 'number' ? apk.download_count : 0,
  };
}

export function extractChecksumAsset(
  release: GitHubRelease | null
): { name: string; url: string } | null {
  if (!release || !Array.isArray(release.assets)) return null;
  const sum = release.assets.find((asset) => {
    const lower = asset.name.toLowerCase();
    const isSum =
      lower.includes('sha256') || lower.endsWith('.sha256') || lower.endsWith('sums.txt');
    return isSum && isTrustedGitHubHttpsUrl(asset.browser_download_url);
  });
  if (!sum) return null;
  return { name: sum.name, url: sum.browser_download_url };
}

export function evaluateReleasesResponse(releases: unknown): ReleaseCheckOutcome {
  if (!Array.isArray(releases)) {
    return { status: 'error', diagnostic: 'GitHub Releases API returned a non-array payload.' };
  }
  const typed = releases as GitHubRelease[];
  if (typed.length === 0) {
    return { status: 'preparing', reason: 'no-releases', release: null };
  }

  // Always prefer a signed stable release first.
  const stable = selectLatestStableRelease(typed);
  if (stable) {
    const stableApk = extractApkAsset(stable);
    if (stableApk) {
      return {
        status: 'ready',
        channel: 'stable',
        release: stable,
        apk: stableApk,
        checksum: extractChecksumAsset(stable),
      };
    }
  }

  // Fallback: show an explicitly labeled pre-release test APK if one exists.
  const testRelease = selectLatestTestRelease(typed);
  if (testRelease) {
    const testApk = extractApkAsset(testRelease);
    if (testApk) {
      return {
        status: 'ready',
        channel: 'test',
        release: testRelease,
        apk: testApk,
        checksum: extractChecksumAsset(testRelease),
      };
    }
  }

  if (stable) {
    return { status: 'preparing', reason: 'missing-apk', release: stable };
  }
  return { status: 'preparing', reason: 'no-stable', release: null };
}

export async function fetchVerifiedLatestRelease(
  repoSlug: string,
  fetchImpl: typeof fetch = fetch
): Promise<ReleaseCheckOutcome> {
  const slug = parseRepoSlug(repoSlug);
  if (!slug) {
    return { status: 'error', diagnostic: `Invalid repository slug: ${repoSlug}` };
  }

  try {
    const response = await fetchImpl(
      `https://api.github.com/repos/${slug}/releases?per_page=15`,
      { headers: { Accept: 'application/vnd.github+json' } }
    );

    if (response.status === 403 || response.status === 429) {
      return {
        status: 'rate-limited',
        diagnostic: `GitHub API rate limit hit (HTTP ${response.status}).`,
      };
    }

    if (response.status === 404) {
      return {
        status: 'preparing',
        reason: 'no-releases',
        release: null,
      };
    }

    if (!response.ok) {
      return {
        status: 'error',
        diagnostic: `GitHub API returned HTTP ${response.status}.`,
      };
    }

    const payload = (await response.json()) as unknown;
    return evaluateReleasesResponse(payload);
  } catch (error) {
    return {
      status: 'error',
      diagnostic: error instanceof Error ? error.message : 'Network error reaching GitHub API.',
    };
  }
}

export function formatBytes(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes <= 0) return '0 B';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

export function formatReleaseDate(iso: string | null): string {
  if (!iso) return 'Date unavailable';
  const parsed = new Date(iso);
  if (Number.isNaN(parsed.getTime())) return 'Date unavailable';
  return parsed.toLocaleDateString('en-US', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  });
}

export function filterCapabilities(items: CapabilityItem[], tier: CostTier): CapabilityItem[] {
  if (tier === 'all') return items;
  return items.filter((item) => item.tier === tier);
}

export function validateSupportForm(input: SupportFormInput): SupportFormErrors {
  const errors: SupportFormErrors = {};
  const email = input.email.trim();
  const category = input.category.trim();
  const message = input.message.trim();

  if (!email) {
    errors.email = 'Please enter your email address.';
  } else if (!EMAIL_PATTERN.test(email)) {
    errors.email = 'Enter a valid email address (for example, name@example.com).';
  }

  if (!category) {
    errors.category = 'Select a topic before submitting.';
  }

  if (message.length < 12) {
    errors.message = 'Provide at least 12 characters describing your question or issue.';
  }

  return errors;
}
