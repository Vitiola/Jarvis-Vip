import { useState, type FormEvent } from 'react';
import { Download, ExternalLink, RefreshCw, ShieldAlert, CheckCircle2 } from 'lucide-react';
import {
  compareSemver,
  extractApkAsset,
  extractChecksumAsset,
  formatReleaseDate,
  parseRepoSlug,
  selectLatestStableRelease,
  type GitHubRelease,
} from '../utils/releaseLogic';
import { MIN_ANDROID_REQUIREMENTS } from '../data/ecosystemData';

const DEFAULT_REPO = String(import.meta.env.VITE_JARVIS_GITHUB_REPO ?? '').trim();

type ReleaseStatus = 'idle' | 'loading' | 'loaded' | 'empty' | 'error';

export function ReleaseCenter() {
  const [repoInput, setRepoInput] = useState(DEFAULT_REPO);
  const [installedVersion, setInstalledVersion] = useState('0.1.0');
  const [activeRepo, setActiveRepo] = useState<string | null>(
    DEFAULT_REPO ? parseRepoSlug(DEFAULT_REPO) : null
  );
  const [status, setStatus] = useState<ReleaseStatus>('idle');
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [releases, setReleases] = useState<GitHubRelease[]>([]);

  const latestStable = selectLatestStableRelease(releases);
  const latestApk = extractApkAsset(latestStable);
  const latestChecksum = extractChecksumAsset(latestStable);
  const olderReleases = releases.filter(
    (rel) => !rel.draft && !rel.prerelease && rel.id !== latestStable?.id
  );

  const updateComparison =
    latestStable && installedVersion.trim()
      ? compareSemver(installedVersion, latestStable.tag_name)
      : null;

  async function fetchReleasesForRepo(slug: string) {
    setStatus('loading');
    setErrorMessage(null);
    setActiveRepo(slug);

    try {
      const response = await fetch(
        `https://api.github.com/repos/${slug}/releases?per_page=10`,
        {
          headers: { Accept: 'application/vnd.github+json' },
        }
      );

      if (response.status === 404) {
        setReleases([]);
        setStatus('error');
        setErrorMessage(
          `Repository "${slug}" was not found on GitHub or is private. Confirm the slug and public visibility.`
        );
        return;
      }

      if (response.status === 403) {
        setReleases([]);
        setStatus('error');
        setErrorMessage(
          'GitHub public API rate limit reached for this network. Retry later or inspect releases directly on GitHub.'
        );
        return;
      }

      if (!response.ok) {
        setReleases([]);
        setStatus('error');
        setErrorMessage(`GitHub Releases responded with HTTP ${response.status}.`);
        return;
      }

      const data = (await response.json()) as unknown;
      if (!Array.isArray(data)) {
        setReleases([]);
        setStatus('error');
        setErrorMessage('Unexpected response format returned by GitHub Releases.');
        return;
      }

      const parsed = data as GitHubRelease[];
      setReleases(parsed);
      const stable = selectLatestStableRelease(parsed);
      setStatus(stable ? 'loaded' : 'empty');
    } catch {
      setReleases([]);
      setStatus('error');
      setErrorMessage(
        'Could not reach api.github.com from this browser. Check your internet connection and retry.'
      );
    }
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const slug = parseRepoSlug(repoInput);
    if (!slug) {
      setStatus('error');
      setErrorMessage('Enter a valid GitHub repository slug such as owner/jarvis.');
      return;
    }
    void fetchReleasesForRepo(slug);
  }

  return (
    <section id="releases" className="py-16 md:py-20 bg-[#0A101D] border-b border-[#1E293B]">
      <div className="max-w-6xl mx-auto px-6">
        <div className="max-w-2xl">
          <h2 className="font-display text-2xl md:text-3xl font-bold tracking-tight text-[#F1F5F9]">
            Verified Android APK Releases
          </h2>
          <p className="mt-3 text-[15px] leading-relaxed text-[#94A3B8]">
            Every download link is retrieved live from GitHub Releases and verified to point to an
            HTTPS <span className="font-mono text-xs text-[#E2E8F0]">.apk</span> asset before being
            shown. No placeholder or hardcoded links are ever displayed.
          </p>
        </div>

        <form
          onSubmit={handleSubmit}
          noValidate
          className="mt-8 grid grid-cols-1 md:grid-cols-12 gap-4 items-end pb-8 border-b border-[#1E293B]"
        >
          <div className="md:col-span-6">
            <label htmlFor="github-repo" className="block text-sm font-medium text-[#E2E8F0] mb-1.5">
              GitHub release repository
            </label>
            <input
              id="github-repo"
              name="github-repo"
              type="text"
              value={repoInput}
              onChange={(e) => setRepoInput(e.target.value)}
              placeholder="owner/jarvis"
              autoComplete="off"
              className="w-full h-11 px-3.5 rounded-lg border border-[#334155] bg-[#070B14] text-sm font-mono text-[#F1F5F9] placeholder:text-[#64748B] focus:border-[#38BDF8] transition-colors"
            />
          </div>

          <div className="md:col-span-3">
            <label
              htmlFor="installed-version"
              className="block text-sm font-medium text-[#E2E8F0] mb-1.5"
            >
              Installed version (optional)
            </label>
            <input
              id="installed-version"
              name="installed-version"
              type="text"
              value={installedVersion}
              onChange={(e) => setInstalledVersion(e.target.value)}
              placeholder="0.1.0"
              className="w-full h-11 px-3.5 rounded-lg border border-[#334155] bg-[#070B14] text-sm font-mono tabular-nums text-[#F1F5F9] placeholder:text-[#64748B] focus:border-[#38BDF8] transition-colors"
            />
          </div>

          <div className="md:col-span-3">
            <button
              type="submit"
              disabled={status === 'loading'}
              className="w-full h-11 inline-flex items-center justify-center gap-2 px-5 rounded-lg bg-[#1E293B] hover:bg-[#334155] border border-[#334155] disabled:opacity-60 text-[#F1F5F9] text-sm font-medium transition-colors whitespace-nowrap shrink-0"
            >
              <RefreshCw className={`w-4 h-4 ${status === 'loading' ? 'animate-spin' : ''}`} />
              <span>{status === 'loading' ? 'Checking...' : 'Check Releases'}</span>
            </button>
          </div>
        </form>

        <div className="mt-8 grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
          <div className="lg:col-span-7">
            {status === 'idle' && (
              <div className="rounded-xl border border-[#1E293B] bg-[#0E1525] p-6">
                <p className="text-sm font-semibold text-[#F1F5F9]">
                  No stable release published yet
                </p>
                <p className="mt-2 text-sm leading-relaxed text-[#94A3B8]">
                  Configure{' '}
                  <span className="font-mono text-xs text-[#E2E8F0]">VITE_JARVIS_GITHUB_REPO</span>{' '}
                  in your static build environment or enter a public GitHub repository slug above to
                  inspect live releases. Once you push a signed tag (for example{' '}
                  <span className="font-mono text-xs text-[#E2E8F0]">v0.1.0</span>) with Actions
                  secrets configured, the real APK download link will appear here automatically.
                </p>
              </div>
            )}

            {status === 'loading' && (
              <div className="rounded-xl border border-[#1E293B] bg-[#0E1525] p-6">
                <p className="text-sm font-medium text-[#F1F5F9]">
                  Querying GitHub Releases for {activeRepo}...
                </p>
                <p className="mt-1 text-sm text-[#94A3B8]">
                  Checking for the latest non-draft, non-prerelease tag and a verified APK asset.
                </p>
              </div>
            )}

            {status === 'error' && (
              <div
                role="alert"
                className="rounded-xl border border-[#881337] bg-[#4C0519]/40 p-6 flex items-start gap-3"
              >
                <ShieldAlert className="w-5 h-5 text-[#FB7185] shrink-0 mt-0.5" />
                <div>
                  <p className="text-sm font-semibold text-[#FFE4E6]">Release check failed</p>
                  <p className="mt-1 text-sm text-[#FECDD3]">{errorMessage}</p>
                </div>
              </div>
            )}

            {status === 'empty' && (
              <div className="rounded-xl border border-[#1E293B] bg-[#0E1525] p-6">
                <p className="text-sm font-semibold text-[#F1F5F9]">
                  No stable release found in {activeRepo}
                </p>
                <p className="mt-2 text-sm text-[#94A3B8]">
                  GitHub responded normally, but this repository does not have a published stable
                  release yet (drafts and prereleases are excluded). Publish a signed release tag to
                  activate direct APK downloads.
                </p>
              </div>
            )}

            {status === 'loaded' && latestStable && (
              <div className="rounded-xl border border-[#1E293B] bg-[#0E1525] p-6">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <h3 className="font-display text-xl font-bold text-[#F1F5F9]">
                    {latestStable.name || latestStable.tag_name}
                  </h3>
                  <div className="text-xs font-mono text-[#94A3B8] tabular-nums">
                    {latestStable.tag_name}
                    <span className="mx-1.5" aria-hidden="true">·</span>
                    {formatReleaseDate(latestStable.published_at)}
                  </div>
                </div>

                {updateComparison !== null && (
                  <p className="mt-3 text-sm text-[#CBD5E1] flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4 text-[#38BDF8] shrink-0" />
                    <span>
                      {updateComparison < 0
                        ? `Update available: ${latestStable.tag_name} is newer than ${installedVersion}.`
                        : updateComparison === 0
                          ? `Up to date: installed version ${installedVersion} matches ${latestStable.tag_name}.`
                          : `Installed version ${installedVersion} is newer than published ${latestStable.tag_name}.`}
                    </span>
                  </p>
                )}

                {latestApk ? (
                  <div className="mt-5 flex flex-wrap items-center gap-4">
                    <a
                      href={latestApk.downloadUrl}
                      rel="noopener noreferrer"
                      className="inline-flex items-center justify-center gap-2 px-5 py-2.5 rounded-lg bg-[#38BDF8] hover:bg-[#7DD3FC] text-[#070B14] text-sm font-semibold transition-colors whitespace-nowrap shrink-0"
                    >
                      <Download className="w-4 h-4" />
                      <span>Download APK ({latestApk.sizeLabel})</span>
                    </a>
                    {latestChecksum && (
                      <a
                        href={latestChecksum.url}
                        rel="noopener noreferrer"
                        className="text-sm font-medium text-[#E2E8F0] hover:text-[#38BDF8] underline underline-offset-4"
                      >
                        {latestChecksum.name}
                      </a>
                    )}
                    <span className="text-xs font-mono text-[#94A3B8] tabular-nums">
                      {latestApk.downloadCount} downloads
                    </span>
                  </div>
                ) : (
                  <div className="mt-5 rounded-lg border border-[#78350F] bg-[#451A03]/40 p-4">
                    <p className="text-sm font-semibold text-[#FEF3C7]">
                      Release exists, but no APK asset is attached
                    </p>
                    <p className="mt-1 text-sm text-[#FDE68A]">
                      The latest stable release ({latestStable.tag_name}) does not include a verified{' '}
                      <span className="font-mono text-xs">.apk</span> binary from GitHub Releases.
                    </p>
                  </div>
                )}

                {latestStable.body && (
                  <div className="mt-6 pt-5 border-t border-[#1E293B]">
                    <p className="text-xs font-medium text-[#94A3B8] mb-2">Release notes</p>
                    <p className="text-sm leading-relaxed text-[#CBD5E1] whitespace-pre-line">
                      {latestStable.body.slice(0, 600)}
                      {latestStable.body.length > 600 ? '...' : ''}
                    </p>
                  </div>
                )}

                <div className="mt-5 pt-4 border-t border-[#1E293B] flex items-center justify-between gap-4">
                  <span className="text-xs font-mono text-[#94A3B8]">Source: {activeRepo}</span>
                  <a
                    href={latestStable.html_url}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-1.5 text-sm font-medium text-[#38BDF8] hover:text-[#7DD3FC]"
                  >
                    <span>View on GitHub</span>
                    <ExternalLink className="w-3.5 h-3.5" />
                  </a>
                </div>
              </div>
            )}

            {olderReleases.length > 0 && (
              <div className="mt-6">
                <h4 className="text-sm font-semibold text-[#F1F5F9] mb-3">Previous stable versions</h4>
                <ul className="divide-y divide-[#1E293B] border-y border-[#1E293B]">
                  {olderReleases.slice(0, 5).map((rel) => {
                    const apk = extractApkAsset(rel);
                    return (
                      <li key={rel.id} className="py-3 flex flex-wrap items-center justify-between gap-3">
                        <div className="text-sm">
                          <span className="font-mono font-medium text-[#F1F5F9]">{rel.tag_name}</span>
                          <span className="mx-2 text-[#475569]" aria-hidden="true">·</span>
                          <span className="text-[#94A3B8]">{formatReleaseDate(rel.published_at)}</span>
                        </div>
                        {apk ? (
                          <a
                            href={apk.downloadUrl}
                            rel="noopener noreferrer"
                            className="text-sm font-medium text-[#38BDF8] hover:text-[#7DD3FC] tabular-nums"
                          >
                            Download ({apk.sizeLabel})
                          </a>
                        ) : (
                          <span className="text-xs text-[#94A3B8]">No APK attached</span>
                        )}
                      </li>
                    );
                  })}
                </ul>
              </div>
            )}
          </div>

          <aside className="lg:col-span-5">
            <h3 className="font-display text-base font-semibold text-[#F1F5F9] mb-4">
              Package & Device Requirements
            </h3>
            <dl className="divide-y divide-[#1E293B] border-y border-[#1E293B]">
              {MIN_ANDROID_REQUIREMENTS.map((req) => (
                <div key={req.label} className="py-3 flex items-baseline justify-between gap-4">
                  <dt className="text-sm text-[#94A3B8]">{req.label}</dt>
                  <dd className="text-sm font-medium text-[#F1F5F9] text-right font-mono tabular-nums">
                    {req.value}
                  </dd>
                </div>
              ))}
            </dl>
            <p className="mt-4 text-xs leading-relaxed text-[#94A3B8]">
              Downloading an APK does not install it automatically. Android prompts you to approve
              installation and review permissions before the app runs.
            </p>
          </aside>
        </div>
      </div>
    </section>
  );
}
