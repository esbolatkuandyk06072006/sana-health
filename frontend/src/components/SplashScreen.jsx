import React, { useEffect, useState } from 'react';

/**
 * Full-screen medical SplashScreen (~2.2s, once per browser session via sessionStorage):
 * 1. Glowing turquoise ECG pulse line (#0D9488) draws left-to-right.
 * 2. Converges into a rounded 3D medical cross inside the Sana icon with two heartbeat ripples.
 * 3. "Sana — Умная клиника" fades in smoothly, then the splash dissolves.
 */
export function SplashScreen({ subtitle = 'Умная клиника', onFinish }) {
  const [fadingOut, setFadingOut] = useState(false);

  useEffect(() => {
    const fadeTimer = window.setTimeout(() => {
      setFadingOut(true);
    }, 1820);

    const doneTimer = window.setTimeout(() => {
      try {
        sessionStorage.setItem('sana_splash_seen', '1');
      } catch {}
      onFinish();
    }, 2220);

    return () => {
      window.clearTimeout(fadeTimer);
      window.clearTimeout(doneTimer);
    };
  }, [onFinish]);

  return (
    <div
      className={`sana-splash ${fadingOut ? 'is-exiting' : ''}`}
      role="status"
      aria-label="Sana Smart Clinic"
      data-testid="sana-splash"
    >
      <div className="sana-splash-inner">
        {/* Stage 1 + 2: ECG Pulse Line converging into Sana 3D Medical Cross + Two Heartbeat Ripples */}
        <div className="sana-splash-visual">
          <svg
            className="sana-splash-ecg"
            viewBox="0 0 360 110"
            fill="none"
            xmlns="http://www.w3.org/2000/svg"
            aria-hidden="true"
          >
            <defs>
              <linearGradient id="splashEcgGrad" x1="0" y1="55" x2="360" y2="55" gradientUnits="userSpaceOnUse">
                <stop offset="0%" stopColor="#0D9488" stopOpacity="0.15" />
                <stop offset="30%" stopColor="#14B8A6" stopOpacity="0.95" />
                <stop offset="50%" stopColor="#0D9488" stopOpacity="1" />
                <stop offset="72%" stopColor="#14B8A6" stopOpacity="0.95" />
                <stop offset="100%" stopColor="#0D9488" stopOpacity="0.15" />
              </linearGradient>
              <filter id="splashEcgGlow" x="-15%" y="-30%" width="130%" height="160%">
                <feGaussianBlur stdDeviation="3.5" result="blur" />
                <feMerge>
                  <feMergeNode in="blur" />
                  <feMergeNode in="SourceGraphic" />
                </feMerge>
              </filter>
            </defs>

            <path
              className="sana-splash-ecg-path"
              d="M8 58 H88 L104 58 L114 44 L124 68 L138 18 L152 92 L166 48 L176 58 H186 L198 58 L208 42 L218 70 L232 24 L244 84 L256 52 L268 58 H352"
              stroke="url(#splashEcgGrad)"
              strokeWidth="3.2"
              strokeLinecap="round"
              strokeLinejoin="round"
              filter="url(#splashEcgGlow)"
            />
          </svg>

          {/* Expanding heartbeat ripples */}
          <span className="sana-splash-ripple sana-splash-ripple-1" aria-hidden="true" />
          <span className="sana-splash-ripple sana-splash-ripple-2" aria-hidden="true" />

          {/* Central branded Sana icon with 3D rounded medical plus */}
          <div className="sana-splash-emblem" aria-hidden="true">
            <svg width="78" height="78" viewBox="0 0 80 80" fill="none" xmlns="http://www.w3.org/2000/svg">
              <defs>
                <linearGradient id="splashBoxGrad" x1="8" y1="6" x2="74" y2="76" gradientUnits="userSpaceOnUse">
                  <stop offset="0%" stopColor="#14B8A6" />
                  <stop offset="55%" stopColor="#0D9488" />
                  <stop offset="100%" stopColor="#0F766E" />
                </linearGradient>
                <linearGradient id="splashCrossGrad" x1="26" y1="20" x2="56" y2="60" gradientUnits="userSpaceOnUse">
                  <stop offset="0%" stopColor="#FFFFFF" />
                  <stop offset="100%" stopColor="#D7F5F0" />
                </linearGradient>
              </defs>
              <rect x="4" y="4" width="72" height="72" rx="22" fill="url(#splashBoxGrad)" />
              {/* Subtle top glass sheen */}
              <path
                d="M24 8H56C64.8 8 72 15.2 72 24V27C55 34 25 34 8 27V24C8 15.2 15.2 8 24 8Z"
                fill="#FFFFFF"
                fillOpacity="0.16"
              />
              {/* 3D rounded medical plus */}
              <g className="sana-splash-cross">
                <rect x="33.5" y="21" width="13" height="38" rx="5.2" fill="url(#splashCrossGrad)" />
                <rect x="21" y="33.5" width="38" height="13" rx="5.2" fill="url(#splashCrossGrad)" />
              </g>
            </svg>
          </div>
        </div>

        {/* Stage 3: Brand Name & Subtitle */}
        <div className="sana-splash-text">
          <div className="brand-font sana-splash-title">Sana</div>
          <div className="sana-splash-sub">{subtitle}</div>
        </div>
      </div>
    </div>
  );
}
