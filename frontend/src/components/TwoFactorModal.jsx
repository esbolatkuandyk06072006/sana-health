import React, { useEffect, useState } from 'react';
import {
  ShieldCheck,
  ShieldOff,
  Copy,
  Check,
  X,
  ArrowRight,
  ArrowLeft,
  KeyRound,
  Smartphone,
  AlertCircle,
} from 'lucide-react';
import { apiFetch } from '../lib/api';
import { OtpInput } from './OtpInput';

function formatManualKey(key) {
  if (!key) return '';
  return key.replace(/(.{4})/g, '$1 ').trim();
}

export function TwoFactorModal({ mode = 'setup', t, onClose, onCompleted }) {
  const [step, setStep] = useState(1); // 1: QR, 2: OTP verify, 3: Backup codes
  const [loading, setLoading] = useState(mode === 'setup');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  // Setup data
  const [setupData, setSetupData] = useState(null);
  const [code, setCode] = useState('');
  const [backupCodes, setBackupCodes] = useState([]);
  const [copiedKey, setCopiedKey] = useState(false);
  const [copiedBackup, setCopiedBackup] = useState(false);

  // Disable state
  const [disableMethod, setDisableMethod] = useState('code'); // 'code' | 'password'
  const [disableCode, setDisableCode] = useState('');
  const [disablePassword, setDisablePassword] = useState('');

  useEffect(() => {
    if (mode !== 'setup') return;
    let active = true;
    setLoading(true);
    setError('');
    apiFetch('/auth/2fa/setup', { method: 'POST' })
      .then((data) => {
        if (active) setSetupData(data);
      })
      .catch((err) => {
        if (active) setError(err.message);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, [mode]);

  const copyText = async (text, onCopied) => {
    try {
      await navigator.clipboard.writeText(text);
      onCopied(true);
      setTimeout(() => onCopied(false), 2000);
    } catch {
      // Fallback for restricted clipboard contexts
      const ta = document.createElement('textarea');
      ta.value = text;
      ta.style.position = 'fixed';
      ta.style.opacity = '0';
      document.body.appendChild(ta);
      ta.select();
      try {
        document.execCommand('copy');
        onCopied(true);
        setTimeout(() => onCopied(false), 2000);
      } finally {
        document.body.removeChild(ta);
      }
    }
  };

  const handleEnable = async (otpValue = code) => {
    if (otpValue.length !== 6 || busy) return;
    setBusy(true);
    setError('');
    try {
      const res = await apiFetch('/auth/2fa/enable', {
        method: 'POST',
        body: { code: otpValue },
      });
      setBackupCodes(res.backupCodes || []);
      setStep(3);
    } catch (err) {
      setError(err.message || t.twoFaInvalidCode);
    } finally {
      setBusy(false);
    }
  };

  const handleDisable = async (e) => {
    if (e) e.preventDefault();
    if (busy) return;
    if (disableMethod === 'code' && disableCode.length !== 6) {
      setError(t.twoFaEnterSixDigits);
      return;
    }
    if (disableMethod === 'password' && !disablePassword) {
      setError(t.twoFaEnterPassword);
      return;
    }
    setBusy(true);
    setError('');
    try {
      await apiFetch('/auth/2fa/disable', {
        method: 'POST',
        body: disableMethod === 'code' ? { code: disableCode } : { password: disablePassword },
      });
      onCompleted({ enabled: false, remainingBackupCodes: 0 });
    } catch (err) {
      setError(err.message || t.twoFaInvalidCode);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={() => { if (step !== 3) onClose(); }}>
      <div className="modal-sheet" onClick={(e) => e.stopPropagation()} data-testid="twofa-modal">
        {/* Header */}
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12, marginBottom: 16 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <div
              style={{
                width: 40,
                height: 40,
                borderRadius: 13,
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                background: mode === 'disable' ? 'var(--danger-soft)' : 'var(--accent-soft)',
                color: mode === 'disable' ? 'var(--danger)' : 'var(--accent)',
                flexShrink: 0,
              }}
            >
              {mode === 'disable' ? <ShieldOff size={20} /> : <ShieldCheck size={20} />}
            </div>
            <div>
              <h3 style={{ fontSize: 17, fontWeight: 800 }}>
                {mode === 'disable' ? t.twoFaDisableTitle : t.twoFaSetupTitle}
              </h3>
              {mode === 'setup' && (
                <div style={{ fontSize: 12.5, color: 'var(--text-muted)', marginTop: 2 }}>
                  {t.twoFaStepLabel.replace('{step}', String(step)).replace('{total}', '3')}
                </div>
              )}
            </div>
          </div>
          <button
            type="button"
            onClick={() => {
              if (step === 3) {
                onCompleted({ enabled: true, remainingBackupCodes: backupCodes.length });
              } else {
                onClose();
              }
            }}
            aria-label="Close"
            style={{
              width: 32,
              height: 32,
              borderRadius: 10,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              background: 'var(--surface-subtle)',
              color: 'var(--text-muted)',
            }}
          >
            <X size={16} />
          </button>
        </div>

        {/* Setup Step Indicator */}
        {mode === 'setup' && (
          <div style={{ display: 'flex', gap: 6, marginBottom: 18 }}>
            {[1, 2, 3].map((s) => (
              <div
                key={s}
                style={{
                  flex: 1,
                  height: 4,
                  borderRadius: 99,
                  background: s <= step ? 'var(--accent)' : 'var(--surface-subtle)',
                  transition: 'background-color 0.2s ease',
                }}
              />
            ))}
          </div>
        )}

        {error && (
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
              marginBottom: 14,
            }}
          >
            <AlertCircle size={16} style={{ flexShrink: 0 }} />
            <span>{error}</span>
          </div>
        )}

        {/* ==================== SETUP MODE ==================== */}
        {mode === 'setup' && loading && (
          <div style={{ padding: '36px 0', textAlign: 'center', color: 'var(--text-muted)', fontSize: 14 }}>
            {t.twoFaGeneratingQr}
          </div>
        )}

        {/* STEP 1: QR Code + Manual Secret Key */}
        {mode === 'setup' && !loading && step === 1 && setupData && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
            <p style={{ margin: 0, fontSize: 13.5, color: 'var(--text-secondary)', lineHeight: 1.5 }}>
              {t.twoFaStep1Desc}
            </p>

            {/* Crisp white QR container so dark mode scanners always read cleanly */}
            <div style={{ display: 'flex', justifyContent: 'center' }}>
              <div className="twofa-qr-frame">
                <img
                  src={setupData.qrCodeBase64}
                  alt="2FA QR Code"
                  width={200}
                  height={200}
                  style={{ display: 'block', borderRadius: 10 }}
                />
              </div>
            </div>

            {/* Manual secret key with selectable text + Copy button */}
            <div
              style={{
                padding: 13,
                borderRadius: 14,
                background: 'var(--surface-subtle)',
                border: '1px solid var(--border)',
                display: 'flex',
                flexDirection: 'column',
                gap: 8,
              }}
            >
              <div style={{ fontSize: 12, fontWeight: 600, color: 'var(--text-muted)' }}>
                {t.twoFaManualKeyLabel}
              </div>
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10, flexWrap: 'wrap' }}>
                <code
                  data-selectable="true"
                  className="twofa-secret-code"
                  data-testid="twofa-manual-key"
                >
                  {formatManualKey(setupData.manualKey)}
                </code>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => copyText(setupData.manualKey, setCopiedKey)}
                >
                  {copiedKey ? <Check size={14} color="var(--success)" /> : <Copy size={14} />}
                  {copiedKey ? t.twoFaCopied : t.twoFaCopy}
                </button>
              </div>
            </div>

            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8, marginTop: 4 }}>
              <button type="button" className="btn btn-secondary" onClick={onClose}>
                {t.cancelBtn}
              </button>
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => { setError(''); setStep(2); }}
                data-testid="twofa-next-step"
              >
                {t.twoFaNext} <ArrowRight size={15} />
              </button>
            </div>
          </div>
        )}

        {/* STEP 2: Verify 6-digit OTP */}
        {mode === 'setup' && step === 2 && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10, color: 'var(--text-secondary)', fontSize: 13.5, lineHeight: 1.5 }}>
              <Smartphone size={18} color="var(--accent)" style={{ flexShrink: 0 }} />
              <span>{t.twoFaStep2Desc}</span>
            </div>

            <OtpInput
              value={code}
              onChange={(val) => { setCode(val); if (error) setError(''); }}
              onComplete={(val) => handleEnable(val)}
              disabled={busy}
              autoFocus
              hasError={Boolean(error)}
            />

            <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, marginTop: 6 }}>
              <button
                type="button"
                className="btn btn-secondary"
                disabled={busy}
                onClick={() => { setError(''); setCode(''); setStep(1); }}
              >
                <ArrowLeft size={15} /> {t.twoFaBack}
              </button>
              <button
                type="button"
                className="btn btn-primary"
                disabled={busy || code.length !== 6}
                onClick={() => handleEnable(code)}
                data-testid="twofa-confirm-enable"
              >
                {busy ? t.twoFaChecking : t.twoFaConfirmEnable}
              </button>
            </div>
          </div>
        )}

        {/* STEP 3: Success + 6 Single-Use Backup Codes */}
        {mode === 'setup' && step === 3 && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
            <div
              style={{
                padding: 14,
                borderRadius: 14,
                background: 'var(--success-soft)',
                border: '1px solid rgba(5, 150, 105, 0.25)',
                color: 'var(--success)',
                display: 'flex',
                alignItems: 'center',
                gap: 10,
                fontWeight: 700,
                fontSize: 14,
              }}
            >
              <ShieldCheck size={20} style={{ flexShrink: 0 }} />
              <span>{t.twoFaEnabledSuccess}</span>
            </div>

            <p style={{ margin: 0, fontSize: 13, color: 'var(--text-secondary)', lineHeight: 1.5 }}>
              {t.twoFaBackupDesc}
            </p>

            <div className="twofa-backup-grid" data-testid="twofa-backup-codes">
              {backupCodes.map((bCode) => (
                <code key={bCode} data-selectable="true" className="twofa-backup-item">
                  {bCode}
                </code>
              ))}
            </div>

            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginTop: 4 }}>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => copyText(backupCodes.join('\n'), setCopiedBackup)}
              >
                {copiedBackup ? <Check size={15} color="var(--success)" /> : <Copy size={15} />}
                {copiedBackup ? t.twoFaCopied : t.twoFaCopyCodes}
              </button>
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => onCompleted({ enabled: true, remainingBackupCodes: backupCodes.length })}
                data-testid="twofa-done-btn"
              >
                {t.twoFaDone}
              </button>
            </div>
          </div>
        )}

        {/* ==================== DISABLE MODE ==================== */}
        {mode === 'disable' && (
          <form onSubmit={handleDisable} style={{ display: 'flex', flexDirection: 'column', gap: 15 }}>
            <p style={{ margin: 0, fontSize: 13.5, color: 'var(--text-secondary)', lineHeight: 1.5 }}>
              {t.twoFaDisableDesc}
            </p>

            <div style={{ display: 'flex', gap: 6, padding: 4, borderRadius: 12, background: 'var(--surface-subtle)', border: '1px solid var(--border)' }}>
              <button
                type="button"
                className="btn-sm"
                onClick={() => { setDisableMethod('code'); setError(''); }}
                style={{
                  flex: 1,
                  display: 'inline-flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  gap: 6,
                  fontWeight: 600,
                  background: disableMethod === 'code' ? 'var(--surface)' : 'transparent',
                  color: disableMethod === 'code' ? 'var(--text)' : 'var(--text-muted)',
                  boxShadow: disableMethod === 'code' ? 'var(--shadow-xs)' : 'none',
                }}
              >
                <Smartphone size={14} /> {t.twoFaMethodCode}
              </button>
              <button
                type="button"
                className="btn-sm"
                onClick={() => { setDisableMethod('password'); setError(''); }}
                style={{
                  flex: 1,
                  display: 'inline-flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  gap: 6,
                  fontWeight: 600,
                  background: disableMethod === 'password' ? 'var(--surface)' : 'transparent',
                  color: disableMethod === 'password' ? 'var(--text)' : 'var(--text-muted)',
                  boxShadow: disableMethod === 'password' ? 'var(--shadow-xs)' : 'none',
                }}
              >
                <KeyRound size={14} /> {t.twoFaMethodPassword}
              </button>
            </div>

            {disableMethod === 'code' ? (
              <OtpInput
                value={disableCode}
                onChange={(val) => { setDisableCode(val); if (error) setError(''); }}
                disabled={busy}
                autoFocus
                hasError={Boolean(error)}
              />
            ) : (
              <input
                type="password"
                className="input"
                autoFocus
                placeholder={t.twoFaPasswordPlaceholder}
                value={disablePassword}
                onChange={(e) => { setDisablePassword(e.target.value); if (error) setError(''); }}
              />
            )}

            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8, marginTop: 4 }}>
              <button type="button" className="btn btn-secondary" disabled={busy} onClick={onClose}>
                {t.cancelBtn}
              </button>
              <button
                type="submit"
                className="btn btn-danger"
                disabled={busy || (disableMethod === 'code' ? disableCode.length !== 6 : !disablePassword)}
                data-testid="twofa-confirm-disable"
              >
                {busy ? t.twoFaChecking : t.twoFaDisableBtn}
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}
