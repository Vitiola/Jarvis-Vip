import { useState } from 'react';
import { ArrowDownRight } from 'lucide-react';
import { JarvisOrb } from './JarvisOrb';
import type { OrbStateId } from '../utils/orbStates';

import type { ReleaseChannel } from '../utils/releaseLogic';

interface HeroSectionProps {
  hasVerifiedApk: boolean;
  releaseChannel: ReleaseChannel | null;
  apkDownloadUrl: string | null;
  onInstallClick: () => void;
}

const CYCLE_STATES: OrbStateId[] = ['idle', 'listening', 'thinking', 'speaking'];

export function HeroSection({
  hasVerifiedApk,
  releaseChannel,
  apkDownloadUrl,
  onInstallClick,
}: HeroSectionProps) {
  const [orbIndex, setOrbIndex] = useState(0);
  const orbState = CYCLE_STATES[orbIndex];

  function handleCycleOrb() {
    setOrbIndex((prev) => (prev + 1) % CYCLE_STATES.length);
  }

  return (
    <section
      id="home"
      className="relative overflow-hidden py-16 sm:py-24 lg:py-28"
      style={{
        background:
          'radial-gradient(ellipse 65% 58% at 72% 45%, rgba(14, 165, 233, 0.14) 0%, rgba(37, 99, 235, 0.08) 40%, rgba(5, 8, 17, 0) 74%), #050811',
      }}
    >
      <div className="max-w-6xl mx-auto px-6 grid grid-cols-1 lg:grid-cols-12 gap-12 lg:gap-8 items-center">
        <div className="lg:col-span-6 text-center lg:text-left">
          <p className="font-display text-xs sm:text-sm font-medium tracking-[0.26em] text-[#38BDF8] uppercase">
            J.A.R.V.I.S.
          </p>
          <p className="mt-2 text-sm text-[#94A3B8]">Your Personal AI Assistant</p>

          <h1 className="mt-6 font-display font-bold tracking-tight text-[#F8FAFC] leading-[1.05] text-[clamp(2.5rem,5vw,4.25rem)]">
            Meet Your Personal AI.
          </h1>

          <p className="mt-6 text-lg sm:text-xl leading-relaxed text-[#CBD5E1] max-w-xl mx-auto lg:mx-0">
            Your personal assistant. Your intelligence. Your phone. Your control.
          </p>

          <div className="mt-10 flex flex-col sm:flex-row items-center justify-center lg:justify-start gap-4">
            {hasVerifiedApk && apkDownloadUrl ? (
              <a
                href={apkDownloadUrl}
                rel="noopener noreferrer"
                type="application/vnd.android.package-archive"
                onClick={onInstallClick}
                className="w-full sm:w-auto inline-flex items-center justify-center gap-2.5 px-8 py-3.5 text-sm font-semibold tracking-wide text-[#050811] bg-[#38BDF8] hover:bg-[#7DD3FC] rounded-xl transition-colors shadow-[0_0_32px_rgba(56,189,248,0.28)] whitespace-nowrap shrink-0"
              >
                <span>
                  {releaseChannel === 'test' ? 'DOWNLOAD TEST APK' : 'DOWNLOAD JARVIS APK'}
                </span>
                <ArrowDownRight className="w-4 h-4" />
              </a>
            ) : (
              <a
                href="#install"
                onClick={onInstallClick}
                className="w-full sm:w-auto inline-flex items-center justify-center gap-2.5 px-8 py-3.5 text-sm font-semibold tracking-wide text-[#050811] bg-[#38BDF8] hover:bg-[#7DD3FC] rounded-xl transition-colors shadow-[0_0_32px_rgba(56,189,248,0.28)] whitespace-nowrap shrink-0"
              >
                <span>VIEW RELEASE STATUS</span>
                <ArrowDownRight className="w-4 h-4" />
              </a>
            )}

            <a
              href="#features"
              className="w-full sm:w-auto inline-flex items-center justify-center px-6 py-3.5 text-sm font-medium tracking-wide text-[#E2E8F0] hover:text-[#38BDF8] border border-white/12 hover:border-[#38BDF8]/40 rounded-xl transition-colors whitespace-nowrap shrink-0"
            >
              EXPLORE FEATURES
            </a>
          </div>
        </div>

        <div className="lg:col-span-6 flex flex-col items-center justify-center">
          <button
            type="button"
            onClick={handleCycleOrb}
            aria-label={`Interactive JARVIS orb, currently ${orbState}. Tap to preview next animation state.`}
            className="rounded-full focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#38BDF8] focus-visible:outline-offset-4 cursor-pointer"
          >
            <JarvisOrb state={orbState} size="lg" />
          </button>
        </div>
      </div>
    </section>
  );
}
