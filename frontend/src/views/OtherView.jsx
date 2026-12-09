import React, { useEffect, useState } from 'react';
import {
  User,
  Settings,
  Bell,
  ClipboardCheck,
  Headphones,
  Shield,
  FileText,
  Share2,
  Users,
  ChevronRight,
  ArrowLeft,
  CheckCircle2,
  Star,
  Send,
  Sun,
  Moon,
  Sparkles,
  Eye,
  LogOut,
  ShieldCheck,
} from 'lucide-react';
import { apiFetch } from '../lib/api';
import { TwoFactorModal } from '../components/TwoFactorModal';

const SURVEYS = [
  { key: 'clinic_quality', title: 'Качество обслуживания в платных клиниках Sana', desc: 'Оцените вежливость врачей, отсутствие очередей и комфорт приёма.' },
  { key: 'baymax_ai', title: 'Полезность ИИ-помощника «Бэймакс AI»', desc: 'Насколько точными и понятными были подсказки по симптомам и анализам?' },
  { key: 'labs_speed', title: 'Скорость и удобство сдачи анализов', desc: 'Оцените каталог анализов, памятку подготовки и PDF-результаты с QR.' },
];

const FAQ_ITEMS = [
  { q: 'Как вернуть деньги, если я отменил запись?', a: 'Откройте раздел «Заказы» и нажмите «Отменить запись». Зарезервированная сумма мгновенно вернётся в Кошелёк Sana.' },
  { q: 'Что делать, если я вижу приём, на котором не был?', a: 'В разделе «Заказы» нажмите «Пожаловаться: я не был на приёме». Сработает система защиты от приписок и возврат оплаты.' },
  { q: 'Как проверить подлинность справки или рецепта?', a: 'Отсканируйте QR-код на PDF-документе камерой телефона — откроется официальная страница проверки /verify/...' },
];

const CITIES = ['Алматы', 'Астана', 'Шымкент', 'Тараз', 'Караганда', 'Актобе'];

