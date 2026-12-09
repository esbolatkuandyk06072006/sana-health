import React, { useEffect, useState } from 'react';
import { Calendar, Clock, X, CheckCircle2, AlertCircle } from 'lucide-react';
import { apiFetch } from '../lib/api';
import { getSpecialtyLabel } from '../lib/i18n';
import { Avatar } from './Avatar';

export function BookingModal({ doctor, user, lang, walletBalance = null, onClose, onBooked, onRequireAuth }) {
  const todayStr = new Date().toISOString().slice(0, 10);
  const [date, setDate] = useState(doctor?.nextAvailableDate || todayStr);
  const [slots, setSlots] = useState([]);
  const [selectedTime, setSelectedTime] = useState('');
  const [reason, setReason] = useState('');
  const [payWithWallet, setPayWithWallet] = useState(true);
  const [loadingSlots, setLoadingSlots] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!doctor) return;
    setLoadingSlots(true);
    setError('');
    apiFetch(`/doctors/${doctor.id || doctor.doctorId}/slots?date=${date}`)
      .then((data) => {
        setSlots(data || []);
        const firstFree = (data || []).find((s) => s.available);
        setSelectedTime(firstFree ? firstFree.startTime.slice(0, 5) : '');
      })
      .catch((err) => setError(err.message))
      .finally(() => setLoadingSlots(false));
  }, [doctor, date]);

  const handleBook = async (e) => {
    e.preventDefault();
    if (!user) {
      onRequireAuth();
      return;
    }
    if (!selectedTime) {
      setError('Выберите свободное время приёма.');
      return;
    }
    setSubmitting(true);
    setError('');
    try {
      const appt = await apiFetch('/appointments', {
        method: 'POST',
        body: {
          doctorId: doctor.id || doctor.doctorId,
          appointmentDate: date,
          startTime: `${selectedTime}:00`,
          reason: reason.trim() || 'Консультация врача',
          payWithWallet,
        },
      });
      onBooked(appt);
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  if (!doctor) return null;

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-sheet" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 16 }}>
          <h3 style={{ fontSize: 18 }}>Запись на приём</h3>
          <button className="btn-secondary btn-sm" onClick={onClose} style={{ padding: 6, borderRadius: 10 }}>
            <X size={18} />
          </button>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 12, padding: 12, borderRadius: 14, background: 'var(--surface-subtle)', marginBottom: 16 }}>
          <Avatar src={doctor.avatarUrl} name={doctor.fullName} size={48} />
          <div style={{ minWidth: 0 }}>
            <div style={{ fontWeight: 700, fontSize: 15 }}>{doctor.fullName}</div>
            <div style={{ color: 'var(--text-muted)', fontSize: 13 }}>
              {getSpecialtyLabel(doctor, lang)} • Каб. {doctor.roomNumber} • {(doctor.consultationFee || 12000).toLocaleString()} ₸
            </div>
          </div>
        </div>

        <label style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10, padding: '10px 12px', borderRadius: 12, background: 'var(--accent-soft)', marginBottom: 14, cursor: 'pointer', fontSize: 13 }}>
          <span>
            <b>Оплатить с Кошелька Sana</b> (резерв с защитой от приписок)
            {walletBalance != null && <span style={{ display: 'block', fontSize: 12, color: 'var(--text-muted)' }}>Доступно: {walletBalance.toLocaleString()} ₸</span>}
          </span>
          <input type="checkbox" checked={payWithWallet} onChange={(e) => setPayWithWallet(e.target.checked)} />
        </label>

        <form onSubmit={handleBook} style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div>
            <label style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 13, fontWeight: 600, marginBottom: 6, color: 'var(--text-secondary)' }}>
              <Calendar size={14} /> Дата приёма
            </label>
            <input
              type="date"
              className="input"
              min={todayStr}
              value={date}
              onChange={(e) => setDate(e.target.value)}
            />
          </div>

          <div>
            <label style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 13, fontWeight: 600, marginBottom: 8, color: 'var(--text-secondary)' }}>
              <Clock size={14} /> Доступные слоты
            </label>
            {loadingSlots ? (
              <div style={{ fontSize: 13, color: 'var(--text-muted)', padding: 12 }}>Загрузка расписания...</div>
            ) : (
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 8 }}>
                {slots.map((s) => {
                  const t = s.startTime.slice(0, 5);
                  const active = selectedTime === t && s.available;
                  return (
                    <button
                      type="button"
                      key={t}
                      disabled={!s.available}
                      onClick={() => setSelectedTime(t)}
                      style={{
                        padding: '9px 6px',
                        borderRadius: 10,
                        fontSize: 13,
                        fontWeight: 600,
                        border: active ? '1.5px solid var(--accent)' : '1px solid var(--border)',
                        background: !s.available
                          ? 'var(--surface-subtle)'
                          : active
                          ? 'var(--accent)'
                          : 'var(--surface)',
                        color: !s.available ? 'var(--text-muted)' : active ? '#fff' : 'var(--text)',
                        opacity: s.available ? 1 : 0.45,
                        textDecoration: s.available ? 'none' : 'line-through',
                      }}
                    >
                      {t}
                    </button>
                  );
                })}
              </div>
            )}
          </div>

          <div>
            <label style={{ display: 'block', fontSize: 13, fontWeight: 600, marginBottom: 6, color: 'var(--text-secondary)' }}>
              Причина визита / симптомы
            </label>
            <input
              className="input"
              placeholder="Например: боль в горле, температура, плановый осмотр..."
              value={reason}
              onChange={(e) => setReason(e.target.value)}
            />
          </div>

          {error && (
            <div style={{ display: 'flex', gap: 8, padding: 12, borderRadius: 12, background: 'var(--danger-soft)', color: 'var(--danger)', fontSize: 13 }}>
              <AlertCircle size={16} style={{ flexShrink: 0, marginTop: 1 }} />
              <span>{error}</span>
            </div>
          )}

          <button type="submit" className="btn btn-primary" disabled={submitting || !selectedTime} style={{ padding: '13px 16px' }}>
            <CheckCircle2 size={17} />
            {submitting ? 'Бронируем слот...' : selectedTime ? `Подтвердить на ${date} в ${selectedTime}` : 'Нет свободных слотов на эту дату'}
          </button>
        </form>
      </div>
    </div>
  );
}
