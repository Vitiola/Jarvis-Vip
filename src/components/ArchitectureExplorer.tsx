import { useState } from 'react';
import { Check, Copy } from 'lucide-react';
import {
  ACTION_SPECS,
  ANDROID_MODULES,
  ENV_VAR_SPECS,
  IMPLEMENTATION_PHASES,
  MEMORY_CATEGORIES,
} from '../data/ecosystemData';

type ExplorerTab = 'modules' | 'memory' | 'config' | 'phases';

const TABS: { id: ExplorerTab; label: string }[] = [
  { id: 'modules', label: 'Android Modules' },
  { id: 'memory', label: 'Memory & Actions' },
  { id: 'config', label: 'Config Inventory' },
  { id: 'phases', label: 'Build Phases' },
];

export function ArchitectureExplorer() {
  const [activeTab, setActiveTab] = useState<ExplorerTab>('modules');
  const [selectedModuleId, setSelectedModuleId] = useState<string>(ANDROID_MODULES[0].id);
  const [copiedKey, setCopiedKey] = useState<string | null>(null);

  const activeModule =
    ANDROID_MODULES.find((mod) => mod.id === selectedModuleId) ?? ANDROID_MODULES[0];

  async function handleCopy(text: string) {
    try {
      await navigator.clipboard.writeText(text);
      setCopiedKey(text);
      window.setTimeout(() => setCopiedKey(null), 1800);
    } catch {
      setCopiedKey(null);
    }
  }

  return (
    <section id="architecture" className="py-16 md:py-20 bg-[#0A101D] border-b border-[#1E293B]">
      <div className="max-w-6xl mx-auto px-6">
        <div className="max-w-2xl">
          <h2 className="font-display text-2xl md:text-3xl font-bold tracking-tight text-[#F1F5F9]">
            Modular Ecosystem Architecture
          </h2>
          <p className="mt-3 text-[15px] leading-relaxed text-[#94A3B8]">
            Built from scratch as a clean Kotlin + Jetpack Compose application under{' '}
            <span className="font-mono text-xs text-[#E2E8F0]">android/</span>, paired with GitHub
            Actions workflows under{' '}
            <span className="font-mono text-xs text-[#E2E8F0]">.github/workflows/</span> and this
            static distribution site.
          </p>
        </div>

        <div
          role="tablist"
          aria-label="Architecture documentation sections"
          className="mt-8 flex flex-nowrap overflow-x-auto gap-1 border-b border-[#1E293B]"
        >
          {TABS.map((tab) => {
            const active = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => setActiveTab(tab.id)}
                className={`px-4 py-2.5 text-sm font-medium border-b-2 -mb-px transition-colors whitespace-nowrap shrink-0 ${
                  active
                    ? 'border-[#38BDF8] text-[#38BDF8]'
                    : 'border-transparent text-[#94A3B8] hover:text-[#F1F5F9]'
                }`}
              >
                {tab.label}
              </button>
            );
          })}
        </div>

        <div className="mt-8">
          {activeTab === 'modules' && (
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
              <div className="lg:col-span-5 divide-y divide-[#1E293B] border-y border-[#1E293B]">
                {ANDROID_MODULES.map((mod) => {
                  const isSelected = mod.id === activeModule.id;
                  return (
                    <button
                      key={mod.id}
                      type="button"
                      onClick={() => setSelectedModuleId(mod.id)}
                      className={`w-full text-left py-3.5 px-3 transition-colors flex items-baseline justify-between gap-4 ${
                        isSelected ? 'bg-[#0E1B33]' : 'hover:bg-[#0E1525]'
                      }`}
                    >
                      <div>
                        <p
                          className={`text-sm font-semibold ${
                            isSelected ? 'text-[#38BDF8]' : 'text-[#F1F5F9]'
                          }`}
                        >
                          {mod.title}
                        </p>
                        <p className="text-xs text-[#94A3B8] mt-0.5">{mod.layer}</p>
                      </div>
                      <span className="text-xs font-mono text-[#64748B] shrink-0">Kotlin</span>
                    </button>
                  );
                })}
              </div>

              <div className="lg:col-span-7 rounded-xl border border-[#1E293B] bg-[#0E1525] p-6">
                <p className="text-xs text-[#94A3B8] font-mono break-all">{activeModule.path}</p>
                <h3 className="mt-2 font-display text-xl font-bold text-[#F1F5F9]">
                  {activeModule.title}
                </h3>
                <p className="mt-2 text-sm leading-relaxed text-[#CBD5E1]">
                  {activeModule.description}
                </p>

                <div className="mt-5">
                  <p className="text-xs font-medium text-[#94A3B8] mb-2">Source excerpt</p>
                  <pre className="p-4 rounded-lg bg-[#070B14] border border-[#1E293B] text-[#E2E8F0] text-xs font-mono overflow-x-auto leading-relaxed">
                    <code>{activeModule.codeExcerpt}</code>
                  </pre>
                </div>

                <div className="mt-4 pt-4 border-t border-[#1E293B] flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-[#94A3B8]">
                  <span className="font-medium text-[#F1F5F9]">Dependencies:</span>
                  {activeModule.dependencies.map((dep, index) => (
                    <span key={dep} className="font-mono">
                      {dep}
                      {index < activeModule.dependencies.length - 1 ? ' ·' : ''}
                    </span>
                  ))}
                </div>
              </div>
            </div>
          )}

          {activeTab === 'memory' && (
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-10">
              <div className="lg:col-span-5">
                <h3 className="font-display text-lg font-semibold text-[#F1F5F9]">
                  12 Persistent Memory Categories
                </h3>
                <p className="mt-2 text-sm text-[#94A3B8]">
                  Indexed locally with SQLite FTS4. Survives app restarts, provider swaps, and
                  optional conversation deletion.
                </p>
                <ol className="mt-5 grid grid-cols-1 sm:grid-cols-2 gap-x-6 gap-y-2.5 text-sm text-[#CBD5E1]">
                  {MEMORY_CATEGORIES.map((category, idx) => (
                    <li key={category} className="flex items-baseline gap-2">
                      <span className="text-xs font-mono tabular-nums text-[#38BDF8]">
                        {String(idx + 1).padStart(2, '0')}.
                      </span>
                      <span>{category}</span>
                    </li>
                  ))}
                </ol>
              </div>

              <div className="lg:col-span-7">
                <h3 className="font-display text-lg font-semibold text-[#F1F5F9]">
                  Registered Android Action Policies
                </h3>
                <p className="mt-2 text-sm text-[#94A3B8]">
                  Every device action passes argument validation, runtime permission checks, and
                  explicit confirmation before running.
                </p>
                <div className="mt-5 overflow-x-auto border-y border-[#1E293B]">
                  <table className="w-full text-left border-collapse text-sm">
                    <thead>
                      <tr className="border-b border-[#1E293B] text-xs text-[#94A3B8]">
                        <th className="py-2.5 pr-4 font-medium">Action ID</th>
                        <th className="py-2.5 pr-4 font-medium">Description</th>
                        <th className="py-2.5 pr-4 font-medium">Confirmation</th>
                        <th className="py-2.5 font-medium">Permission</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-[#1E293B]">
                      {ACTION_SPECS.map((action) => (
                        <tr key={action.id}>
                          <td className="py-3 pr-4 font-mono text-xs text-[#38BDF8] whitespace-nowrap">
                            {action.id}
                          </td>
                          <td className="py-3 pr-4 text-[#CBD5E1]">{action.description}</td>
                          <td className="py-3 pr-4 text-xs text-[#F1F5F9] whitespace-nowrap">
                            {action.confirmation}
                          </td>
                          <td className="py-3 text-xs font-mono text-[#94A3B8] whitespace-nowrap">
                            {action.permissions}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {activeTab === 'config' && (
            <div className="overflow-x-auto border-y border-[#1E293B]">
              <table className="w-full text-left border-collapse text-sm">
                <thead>
                  <tr className="border-b border-[#1E293B] text-xs text-[#94A3B8]">
                    <th className="py-3 pr-4 font-medium">Variable</th>
                    <th className="py-3 pr-4 font-medium">Purpose</th>
                    <th className="py-3 pr-4 font-medium">Requirement</th>
                    <th className="py-3 pr-4 font-medium">Storage</th>
                    <th className="py-3 font-medium">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#1E293B]">
                  {ENV_VAR_SPECS.map((item) => (
                    <tr key={item.name}>
                      <td className="py-3.5 pr-4 font-mono text-xs font-medium text-[#F1F5F9] whitespace-nowrap">
                        {item.name}
                      </td>
                      <td className="py-3.5 pr-4 text-[#CBD5E1] min-w-[220px]">
                        <p>{item.purpose}</p>
                        <p className="text-xs text-[#94A3B8] mt-0.5">{item.validation}</p>
                      </td>
                      <td className="py-3.5 pr-4 text-xs text-[#CBD5E1] whitespace-nowrap">
                        {item.requirement}
                        <span className="block text-[#94A3B8]">{item.cost}</span>
                      </td>
                      <td className="py-3.5 pr-4 text-xs text-[#94A3B8] whitespace-nowrap">
                        {item.storage}
                      </td>
                      <td className="py-3.5">
                        <button
                          type="button"
                          onClick={() => void handleCopy(item.name)}
                          aria-label={`Copy ${item.name}`}
                          className="inline-flex items-center gap-1.5 text-xs font-medium text-[#38BDF8] hover:text-[#7DD3FC] whitespace-nowrap"
                        >
                          {copiedKey === item.name ? (
                            <>
                              <Check className="w-3.5 h-3.5" />
                              <span>Copied</span>
                            </>
                          ) : (
                            <>
                              <Copy className="w-3.5 h-3.5" />
                              <span>Copy</span>
                            </>
                          )}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {activeTab === 'phases' && (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-x-10 border-t border-[#1E293B]">
              {IMPLEMENTATION_PHASES.map((phase) => (
                <div key={phase.number} className="py-4 border-b border-[#1E293B]">
                  <div className="flex items-baseline justify-between gap-4">
                    <h3 className="text-sm font-semibold text-[#F1F5F9]">
                      <span className="font-mono text-xs text-[#38BDF8] mr-2 tabular-nums">
                        {phase.number}.
                      </span>
                      {phase.title}
                    </h3>
                    <span className="text-xs text-[#94A3B8] whitespace-nowrap shrink-0">
                      {phase.status}
                    </span>
                  </div>
                  <p className="mt-1 text-xs leading-relaxed text-[#94A3B8]">{phase.notes}</p>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
