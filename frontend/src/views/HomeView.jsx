import React, { useState } from 'react';
import {
  Building2,
  Hospital,
  ShieldCheck,
  FileHeart,
  FlaskConical,
  MessageSquareHeart,
  Wallet,
  LayoutGrid,
  Sparkles,
  Calendar,
  ChevronRight,
  Stethoscope,
  QrCode,
  ClipboardList,
  X,
} from 'lucide-react';

export function HomeView({
  city,
  user,
  appointments = [],
  notifications = [],
  onOpenTile,
  onOpenVerifyQuick,
}) {
  const [showAllRubrics, setShowAllRubrics] = useState(false);

  const upcomingAppt = appointments.find((a) => a.status !== 'CANCELLED' && a.status !== 'COMPLETED');
  const latestEvent = notifications[0];

  const BANNERS = [
    {
      id: 'osms',
      title: 'Статус ОСМС / ГОБМП',
      sub: user ? 'ЗАСТРАХОВАН · Правила прикрепления' : 'Войдите, чтобы проверить статус',
      gradient: 'linear-gradient(135deg, #0D9488 0%, #0F766E 100%)',
      Icon: ShieldCheck,
    },
    {
      id: 'profile',
      title: 'Проверьте личные данные и ИИН',
      sub: user?.iin ? `ИИН: ${user.iin}` : 'Авто-EMR и семейный профиль',
      gradient: 'linear-gradient(135deg, #0284C7 0%, #0369A1 100%)',
      Icon: FileHeart,
    },
    {
      id: 'orders',
      title: 'Отслеживайте приёмы и анализы',
      sub: 'Защита оплаты и от фиктивных приписок',
      gradient: 'linear-gradient(135deg, #059669 0%, #047857 100%)',
      Icon: Calendar,
    },
    {
      id: 'ai',
      title: 'Спросить Бэймакса AI',
      sub: 'Разбор симптомов, анализов и подбор врача',
      gradient: 'linear-gradient(135deg, #0F172A 0%, #1E293B 100%)',
      Icon: Sparkles,
    },
  ];

  const TILES = [
    {
      id: 'paid-clinics',
      title: 'Платные клиники',
      sub: `г. ${city} · без прикрепления`,
      Icon: Building2,
      guestAllowed: true,
    },
    {
      id: 'my-polyclinic',
      title: 'Моя поликлиника',
      sub: 'Бесплатно по ИИН',
      Icon: Hospital,
      guestAllowed: false,
    },
    {
      id: 'osms',
      title: 'Пакет ГОБМП / ОСМС',
      sub: 'Статус и правила',
      Icon: ShieldCheck,
      guestAllowed: false,
    },
    {
      id: 'emr',
      title: 'Мои данные',
      sub: 'EMR, аллергии, PDF+QR',
      Icon: FileHeart,
      guestAllowed: false,
    },
    {
      id: 'labs',
      title: 'Сдать анализы',
      sub: 'Кровь, моча, кал, слюна',
      Icon: FlaskConical,
      guestAllowed: true,
    },
    {
      id: 'messenger',
      title: 'Мессенджер',
      sub: 'Чат с клиникой и врачом',
      Icon: MessageSquareHeart,
      guestAllowed: false,
    },
    {
      id: 'wallet',
      title: 'Кошелёк',
      sub: 'Оплата и возвраты в ₸',
      Icon: Wallet,
      guestAllowed: false,
    },
    {
      id: 'all-rubrics',
      title: 'Все рубрики',
      sub: 'Врачи, AI, QR-проверка',
      Icon: LayoutGrid,
      guestAllowed: true,
    },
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
      {/* Horizontal Quick Banner Carousel (DamuMed style, elevated Sana aesthetics) */}
      <div className="banner-strip">
        {BANNERS.map(({ id, title, sub, gradient, Icon }) => (
          <button
            key={id}
            type="button"
            className="quick-banner"
            style={{ background: gradient }}
            onClick={() => onOpenTile(id, true)}
          >
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', width: '100%' }}>
              <div style={{ width: 34, height: 34, borderRadius: 10, background: 'rgba(255,255,255,0.2)', display: 'grid', placeItems: 'center' }}>
                <Icon size={18} color="#fff" />
              </div>
              <ChevronRight size={16} color="rgba(255,255,255,0.8)" />
            </div>
            <div style={{ textAlign: 'left', marginTop: 10 }}>
              <div style={{ fontWeight: 700, fontSize: 13.5, lineHeight: 1.25 }}>{title}</div>
              <div style={{ fontSize: 11.5, opacity: 0.86, marginTop: 3, lineHeight: 1.3 }}>{sub}</div>
            </div>
          </button>
        ))}
      </div>

      {/* Clean 2-Column DamuMed-inspired Service Tile Grid */}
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
              <div className="damu-tile-icon">
                <Icon size={22} />
              </div>
              <div style={{ textAlign: 'left', minWidth: 0 }}>
                <div style={{ fontWeight: 700, fontSize: 14.5, color: 'var(--text)', lineHeight: 1.25 }}>{tile.title}</div>
                <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 3, lineHeight: 1.3 }}>{tile.sub}</div>
              </div>
            </button>
          );
        })}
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
            Перейти <ChevronRight size={14} />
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
                ? 'Запишитесь в платную клинику или сдайте анализы — все статусы появятся здесь.'
                : 'Войдите с ИИН, чтобы видеть записи, талоны живой очереди и готовность анализов.'}
            </div>
          </div>
        )}
      </div>

      {/* All Rubrics Sheet Modal */}
      {showAllRubrics && (
        <div className="modal-backdrop" onClick={() => setShowAllRubrics(false)}>
          <div className="modal-sheet" onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 14 }}>
              <h3 style={{ fontSize: 18 }}>Все рубрики Sana</h3>
              <button className="btn-secondary btn-sm" onClick={() => setShowAllRubrics(false)} style={{ padding: 6 }}>
                <X size={17} />
              </button>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              {[
                { id: 'doctors', title: `Врачи города ${city}`, sub: 'Поиск по специальности и рейтингу', Icon: Stethoscope, auth: false },
                { id: 'ai', title: 'Бэймакс AI', sub: 'Триаж симптомов и расшифровка анализов', Icon: Sparkles, auth: true },
                { id: 'orders', title: 'Мои заказы и приёмы', sub: 'История визитов и защита от приписок', Icon: ClipboardList, auth: true },
                { id: 'labs-results', title: 'Результаты анализов и PDF', sub: 'Кровь, моча, кал, слюна с QR-кодом', Icon: FlaskConical, auth: true },
                { id: 'verify-qr', title: 'Проверка подлинности QR-справки', sub: 'Демо-проверка справки 075/у (SANA-CERT-2026B2)', Icon: QrCode, auth: false },
              ].map(({ id, title, sub, Icon, auth }) => (
                <button
                  key={id}
                  type="button"
                  className="card other-list-item"
                  onClick={() => {
                    setShowAllRubrics(false);
                    if (id === 'verify-qr') {
                      onOpenVerifyQuick('SANA-CERT-2026B2');
                    } else {
                      onOpenTile(id, auth);
                    }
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
