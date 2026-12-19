export type OrbStateId = 'idle' | 'listening' | 'thinking' | 'speaking' | 'processing' | 'error';

export interface OrbStateConfig {
  id: OrbStateId;
  label: string;
  caption: string;
  accentHex: string;
  coreHighlightHex: string;
  haloRgba: string;
  breathMs: number;
  orbitMs: number;
  orbitCcwMs: number;
  waveMs: number;
  showWaveform: boolean;
}

export const ORB_STATES: OrbStateConfig[] = [
  {
    id: 'idle',
    label: 'Idle',
    caption: 'Calm breathing state — ready whenever you speak or tap the microphone.',
    accentHex: '#38BDF8',
    coreHighlightHex: '#E0F2FE',
    haloRgba: 'rgba(56, 189, 248, 0.22)',
    breathMs: 4200,
    orbitMs: 24000,
    orbitCcwMs: 34000,
    waveMs: 1800,
    showWaveform: false,
  },
  {
    id: 'listening',
    label: 'Listening',
    caption: 'Active microphone capture with responsive rings for Hindi, English, and Hinglish.',
    accentHex: '#38BDF8',
    coreHighlightHex: '#F0F9FF',
    haloRgba: 'rgba(56, 189, 248, 0.36)',
    breathMs: 1500,
    orbitMs: 9500,
    orbitCcwMs: 14000,
    waveMs: 760,
    showWaveform: true,
  },
  {
    id: 'thinking',
    label: 'Thinking',
    caption: 'Reviewing relevant local memories, conversation context, and tool intent.',
    accentHex: '#818CF8',
    coreHighlightHex: '#EEF2FF',
    haloRgba: 'rgba(99, 102, 241, 0.34)',
    breathMs: 1800,
    orbitMs: 4600,
    orbitCcwMs: 6800,
    waveMs: 950,
    showWaveform: false,
  },
  {
    id: 'speaking',
    label: 'Speaking',
    caption: 'Synchronized voice synthesis — tap Stop or speak anytime to interrupt.',
    accentHex: '#60A5FA',
    coreHighlightHex: '#EFF6FF',
    haloRgba: 'rgba(59, 130, 246, 0.38)',
    breathMs: 950,
    orbitMs: 6800,
    orbitCcwMs: 9800,
    waveMs: 580,
    showWaveform: true,
  },
  {
    id: 'processing',
    label: 'Processing',
    caption: 'Checking Android permissions and confirmation policy before running an action.',
    accentHex: '#F59E0B',
    coreHighlightHex: '#FFFBEB',
    haloRgba: 'rgba(245, 158, 11, 0.28)',
    breathMs: 1300,
    orbitMs: 3600,
    orbitCcwMs: 5400,
    waveMs: 850,
    showWaveform: false,
  },
  {
    id: 'error',
    label: 'Error',
    caption: 'Clear feedback when a permission is denied, quota ends, or network fails.',
    accentHex: '#F43F5E',
    coreHighlightHex: '#FFF1F2',
    haloRgba: 'rgba(244, 63, 94, 0.28)',
    breathMs: 2600,
    orbitMs: 18000,
    orbitCcwMs: 26000,
    waveMs: 1400,
    showWaveform: false,
  },
];

export function getOrbStateConfig(stateId: OrbStateId): OrbStateConfig {
  return ORB_STATES.find((item) => item.id === stateId) ?? ORB_STATES[0];
}
