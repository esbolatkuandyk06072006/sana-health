import React, { useMemo, useState } from 'react';
import { CreditCard, ShieldCheck, X, Sparkles, Lock } from 'lucide-react';
import { apiFetch } from '../lib/api';

const CARD_THEMES = {
  KASPI: { name: 'Kaspi Gold', bg: 'linear-gradient(135deg, #D97706 0%, #B45309 50%, #78350F 100%)', chip: '#FEF3C7' },
  HALYK: { name: 'Halyk Bank', bg: 'linear-gradient(135deg, #059669 0%, #047857 55%, #064E3B 100%)', chip: '#D1FAE5' },
  FREEDOM: { name: 'Freedom Bank', bg: 'linear-gradient(135deg, #16A34A 0%, #15803D 55%, #14532D 100%)', chip: '#DCFCE7' },
  MASTERCARD: { name: 'Mastercard', bg: 'linear-gradient(135deg, #9F1239 0%, #881337 55%, #4C0519 100%)', chip: '#FFE4E6' },
  VISA: { name: 'Visa', bg: 'linear-gradient(135deg, #1E3A8A 0%, #1E40AF 55%, #0F172A 100%)', chip: '#DBEAFE' },
};

function detectBrand(digits) {
  if (digits.startsWith('4400') || digits.startsWith('5169')) return 'KASPI';
  if (digits.startsWith('4003') || digits.startsWith('4405')) return 'HALYK';
  if (digits.startsWith('5275')) return 'FREEDOM';
  if (digits.startsWith('5') || digits.startsWith('2')) return 'MASTERCARD';
  return 'VISA';
}

function formatCardNumber(val) {
  const d = val.replace(/\D/g, '').slice(0, 16);
  return d.replace(/(\d{4})(?=\d)/g, '$1 ');
}

export function CardVisual({ brand, last4, cardNumberFormatted, cardHolder, expiry, compact = false }) {
  const style = CARD_THEMES[brand] || CARD_THEMES.VISA;
  return (
    <div
      style={{
        background: style.bg,
        color: '#FFFFFF',
        borderRadius: compact ? 16 : 20,
        padding: compact ? '14px 16px' : '20px 22px',
        minHeight: compact ? 128 : 178,
        display: 'flex',
        flexDirection: 'column',
        justifyContent: 'space-between',
        position: 'relative',
        overflow: 'hidden',
        boxShadow: '0 14px 34px rgba(15, 23, 42, 0.25)',
      }}
    >
      <div style={{ position: 'absolute', right: -30, top: -30, width: 130, height: 130, borderRadius: '50%', background: 'rgba(255,255,255,0.09)' }} />
      <div style={{ position: 'absolute', left: -24, bottom: -40, width: 140, height: 140, borderRadius: '50%', background: 'rgba(255,255,255,0.06)' }} />

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', position: 'relative', zIndex: 1 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <div style={{ width: compact ? 28 : 34, height: compact ? 20 : 24, borderRadius: 6, background: style.chip, opacity: 0.9 }} />
          <span style={{ fontWeight: 800, fontSize: compact ? 13 : 15, letterSpacing: '0.02em' }}>{style.name}</span>
        </div>
        <CreditCard size={compact ? 18 : 22} style={{ opacity: 0.85 }} />
      </div>

      <div style={{ fontFamily: 'ui-monospace, SFMono-Regular, Menlo, monospace', fontSize: compact ? 15 : 19, fontWeight: 700, letterSpacing: '0.12em', position: 'relative', zIndex: 1 }}>
        {cardNumberFormatted || `•••• •••• •••• ${last4 || '0000'}`}
      </div>

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-end', fontSize: compact ? 11 : 12, position: 'relative', zIndex: 1 }}>
        <div>
          <div style={{ opacity: 0.7, fontSize: 9.5, textTransform: 'uppercase' }}>Владелец</div>
          <div style={{ fontWeight: 700, letterSpacing: '0.04em' }}>{(cardHolder || 'CARD HOLDER').toUpperCase()}</div>
        </div>
        <div style={{ textAlign: 'right' }}>
          <div style={{ opacity: 0.7, fontSize: 9.5, textTransform: 'uppercase' }}>Срок</div>
          <div style={{ fontWeight: 700 }}>{expiry || '12/28'}</div>
        </div>
      </div>
    </div>
  );
}

