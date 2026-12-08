import React, { useMemo, useState } from 'react';
import {
  UserPlus,
  LogIn,
  CheckCircle2,
  AlertCircle,
  ArrowRight,
  ArrowLeft,
  ShieldCheck,
  HeartPulse,
  Plus,
  Sun,
  Moon,
  Sparkles,
} from 'lucide-react';
import { apiFetch } from '../lib/api';
import { SanaLogo } from './SanaLogo';
import { OtpInput } from './OtpInput';

const BLOOD_TYPES = ['O+', 'O-', 'A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'Не знаю'];

const PRESET_ALLERGIES = [
  'Нет аллергий',
  'Пенициллин',
  'Аспирин',
  'Лидокаин',
  'Ибупрофен',
  'Пыльца',
];

const DEMO_ACCOUNTS = [
  { label: 'Пациент', email: 'patient@sana.app', pass: 'Patient123!' },
  { label: 'Врач', email: 'doctor@sana.app', pass: 'Doctor123!' },
  { label: 'Админ', email: 'admin@sana.app', pass: 'Admin123!' },
];

/**
 * Parses Kazakhstan 12-digit IIN (ИИН):
 * YYMMDD + 7th digit:
 * 1/3/5 -> MALE (18xx / 19xx / 20xx)
 * 2/4/6 -> FEMALE (18xx / 19xx / 20xx)
 */
export function parseKazakhstanIin(rawIin) {
  const digits = (rawIin || '').replace(/\D/g, '');
  if (digits.length !== 12) return null;

  const yy = Number(digits.slice(0, 2));
  const mm = Number(digits.slice(2, 4));
  const dd = Number(digits.slice(4, 6));
  const seventh = Number(digits[6]);

  const centuryMap = {
    1: { base: 1800, gender: 'MALE' },
    2: { base: 1800, gender: 'FEMALE' },
    3: { base: 1900, gender: 'MALE' },
    4: { base: 1900, gender: 'FEMALE' },
    5: { base: 2000, gender: 'MALE' },
    6: { base: 2000, gender: 'FEMALE' },
  };

  const meta = centuryMap[seventh];
  if (!meta) return { valid: false, reason: 'century' };

  const year = meta.base + yy;
  if (mm < 1 || mm > 12 || dd < 1 || dd > 31) return { valid: false, reason: 'date' };

  const d = new Date(year, mm - 1, dd);
  if (d.getFullYear() !== year || d.getMonth() !== mm - 1 || d.getDate() !== dd) {
    return { valid: false, reason: 'date' };
  }
  if (d.getTime() > Date.now()) {
    return { valid: false, reason: 'future' };
  }

  const ddStr = String(dd).padStart(2, '0');
  const mmStr = String(mm).padStart(2, '0');
  return {
    valid: true,
    isoDate: `${year}-${mmStr}-${ddStr}`,
    displayDate: `${ddStr}.${mmStr}.${year}`,
    gender: meta.gender,
  };
}

/**
 * Formats Kazakhstan phone mask: +7 (7__) ___-__-__
 * Supports typing from scratch (7 -> +7 (7), pasting 10-digit (7071234567),
 * or pasting 11-digit (+77071234567 / 87071234567).
 */
function formatKzPhone(raw) {
  const trimmed = (raw || '').trim();
  const digits = trimmed.replace(/\D/g, '');
  if (!digits) return '';

  let rest;
  if (trimmed.startsWith('+7')) {
    rest = digits.slice(1);
    if (!rest) return '';
  } else if (digits.length === 11 && (digits.startsWith('7') || digits.startsWith('8'))) {
    rest = digits.slice(1);
  } else if (digits.startsWith('8') && digits.length > 1) {
    rest = digits.slice(1);
  } else {
    rest = digits;
  }

  rest = rest.slice(0, 10);
  let out = '+7';
  if (rest.length > 0) out += ` (${rest.slice(0, 3)}`;
  if (rest.length >= 3) out += ')';
  if (rest.length > 3) out += ` ${rest.slice(3, 6)}`;
  if (rest.length > 6) out += `-${rest.slice(6, 8)}`;
  if (rest.length > 8) out += `-${rest.slice(8, 10)}`;
  return out;
}

export function AuthScreen({ t, lang, setLang, theme, setTheme, onAuthSuccess }) {
  // Default tab: Registration for new users
  const [mode, setMode] = useState('register'); // 'register' | 'login'
  const [regStep, setRegStep] = useState(1); // 1: Basic + IIN, 2: Medical Card
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  // Registration Step 1
  const [iin, setIin] = useState('');
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');

  // Registration Step 2 (Medical Card)
  const [bloodType, setBloodType] = useState('Не знаю');
  const [allergies, setAllergies] = useState(['Нет аллергий']);
  const [customAllergy, setCustomAllergy] = useState('');
  const [chronicConditions, setChronicConditions] = useState('');
  const [emergencyContact, setEmergencyContact] = useState('');
  const [consent, setConsent] = useState(false);

  // Login + 2FA Step 2
  const [loginForm, setLoginForm] = useState({ email: '', password: '' });
  const [pendingTwoFa, setPendingTwoFa] = useState(null); // { tempToken, email }
  const [twoFaCode, setTwoFaCode] = useState('');
  const [useBackupCode, setUseBackupCode] = useState(false);

  const parsedIin = useMemo(() => parseKazakhstanIin(iin), [iin]);

  const genderLabel = (gender) => {
    if (lang === 'kk') return gender === 'MALE' ? 'Ер' : 'Әйел';
    if (lang === 'en') return gender === 'MALE' ? 'Male' : 'Female';
    return gender === 'MALE' ? 'Муж' : 'Жен';
  };

  const resetTwoFa = () => {
    setPendingTwoFa(null);
    setTwoFaCode('');
    setUseBackupCode(false);
    setError('');
  };

  const handleToggleAllergy = (tag) => {
    if (tag === 'Нет аллергий') {
      setAllergies(['Нет аллергий']);
      return;
    }
    setAllergies((prev) => {
      const withoutNone = prev.filter((item) => item !== 'Нет аллергий');
      if (withoutNone.includes(tag)) {
        const next = withoutNone.filter((item) => item !== tag);
        return next.length === 0 ? ['Нет аллергий'] : next;
      }
      return [...withoutNone, tag];
    });
  };

  const handleAddCustomAllergy = () => {
    const val = customAllergy.trim();
    if (!val) return;
    setAllergies((prev) => {
      const withoutNone = prev.filter((item) => item !== 'Нет аллергий');
      if (withoutNone.some((a) => a.toLowerCase() === val.toLowerCase())) return withoutNone;
      return [...withoutNone, val];
    });
    setCustomAllergy('');
  };

  const handleNextStep = (e) => {
    e.preventDefault();
    setError('');
    if (!parsedIin || !parsedIin.valid) {
      setError('Введите корректный 12-значный ИИН (стандарта РК).');
      return;
    }
    if (fullName.trim().length < 2) {
      setError('Введите ваше ФИО.');
      return;
    }
    if (!email.trim() || !email.includes('@')) {
      setError('Введите корректный email.');
      return;
    }
    if (password.length < 6) {
      setError('Пароль должен содержать минимум 6 символов.');
      return;
    }
    setRegStep(2);
  };

  const handleRegisterSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (!consent) {
      setError('Необходимо согласие на обработку медицинских данных.');
      return;
    }
    setBusy(true);
    try {
      const cleanAllergies = allergies.filter((a) => a !== 'Нет аллергий');
      const res = await apiFetch('/auth/register', {
        method: 'POST',
        body: {
          iin,
          fullName: fullName.trim(),
          phone: phone.trim() || null,
          email: email.trim().toLowerCase(),
          password,
          birthDate: parsedIin?.isoDate || null,
          gender: parsedIin?.gender || null,
          bloodType: bloodType === 'Не знаю' ? 'Не указана' : bloodType,
          allergies: cleanAllergies,
          chronicConditions: chronicConditions.trim() || null,
          emergencyContact: emergencyContact.trim() || null,
        },
      });
      await onAuthSuccess(res);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  const doLogin = async (loginEmail, loginPassword) => {
    setBusy(true);
    setError('');
    try {
      const res = await apiFetch('/auth/login', {
        method: 'POST',
        body: { email: loginEmail, password: loginPassword },
      });
      if (res.requiresTwoFactor && res.tempToken) {
        setMode('login');
        setPendingTwoFa({ tempToken: res.tempToken, email: loginEmail });
        setTwoFaCode('');
        setUseBackupCode(false);
        return;
      }
      resetTwoFa();
      await onAuthSuccess(res);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  const handleVerifyTwoFa = async (codeOverride) => {
    if (!pendingTwoFa || busy) return;
    const codeVal = (typeof codeOverride === 'string' ? codeOverride : twoFaCode).trim();
    if (!useBackupCode && codeVal.length !== 6) {
      setError(t.twoFaEnterSixDigits);
      return;
    }
    if (useBackupCode && codeVal.replace(/[^A-Za-z0-9]/g, '').length < 8) {
      setError(t.twoFaInvalidCode);
      return;
    }
    setBusy(true);
    setError('');
    try {
      const res = await apiFetch('/auth/verify-2fa', {
        method: 'POST',
        body: { tempToken: pendingTwoFa.tempToken, code: codeVal },
      });
      resetTwoFa();
      await onAuthSuccess(res);
    } catch (err) {
      setError(err.message || t.twoFaInvalidCode);
    } finally {
      setBusy(false);
    }
  };

  const formatBackupInput = (raw) => {
    const clean = raw.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 8);
    return clean.length > 4 ? `${clean.slice(0, 4)}-${clean.slice(4)}` : clean;
  };

  return (
    <div className="auth-gate" data-testid="auth-screen">
      <div className="auth-gate-container">
        {/* Top brand bar + theme & language switcher */}
        <div className="auth-gate-topbar">
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <SanaLogo size={38} />
            <div>
              <div className="brand-font" style={{ fontWeight: 800, fontSize: 20, letterSpacing: '-0.03em' }}>
                Sana
              </div>
              <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: -2 }}>{t.brandSub}</div>
            </div>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
            {['ru', 'kk', 'en'].map((code) => (
              <button
                key={code}
                type="button"
                onClick={() => setLang(code)}
                className="btn-sm"
                style={{
                  padding: '6px 9px',
                  fontSize: 11.5,
                  fontWeight: 700,
                  border: lang === code ? '1px solid var(--accent)' : '1px solid var(--border)',
                  background: lang === code ? 'var(--accent-soft)' : 'var(--surface)',
                  color: lang === code ? 'var(--accent)' : 'var(--text-muted)',
                }}
              >
                {code === 'kk' ? 'ҚАЗ' : code.toUpperCase()}
              </button>
            ))}
            <button
              type="button"
              onClick={() => setTheme(theme === 'dark' ? 'light' : 'dark')}
              aria-label="Toggle theme"
              style={{
                width: 32,
                height: 32,
                borderRadius: 10,
                display: 'inline-flex',
                alignItems: 'center',
                justifyContent: 'center',
                background: 'var(--surface)',
                border: '1px solid var(--border)',
                color: 'var(--text)',
              }}
            >
              {theme === 'dark' ? <Sun size={15} /> : <Moon size={15} />}
            </button>
          </div>
        </div>

        {/* Main Auth Card */}
        <div className="card auth-gate-card">
          {/* Header Tabs (hide when on 2FA verify step) */}
          {!pendingTwoFa && (
            <div className="auth-tabs" role="tablist">
              <button
                type="button"
                role="tab"
                aria-selected={mode === 'register'}
                className={`auth-tab ${mode === 'register' ? 'is-active' : ''}`}
                onClick={() => { setMode('register'); setError(''); }}
                data-testid="auth-tab-register"
              >
                <UserPlus size={15} /> {t.registerTab}
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={mode === 'login'}
                className={`auth-tab ${mode === 'login' ? 'is-active' : ''}`}
                onClick={() => { setMode('login'); setError(''); }}
                data-testid="auth-tab-login"
              >
                <LogIn size={15} /> {t.loginTab}
              </button>
            </div>
          )}

          {error && (
            <div className="auth-error-banner" role="alert">
              <AlertCircle size={16} style={{ flexShrink: 0 }} />
              <span>{error}</span>
            </div>
          )}

          {/* ==================== REGISTRATION FLOW ==================== */}
          {mode === 'register' && (
            <div>
              {/* Step progress bar */}
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 8 }}>
                <span style={{ fontSize: 12.5, fontWeight: 700, color: 'var(--accent)' }}>
                  {regStep === 1 ? t.regStep1Title : t.regStep2Title}
                </span>
                <span style={{ fontSize: 12, color: 'var(--text-muted)', fontWeight: 600 }}>
                  {regStep} / 2
                </span>
              </div>
              <div style={{ display: 'flex', gap: 6, marginBottom: 16 }}>
                <div style={{ flex: 1, height: 4, borderRadius: 99, background: 'var(--accent)' }} />
                <div
                  style={{
                    flex: 1,
                    height: 4,
                    borderRadius: 99,
                    background: regStep === 2 ? 'var(--accent)' : 'var(--surface-subtle)',
                    transition: 'background-color 0.2s ease',
                  }}
                />
              </div>

              {/* STEP 1: IIN + Personal details */}
              {regStep === 1 ? (
                <form onSubmit={handleNextStep} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                  <div>
                    <label className="auth-label">{t.iinLabel}</label>
                    <input
                      className="input"
                      type="text"
                      inputMode="numeric"
                      maxLength={12}
                      required
                      placeholder="000101500000"
                      value={iin}
                      onChange={(e) => {
                        setIin(e.target.value.replace(/\D/g, '').slice(0, 12));
                        if (error) setError('');
                      }}
                      data-testid="reg-iin-input"
                    />
                    {iin.length === 12 && parsedIin?.valid && (
                      <div className="iin-badge is-valid" data-testid="iin-parsed-badge">
                        <CheckCircle2 size={14} />
                        <span>
                          {t.iinRecognized}: {parsedIin.displayDate}, {genderLabel(parsedIin.gender)}
                        </span>
                      </div>
                    )}
                    {iin.length === 12 && parsedIin && !parsedIin.valid && (
                      <div className="iin-badge is-invalid">
                        <AlertCircle size={14} />
                        <span>{t.iinInvalid}</span>
                      </div>
                    )}
                  </div>

                  <div>
                    <label className="auth-label">{t.fullNameLabel}</label>
                    <input
                      className="input"
                      required
                      placeholder="Алихан Нурланов"
                      value={fullName}
                      onChange={(e) => setFullName(e.target.value)}
                      data-testid="reg-fullname-input"
                    />
                  </div>

                  <div className="grid-2">
                    <div>
                      <label className="auth-label">{t.phoneLabel}</label>
                      <input
                        className="input"
                        type="tel"
                        placeholder="+7 (7__) ___-__-__"
                        value={phone}
                        onChange={(e) => setPhone(formatKzPhone(e.target.value))}
                        data-testid="reg-phone-input"
                      />
                    </div>
                    <div>
                      <label className="auth-label">Email</label>
                      <input
                        className="input"
                        type="email"
                        required
                        placeholder="you@sana.app"
                        value={email}
                        onChange={(e) => setEmail(e.target.value)}
                        data-testid="reg-email-input"
                      />
                    </div>
                  </div>

                  <div>
                    <label className="auth-label">{t.passwordLabel}</label>
                    <input
                      className="input"
                      type="password"
                      required
                      minLength={6}
                      placeholder={t.passwordPlaceholder}
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      data-testid="reg-password-input"
                    />
                  </div>

                  <button
                    type="submit"
                    className="btn btn-primary"
                    style={{ marginTop: 4, height: 46, borderRadius: 14 }}
                    data-testid="reg-next-step-btn"
                  >
                    {t.regNextMedCard} <ArrowRight size={16} />
                  </button>
                </form>
              ) : (
                /* STEP 2: Medical Card (Blood Type, Allergies, Chronic, Emergency, Consent) */
                <form onSubmit={handleRegisterSubmit} style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
                  <div>
                    <label className="auth-label" style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                      <HeartPulse size={14} color="var(--accent)" /> {t.bloodType}
                    </label>
                    <div className="auth-chip-grid">
                      {BLOOD_TYPES.map((bt) => (
                        <button
                          key={bt}
                          type="button"
                          onClick={() => setBloodType(bt)}
                          className={`auth-chip ${bloodType === bt ? 'is-selected' : ''}`}
                        >
                          {bt}
                        </button>
                      ))}
                    </div>
                  </div>

                  <div>
                    <label className="auth-label">{t.allergies}</label>
                    <div className="auth-chip-grid">
                      {PRESET_ALLERGIES.map((tag) => (
                        <button
                          key={tag}
                          type="button"
                          onClick={() => handleToggleAllergy(tag)}
                          className={`auth-chip ${allergies.includes(tag) ? 'is-selected' : ''}`}
                        >
                          {tag}
                        </button>
                      ))}
                      {allergies
                        .filter((a) => !PRESET_ALLERGIES.includes(a))
                        .map((custom) => (
                          <button
                            key={custom}
                            type="button"
                            onClick={() => handleToggleAllergy(custom)}
                            className="auth-chip is-selected"
                          >
                            {custom} ×
                          </button>
                        ))}
                    </div>

                    <div style={{ display: 'flex', gap: 8, marginTop: 8 }}>
                      <input
                        className="input"
                        placeholder={t.customAllergyPlaceholder}
                        value={customAllergy}
                        onChange={(e) => setCustomAllergy(e.target.value)}
                        onKeyDown={(e) => {
                          if (e.key === 'Enter') {
                            e.preventDefault();
                            handleAddCustomAllergy();
                          }
                        }}
                      />
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        onClick={handleAddCustomAllergy}
                        style={{ flexShrink: 0 }}
                      >
                        <Plus size={15} />
                      </button>
                    </div>
                  </div>

                  <div className="grid-2">
                    <div>
                      <label className="auth-label">{t.chronicOptional}</label>
                      <input
                        className="input"
                        placeholder="Например: астма, ринит..."
                        value={chronicConditions}
                        onChange={(e) => setChronicConditions(e.target.value)}
                      />
                    </div>
                    <div>
                      <label className="auth-label">{t.emergencyContactLabel}</label>
                      <input
                        className="input"
                        placeholder="Имя • +7 (7__) ..."
                        value={emergencyContact}
                        onChange={(e) => setEmergencyContact(e.target.value)}
                      />
                    </div>
                  </div>

                  <label className="auth-consent">
                    <input
                      type="checkbox"
                      checked={consent}
                      onChange={(e) => {
                        setConsent(e.target.checked);
                        if (error) setError('');
                      }}
                      data-testid="reg-consent-checkbox"
                    />
                    <span>{t.medConsentText}</span>
                  </label>

                  <div style={{ display: 'flex', gap: 10, marginTop: 4 }}>
                    <button
                      type="button"
                      className="btn btn-secondary"
                      disabled={busy}
                      onClick={() => { setError(''); setRegStep(1); }}
                    >
                      <ArrowLeft size={15} /> {t.twoFaBack}
                    </button>
                    <button
                      type="submit"
                      className="btn btn-primary"
                      disabled={busy || !consent}
                      style={{ flex: 1, height: 46, borderRadius: 14 }}
                      data-testid="reg-submit-btn"
                    >
                      {busy ? t.twoFaChecking : t.regFinishBtn}
                    </button>
                  </div>
                </form>
              )}
            </div>
          )}

          {/* ==================== LOGIN + 2FA FLOW ==================== */}
          {mode === 'login' && !pendingTwoFa && (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                doLogin(loginForm.email, loginForm.password);
              }}
              style={{ display: 'flex', flexDirection: 'column', gap: 12 }}
            >
              <div>
                <label className="auth-label">Email</label>
                <input
                  className="input"
                  type="email"
                  required
                  placeholder="patient@sana.app"
                  value={loginForm.email}
                  onChange={(e) => setLoginForm({ ...loginForm, email: e.target.value })}
                  data-testid="login-email-input"
                />
              </div>
              <div>
                <label className="auth-label">{t.passwordLabel}</label>
                <input
                  className="input"
                  type="password"
                  required
                  placeholder="••••••••"
                  value={loginForm.password}
                  onChange={(e) => setLoginForm({ ...loginForm, password: e.target.value })}
                  data-testid="login-password-input"
                />
              </div>
              <button
                type="submit"
                className="btn btn-primary"
                disabled={busy}
                style={{ marginTop: 4, height: 46, borderRadius: 14 }}
                data-testid="login-submit-btn"
              >
                {busy ? 'Входим...' : t.loginTab}
              </button>
            </form>
          )}

          {mode === 'login' && pendingTwoFa && (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 15 }} data-testid="twofa-login-step">
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <div className="twofa-shield-badge">
                  <ShieldCheck size={22} />
                </div>
                <div>
                  <h3 style={{ fontSize: 17, fontWeight: 800 }}>{t.twoFaLoginTitle}</h3>
                  <div style={{ fontSize: 12.5, color: 'var(--text-muted)', marginTop: 2 }}>{pendingTwoFa.email}</div>
                </div>
              </div>

              <p style={{ margin: 0, fontSize: 13.5, color: 'var(--text-secondary)', lineHeight: 1.5 }}>
                {useBackupCode ? t.twoFaLoginBackupSubtitle : t.twoFaLoginSubtitle}
              </p>

              {!useBackupCode ? (
                <OtpInput
                  value={twoFaCode}
                  onChange={(val) => { setTwoFaCode(val); if (error) setError(''); }}
                  onComplete={(val) => handleVerifyTwoFa(val)}
                  disabled={busy}
                  autoFocus
                  hasError={Boolean(error)}
                />
              ) : (
                <input
                  className="input twofa-backup-input"
                  type="text"
                  autoFocus
                  data-selectable="true"
                  placeholder="XXXX-XXXX"
                  value={twoFaCode}
                  onChange={(e) => {
                    setTwoFaCode(formatBackupInput(e.target.value));
                    if (error) setError('');
                  }}
                />
              )}

              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                <button
                  type="button"
                  className="btn-sm"
                  style={{ color: 'var(--accent)', fontWeight: 700, padding: '6px 2px' }}
                  onClick={() => {
                    setUseBackupCode((p) => !p);
                    setTwoFaCode('');
                    setError('');
                  }}
                >
                  {useBackupCode ? t.twoFaUseTotp : t.twoFaUseBackup}
                </button>
                <div style={{ display: 'flex', gap: 8 }}>
                  <button type="button" className="btn btn-secondary btn-sm" disabled={busy} onClick={resetTwoFa}>
                    <ArrowLeft size={14} /> {t.twoFaBack}
                  </button>
                  <button
                    type="button"
                    className="btn btn-primary btn-sm"
                    disabled={busy || (!useBackupCode ? twoFaCode.length !== 6 : twoFaCode.replace(/[^A-Za-z0-9]/g, '').length < 8)}
                    onClick={() => handleVerifyTwoFa()}
                  >
                    {busy ? t.twoFaChecking : t.twoFaVerifyLoginBtn}
                  </button>
                </div>
              </div>
            </div>
          )}
        </div>

        {/* Compact Quick Demo Login Strip for Presentation */}
        <div className="auth-demo-bar" data-testid="auth-demo-bar">
          <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12, fontWeight: 700, color: 'var(--text-muted)' }}>
            <Sparkles size={13} color="var(--accent)" />
            <span>{t.quickDemoLogin}:</span>
          </div>
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
            {DEMO_ACCOUNTS.map((acc) => (
              <button
                key={acc.email}
                type="button"
                disabled={busy}
                onClick={() => doLogin(acc.email, acc.pass)}
                className="btn btn-secondary btn-sm"
                style={{ fontSize: 12, padding: '6px 11px' }}
                data-testid={`demo-login-${acc.email.split('@')[0]}`}
              >
                {acc.label}
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
