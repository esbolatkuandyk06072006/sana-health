import React, { useEffect, useState } from 'react';
import { ShieldCheck, ShieldAlert, ArrowLeft, FileCheck2, Calendar, Stethoscope, Pill } from 'lucide-react';
import { apiFetch } from '../lib/api';
import { SanaLogo } from './SanaLogo';

export function VerifyPage({ code, onBack }) {
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    setError('');
    apiFetch(`/verify/${encodeURIComponent(code)}`)
      .then(setData)
      .catch((err) => setError(err.message || 'Документ не найден'))
      .finally(() => setLoading(false));
  }, [code]);

  return (
    <div style={{ maxWidth: 560, margin: '24px auto', padding: '0 16px 60px' }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 20 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <SanaLogo size={32} />
          <div>
            <div className="brand-font" style={{ fontWeight: 800, fontSize: 17 }}>Sana Verify</div>
            <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>Реестр подлинности меддокументов</div>
          </div>
        </div>
        <button className="btn btn-secondary btn-sm" onClick={onBack}>
          <ArrowLeft size={15} /> В приложение
        </button>
      </div>

      {loading && (
        <div className="card" style={{ padding: 32, textAlign: 'center', color: 'var(--text-muted)' }}>
          Проверяем цифровую подпись документа {code}...
        </div>
      )}

      {!loading && error && (
        <div className="card" style={{ padding: 28, borderColor: 'var(--danger)' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, color: 'var(--danger)', marginBottom: 10 }}>
            <ShieldAlert size={28} />
            <div>
              <h2 style={{ fontSize: 18 }}>Документ не подтверждён</h2>
              <div style={{ fontSize: 13 }}>Код: {code}</div>
            </div>
          </div>
          <p style={{ margin: 0, fontSize: 14, color: 'var(--text-secondary)' }}>{error}</p>
        </div>
      )}

      {!loading && data && (
        <div className="card" style={{ overflow: 'hidden' }}>
          <div
            style={{
              padding: 20,
              background: data.valid ? 'var(--success-soft)' : 'var(--danger-soft)',
              borderBottom: '1px solid var(--border)',
              display: 'flex',
              alignItems: 'center',
              gap: 12,
            }}
          >
            {data.valid ? <ShieldCheck size={32} color="var(--success)" /> : <ShieldAlert size={32} color="var(--danger)" />}
            <div>
              <div style={{ fontWeight: 800, fontSize: 17, color: data.valid ? 'var(--success)' : 'var(--danger)' }}>
                {data.valid ? 'Документ подлинный' : 'Документ аннулирован'}
              </div>
              <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
                {data.clinicName} • Код <strong data-selectable="true">{data.verificationCode}</strong>
              </div>
            </div>
          </div>

          <div style={{ padding: 22, display: 'flex', flexDirection: 'column', gap: 14 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <span className="pill pill-teal">
                <FileCheck2 size={13} />
                {data.documentType === 'MEDICAL_CERTIFICATE' ? 'Медицинская справка' : 'Электронный рецепт'}
              </span>
              <span className="pill pill-success">{data.status}</span>
            </div>

            <div style={{ padding: 14, borderRadius: 14, background: 'var(--surface-subtle)' }}>
              <div style={{ fontSize: 12, color: 'var(--text-muted)', marginBottom: 4, display: 'flex', alignItems: 'center', gap: 6 }}>
                <Pill size={13} /> Назначение / Препарат
              </div>
              <div style={{ fontWeight: 700, fontSize: 16 }}>{data.medicationName}</div>
              <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 4 }}>
                МНН: {data.activeIngredient} • Дозировка: {data.dosage || '—'} • {data.frequency || '—'}
              </div>
              {data.diagnosis && (
                <div style={{ fontSize: 13, color: 'var(--text-muted)', marginTop: 6 }}>
                  Диагноз / Основание: {data.diagnosis}
                </div>
              )}
            </div>

            <div className="grid-2">
              <div style={{ padding: 12, borderRadius: 12, border: '1px solid var(--border)' }}>
                <div style={{ fontSize: 11, color: 'var(--text-muted)', textTransform: 'uppercase', fontWeight: 700 }}>Пациент (скрыто)</div>
                <div style={{ fontWeight: 600, fontSize: 14, marginTop: 4 }}>{data.patientNameMasked}</div>
              </div>
              <div style={{ padding: 12, borderRadius: 12, border: '1px solid var(--border)' }}>
                <div style={{ fontSize: 11, color: 'var(--text-muted)', textTransform: 'uppercase', fontWeight: 700, display: 'flex', alignItems: 'center', gap: 4 }}>
                  <Stethoscope size={12} /> Выдал врач
                </div>
                <div style={{ fontWeight: 600, fontSize: 14, marginTop: 4 }}>{data.doctorName}</div>
                <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>{data.doctorSpecialty}</div>
              </div>
            </div>

            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, color: 'var(--text-muted)', paddingTop: 6, borderTop: '1px solid var(--border)' }}>
              <span style={{ display: 'flex', alignItems: 'center', gap: 5 }}>
                <Calendar size={14} /> Выдан: {new Date(data.issuedAt).toLocaleDateString('ru-RU')}
              </span>
              <span>Действителен до: <strong>{data.validUntil}</strong></span>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
