import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import {
  Home,
  Stethoscope,
  Sparkles,
  FileHeart,
  Settings,
  Bell,
  Radio,
  ClipboardList,
  ShieldCheck,
  Pill,
  X,
} from 'lucide-react';
import { apiFetch, getStoredToken, setStoredToken } from './lib/api';
import { TRANSLATIONS } from './lib/i18n';
import { SanaLogo } from './components/SanaLogo';
import { Avatar } from './components/Avatar';
import { BookingModal } from './components/BookingModal';
import { NotificationsModal } from './components/NotificationsModal';
import { VerifyPage } from './components/VerifyPage';
import { SplashScreen } from './components/SplashScreen';
import { AuthScreen } from './components/AuthScreen';
import { BaymaxMascot } from './components/BaymaxMascot';
import { HomeView } from './views/HomeView';
import { DoctorsView } from './views/DoctorsView';
import { SanaAiView } from './views/SanaAiView';
import { EmrView } from './views/EmrView';
import { DoctorWorkspaceView } from './views/DoctorWorkspaceView';
import { AdminView } from './views/AdminView';
import { SettingsView } from './views/SettingsView';

function parseVerifyCodeFromUrl() {
  const match = window.location.pathname.match(/^\/verify\/([^/]+)$/);
  return match ? decodeURIComponent(match[1]) : null;
}

