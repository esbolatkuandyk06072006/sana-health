import React, { useEffect, useState } from 'react';
import {
  BellRing,
  CheckCircle2,
  ShieldAlert,
  FileDown,
  QrCode,
  Pill,
  FileBadge,
  UserRound,
  AlertTriangle,
} from 'lucide-react';
import { apiFetch, getPdfDownloadUrl } from '../lib/api';

export function DoctorWorkspaceView({
  mode, // 'reception' | 'queue' | 'prescriptions'
  t,
  appointments,
  liveQueue,
  onCallPatient,
  onCompleteAppointment,
  onOpenVerify,
  onNotify,
}) {
  const [patients, setPatients] = useState([]);
  const [selectedPatientId, setSelectedPatientId] = useState('');
  const [patientEmr, setPatientEmr] = useState(null);
  const [prescriptions, setPrescriptions] = useState([]);
  const [allergyAlert, setAllergyAlert] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const [rxForm, setRxForm] = useState({
    documentType: 'PRESCRIPTION',
    medicationName: '',
    activeIngredient: '',
    dosage: '500 мг',
    frequency: '2 раза в день после еды',
    durationDays: 7,
    diagnosis: 'Острый тонзиллофарингит',
    instructions: 'Обильное тёплое питьё, контроль температуры.',
  });

  const loadWorkspace = async () => {
    const [pts, rxs] = await Promise.all([
      apiFetch('/emr/patients'),
      apiFetch('/prescriptions/my'),
    ]);
    setPatients(pts || []);
    setPrescriptions(rxs || []);
    if (!selectedPatientId && pts && pts.length > 0) {
      const demo = pts.find((p) => p.email === 'patient@sana.app') || pts[0];
      setSelectedPatientId(String(demo.id));
    }
  };

  useEffect(() => {
    loadWorkspace().catch(() => {});
  }, []);

  useEffect(() => {
    if (!selectedPatientId) return;
    apiFetch(`/emr/patients/${selectedPatientId}`)
      .then(setPatientEmr)
      .catch(() => {});
  }, [selectedPatientId]);

  const applyPreset = (type) => {
    setAllergyAlert(null);
    if (type === 'danger-penicillin') {
      setRxForm({
        ...rxForm,
        documentType: 'PRESCRIPTION',
        medicationName: 'Аугментин 875/125 мг',
        activeIngredient: 'Amoxicillin + Clavulanic acid',
        dosage: '875/125 мг',
        frequency: '2 раза в день',
        durationDays: 7,
        diagnosis: 'Острый бактериальный фарингит',
      });
    } else if (type === 'safe-azithro') {
      setRxForm({
        ...rxForm,
        documentType: 'PRESCRIPTION',
        medicationName: 'Азитромицин 500 мг',
        activeIngredient: 'Azithromycin',
        dosage: '500 мг',
        frequency: '1 раз в сутки',
        durationDays: 3,
        diagnosis: 'Острый фарингит (безопасная альтернатива)',
      });
    } else if (type === 'certificate') {
      setRxForm({
        ...rxForm,
        documentType: 'MEDICAL_CERTIFICATE',
        medicationName: 'Справка 075/у — Освобождение по болезни на 5 дней',
        activeIngredient: 'Medical Certificate',
        dosage: '—',
        frequency: '—',
        durationDays: 5,
        diagnosis: 'ОРВИ, период восстановления',
      });
    }
  };

  const handleIssuePrescription = async (e) => {
    e.preventDefault();
    if (!selectedPatientId) return;
    setSubmitting(true);
    setAllergyAlert(null);
    try {
      const created = await apiFetch('/prescriptions', {
        method: 'POST',
        body: {
          patientId: Number(selectedPatientId),
          ...rxForm,
          durationDays: Number(rxForm.durationDays) || 7,
        },
      });
      setPrescriptions((prev) => [created, ...prev]);
      onNotify(
        'Документ выписан!',
        `${created.medicationName} • Код QR: ${created.verificationCode}. Пациент уведомлён мгновенно.`
      );
    } catch (err) {
      if (err.code === 'ALLERGY_CONFLICT' || err.status === 409) {
        setAllergyAlert({
          message: err.message,
          details: err.details || {},
        });
      } else {
        onNotify('Ошибка', err.message);
      }
    } finally {
      setSubmitting(false);
    }
  };

  if (mode === 'queue') {
    return (
      <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <div>
            <h2 style={{ fontSize: 20, fontWeight: 800 }}>Живая очередь клиники</h2>
            <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>WebSocket STOMP — мгновенное обновление экранов пациентов</div>
          </div>
          <span className="pill pill-teal">{liveQueue.length} в табло</span>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {liveQueue.map((item) => (
            <div
              key={item.id}
              className="card"
              style={{
                padding: 16,
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                gap: 12,
                flexWrap: 'wrap',
                borderColor: item.status === 'IN_PROGRESS' ? 'var(--accent)' : 'var(--border)',
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <div
                  style={{
                    minWidth: 66,
                    textAlign: 'center',
                    padding: '10px 8px',
                    borderRadius: 14,
                    background: item.status === 'IN_PROGRESS' ? 'var(--accent)' : 'var(--surface-subtle)',
                    color: item.status === 'IN_PROGRESS' ? '#fff' : 'var(--text)',
                    fontWeight: 800,
                    fontSize: 15,
                  }}
                >
                  {item.queueTicket || item.startTime?.slice(0, 5)}
                </div>
                <div>
                  <div style={{ fontWeight: 700, fontSize: 15 }}>{item.patientName}</div>
                  <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
                    {item.doctorName} • Каб. {item.roomNumber} • {item.startTime?.slice(0, 5)}
                  </div>
                  <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginTop: 2 }}>{item.reason}</div>
                </div>
              </div>

              <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                {item.status !== 'IN_PROGRESS' && (
                  <button className="btn btn-primary btn-sm" onClick={() => onCallPatient(item.id)}>
                    <BellRing size={14} /> {t.callPatientBtn}
                  </button>
                )}
                {item.status === 'IN_PROGRESS' && (
                  <button className="btn btn-secondary btn-sm" onClick={() => onCompleteAppointment(item.id)}>
                    <CheckCircle2 size={14} /> {t.completeVisitBtn}
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      </div>
    );
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      {mode === 'reception' && (
        <>
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
            <div>
              <h2 style={{ fontSize: 20, fontWeight: 800 }}>Кабинет врача • Приём</h2>
              <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>Вызывайте пациентов по очереди и оформляйте рецепты с Allergy Guard</div>
            </div>
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {(appointments || []).filter((a) => a.status !== 'CANCELLED').slice(0, 6).map((a) => (
              <div key={a.id} className="card" style={{ padding: 15, display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, flexWrap: 'wrap' }}>
                <div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <span style={{ fontWeight: 700, fontSize: 15 }}>{a.patientName}</span>
                    {a.queueTicket && <span className="pill pill-teal">{a.queueTicket}</span>}
                    <span className="pill pill-muted">{a.status}</span>
                  </div>
                  <div style={{ fontSize: 13, color: 'var(--text-muted)', marginTop: 3 }}>
                    {a.appointmentDate} • {a.startTime?.slice(0, 5)} • {a.reason}
                  </div>
                </div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  {(a.status === 'CHECKED_IN' || a.status === 'SCHEDULED') && (
                    <button className="btn btn-primary btn-sm" onClick={() => onCallPatient(a.id)}>
                      <BellRing size={14} /> {t.callPatientBtn}
                    </button>
                  )}
                  {a.status === 'IN_PROGRESS' && (
                    <button className="btn btn-blue btn-sm" onClick={() => onCompleteAppointment(a.id)}>
                      <CheckCircle2 size={14} /> {t.completeVisitBtn}
                    </button>
                  )}
                  <button
                    className="btn btn-secondary btn-sm"
                    onClick={() => setSelectedPatientId(String(a.patientId))}
                  >
                    Выбрать для рецепта
                  </button>
                </div>
              </div>
            ))}
          </div>
        </>
      )}

      {/* Smart Prescription + Allergy Guard Form */}
      <div className="card" style={{ padding: 20 }}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 8, marginBottom: 14 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <Pill size={18} color="var(--accent)" />
            <h3 style={{ fontSize: 17 }}>Выписать электронный рецепт / справку (QR)</h3>
          </div>
          <span className="pill pill-teal"><ShieldAlert size={13} /> Allergy Guard Protection</span>
        </div>

        {/* Patient selector + live EMR allergy preview */}
        <div style={{ marginBottom: 14 }}>
          <label style={{ fontSize: 12.5, fontWeight: 600, color: 'var(--text-secondary)', display: 'flex', alignItems: 'center', gap: 5, marginBottom: 6 }}>
            <UserRound size={13} /> Пациент
          </label>
          <select className="select" value={selectedPatientId} onChange={(e) => { setSelectedPatientId(e.target.value); setAllergyAlert(null); }}>
            {patients.map((p) => (
              <option key={p.id} value={p.id}>
                {p.fullName} ({p.email})
              </option>
            ))}
          </select>

          {patientEmr && patientEmr.allergies?.length > 0 && (
            <div style={{ marginTop: 10, padding: 12, borderRadius: 12, background: 'var(--danger-soft)', border: '1px solid rgba(220,38,38,0.22)' }}>
              <div style={{ fontSize: 12, fontWeight: 700, color: 'var(--danger)', marginBottom: 6 }}>
                АЛЛЕРГИИ В МЕДКАРТЕ ПАЦИЕНТА ({patientEmr.bloodType}):
              </div>
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
                {patientEmr.allergies.map((al) => (
                  <span key={al.id} className="pill pill-danger">
                    {al.substance} ({al.activeIngredient}) • {al.severity}
                  </span>
                ))}
              </div>
            </div>
          )}
        </div>

        {/* Quick Defense Demo Presets */}
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, marginBottom: 14 }}>
          <button type="button" className="btn btn-danger btn-sm" onClick={() => applyPreset('danger-penicillin')}>
            <AlertTriangle size={13} /> Тест Allergy Guard: Аугментин (Пенициллин)
          </button>
          <button type="button" className="btn btn-secondary btn-sm" onClick={() => applyPreset('safe-azithro')}>
            <Pill size={13} /> Безопасный: Азитромицин
          </button>
          <button type="button" className="btn btn-secondary btn-sm" onClick={() => applyPreset('certificate')}>
            <FileBadge size={13} /> Справка 075/у
          </button>
        </div>

        {/* Allergy Guard 409 Block Alert */}
        {allergyAlert && (
          <div
            style={{
              padding: 16,
              borderRadius: 16,
              background: 'var(--danger-soft)',
              border: '1.5px solid var(--danger)',
              marginBottom: 16,
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: 'var(--danger)', fontWeight: 800, fontSize: 15, marginBottom: 6 }}>
              <ShieldAlert size={20} /> 409 CONFLICT — ALLERGY GUARD ЗАБЛОКИРОВАЛ РЕЦЕПТ
            </div>
            <div style={{ fontSize: 13.5, lineHeight: 1.5, color: 'var(--text)' }}>{allergyAlert.message}</div>
            {allergyAlert.details?.safeAlternatives && (
              <div style={{ marginTop: 10, fontSize: 13, color: 'var(--text-secondary)' }}>
                <strong>Безопасные альтернативы:</strong> {allergyAlert.details.safeAlternatives.join(', ')}
              </div>
            )}
          </div>
        )}

        <form onSubmit={handleIssuePrescription} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <div className="grid-2">
            <div>
              <label style={{ fontSize: 12.5, fontWeight: 600, color: 'var(--text-secondary)', display: 'block', marginBottom: 5 }}>Тип документа</label>
              <select className="select" value={rxForm.documentType} onChange={(e) => setRxForm({ ...rxForm, documentType: e.target.value })}>
                <option value="PRESCRIPTION">Электронный рецепт (PDF + QR)</option>
                <option value="MEDICAL_CERTIFICATE">Медицинская справка (PDF + QR)</option>
              </select>
            </div>
            <div>
              <label style={{ fontSize: 12.5, fontWeight: 600, color: 'var(--text-secondary)', display: 'block', marginBottom: 5 }}>Диагноз / Основание</label>
              <input className="input" value={rxForm.diagnosis} onChange={(e) => setRxForm({ ...rxForm, diagnosis: e.target.value })} />
            </div>
          </div>

          <div className="grid-2">
            <div>
              <label style={{ fontSize: 12.5, fontWeight: 600, color: 'var(--text-secondary)', display: 'block', marginBottom: 5 }}>Препарат / Название справки</label>
              <input className="input" required placeholder="Например: Азитромицин 500 мг" value={rxForm.medicationName} onChange={(e) => setRxForm({ ...rxForm, medicationName: e.target.value })} />
            </div>
            <div>
              <label style={{ fontSize: 12.5, fontWeight: 600, color: 'var(--text-secondary)', display: 'block', marginBottom: 5 }}>Действующее вещество (МНН)</label>
              <input className="input" required placeholder="Например: Azithromycin или Amoxicillin" value={rxForm.activeIngredient} onChange={(e) => setRxForm({ ...rxForm, activeIngredient: e.target.value })} />
            </div>
          </div>

          <div className="grid-3">
            <input className="input" placeholder="Дозировка (500 мг)" value={rxForm.dosage} onChange={(e) => setRxForm({ ...rxForm, dosage: e.target.value })} />
            <input className="input" placeholder="Режим (2 р/день)" value={rxForm.frequency} onChange={(e) => setRxForm({ ...rxForm, frequency: e.target.value })} />
            <input className="input" type="number" placeholder="Дней" value={rxForm.durationDays} onChange={(e) => setRxForm({ ...rxForm, durationDays: e.target.value })} />
          </div>

          <textarea className="textarea" rows={2} placeholder="Инструкция пациенту" value={rxForm.instructions} onChange={(e) => setRxForm({ ...rxForm, instructions: e.target.value })} />

          <button type="submit" className="btn btn-primary" disabled={submitting}>
            {submitting ? 'Проверка Allergy Guard и генерация QR...' : 'Выписать и сгенерировать PDF с QR-кодом'}
          </button>
        </form>
      </div>

      {/* Issued Prescriptions List */}
      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        <h3 style={{ fontSize: 16 }}>Выписанные документы ({prescriptions.length})</h3>
        {prescriptions.map((rx) => (
          <div key={rx.id} className="card" style={{ padding: 14, display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, flexWrap: 'wrap' }}>
            <div>
              <div style={{ fontWeight: 700, fontSize: 14.5 }}>{rx.medicationName}</div>
              <div style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>
                Пациент: {rx.patientName} • Код: <strong data-selectable="true">{rx.verificationCode}</strong>
              </div>
            </div>
            <div style={{ display: 'flex', gap: 8 }}>
              <a href={getPdfDownloadUrl(rx.id)} target="_blank" rel="noreferrer" className="btn btn-primary btn-sm" style={{ textDecoration: 'none' }}>
                <FileDown size={14} /> PDF
              </a>
              <button className="btn btn-secondary btn-sm" onClick={() => onOpenVerify(rx.verificationCode)}>
                <QrCode size={14} /> QR
              </button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
