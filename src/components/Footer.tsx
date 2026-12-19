interface FooterProps {
  repoSlug: string;
  versionLabel: string;
  onOpenPrivacy: () => void;
}

export function Footer({ repoSlug, versionLabel, onOpenPrivacy }: FooterProps) {
  return (
    <footer className="bg-[#050811] border-t border-white/[0.06] py-10">
      <div className="max-w-6xl mx-auto px-6 flex flex-col sm:flex-row items-center justify-between gap-6">
        <p className="font-display text-sm font-semibold tracking-[0.22em] text-[#F1F5F9]">
          J.A.R.V.I.S.
        </p>

        <nav
          aria-label="Footer navigation"
          className="flex flex-wrap items-center justify-center gap-6 text-xs text-[#94A3B8]"
        >
          <button
            type="button"
            onClick={onOpenPrivacy}
            className="hover:text-[#F8FAFC] transition-colors cursor-pointer"
          >
            Privacy Policy
          </button>
          <a
            href={`https://github.com/${repoSlug}`}
            target="_blank"
            rel="noreferrer"
            className="hover:text-[#F8FAFC] transition-colors"
          >
            GitHub Repository
          </a>
          <span className="font-mono tabular-nums text-[#64748B]">{versionLabel}</span>
        </nav>
      </div>
    </footer>
  );
}