export function OtherView({
  user,
  city,
  onChangeCity,
  theme,
  onChangeTheme,
  lang,
  onChangeLang,
  festiveMode,
  onToggleFestive,
  accessibilityLarge,
  onToggleAccessibility,
  notifications = [],
  onRequireAuth,
  onLogout,
  onUserUpdated,
  showToast,
  initialSubPage = null,
}) {
  const [subPage, setSubPage] = useState(initialSubPage);

  // Profile state
  const [profile, setProfile] = useState(null);
  const [savingProfile, setSavingProfile] = useState(false);

  // 2FA state
  const [twoFaStatus, setTwoFaStatus] = useState({ enabled: false, remainingBackupCodes: 0 });
  const [show2FaModal, setShow2FaModal] = useState(null);

  // Notifications toggles
  const [notifPrefs, setNotifPrefs] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem('sana_notif_prefs') || '{"appts":true,"labs":true,"wallet":true}');
    } catch {
      return { appts: true, labs: true, wallet: true };
    }
  });

  // Surveys state
  const [surveyRatings, setSurveyRatings] = useState({ clinic_quality: 5, baymax_ai: 5, labs_speed: 5 });
  const [surveyComments, setSurveyComments] = useState({});
  const [submittedSurveys, setSubmittedSurveys] = useState([]);

  // Support tickets state
  const [tickets, setTickets] = useState([]);
  const [ticketSubject, setTicketSubject] = useState('');
  const [ticketMessage, setTicketMessage] = useState('');
  const [sendingTicket, setSendingTicket] = useState(false);

  useEffect(() => {
    if (initialSubPage) setSubPage(initialSubPage);
  }, [initialSubPage]);

  useEffect(() => {
    if (!user) return;
    if (subPage === 'profile') {
      apiFetch('/profile').then(setProfile).catch(() => {});
    } else if (subPage === 'settings') {
      apiFetch('/auth/2fa/status').then(setTwoFaStatus).catch(() => {});
    } else if (subPage === 'surveys') {
      apiFetch('/surveys/my').then((d) => setSubmittedSurveys(d || [])).catch(() => {});
    } else if (subPage === 'support') {
      apiFetch('/support/tickets').then((d) => setTickets(d || [])).catch(() => {});
    }
  }, [subPage, user]);

  const openItem = (key, requiresAuth) => {
    if (requiresAuth && !user) {
      onRequireAuth(() => setSubPage(key));
      return;
    }
    setSubPage(key);
  };

  const toggleNotifPref = (k) => {
    const next = { ...notifPrefs, [k]: !notifPrefs[k] };
    setNotifPrefs(next);
    localStorage.setItem('sana_notif_prefs', JSON.stringify(next));
  };

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    if (!profile || savingProfile) return;
    setSavingProfile(true);
    try {
      const updated = await apiFetch('/profile', {
        method: 'PATCH',
        body: {
          fullName: profile.fullName,
          phone: profile.phone,
          city: profile.city,
          bloodType: profile.bloodType,
          emergencyContact: profile.emergencyContact,
          familyMembersJson: profile.familyMembersJson,
        },
      });
      setProfile(updated);
      if (updated.city) onChangeCity(updated.city);
      if (onUserUpdated) onUserUpdated(updated);
      showToast('Профиль обновлён', 'Личные данные и семейный профиль сохранены.');
    } catch (err) {
      showToast('Ошибка', err.message);
    } finally {
      setSavingProfile(false);
    }
  };

  const handleSubmitSurvey = async (surveyKey) => {
    try {
      const res = await apiFetch('/surveys', {
        method: 'POST',
        body: {
          surveyKey,
          rating: surveyRatings[surveyKey] || 5,
          comment: surveyComments[surveyKey] || '',
        },
      });
      setSubmittedSurveys((prev) => [res, ...prev]);
      showToast('Спасибо за отзыв!', 'Ваш ответ в опросе сохранён в базе данных.');
    } catch (err) {
      showToast('Ошибка', err.message);
    }
  };

  const handleSendTicket = async (e) => {
    e.preventDefault();
    if (ticketSubject.trim().length < 3 || ticketMessage.trim().length < 10) {
      showToast('Проверьте форму', 'Тема минимум 3 символа, сообщение минимум 10 символов.');
      return;
    }
    setSendingTicket(true);
    try {
      const t = await apiFetch('/support/tickets', {
        method: 'POST',
        body: { subject: ticketSubject.trim(), message: ticketMessage.trim() },
      });
      setTickets((prev) => [t, ...prev]);
      setTicketSubject('');
      setTicketMessage('');
      showToast('Обращение зарегистрировано', `Тикет #${t.id} принят в работу.`);
    } catch (err) {
      showToast('Ошибка', err.message);
    } finally {
      setSendingTicket(false);
    }
  };

  const renderBackHeader = (title, subtitle) => (
    <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 4 }}>
      <button className="btn-secondary btn-sm" onClick={() => setSubPage(null)} style={{ padding: '7px 10px' }}>
        <ArrowLeft size={16} />
      </button>
      <div>
        <h1 style={{ fontSize: 21, fontWeight: 800 }}>{title}</h1>
        {subtitle && <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>{subtitle}</div>}
      </div>
    </div>
  );

  // --- SUBPAGE 1: ПРОФИЛЬ ---
  if (subPage === 'profile') {
    return (
      <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        {renderBackHeader('Профиль', 'ИИН, контактные данные, группа крови и семейный профиль')}
        {!profile ? (
          <div className="card" style={{ padding: 24, color: 'var(--text-muted)' }}>Загрузка профиля...</div>
        ) : (
          <form className="card" onSubmit={handleSaveProfile} style={{ padding: 18, display: 'flex', flexDirection: 'column', gap: 12 }}>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 12 }}>
              <div>
                <label className="field-label">ИИН (РК, 12 цифр)</label>
                <input className="input" value={profile.iin || '980514350128'} disabled />
              </div>
              <div>
                <label className="field-label">ФИО</label>
                <input className="input" value={profile.fullName || ''} onChange={(e) => setProfile({ ...profile, fullName: e.target.value })} required />
              </div>
              <div>
                <label className="field-label">Город</label>
                <select className="input" value={profile.city || city} onChange={(e) => setProfile({ ...profile, city: e.target.value })}>
                  {CITIES.map((c) => <option key={c} value={c}>{c}</option>)}
                </select>
              </div>
              <div>
                <label className="field-label">Телефон</label>
                <input className="input" value={profile.phone || ''} onChange={(e) => setProfile({ ...profile, phone: e.target.value })} />
              </div>
              <div>
                <label className="field-label">Группа крови</label>
                <select className="input" value={profile.bloodType || 'Не указана'} onChange={(e) => setProfile({ ...profile, bloodType: e.target.value })}>
                  {['O+', 'O-', 'A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'A(II) Rh+', 'O(I) Rh+', 'Не указана'].map((bt) => (
                    <option key={bt} value={bt}>{bt}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="field-label">Экстренный контакт</label>
                <input className="input" value={profile.emergencyContact || ''} onChange={(e) => setProfile({ ...profile, emergencyContact: e.target.value })} placeholder="Имя и телефон родственника" />
              </div>
            </div>
            <div>
              <label className="field-label">Семейный профиль (члены семьи для записи)</label>
              <textarea
                className="input"
                rows={2}
                value={profile.familyMembersJson || ''}
                onChange={(e) => setProfile({ ...profile, familyMembersJson: e.target.value })}
                placeholder="Например: Серикбаева А.К. (мама), Серикбаев А.Д. (сын, 2020 г.р.)"
              />
            </div>
            <button className="btn-primary" type="submit" disabled={savingProfile} style={{ alignSelf: 'flex-start' }}>
              {savingProfile ? 'Сохранение...' : 'Сохранить изменения'}
            </button>
          </form>
        )}
      </div>
    );
  }

  // --- SUBPAGE 2: НАСТРОЙКИ ---
  if (subPage === 'settings') {
    return (
      <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        {renderBackHeader('Настройки', 'Тема, язык, 2FA, новогодний режим и доступность')}

        {/* Theme & Language */}
        <div className="card" style={{ padding: 18, display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
            <div>
              <div style={{ fontWeight: 700, fontSize: 15 }}>Оформление интерфейса</div>
              <div style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>Светлая или Тёмная тема</div>
            </div>
            <div style={{ display: 'flex', gap: 8 }}>
              <button className={theme === 'light' ? 'btn-primary btn-sm' : 'btn-secondary btn-sm'} onClick={() => onChangeTheme('light')}>
                <Sun size={14} /> Светлая
              </button>
              <button className={theme === 'dark' ? 'btn-primary btn-sm' : 'btn-secondary btn-sm'} onClick={() => onChangeTheme('dark')}>
                <Moon size={14} /> Тёмная
              </button>
            </div>
          </div>

          <div style={{ height: 1, background: 'var(--border)' }} />

          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
            <div>
              <div style={{ fontWeight: 700, fontSize: 15 }}>Язык приложения</div>
              <div style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>Русский / Қазақша / English</div>
            </div>
            <div style={{ display: 'flex', gap: 6 }}>
              {[{ id: 'ru', l: 'RU' }, { id: 'kk', l: 'ҚАЗ' }, { id: 'en', l: 'EN' }].map((item) => (
                <button key={item.id} className={lang === item.id ? 'btn-primary btn-sm' : 'btn-secondary btn-sm'} onClick={() => onChangeLang(item.id)}>
                  {item.l}
                </button>
              ))}
            </div>
          </div>

          <div style={{ height: 1, background: 'var(--border)' }} />

          {/* Festive toggle */}
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10 }}>
            <div>
              <div style={{ fontWeight: 700, fontSize: 15 }}>Новогоднее оформление 🎄</div>
              <div style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>Гирлянда, лёгкий снег и праздничный акцент</div>
            </div>
            <button
              className={festiveMode ? 'btn-primary btn-sm' : 'btn-secondary btn-sm'}
              onClick={onToggleFestive}
            >
              <Sparkles size={14} /> {festiveMode ? 'Включено' : 'Отключено'}
            </button>
          </div>

          <div style={{ height: 1, background: 'var(--border)' }} />

          {/* Accessibility large text mode */}
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10 }}>
            <div>
              <div style={{ fontWeight: 700, fontSize: 15 }}>Режим доступности (крупный шрифт)</div>
              <div style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>Увеличенный текст и контраст для слабовидящих</div>
            </div>
            <button
              className={accessibilityLarge ? 'btn-primary btn-sm' : 'btn-secondary btn-sm'}
              onClick={onToggleAccessibility}
            >
              <Eye size={14} /> {accessibilityLarge ? 'Крупный' : 'Обычный'}
            </button>
          </div>
        </div>

        {/* 2FA Security Card */}
        {user && (
          <div className="card" style={{ padding: 18, display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
              <div style={{ width: 44, height: 44, borderRadius: 12, background: twoFaStatus.enabled ? 'var(--success-soft)' : 'var(--surface-subtle)', color: twoFaStatus.enabled ? 'var(--success)' : 'var(--accent)', display: 'grid', placeItems: 'center' }}>
                <ShieldCheck size={22} />
              </div>
              <div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                  <span style={{ fontWeight: 700, fontSize: 15 }}>Двухфакторная аутентификация (2FA)</span>
                  <span className="pill" style={{ background: twoFaStatus.enabled ? 'var(--success-soft)' : 'var(--surface-subtle)', color: twoFaStatus.enabled ? 'var(--success)' : 'var(--text-muted)', fontWeight: 700 }}>
                    {twoFaStatus.enabled ? 'Включена' : 'Отключена'}
                  </span>
                </div>
                <div style={{ fontSize: 12.5, color: 'var(--text-muted)', marginTop: 2 }}>
                  Защита ИИН и медкарты кодами TOTP (Google Authenticator / Apple Пароли)
                </div>
              </div>
            </div>
            <button
              className={twoFaStatus.enabled ? 'btn-secondary btn-sm' : 'btn-primary btn-sm'}
              onClick={() => setShow2FaModal(twoFaStatus.enabled ? 'disable' : 'setup')}
            >
              {twoFaStatus.enabled ? 'Отключить 2FA' : 'Настроить 2FA'}
            </button>
          </div>
        )}

        {user && (
          <button
            className="btn-secondary"
            onClick={onLogout}
            style={{ color: 'var(--danger)', borderColor: 'var(--danger-soft)', alignSelf: 'flex-start' }}
          >
            <LogOut size={16} /> Выйти из аккаунта
          </button>
        )}

        {show2FaModal && (
          <TwoFactorModal
            mode={show2FaModal}
            lang={lang}
            onClose={() => setShow2FaModal(null)}
            onCompleted={() => {
              setShow2FaModal(null);
              apiFetch('/auth/2fa/status').then(setTwoFaStatus).catch(() => {});
              showToast('Безопасность 2FA обновлена', 'Статус двухфакторной аутентификации изменён.');
            }}
          />
        )}
      </div>
    );
  }

  // --- SUBPAGE 3: УВЕДОМЛЕНИЯ ---
  if (subPage === 'notifications') {
    return (
      <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        {renderBackHeader('Уведомления', 'Настройка оповещений и история событий')}
        <div className="card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
          {[
            { k: 'appts', l: 'Записи к врачам и вызов в живой очереди' },
            { k: 'labs', l: 'Готовность лабораторных анализов' },
            { k: 'wallet', l: 'Операции Кошелька (резерв, возврат, пополнение)' },
          ].map((p) => (
            <div key={p.k} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10 }}>
              <span style={{ fontSize: 14, fontWeight: 500 }}>{p.l}</span>
              <button className={notifPrefs[p.k] ? 'btn-primary btn-sm' : 'btn-secondary btn-sm'} onClick={() => toggleNotifPref(p.k)}>
                {notifPrefs[p.k] ? 'Вкл' : 'Выкл'}
              </button>
            </div>
          ))}
        </div>
        <div className="card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div style={{ fontWeight: 700, fontSize: 15 }}>Последние уведомления</div>
          {notifications.length === 0 ? (
            <div style={{ color: 'var(--text-muted)', fontSize: 13.5 }}>Новых уведомлений нет.</div>
          ) : (
            notifications.map((n) => (
              <div key={n.id} style={{ padding: 12, borderRadius: 12, background: 'var(--surface-subtle)' }}>
                <div style={{ fontWeight: 700, fontSize: 13.5 }}>{n.title}</div>
                <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 2 }}>{n.message}</div>
              </div>
            ))
          )}
        </div>
      </div>
    );
  }

  // --- SUBPAGE 4: ОПРОСЫ ---
  if (subPage === 'surveys') {
    return (
      <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        {renderBackHeader('Опросы качества', 'Ваши оценки помогают улучшать клиники и сервис Sana')}
        {SURVEYS.map((sv) => {
          const already = submittedSurveys.find((s) => s.surveyKey === sv.key);
          return (
            <div key={sv.key} className="card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
              <div style={{ fontWeight: 700, fontSize: 15 }}>{sv.title}</div>
              <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>{sv.desc}</div>
              {already ? (
                <div style={{ color: 'var(--success)', fontWeight: 700, fontSize: 13.5, display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                  <CheckCircle2 size={15} /> Оценка отправлена: {already.rating} / 5 ★ {already.comment ? `— «${already.comment}»` : ''}
                </div>
              ) : (
                <>
                  <div style={{ display: 'flex', gap: 6 }}>
                    {[1, 2, 3, 4, 5].map((star) => (
                      <button
                        key={star}
                        type="button"
                        className="btn-secondary btn-sm"
                        onClick={() => setSurveyRatings({ ...surveyRatings, [sv.key]: star })}
                        style={{ color: star <= (surveyRatings[sv.key] || 5) ? '#F59E0B' : 'var(--text-muted)' }}
                      >
                        <Star size={16} fill={star <= (surveyRatings[sv.key] || 5) ? '#F59E0B' : 'none'} />
                      </button>
                    ))}
                  </div>
                  <input
                    className="input"
                    placeholder="Ваш комментарий (необязательно)"
                    value={surveyComments[sv.key] || ''}
                    onChange={(e) => setSurveyComments({ ...surveyComments, [sv.key]: e.target.value })}
                    maxLength={400}
                  />
                  <button className="btn-primary btn-sm" style={{ alignSelf: 'flex-start' }} onClick={() => handleSubmitSurvey(sv.key)}>
                    Отправить оценку
                  </button>
                </>
              )}
            </div>
          );
        })}
      </div>
    );
  }

  // --- SUBPAGE 5: ТЕХНИЧЕСКАЯ ПОДДЕРЖКА ---
  if (subPage === 'support') {
    return (
      <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        {renderBackHeader('Техническая поддержка', 'Создать обращение, FAQ и контакты')}

        <form className="card" onSubmit={handleSendTicket} style={{ padding: 18, display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div style={{ fontWeight: 700, fontSize: 15 }}>Новое обращение</div>
          <input
            className="input"
            placeholder="Тема обращения (например: вопрос по оплате)"
            value={ticketSubject}
            onChange={(e) => setTicketSubject(e.target.value)}
            required
            minLength={3}
            maxLength={180}
          />
          <textarea
            className="input"
            rows={3}
            placeholder="Подробно опишите вопрос..."
            value={ticketMessage}
            onChange={(e) => setTicketMessage(e.target.value)}
            required
            minLength={10}
            maxLength={2000}
          />
          <button className="btn-primary btn-sm" type="submit" disabled={sendingTicket} style={{ alignSelf: 'flex-start' }}>
            <Send size={14} /> {sendingTicket ? 'Отправка...' : 'Отправить обращение'}
          </button>
        </form>

        {tickets.length > 0 && (
          <div className="card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
            <div style={{ fontWeight: 700, fontSize: 15 }}>Мои обращения ({tickets.length})</div>
            {tickets.map((t) => (
              <div key={t.id} style={{ padding: 12, borderRadius: 12, background: 'var(--surface-subtle)' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
                  <b style={{ fontSize: 13.5 }}>#{t.id} {t.subject}</b>
                  <span className="pill" style={{ background: 'var(--accent-soft)', color: 'var(--accent)', fontWeight: 700 }}>{t.status}</span>
                </div>
                <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 4 }}>{t.message}</div>
              </div>
            ))}
          </div>
        )}

        <div className="card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div style={{ fontWeight: 700, fontSize: 15 }}>Частые вопросы (FAQ)</div>
          {FAQ_ITEMS.map((f, i) => (
            <div key={i} style={{ padding: 12, borderRadius: 12, background: 'var(--surface-subtle)' }}>
              <div style={{ fontWeight: 700, fontSize: 13.5 }}>{f.q}</div>
              <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 3 }}>{f.a}</div>
            </div>
          ))}
          <div style={{ fontSize: 13, color: 'var(--text-muted)', marginTop: 4 }}>
            Колл-центр поддержки Sana: <b>+7 (727) 310-00-00</b> • <b>support@sana.app</b> (круглосуточно 24/7)
          </div>
        </div>
      </div>
    );
  }

  // --- SUBPAGE 6: ПОЛИТИКА КОНФИДЕНЦИАЛЬНОСТИ ---
  if (subPage === 'privacy') {
    return (
      <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        {renderBackHeader('Политика конфиденциальности', 'Защита персональных и медицинских данных РК')}
        <div className="card" style={{ padding: 20, fontSize: 14, color: 'var(--text-secondary)', lineHeight: 1.7 }}>
          <h3 style={{ color: 'var(--text)', marginBottom: 8 }}>1. Обработка ИИН и медицинской тайны</h3>
          <p>Платформа «Sana — Умная клиника» обрабатывает ИИН, сведения об аллергиях, анализах и диагнозах исключительно для оказания медицинской помощи в соответствии с Законом РК «О персональных данных и их защите» и Кодексом РК «О здоровье народа».</p>
          <h3 style={{ color: 'var(--text)', margin: '14px 0 8px' }}>2. Техническая защита данных</h3>
          <p>Пароли и резервные коды 2FA хранятся исключительно в виде криптографических хэшей BCrypt. Доступ к API защищён JWT-токенами, двухфакторной аутентификацией RFC 6238 (TOTP) и строгим разграничением ролей (RBAC: Пациент / Врач / Админ).</p>
          <h3 style={{ color: 'var(--text)', margin: '14px 0 8px' }}>3. Передача третьим лицам</h3>
          <p>Медицинские данные не передаются сторонним рекламным сетям. Доступ к электронной медкарте имеет только сам пациент и авторизованный лечащий врач во время приёма.</p>
        </div>
      </div>
    );
  }

  // --- SUBPAGE 7: ПОЛЬЗОВАТЕЛЬСКОЕ СОГЛАШЕНИЕ ---
  if (subPage === 'terms') {
    return (
      <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        {renderBackHeader('Пользовательское соглашение', 'Условия использования цифровой платформы Sana')}
        <div className="card" style={{ padding: 20, fontSize: 14, color: 'var(--text-secondary)', lineHeight: 1.7 }}>
          <h3 style={{ color: 'var(--text)', marginBottom: 8 }}>1. Назначение платформы</h3>
          <p>«Sana» предоставляет сервис онлайн-записи в платные клиники и государственные поликлиники ОСМС, заказа лабораторных анализов, хранения EMR и предварительного триажа через «Бэймакс AI».</p>
          <h3 style={{ color: 'var(--text)', margin: '14px 0 8px' }}>2. Правила Кошелька и защиты оплаты</h3>
          <p>Оплата платных услуг резервируется в Кошельке Sana до фактического посещения клиники. При отмене записи или подтверждённой жалобе на фиктивную приписку средства возвращаются в полном объёме.</p>
          <h3 style={{ color: 'var(--text)', margin: '14px 0 8px' }}>3. Дисклеймер ИИ-ассистента</h3>
          <p>Рекомендации «Бэймакс AI» носят информационно-ориентирующий характер и не заменяют очный осмотр лицензированного врача. При угрожающих жизни состояниях звоните 103.</p>
        </div>
      </div>
    );
  }

  // --- SUBPAGE 8: МЫ В СОЦИАЛЬНЫХ СЕТЯХ ---
  if (subPage === 'socials') {
    const socials = [
      { name: 'Instagram', handle: '@sana.clinic.kz', desc: 'Советы врачей, разбор анализов и новости клиник', url: 'https://instagram.com' },
      { name: 'Telegram', handle: '@sana_smart_bot', desc: 'Уведомления о записях и быстрая техподдержка', url: 'https://t.me' },
      { name: 'YouTube', handle: 'Sana Health KZ', desc: 'Видеолекции доказательных врачей Казахстана', url: 'https://youtube.com' },
      { name: 'WhatsApp', handle: '+7 (727) 310-00-00', desc: 'Горячая линия координаторов клиник Sana', url: 'https://wa.me/77273100000' },
    ];
    return (
      <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        {renderBackHeader('Мы в социальных сетях', 'Официальные каналы платформы Sana')}
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))', gap: 12 }}>
          {socials.map((s) => (
            <a key={s.name} href={s.url} target="_blank" rel="noreferrer" className="card" style={{ padding: 18, textDecoration: 'none', color: 'inherit', display: 'flex', flexDirection: 'column', gap: 6 }}>
              <div style={{ fontWeight: 800, fontSize: 16, color: 'var(--accent)' }}>{s.name}</div>
              <div style={{ fontWeight: 700, fontSize: 14 }}>{s.handle}</div>
              <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>{s.desc}</div>
            </a>
          ))}
        </div>
      </div>
    );
  }

  // --- SUBPAGE 9: О КОМАНДЕ ---
  if (subPage === 'team') {
    return (
      <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        {renderBackHeader('О команде Sana', 'Миссия, разработчики и технологический стек')}
        <div className="card" style={{ padding: 20, display: 'flex', flexDirection: 'column', gap: 12 }}>
          <div style={{ fontSize: 18, fontWeight: 800, color: 'var(--accent)' }}>Sana — Умная клиника нового поколения</div>
          <p style={{ fontSize: 14, color: 'var(--text-secondary)', lineHeight: 1.65, margin: 0 }}>
            Проект создан командой разработчиков под руководством <b>Есболата Қуандықа</b> (Шерхан Мұртаза атындағы Халықаралық Тараз университеті) с миссией сделать медицину Казахстана прозрачной, безопасной и свободной от очередей и фиктивных приписок.
          </p>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
            {['Java 21 LTS', 'Spring Boot 3.4', 'PostgreSQL 16', 'React + Vite', 'Java Swing Desktop', 'Android Java APK', '2FA RFC 6238', 'OpenPDF + ZXing QR', 'WebSocket STOMP'].map((t) => (
              <span key={t} className="pill" style={{ background: 'var(--accent-soft)', color: 'var(--accent)', fontWeight: 700 }}>{t}</span>
            ))}
          </div>
          <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
            Открытый исходный код: <a href="https://github.com/esbolatkuandyk06072006/sana-health" target="_blank" rel="noreferrer" style={{ color: 'var(--accent)', fontWeight: 700 }}>github.com/esbolatkuandyk06072006/sana-health</a>
          </div>
        </div>
      </div>
    );
  }

  // --- MAIN «ДРУГОЕ» LIST (9 ITEMS EXACTLY LIKE DAMUMED) ---
  const MENU_ITEMS = [
    { key: 'profile', title: 'Профиль', sub: 'ИИН, город, группа крови и семья', Icon: User, auth: true },
    { key: 'settings', title: 'Настройки', sub: 'Тема, язык, 2FA, Новый год, крупный шрифт', Icon: Settings, auth: false },
    { key: 'notifications', title: 'Уведомления', sub: 'Записи, готовность анализов, Кошелёк', Icon: Bell, auth: true },
    { key: 'surveys', title: 'Опросы', sub: 'Оценка качества клиник и сервиса Sana', Icon: ClipboardCheck, auth: true },
    { key: 'support', title: 'Техническая поддержка', sub: 'Обращение в поддержку, FAQ и контакты', Icon: Headphones, auth: true },
    { key: 'privacy', title: 'Политика конфиденциальности', sub: 'Защита ИИН и медицинской тайны', Icon: Shield, auth: false },
    { key: 'terms', title: 'Пользовательское соглашение', sub: 'Правила платформы и защиты оплаты', Icon: FileText, auth: false },
    { key: 'socials', title: 'Мы в социальных сетях', sub: 'Instagram, Telegram, YouTube, WhatsApp', Icon: Share2, auth: false },
    { key: 'team', title: 'О команде', sub: 'Разработчики Sana, стек и миссия', Icon: Users, auth: false },
  ];

  return (
    <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
      <div>
        <h1 style={{ fontSize: 22, fontWeight: 800 }}>Другое</h1>
        <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
          Профиль, безопасность 2FA, поддержка и информация о платформе Sana
        </div>
      </div>

      <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
        {MENU_ITEMS.map(({ key, title, sub, Icon, auth }) => (
          <button
            key={key}
            type="button"
            onClick={() => openItem(key, auth)}
            className="card other-list-item"
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: 13, minWidth: 0 }}>
              <div style={{ width: 42, height: 42, borderRadius: 13, background: 'var(--accent-soft)', color: 'var(--accent)', display: 'grid', placeItems: 'center', flexShrink: 0 }}>
                <Icon size={20} />
              </div>
              <div style={{ textAlign: 'left', minWidth: 0 }}>
                <div style={{ fontWeight: 700, fontSize: 15, color: 'var(--text)' }}>{title}</div>
                <div style={{ fontSize: 12.5, color: 'var(--text-muted)', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{sub}</div>
              </div>
            </div>
            <ChevronRight size={18} color="var(--text-muted)" />
          </button>
        ))}
      </div>
    </div>
  );
}
