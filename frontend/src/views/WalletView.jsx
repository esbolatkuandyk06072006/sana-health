import React, { useEffect, useState } from 'react';
import {
  Wallet,
  PlusCircle,
  ShieldCheck,
  ArrowDownLeft,
  ArrowUpRight,
  RotateCcw,
  CheckCircle2,
  ArrowLeft,
} from 'lucide-react';
import { apiFetch } from '../lib/api';

const QUICK_AMOUNTS = [5000, 10000, 20000, 50000];

const TX_META = {
  TOP_UP: { label: 'Пополнение', sign: '+', color: 'var(--success)', bg: 'var(--success-soft)', Icon: ArrowDownLeft },
  REFUND: { label: 'Возврат средств', sign: '+', color: 'var(--success)', bg: 'var(--success-soft)', Icon: RotateCcw },
  HOLD_PAYMENT: { label: 'Резерв (защита оплаты)', sign: '−', color: 'var(--warn)', bg: 'var(--warn-soft)', Icon: ArrowUpRight },
  CONFIRMED_PAYMENT: { label: 'Оплата подтверждена', sign: '✓', color: 'var(--accent)', bg: 'var(--accent-soft)', Icon: CheckCircle2 },
};

export function WalletView({ onWalletUpdated, onBack, showToast }) {
  const [wallet, setWallet] = useState(null);
  const [amount, setAmount] = useState('10000');
  const [note, setNote] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadWallet = async () => {
    setLoading(true);
    try {
      const data = await apiFetch('/wallet');
      setWallet(data);
      if (onWalletUpdated) onWalletUpdated(data);
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadWallet();
  }, []);

  const handleTopUp = async (e) => {
    e.preventDefault();
    const numeric = Number(String(amount).replace(/\s/g, ''));
    if (!Number.isFinite(numeric) || numeric <= 0) {
      setError('Введите корректную сумму пополнения больше 0 ₸.');
      return;
    }
    setSubmitting(true);
    setError('');
    try {
      const updated = await apiFetch('/wallet/top-up', {
        method: 'POST',
        body: { amount: Math.round(numeric), note: note.trim() || 'Пополнение с банковской карты' },
      });
      setWallet(updated);
      setNote('');
      if (onWalletUpdated) onWalletUpdated(updated);
      showToast('Кошелёк пополнен', `+${Math.round(numeric).toLocaleString()} ₸ зачислено на баланс`);
    } catch (e) {
      setError(e.message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
        {onBack && (
          <button className="btn-secondary btn-sm" onClick={onBack} style={{ padding: '7px 10px' }}>
            <ArrowLeft size={16} />
          </button>
        )}
        <div>
          <h1 style={{ fontSize: 22, fontWeight: 800 }}>Кошелёк Sana</h1>
          <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
            Оплата платных клиник и анализов в тенге · Без скрытых комиссий и бонусных схем
          </div>
        </div>
      </div>

      {/* Balance Card */}
      <div
        className="card"
        style={{
          padding: 24,
          background: 'linear-gradient(135deg, #0D9488 0%, #0F766E 65%, #115E59 100%)',
          color: '#FFFFFF',
          border: 'none',
        }}
      >
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: 12 }}>
          <div>
            <div style={{ fontSize: 13, opacity: 0.85, display: 'flex', alignItems: 'center', gap: 6 }}>
              <Wallet size={16} /> Доступный баланс
            </div>
            <div style={{ fontSize: 36, fontWeight: 800, marginTop: 6, letterSpacing: '-0.03em' }}>
              {loading ? '...' : `${(wallet?.balance || 0).toLocaleString()} ₸`}
            </div>
          </div>
          <div style={{ padding: '8px 12px', borderRadius: 12, background: 'rgba(255,255,255,0.16)', fontSize: 12, fontWeight: 600, display: 'inline-flex', alignItems: 'center', gap: 6 }}>
            <ShieldCheck size={15} /> Защита оплаты (Эскроу)
          </div>
        </div>
        <div style={{ marginTop: 14, fontSize: 13, opacity: 0.92, lineHeight: 1.5 }}>
          При записи к врачу или заказе анализа деньги <b>резервируются</b>, а при отмене или жалобе на фиктивный приём (защита от приписок) — <b>мгновенно возвращаются</b> на баланс.
        </div>
      </div>

      {/* Top Up Form */}
      <form className="card" onSubmit={handleTopUp} style={{ padding: 18, display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div style={{ fontWeight: 700, fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
          <PlusCircle size={18} color="var(--accent)" /> Пополнить Кошелёк
        </div>

        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          {QUICK_AMOUNTS.map((q) => (
            <button
              type="button"
              key={q}
              className={Number(amount) === q ? 'btn-primary btn-sm' : 'btn-secondary btn-sm'}
              onClick={() => setAmount(String(q))}
            >
              +{q.toLocaleString()} ₸
            </button>
          ))}
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: 10 }}>
          <input
            type="number"
            min="1"
            max="5000000"
            className="input"
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
            placeholder="Сумма в тенге (₸)"
          />
          <input
            type="text"
            className="input"
            value={note}
            onChange={(e) => setNote(e.target.value)}
            placeholder="Комментарий (например: Kaspi / Halyk)"
            maxLength={120}
          />
        </div>

        {error && <div style={{ color: 'var(--danger)', fontSize: 13 }}>{error}</div>}

        <button className="btn-primary" type="submit" disabled={submitting} style={{ alignSelf: 'flex-start' }}>
          {submitting ? 'Зачисление...' : 'Пополнить баланс'}
        </button>
      </form>

      {/* Transaction History */}
      <div className="card" style={{ padding: 18 }}>
        <div style={{ fontWeight: 700, fontSize: 16, marginBottom: 12 }}>История операций</div>
        {!wallet || !wallet.transactions?.length ? (
          <div style={{ color: 'var(--text-muted)', fontSize: 13.5 }}>Операций пока нет.</div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {wallet.transactions.map((tx) => {
              const meta = TX_META[tx.type] || TX_META.TOP_UP;
              const Icon = meta.Icon;
              return (
                <div key={tx.id} style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12, padding: 12, borderRadius: 14, background: 'var(--surface-subtle)' }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0 }}>
                    <div style={{ width: 38, height: 38, borderRadius: 11, background: meta.bg, color: meta.color, display: 'grid', placeItems: 'center', flexShrink: 0 }}>
                      <Icon size={18} />
                    </div>
                    <div style={{ minWidth: 0 }}>
                      <div style={{ fontWeight: 600, fontSize: 13.5, wordBreak: 'break-word' }}>{tx.description}</div>
                      <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                        {meta.label} • {new Date(tx.createdAt).toLocaleString('ru-RU')}
                      </div>
                    </div>
                  </div>
                  <div style={{ fontWeight: 800, fontSize: 15, color: meta.color, whiteSpace: 'nowrap' }}>
                    {meta.sign} {tx.amount.toLocaleString()} ₸
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
