import { useState } from 'react';
import { Mic, Lock } from 'lucide-react';
import { CAPABILITY_ITEMS, PORTAL_IMAGES, type CostTier } from '../data/ecosystemData';
import { filterCapabilities } from '../utils/releaseLogic';

const TIER_TABS: { id: CostTier; label: string }[] = [
  { id: 'all', label: 'All capabilities' },
  { id: 'free-local', label: 'Free local' },
  { id: 'free-api', label: 'Free API quota' },
  { id: 'optional-paid', label: 'Optional paid' },
];

const TIER_LABELS: Record<Exclude<CostTier, 'all'>, string> = {
  'free-local': 'Free local · No internet',
  'free-api': 'Free tier · Rate-limited',
  'optional-paid': 'Optional · User-funded',
};

export function CapabilitiesSection() {
  const [selectedTier, setSelectedTier] = useState<CostTier>('all');
  const [voiceImgFailed, setVoiceImgFailed] = useState(false);
  const [privacyImgFailed, setPrivacyImgFailed] = useState(false);

  const visibleItems = filterCapabilities(CAPABILITY_ITEMS, selectedTier);

  return (
    <section id="capabilities" className="py-16 md:py-20 bg-[#070B14] border-b border-[#1E293B]">
      <div className="max-w-6xl mx-auto px-6">
        <div className="flex flex-col lg:flex-row lg:items-end justify-between gap-6">
          <div className="max-w-2xl">
            <h2 className="font-display text-2xl md:text-3xl font-bold tracking-tight text-[#F1F5F9]">
              Zero-Investment Operating Model
            </h2>
            <p className="mt-3 text-[15px] leading-relaxed text-[#94A3B8]">
              Every core assistant feature runs locally without a paid server. Filter the matrix
              below to inspect exactly what stays free on device, what uses free public quotas, and
              what remains strictly optional.
            </p>
          </div>

          <div
            role="tablist"
            aria-label="Filter capabilities by cost tier"
            className="flex flex-nowrap overflow-x-auto max-w-full items-center gap-1 p-1 rounded-lg bg-[#0E1525] border border-[#1E293B] self-start"
          >
            {TIER_TABS.map((tab) => {
              const active = selectedTier === tab.id;
              return (
                <button
                  key={tab.id}
                  type="button"
                  role="tab"
                  aria-selected={active}
                  onClick={() => setSelectedTier(tab.id)}
                  className={`px-3 py-1.5 text-xs font-medium rounded-md transition-colors whitespace-nowrap shrink-0 ${
                    active
                      ? 'bg-[#1E293B] text-[#F1F5F9]'
                      : 'text-[#94A3B8] hover:text-[#F1F5F9]'
                  }`}
                >
                  {tab.label}
                </button>
              );
            })}
          </div>
        </div>

        <div className="mt-10 grid grid-cols-1 md:grid-cols-2 gap-6">
          <figure className="rounded-xl overflow-hidden border border-[#1E293B] bg-[#0E1525]">
            <div className="relative aspect-[16/9] bg-[#0A101D] overflow-hidden">
              {!voiceImgFailed ? (
                <>
                  <img
                    src={PORTAL_IMAGES.voiceCapsule}
                    alt="Matte charcoal anodized condenser microphone beside acoustic foam ribs on concrete"
                    referrerPolicy="no-referrer"
                    onError={() => setVoiceImgFailed(true)}
                    className="w-full h-full object-cover brightness-90 contrast-105"
                  />
                  <div
                    aria-hidden="true"
                    className="absolute inset-0 bg-gradient-to-t from-[#0E1525] via-[#0E1525]/25 to-transparent"
                  />
                </>
              ) : (
                <div className="w-full h-full flex flex-col items-center justify-center p-6 text-center">
                  <Mic className="w-8 h-8 text-[#94A3B8] mb-2" />
                  <span className="text-sm font-medium text-[#F1F5F9]">Voice Engine</span>
                </div>
              )}
            </div>
            <figcaption className="p-5">
              <p className="text-xs text-[#94A3B8]">Voice engine · English, Hindi, Hinglish</p>
              <p className="mt-1.5 text-sm font-semibold text-[#F1F5F9]">
                Native Android speech recognition with explicit foreground wake-word control
              </p>
            </figcaption>
          </figure>

          <figure className="rounded-xl overflow-hidden border border-[#1E293B] bg-[#0E1525]">
            <div className="relative aspect-[16/9] bg-[#0A101D] overflow-hidden">
              {!privacyImgFailed ? (
                <>
                  <img
                    src={PORTAL_IMAGES.privacyCore}
                    alt="Brushed aluminum mechanical security lock core arranged on cool off-white cotton paper"
                    referrerPolicy="no-referrer"
                    onError={() => setPrivacyImgFailed(true)}
                    className="w-full h-full object-cover brightness-90 contrast-105"
                  />
                  <div
                    aria-hidden="true"
                    className="absolute inset-0 bg-gradient-to-t from-[#0E1525] via-[#0E1525]/25 to-transparent"
                  />
                </>
              ) : (
                <div className="w-full h-full flex flex-col items-center justify-center p-6 text-center">
                  <Lock className="w-8 h-8 text-[#94A3B8] mb-2" />
                  <span className="text-sm font-medium text-[#F1F5F9]">Local Encryption</span>
                </div>
              )}
            </div>
            <figcaption className="p-5">
              <p className="text-xs text-[#94A3B8]">Security · Android Keystore AES-256-GCM</p>
              <p className="mt-1.5 text-sm font-semibold text-[#F1F5F9]">
                Secrets stay isolated from ordinary memory tables and cloud backups
              </p>
            </figcaption>
          </figure>
        </div>

        <div className="mt-10">
          <div className="flex items-center justify-between text-xs text-[#94A3B8] pb-3 border-b border-[#334155]">
            <span>Showing {visibleItems.length} of {CAPABILITY_ITEMS.length} subsystems</span>
            <span className="hidden sm:inline">Zero ads · Zero analytics SDKs</span>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-x-10">
            {visibleItems.map((item) => (
              <article key={item.id} className="py-5 border-b border-[#1E293B]">
                <div className="flex items-baseline justify-between gap-4">
                  <h3 className="text-[15px] font-semibold text-[#F1F5F9]">{item.name}</h3>
                  <span className="text-xs text-[#94A3B8] whitespace-nowrap shrink-0">
                    {TIER_LABELS[item.tier]}
                  </span>
                </div>
                <p className="mt-1.5 text-sm leading-relaxed text-[#CBD5E1]">{item.summary}</p>
                <p className="mt-2 text-xs text-[#94A3B8]">
                  Constraint: {item.constraint}
                </p>
              </article>
            ))}
          </div>
        </div>
      </div>
    </section>
  );
}
