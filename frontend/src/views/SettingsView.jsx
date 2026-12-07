import React, { useCallback, useEffect, useState } from 'react';
import {
  Sun,
  Moon,
  Globe,
  LogOut,
  LogIn,
  UserPlus,
  KeyRound,
  Shield,
  ShieldCheck,
  Check,
  ExternalLink,
  ArrowLeft,
  AlertCircle,
  Lock,
} from 'lucide-react';
import { apiFetch } from '../lib/api';
import { Avatar } from '../components/Avatar';
import { OtpInput } from '../components/OtpInput';
import { TwoFactorModal } from '../components/TwoFactorModal';

const DEMO_ACCOUNTS = [
  { label: 'Пациент (Данияр)', email: 'patient@sana.app', pass: 'Patient123!', badge: 'PATIENT' },
  { label: 'Врач (Др. Айгерим)', email: 'doctor@sana.app', pass: 'Doctor123!', badge: 'DOCTOR' },
  { label: 'Админ (Алия)', email: 'admin@sana.app', pass: 'Admin123!', badge: 'ADMIN' },
];

export function SettingsView({ t, theme, setTheme, lang, setLang, user, onAuthSuccess, onLogout, onProfileUpdated, onNotify }) {
  const [authTab, setAuthTab] = useState('login');
  const [loginForm, setLoginForm] = useState({ email: 'patient@sana.app', password: 'Patient123!' });
  const [regForm, setRegForm] = useState({ fullName: '', email: '', phone: '', password: '' });
  const [profileForm, setProfileForm] = useState({ fullName: user?.fullName || '', phone: user?.phone || '' });
  const [passForm, setPassForm] = useState({ currentPassword: '', newPassword: '' });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  // 2FA Settings state
  const [twoFaStatus, setTwoFaStatus] = useState({
    enabled: Boolean(user?.twoFactorEnabled),
    remainingBackupCodes: 0,
  });
  const [twoFaModalMode, setTwoFaModalMode] = useState(null); // 'setup' | 'disable' | null

  // 2FA Login Step 2 state
  const [pendingTwoFa, setPendingTwoFa] = useState(null); // { tempToken, email }
  const [twoFaLoginCode, setTwoFaLoginCode] = useState('');
  const [useBackupCode, setUseBackupCode] = useState(false);
  const [twoFaLoginError, setTwoFaLoginError] = useState('');

  useEffect(() => {
    setProfileForm({ fullName: user?.fullName || '', phone: user?.phone || '' });
  }, [user?.id, user?.fullName, user?.phone]);

  const refreshTwoFaStatus = useCallback(async () => {
    if (!user) {
      setTwoFaStatus({ enabled: false, remainingBackupCodes: 0 });
      return;
    }
    try {
      const status = await apiFetch('/auth/2fa/status');
      setTwoFaStatus(status);
    } catch {
      setTwoFaStatus({ enabled: Boolean(user.twoFactorEnabled), remainingBackupCodes: 0 });
    }
  }, [user]);

  useEffect(() => {
    refreshTwoFaStatus();
  }, [refreshTwoFaStatus]);

  const resetPendingTwoFa = () => {
    setPendingTwoFa(null);
    setTwoFaLoginCode('');
    setUseBackupCode(false);
    setTwoFaLoginError('');
  };

  const doLogin = async (email, password) => {
    setBusy(true);
    setError('');
    setTwoFaLoginError('');
    try {
      const res = await apiFetch('/auth/login', { method: 'POST', body: { email, password } });
      if (res.requiresTwoFactor && res.tempToken) {
        setPendingTwoFa({ tempToken: res.tempToken, email });
        setTwoFaLoginCode('');
        setUseBackupCode(false);
        return;
      }
      resetPendingTwoFa();
      onAuthSuccess(res);
      setProfileForm({ fullName: res.user.fullName, phone: res.user.phone || '' });
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  const handleVerifyTwoFaLogin = async (codeOverride) => {
    if (!pendingTwoFa || busy) return;
    const codeToSubmit = (typeof codeOverride === 'string' ? codeOverride : twoFaLoginCode).trim();
    if (!useBackupCode && codeToSubmit.length !== 6) {
      setTwoFaLoginError(t.twoFaEnterSixDigits);
      return;
    }
    if (useBackupCode && codeToSubmit.replace(/[^A-Za-z0-9]/g, '').length < 8) {
      setTwoFaLoginError(t.twoFaInvalidCode);
      return;
    }

    setBusy(true);
    setTwoFaLoginError('');
    try {
      const res = await apiFetch('/auth/verify-2fa', {
        method: 'POST',
        body: { tempToken: pendingTwoFa.tempToken, code: codeToSubmit },
      });
      resetPendingTwoFa();
      onAuthSuccess(res);
      setProfileForm({ fullName: res.user.fullName, phone: res.user.phone || '' });
    } catch (err) {
      setTwoFaLoginError(err.message || t.twoFaInvalidCode);
    } finally {
      setBusy(false);
    }
  };

  const handleRegister = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      const res = await apiFetch('/auth/register', { method: 'POST', body: regForm });
      onAuthSuccess(res);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const updated = await apiFetch('/auth/profile', {
        method: 'PUT',
        body: { ...profileForm, preferredLanguage: lang },
      });
      onProfileUpdated(updated);
      onNotify('Профиль обновлён', 'Ваши данные успешно сохранены.');
    } catch (err) {
      onNotify('Ошибка', err.message);
    } finally {
      setBusy(false);
    }
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await apiFetch('/auth/change-password', { method: 'POST', body: passForm });
      setPassForm({ currentPassword: '', newPassword: '' });
      onNotify('Пароль изменён', 'Новый пароль успешно активирован.');
    } catch (err) {
      onNotify('Ошибка', err.message);
    } finally {
      setBusy(false);
    }
  };

  const formatBackupInput = (raw) => {
    const clean = raw.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 8);
    return clean.length > 4 ? `${clean.slice(0, 4)}-${clean.slice(4)}` : clean;
  };

  const renderTwoFactorLoginStep = () => (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }} data-testid="twofa-login-step">
      <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
        <div className="twofa-shield-badge">
          <ShieldCheck size={22} />
        </div>
        <div>
          <h3 style={{ fontSize: 17, fontWeight: 800 }}>{t.twoFaLoginTitle}</h3>
          <div style={{ fontSize: 12.5, color: 'var(--text-muted)', marginTop: 2 }}>
            {pendingTwoFa?.email}
          </div>
        </div>
      </div>

      <p style={{ margin: 0, fontSize: 13.5, color: 'var(--text-secondary)', lineHeight: 1.5 }}>
        {useBackupCode ? t.twoFaLoginBackupSubtitle : t.twoFaLoginSubtitle}
      </p>

      {twoFaLoginError && (
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: 8,
            padding: '10px 12px',
            borderRadius: 12,
            background: 'var(--danger-soft)',
            color: 'var(--danger)',
            fontSize: 13,
            fontWeight: 500,
          }}
        >
          <AlertCircle size={16} style={{ flexShrink: 0 }} />
          <span>{twoFaLoginError}</span>
        </div>
      )}

      {!useBackupCode ? (
        <OtpInput
          value={twoFaLoginCode}
          onChange={(val) => {
            setTwoFaLoginCode(val);
            if (twoFaLoginError) setTwoFaLoginError('');
          }}
          onComplete={(val) => handleVerifyTwoFaLogin(val)}
          disabled={busy}
          autoFocus
          hasError={Boolean(twoFaLoginError)}
        />
      ) : (
        <input
          className="input twofa-backup-input"
          type="text"
          autoFocus
          data-selectable="true"
          placeholder="XXXX-XXXX"
          value={twoFaLoginCode}
          onChange={(e) => {
            setTwoFaLoginCode(formatBackupInput(e.target.value));
            if (twoFaLoginError) setTwoFaLoginError('');
          }}
          onKeyDown={(e) => {
            if (e.key === 'Enter') {
              e.preventDefault();
              handleVerifyTwoFaLogin();
            }
          }}
          data-testid="twofa-backup-login-input"
        />
      )}

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
        <button
          type="button"
          className="btn-sm"
          style={{ color: 'var(--accent)', fontWeight: 700, padding: '6px 2px' }}
          onClick={() => {
            setUseBackupCode((prev) => !prev);
            setTwoFaLoginCode('');
            setTwoFaLoginError('');
          }}
          data-testid="twofa-toggle-backup-mode"
        >
          {useBackupCode ? t.twoFaUseTotp : t.twoFaUseBackup}
        </button>

        <div style={{ display: 'flex', gap: 8 }}>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            disabled={busy}
            onClick={resetPendingTwoFa}
            data-testid="twofa-login-back"
          >
            <ArrowLeft size={14} /> {t.twoFaBack}
          </button>
          <button
            type="button"
            className="btn btn-primary btn-sm"
            disabled={busy || (!useBackupCode ? twoFaLoginCode.length !== 6 : twoFaLoginCode.replace(/[^A-Za-z0-9]/g, '').length < 8)}
            onClick={() => handleVerifyTwoFaLogin()}
            data-testid="twofa-login-submit"
          >
            {busy ? t.twoFaChecking : t.twoFaVerifyLoginBtn}
          </button>
        </div>
      </div>
    </div>
  );

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <h2 style={{ fontSize: 20, fontWeight: 800 }}>{t.settingsTitle}</h2>

      {/* Appearance & Language */}
      <div className="card" style={{ padding: 18, display: 'flex', flexDirection: 'column', gap: 16 }}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10 }}>
          <div>
            <div style={{ fontWeight: 700, fontSize: 15 }}>{t.appearance}</div>
            <div style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>Светлая медицинская или матовая графитовая тема</div>
          </div>
          <div style={{ display: 'flex', gap: 6, padding: 4, borderRadius: 12, background: 'var(--surface-subtle)', border: '1px solid var(--border)' }}>
            <button
              onClick={() => setTheme('light')}
              className="btn-sm"
              style={{
                display: 'inline-flex', alignItems: 'center', gap: 6, fontWeight: 600,
                background: theme === 'light' ? 'var(--surface)' : 'transparent',
                color: theme === 'light' ? 'var(--text)' : 'var(--text-muted)',
                boxShadow: theme === 'light' ? 'var(--shadow-xs)' : 'none',
              }}
            >
              <Sun size={14} /> {t.themeLight}
            </button>
            <button
              onClick={() => setTheme('dark')}
              className="btn-sm"
              style={{
                display: 'inline-flex', alignItems: 'center', gap: 6, fontWeight: 600,
                background: theme === 'dark' ? 'var(--surface)' : 'transparent',
                color: theme === 'dark' ? 'var(--text)' : 'var(--text-muted)',
                boxShadow: theme === 'dark' ? 'var(--shadow-xs)' : 'none',
              }}
            >
              <Moon size={14} /> {t.themeDark}
            </button>
          </div>
        </div>

        <div style={{ height: 1, background: 'var(--border)' }} />

        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <Globe size={16} color="var(--accent)" />
            <div style={{ fontWeight: 700, fontSize: 15 }}>{t.language}</div>
          </div>
          <div style={{ display: 'flex', gap: 6 }}>
            {[
              { code: 'ru', label: 'RU' },
              { code: 'kk', label: 'ҚАЗ' },
              { code: 'en', label: 'EN' },
            ].map((item) => (
              <button
                key={item.code}
                onClick={() => setLang(item.code)}
                className="btn-sm"
                style={{
                  fontWeight: 700,
                  border: lang === item.code ? '1px solid var(--accent)' : '1px solid var(--border)',
                  background: lang === item.code ? 'var(--accent-soft)' : 'var(--surface-subtle)',
                  color: lang === item.code ? 'var(--accent)' : 'var(--text-secondary)',
                }}
              >
                {item.label}
              </button>
            ))}
          </div>
        </div>
      </div>

      {/* Quick Demo Role Switcher (great for university defense) */}
      <div className="card" style={{ padding: 18 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 10 }}>
          <Shield size={16} color="var(--accent)" />
          <div style={{ fontWeight: 700, fontSize: 15 }}>Быстрое переключение демо-ролей (RBAC)</div>
        </div>
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
          {DEMO_ACCOUNTS.map((acc) => {
            const active = user?.email === acc.email;
            return (
              <button
                key={acc.email}
                disabled={busy}
                onClick={() => doLogin(acc.email, acc.pass)}
                className={active ? 'btn btn-primary btn-sm' : 'btn btn-secondary btn-sm'}
              >
                {active && <Check size={13} />}
                {acc.label}
              </button>
            );
          })}
          <a href="/swagger-ui.html" target="_blank" rel="noreferrer" className="btn btn-secondary btn-sm" style={{ textDecoration: 'none' }}>
            Swagger API <ExternalLink size={13} />
          </a>
        </div>
      </div>

      {/* Auth / Account Section */}
      {!user ? (
        <div className="card" style={{ padding: 20 }}>
          {pendingTwoFa ? (
            renderTwoFactorLoginStep()
          ) : (
            <>
              <div style={{ display: 'flex', gap: 8, marginBottom: 16 }}>
                <button
                  className={authTab === 'login' ? 'btn btn-primary btn-sm' : 'btn btn-secondary btn-sm'}
                  onClick={() => { setAuthTab('login'); setError(''); }}
                >
                  <LogIn size={14} /> {t.loginTitle}
                </button>
                <button
                  className={authTab === 'register' ? 'btn btn-primary btn-sm' : 'btn btn-secondary btn-sm'}
                  onClick={() => { setAuthTab('register'); setError(''); }}
                >
                  <UserPlus size={14} /> {t.registerTitle}
                </button>
              </div>

              {error && (
                <div style={{ padding: 11, borderRadius: 12, background: 'var(--danger-soft)', color: 'var(--danger)', fontSize: 13, marginBottom: 12 }}>
                  {error}
                </div>
              )}

              {authTab === 'login' ? (
                <form
                  onSubmit={(e) => { e.preventDefault(); doLogin(loginForm.email, loginForm.password); }}
                  style={{ display: 'flex', flexDirection: 'column', gap: 10 }}
                >
                  <input className="input" type="email" required placeholder="Email" value={loginForm.email} onChange={(e) => setLoginForm({ ...loginForm, email: e.target.value })} />
                  <input className="input" type="password" required placeholder="Пароль" value={loginForm.password} onChange={(e) => setLoginForm({ ...loginForm, password: e.target.value })} />
                  <button type="submit" className="btn btn-primary" disabled={busy}>{busy ? 'Входим...' : 'Войти'}</button>
                </form>
              ) : (
                <form onSubmit={handleRegister} style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                  <input className="input" required placeholder="ФИО" value={regForm.fullName} onChange={(e) => setRegForm({ ...regForm, fullName: e.target.value })} />
                  <input className="input" type="email" required placeholder="Email" value={regForm.email} onChange={(e) => setRegForm({ ...regForm, email: e.target.value })} />
                  <input className="input" placeholder="Телефон (+7...)" value={regForm.phone} onChange={(e) => setRegForm({ ...regForm, phone: e.target.value })} />
                  <input className="input" type="password" required minLength={6} placeholder="Пароль (минимум 6 символов)" value={regForm.password} onChange={(e) => setRegForm({ ...regForm, password: e.target.value })} />
                  <button type="submit" className="btn btn-primary" disabled={busy}>{busy ? 'Регистрация...' : 'Зарегистрироваться'}</button>
                </form>
              )}
            </>
          )}
        </div>
      ) : (
        <>
          {/* Profile Card */}
          <div className="card" style={{ padding: 18, display: 'flex', flexDirection: 'column', gap: 14 }}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <Avatar src={user.avatarUrl} name={user.fullName} size={48} />
                <div>
                  <div style={{ fontWeight: 700, fontSize: 16 }}>{user.fullName}</div>
                  <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>{user.email} • <span className="pill pill-teal" style={{ fontSize: 11 }}>{user.role}</span></div>
                </div>
              </div>
              <button className="btn btn-danger btn-sm" onClick={onLogout}>
                <LogOut size={14} /> {t.logout}
              </button>
            </div>

            <form onSubmit={handleSaveProfile} style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <div className="grid-2">
                <input className="input" required placeholder="ФИО" value={profileForm.fullName} onChange={(e) => setProfileForm({ ...profileForm, fullName: e.target.value })} />
                <input className="input" placeholder="Телефон" value={profileForm.phone} onChange={(e) => setProfileForm({ ...profileForm, phone: e.target.value })} />
              </div>
              <button type="submit" className="btn btn-secondary btn-sm" disabled={busy} style={{ alignSelf: 'flex-start' }}>
                Сохранить профиль
              </button>
            </form>
          </div>

          {/* Security Block: Two-Factor Authentication (2FA TOTP) — Available for ALL roles */}
          <div className="card twofa-card" style={{ padding: 18, display: 'flex', flexDirection: 'column', gap: 14 }} data-testid="twofa-settings-card">
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <Lock size={15} color="var(--accent)" />
              <span style={{ fontSize: 12, fontWeight: 700, textTransform: 'uppercase', letterSpacing: '0.04em', color: 'var(--text-muted)' }}>
                {t.securitySection}
              </span>
            </div>

            <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', flexWrap: 'wrap', gap: 14 }}>
              <div style={{ display: 'flex', alignItems: 'flex-start', gap: 12, flex: 1, minWidth: 220 }}>
                <div className={`twofa-shield-badge ${twoFaStatus.enabled ? 'is-enabled' : ''}`}>
                  <ShieldCheck size={20} />
                </div>
                <div style={{ display: 'flex', flexDirection: 'column', gap: 5 }}>
                  <div style={{ display: 'flex', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
                    <span style={{ fontWeight: 700, fontSize: 15.5 }}>{t.twoFaTitle}</span>
                    <span
                      className={`pill ${twoFaStatus.enabled ? 'pill-success' : 'pill-muted'}`}
                      data-testid="twofa-status-badge"
                    >
                      {twoFaStatus.enabled ? t.twoFaEnabledBadge : t.twoFaDisabledBadge}
                    </span>
                  </div>
                  <div style={{ fontSize: 13, color: 'var(--text-secondary)', lineHeight: 1.45 }}>
                    {t.twoFaSubtitle}
                  </div>
                  {twoFaStatus.enabled && (
                    <div style={{ fontSize: 12.5, color: 'var(--text-muted)', marginTop: 2 }}>
                      {t.twoFaRemainingCodes}: <strong style={{ color: 'var(--text)' }}>{twoFaStatus.remainingBackupCodes}</strong> / 6
                    </div>
                  )}
                </div>
              </div>

              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                {twoFaStatus.enabled ? (
                  <button
                    type="button"
                    className="btn btn-danger btn-sm"
                    onClick={() => setTwoFaModalMode('disable')}
                    data-testid="twofa-open-disable"
                  >
                    {t.twoFaDisableBtn}
                  </button>
                ) : (
                  <button
                    type="button"
                    className="btn btn-primary btn-sm"
                    onClick={() => setTwoFaModalMode('setup')}
                    data-testid="twofa-open-setup"
                  >
                    <ShieldCheck size={14} /> {t.twoFaSetupBtn}
                  </button>
                )}
              </div>
            </div>
          </div>

          {/* Change Password Card */}
          <div className="card" style={{ padding: 18 }}>
            <div style={{ fontWeight: 700, fontSize: 15, display: 'flex', alignItems: 'center', gap: 8, marginBottom: 12 }}>
              <KeyRound size={16} color="var(--accent)" /> Смена пароля
            </div>
            <form onSubmit={handleChangePassword} style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <div className="grid-2">
                <input className="input" type="password" required placeholder="Текущий пароль" value={passForm.currentPassword} onChange={(e) => setPassForm({ ...passForm, currentPassword: e.target.value })} />
                <input className="input" type="password" required minLength={6} placeholder="Новый пароль" value={passForm.newPassword} onChange={(e) => setPassForm({ ...passForm, newPassword: e.target.value })} />
              </div>
              <button type="submit" className="btn btn-secondary btn-sm" disabled={busy} style={{ alignSelf: 'flex-start' }}>
                Обновить пароль
              </button>
            </form>
          </div>
        </>
      )}

      {/* Setup / Disable 2FA Modal */}
      {twoFaModalMode && (
        <TwoFactorModal
          mode={twoFaModalMode}
          t={t}
          onClose={() => setTwoFaModalMode(null)}
          onCompleted={(nextStatus) => {
            setTwoFaStatus(nextStatus);
            setTwoFaModalMode(null);
            if (user) {
              onProfileUpdated({ ...user, twoFactorEnabled: nextStatus.enabled });
            }
            onNotify(
              nextStatus.enabled ? t.twoFaEnabledSuccess : t.twoFaDisableTitle,
              nextStatus.enabled
                ? 'Защита по TOTP активирована для вашего аккаунта.'
                : 'Двухфакторная аутентификация отключена.'
            );
          }}
        />
      )}

      {/* 2FA Modal Fallback when switching to a 2FA-enabled demo account while already signed in */}
      {user && pendingTwoFa && (
        <div className="modal-backdrop" onClick={resetPendingTwoFa}>
          <div className="modal-sheet" onClick={(e) => e.stopPropagation()}>
            {renderTwoFactorLoginStep()}
          </div>
        </div>
      )}
    </div>
  );
}
