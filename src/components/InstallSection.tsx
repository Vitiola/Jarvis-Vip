import { Download, ExternalLink, RefreshCw, CheckCircle2 } from 'lucide-react';
import { formatReleaseDate, type ReleaseCheckOutcome } from '../utils/releaseLogic';

interface InstallSectionProps {
  repoSlug: string;
  loading: boolean;
  outcome: ReleaseCheckOutcome | null;
  downloadState: 'idle' | 'downloading' | 'started';
  showInstallGuide: boolean;
  onRetry: () => void;
  onDownloadInitiated: () => void;
}

const GUIDE_STEPS = [
  'Open Downloads in your Android browser.',
  'Tap the downloaded JARVIS APK file.',
  'Allow installation from this browser if Android asks.',
  'Tap Install, then open JARVIS.',
];

export function InstallSection({
  repoSlug,
  loading,
  outcome,
  downloadState,
  showInstallGuide,
  onRetry,
  onDownloadInitiated,
}: InstallSectionProps) {
  const githubUrl = `https://github.com/${repoSlug}`;
  const isReady = outcome?.status === 'ready';
  const isTestBuild = isReady && outcome.channel === 'test';
  const versionLabel = isReady ? outcome.release.tag_name : 'Not released';
  const sizeLabel = isReady ? outcome.apk.sizeLabel : 'Pending build';
  const releaseDateLabel = isReady
    ? formatReleaseDate(outcome.release.published_at)
    : 'Pending';
  const statusLabel = loading
    ? 'Checking release'
    : isReady
      ? isTestBuild
        ? 'Test build (debug)'
        : 'Signed release ready'
      : outcome?.status === 'rate-limited'
        ? 'Temporarily busy'
        : outcome?.status === 'error'
          ? 'Could not check right now'
          : 'First release pending';

  return (
    <section
      id="install"
      className="py-20 sm:py-28 bg-[#050811] border-t border-white/[0.06]"
    >
      <div className="max-w-4xl mx-auto px-6 text-center">
        <h2 className="font-display text-3xl sm:text-4xl font-bold tracking-tight text-[#F8FAFC]">
          Your JARVIS. One Installation Away.
        </h2>

        <dl className="mt-10 grid grid-cols-2 sm:grid-cols-5 gap-6 border-y border-white/[0.08] py-7 text-left sm:text-center">
          <div>
            <dt className="text-xs text-[#94A3B8]">Version</dt>
            <dd className="mt-1.5 text-sm font-semibold text-[#F8FAFC] font-mono tabular-nums">
              {versionLabel}
            </dd>
          </div>
          <div>
            <dt className="text-xs text-[#94A3B8]">Compatibility</dt>
            <dd className="mt-1.5 text-sm font-semibold text-[#F8FAFC]">Android 8.0+</dd>
          </div>
          <div>
            <dt className="text-xs text-[#94A3B8]">APK size</dt>
            <dd className="mt-1.5 text-sm font-semibold text-[#F8FAFC] tabular-nums">
              {sizeLabel}
            </dd>
          </div>
          <div>
            <dt className="text-xs text-[#94A3B8]">Release date</dt>
            <dd className="mt-1.5 text-sm font-semibold text-[#F8FAFC] tabular-nums">
              {releaseDateLabel}
            </dd>
          </div>
          <div className="col-span-2 sm:col-span-1">
            <dt className="text-xs text-[#94A3B8]">Status</dt>
            <dd
              className={`mt-1.5 text-sm font-semibold ${
                isTestBuild ? 'text-[#F59E0B]' : isReady ? 'text-[#34D399]' : 'text-[#F8FAFC]'
              }`}
            >
              {statusLabel}
            </dd>
          </div>
        </dl>

        <div className="mt-10 flex flex-col items-center gap-4">
          {isReady ? (
            <>
              <a
                href={outcome.apk.downloadUrl}
                rel="noopener noreferrer"
                type="application/vnd.android.package-archive"
                onClick={onDownloadInitiated}
                className="w-full sm:w-auto inline-flex items-center justify-center gap-2.5 px-10 py-4 rounded-xl bg-[#38BDF8] hover:bg-[#7DD3FC] text-[#050811] text-sm font-semibold tracking-wide transition-colors shadow-[0_0_36px_rgba(56,189,248,0.28)]"
              >
                <Download className="w-4 h-4" />
                <span>
                  {downloadState === 'downloading'
                    ? 'Starting Download...'
                    : isTestBuild
                      ? `DOWNLOAD TEST APK (${outcome.apk.sizeLabel})`
                      : `DOWNLOAD JARVIS APK (${outcome.apk.sizeLabel})`}
                </span>
              </a>

              {isTestBuild && (
                <p className="text-xs text-[#F59E0B] max-w-md leading-relaxed">
                  Debug-signed test build for initial Android testing — not a stable production release.
                </p>
              )}

              {downloadState === 'started' && (
                <p
                  role="status"
                  className="text-sm text-[#7DD3FC] flex items-center justify-center gap-2"
                >
                  <CheckCircle2 className="w-4 h-4 shrink-0" />
                  <span>
                    Download started in your browser. Open the APK file below to finish installing.
                  </span>
                </p>
              )}

              {outcome.checksum && (
                <a
                  href={outcome.checksum.url}
                  rel="noopener noreferrer"
                  className="text-xs text-[#94A3B8] hover:text-[#38BDF8] underline underline-offset-4 transition-colors"
                >
                  Verify SHA-256 checksum ({outcome.checksum.name})
                </a>
              )}
            </>
          ) : loading ? (
            <div className="py-3 text-sm text-[#94A3B8] inline-flex items-center gap-2">
              <RefreshCw className="w-4 h-4 animate-spin text-[#38BDF8]" />
              <span>Checking latest verified release...</span>
            </div>
          ) : (
            <div className="rounded-2xl border border-white/[0.08] bg-[#0B1220] px-6 py-7 max-w-lg w-full">
              <p className="text-base font-semibold text-[#F8FAFC]">
                {outcome?.status === 'rate-limited'
                  ? 'Release check is temporarily paused.'
                  : outcome?.status === 'error'
                    ? 'Unable to reach GitHub right now.'
                    : 'JARVIS is preparing for its first release.'}
              </p>
              <p className="mt-2 text-sm text-[#94A3B8]">
                {outcome?.status === 'rate-limited' || outcome?.status === 'error'
                  ? 'Please try again in a moment or check progress directly on GitHub.'
                  : 'The verified Android APK will appear here as soon as the first signed release is published.'}
              </p>
              <div className="mt-5 flex flex-wrap items-center justify-center gap-5">
                <a
                  href={`${githubUrl}/releases`}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-1.5 text-sm font-medium text-[#38BDF8] hover:text-[#7DD3FC] transition-colors"
                >
                  <span>View development on GitHub</span>
                  <ExternalLink className="w-3.5 h-3.5" />
                </a>
                <button
                  type="button"
                  onClick={onRetry}
                  className="inline-flex items-center gap-1.5 text-sm font-medium text-[#CBD5E1] hover:text-[#F8FAFC] transition-colors"
                >
                  <RefreshCw className="w-3.5 h-3.5" />
                  <span>Retry</span>
                </button>
              </div>
            </div>
          )}
        </div>

        {showInstallGuide && isReady && (
          <div
            data-testid="install-guide"
            className="mt-8 mx-auto max-w-md rounded-2xl border border-white/[0.08] bg-[#0B1220] p-6 text-left"
          >
            <p className="text-sm font-semibold text-[#F8FAFC] mb-3">Finish installing</p>
            <ol className="space-y-2 text-sm text-[#CBD5E1]">
              {GUIDE_STEPS.map((step, idx) => (
                <li key={step} className="flex items-baseline gap-2.5">
                  <span className="font-mono text-xs text-[#38BDF8] tabular-nums">{idx + 1}.</span>
                  <span>{step}</span>
                </li>
              ))}
            </ol>
          </div>
        )}
      </div>
    </section>
  );
}
