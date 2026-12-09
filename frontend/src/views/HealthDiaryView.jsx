import React, { useEffect, useMemo, useState } from 'react';
import { Activity, HeartPulse, Thermometer, Droplets, Scale, Plus, Sparkles, ArrowLeft } from 'lucide-react';
import { apiFetch } from '../lib/api';

const METRIC_TABS = [
  { id: 'BP', label: 'Давление', unit: 'мм рт.ст.', Icon: HeartPulse, color: '#E11D48', norm: '95–135 / 60–85' },
  { id: 'PULSE', label: 'Пульс', unit: 'уд/мин', Icon: Activity, color: '#0D9488', norm: '55–95 уд/мин' },
  { id: 'TEMP', label: 'Температура', unit: '°C', Icon: Thermometer, color: '#D97706', norm: '36.0–37.1 °C' },
  { id: 'GLUCOSE', label: 'Сахар', unit: 'ммоль/л', Icon: Droplets, color: '#2563EB', norm: '3.9–5.9 ммоль/л' },
  { id: 'WEIGHT', label: 'Вес', unit: 'кг', Icon: Scale, color: '#7C3AED', norm: 'Контроль динамики' },
];

function TrendChart({ items, color }) {
  if (!items || items.length < 2) {
    return (
      <div style={{ padding: 24, textAlign: 'center', fontSize: 13, color: 'var(--text-muted)' }}>
        Добавьте хотя бы 2 замера, чтобы увидеть график динамики.
      </div>
    );
  }
  const ordered = [...items].reverse().slice(-10);
  const vals = ordered.map((i) => i.valuePrimary);
  const minV = Math.min(...vals) - 2;
  const maxV = Math.max(...vals) + 2;
  const range = Math.max(1, maxV - minV);
  const W = 560;
  const H = 170;
  const padX = 28;
  const padY = 22;

  const points = ordered.map((item, idx) => {
    const x = padX + (idx / Math.max(1, ordered.length - 1)) * (W - padX * 2);
    const y = H - padY - ((item.valuePrimary - minV) / range) * (H - padY * 2);
    return { x, y, item };
  });
  const linePath = points.map((p, i) => `${i === 0 ? 'M' : 'L'} ${p.x.toFixed(1)} ${p.y.toFixed(1)}`).join(' ');
  const areaPath = `${linePath} L ${points[points.length - 1].x.toFixed(1)} ${H - padY} L ${points[0].x.toFixed(1)} ${H - padY} Z`;

  return (
    <svg viewBox={`0 0 ${W} ${H}`} style={{ width: '100%', height: 185, display: 'block' }}>
      <defs>
        <linearGradient id="diaryGrad" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor={color} stopOpacity="0.28" />
          <stop offset="100%" stopColor={color} stopOpacity="0.01" />
        </linearGradient>
      </defs>
      {[0.25, 0.5, 0.75].map((f) => (
        <line key={f} x1={padX} y1={padY + f * (H - padY * 2)} x2={W - padX} y2={padY + f * (H - padY * 2)} stroke="var(--border)" strokeDasharray="4 4" />
      ))}
      <path d={areaPath} fill="url(#diaryGrad)" />
      <path d={linePath} fill="none" stroke={color} strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
      {points.map((p, idx) => (
        <g key={idx}>
          <circle cx={p.x} cy={p.y} r="5.5" fill="#fff" stroke={color} strokeWidth="3" />
          <text x={p.x} y={p.y - 11} textAnchor="middle" fontSize="11" fontWeight="700" fill="var(--text)">
            {p.item.metricType === 'BP'
              ? `${Math.round(p.item.valuePrimary)}/${Math.round(p.item.valueSecondary || 80)}`
              : p.item.valuePrimary}
          </text>
        </g>
      ))}
    </svg>
  );
}

