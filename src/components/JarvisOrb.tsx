import type { CSSProperties } from 'react';
import { getOrbStateConfig, type OrbStateId } from '../utils/orbStates';

interface JarvisOrbProps {
  state: OrbStateId;
  size?: 'md' | 'lg';
}

const WAVE_BARS = [0, 1, 2, 3, 4, 5, 6];

export function JarvisOrb({ state, size = 'lg' }: JarvisOrbProps) {
  const config = getOrbStateConfig(state);
  const dimensionClass =
    size === 'lg' ? 'w-72 h-72 sm:w-80 sm:h-80 lg:w-[360px] lg:h-[360px]' : 'w-56 h-56';

  const orbVars = {
    '--orb-breath-ms': `${config.breathMs}ms`,
    '--orb-orbit-ms': `${config.orbitMs}ms`,
    '--orb-orbit-ccw-ms': `${config.orbitCcwMs}ms`,
    '--orb-wave-ms': `${config.waveMs}ms`,
  } as CSSProperties;

  return (
    <div
      data-testid="jarvis-orb"
      data-orb-state={config.id}
      role="img"
      aria-label={`JARVIS AI orb in ${config.label} state`}
      style={orbVars}
      className={`relative mx-auto flex items-center justify-center select-none ${dimensionClass}`}
    >
      {/* Ambient radial halo */}
      <div
        aria-hidden="true"
        className="absolute inset-0 rounded-full blur-3xl transition-colors duration-500 jarvis-ring-pulse"
        style={{
          background: `radial-gradient(circle, ${config.haloRgba} 0%, rgba(7, 11, 20, 0) 72%)`,
        }}
      />

      {/* Outer calibrated hairline ring */}
      <svg
        aria-hidden="true"
        viewBox="0 0 360 360"
        className="absolute inset-0 w-full h-full jarvis-orbit-cw"
      >
        <circle
          cx="180"
          cy="180"
          r="158"
          fill="none"
          stroke={config.accentHex}
          strokeOpacity="0.18"
          strokeWidth="1"
          strokeDasharray="4 10"
        />
        <path
          d="M 180 28 A 152 152 0 0 1 321 124"
          fill="none"
          stroke={config.accentHex}
          strokeOpacity="0.75"
          strokeWidth="2"
          strokeLinecap="round"
        />
        <path
          d="M 180 332 A 152 152 0 0 1 42 238"
          fill="none"
          stroke="#E2E8F0"
          strokeOpacity="0.28"
          strokeWidth="1.5"
          strokeLinecap="round"
        />
      </svg>

      {/* Inner counter-rotating holographic ring */}
      <svg
        aria-hidden="true"
        viewBox="0 0 360 360"
        className="absolute inset-0 w-full h-full jarvis-orbit-ccw"
      >
        <circle
          cx="180"
          cy="180"
          r="122"
          fill="none"
          stroke={config.accentHex}
          strokeOpacity="0.22"
          strokeWidth="1"
        />
        <circle cx="266" cy="94" r="3.5" fill={config.accentHex} fillOpacity="0.9" />
        <circle cx="94" cy="266" r="2.5" fill="#F1F5F9" fillOpacity="0.55" />
      </svg>

      {/* Secondary breathing ring */}
      <div
        aria-hidden="true"
        className="absolute w-[62%] h-[62%] rounded-full border transition-colors duration-500 jarvis-ring-pulse"
        style={{
          borderColor: config.haloRgba,
        }}
      />

      {/* Luminous central sphere */}
      <div
        aria-hidden="true"
        className="relative w-[46%] h-[46%] rounded-full flex items-center justify-center transition-all duration-500 jarvis-orb-breathe"
        style={{
          background: `radial-gradient(circle at 34% 30%, ${config.coreHighlightHex} 0%, ${config.accentHex} 44%, #1D4ED8 74%, #070B14 100%)`,
          boxShadow: `0 0 48px ${config.haloRgba}, inset 0 0 24px rgba(241, 245, 249, 0.35)`,
        }}
      >
        {config.showWaveform && (
          <div className="flex items-center justify-center gap-1.5 h-8 px-4">
            {WAVE_BARS.map((bar) => (
              <span
                key={bar}
                className="w-1 rounded-full bg-[#F8FAFC]/90 jarvis-wave-bar"
                style={{
                  height: `${bar === 3 ? 28 : bar === 2 || bar === 4 ? 22 : bar === 1 || bar === 5 ? 16 : 10}px`,
                  animationDelay: `${bar * 90}ms`,
                }}
              />
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
