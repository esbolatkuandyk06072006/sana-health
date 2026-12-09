import React, { useEffect, useState } from 'react';
import { Pill, Search, MapPin, ShieldAlert, CheckCircle2, Sparkles, ArrowLeft } from 'lucide-react';
import { apiFetch } from '../lib/api';

export function PharmacyView({ city, user, onBack, onAskBaymax, showToast }) {
  const [query, setQuery] = useState('');
  const [offers, setOffers] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    apiFetch(`/pharmacy/search?city=${encodeURIComponent(city)}&q=${encodeURIComponent(query)}`)
      .then((d) => setOffers(d || []))
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [city, query]);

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
            <h1 style={{ fontSize: 22, fontWeight: 800 }}>Аптека и поиск лекарств</h1>
            <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
              Цены в аптеках г. {city} (Europharma, Биосфера, Садыхан) + проверка Allergy Guard
            </div>
          </div>
        </div>
        <span className="pill" style={{ background: 'var(--accent-soft)', color: 'var(--accent)', fontWeight: 700 }}>
          <MapPin size={13} /> {city}
        </span>
      </div>

      <div style={{ position: 'relative' }}>
        <Search size={17} style={{ position: 'absolute', left: 14, top: '50%', transform: 'translateY(-50%)', color: 'var(--text-muted)' }} />
        <input
          className="input"
          style={{ paddingLeft: 40, paddingTop: 12, paddingBottom: 12 }}
          placeholder="Поиск лекарства: Амоксиклав, Азитромицин, Витамин D, Аспирин, Парацетамол..."
          value={query}
          onChange={(e) => setQuery(e.target.value)}
        />
      </div>

      {loading ? (
        <div className="card" style={{ padding: 28, textAlign: 'center', color: 'var(--text-muted)' }}>Поиск по аптекам {city}...</div>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))', gap: 14 }}>
          {offers.map((item) => (
            <div
              key={item.id}
              className="card"
              style={{
                padding: 16,
                display: 'flex',
                flexDirection: 'column',
                gap: 9,
                borderColor: item.allergyDanger ? 'var(--danger)' : undefined,
                background: item.allergyDanger ? 'linear-gradient(180deg, var(--danger-soft) 0%, var(--surface) 45%)' : undefined,
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 8 }}>
                <div>
                  <span className="pill" style={{ fontSize: 11, background: 'var(--surface-subtle)', color: 'var(--accent)', fontWeight: 700, marginBottom: 5 }}>
                    {item.category}
                  </span>
                  <div style={{ fontWeight: 800, fontSize: 15 }}>{item.medicineName}</div>
                  <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>Действующее вещество: {item.activeIngredient}</div>
                </div>
                <div style={{ fontWeight: 800, fontSize: 17, color: 'var(--accent)', whiteSpace: 'nowrap' }}>
                  {item.price.toLocaleString()} ₸
                </div>
              </div>

              {item.allergyDanger ? (
                <div style={{ padding: '9px 11px', borderRadius: 10, background: 'var(--danger-soft)', color: 'var(--danger)', fontSize: 12.5, fontWeight: 700, lineHeight: 1.4 }}>
                  <ShieldAlert size={14} style={{ verticalAlign: 'middle', marginRight: 5 }} />
                  {item.allergyWarning}
                  {item.safeAlternative && (
                    <div style={{ fontWeight: 600, color: 'var(--text)', marginTop: 4 }}>
                      Безопасный аналог: <b>{item.safeAlternative}</b>
                    </div>
                  )}
                </div>
              ) : (
                <div style={{ fontSize: 12, color: 'var(--success)', fontWeight: 600, display: 'inline-flex', alignItems: 'center', gap: 5 }}>
                  <CheckCircle2 size={13} /> {user ? 'Allergy Guard: конфликтов с медкартой не найдено' : 'В наличии в аптеке'}
                </div>
              )}

              <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
                <b>{item.pharmacyName}</b> · {item.address}
              </div>

              <div style={{ display: 'flex', gap: 8, marginTop: 'auto' }}>
                {item.allergyDanger ? (
                  <button
                    className="btn-primary btn-sm"
                    style={{ width: '100%' }}
                    onClick={() => setQuery(item.safeAlternative ? item.safeAlternative.split(' ')[0] : 'Парацетамол')}
                  >
                    <Sparkles size={14} /> Показать безопасный аналог
                  </button>
                ) : (
                  <>
                    <button
                      className="btn-primary btn-sm"
                      style={{ flex: 1 }}
                      onClick={() => showToast('Лекарство забронировано!', `${item.medicineName} ждёт вас в ${item.pharmacyName} 24 часа.`)}
                    >
                      <Pill size={14} /> Забронировать
                    </button>
                    <button
                      className="btn-secondary btn-sm"
                      onClick={() => onAskBaymax(`Расскажи про препарат ${item.medicineName} (${item.activeIngredient}): совместим ли он с моей медкартой?`)}
                    >
                      <Sparkles size={14} />
                    </button>
                  </>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
