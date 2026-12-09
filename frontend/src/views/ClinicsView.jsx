import React, { useEffect, useState } from 'react';
import {
  Building2,
  MapPin,
  Star,
  Clock,
  Phone,
  ShieldCheck,
  Wallet,
  Heart,
  Stethoscope,
  ArrowLeft,
  Info,
  CheckCircle2,
} from 'lucide-react';
import { apiFetch } from '../lib/api';
import { Avatar } from '../components/Avatar';
import { getSpecialtyLabel } from '../lib/i18n';

export function ClinicsView({
  city,
  mode = 'PAID', // 'PAID' | 'FREE_OSMS' | 'OSMS_INFO'
  user,
  lang,
  favorites = [],
  onToggleFavorite,
  onBookDoctor,
  onOpenLabs,
  onBack,
  onRequireAuth,
}) {
  const [clinics, setClinics] = useState([]);
  const [doctors, setDoctors] = useState([]);
  const [loading, setLoading] = useState(true);
  const [selectedClinic, setSelectedClinic] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    setLoading(true);
    setError('');
    setSelectedClinic(null);
    const typeParam = mode === 'FREE_OSMS' ? '&type=FREE_OSMS' : mode === 'PAID' ? '&type=PAID' : '';
    Promise.all([
      apiFetch(`/clinics?city=${encodeURIComponent(city)}${typeParam}`),
      apiFetch(`/doctors?city=${encodeURIComponent(city)}`),
    ])
      .then(([cl, docs]) => {
        setClinics(cl || []);
        setDoctors(docs || []);
      })
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false));
  }, [city, mode]);

  const isFavClinic = (id) => favorites.some((f) => f.itemType === 'CLINIC' && f.itemId === id);

  if (mode === 'OSMS_INFO') {
    return (
      <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          {onBack && (
            <button className="btn-secondary btn-sm" onClick={onBack} style={{ padding: '7px 10px' }}>
              <ArrowLeft size={16} />
            </button>
          )}
          <div>
            <h1 style={{ fontSize: 22, fontWeight: 800 }}>Пакет ГОБМП / ОСМС</h1>
            <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>Статус медицинского страхования и правила прикрепления</div>
          </div>
        </div>

        <div className="card" style={{ padding: 20, borderColor: 'var(--accent)', background: 'linear-gradient(135deg, var(--surface) 0%, var(--accent-soft) 100%)' }}>
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
              <div style={{ width: 48, height: 48, borderRadius: 14, background: 'var(--accent)', color: '#fff', display: 'grid', placeItems: 'center' }}>
                <ShieldCheck size={24} />
              </div>
              <div>
                <div style={{ fontSize: 12, fontWeight: 700, color: 'var(--accent)', textTransform: 'uppercase' }}>Статус ОСМС</div>
                <div style={{ fontSize: 20, fontWeight: 800 }}>ЗАСТРАХОВАН</div>
                <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
                  ИИН: {user?.iin || '980514350128'} • г. {city}
                </div>
              </div>
            </div>
            <span className="pill" style={{ background: 'var(--success-soft)', color: 'var(--success)', fontWeight: 700 }}>
              <CheckCircle2 size={14} /> Активен до 31.12.2026
            </span>
          </div>
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))', gap: 14 }}>
          <div className="card" style={{ padding: 18 }}>
            <div style={{ fontWeight: 700, fontSize: 16, marginBottom: 8, color: 'var(--accent)' }}>Пакет ГОБМП (Гарантированный объём)</div>
            <div style={{ fontSize: 13.5, color: 'var(--text-secondary)', lineHeight: 1.6 }}>
              • Скорая медицинская помощь (103) и санитарная авиация<br />
              • Приём участкового терапевта и педиатра по прикреплению ИИН<br />
              • Профилактические прививки и базовые анализы (ОАК, ОАМ, флюорография)<br />
              • Лечение социально значимых заболеваний
            </div>
          </div>

          <div className="card" style={{ padding: 18 }}>
            <div style={{ fontWeight: 700, fontSize: 16, marginBottom: 8, color: 'var(--accent-blue)' }}>Пакет ОСМС (Страховой пакет)</div>
            <div style={{ fontSize: 13.5, color: 'var(--text-secondary)', lineHeight: 1.6 }}>
              • Консультации узких специалистов по направлению участкового врача<br />
              • Дорогостоящая диагностика (КТ, МРТ, УЗИ, гормоны) по направлению<br />
              • Плановая госпитализация и медицинская реабилитация<br />
              • Льготные рецепты (проверка QR в Sana)
            </div>
          </div>
        </div>

        <div className="card" style={{ padding: 18 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 700, marginBottom: 8 }}>
            <Info size={18} color="var(--accent)" /> Правила прикрепления к поликлинике
          </div>
          <p style={{ fontSize: 13.5, color: 'var(--text-secondary)', lineHeight: 1.6, margin: 0 }}>
            Для бесплатного обслуживания по ГОБМП/ОСМС требуется прикрепление к одной государственной поликлинике по вашему ИИН (не чаще 1 раза в год или при смене места жительства).
            Если вам нужен срочный приём узкого специалиста <b>без направлений, очередей и прикрепления</b> — выберите раздел <b>«Платные клиники»</b> и оплатите визит с Кошелька Sana с защитой от приписок.
          </p>
        </div>
      </div>
    );
  }

  const title = mode === 'FREE_OSMS' ? `Моя поликлиника (г. ${city})` : `Платные клиники — ${city}`;
  const subtitle =
    mode === 'FREE_OSMS'
      ? 'Бесплатное обслуживание по прикреплению ИИН и пакету ГОБМП / ОСМС'
      : 'Приём без справок, направлений и прикрепления · Оплата с Кошелька Sana';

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
            <h1 style={{ fontSize: 22, fontWeight: 800 }}>{title}</h1>
            <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>{subtitle}</div>
          </div>
        </div>
        <span className="pill" style={{ background: 'var(--accent-soft)', color: 'var(--accent)', fontWeight: 700 }}>
          <MapPin size={13} /> {city}
        </span>
      </div>

      {error && (
        <div className="card" style={{ padding: 14, borderColor: 'var(--danger)', color: 'var(--danger)', fontSize: 13.5 }}>
          {error}
        </div>
      )}

      {loading ? (
        <div className="card" style={{ padding: 28, textAlign: 'center', color: 'var(--text-muted)' }}>
          Загрузка клиник города {city}...
        </div>
      ) : clinics.length === 0 ? (
        <div className="card" style={{ padding: 28, textAlign: 'center', color: 'var(--text-muted)' }}>
          В городе {city} клиники выбранного типа пока не найдены.
        </div>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(310px, 1fr))', gap: 14 }}>
          {clinics.map((c) => {
            const isPaid = c.type === 'PAID';
            const fav = isFavClinic(c.id);
            const clinicDoctors = doctors.filter((d) => d.clinicId === c.id);
            const expanded = selectedClinic?.id === c.id;
            return (
              <div key={c.id} className="card" style={{ padding: 18, display: 'flex', flexDirection: 'column', gap: 10 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 8 }}>
                  <div style={{ display: 'flex', gap: 10, alignItems: 'center', minWidth: 0 }}>
                    <div style={{ width: 42, height: 42, borderRadius: 12, background: isPaid ? 'var(--accent-soft)' : 'var(--blue-soft)', color: isPaid ? 'var(--accent)' : 'var(--accent-blue)', display: 'grid', placeItems: 'center', flexShrink: 0 }}>
                      <Building2 size={20} />
                    </div>
                    <div style={{ minWidth: 0 }}>
                      <div style={{ fontWeight: 700, fontSize: 15, lineHeight: 1.25 }}>{c.name}</div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginTop: 3, fontSize: 12.5, color: 'var(--text-muted)' }}>
                        <Star size={13} fill="#F59E0B" color="#F59E0B" />
                        <b style={{ color: 'var(--text)' }}>{c.rating.toFixed(1)}</b>
                        <span>• {c.city}</span>
                      </div>
                    </div>
                  </div>
                  <button
                    className="btn-secondary btn-sm"
                    title="В избранное"
                    onClick={() => {
                      if (!user) return onRequireAuth();
                      onToggleFavorite('CLINIC', c.id, c.name, `${c.city} • ${c.address}`);
                    }}
                    style={{ padding: 7, borderRadius: 10, color: fav ? 'var(--danger)' : 'var(--text-muted)' }}
                  >
                    <Heart size={15} fill={fav ? 'currentColor' : 'none'} />
                  </button>
                </div>

                {/* Clear Paid vs OSMS badge */}
                <div
                  style={{
                    fontSize: 12,
                    fontWeight: 600,
                    padding: '6px 10px',
                    borderRadius: 10,
                    background: isPaid ? 'var(--success-soft)' : 'var(--warn-soft)',
                    color: isPaid ? 'var(--success)' : 'var(--warn)',
                    display: 'inline-flex',
                    alignItems: 'center',
                    gap: 6,
                    width: 'fit-content',
                  }}
                >
                  {isPaid ? <Wallet size={13} /> : <ShieldCheck size={13} />}
                  {isPaid ? 'Без справок и прикрепления · Оплата с Кошелька' : 'Требуется прикрепление по ИИН / статус ОСМС'}
                </div>

                <div style={{ fontSize: 13, color: 'var(--text-secondary)', lineHeight: 1.5 }}>{c.description}</div>

                <div style={{ display: 'flex', flexDirection: 'column', gap: 4, fontSize: 12.5, color: 'var(--text-muted)' }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}><MapPin size={13} /> {c.address}</div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}><Clock size={13} /> {c.workingHours}</div>
                  {c.phone && <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}><Phone size={13} /> {c.phone}</div>}
                </div>

                <div style={{ display: 'flex', gap: 8, marginTop: 'auto', paddingTop: 6 }}>
                  <button
                    className="btn-primary btn-sm"
                    style={{ flex: 1 }}
                    onClick={() => setSelectedClinic(expanded ? null : c)}
                  >
                    <Stethoscope size={14} /> {expanded ? 'Скрыть врачей' : `Врачи (${clinicDoctors.length || doctors.length})`}
                  </button>
                  {c.labAvailable && (
                    <button className="btn-secondary btn-sm" onClick={() => onOpenLabs(c)}>
                      Анализы
                    </button>
                  )}
                </div>

                {expanded && (
                  <div style={{ marginTop: 8, paddingTop: 10, borderTop: '1px solid var(--border)', display: 'flex', flexDirection: 'column', gap: 8 }}>
                    {(clinicDoctors.length ? clinicDoctors : doctors.slice(0, 3)).map((doc) => (
                      <div key={doc.id} style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8, padding: 10, borderRadius: 12, background: 'var(--surface-subtle)' }}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: 9, minWidth: 0 }}>
                          <Avatar src={doc.avatarUrl} name={doc.fullName} size={36} />
                          <div style={{ minWidth: 0 }}>
                            <div style={{ fontWeight: 700, fontSize: 13, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{doc.fullName}</div>
                            <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                              {getSpecialtyLabel(doc, lang)} • {isPaid ? `${doc.consultationFee.toLocaleString()} ₸` : 'По ОСМС (0 ₸)'}
                            </div>
                          </div>
                        </div>
                        <button
                          className="btn-primary btn-sm"
                          style={{ padding: '6px 10px', fontSize: 12 }}
                          onClick={() => {
                            if (!user) return onRequireAuth();
                            onBookDoctor(doc);
                          }}
                        >
                          Записаться
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
