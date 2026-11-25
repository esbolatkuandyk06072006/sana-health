import React, { useMemo, useState } from 'react';
import { Search, Star, CalendarClock, Building2 } from 'lucide-react';
import { getSpecialtyLabel, getBioLabel } from '../lib/i18n';
import { Avatar } from '../components/Avatar';

const SPECIALTIES = [
  { key: 'ALL', ru: 'Все', kk: 'Барлығы', en: 'All' },
  { key: 'Therapist', ru: 'Терапевт', kk: 'Терапевт', en: 'Therapist' },
  { key: 'ENT', ru: 'ЛОР', kk: 'ЛОР', en: 'ENT' },
  { key: 'Cardiologist', ru: 'Кардиолог', kk: 'Кардиолог', en: 'Cardiologist' },
  { key: 'Neurologist', ru: 'Невролог', kk: 'Невролог', en: 'Neurologist' },
  { key: 'Dermatologist', ru: 'Дерматолог', kk: 'Дерматолог', en: 'Dermatologist' },
  { key: 'Gastroenterologist', ru: 'Гастроэнтеролог', kk: 'Гастроэнтеролог', en: 'Gastro' },
  { key: 'Ophthalmologist', ru: 'Офтальмолог', kk: 'Офтальмолог', en: 'Eye' },
  { key: 'Endocrinologist', ru: 'Эндокринолог', kk: 'Эндокринолог', en: 'Endocrine' },
  { key: 'Pediatrician', ru: 'Педиатр', kk: 'Педиатр', en: 'Pediatrics' },
];

export function DoctorsView({ t, lang, doctors, initialQuery = '', onSelectDoctor }) {
  const [query, setQuery] = useState(initialQuery);
  const [specialty, setSpecialty] = useState('ALL');

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return (doctors || []).filter((d) => {
      const matchSpec = specialty === 'ALL' || d.specialty.toLowerCase() === specialty.toLowerCase();
      if (!matchSpec) return false;
      if (!q) return true;
      return (
        d.fullName.toLowerCase().includes(q) ||
        d.specialty.toLowerCase().includes(q) ||
        (d.specialtyRu || '').toLowerCase().includes(q) ||
        (d.specialtyKk || '').toLowerCase().includes(q) ||
        (d.bioRu || '').toLowerCase().includes(q)
      );
    });
  }, [doctors, query, specialty]);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
        <h2 style={{ fontSize: 20, fontWeight: 800 }}>{t.navDoctors}</h2>
        <span className="pill pill-muted">{filtered.length} спец.</span>
      </div>

      <div style={{ position: 'relative' }}>
        <Search size={17} style={{ position: 'absolute', left: 14, top: '50%', transform: 'translateY(-50%)', color: 'var(--text-muted)' }} />
        <input
          className="input"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder={t.searchPlaceholder}
          style={{ paddingLeft: 40, background: 'var(--surface)', height: 44 }}
        />
      </div>

      <div className="scroll-chips">
        {SPECIALTIES.map((sp) => {
          const active = specialty === sp.key;
          return (
            <button
              key={sp.key}
              onClick={() => setSpecialty(sp.key)}
              style={{
                padding: '7px 14px',
                borderRadius: 999,
                fontSize: 13,
                fontWeight: 600,
                background: active ? 'var(--accent)' : 'var(--surface)',
                color: active ? '#fff' : 'var(--text-secondary)',
                border: active ? '1px solid var(--accent)' : '1px solid var(--border)',
                whiteSpace: 'nowrap',
              }}
            >
              {sp[lang] || sp.ru}
            </button>
          );
        })}
      </div>

      <div className="grid-2">
        {filtered.map((doc) => (
          <div key={doc.id} className="card card-hover" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 12 }}>
            <div style={{ display: 'flex', gap: 12, alignItems: 'flex-start' }}>
              <Avatar src={doc.avatarUrl} name={doc.fullName} size={56} />
              <div style={{ flex: 1, minWidth: 0 }}>
                <div style={{ fontWeight: 700, fontSize: 15.5 }}>{doc.fullName}</div>
                <div style={{ color: 'var(--accent)', fontWeight: 600, fontSize: 13 }}>
                  {getSpecialtyLabel(doc, lang)}
                </div>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, marginTop: 4, fontSize: 12, color: 'var(--text-muted)' }}>
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: 3, color: 'var(--text)', fontWeight: 600 }}>
                    <Star size={12} fill="#F59E0B" color="#F59E0B" /> {doc.rating.toFixed(1)} ({doc.reviewCount})
                  </span>
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: 3 }}>
                    <Building2 size={12} /> {t.room} {doc.roomNumber}
                  </span>
                  <span>{doc.experienceYears} {t.expYears}</span>
                </div>
              </div>
            </div>

            <p style={{ margin: 0, fontSize: 13, color: 'var(--text-secondary)', lineHeight: 1.45 }}>
              {getBioLabel(doc, lang)}
            </p>

            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', paddingTop: 10, borderTop: '1px solid var(--border)', marginTop: 'auto' }}>
              <div>
                <div style={{ fontSize: 12, color: 'var(--text-muted)', display: 'flex', alignItems: 'center', gap: 4 }}>
                  <CalendarClock size={12} /> {doc.nextAvailableDate} • {doc.nextAvailableTime}
                </div>
                <div style={{ fontWeight: 700, fontSize: 14, marginTop: 2 }}>
                  {doc.consultationFee.toLocaleString()} ₸
                </div>
              </div>
              <button className="btn btn-primary btn-sm" onClick={() => onSelectDoctor(doc)}>
                {t.bookBtn}
              </button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
