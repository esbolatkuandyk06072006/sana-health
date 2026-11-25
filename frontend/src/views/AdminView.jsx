import React, { useEffect, useState } from 'react';
import { Users, Stethoscope, Calendar, Radio, FileCheck2, CheckCircle, FileDown, QrCode, RefreshCw } from 'lucide-react';
import { apiFetch, getPdfDownloadUrl } from '../lib/api';

export function AdminView({ onOpenVerify }) {
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);

  const loadStats = () => {
    setLoading(true);
    apiFetch('/admin/stats')
      .then(setStats)
      .catch(() => {})
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadStats();
  }, []);

  if (loading && !stats) {
    return <div className="card" style={{ padding: 24, color: 'var(--text-muted)' }}>Загрузка аналитики клиники...</div>;
  }

  const kpis = [
    { label: 'Пациентов', val: stats?.totalPatients ?? 0, icon: Users, color: 'var(--accent)' },
    { label: 'Врачей', val: stats?.totalDoctors ?? 0, icon: Stethoscope, color: 'var(--accent-blue)' },
    { label: 'Всего записей', val: stats?.totalAppointments ?? 0, icon: Calendar, color: 'var(--accent)' },
    { label: 'В живой очереди', val: stats?.activeQueueCount ?? 0, icon: Radio, color: 'var(--warn)' },
    { label: 'QR-документов', val: stats?.totalPrescriptions ?? 0, icon: FileCheck2, color: 'var(--accent-blue)' },
    { label: 'Завершено визитов', val: stats?.completedVisits ?? 0, icon: CheckCircle, color: 'var(--success)' },
  ];

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
        <div>
          <h2 style={{ fontSize: 20, fontWeight: 800 }}>Панель администратора Sana</h2>
          <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>Операционная статистика и аудит электронных рецептов</div>
        </div>
        <button className="btn btn-secondary btn-sm" onClick={loadStats}>
          <RefreshCw size={14} /> Обновить
        </button>
      </div>

      <div className="grid-3">
        {kpis.map((k) => {
          const Icon = k.icon;
          return (
            <div key={k.label} className="card" style={{ padding: 15 }}>
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', color: 'var(--text-muted)', fontSize: 12.5 }}>
                <span>{k.label}</span>
                <Icon size={16} color={k.color} />
              </div>
              <div style={{ fontSize: 26, fontWeight: 800, marginTop: 8 }}>{k.val}</div>
            </div>
          );
        })}
      </div>

      {/* Recent Appointments */}
      <div className="card" style={{ padding: 18 }}>
        <h3 style={{ fontSize: 16, marginBottom: 12 }}>Последние записи</h3>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          {(stats?.recentAppointments || []).map((a) => (
            <div key={a.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, padding: '10px 12px', borderRadius: 12, background: 'var(--surface-subtle)', flexWrap: 'wrap' }}>
              <div>
                <div style={{ fontWeight: 600, fontSize: 14 }}>{a.patientName} → {a.doctorName}</div>
                <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>{a.appointmentDate} • {a.startTime?.slice(0, 5)} • Каб. {a.roomNumber}</div>
              </div>
              <div style={{ display: 'flex', gap: 6 }}>
                {a.queueTicket && <span className="pill pill-teal">{a.queueTicket}</span>}
                <span className="pill pill-muted">{a.status}</span>
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* Audit of Prescriptions */}
      <div className="card" style={{ padding: 18 }}>
        <h3 style={{ fontSize: 16, marginBottom: 12 }}>Реестр выданных рецептов и справок</h3>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          {(stats?.recentPrescriptions || []).map((rx) => (
            <div key={rx.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, padding: '10px 12px', borderRadius: 12, background: 'var(--surface-subtle)', flexWrap: 'wrap' }}>
              <div>
                <div style={{ fontWeight: 600, fontSize: 14 }}>{rx.medicationName}</div>
                <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                  {rx.patientName} • {rx.doctorName} • <strong data-selectable="true">{rx.verificationCode}</strong>
                </div>
              </div>
              <div style={{ display: 'flex', gap: 6 }}>
                <a href={getPdfDownloadUrl(rx.id)} target="_blank" rel="noreferrer" className="btn btn-primary btn-sm" style={{ textDecoration: 'none' }}>
                  <FileDown size={13} /> PDF
                </a>
                <button className="btn btn-secondary btn-sm" onClick={() => onOpenVerify(rx.verificationCode)}>
                  <QrCode size={13} /> Проверить
                </button>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
