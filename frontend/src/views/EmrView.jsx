import React, { useEffect, useState } from 'react';
import {
  ShieldAlert,
  Droplets,
  Plus,
  Trash2,
  FileDown,
  QrCode,
  FlaskConical,
  Calendar,
  HeartPulse,
  Check,
} from 'lucide-react';
import { QRCodeSVG } from 'qrcode.react';
import { apiFetch, getPdfDownloadUrl } from '../lib/api';

export function EmrView({ t, user, appointments, onOpenVerify, onNotify, onRequireAuth }) {
  const [emr, setEmr] = useState(null);
  const [prescriptions, setPrescriptions] = useState([]);
  const [tab, setTab] = useState('overview');
  const [addingAllergy, setAddingAllergy] = useState(false);
  const [allergyForm, setAllergyForm] = useState({ substance: '', activeIngredient: '', severity: 'HIGH', reaction: '' });
  const [editingVitals, setEditingVitals] = useState(false);
  const [vitalsForm, setVitalsForm] = useState({ bloodType: '', heightCm: '', weightKg: '', chronicConditions: '', emergencyContact: '' });
  const [qrModalRx, setQrModalRx] = useState(null);

  const loadData = async () => {
    if (!user) return;
    const [mrData, rxData] = await Promise.all([
      apiFetch('/emr/me'),
      apiFetch('/prescriptions/my'),
    ]);
    setEmr(mrData);
    setPrescriptions(rxData || []);
    setVitalsForm({
      bloodType: mrData.bloodType || '',
      heightCm: mrData.heightCm || '',
      weightKg: mrData.weightKg || '',
      chronicConditions: mrData.chronicConditions || '',
      emergencyContact: mrData.emergencyContact || '',
    });
  };

  useEffect(() => {
    loadData().catch(() => {});
  }, [user]);

  if (!user) {
    return (
      <div className="card" style={{ padding: 28, textAlign: 'center' }}>
        <HeartPulse size={34} color="var(--accent)" style={{ marginBottom: 10 }} />
        <h3 style={{ fontSize: 18 }}>Электронная медкарта Sana</h3>
        <p style={{ color: 'var(--text-muted)', fontSize: 14 }}>Войдите в аккаунт, чтобы просматривать карту, аллергии и QR-рецепты.</p>
        <button className="btn btn-primary" onClick={onRequireAuth}>Войти</button>
      </div>
    );
  }

  const handleAddAllergy = async (e) => {
    e.preventDefault();
    try {
      await apiFetch('/emr/me/allergies', { method: 'POST', body: allergyForm });
      setAllergyForm({ substance: '', activeIngredient: '', severity: 'HIGH', reaction: '' });
      setAddingAllergy(false);
      await loadData();
      onNotify('Allergy Guard обновлён', 'Новая аллергия защищена в вашей медкарте.');
    } catch (err) {
      onNotify('Ошибка', err.message);
    }
  };

  const handleDeleteAllergy = async (id) => {
    await apiFetch(`/emr/me/allergies/${id}`, { method: 'DELETE' });
    await loadData();
  };

  const handleSaveVitals = async (e) => {
    e.preventDefault();
    await apiFetch('/emr/me', {
      method: 'PUT',
      body: {
        bloodType: vitalsForm.bloodType,
        heightCm: vitalsForm.heightCm ? Number(vitalsForm.heightCm) : null,
        weightKg: vitalsForm.weightKg ? Number(vitalsForm.weightKg) : null,
        chronicConditions: vitalsForm.chronicConditions,
        emergencyContact: vitalsForm.emergencyContact,
      },
    });
    setEditingVitals(false);
    await loadData();
    onNotify('Медкарта обновлена', 'Изменения успешно сохранены в базе данных.');
  };

  const tabs = [
    { id: 'overview', label: 'Обзор и аллергии' },
    { id: 'rx', label: `Рецепты и QR (${prescriptions.length})` },
    { id: 'labs', label: `Анализы (${emr?.labResults?.length || 0})` },
    { id: 'visits', label: `Визиты (${appointments?.length || 0})` },
  ];

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10 }}>
        <div>
          <h2 style={{ fontSize: 20, fontWeight: 800 }}>{t.emrTitle}</h2>
          <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>{user.fullName} • {user.email}</div>
        </div>
        <span className="pill pill-teal"><ShieldAlert size={13} /> Allergy Guard Active</span>
      </div>

      {/* Sub-tabs */}
      <div className="scroll-chips">
        {tabs.map((tb) => (
          <button
            key={tb.id}
            onClick={() => setTab(tb.id)}
            style={{
              padding: '8px 14px',
              borderRadius: 12,
              fontSize: 13,
              fontWeight: 600,
              background: tab === tb.id ? 'var(--accent)' : 'var(--surface)',
              color: tab === tb.id ? '#fff' : 'var(--text-secondary)',
              border: tab === tb.id ? '1px solid var(--accent)' : '1px solid var(--border)',
              whiteSpace: 'nowrap',
            }}
          >
            {tb.label}
          </button>
        ))}
      </div>

      {tab === 'overview' && emr && (
        <>
          {/* Vitals Strip */}
          <div className="grid-3">
            <div className="card" style={{ padding: 15 }}>
              <div style={{ fontSize: 12, color: 'var(--text-muted)', display: 'flex', alignItems: 'center', gap: 5 }}>
                <Droplets size={13} color="var(--danger)" /> {t.bloodType}
              </div>
              <div style={{ fontSize: 20, fontWeight: 800, marginTop: 6 }}>{emr.bloodType || '—'}</div>
            </div>
            <div className="card" style={{ padding: 15 }}>
              <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>Рост / Вес</div>
              <div style={{ fontSize: 20, fontWeight: 800, marginTop: 6 }}>
                {emr.heightCm || '—'} см • {emr.weightKg || '—'} кг
              </div>
            </div>
            <div className="card" style={{ padding: 15 }}>
              <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>Защищённых аллергий</div>
              <div style={{ fontSize: 20, fontWeight: 800, marginTop: 6, color: emr.allergies?.length ? 'var(--danger)' : 'var(--success)' }}>
                {emr.allergies?.length || 0}
              </div>
            </div>
          </div>

          {/* Allergies Card */}
          <div className="card" style={{ padding: 18 }}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 12 }}>
              <div style={{ fontWeight: 700, fontSize: 15.5, display: 'flex', alignItems: 'center', gap: 8 }}>
                <ShieldAlert size={17} color="var(--danger)" /> {t.allergies}
              </div>
              <button className="btn btn-secondary btn-sm" onClick={() => setAddingAllergy(!addingAllergy)}>
                <Plus size={14} /> Добавить
              </button>
            </div>

            {addingAllergy && (
              <form onSubmit={handleAddAllergy} style={{ display: 'flex', flexDirection: 'column', gap: 10, padding: 14, borderRadius: 14, background: 'var(--surface-subtle)', marginBottom: 14 }}>
                <div className="grid-2">
                  <input className="input" required placeholder="Препарат / вещество (напр. Лидокаин)" value={allergyForm.substance} onChange={(e) => setAllergyForm({ ...allergyForm, substance: e.target.value })} />
                  <input className="input" required placeholder="Действующее вещество (Lidocaine)" value={allergyForm.activeIngredient} onChange={(e) => setAllergyForm({ ...allergyForm, activeIngredient: e.target.value })} />
                </div>
                <div className="grid-2">
                  <select className="select" value={allergyForm.severity} onChange={(e) => setAllergyForm({ ...allergyForm, severity: e.target.value })}>
                    <option value="HIGH">HIGH — Высокий риск</option>
                    <option value="MODERATE">MODERATE — Средний риск</option>
                    <option value="LOW">LOW — Лёгкая реакция</option>
                  </select>
                  <input className="input" placeholder="Реакция (сыпь, отёк...)" value={allergyForm.reaction} onChange={(e) => setAllergyForm({ ...allergyForm, reaction: e.target.value })} />
                </div>
                <button type="submit" className="btn btn-primary btn-sm" style={{ alignSelf: 'flex-start' }}>
                  <Check size={14} /> Сохранить аллергию
                </button>
              </form>
            )}

            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              {(emr.allergies || []).map((al) => (
                <div
                  key={al.id}
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    gap: 12,
                    padding: 13,
                    borderRadius: 14,
                    background: 'var(--danger-soft)',
                    border: '1px solid rgba(220, 38, 38, 0.2)',
                  }}
                >
                  <div>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                      <strong style={{ fontSize: 14.5 }}>{al.substance}</strong>
                      <span className="pill pill-danger" style={{ fontSize: 11 }}>{al.severity}</span>
                      <span style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>({al.activeIngredient})</span>
                    </div>
                    {al.reaction && <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 4 }}>{al.reaction}</div>}
                  </div>
                  <button className="btn btn-secondary btn-sm" onClick={() => handleDeleteAllergy(al.id)} title="Удалить">
                    <Trash2 size={14} />
                  </button>
                </div>
              ))}
            </div>
          </div>

          {/* Chronic & Emergency */}
          <div className="card" style={{ padding: 18 }}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 10 }}>
              <div style={{ fontWeight: 700, fontSize: 15.5 }}>{t.chronic}</div>
              <button className="btn btn-secondary btn-sm" onClick={() => setEditingVitals(!editingVitals)}>
                {editingVitals ? 'Отмена' : 'Редактировать'}
              </button>
            </div>
            {editingVitals ? (
              <form onSubmit={handleSaveVitals} style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                <div className="grid-3">
                  <input className="input" placeholder="Группа крови" value={vitalsForm.bloodType} onChange={(e) => setVitalsForm({ ...vitalsForm, bloodType: e.target.value })} />
                  <input className="input" type="number" placeholder="Рост (см)" value={vitalsForm.heightCm} onChange={(e) => setVitalsForm({ ...vitalsForm, heightCm: e.target.value })} />
                  <input className="input" type="number" step="0.1" placeholder="Вес (кг)" value={vitalsForm.weightKg} onChange={(e) => setVitalsForm({ ...vitalsForm, weightKg: e.target.value })} />
                </div>
                <textarea className="textarea" rows={2} placeholder="Хронические заболевания" value={vitalsForm.chronicConditions} onChange={(e) => setVitalsForm({ ...vitalsForm, chronicConditions: e.target.value })} />
                <input className="input" placeholder="Экстренный контакт" value={vitalsForm.emergencyContact} onChange={(e) => setVitalsForm({ ...vitalsForm, emergencyContact: e.target.value })} />
                <button type="submit" className="btn btn-primary btn-sm" style={{ alignSelf: 'flex-start' }}>Сохранить изменения</button>
              </form>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 8, fontSize: 14, color: 'var(--text-secondary)' }}>
                <div><strong>Хронические состояния:</strong> {emr.chronicConditions || 'Не указаны'}</div>
                <div><strong>Экстренный контакт:</strong> {emr.emergencyContact || 'Не указан'}</div>
                {emr.clinicalNotes && <div><strong>Заметки врача:</strong> {emr.clinicalNotes}</div>}
              </div>
            )}
          </div>
        </>
      )}

      {tab === 'rx' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {prescriptions.map((rx) => (
            <div key={rx.id} className="card" style={{ padding: 16, display: 'flex', justifyContent: 'space-between', gap: 14, flexWrap: 'wrap' }}>
              <div style={{ flex: 1, minWidth: 220 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 6, flexWrap: 'wrap' }}>
                  <span className={`pill ${rx.documentType === 'MEDICAL_CERTIFICATE' ? 'pill-blue' : 'pill-teal'}`}>
                    {rx.documentType === 'MEDICAL_CERTIFICATE' ? 'Справка' : 'Рецепт'}
                  </span>
                  <span className="pill pill-muted" data-selectable="true">{rx.verificationCode}</span>
                </div>
                <div style={{ fontWeight: 700, fontSize: 15.5 }}>{rx.medicationName}</div>
                <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 4 }}>
                  МНН: {rx.activeIngredient} • {rx.dosage} • {rx.frequency}
                </div>
                {rx.diagnosis && <div style={{ fontSize: 13, color: 'var(--text-muted)', marginTop: 4 }}>Диагноз: {rx.diagnosis}</div>}
                <div style={{ fontSize: 12.5, color: 'var(--text-muted)', marginTop: 6 }}>
                  Врач: {rx.doctorName} • Действителен до {rx.validUntil}
                </div>
                <div style={{ display: 'flex', gap: 8, marginTop: 12, flexWrap: 'wrap' }}>
                  <a
                    href={getPdfDownloadUrl(rx.id)}
                    target="_blank"
                    rel="noreferrer"
                    className="btn btn-primary btn-sm"
                    style={{ textDecoration: 'none' }}
                  >
                    <FileDown size={14} /> {t.downloadPdf}
                  </a>
                  <button className="btn btn-secondary btn-sm" onClick={() => onOpenVerify(rx.verificationCode)}>
                    <QrCode size={14} /> {t.verifyQr}
                  </button>
                  <button className="btn btn-secondary btn-sm" onClick={() => setQrModalRx(rx)}>
                    Показать QR
                  </button>
                </div>
              </div>
              <div
                onClick={() => setQrModalRx(rx)}
                style={{
                  padding: 10,
                  borderRadius: 14,
                  background: '#FFFFFF',
                  border: '1px solid var(--border)',
                  alignSelf: 'center',
                  cursor: 'pointer',
                }}
                title="Нажмите, чтобы увеличить QR"
              >
                <QRCodeSVG value={`${window.location.origin}/verify/${rx.verificationCode}`} size={76} fgColor="#0F172A" />
              </div>
            </div>
          ))}
        </div>
      )}

      {tab === 'labs' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {(emr?.labResults || []).map((lab) => (
            <div key={lab.id} className="card" style={{ padding: 15, display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12 }}>
              <div>
                <div style={{ fontWeight: 700, fontSize: 14.5, display: 'flex', alignItems: 'center', gap: 6 }}>
                  <FlaskConical size={15} color="var(--accent-blue)" /> {lab.testName}
                </div>
                <div style={{ fontSize: 12.5, color: 'var(--text-muted)', marginTop: 4 }}>
                  Норма: {lab.referenceRange} • {lab.performedAt} • {lab.doctorName}
                </div>
              </div>
              <div style={{ textAlign: 'right' }}>
                <div style={{ fontWeight: 800, fontSize: 17 }}>{lab.resultValue} <span style={{ fontSize: 12, fontWeight: 500 }}>{lab.unit}</span></div>
                <span className={`pill ${lab.status === 'NORMAL' ? 'pill-success' : lab.status === 'ATTENTION' ? 'pill-warn' : 'pill-danger'}`} style={{ marginTop: 4 }}>
                  {lab.status}
                </span>
              </div>
            </div>
          ))}
        </div>
      )}

      {tab === 'visits' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {(appointments || []).map((a) => (
            <div key={a.id} className="card" style={{ padding: 15 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
                <div style={{ fontWeight: 700 }}>{a.doctorName} — {a.doctorSpecialtyRu}</div>
                <span className="pill pill-muted">{a.status}</span>
              </div>
              <div style={{ fontSize: 13, color: 'var(--text-muted)', marginTop: 4, display: 'flex', alignItems: 'center', gap: 6 }}>
                <Calendar size={13} /> {a.appointmentDate} • {a.startTime?.slice(0, 5)} • Каб. {a.roomNumber}
              </div>
              {a.reason && <div style={{ fontSize: 13.5, marginTop: 6 }}>Причина: {a.reason}</div>}
              {a.doctorNotes && (
                <div style={{ marginTop: 8, padding: 10, borderRadius: 10, background: 'var(--surface-subtle)', fontSize: 13 }}>
                  <strong>Заключение врача:</strong> {a.doctorNotes}
                </div>
              )}
            </div>
          ))}
        </div>
      )}

      {qrModalRx && (
        <div className="modal-backdrop" onClick={() => setQrModalRx(null)}>
          <div className="modal-sheet" style={{ maxWidth: 360, textAlign: 'center' }} onClick={(e) => e.stopPropagation()}>
            <h3 style={{ fontSize: 17, marginBottom: 6 }}>{qrModalRx.medicationName}</h3>
            <div style={{ fontSize: 13, color: 'var(--text-muted)', marginBottom: 16 }}>Наведите камеру телефона для проверки</div>
            <div style={{ display: 'inline-block', padding: 16, background: '#fff', borderRadius: 18, border: '1px solid var(--border)' }}>
              <QRCodeSVG value={`${window.location.origin}/verify/${qrModalRx.verificationCode}`} size={200} fgColor="#0F172A" />
            </div>
            <div style={{ marginTop: 12, fontWeight: 700, fontSize: 14 }} data-selectable="true">{qrModalRx.verificationCode}</div>
            <div style={{ display: 'flex', gap: 8, justifyContent: 'center', marginTop: 16 }}>
              <button className="btn btn-primary btn-sm" onClick={() => { setQrModalRx(null); onOpenVerify(qrModalRx.verificationCode); }}>
                Открыть страницу проверки
              </button>
              <button className="btn btn-secondary btn-sm" onClick={() => setQrModalRx(null)}>Закрыть</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
