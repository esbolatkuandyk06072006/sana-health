import React, { useState } from 'react';
import {
  Search,
  Sparkles,
  Star,
  CalendarClock,
  ArrowRight,
  Radio,
  MapPin,
  CheckCircle2,
  XCircle,
} from 'lucide-react';
import { getSpecialtyLabel } from '../lib/i18n';
import { Avatar } from '../components/Avatar';

const QUICK_SYMPTOMS = [
  'Болит горло и температура 38',
  'Сильная головная боль и усталость',
  'Высокое давление, учащённый пульс',
  'Сыпь на коже и зуд',
];

export function HomeView({
  t,
  lang,
  user,
  doctors,
  appointments,
  liveQueue,
  onSearchDoctors,
  onAskAi,
  onSelectDoctor,
  onCheckIn,
  onCancelAppointment,
  onGoDoctors,
  onGoEmr,
}) {
  const [searchText, setSearchText] = useState('');

  const activeAppt = (appointments || []).find((a) =>
    ['IN_PROGRESS', 'CHECKED_IN', 'SCHEDULED'].includes(a.status)
  );

  const handleSearchSubmit = (e) => {
    e.preventDefault();
    if (!searchText.trim()) return;
    onSearchDoctors(searchText.trim());
  };

  const statusMeta = (status) => {
    switch (status) {
      case 'IN_PROGRESS':
        return { label: t.statusInProgress, cls: 'pill-teal', highlight: true };
      case 'CHECKED_IN':
        return { label: t.statusCheckedIn, cls: 'pill-blue', highlight: false };
      case 'SCHEDULED':
        return { label: t.statusScheduled, cls: 'pill-muted', highlight: false };
      default:
        return { label: status, cls: 'pill-muted', highlight: false };
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      {/* Compact Search Bar */}
      <form onSubmit={handleSearchSubmit} style={{ position: 'relative' }}>
        <Search
          size={18}
          style={{
            position: 'absolute',
            left: 15,
            top: '50%',
            transform: 'translateY(-50%)',
            color: 'var(--text-muted)',
            pointerEvents: 'none',
          }}
        />
        <input
          className="input"
          value={searchText}
          onChange={(e) => setSearchText(e.target.value)}
          placeholder={t.searchPlaceholder}
          style={{
            paddingLeft: 42,
            paddingRight: 90,
            height: 48,
            borderRadius: 16,
            background: 'var(--surface)',
            boxShadow: 'var(--shadow-xs)',
          }}
        />
        {searchText.trim() && (
          <button
            type="submit"
            className="btn btn-primary btn-sm"
            style={{ position: 'absolute', right: 6, top: 6, height: 36, borderRadius: 11 }}
          >
            Найти
          </button>
        )}
      </form>

      {/* Ask Sana AI Compact Hero Card */}
      <div
        className="card"
        style={{
          padding: 18,
          display: 'flex',
          flexDirection: 'column',
          gap: 14,
          borderColor: 'rgba(13, 148, 136, 0.25)',
          background: 'linear-gradient(135deg, var(--surface) 60%, var(--accent-soft) 100%)',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: 12 }}>
          <div style={{ display: 'flex', gap: 12, alignItems: 'flex-start' }}>
            <div
              style={{
                width: 42,
                height: 42,
                borderRadius: 14,
                background: 'var(--accent)',
                color: '#fff',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                flexShrink: 0,
              }}
            >
              <Sparkles size={20} />
            </div>
            <div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                <h2 style={{ fontSize: 17, fontWeight: 700 }}>{t.askAiTitle}</h2>
                <span className="pill pill-teal" style={{ fontSize: 11, padding: '3px 8px' }}>EMR + Allergy Guard</span>
              </div>
              <p style={{ margin: '4px 0 0', fontSize: 13.5, color: 'var(--text-secondary)', lineHeight: 1.45 }}>
                {t.askAiSub}
              </p>
            </div>
          </div>
          <button
            className="btn btn-primary btn-sm"
            onClick={() => onAskAi('')}
            style={{ flexShrink: 0, borderRadius: 12 }}
          >
            {t.askAiCta} <ArrowRight size={14} />
          </button>
        </div>

        <div className="scroll-chips">
          {QUICK_SYMPTOMS.map((sym) => (
            <button
              key={sym}
              onClick={() => onAskAi(sym)}
              style={{
                padding: '7px 12px',
                borderRadius: 999,
                fontSize: 12.5,
                fontWeight: 500,
                background: 'var(--surface)',
                border: '1px solid var(--border)',
                color: 'var(--text-secondary)',
                whiteSpace: 'nowrap',
              }}
            >
              {sym}
            </button>
          ))}
        </div>
      </div>

      {/* Upcoming Appointment & Live Queue Widget */}
      <div
        className="card"
        style={{
          padding: 18,
          borderColor: activeAppt?.status === 'IN_PROGRESS' ? 'var(--accent)' : 'var(--border)',
          boxShadow: activeAppt?.status === 'IN_PROGRESS' ? '0 0 0 3px var(--accent-soft)' : 'var(--shadow-xs)',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 12 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <Radio size={15} color="var(--accent)" />
            <span style={{ fontSize: 13, fontWeight: 700, color: 'var(--text-secondary)' }}>{t.activeAppointment}</span>
          </div>
          <span className="pill pill-muted" style={{ fontSize: 11 }}>
            В очереди сейчас: {liveQueue.filter((q) => q.status === 'CHECKED_IN' || q.status === 'IN_PROGRESS').length}
          </span>
        </div>

        {activeAppt ? (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12, flexWrap: 'wrap' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <Avatar src={activeAppt.doctorAvatarUrl} name={activeAppt.doctorName} size={48} />
                <div>
                  <div style={{ fontWeight: 700, fontSize: 15.5 }}>{activeAppt.doctorName}</div>
                  <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
                    {getSpecialtyLabel(activeAppt, lang)} • {t.room} {activeAppt.roomNumber}
                  </div>
                  <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginTop: 2, display: 'flex', alignItems: 'center', gap: 6 }}>
                    <CalendarClock size={13} />
                    {activeAppt.appointmentDate} • {activeAppt.startTime?.slice(0, 5)}
                  </div>
                </div>
              </div>

              <div style={{ textAlign: 'right', display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 6 }}>
                {activeAppt.queueTicket && (
                  <div
                    style={{
                      padding: '6px 12px',
                      borderRadius: 12,
                      background: activeAppt.status === 'IN_PROGRESS' ? 'var(--accent)' : 'var(--surface-subtle)',
                      color: activeAppt.status === 'IN_PROGRESS' ? '#fff' : 'var(--text)',
                      fontWeight: 800,
                      fontSize: 15,
                      letterSpacing: '0.03em',
                    }}
                  >
                    {t.ticket} {activeAppt.queueTicket}
                  </div>
                )}
                <span className={`pill ${statusMeta(activeAppt.status).cls}`}>
                  {statusMeta(activeAppt.status).label}
                </span>
              </div>
            </div>

            {activeAppt.status === 'IN_PROGRESS' && (
              <div
                style={{
                  padding: '10px 14px',
                  borderRadius: 12,
                  background: 'var(--accent-soft)',
                  color: 'var(--accent)',
                  fontSize: 13.5,
                  fontWeight: 600,
                  display: 'flex',
                  alignItems: 'center',
                  gap: 8,
                }}
              >
                <MapPin size={16} />
                Пройдите в кабинет {activeAppt.roomNumber} — врач ожидает вас!
              </div>
            )}

            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              {activeAppt.status === 'SCHEDULED' && (
                <button className="btn btn-primary btn-sm" onClick={() => onCheckIn(activeAppt.id)}>
                  <CheckCircle2 size={14} /> {t.checkInBtn}
                </button>
              )}
              <button className="btn btn-secondary btn-sm" onClick={onGoEmr}>
                Медкарта и рецепты
              </button>
              {activeAppt.status !== 'IN_PROGRESS' && (
                <button className="btn btn-danger btn-sm" onClick={() => onCancelAppointment(activeAppt.id)}>
                  <XCircle size={14} /> {t.cancelBtn}
                </button>
              )}
            </div>
          </div>
        ) : (
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12, flexWrap: 'wrap' }}>
            <div>
              <div style={{ fontWeight: 600, fontSize: 14.5 }}>{t.noAppointments}</div>
              <div style={{ fontSize: 13, color: 'var(--text-muted)', marginTop: 2 }}>{t.bookFirst}</div>
            </div>
            <button className="btn btn-secondary btn-sm" onClick={onGoDoctors}>
              {t.allDoctors} <ArrowRight size={14} />
            </button>
          </div>
        )}
      </div>

      {/* Top Doctors Section */}
      <div>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 12 }}>
          <h3 style={{ fontSize: 17, fontWeight: 700 }}>{t.topDoctors}</h3>
          <button
            onClick={onGoDoctors}
            style={{ color: 'var(--accent)', fontSize: 13.5, fontWeight: 600, display: 'flex', alignItems: 'center', gap: 4 }}
          >
            {t.allDoctors} <ArrowRight size={14} />
          </button>
        </div>

        <div className="grid-2">
          {(doctors || []).slice(0, 6).map((doc) => (
            <div key={doc.id} className="card card-hover" style={{ padding: 15, display: 'flex', flexDirection: 'column', gap: 12 }}>
              <div style={{ display: 'flex', gap: 12, alignItems: 'center' }}>
                <Avatar src={doc.avatarUrl} name={doc.fullName} size={52} />
                <div style={{ minWidth: 0, flex: 1 }}>
                  <div style={{ fontWeight: 700, fontSize: 15, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                    {doc.fullName}
                  </div>
                  <div style={{ fontSize: 13, color: 'var(--accent)', fontWeight: 600 }}>
                    {getSpecialtyLabel(doc, lang)}
                  </div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginTop: 3, fontSize: 12, color: 'var(--text-muted)' }}>
                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 3, color: 'var(--text)', fontWeight: 600 }}>
                      <Star size={12} fill="#F59E0B" color="#F59E0B" /> {doc.rating.toFixed(1)}
                    </span>
                    <span>•</span>
                    <span>{doc.experienceYears} {t.expYears}</span>
                    <span>•</span>
                    <span>{t.room} {doc.roomNumber}</span>
                  </div>
                </div>
              </div>

              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', paddingTop: 10, borderTop: '1px solid var(--border)' }}>
                <div>
                  <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>{t.nearestSlot}</div>
                  <div style={{ fontSize: 13, fontWeight: 700 }}>
                    {doc.nextAvailableDate?.slice(5)} • {doc.nextAvailableTime}
                  </div>
                </div>
                <button className="btn btn-primary btn-sm" onClick={() => onSelectDoctor(doc)}>
                  {t.bookBtn}
                </button>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
