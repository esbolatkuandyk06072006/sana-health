import React, { useState } from 'react';

export function Avatar({ src, name = 'Sana', size = 44 }) {
  const [failed, setFailed] = useState(false);
  const initials = name
    .replace(/^Др\.\s*/i, '')
    .split(/\s+/)
    .slice(0, 2)
    .map((p) => p[0]?.toUpperCase() || '')
    .join('');

  if (src && !failed) {
    return (
      <img
        src={src}
        alt={name}
        onError={() => setFailed(true)}
        style={{
          width: size,
          height: size,
          borderRadius: size * 0.34,
          objectFit: 'cover',
          flexShrink: 0,
          border: '1px solid var(--border)',
          background: 'var(--surface-subtle)',
        }}
      />
    );
  }

  return (
    <div
      style={{
        width: size,
        height: size,
        borderRadius: size * 0.34,
        background: 'var(--accent-soft)',
        color: 'var(--accent)',
        border: '1px solid var(--border)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        fontWeight: 700,
        fontSize: Math.max(12, size * 0.34),
        flexShrink: 0,
      }}
    >
      {initials || 'S'}
    </div>
  );
}
