import React from 'react';
import { X, Bell, Radio, CheckCheck } from 'lucide-react';

export function NotificationsModal({ notifications, liveQueue, onMarkRead, onClose }) {
  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-sheet" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 14 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <Bell size={18} color="var(--accent)" />
            <h3 style={{ fontSize: 17 }}>Живая очередь и уведомления</h3>
          </div>
          <div style={{ display: 'flex', gap: 6 }}>
            {notifications.some((n) => !n.readFlag) && (
              <button className="btn btn-secondary btn-sm" onClick={onMarkRead}>
                <CheckCheck size={14} /> Прочитать
              </button>
            )}
            <button className="btn-secondary btn-sm" onClick={onClose} style={{ padding: 6, borderRadius: 10 }}>
              <X size={18} />
            </button>
          </div>
        </div>

        {/* Live Queue Strip */}
        <div style={{ marginBottom: 16 }}>
          <div style={{ fontSize: 12, fontWeight: 700, color: 'var(--text-muted)', textTransform: 'uppercase', display: 'flex', alignItems: 'center', gap: 6, marginBottom: 8 }}>
            <Radio size={13} color="var(--accent)" /> Табло живой очереди сейчас
          </div>
          {liveQueue.length === 0 ? (
            <div style={{ fontSize: 13, color: 'var(--text-muted)', padding: 10, background: 'var(--surface-subtle)', borderRadius: 12 }}>
              Очередь свободна
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
              {liveQueue.slice(0, 5).map((q) => (
                <div
                  key={q.id}
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    padding: '9px 12px',
                    borderRadius: 12,
                    background: q.status === 'IN_PROGRESS' ? 'var(--accent-soft)' : 'var(--surface-subtle)',
                    border: q.status === 'IN_PROGRESS' ? '1px solid var(--accent)' : '1px solid var(--border)',
                  }}
                >
                  <div>
                    <strong style={{ fontSize: 13.5 }}>{q.queueTicket || q.startTime?.slice(0, 5)}</strong>
                    <span style={{ fontSize: 13, color: 'var(--text-secondary)', marginLeft: 8 }}>
                      Каб. {q.roomNumber} • {q.doctorName}
                    </span>
                  </div>
                  <span className={`pill ${q.status === 'IN_PROGRESS' ? 'pill-teal' : 'pill-muted'}`} style={{ fontSize: 11 }}>
                    {q.status === 'IN_PROGRESS' ? 'На приёме' : 'Ожидает'}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Personal Notifications */}
        <div>
          <div style={{ fontSize: 12, fontWeight: 700, color: 'var(--text-muted)', textTransform: 'uppercase', marginBottom: 8 }}>
            Уведомления
          </div>
          {notifications.length === 0 ? (
            <div style={{ fontSize: 13, color: 'var(--text-muted)', padding: 10 }}>Пока нет уведомлений</div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              {notifications.map((n) => (
                <div
                  key={n.id}
                  style={{
                    padding: 12,
                    borderRadius: 12,
                    background: n.readFlag ? 'var(--surface-subtle)' : 'var(--blue-soft)',
                    border: '1px solid var(--border)',
                  }}
                >
                  <div style={{ fontWeight: 700, fontSize: 13.5 }}>{n.title}</div>
                  <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 3 }}>{n.message}</div>
                  <div style={{ fontSize: 11, color: 'var(--text-muted)', marginTop: 4 }}>
                    {new Date(n.createdAt).toLocaleString('ru-RU')}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
