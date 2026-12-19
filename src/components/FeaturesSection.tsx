import { Mic, ShieldCheck, Smartphone, Sparkles } from 'lucide-react';

const FEATURES = [
  {
    icon: Mic,
    title: 'Voice Intelligence',
    description: 'Speak naturally in English, Hindi, or Hinglish with instant two-way responses.',
  },
  {
    icon: ShieldCheck,
    title: 'Private Local Memory',
    description: 'Remembers your preferences and context securely right on your own phone.',
  },
  {
    icon: Smartphone,
    title: 'Smart Phone Automation',
    description: 'Opens apps, drafts messages, sets reminders, and asks before sensitive actions.',
  },
  {
    icon: Sparkles,
    title: 'Personal AI Companion',
    description: 'Stays calm, helpful, and responsive—built around your daily life.',
  },
];

export function FeaturesSection() {
  return (
    <section id="features" className="py-20 sm:py-24 bg-[#070B14] border-t border-white/[0.06]">
      <div className="max-w-6xl mx-auto px-6">
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
          {FEATURES.map((feature) => {
            const Icon = feature.icon;
            return (
              <article
                key={feature.title}
                className="rounded-2xl border border-white/[0.08] bg-[#0B1220] p-6 hover:border-[#38BDF8]/35 transition-colors"
              >
                <div className="w-10 h-10 rounded-xl bg-[#38BDF8]/10 text-[#38BDF8] flex items-center justify-center mb-5">
                  <Icon className="w-5 h-5" />
                </div>
                <h2 className="font-display text-base font-semibold text-[#F8FAFC]">
                  {feature.title}
                </h2>
                <p className="mt-2 text-sm leading-relaxed text-[#94A3B8]">
                  {feature.description}
                </p>
              </article>
            );
          })}
        </div>
      </div>
    </section>
  );
}
