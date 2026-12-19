import { useCallback, useEffect, useState } from 'react';
import { Header } from './components/Header';
import { HeroSection } from './components/HeroSection';
import { FeaturesSection } from './components/FeaturesSection';
import { InstallSection } from './components/InstallSection';
import { Footer } from './components/Footer';
import { PrivacyModal } from './components/PrivacyModal';
import {
  fetchVerifiedLatestRelease,
  resolveConfiguredRepoSlug,
  type ReleaseCheckOutcome,
} from './utils/releaseLogic';

const CONFIGURED_REPO = resolveConfiguredRepoSlug(
  String(import.meta.env.VITE_JARVIS_GITHUB_REPO ?? '')
);

export default function App() {
  const [loading, setLoading] = useState(true);
  const [outcome, setOutcome] = useState<ReleaseCheckOutcome | null>(null);
  const [downloadState, setDownloadState] = useState<'idle' | 'downloading' | 'started'>('idle');
  const [showInstallGuide, setShowInstallGuide] = useState(false);
  const [privacyOpen, setPrivacyOpen] = useState(false);

  const checkReleases = useCallback(async () => {
    setLoading(true);
    const result = await fetchVerifiedLatestRelease(CONFIGURED_REPO);
    if (result.status === 'error' || result.status === 'rate-limited') {
      console.debug('[JARVIS release check]', result.diagnostic);
    }
    setOutcome(result);
    setLoading(false);
  }, []);

  useEffect(() => {
    void checkReleases();
  }, [checkReleases]);

  const verifiedApkUrl = outcome?.status === 'ready' ? outcome.apk.downloadUrl : null;
  const releaseChannel = outcome?.status === 'ready' ? outcome.channel : null;
  const versionLabel =
    outcome?.status === 'ready'
      ? outcome.channel === 'test'
        ? `${outcome.release.tag_name} (Test)`
        : outcome.release.tag_name
      : 'Pre-release';

  function handleDownloadInitiated() {
    if (!verifiedApkUrl) return;
    setDownloadState('downloading');
    setShowInstallGuide(true);
    window.setTimeout(() => {
      setDownloadState('started');
    }, 600);
  }

  function handleHeroInstallClick() {
    if (verifiedApkUrl) {
      handleDownloadInitiated();
    }
  }

  return (
    <div className="min-h-screen flex flex-col bg-[#050811] text-[#F8FAFC]">
      <Header />
      <main className="flex-1">
        <HeroSection
          hasVerifiedApk={Boolean(verifiedApkUrl)}
          releaseChannel={releaseChannel}
          apkDownloadUrl={verifiedApkUrl}
          onInstallClick={handleHeroInstallClick}
        />
        <FeaturesSection />
        <InstallSection
          repoSlug={CONFIGURED_REPO}
          loading={loading}
          outcome={outcome}
          downloadState={downloadState}
          showInstallGuide={showInstallGuide}
          onRetry={() => void checkReleases()}
          onDownloadInitiated={handleDownloadInitiated}
        />
      </main>
      <Footer
        repoSlug={CONFIGURED_REPO}
        versionLabel={versionLabel}
        onOpenPrivacy={() => setPrivacyOpen(true)}
      />
      <PrivacyModal open={privacyOpen} onClose={() => setPrivacyOpen(false)} />
    </div>
  );
}
