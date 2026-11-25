import React from 'react';

/**
 * Minimalist geometric SVG logo for Sana:
 * Clean pulse / wave forming the letter S inside a crisp rounded square.
 */
export function SanaLogo({ size = 34 }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 40 40"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-label="Sana Logo"
      style={{ flexShrink: 0 }}
    >
      <rect x="1.5" y="1.5" width="37" height="37" rx="11" fill="var(--accent)" />
      <path
        d="M27.2 13.5C26.1 11.4 23.6 10.2 20.4 10.2C16.2 10.2 13.4 12.4 13.4 15.2C13.4 18.2 16.4 19.3 18.6 19.9L20.1 16.5L22.3 23.8L24.1 20.6C25.9 21.4 27.1 22.8 27.1 25C27.1 28.1 24.1 30.2 19.8 30.2C16.3 30.2 13.6 28.8 12.5 26.5"
        stroke="#FFFFFF"
        strokeWidth="2.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}
