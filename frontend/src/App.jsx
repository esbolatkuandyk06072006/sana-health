import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import {
  Home,
  FileHeart,
  Heart,
  ClipboardList,
  MoreHorizontal,
  MapPin,
  LogIn,
  Wallet,
  Bell,
  ShieldCheck,
  Stethoscope,
  X,
  LocateFixed,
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
import { ClinicsView } from './views/ClinicsView';
import { LabsView } from './views/LabsView';
import { WalletView } from './views/WalletView';
import { OrdersView } from './views/OrdersView';
import { FavoritesView } from './views/FavoritesView';
import { MessengerView } from './views/MessengerView';
import { OtherView } from './views/OtherView';
import { HealthDiaryView } from './views/HealthDiaryView';
import { HomeVisitView } from './views/HomeVisitView';
import { PharmacyView } from './views/PharmacyView';
import { PillboxPassportView } from './views/PillboxPassportView';

const CITIES = ['Алматы', 'Астана', 'Шымкент', 'Тараз', 'Караганда', 'Актобе'];

function parseVerifyCodeFromUrl() {
  const match = window.location.pathname.match(/^\/verify\/([^/]+)$/);
  return match ? decodeURIComponent(match[1]) : null;
}

export default function App() {
  const [theme, setTheme] = useState(() => localStorage.getItem('sana_theme') || 'light');
  const [lang, setLang] = useState(() => localStorage.getItem('sana_lang') || 'ru');
  const [city, setCity] = useState(() => localStorage.getItem('sana_city') || 'Алматы');
  const [festiveMode, setFestiveMode] = useState(() => localStorage.getItem('sana_festive') !== 'false');
  const [accessibilityLarge, setAccessibilityLarge] = useState(() => localStorage.getItem('sana_a11y') === 'large');

  const [user, setUser] = useState(null);
  const [authReady, setAuthReady] = useState(false);
  const [showAuthModal, setShowAuthModal] = useState(false);
  const [pendingAction, setPendingAction] = useState(null);

  // Navigation screen state
  const [tab, setTab] = useState('home');
  const [otherSubPage, setOtherSubPage] = useState(null);
  const [labsInitialSubTab, setLabsInitialSubTab] = useState('order');
  const [labsPreselectedClinic, setLabsPreselectedClinic] = useState(null);
  const [pillboxInitialTab, setPillboxInitialTab] = useState('pillbox');
  const [showCityModal, setShowCityModal] = useState(false);
  const [showSosModal, setShowSosModal] = useState(false);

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
  const [favorites, setFavorites] = useState([]);
  const [wallet, setWallet] = useState(null);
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
    localStorage.setItem('sana_city', city);
  }, [city]);

  useEffect(() => {
    localStorage.setItem('sana_festive', festiveMode ? 'true' : 'false');
  }, [festiveMode]);

  useEffect(() => {
    document.documentElement.setAttribute('data-accessibility', accessibilityLarge ? 'large' : 'normal');
    localStorage.setItem('sana_a11y', accessibilityLarge ? 'large' : 'normal');
  }, [accessibilityLarge]);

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

  const refreshPublicData = useCallback(async (targetCity = city) => {
    const [docs, queue] = await Promise.all([
      apiFetch(`/doctors?city=${encodeURIComponent(targetCity)}`),
      apiFetch('/queue/live'),
    ]);
    setDoctors(docs || []);
    setLiveQueue(queue || []);
  }, [city]);

  const refreshPrivateData = useCallback(async () => {
    if (!getStoredToken()) return;
    const [appts, notifs, favs, w] = await Promise.all([
      apiFetch('/appointments/my').catch(() => []),
      apiFetch('/queue/notifications').catch(() => []),
      apiFetch('/favorites').catch(() => []),
      apiFetch('/wallet').catch(() => null),
    ]);
    setAppointments(appts || []);
    setNotifications(notifs || []);
    setFavorites(favs || []);
    setWallet(w);
  }, []);

  // Bootstrap session cleanly — guest mode allowed if no saved JWT!
  useEffect(() => {
    refreshPublicData(city).catch(() => {});

    const initAuth = async () => {
      try {
        const token = getStoredToken();
        if (token) {
          try {
            const me = await apiFetch('/auth/me');
            setUser(me);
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
  }, []);

  useEffect(() => {
    refreshPublicData(city).catch(() => {});
  }, [city, refreshPublicData]);

  // Real-time STOMP WebSocket connection
  useEffect(() => {
    const client = new Client({
      webSocketFactory: () => new SockJS('/ws'),
      reconnectDelay: 4000,
      onConnect: () => {
        setWsConnected(true);
        client.subscribe('/topic/queue', () => {
          refreshPublicData(city).catch(() => {});
          refreshPrivateData().catch(() => {});
        });
        if (user?.id) {
          client.subscribe(`/topic/notifications/${user.id}`, (frame) => {
            try {
              const evt = JSON.parse(frame.body);
              showToast(evt.title || 'Уведомление Sana', evt.message || '');
              refreshPrivateData().catch(() => {});
            } catch {
              refreshPrivateData().catch(() => {});
            }
          });
        }
      },
      onDisconnect: () => setWsConnected(false),
    });
    client.activate();
    return () => {
      client.deactivate();
    };
  }, [user?.id, city, refreshPublicData, refreshPrivateData, showToast]);

  const requireAuth = useCallback((afterLoginCallback = null) => {
    setPendingAction(() => afterLoginCallback);
    setShowAuthModal(true);
  }, []);

  const handleAuthenticated = async (loggedInUser) => {
    setUser(loggedInUser);
    setShowAuthModal(false);
    await refreshPrivateData();
    await refreshPublicData(city);
    showToast('Добро пожаловать в Sana', `${loggedInUser.fullName} · Вход выполнен`);
    if (pendingAction) {
      const fn = pendingAction;
      setPendingAction(null);
      fn();
    } else if (loggedInUser.role === 'DOCTOR') {
      setTab('reception');
    } else if (loggedInUser.role === 'ADMIN') {
      setTab('admin');
    }
  };

  const handleLogout = () => {
    setStoredToken(null);
    setUser(null);
    setAppointments([]);
    setNotifications([]);
    setFavorites([]);
    setWallet(null);
    setTab('home');
    setOtherSubPage(null);
    showToast('Вы вышли из аккаунта', 'Включён гостевой режим.');
  };

  const handleToggleFavorite = async (itemType, itemId, title, subtitle) => {
    if (!user) return requireAuth();
    const existing = favorites.find((f) => f.itemType === itemType && f.itemId === itemId);
    try {
      if (existing) {
        await apiFetch(`/favorites/${existing.id}`, { method: 'DELETE' });
        setFavorites((prev) => prev.filter((f) => f.id !== existing.id));
        showToast('Удалено из избранного', title);
      } else {
        const added = await apiFetch('/favorites', {
          method: 'POST',
          body: { itemType, itemId, title, subtitle },
        });
        setFavorites((prev) => [added, ...prev]);
        showToast('Добавлено в избранное', title);
      }
    } catch (e) {
      showToast('Ошибка', e.message);
    }
  };

  const handleRemoveFavorite = async (id) => {
    try {
      await apiFetch(`/favorites/${id}`, { method: 'DELETE' });
      setFavorites((prev) => prev.filter((f) => f.id !== id));
    } catch (e) {
      showToast('Ошибка', e.message);
    }
  };

  const handleOpenTile = (tileId, needsAuth = false) => {
    const navigate = () => {
      setOtherSubPage(null);
      if (tileId === 'profile') {
        setOtherSubPage('profile');
        setTab('other');
      } else if (tileId === 'labs-results') {
        setLabsInitialSubTab('results');
        setTab('labs');
      } else if (tileId === 'labs') {
        setLabsInitialSubTab('order');
        setLabsPreselectedClinic(null);
        setTab('labs');
      } else if (tileId === 'passport') {
        setPillboxInitialTab('passport');
        setTab('pillbox');
      } else if (tileId === 'pillbox') {
        setPillboxInitialTab('pillbox');
        setTab('pillbox');
      } else {
        setTab(tileId);
      }
      window.scrollTo({ top: 0, behavior: 'smooth' });
    };

    if (needsAuth && !user) {
      requireAuth(navigate);
    } else {
      navigate();
    }
  };

  const handleAutoDetectCity = () => {
    if (!navigator.geolocation) {
      setCity('Алматы');
      setShowCityModal(false);
      showToast('Город определён', 'Выбран город Алматы');
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        const { latitude, longitude } = pos.coords;
        let detected = 'Алматы';
        if (latitude > 50.5) detected = 'Астана';
        else if (latitude > 49.0 && longitude > 71.0) detected = 'Караганда';
        else if (longitude < 60.0) detected = 'Актобе';
        else if (longitude < 70.3 && latitude < 43.0) detected = 'Шымкент';
        else if (longitude >= 70.3 && longitude <= 72.5 && latitude < 44.0) detected = 'Тараз';
        setCity(detected);
        setShowCityModal(false);
        showToast('Город определён автоматически', `Выбран г. ${detected}`);
      },
      () => {
        setCity('Тараз');
        setShowCityModal(false);
        showToast('Автоопределение города', 'Установлен г. Тараз (вы можете выбрать любой город вручную).');
      },
      { timeout: 3500 }
    );
  };

  const handleOneClickAiBook = async (recDoctor) => {
    if (!user) return requireAuth();
    try {
      const appt = await apiFetch('/appointments', {
        method: 'POST',
        body: {
          doctorId: recDoctor.doctorId,
          appointmentDate: recDoctor.nextAvailableDate,
          startTime: `${recDoctor.nextAvailableTime}:00`,
          reason: 'Запись по рекомендации Бэймакса AI',
          payWithWallet: true,
        },
      });
      showToast('Запись оформлена!', `${recDoctor.fullName} · ${appt.appointmentDate} в ${String(appt.startTime).slice(0, 5)}`);
      await refreshPrivateData();
      setTab('orders');
    } catch (e) {
      showToast('Ошибка записи', e.message);
    }
  };

  const unreadCount = useMemo(() => notifications.filter((n) => !n.read).length, [notifications]);

  // 1. Public QR Document Verification Page
  if (verifyCode) {
    return <VerifyPage code={verifyCode} onBack={closeVerify} />;
  }

  // 2. Splash Screen
  if (showSplash) {
    return (
      <SplashScreen
        onFinish={() => {
          try {
            sessionStorage.setItem('sana_splash_seen', '1');
          } catch {}
          setShowSplash(false);
        }}
      />
    );
  }

  // Bottom/Desktop 5-tab navigation (DamuMed structure + Doctor/Admin tabs)
  const navItems = [
    { id: 'home', label: 'Главная', Icon: Home, auth: false },
    { id: 'emr', label: 'Мои данные', Icon: FileHeart, auth: true },
    { id: 'favorites', label: 'Избранное', Icon: Heart, auth: true },
    { id: 'orders', label: 'Заказы', Icon: ClipboardList, auth: true },
    { id: 'other', label: 'Другое', Icon: MoreHorizontal, auth: false },
  ];

  const activeNavId = ['paid-clinics', 'my-polyclinic', 'osms', 'labs', 'messenger', 'wallet', 'doctors', 'ai', 'diary', 'home-visit', 'pharmacy', 'pillbox'].includes(tab)
    ? 'home'
    : tab;

  return (
    <div className="app-shell">
      {/* Optional Festive Garland Top Strip */}
      {festiveMode && (
        <div className="festive-garland" aria-hidden="true">
          {Array.from({ length: 18 }).map((_, i) => (
            <span key={i} className={`garland-bulb bulb-${i % 4}`} />
          ))}
        </div>
      )}

      {/* Clean DamuMed-inspired Top Header Bar */}
      <header className="damu-topbar">
        <div className="damu-topbar-inner">
          {/* Left: Login Button (Guest) OR Avatar + Wallet Balance */}
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, minWidth: 0 }}>
            {!user ? (
              <button
                type="button"
                className="btn-primary btn-sm"
                onClick={() => requireAuth()}
                style={{ borderRadius: 999, padding: '8px 14px' }}
              >
                <LogIn size={15} /> Войти
              </button>
            ) : (
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <button
                  type="button"
                  onClick={() => handleOpenTile('profile', true)}
                  className="btn-secondary btn-sm"
                  style={{ borderRadius: 999, padding: '4px 10px 4px 5px', gap: 7 }}
                >
                  <Avatar src={user.avatarUrl} name={user.fullName} size={26} />
                  <span style={{ fontWeight: 700, fontSize: 12.5, maxWidth: 110, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                    {user.fullName.split(' ')[0]}
                  </span>
                </button>
                <button
                  type="button"
                  onClick={() => handleOpenTile('wallet', true)}
                  className="btn-secondary btn-sm"
                  style={{ borderRadius: 999, padding: '6px 10px', color: 'var(--accent)', fontWeight: 700, fontSize: 12.5 }}
                >
                  <Wallet size={14} /> {(wallet?.balance ?? 50000).toLocaleString()} ₸
                </button>
              </div>
            )}
          </div>

          {/* Center: Sana Logo */}
          <button
            type="button"
            onClick={() => setTab('home')}
            style={{ background: 'none', border: 'none', display: 'flex', alignItems: 'center', gap: 8, cursor: 'pointer', padding: 0 }}
          >
            <SanaLogo size={30} />
            <span className="brand-font" style={{ fontSize: 18, fontWeight: 800, color: 'var(--text)' }}>Sana</span>
          </button>

          {/* Right: City Selector + Notifications */}
          <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
            <button
              type="button"
              className="btn-secondary btn-sm"
              onClick={() => setShowCityModal(true)}
              style={{ borderRadius: 999, padding: '7px 11px', fontSize: 12.5, fontWeight: 700 }}
            >
              <MapPin size={14} color="var(--accent)" /> {city}
            </button>
            {user && (
              <button
                type="button"
                className="btn-secondary btn-sm"
                onClick={() => setShowNotifModal(true)}
                style={{ borderRadius: 999, padding: 8, position: 'relative' }}
                title="Уведомления"
              >
                <Bell size={16} />
                {unreadCount > 0 && <span className="notif-dot">{unreadCount}</span>}
              </button>
            )}
          </div>
        </div>

        {/* Role quick switcher bar for Doctor / Admin */}
        {user && (user.role === 'DOCTOR' || user.role === 'ADMIN') && (
          <div style={{ maxWidth: 1080, margin: '0 auto', padding: '6px 16px 0', display: 'flex', gap: 8 }}>
            <button className={tab === 'home' ? 'btn-primary btn-sm' : 'btn-secondary btn-sm'} onClick={() => setTab('home')}>
              <Home size={13} /> Пациентский экран
            </button>
            {user.role === 'DOCTOR' && (
              <button className={tab === 'reception' ? 'btn-primary btn-sm' : 'btn-secondary btn-sm'} onClick={() => setTab('reception')}>
                <Stethoscope size={13} /> Кабинет врача
              </button>
            )}
            {user.role === 'ADMIN' && (
              <button className={tab === 'admin' ? 'btn-primary btn-sm' : 'btn-secondary btn-sm'} onClick={() => setTab('admin')}>
                <ShieldCheck size={13} /> Админ-панель
              </button>
            )}
          </div>
        )}
      </header>

      {/* Main Content Area with generous bottom padding so Baymax & Dock NEVER overlap buttons */}
      <main className="main-container" style={{ paddingBottom: 140 }}>
        {!authReady ? (
          <div className="card" style={{ padding: 36, textAlign: 'center', color: 'var(--text-muted)' }}>
            Загрузка Sana — Умная клиника...
          </div>
        ) : (
          <>
            {tab === 'home' && (
              <HomeView
                city={city}
                user={user}
                appointments={appointments}
                notifications={notifications}
                onOpenTile={handleOpenTile}
                onOpenSos={() => setShowSosModal(true)}
                onOpenVerifyQuick={openVerify}
              />
            )}

            {tab === 'diary' && user && (
              <HealthDiaryView
                onAskBaymax={(prompt) => {
                  setAiInitialPrompt(prompt);
                  handleOpenTile('ai', true);
                }}
                onBack={() => setTab('home')}
                showToast={showToast}
              />
            )}

            {tab === 'home-visit' && user && (
              <HomeVisitView
                city={city}
                walletBalance={wallet?.balance ?? null}
                onWalletUpdated={() => refreshPrivateData()}
                onBack={() => setTab('home')}
                showToast={showToast}
              />
            )}

            {tab === 'pharmacy' && (
              <PharmacyView
                city={city}
                user={user}
                onBack={() => setTab('home')}
                onAskBaymax={(prompt) => {
                  setAiInitialPrompt(prompt);
                  handleOpenTile('ai', true);
                }}
                showToast={showToast}
              />
            )}

            {tab === 'pillbox' && user && (
              <PillboxPassportView
                initialTab={pillboxInitialTab}
                onOpenVerify={openVerify}
                onBack={() => setTab('home')}
                showToast={showToast}
              />
            )}

            {tab === 'paid-clinics' && (
              <ClinicsView
                city={city}
                mode="PAID"
                user={user}
                lang={lang}
                favorites={favorites}
                onToggleFavorite={handleToggleFavorite}
                onBookDoctor={(doc) => setBookingDoctor(doc)}
                onOpenLabs={(clinic) => {
                  setLabsPreselectedClinic(clinic);
                  setLabsInitialSubTab('order');
                  setTab('labs');
                }}
                onBack={() => setTab('home')}
                onRequireAuth={() => requireAuth()}
              />
            )}

            {tab === 'my-polyclinic' && (
              <ClinicsView
                city={city}
                mode="FREE_OSMS"
                user={user}
                lang={lang}
                favorites={favorites}
                onToggleFavorite={handleToggleFavorite}
                onBookDoctor={(doc) => setBookingDoctor(doc)}
                onOpenLabs={(clinic) => {
                  setLabsPreselectedClinic(clinic);
                  setLabsInitialSubTab('order');
                  setTab('labs');
                }}
                onBack={() => setTab('home')}
                onRequireAuth={() => requireAuth()}
              />
            )}

            {tab === 'osms' && (
              <ClinicsView
                city={city}
                mode="OSMS_INFO"
                user={user}
                lang={lang}
                onBack={() => setTab('home')}
                onRequireAuth={() => requireAuth()}
              />
            )}

            {tab === 'labs' && (
              <LabsView
                city={city}
                user={user}
                initialSubTab={labsInitialSubTab}
                preselectedClinic={labsPreselectedClinic}
                walletBalance={wallet?.balance ?? null}
                favorites={favorites}
                onToggleFavorite={handleToggleFavorite}
                onOrderCreated={() => refreshPrivateData()}
                onAskBaymax={(prompt) => {
                  setAiInitialPrompt(prompt);
                  handleOpenTile('ai', true);
                }}
                onRequireAuth={() => requireAuth()}
                onBack={() => setTab('home')}
                showToast={showToast}
              />
            )}

            {tab === 'wallet' && user && (
              <WalletView
                onWalletUpdated={(w) => setWallet(w)}
                onBack={() => setTab('home')}
                showToast={showToast}
              />
            )}

            {tab === 'orders' && user && (
              <OrdersView
                appointments={appointments}
                onRefresh={refreshPrivateData}
                showToast={showToast}
              />
            )}

            {tab === 'favorites' && user && (
              <FavoritesView
                favorites={favorites}
                onRemove={handleRemoveFavorite}
                onOpenItem={(item) => {
                  if (item.itemType === 'CLINIC') setTab('paid-clinics');
                  else if (item.itemType === 'LAB_TEST') setTab('labs');
                  else setTab('doctors');
                }}
              />
            )}

            {tab === 'messenger' && user && (
              <MessengerView onBack={() => setTab('home')} />
            )}

            {tab === 'doctors' && (
              <DoctorsView
                t={t}
                lang={lang}
                doctors={doctors}
                initialQuery={doctorSearchQuery}
                onClearInitialQuery={() => setDoctorSearchQuery('')}
                onSelectDoctor={(doc) => {
                  if (!user) return requireAuth(() => setBookingDoctor(doc));
                  setBookingDoctor(doc);
                }}
              />
            )}

            {tab === 'ai' && user && (
              <SanaAiView
                t={t}
                lang={lang}
                city={city}
                user={user}
                initialPrompt={aiInitialPrompt}
                onClearInitialPrompt={() => setAiInitialPrompt('')}
                onOneClickBook={handleOneClickAiBook}
                onRequireAuth={() => requireAuth()}
              />
            )}

            {tab === 'emr' && user && (
              <EmrView
                t={t}
                user={user}
                onOpenVerify={openVerify}
                onRequireAuth={() => requireAuth()}
              />
            )}

            {tab === 'reception' && user && (
              <DoctorWorkspaceView
                t={t}
                user={user}
                onRefreshAll={() => {
                  refreshPublicData(city);
                  refreshPrivateData();
                }}
                showToast={showToast}
              />
            )}

            {tab === 'admin' && user && (
              <AdminView t={t} onOpenVerify={openVerify} />
            )}

            {tab === 'other' && (
              <OtherView
                user={user}
                city={city}
                onChangeCity={setCity}
                theme={theme}
                onChangeTheme={setTheme}
                lang={lang}
                onChangeLang={setLang}
                festiveMode={festiveMode}
                onToggleFestive={() => setFestiveMode((v) => !v)}
                accessibilityLarge={accessibilityLarge}
                onToggleAccessibility={() => setAccessibilityLarge((v) => !v)}
                notifications={notifications}
                onRequireAuth={requireAuth}
                onLogout={handleLogout}
                onUserUpdated={(p) => setUser((prev) => (prev ? { ...prev, fullName: p.fullName, phone: p.phone } : prev))}
                showToast={showToast}
                initialSubPage={otherSubPage}
              />
            )}
          </>
        )}
      </main>

      {/* Bottom Floating Navigation Dock (5 DamuMed-style Tabs) */}
      <nav className="bottom-dock" aria-label="Основная навигация">
        {navItems.map(({ id, label, Icon, auth }) => {
          const active = activeNavId === id;
          return (
            <button
              key={id}
              type="button"
              className={`dock-item ${active ? 'active' : ''}`}
              onClick={() => handleOpenTile(id, auth)}
            >
              <Icon size={20} />
              <span>{label}</span>
            </button>
          );
        })}
      </nav>

      {/* Floating Talking Baymax Mascot (always visible except on AI tab & Auth Modal) */}
      {!showAuthModal && tab !== 'ai' && (
        <BaymaxMascot
          tab={tab}
          userRole={user?.role}
          lang={lang}
          onOpenAi={() => handleOpenTile('ai', true)}
        />
      )}

      {/* Auth Gate Modal Overlay (2-step IIN Registration + Login with 2FA + Demo Quick Login) */}
      {showAuthModal && (
        <div className="modal-backdrop auth-gate-backdrop" onClick={() => setShowAuthModal(false)}>
          <div className="auth-gate-modal" onClick={(e) => e.stopPropagation()}>
            <button
              type="button"
              className="btn-secondary btn-sm auth-gate-close"
              onClick={() => setShowAuthModal(false)}
              title="Закрыть"
            >
              <X size={18} />
            </button>
            <AuthScreen
              lang={lang}
              onChangeLang={setLang}
              theme={theme}
              onChangeTheme={setTheme}
              onAuthenticated={handleAuthenticated}
            />
          </div>
        </div>
      )}

      {/* City Picker Modal */}
      {showCityModal && (
        <div className="modal-backdrop" onClick={() => setShowCityModal(false)}>
          <div className="modal-sheet" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 420 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
              <h3 style={{ fontSize: 18 }}>Выберите город</h3>
              <button className="btn-secondary btn-sm" onClick={() => setShowCityModal(false)} style={{ padding: 6 }}>
                <X size={17} />
              </button>
            </div>
            <button
              type="button"
              className="btn-primary"
              style={{ width: '100%', marginBottom: 12 }}
              onClick={handleAutoDetectCity}
            >
              <LocateFixed size={16} /> Определить автоматически
            </button>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
              {CITIES.map((c) => (
                <button
                  key={c}
                  type="button"
                  className={city === c ? 'btn-primary btn-sm' : 'btn-secondary btn-sm'}
                  style={{ padding: '11px 12px', justifyContent: 'center' }}
                  onClick={() => {
                    setCity(c);
                    setShowCityModal(false);
                    showToast('Город изменён', `Показаны клиники, врачи и анализы г. ${c}`);
                  }}
                >
                  <MapPin size={14} /> {c}
                </button>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* Booking Modal with Sana Wallet Escrow Support */}
      {bookingDoctor && (
        <BookingModal
          doctor={bookingDoctor}
          user={user}
          lang={lang}
          walletBalance={wallet?.balance ?? null}
          onClose={() => setBookingDoctor(null)}
          onRequireAuth={() => {
            setBookingDoctor(null);
            requireAuth();
          }}
          onBooked={async (appt) => {
            setBookingDoctor(null);
            showToast('Запись подтверждена!', `${appt.doctorName} · ${appt.appointmentDate} в ${String(appt.startTime).slice(0, 5)}`);
            await refreshPrivateData();
            await refreshPublicData(city);
          }}
        />
      )}

      {/* Notifications Modal */}
      {showNotifModal && (
        <NotificationsModal
          notifications={notifications}
          onClose={() => setShowNotifModal(false)}
          onMarkAllRead={async () => {
            await apiFetch('/queue/notifications/read-all', { method: 'POST' }).catch(() => {});
            refreshPrivateData().catch(() => {});
          }}
        />
      )}

      {/* SOS 103 Emergency Medical ID Modal */}
      {showSosModal && (
        <div className="modal-backdrop" onClick={() => setShowSosModal(false)}>
          <div className="modal-sheet" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 440, borderTop: '4px solid var(--danger)' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
              <h3 style={{ fontSize: 19, fontWeight: 800, color: 'var(--danger)' }}>🚨 Тревожная кнопка SOS</h3>
              <button className="btn-secondary btn-sm" onClick={() => setShowSosModal(false)} style={{ padding: 6 }}>
                <X size={17} />
              </button>
            </div>
            <p style={{ fontSize: 13.5, color: 'var(--text-secondary)', marginBottom: 14, lineHeight: 1.5 }}>
              Экстренная карточка пациента для бригады скорой помощи (вдохновлено DamuMed SOS + Apple Medical ID):
            </p>
            <div style={{ padding: 14, borderRadius: 14, background: 'var(--danger-soft)', marginBottom: 14, display: 'flex', flexDirection: 'column', gap: 6, fontSize: 13.5 }}>
              <div><b>Пациент:</b> {user?.fullName || 'Гость (войдите, чтобы показать ИИН)'}</div>
              <div><b>ИИН:</b> {user?.iin || '980514350128'} • <b>Город:</b> {city}</div>
              <div><b>Группа крови:</b> A(II) Rh+</div>
              <div style={{ color: 'var(--danger)', fontWeight: 700 }}>
                ⚠️ Аллергии (Allergy Guard): Пенициллин (отёк Квинке), Аспирин (НПВС)
              </div>
            </div>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
              <a href="tel:103" className="btn-primary" style={{ background: 'var(--danger)', textDecoration: 'none', justifyContent: 'center' }}>
                📞 Скорая 103
              </a>
              <a href="tel:112" className="btn-secondary" style={{ textDecoration: 'none', justifyContent: 'center', fontWeight: 700 }}>
                📞 Служба 112
              </a>
            </div>
            <button
              type="button"
              className="btn-secondary"
              style={{ width: '100%', marginTop: 10 }}
              onClick={() => {
                setShowSosModal(false);
                handleOpenTile('home-visit', true);
              }}
            >
              Вызвать платного врача на дом (40 мин) →
            </button>
          </div>
        </div>
      )}

      {/* Toast Notification */}
      {toast && (
        <div className="toast-banner" onClick={() => setToast(null)}>
          <div style={{ fontWeight: 700, fontSize: 13.5 }}>{toast.title}</div>
          {toast.message && <div style={{ fontSize: 12.5, opacity: 0.9, marginTop: 2 }}>{toast.message}</div>}
        </div>
      )}
    </div>
  );
}
