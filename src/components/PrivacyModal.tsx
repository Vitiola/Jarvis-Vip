import { X } from 'lucide-react';

interface PrivacyModalProps {
  open: boolean;
  onClose: () => void;
}

export function PrivacyModal({ open, onClose }: PrivacyModalProps) {
  if (!open) return null;

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="privacy-modal-title"
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/75 backdrop-blur-sm"
      onClick={onClose}
    >
      <div
        className="w-full max-w-lg rounded-2xl border border-white/10 bg-[#0B1220] p-6 sm:p-8 text-left"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between gap-4">
          <h2 id="privacy-modal-title" className="font-display text-xl font-semibold text-[#F8FAFC]">
            Privacy Policy
          </h2>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close privacy policy"
            className="w-9 h-9 inline-flex items-center justify-center rounded-lg border border-white/10 text-[#94A3B8] hover:text-[#F8FAFC]"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="mt-5 space-y-4 text-sm leading-relaxed text-[#CBD5E1]">
          <p>
            JARVIS is designed to keep your personal memories, conversations, tasks, and reminders
            stored locally on your Android device.
          </p>
          <p>
            This official website uses no advertising SDKs, no trackers, and no user accounts. It
            only contacts GitHub Releases to check for the latest verified APK version.
          </p>
          <p>
            Android permissions such as microphone, notifications, contacts, and camera are
            optional and requested only when you turn on the corresponding feature. Optional cloud
            AI keys stay encrypted on device inside Android Keystore.
          </p>
        </div>

        <div className="mt-7 flex justify-end">
          <button
            type="button"
            onClick={onClose}
            className="px-5 py-2 rounded-lg bg-[#38BDF8] text-[#050811] text-sm font-semibold hover:bg-[#7DD3FC] transition-colors"
          >
            Done
          </button>
        </div>
      </div>
    </div>
  );
}