export function PaymentCardModal({ onClose, onCardAdded }) {
  const [cardNumber, setCardNumber] = useState('');
  const [cardHolder, setCardHolder] = useState('');
  const [expiry, setExpiry] = useState('');
  const [cvv, setCvv] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const digits = cardNumber.replace(/\D/g, '');
  const brand = useMemo(() => detectBrand(digits), [digits]);

  const handleExpiryChange = (val) => {
    const d = val.replace(/\D/g, '').slice(0, 4);
    if (d.length >= 3) setExpiry(`${d.slice(0, 2)}/${d.slice(2)}`);
    else setExpiry(d);
  };

  const fillDemoKaspi = () => {
    // Valid Luhn 16-digit Kaspi Gold demo card
    setCardNumber('4400 4301 2345 6789');
    setCardHolder('DANIYAR SERIKBAYEV');
    setExpiry('08/29');
    setCvv('742');
    setError('');
  };

  const fillDemoHalyk = () => {
    // Valid Luhn 16-digit Halyk Bank demo card
    setCardNumber('4003 0301 2345 6788');
    setCardHolder('DANIYAR SERIKBAYEV');
    setExpiry('11/28');
    setCvv('319');
    setError('');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    const parts = expiry.split('/');
    if (parts.length !== 2) {
      setError('Укажите срок действия в формате ММ/ГГ (например, 08/29).');
      return;
    }
    const month = parseInt(parts[0], 10);
    const year = 2000 + parseInt(parts[1], 10);
    if (isNaN(month) || month < 1 || month > 12 || isNaN(year)) {
      setError('Некорректный срок действия карты.');
      return;
    }
    setSubmitting(true);
    setError('');
    try {
      const added = await apiFetch('/cards', {
        method: 'POST',
        body: {
          cardNumber: digits,
          cardHolder: cardHolder.trim(),
          expiryMonth: month,
          expiryYear: year,
          cvv,
          bankName: brand,
        },
      });
      onCardAdded(added);
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose} style={{ zIndex: 80 }}>
      <div className="modal-sheet" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 460 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
          <h3 style={{ fontSize: 18, fontWeight: 800 }}>Привязать банковскую карту</h3>
          <button className="btn-secondary btn-sm" onClick={onClose} style={{ padding: 6 }}>
            <X size={17} />
          </button>
        </div>

        <CardVisual
          brand={brand}
          cardNumberFormatted={cardNumber || '4400 •••• •••• ••••'}
          cardHolder={cardHolder || 'IVAN IVANOV'}
          expiry={expiry || 'MM/YY'}
        />

        <div style={{ display: 'flex', gap: 6, marginTop: 12, marginBottom: 12, flexWrap: 'wrap' }}>
          <button type="button" className="btn-secondary btn-sm" onClick={fillDemoKaspi} style={{ fontSize: 12 }}>
            <Sparkles size={13} /> Демо Kaspi Gold
          </button>
          <button type="button" className="btn-secondary btn-sm" onClick={fillDemoHalyk} style={{ fontSize: 12 }}>
            <Sparkles size={13} /> Демо Halyk Bank
          </button>
        </div>

        <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: 11 }}>
          <div>
            <label className="field-label">Номер карты (16 цифр, проверка Луна)</label>
            <input
              className="input"
              inputMode="numeric"
              placeholder="4400 0000 0000 0000"
              value={cardNumber}
              onChange={(e) => setCardNumber(formatCardNumber(e.target.value))}
              required
            />
          </div>
          <div>
            <label className="field-label">Имя владельца (латиницей)</label>
            <input
              className="input"
              placeholder="DANIYAR SERIKBAYEV"
              value={cardHolder}
              onChange={(e) => setCardHolder(e.target.value.toUpperCase())}
              required
            />
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <div>
              <label className="field-label">Срок (ММ/ГГ)</label>
              <input
                className="input"
                inputMode="numeric"
                placeholder="08/29"
                value={expiry}
                onChange={(e) => handleExpiryChange(e.target.value)}
                required
              />
            </div>
            <div>
              <label className="field-label">CVV / CVC</label>
              <input
                className="input"
                type="password"
                inputMode="numeric"
                maxLength={4}
                placeholder="•••"
                value={cvv}
                onChange={(e) => setCvv(e.target.value.replace(/\D/g, '').slice(0, 4))}
                required
              />
            </div>
          </div>

          {error && <div style={{ color: 'var(--danger)', fontSize: 13 }}>{error}</div>}

          <div style={{ fontSize: 11.5, color: 'var(--text-muted)', display: 'flex', alignItems: 'center', gap: 6 }}>
            <Lock size={13} color="var(--accent)" /> Защита PCI-DSS: полный номер и CVV не сохраняются в базе данных.
          </div>

          <button className="btn-primary" type="submit" disabled={submitting} style={{ width: '100%', padding: '12px 16px' }}>
            <ShieldCheck size={16} /> {submitting ? 'Проверка карты...' : 'Привязать карту'}
          </button>
        </form>
      </div>
    </div>
  );
}
