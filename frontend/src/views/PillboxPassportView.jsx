import React, { useEffect, useState } from 'react';
import { Pill, CheckCircle2, Circle, Plus, Trash2, ShieldCheck, FileCheck2, Syringe, QrCode, ArrowLeft } from 'lucide-react';
import { apiFetch } from '../lib/api';

export function PillboxPassportView({ initialTab = 'pillbox', onOpenVerify, onBack, showToast }) {
  const [subTab, setSubTab] = useState(initialTab);
  const [meds, setMeds] = useState([]);
  const [passport, setPassport] = useState(null);
  const [medName, setMedName] = useState('');
  const [dosage, setDosage] = useState('');
  const [timeOfDay, setTimeOfDay] = useState('MORNING');
  const [scheduledTime, setScheduledTime] = useState('09:00');

  useEffect(() => { setSubTab(initialTab); }, [initialTab]);

  useEffect(() => {
    apiFetch('/pillbox').then((d) => setMeds(d || [])).catch(() => {});
    apiFetch('/passport').then(setPassport).catch(() => {});
  }, []);

  const takenCount = meds.filter((m) => m.takenToday).length;
  const progress = meds.length ? Math.round((takenCount / meds.length) * 100) : 0;

  const handleToggle = async (id) => {
    const updated = await apiFetch(`/pillbox/${id}/toggle`, { method: 'PATCH' });
    setMeds((prev) => prev.map((m) => (m.id === id ? updated : m)));
  };

  const handleAddMed = async (e) => {
    e.preventDefault();
    if (!medName.trim()) return;
    const created = await apiFetch('/pillbox', {
      method: 'POST',
      body: { medicationName: medName.trim(), dosage: dosage.trim() || '1 таблетка', timeOfDay, scheduledTime },
    });
    setMeds((prev) => [...prev, created]);
    setMedName('');
    setDosage('');
    showToast('Добавлено в Таблетницу', `${created.medicationName} (${created.scheduledTime})`);
  };

  const handleDeleteMed = async (id) => {
    await apiFetch(`/pillbox/${id}`, { method: 'DELETE' });
    setMeds((prev) => prev.filter((m) => m.id !== id));
  };

  return (
    <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
        {onBack && (
          <button className="btn-secondary btn-sm" onClick={onBack} style={{ padding: '7px 10px' }}>
            <ArrowLeft size={16} />
          </button>
        )}
        <div>
          <h1 style={{ fontSize: 22, fontWeight: 800 }}>Таблетница и Паспорт здоровья</h1>
          <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
            Контроль приёма лекарств, прививки и электронные больничные (eDensaulyq)
          </div>
        </div>
      </div>

      <div className="segmented-tabs">
        <button className={`segmented-tab ${subTab === 'pillbox' ? 'active' : ''}`} onClick={() => setSubTab('pillbox')}>
          <Pill size={15} /> Таблетница ({takenCount}/{meds.length})
        </button>
        <button className={`segmented-tab ${subTab === 'passport' ? 'active' : ''}`} onClick={() => setSubTab('passport')}>
          <ShieldCheck size={15} /> Паспорт здоровья (Прививки и ЭЛН)
        </button>
      </div>

      {subTab === 'pillbox' ? (
        <>
          {/* Daily Progress Banner */}
          <div className="card" style={{ padding: 18, background: 'linear-gradient(135deg, var(--surface) 0%, var(--accent-soft) 100%)', borderColor: 'var(--accent)' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
              <span style={{ fontWeight: 800, fontSize: 16 }}>Прогресс приёма на сегодня</span>
              <span style={{ fontWeight: 800, fontSize: 20, color: 'var(--accent)' }}>{progress}%</span>
            </div>
            <div style={{ height: 10, borderRadius: 999, background: 'var(--border)', overflow: 'hidden' }}>
              <div style={{ width: `${progress}%`, height: '100%', background: 'var(--accent)', transition: 'width 0.3s ease' }} />
            </div>
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {meds.map((m) => (
              <div key={m.id} className="card" style={{ padding: 14, display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12 }}>
                <button
                  type="button"
                  onClick={() => handleToggle(m.id)}
                  style={{ display: 'flex', alignItems: 'center', gap: 12, background: 'none', border: 'none', cursor: 'pointer', flex: 1, textAlign: 'left', padding: 0 }}
                >
                  {m.takenToday ? <CheckCircle2 size={24} color="var(--success)" /> : <Circle size={24} color="var(--text-muted)" />}
                  <div>
                    <div style={{ fontWeight: 700, fontSize: 15, color: 'var(--text)', textDecoration: m.takenToday ? 'line-through' : 'none', opacity: m.takenToday ? 0.65 : 1 }}>
                      {m.medicationName}
                    </div>
                    <div style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>
                      ⏰ {m.scheduledTime} • {m.dosage}
                    </div>
                  </div>
                </button>
                <button className="btn-secondary btn-sm" onClick={() => handleDeleteMed(m.id)} style={{ padding: 7, color: 'var(--danger)' }}>
                  <Trash2 size={14} />
                </button>
              </div>
            ))}
          </div>

          <form className="card" onSubmit={handleAddMed} style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
            <div style={{ fontWeight: 700, fontSize: 15 }}>Добавить препарат в расписание</div>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 10 }}>
              <input className="input" value={medName} onChange={(e) => setMedName(e.target.value)} placeholder="Название (Омега-3)" required />
              <input className="input" value={dosage} onChange={(e) => setDosage(e.target.value)} placeholder="Дозировка (1 капс.)" />
              <input className="input" type="time" value={scheduledTime} onChange={(e) => setScheduledTime(e.target.value)} />
            </div>
            <button className="btn-primary btn-sm" type="submit" style={{ alignSelf: 'flex-start' }}>
              <Plus size={14} /> Добавить напоминание
            </button>
          </form>
        </>
      ) : (
        passport && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            <div className="card" style={{ padding: 18, display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 12 }}>
              <div><div className="field-label">Статус ОСМС</div><b style={{ color: 'var(--success)' }}>{passport.osmsStatus}</b></div>
              <div><div className="field-label">Прикрепление</div><b>{passport.attachedClinic}</b></div>
              <div><div className="field-label">Диспансерный учёт</div><b>{passport.dispensaryStatus}</b></div>
              <div><div className="field-label">Статус донорства</div><b>{passport.donorStatus}</b></div>
            </div>

            <div className="card" style={{ padding: 18 }}>
              <div style={{ fontWeight: 800, fontSize: 16, marginBottom: 12, display: 'flex', alignItems: 'center', gap: 8 }}>
                <Syringe size={18} color="var(--accent)" /> Паспорт вакцинации (Прививки)
              </div>
              <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                {passport.vaccinations.map((v, idx) => (
                  <div key={idx} style={{ padding: 12, borderRadius: 12, background: 'var(--surface-subtle)', display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 8 }}>
                    <div>
                      <div style={{ fontWeight: 700, fontSize: 14 }}>{v.vaccineName}</div>
                      <div style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>Защита: {v.disease} • Серия: {v.batchNumber}</div>
                    </div>
                    <div style={{ textAlign: 'right', fontSize: 12.5 }}>
                      <b>{v.date}</b>
                      <div style={{ color: 'var(--text-muted)' }}>{v.clinic}</div>
                    </div>
                  </div>
                ))}
              </div>
            </div>

            <div className="card" style={{ padding: 18 }}>
              <div style={{ fontWeight: 800, fontSize: 16, marginBottom: 12, display: 'flex', alignItems: 'center', gap: 8 }}>
                <FileCheck2 size={18} color="var(--accent)" /> Электронные больничные листы (ЭЛН)
              </div>
              {passport.sickLeaves.map((s, idx) => (
                <div key={idx} style={{ padding: 14, borderRadius: 12, background: 'var(--surface-subtle)', display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
                  <div>
                    <div style={{ fontWeight: 700, fontSize: 14.5 }}>{s.number} · {s.diagnosis}</div>
                    <div style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>{s.period} • Врач: {s.doctorName}</div>
                  </div>
                  <button className="btn-secondary btn-sm" onClick={() => onOpenVerify && onOpenVerify(s.verificationCode)}>
                    <QrCode size={14} /> Проверить QR
                  </button>
                </div>
              ))}
            </div>
          </div>
        )
      )}
    </div>
  );
}