export default function App() {
  const [theme, setTheme] = useState(() => localStorage.getItem('sana_theme') || 'light');
  const [lang, setLang] = useState(() => localStorage.getItem('sana_lang') || 'ru');
  const [user, setUser] = useState(null);
  const [authReady, setAuthReady] = useState(false);
  const [tab, setTab] = useState('home');
  const [verifyCode, setVerifyCode] = useState(() => parseVerifyCodeFromUrl());
  const [showSplash, setShowSplash] = useState(() => {
    if (parseVerifyCodeFromUrl()) return false;
    try {
      return !sessionStorage.getItem('sana_splash_seen');
    } catch {
      return false;
    }
  });

  const [doctors, setDoctors] = useState([]);
  const [appointments, setAppointments] = useState([]);
  const [liveQueue, setLiveQueue] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [wsConnected, setWsConnected] = useState(false);

  const [doctorSearchQuery, setDoctorSearchQuery] = useState('');
  const [aiInitialPrompt, setAiInitialPrompt] = useState('');
  const [bookingDoctor, setBookingDoctor] = useState(null);
  const [showNotifModal, setShowNotifModal] = useState(false);
  const [toast, setToast] = useState(null);
  const toastTimer = useRef(null);

  const t = TRANSLATIONS[lang] || TRANSLATIONS.ru;

  const showToast = useCallback((title, message) => {
    setToast({ title, message });
    clearTimeout(toastTimer.current);
    toastTimer.current = setTimeout(() => setToast(null), 5000);
  }, []);

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('sana_theme', theme);
  }, [theme]);

  useEffect(() => {
    localStorage.setItem('sana_lang', lang);
  }, [lang]);

  useEffect(() => {
    const onPop = () => setVerifyCode(parseVerifyCodeFromUrl());
    window.addEventListener('popstate', onPop);
    return () => window.removeEventListener('popstate', onPop);
  }, []);

  const openVerify = (code) => {
    window.history.pushState({}, '', `/verify/${encodeURIComponent(code)}`);
    setVerifyCode(code);
  };

  const closeVerify = () => {
    window.history.pushState({}, '', '/');
    setVerifyCode(null);
  };

  const refreshPublicData = useCallback(async () => {
    const [docs, queue] = await Promise.all([
      apiFetch('/doctors'),
      apiFetch('/queue/live'),
    ]);
    setDoctors(docs || []);
    setLiveQueue(queue || []);
  }, []);

  const refreshPrivateData = useCallback(async () => {
    if (!getStoredToken()) return;
    const [appts, notifs] = await Promise.all([
      apiFetch('/appointments/my'),
      apiFetch('/queue/notifications'),
    ]);
    setAppointments(appts || []);
    setNotifications(notifs || []);
  }, []);

  // Bootstrap session: restore saved JWT only — no anonymous auto-login (mandatory AuthScreen gate)
  useEffect(() => {
    refreshPublicData().catch(() => {});

    const initAuth = async () => {
      try {
        const token = getStoredToken();
        if (token) {
          try {
            const me = await apiFetch('/auth/me');
            setUser(me);
            if (me.role === 'DOCTOR') setTab('reception');
            else if (me.role === 'ADMIN') setTab('admin');
            await refreshPrivateData();
            return;
          } catch {
            setStoredToken(null);
          }
        }
      } finally {
        setAuthReady(true);
      }
    };
    initAuth();
  }, [refreshPublicData, refreshPrivateData]);

  // Real-time STOMP WebSocket connection for Live Queue & Instant Notifications
  useEffect(() => {
    const client = new Client({
      webSocketFactory: () => new SockJS('/ws'),
      reconnectDelay: 4000,
      onConnect: () => {
        setWsConnected(true);
        client.subscribe('/topic/queue', (msg) => {
          try {
            const event = JSON.parse(msg.body);
            refreshPublicData().catch(() => {});
            refreshPrivateData().catch(() => {});
            if (event.eventType === 'PATIENT_CALLED' && user && event.patientId === user.id) {
              showToast('Вас приглашает врач!', event.message);
            }
          } catch {}
        });

        if (user) {
          client.subscribe(`/topic/notifications/${user.id}`, (msg) => {
            try {
              const notif = JSON.parse(msg.body);
              setNotifications((prev) => [notif, ...prev]);
              showToast(notif.title, notif.message);
              refreshPrivateData().catch(() => {});
            } catch {}
          });
        }
      },
      onDisconnect: () => setWsConnected(false),
      onStompError: () => setWsConnected(false),
    });

    client.activate();
    return () => {
      client.deactivate();
    };
  }, [user, refreshPublicData, refreshPrivateData, showToast]);

  const handleAuthSuccess = async (res) => {
    sessionStorage.removeItem('sana_logged_out');
    setStoredToken(res.accessToken);
    setUser(res.user);
    if (res.user.role === 'DOCTOR') setTab('reception');
    else if (res.user.role === 'ADMIN') setTab('admin');
    else setTab('home');
    await Promise.all([refreshPublicData(), refreshPrivateData()]);
    showToast('Добро пожаловать!', `${res.user.fullName} (${res.user.role})`);
  };

  const handleLogout = () => {
    sessionStorage.setItem('sana_logged_out', '1');
    setStoredToken(null);
    setUser(null);
    setAppointments([]);
    setNotifications([]);
    setTab('home');
    showToast('Вы вышли', 'Сессия завершена.');
  };

  const handleOneClickBook = async (aiDoc) => {
    if (!user) {
      setTab('settings');
      return;
    }
    try {
      const appt = await apiFetch('/appointments', {
        method: 'POST',
        body: {
          doctorId: aiDoc.doctorId,
          appointmentDate: aiDoc.nextAvailableDate,
          startTime: `${aiDoc.nextAvailableTime}:00`,
          reason: 'Запись по рекомендации Sana AI',
        },
      });
      await Promise.all([refreshPublicData(), refreshPrivateData()]);
      showToast(
        'Запись оформлена в 1 клик!',
        `${appt.doctorName} • ${appt.appointmentDate} в ${appt.startTime?.slice(0, 5)}${appt.queueTicket ? ` • Талон ${appt.queueTicket}` : ''}`
      );
      setTab('home');
    } catch (err) {
      showToast('Не удалось записаться', err.message);
    }
  };

  const handleCheckIn = async (id) => {
    try {
      const appt = await apiFetch(`/appointments/${id}/check-in`, { method: 'POST' });
      await Promise.all([refreshPublicData(), refreshPrivateData()]);
      showToast('Вы в живой очереди!', `Ваш талон: ${appt.queueTicket}`);
    } catch (err) {
      showToast('Ошибка', err.message);
    }
  };

  const handleCancelAppointment = async (id) => {
    try {
      await apiFetch(`/appointments/${id}/cancel`, { method: 'POST' });
      await Promise.all([refreshPublicData(), refreshPrivateData()]);
      showToast('Запись отменена', 'Слот снова доступен в расписании.');
    } catch (err) {
      showToast('Ошибка', err.message);
    }
  };

  const handleCallPatient = async (id) => {
    try {
      const appt = await apiFetch(`/appointments/${id}/call`, { method: 'POST' });
      await Promise.all([refreshPublicData(), refreshPrivateData()]);
      showToast('Пациент приглашён!', `Талон ${appt.queueTicket} вызван в каб. ${appt.roomNumber} (WebSocket отправлен).`);
    } catch (err) {
      showToast('Ошибка', err.message);
    }
  };

  const handleCompleteAppointment = async (id) => {
    try {
      await apiFetch(`/appointments/${id}/status`, {
        method: 'PATCH',
        body: { status: 'COMPLETED', doctorNotes: 'Осмотр проведён, рекомендации выданы.' },
      });
      await Promise.all([refreshPublicData(), refreshPrivateData()]);
      showToast('Приём завершён', 'История визита сохранена в медкарте пациента.');
    } catch (err) {
      showToast('Ошибка', err.message);
    }
  };

  const unreadCount = useMemo(() => notifications.filter((n) => !n.readFlag).length, [notifications]);

  // Role-adaptive bottom navigation tabs (always 5 slots with central Sana AI button)
  const navItems = useMemo(() => {
    if (user?.role === 'DOCTOR') {
      return [
        { id: 'reception', label: t.navReception, icon: ClipboardList },
        { id: 'queue', label: t.navQueue, icon: Radio },
        { id: 'ai', label: t.navAi, icon: Sparkles, isAi: true },
        { id: 'prescriptions', label: t.navRx, icon: Pill },
        { id: 'settings', label: t.navSettings, icon: Settings },
      ];
    }
    if (user?.role === 'ADMIN') {
      return [
        { id: 'admin', label: t.navAdmin, icon: ShieldCheck },
        { id: 'queue', label: t.navQueue, icon: Radio },
        { id: 'ai', label: t.navAi, icon: Sparkles, isAi: true },
        { id: 'doctors', label: t.navDoctors, icon: Stethoscope },
        { id: 'settings', label: t.navSettings, icon: Settings },
      ];
    }
    return [
      { id: 'home', label: t.navHome, icon: Home },
      { id: 'doctors', label: t.navDoctors, icon: Stethoscope },
      { id: 'ai', label: t.navAi, icon: Sparkles, isAi: true },
      { id: 'emr', label: t.navEmr, icon: FileHeart },
      { id: 'settings', label: t.navSettings, icon: Settings },
    ];
  }, [user, t]);

  if (verifyCode) {
    return (
      <>
        <div className="ambient-canvas">
          <div className="ambient-orb ambient-orb-1" />
          <div className="ambient-orb ambient-orb-2" />
        </div>
        <div className="app-shell">
          <VerifyPage code={verifyCode} onBack={closeVerify} />
        </div>
      </>
    );
  }

  if (showSplash) {
    return <SplashScreen subtitle={t.brandSub} onFinish={() => setShowSplash(false)} />;
  }

  if (!authReady) {
    return (
      <div className="ambient-canvas">
        <div className="ambient-orb ambient-orb-1" />
        <div className="ambient-orb ambient-orb-2" />
      </div>
    );
  }

  if (!user) {
    return (
      <>
        <div className="ambient-canvas">
          <div className="ambient-orb ambient-orb-1" />
          <div className="ambient-orb ambient-orb-2" />
        </div>
        <AuthScreen
          t={t}
          lang={lang}
          setLang={setLang}
          theme={theme}
          setTheme={setTheme}
          onAuthSuccess={handleAuthSuccess}
        />
      </>
    );
  }

  return (
    <>
      {/* Subtle GPU Breathing Ambient Background */}
      <div className="ambient-canvas">
        <div className="ambient-orb ambient-orb-1" />
        <div className="ambient-orb ambient-orb-2" />
      </div>

      <div className="app-shell">
        {/* Clean Minimal Compact Header — No Burger Menu */}
        <header className="app-header">
          <div className="app-header-inner">
            <button
              onClick={() => setTab(user?.role === 'DOCTOR' ? 'reception' : user?.role === 'ADMIN' ? 'admin' : 'home')}
              style={{ display: 'flex', alignItems: 'center', gap: 10, textAlign: 'left' }}
            >
              <SanaLogo size={34} />
              <div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <span className="brand-font" style={{ fontWeight: 800, fontSize: 18, letterSpacing: '-0.03em' }}>
                    Sana
                  </span>
                  {wsConnected && (
                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5, fontSize: 11, fontWeight: 700, color: 'var(--accent)', padding: '2px 7px', borderRadius: 999, background: 'var(--accent-soft)' }}>
                      <span className="live-dot" style={{ width: 6, height: 6 }} />
                      {t.liveConnected}
                    </span>
                  )}
                </div>
                <div style={{ fontSize: 11.5, color: 'var(--text-muted)', marginTop: -1 }}>{t.brandSub}</div>
              </div>
            </button>

            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <button
                onClick={() => setShowNotifModal(true)}
                aria-label="Live queue & notifications"
                style={{
                  position: 'relative',
                  display: 'inline-flex',
                  alignItems: 'center',
                  gap: 6,
                  padding: '8px 12px',
                  borderRadius: 14,
                  background: 'var(--surface-subtle)',
                  border: '1px solid var(--border)',
                  fontSize: 12.5,
                  fontWeight: 600,
                }}
              >
                <Bell size={16} color="var(--text)" />
                <span style={{ color: 'var(--text-secondary)' }}>{liveQueue.length}</span>
                {unreadCount > 0 && (
                  <span
                    style={{
                      position: 'absolute',
                      top: -4,
                      right: -4,
                      minWidth: 18,
                      height: 18,
                      borderRadius: 999,
                      background: 'var(--danger)',
                      color: '#fff',
                      fontSize: 10.5,
                      fontWeight: 800,
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'center',
                      padding: '0 4px',
                    }}
                  >
                    {unreadCount}
                  </span>
                )}
              </button>

              <button
                onClick={() => setTab('settings')}
                style={{ display: 'flex', alignItems: 'center', gap: 8, padding: 2, borderRadius: 14 }}
                title={user ? user.fullName : 'Войти'}
              >
                <Avatar src={user?.avatarUrl} name={user?.fullName || 'Guest'} size={36} />
              </button>
            </div>
          </div>
        </header>

        {/* Live Toast Banner */}
        {toast && (
          <div className="toast-banner">
            <div style={{ width: 10, height: 10, borderRadius: 99, background: 'var(--accent)', marginTop: 5, flexShrink: 0 }} />
            <div style={{ flex: 1 }}>
              <div style={{ fontWeight: 700, fontSize: 14 }}>{toast.title}</div>
              <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 2 }}>{toast.message}</div>
            </div>
            <button onClick={() => setToast(null)} style={{ color: 'var(--text-muted)' }}>
              <X size={16} />
            </button>
          </div>
        )}

        {/* Main Screen Container (padded bottom for dock) */}
        <main className="app-main">
          {tab === 'home' && (
            <HomeView
              t={t}
              lang={lang}
              user={user}
              doctors={doctors}
              appointments={appointments}
              liveQueue={liveQueue}
              onSearchDoctors={(q) => {
                setDoctorSearchQuery(q);
                setTab('doctors');
              }}
              onAskAi={(prompt) => {
                setAiInitialPrompt(prompt);
                setTab('ai');
              }}
              onSelectDoctor={setBookingDoctor}
              onCheckIn={handleCheckIn}
              onCancelAppointment={handleCancelAppointment}
              onGoDoctors={() => setTab('doctors')}
              onGoEmr={() => setTab('emr')}
            />
          )}

          {tab === 'doctors' && (
            <DoctorsView
              t={t}
              lang={lang}
              doctors={doctors}
              initialQuery={doctorSearchQuery}
              onSelectDoctor={setBookingDoctor}
            />
          )}

          {tab === 'ai' && (
            <SanaAiView
              t={t}
              lang={lang}
              user={user}
              initialPrompt={aiInitialPrompt}
              onClearInitialPrompt={() => setAiInitialPrompt('')}
              onOneClickBook={handleOneClickBook}
              onRequireAuth={() => setTab('settings')}
            />
          )}

          {tab === 'emr' && (
            <EmrView
              t={t}
              user={user}
              appointments={appointments}
              onOpenVerify={openVerify}
              onNotify={showToast}
              onRequireAuth={() => setTab('settings')}
            />
          )}

          {(tab === 'reception' || tab === 'queue' || tab === 'prescriptions') && (
            <DoctorWorkspaceView
              mode={tab}
              t={t}
              appointments={appointments}
              liveQueue={liveQueue}
              onCallPatient={handleCallPatient}
              onCompleteAppointment={handleCompleteAppointment}
              onOpenVerify={openVerify}
              onNotify={showToast}
            />
          )}

          {tab === 'admin' && <AdminView onOpenVerify={openVerify} />}

          {tab === 'settings' && (
            <SettingsView
              t={t}
              theme={theme}
              setTheme={setTheme}
              lang={lang}
              setLang={setLang}
              user={user}
              onAuthSuccess={handleAuthSuccess}
              onLogout={handleLogout}
              onProfileUpdated={(u) => setUser(u)}
              onNotify={showToast}
            />
          )}
        </main>

        {/* Floating Talking Baymax Medical Assistant */}
        <BaymaxMascot
          tab={tab}
          userRole={user?.role}
          lang={lang}
          hidden={tab === 'ai'}
          onOpenAi={() => setTab('ai')}
        />

        {/* Floating Translucent Bottom Navigation Dock */}
        <nav className="bottom-dock-wrap" aria-label="Main navigation">
          <div className="bottom-dock">
            {navItems.map((item) => {
              const Icon = item.icon;
              const active = tab === item.id;
              if (item.isAi) {
                return (
                  <button
                    key={item.id}
                    className={`dock-ai-btn ${active ? 'active' : ''}`}
                    onClick={() => setTab(item.id)}
                  >
                    <Icon size={19} />
                    <span>{item.label}</span>
                  </button>
                );
              }
              return (
                <button
                  key={item.id}
                  className={`dock-item ${active ? 'active' : ''}`}
                  onClick={() => setTab(item.id)}
                >
                  <Icon size={19} />
                  <span>{item.label}</span>
                </button>
              );
            })}
          </div>
        </nav>

        {/* Booking Modal */}
        {bookingDoctor && (
          <BookingModal
            doctor={bookingDoctor}
            user={user}
            lang={lang}
            onClose={() => setBookingDoctor(null)}
            onRequireAuth={() => {
              setBookingDoctor(null);
              setTab('settings');
            }}
            onBooked={async (appt) => {
              setBookingDoctor(null);
              await Promise.all([refreshPublicData(), refreshPrivateData()]);
              showToast(
                'Запись подтверждена!',
                `${appt.doctorName} • ${appt.appointmentDate} в ${appt.startTime?.slice(0, 5)}${appt.queueTicket ? ` • Талон ${appt.queueTicket}` : ''}`
              );
            }}
          />
        )}

        {/* Notifications & Live Queue Modal */}
        {showNotifModal && (
          <NotificationsModal
            notifications={notifications}
            liveQueue={liveQueue}
            onMarkRead={async () => {
              if (!user) return;
              await apiFetch('/queue/notifications/read-all', { method: 'POST' });
              setNotifications((prev) => prev.map((n) => ({ ...n, readFlag: true })));
            }}
            onClose={() => setShowNotifModal(false)}
          />
        )}
      </div>
    </>
  );
}
