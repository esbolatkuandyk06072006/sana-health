import React, { useState } from 'react';
import {
  Building2,
  Hospital,
  ShieldCheck,
  FileHeart,
  FlaskConical,
  MessageSquareHeart,
  CreditCard,
  LayoutGrid,
  Sparkles,
  Calendar,
  ChevronRight,
  Stethoscope,
  QrCode,
  ClipboardList,
  Ambulance,
  Activity,
  Pill,
  PhoneCall,
  HeartPulse,
  X,
} from 'lucide-react';

export function HomeView({
  city,
  user,
  appointments = [],
  notifications = [],
  onOpenTile,
  onOpenSos,
  onOpenVerifyQuick,
}) {
  const [showAllRubrics, setShowAllRubrics] = useState(false);

  const upcomingAppt = appointments.find((a) => a.status !== 'CANCELLED' && a.status !== 'COMPLETED');
  const latestEvent = notifications[0];

  const BANNERS = [
    {
      id: 'ai',
      title: 'Бэймакс AI — Триаж 24/7',
      sub: 'Разбор симптомов, анализов крови/мочи и подбор врача',
      gradient: 'linear-gradient(135deg, #0D9488 0%, #0F766E 100%)',
      Icon: Sparkles,
      auth: true,
    },
    {
      id: 'pharmacy',
      title: 'Аптека + Allergy Guard',
      sub: `Цены в аптеках г. ${city} с защитой от аллергии`,
      gradient: 'linear-gradient(135deg, #0284C7 0%, #0369A1 100%)',
      Icon: Pill,
      auth: false,
    },
    {
      id: 'passport',
      title: 'Паспорт eDensaulyq',
      sub: 'Прививки, электронные больничные (ЭЛН) и ОСМС',
      gradient: 'linear-gradient(135deg, #059669 0%, #047857 100%)',
      Icon: ShieldCheck,
      auth: true,
    },
    {
      id: 'orders',
      title: 'Защита от приписок',
      sub: 'Оплата картой резервируется до подтверждения визита',
      gradient: 'linear-gradient(135deg, #7C3AED 0%, #5B21B6 100%)',
      Icon: Calendar,
      auth: true,
    },
  ];

  const TILES = [
    { id: 'paid-clinics', title: 'Платные клиники', sub: `г. ${city} · без направлений`, Icon: Building2, guestAllowed: true, tint: 'rgba(13,148,136,0.12)', color: '#0D9488' },
    { id: 'home-visit', title: 'Вызов на дом', sub: 'Врач и медсестра 40 мин', Icon: Ambulance, guestAllowed: false, tint: 'rgba(225,29,72,0.12)', color: '#E11D48' },
    { id: 'labs', title: 'Сдать анализы', sub: '21 вид · Кровь/Моча/Кал', Icon: FlaskConical, guestAllowed: true, tint: 'rgba(2,132,199,0.12)', color: '#0284C7' },
    { id: 'pharmacy', title: 'Аптека (Allergy Guard)', sub: `Лекарства в г. ${city}`, Icon: Pill, guestAllowed: true, tint: 'rgba(5,150,105,0.12)', color: '#059669' },
    { id: 'diary', title: 'Дневник здоровья', sub: 'Графики АД, пульса, сахара', Icon: Activity, guestAllowed: false, tint: 'rgba(217,119,6,0.12)', color: '#D97706' },
    { id: 'pillbox', title: 'Таблетница и Прививки', sub: 'Курс лекарств + eDensaulyq', Icon: HeartPulse, guestAllowed: false, tint: 'rgba(124,58,237,0.12)', color: '#7C3AED' },
    { id: 'my-polyclinic', title: 'Моя поликлиника', sub: 'Бесплатно по ИИН / ОСМС', Icon: Hospital, guestAllowed: false, tint: 'rgba(13,148,136,0.12)', color: '#0F766E' },
    { id: 'wallet', title: 'Карты и оплата', sub: 'Kaspi / Halyk / Visa + возвраты', Icon: CreditCard, guestAllowed: false, tint: 'rgba(15,23,42,0.10)', color: '#0F172A' },
    { id: 'messenger', title: 'Мессенджер', sub: 'Чат с врачом и клиникой', Icon: MessageSquareHeart, guestAllowed: false, tint: 'rgba(2,132,199,0.12)', color: '#0284C7' },
    { id: 'all-rubrics', title: 'Все сервисы', sub: 'Врачи, ОСМС, QR-проверка', Icon: LayoutGrid, guestAllowed: true, tint: 'rgba(100,116,139,0.12)', color: '#475569' },
  ];

  const handleTileClick = (tile) => {
    if (tile.id === 'all-rubrics') {
      setShowAllRubrics(true);
      return;
    }
    onOpenTile(tile.id, !tile.guestAllowed);
  };

  return (
    <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      {/* PREMIUM FLAGSHIP HERO CARD (Apple Health x Kaspi SuperApp) */}
      <section className="sana-hero-card">
        <div className="sana-hero-top">
          <div>
            <div className="sana-hero-eyebrow">
              {user ? `Sana Smart Clinic • г. ${city}` : `Добро пожаловать в Sana • г. ${city}`}
            </div>
            <h1 className="sana-hero-title">
              {user ? `Здравствуйте, ${user.fullName.split(' ')[0]}!` : 'Умная медицина Казахстана в одном окне'}
            </h1>
            <p className="sana-hero-sub">
              {user
                ? 'Клиники, вызов на дом, аптека с Allergy Guard, дневник здоровья и защита от приписок.'
                : 'Сравнивайте платные клиники, цены в аптеках и анализы. Войдите с ИИН для доступа к медкарте и Бэймаксу AI.'}
            </p>
          </div>

          {/* Health Score Ring + SOS Button */}
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, flexShrink: 0 }}>
            <div className="health-score-ring" title="Индекс здоровья Sana">
              <svg viewBox="0 0 64 64" width="64" height="64">
                <circle cx="32" cy="32" r="26" fill="none" stroke="rgba(255,255,255,0.18)" strokeWidth="6" />
                <circle
                  cx="32" cy="32" r="26" fill="none" stroke="#5EEAD4" strokeWidth="6"
                  strokeDasharray="163.3" strokeDashoffset="13" strokeLinecap="round"
                  transform="rotate(-90 32 32)"
                />
              </svg>
              <div className="health-score-val">
                <b>94</b>
                <span>индекс</span>
              </div>
            </div>
            <button type="button" className="sos-hero-btn" onClick={onOpenSos}>
              <PhoneCall size={16} />
              <span>SOS 103</span>
            </button>
          </div>
        </div>

        {/* Live Vitals Mini-Bar inside Hero */}
        <div className="hero-vitals-row">
          <button type="button" className="hero-vital-pill" onClick={() => onOpenTile('diary', true)}>
            <HeartPulse size={15} color="#FDA4AF" />
            <span>АД <b>119/78</b></span>
          </button>
          <button type="button" className="hero-vital-pill" onClick={() => onOpenTile('diary', true)}>
            <Activity size={15} color="#5EEAD4" />
            <span>Пульс <b>72</b></span>
          </button>
          <button type="button" className="hero-vital-pill" onClick={() => onOpenTile('pillbox', true)}>
            <Pill size={15} color="#C4B5FD" />
            <span>Таблетница <b>3 курса</b></span>
          </button>
          <button type="button" className="hero-vital-pill" onClick={() => onOpenTile('ai', true)}>
            <Sparkles size={15} color="#FDE68A" />
            <span>Спросить <b>Бэймакса AI</b></span>
          </button>
        </div>
      </section>

      {/* Horizontal Stories / Quick Banners */}
      <div className="banner-strip">
        {BANNERS.map(({ id, title, sub, gradient, Icon, auth }) => (
          <button
            key={id}
            type="button"
            className="quick-banner"
            style={{ background: gradient }}
            onClick={() => onOpenTile(id, auth)}
          >
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', width: '100%' }}>
              <div style={{ width: 34, height: 34, borderRadius: 10, background: 'rgba(255,255,255,0.2)', display: 'grid', placeItems: 'center' }}>
                <Icon size={18} color="#fff" />
              </div>
              <ChevronRight size={16} color="rgba(255,255,255,0.8)" />
            </div>
            <div style={{ textAlign: 'left', marginTop: 10 }}>
              <div style={{ fontWeight: 700, fontSize: 13.5, lineHeight: 1.25 }}>{title}</div>
              <div style={{ fontSize: 11.5, opacity: 0.88, marginTop: 3, lineHeight: 1.3 }}>{sub}</div>
            </div>
          </button>
        ))}
      </div>

      {/* SuperApp Elevated Service Grid */}
      <div>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
          <h2 style={{ fontSize: 17, fontWeight: 800 }}>Медицинские сервисы</h2>
          <button type="button" className="btn-secondary btn-sm" style={{ fontSize: 12 }} onClick={() => onOpenTile('doctors', false)}>
            Все врачи г. {city} <ChevronRight size={13} />
          </button>
        </div>
        <div className="damu-tile-grid">
          {TILES.map((tile) => {
            const Icon = tile.Icon;
            return (
              <button
                key={tile.id}
                type="button"
                className="card damu-tile"
                onClick={() => handleTileClick(tile)}
              >
                <div className="damu-tile-icon" style={{ background: tile.tint, color: tile.color }}>
                  <Icon size={22} />
                </div>
                <div style={{ textAlign: 'left', minWidth: 0 }}>
                  <div style={{ fontWeight: 700, fontSize: 14.2, color: 'var(--text)', lineHeight: 1.25 }}>{tile.title}</div>
                  <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 3, lineHeight: 1.3 }}>{tile.sub}</div>
                </div>
              </button>
            );
          })}
        </div>
      </div>

      {/* Current Events Section */}
      <div className="card" style={{ padding: 18 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h2 style={{ fontSize: 16.5, fontWeight: 800 }}>Текущие события</h2>
          <button
            type="button"
            className="btn-secondary btn-sm"
            style={{ fontSize: 12.5, padding: '6px 12px' }}
            onClick={() => onOpenTile('orders', true)}
          >
            Все заказы <ChevronRight size={14} />
          </button>
        </div>

        {user && upcomingAppt ? (
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12, padding: 14, borderRadius: 14, background: 'var(--accent-soft)', flexWrap: 'wrap' }}>
            <div>
              <div style={{ fontSize: 11.5, fontWeight: 700, color: 'var(--accent)', textTransform: 'uppercase' }}>
                Ближайший приём {upcomingAppt.queueTicket ? `• Талон ${upcomingAppt.queueTicket}` : ''}
              </div>
              <div style={{ fontWeight: 700, fontSize: 15, marginTop: 2 }}>{upcomingAppt.doctorName}</div>
              <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
                {upcomingAppt.doctorSpecialtyRu || upcomingAppt.doctorSpecialty} • Каб. {upcomingAppt.roomNumber} • {upcomingAppt.appointmentDate} в {String(upcomingAppt.startTime).slice(0, 5)}
              </div>
            </div>
            <button className="btn-primary btn-sm" onClick={() => onOpenTile('orders', true)}>
              Открыть запись
            </button>
          </div>
        ) : user && latestEvent ? (
          <div style={{ padding: 14, borderRadius: 14, background: 'var(--surface-subtle)' }}>
            <div style={{ fontWeight: 700, fontSize: 14 }}>{latestEvent.title}</div>
            <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 3 }}>{latestEvent.message}</div>
          </div>
        ) : (
          <div style={{ padding: '14px 8px', textAlign: 'center', color: 'var(--text-muted)', fontSize: 13.5 }}>
            <div>У вас нет новых событий</div>
            <div style={{ fontSize: 12.5, marginTop: 4 }}>
              {user
                ? 'Запишитесь в платную клинику, вызовите врача на дом или сдайте анализы — всё отобразится здесь.'
                : 'Войдите с ИИН, чтобы видеть записи, талоны живой очереди, прививки и результаты анализов.'}
            </div>
          </div>
        )}
      </div>

      {/* All Rubrics Modal */}
      {showAllRubrics && (
        <div className="modal-backdrop" onClick={() => setShowAllRubrics(false)}>
          <div className="modal-sheet" onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 14 }}>
              <h3 style={{ fontSize: 18, fontWeight: 800 }}>Все сервисы Sana</h3>
              <button className="btn-secondary btn-sm" onClick={() => setShowAllRubrics(false)} style={{ padding: 6 }}>
                <X size={17} />
              </button>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              {[
                { id: 'doctors', title: `Каталог врачей (${city})`, sub: 'Рейтинги, отзывы пациентов и запись', Icon: Stethoscope, auth: false },
                { id: 'osms', title: 'Пакет ГОБМП / ОСМС', sub: 'Статус страховки и правила прикрепления', Icon: ShieldCheck, auth: true },
                { id: 'emr', title: 'Мои данные (EMR)', sub: 'Аллергии, анализы и рецепты PDF+QR', Icon: FileHeart, auth: true },
                { id: 'ai', title: 'Бэймакс AI', sub: 'Триаж симптомов и расшифровка анализов', Icon: Sparkles, auth: true },
                { id: 'orders', title: 'Мои заказы и приёмы', sub: 'Защита от приписок и возвраты', Icon: ClipboardList, auth: true },
                { id: 'verify-qr', title: 'Проверка подлинности QR-справки', sub: 'Демо-проверка 075/у (SANA-CERT-2026B2)', Icon: QrCode, auth: false },
              ].map(({ id, title, sub, Icon, auth }) => (
                <button
                  key={id}
                  type="button"
                  className="card other-list-item"
                  onClick={() => {
                    setShowAllRubrics(false);
                    if (id === 'verify-qr') onOpenVerifyQuick('SANA-CERT-2026B2');
                    else onOpenTile(id, auth);
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                    <div style={{ width: 38, height: 38, borderRadius: 11, background: 'var(--accent-soft)', color: 'var(--accent)', display: 'grid', placeItems: 'center' }}>
                      <Icon size={18} />
                    </div>
                    <div style={{ textAlign: 'left' }}>
                      <div style={{ fontWeight: 700, fontSize: 14 }}>{title}</div>
                      <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>{sub}</div>
                    </div>
                  </div>
                  <ChevronRight size={16} color="var(--text-muted)" />
                </button>
              ))}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
