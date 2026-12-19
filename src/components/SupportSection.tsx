import { useEffect, useState, type FormEvent } from 'react';
import { Trash2 } from 'lucide-react';
import { validateSupportForm, type SupportFormErrors } from '../utils/releaseLogic';

interface SavedSupportEntry {
  id: string;
  email: string;
  category: string;
  message: string;
  createdAt: string;
}

const STORAGE_KEY = 'jarvis_portal_support_notes_v1';

const CATEGORIES = [
  'Installation help',
  'Release verification',
  'Security report',
  'Android compatibility',
  'Feature suggestion',
];

function loadSavedEntries(): SavedSupportEntry[] {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw) as unknown;
    return Array.isArray(parsed) ? (parsed as SavedSupportEntry[]) : [];
  } catch {
    return [];
  }
}

export function SupportSection() {
  const [email, setEmail] = useState('');
  const [category, setCategory] = useState(CATEGORIES[0]);
  const [message, setMessage] = useState('');
  const [errors, setErrors] = useState<SupportFormErrors>({});
  const [submittedNotice, setSubmittedNotice] = useState<string | null>(null);
  const [entries, setEntries] = useState<SavedSupportEntry[]>(() =>
    typeof window !== 'undefined' ? loadSavedEntries() : []
  );

  useEffect(() => {
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(entries));
    } catch {
      // Ignore storage quota errors in restricted browser modes.
    }
  }, [entries]);

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const validationErrors = validateSupportForm({ email, category, message });
    setErrors(validationErrors);
    setSubmittedNotice(null);

    if (Object.keys(validationErrors).length > 0) {
      return;
    }

    const nextEntry: SavedSupportEntry = {
      id: `${Date.now()}`,
      email: email.trim(),
      category,
      message: message.trim(),
      createdAt: new Date().toLocaleDateString('en-US', {
        year: 'numeric',
        month: 'short',
        day: 'numeric',
      }),
    };

    setEntries((prev) => [nextEntry, ...prev]);
    setEmail('');
    setMessage('');
    setErrors({});
    setSubmittedNotice(
      'Saved locally in your browser draft log. This static portal has no backend server; copy this note to a GitHub Issue to report it publicly.'
    );
  }

  function handleDelete(id: string) {
    setEntries((prev) => prev.filter((item) => item.id !== id));
  }

  return (
    <section id="support" className="py-16 md:py-20 bg-[#0A101D]">
      <div className="max-w-6xl mx-auto px-6 grid grid-cols-1 lg:grid-cols-12 gap-12">
        <div className="lg:col-span-5">
          <h2 className="font-display text-2xl md:text-3xl font-bold tracking-tight text-[#F1F5F9]">
            Support & Issue Draft Log
          </h2>
          <p className="mt-3 text-[15px] leading-relaxed text-[#94A3B8]">
            Because this portal runs on zero-cost static hosting without a paid backend, support
            notes are validated and stored locally in your browser until you submit them on GitHub
            Issues.
          </p>

          {entries.length > 0 && (
            <div className="mt-8">
              <p className="text-xs font-medium text-[#94A3B8] mb-3">
                Saved local notes ({entries.length})
              </p>
              <ul className="divide-y divide-[#1E293B] border-y border-[#1E293B]">
                {entries.map((entry) => (
                  <li key={entry.id} className="py-3.5 flex items-start justify-between gap-3">
                    <div className="min-w-0">
                      <p className="text-sm font-medium text-[#F1F5F9] truncate">
                        {entry.category} · {entry.email}
                      </p>
                      <p className="text-xs text-[#CBD5E1] mt-1">{entry.message}</p>
                      <p className="text-[11px] text-[#94A3B8] mt-1">{entry.createdAt}</p>
                    </div>
                    <button
                      type="button"
                      onClick={() => handleDelete(entry.id)}
                      aria-label={`Delete note from ${entry.email}`}
                      className="p-2 text-[#94A3B8] hover:text-[#FB7185] shrink-0"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </li>
                ))}
              </ul>
            </div>
          )}
        </div>

        <form onSubmit={handleSubmit} noValidate className="lg:col-span-7 space-y-5">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-5">
            <div>
              <label htmlFor="support-email" className="block text-sm font-medium text-[#E2E8F0] mb-1.5">
                Contact email
              </label>
              <input
                id="support-email"
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="name@example.com"
                className="w-full h-11 px-3.5 rounded-lg border border-[#334155] bg-[#070B14] text-sm text-[#F1F5F9] placeholder:text-[#64748B] focus:border-[#38BDF8] transition-colors"
              />
              {errors.email && (
                <p role="alert" className="mt-1.5 text-xs text-[#FB7185]">
                  {errors.email}
                </p>
              )}
            </div>

            <div>
              <label htmlFor="support-category" className="block text-sm font-medium text-[#E2E8F0] mb-1.5">
                Topic
              </label>
              <select
                id="support-category"
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="w-full h-11 px-3.5 rounded-lg border border-[#334155] bg-[#070B14] text-sm text-[#F1F5F9] focus:border-[#38BDF8] transition-colors"
              >
                {CATEGORIES.map((item) => (
                  <option key={item} value={item}>
                    {item}
                  </option>
                ))}
              </select>
              {errors.category && (
                <p role="alert" className="mt-1.5 text-xs text-[#FB7185]">
                  {errors.category}
                </p>
              )}
            </div>
          </div>

          <div>
            <label htmlFor="support-message" className="block text-sm font-medium text-[#E2E8F0] mb-1.5">
              Details
            </label>
            <textarea
              id="support-message"
              rows={4}
              value={message}
              onChange={(e) => setMessage(e.target.value)}
              placeholder="Include your Android version, device model, and steps to reproduce."
              className="w-full p-3.5 rounded-lg border border-[#334155] bg-[#070B14] text-sm text-[#F1F5F9] placeholder:text-[#64748B] focus:border-[#38BDF8] transition-colors"
            />
            {errors.message && (
              <p role="alert" className="mt-1.5 text-xs text-[#FB7185]">
                {errors.message}
              </p>
            )}
          </div>

          {submittedNotice && (
            <p
              role="status"
              className="text-sm text-[#E0F2FE] bg-[#0C4A6E]/35 border border-[#0284C7]/60 rounded-lg p-3.5"
            >
              {submittedNotice}
            </p>
          )}

          <button
            type="submit"
            className="inline-flex items-center justify-center px-6 py-2.5 rounded-lg bg-[#38BDF8] hover:bg-[#7DD3FC] text-[#070B14] text-sm font-semibold transition-colors whitespace-nowrap shrink-0"
          >
            Save Support Note
          </button>
        </form>
      </div>
    </section>
  );
}
