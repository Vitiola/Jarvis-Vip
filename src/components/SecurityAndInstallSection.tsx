import { INSTALL_STEPS, KNOWN_LIMITATIONS, PERMISSION_SPECS } from '../data/ecosystemData';

export function SecurityAndInstallSection() {
  return (
    <section className="py-16 md:py-20 bg-[#070B14] border-b border-[#1E293B]">
      <div className="max-w-6xl mx-auto px-6 grid grid-cols-1 lg:grid-cols-12 gap-12">
        <div id="install" className="lg:col-span-6 scroll-mt-24">
          <h2 className="font-display text-2xl md:text-3xl font-bold tracking-tight text-[#F1F5F9]">
            Android Installation Guide
          </h2>
          <p className="mt-3 text-[15px] leading-relaxed text-[#94A3B8]">
            Because JARVIS distributes signed APKs directly through GitHub Releases rather than a
            paid store account, Android asks you once to trust your browser during installation.
          </p>

          <ol className="mt-8 divide-y divide-[#1E293B] border-y border-[#1E293B]">
            {INSTALL_STEPS.map((item) => (
              <li key={item.step} className="py-5 flex items-start gap-4">
                <span className="font-mono text-sm font-medium text-[#38BDF8] tabular-nums shrink-0 mt-0.5">
                  {item.step}
                </span>
                <div>
                  <h3 className="text-[15px] font-semibold text-[#F1F5F9]">{item.title}</h3>
                  <p className="mt-1.5 text-sm leading-relaxed text-[#94A3B8]">{item.detail}</p>
                </div>
              </li>
            ))}
          </ol>

          <div className="mt-8">
            <h3 className="font-display text-base font-semibold text-[#F1F5F9]">
              Known Constraints & Honest Disclosures
            </h3>
            <ul className="mt-3 space-y-2.5 text-sm leading-relaxed text-[#94A3B8] list-disc pl-5">
              {KNOWN_LIMITATIONS.map((limitation) => (
                <li key={limitation}>{limitation}</li>
              ))}
            </ul>
          </div>
        </div>

        <div id="security" className="lg:col-span-6 scroll-mt-24">
          <h2 className="font-display text-2xl md:text-3xl font-bold tracking-tight text-[#F1F5F9]">
            Permissions & Privacy Policy
          </h2>
          <p className="mt-3 text-[15px] leading-relaxed text-[#94A3B8]">
            Your data stays inside your device unless you explicitly turn on an external AI or
            release-check feature. No advertising identifiers, analytics trackers, or silent
            background Accessibility Services are included.
          </p>

          <div className="mt-8 overflow-x-auto border-y border-[#1E293B]">
            <table className="w-full text-left border-collapse text-sm">
              <thead>
                <tr className="border-b border-[#1E293B] text-xs text-[#94A3B8]">
                  <th className="py-2.5 pr-4 font-medium">Permission</th>
                  <th className="py-2.5 pr-4 font-medium">Purpose</th>
                  <th className="py-2.5 font-medium">Scope</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#1E293B]">
                {PERMISSION_SPECS.map((perm) => (
                  <tr key={perm.permission}>
                    <td className="py-3 pr-4 font-mono text-xs text-[#38BDF8] whitespace-nowrap align-top">
                      {perm.permission}
                    </td>
                    <td className="py-3 pr-4 text-[#CBD5E1] leading-relaxed">{perm.purpose}</td>
                    <td className="py-3 text-xs text-[#94A3B8] whitespace-nowrap align-top">
                      {perm.optional ? 'Optional' : 'Core'}
                      <span className="block">{perm.runtime ? 'Runtime' : 'Manifest'}</span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div className="mt-6 text-sm leading-relaxed text-[#94A3B8] space-y-2">
            <p>
              <strong className="font-semibold text-[#F1F5F9]">Backup isolation:</strong> The
              Android manifest sets{' '}
              <span className="font-mono text-xs text-[#E2E8F0]">allowBackup="false"</span> so local
              memories and encrypted keys never leave the device silently.
            </p>
            <p>
              <strong className="font-semibold text-[#F1F5F9]">Network security:</strong> Cleartext
              HTTP is blocked across the entire app via{' '}
              <span className="font-mono text-xs text-[#E2E8F0]">network_security_config.xml</span>.
            </p>
          </div>
        </div>
      </div>
    </section>
  );
}
