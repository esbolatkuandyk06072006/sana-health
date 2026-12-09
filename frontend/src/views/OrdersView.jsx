import React, { useEffect, useState } from 'react';
import {
  Calendar,
  FlaskConical,
  CheckCircle2,
  AlertTriangle,
  XCircle,
  Wallet,
  ShieldCheck,
} from 'lucide-react';
import { apiFetch } from '../lib/api';

const PAYMENT_LABELS = {
  HELD: { label: 'Зарезервировано', bg: 'var(--warn-soft)', color: 'var(--warn)' },
  CONFIRMED: { label: 'Оплата подтверждена', bg: 'var(--success-soft)', color: 'var(--success)' },
  REFUNDED: { label: 'Возвращено в Кошелёк', bg: 'var(--blue-soft)', color: 'var(--accent-blue)' },
};

export function OrdersView({ appointments = [], onRefresh, showToast }) {
  const [subTab, setSubTab] = useState('appointments');
  const [labOrders, setLabOrders] = useState([]);
  const [busyId, setBusyId] = useState(null);
  const [disputeAppt, setDisputeAppt] = useState(null);
  const [disputeReason, setDisputeReason] = useState('');

  const loadLabOrders = () => {
    apiFetch('/labs/orders/my')
      .then((d) => setLabOrders(d || []))
      .catch(() => {});
  };

  useEffect(() => {
    loadLabOrders();
  }, []);

  const handleCancelAppt = async (id) => {
    if (busyId) return;
    setBusyId(`appt-cancel-${id}`);
    try {
      await apiFetch(`/appointments/${id}/cancel`, { method: 'POST' });
      showToast('Запись отменена', 'Если запись была оплачена с Кошелька, средства возвращены мгновенно.');
      if (onRefresh) await onRefresh();
    } catch (e) {
      showToast('Ошибка', e.message);
    } finally {
      setBusyId(null);
    }
  };

  const handleConfirmVisit = async (id) => {
    if (busyId) return;
    setBusyId(`appt-confirm-${id}`);
    try {
      await apiFetch(`/appointments/${id}/confirm-visit`, { method: 'POST' });
      showToast('Визит подтверждён', 'Факт приёма подтверждён пациентом, оплата завершена.');
      if (onRefresh) await onRefresh();
    } catch (e) {
      showToast('Ошибка', e.message);
    } finally {
      setBusyId(null);
    }
  };

  const handleSubmitDispute = async (e) => {
    e.preventDefault();
    if (!disputeAppt || disputeReason.trim().length < 5) return;
    setBusyId(`appt-dispute-${disputeAppt.id}`);
    try {
      await apiFetch(`/appointments/${disputeAppt.id}/dispute-visit`, {
        method: 'POST',
        body: { reason: disputeReason.trim() },
      });
      showToast('Жалоба зарегистрирована', 'Защита от приписок: обращение создано, средства возвращены в Кошелёк.');
      setDisputeAppt(null);
      setDisputeReason('');
      if (onRefresh) await onRefresh();
    } catch (err) {
      showToast('Ошибка', err.message);
    } finally {
      setBusyId(null);
    }
  };

  const handleCancelLab = async (id) => {
    if (busyId) return;
    setBusyId(`lab-cancel-${id}`);
    try {
      await apiFetch(`/labs/orders/${id}/cancel`, { method: 'POST' });
      showToast('Заказ анализа отменён', 'Средства мгновенно возвращены в Кошелёк Sana.');
      loadLabOrders();
      if (onRefresh) await onRefresh();
    } catch (e) {
      showToast('Ошибка', e.message);
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div>
        <h1 style={{ fontSize: 22, fontWeight: 800 }}>Мои заказы и приёмы</h1>
        <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
          Управление записями к врачам, заказами анализов и защита от фиктивных приписок
        </div>
      </div>

      <div className="segmented-tabs">
        <button className={`segmented-tab ${subTab === 'appointments' ? 'active' : ''}`} onClick={() => setSubTab('appointments')}>
          <Calendar size={15} /> Приёмы врачей ({appointments.length})
        </button>
        <button className={`segmented-tab ${subTab === 'labs' ? 'active' : ''}`} onClick={() => setSubTab('labs')}>
          <FlaskConical size={15} /> Заказы анализов ({labOrders.length})
        </button>
      </div>

      {subTab === 'appointments' ? (
        appointments.length === 0 ? (
          <div className="card" style={{ padding: 28, textAlign: 'center', color: 'var(--text-muted)' }}>
            У вас пока нет записей к врачам.
          </div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            {appointments.map((a) => {
              const payBadge = PAYMENT_LABELS[a.paymentStatus];
              const isCancelled = a.status === 'CANCELLED';
              const verified = a.visitVerificationStatus === 'CONFIRMED_BY_PATIENT';
              const disputed = a.visitVerificationStatus === 'DISPUTED_BY_PATIENT';
              return (
                <div key={a.id} className="card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 10, flexWrap: 'wrap' }}>
                    <div>
                      <div style={{ fontWeight: 700, fontSize: 16 }}>{a.doctorName}</div>
                      <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
                        {a.doctorSpecialtyRu || a.doctorSpecialty} • Каб. {a.roomNumber} • {a.appointmentDate} в {String(a.startTime).slice(0, 5)}
                      </div>
                      {a.reason && <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 4 }}>{a.reason}</div>}
                    </div>
                    <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 6 }}>
                      <span className="pill" style={{ background: isCancelled ? 'var(--danger-soft)' : 'var(--accent-soft)', color: isCancelled ? 'var(--danger)' : 'var(--accent)', fontWeight: 700 }}>
                        {a.queueTicket ? `Талон ${a.queueTicket} • ` : ''}{a.status}
                      </span>
                      {payBadge && (
                        <span className="pill" style={{ background: payBadge.bg, color: payBadge.color, fontWeight: 700 }}>
                          <Wallet size={12} /> {a.paidAmount?.toLocaleString()} ₸ · {payBadge.label}
                        </span>
                      )}
                    </div>
                  </div>

                  {/* Anti-faking Visit Verification Status */}
                  {verified && (
                    <div style={{ padding: '8px 12px', borderRadius: 10, background: 'var(--success-soft)', color: 'var(--success)', fontSize: 12.5, fontWeight: 600, display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                      <ShieldCheck size={15} /> Вы подтвердили, что были на приёме
                    </div>
                  )}
                  {disputed && (
                    <div style={{ padding: '8px 12px', borderRadius: 10, background: 'var(--danger-soft)', color: 'var(--danger)', fontSize: 12.5, fontWeight: 600 }}>
                      <AlertTriangle size={14} style={{ verticalAlign: 'middle', marginRight: 6 }} />
                      Жалоба на приписку отправлена: «{a.disputeReason}»
                    </div>
                  )}

                  {!isCancelled && (
                    <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, paddingTop: 4 }}>
                      {!verified && !disputed && (
                        <>
                          <button
                            className="btn-primary btn-sm"
                            disabled={busyId === `appt-confirm-${a.id}`}
                            onClick={() => handleConfirmVisit(a.id)}
                          >
                            <CheckCircle2 size={14} /> Подтвердить, что я был на приёме
                          </button>
                          <button
                            className="btn-secondary btn-sm"
                            style={{ color: 'var(--danger)', borderColor: 'var(--danger-soft)' }}
                            onClick={() => {
                              setDisputeAppt(a);
                              setDisputeReason('Я не посещал(а) данный приём, прошу проверить запись.');
                            }}
                          >
                            <AlertTriangle size={14} /> Пожаловаться: я не был на приёме
                          </button>
                        </>
                      )}
                      {a.status !== 'COMPLETED' && (
                        <button
                          className="btn-secondary btn-sm"
                          disabled={busyId === `appt-cancel-${a.id}`}
                          onClick={() => handleCancelAppt(a.id)}
                        >
                          <XCircle size={14} /> Отменить запись
                        </button>
                      )}
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        )
      ) : labOrders.length === 0 ? (
        <div className="card" style={{ padding: 28, textAlign: 'center', color: 'var(--text-muted)' }}>
          Вы ещё не заказывали платные анализы.
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {labOrders.map((o) => {
            const payBadge = PAYMENT_LABELS[o.paymentStatus];
            const isCancelled = o.status === 'CANCELLED';
            return (
              <div key={o.id} className="card" style={{ padding: 16, display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, flexWrap: 'wrap' }}>
                <div>
                  <div style={{ fontWeight: 700, fontSize: 15 }}>{o.labTestName}</div>
                  <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
                    {o.clinicName} (г. {o.city}) • Дата: {o.scheduledDate} • Код: <b>{o.verificationCode}</b>
                  </div>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                  {payBadge && (
                    <span className="pill" style={{ background: payBadge.bg, color: payBadge.color, fontWeight: 700 }}>
                      {o.price.toLocaleString()} ₸ · {payBadge.label}
                    </span>
                  )}
                  {!isCancelled && (
                    <button
                      className="btn-secondary btn-sm"
                      disabled={busyId === `lab-cancel-${o.id}`}
                      onClick={() => handleCancelLab(o.id)}
                    >
                      <XCircle size={14} /> Отменить и вернуть
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Dispute Modal */}
      {disputeAppt && (
        <div className="modal-backdrop" onClick={() => setDisputeAppt(null)}>
          <div className="modal-sheet" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ fontSize: 18, marginBottom: 8 }}>Защита от фиктивных приписок</h3>
            <p style={{ fontSize: 13.5, color: 'var(--text-secondary)', marginBottom: 14 }}>
              Врач: <b>{disputeAppt.doctorName}</b> ({disputeAppt.appointmentDate}). Если вы не были на этом приёме, опишите ситуацию — жалоба уйдёт в техподдержку, а зарезервированная оплата вернётся в Кошелёк.
            </p>
            <form onSubmit={handleSubmitDispute} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <textarea
                className="input"
                rows={3}
                value={disputeReason}
                onChange={(e) => setDisputeReason(e.target.value)}
                required
                minLength={5}
                maxLength={500}
              />
              <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
                <button type="button" className="btn-secondary btn-sm" onClick={() => setDisputeAppt(null)}>
                  Отмена
                </button>
                <button type="submit" className="btn-primary btn-sm" style={{ background: 'var(--danger)' }}>
                  Отправить жалобу и вернуть деньги
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