export function HealthDiaryView({ onAskBaymax, onBack, showToast }) {
  const [metrics, setMetrics] = useState([]);
  const [activeType, setActiveType] = useState('BP');
  const [v1, setV1] = useState('120');
  const [v2, setV2] = useState('80');
  const [note, setNote] = useState('');
  const [saving, setSaving] = useState(false);

  const load = () => {
    apiFetch('/diary/metrics').then((d) => setMetrics(d || [])).catch(() => {});
  };
  useEffect(() => { load(); }, []);

  useEffect(() => {
    if (activeType === 'BP') { setV1('120'); setV2('80'); }
    else if (activeType === 'PULSE') { setV1('72'); setV2(''); }
    else if (activeType === 'TEMP') { setV1('36.6'); setV2(''); }
    else if (activeType === 'GLUCOSE') { setV1('5.2'); setV2(''); }
    else if (activeType === 'WEIGHT') { setV1('73.0'); setV2(''); }
  }, [activeType]);

  const currentTab = METRIC_TABS.find((t) => t.id === activeType) || METRIC_TABS[0];
  const filtered = useMemo(() => metrics.filter((m) => m.metricType === activeType), [metrics, activeType]);
  const latest = filtered[0];

  const handleAdd = async (e) => {
    e.preventDefault();
    if (saving) return;
    setSaving(true);
    try {
      const created = await apiFetch('/diary/metrics', {
        method: 'POST',
        body: {
          metricType: activeType,
          valuePrimary: Number(v1),
          valueSecondary: activeType === 'BP' ? Number(v2) : null,
          note: note.trim(),
        },
      });
      setMetrics((prev) => [created, ...prev]);
      setNote('');
      showToast('Замер сохранён', `${currentTab.label}: ${v1}${activeType === 'BP' ? '/' + v2 : ''} ${currentTab.unit}`);
    } catch (err) {
      showToast('Ошибка', err.message);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          {onBack && (
            <button className="btn-secondary btn-sm" onClick={onBack} style={{ padding: '7px 10px' }}>
              <ArrowLeft size={16} />
            </button>
          )}
          <div>
            <h1 style={{ fontSize: 22, fontWeight: 800 }}>Дневник здоровья</h1>
            <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
              Динамика давления, пульса, температуры, сахара и веса с анализом Бэймакса AI
            </div>
          </div>
        </div>
        {latest && (
          <button
            className="btn-primary btn-sm"
            onClick={() =>
              onAskBaymax(
                `Оцени мой показатель из Дневника здоровья: ${currentTab.label} = ${latest.valuePrimary}${latest.metricType === 'BP' ? '/' + latest.valueSecondary : ''} ${latest.unit} (норма ${currentTab.norm}).`
              )
            }
          >
            <Sparkles size={14} /> Оценить с Бэймаксом AI
          </button>
        )}
      </div>

      {/* Metric Type Pills */}
      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
        {METRIC_TABS.map(({ id, label, Icon, color }) => {
          const active = activeType === id;
          return (
            <button
              key={id}
              type="button"
              onClick={() => setActiveType(id)}
              className={active ? 'btn-primary btn-sm' : 'btn-secondary btn-sm'}
              style={{ borderRadius: 999, background: active ? color : undefined }}
            >
              <Icon size={14} /> {label}
            </button>
          );
        })}
      </div>

      {/* SVG Trend Chart Card */}
      <div className="card" style={{ padding: 18 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8, flexWrap: 'wrap', gap: 8 }}>
          <div>
            <div style={{ fontSize: 12.5, fontWeight: 700, color: 'var(--text-muted)' }}>Последний замер · {currentTab.label}</div>
            <div style={{ fontSize: 28, fontWeight: 800, color: currentTab.color }}>
              {latest
                ? `${latest.metricType === 'BP' ? `${Math.round(latest.valuePrimary)}/${Math.round(latest.valueSecondary || 80)}` : latest.valuePrimary} ${latest.unit}`
                : 'Нет данных'}
            </div>
          </div>
          <span className="pill" style={{ background: 'var(--surface-subtle)', color: 'var(--text-secondary)', fontWeight: 700 }}>
            Норма: {currentTab.norm}
          </span>
        </div>
        <TrendChart items={filtered} color={currentTab.color} />
      </div>

      {/* Add Measurement Form */}
      <form className="card" onSubmit={handleAdd} style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
        <div style={{ fontWeight: 700, fontSize: 15 }}>Добавить новый замер ({currentTab.label})</div>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 10 }}>
          <input
            type="number"
            step="0.1"
            className="input"
            value={v1}
            onChange={(e) => setV1(e.target.value)}
            placeholder={activeType === 'BP' ? 'Верхнее (120)' : `Значение (${currentTab.unit})`}
            required
          />
          {activeType === 'BP' && (
            <input
              type="number"
              className="input"
              value={v2}
              onChange={(e) => setV2(e.target.value)}
              placeholder="Нижнее (80)"
              required
            />
          )}
          <input
            className="input"
            value={note}
            onChange={(e) => setNote(e.target.value)}
            placeholder="Комментарий (натощак / после прогулки)"
            maxLength={120}
          />
        </div>
        <button className="btn-primary btn-sm" type="submit" disabled={saving} style={{ alignSelf: 'flex-start' }}>
          <Plus size={14} /> {saving ? 'Сохранение...' : 'Записать показатель'}
        </button>
      </form>

      {/* History */}
      <div className="card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 8 }}>
        <div style={{ fontWeight: 700, fontSize: 15 }}>История измерений ({filtered.length})</div>
        {filtered.map((m) => (
          <div key={m.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '10px 12px', borderRadius: 12, background: 'var(--surface-subtle)' }}>
            <div>
              <div style={{ fontWeight: 700, fontSize: 14 }}>
                {m.metricType === 'BP' ? `${Math.round(m.valuePrimary)}/${Math.round(m.valueSecondary || 80)}` : m.valuePrimary} {m.unit}
              </div>
              <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                {new Date(m.recordedAt).toLocaleString('ru-RU')} {m.note ? `• ${m.note}` : ''}
              </div>
            </div>
            <span
              className="pill"
              style={{
                background: m.status === 'NORMAL' ? 'var(--success-soft)' : m.status === 'ELEVATED' ? 'var(--danger-soft)' : 'var(--warn-soft)',
                color: m.status === 'NORMAL' ? 'var(--success)' : m.status === 'ELEVATED' ? 'var(--danger)' : 'var(--warn)',
                fontWeight: 700,
              }}
            >
              {m.status === 'NORMAL' ? 'Норма' : m.status === 'ELEVATED' ? 'Повышен' : 'Понижен'}
            </span>
          </div>
        ))}
      </div>
    </div>
  );
}
