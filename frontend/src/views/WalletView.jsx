import React, { useEffect, useState } from 'react';
import {
  CreditCard,
  Plus,
  Trash2,
  Star,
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
import { CardVisual, PaymentCardModal } from '../components/PaymentCardModal';

const QUICK_AMOUNTS = [5000, 10000, 20000, 50000];

const TX_META = {
  TOP_UP: { label: 'Пополнение с карты', sign: '+', color: 'var(--success)', bg: 'var(--success-soft)', Icon: ArrowDownLeft },
  REFUND: { label: 'Возврат средств', sign: '+', color: 'var(--success)', bg: 'var(--success-soft)', Icon: RotateCcw },
  HOLD_PAYMENT: { label: 'Резерв оплаты (эскроу)', sign: '−', color: 'var(--warn)', bg: 'var(--warn-soft)', Icon: ArrowUpRight },
  CONFIRMED_PAYMENT: { label: 'Оплата подтверждена', sign: '✓', color: 'var(--accent)', bg: 'var(--accent-soft)', Icon: CheckCircle2 },
};

export function WalletView({ onWalletUpdated, onBack, showToast }) {
  const [wallet, setWallet] = useState(null);
  const [cards, setCards] = useState([]);
  const [selectedCardId, setSelectedCardId] = useState('');
  const [showAddCard, setShowAddCard] = useState(false);
  const [amount, setAmount] = useState('10000');
  const [submitting, setSubmitting] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadAll = async () => {
    setLoading(true);
    try {
      const [w, c] = await Promise.all([apiFetch('/wallet'), apiFetch('/cards')]);
      setWallet(w);
      setCards(c || []);
      if (c && c.length > 0 && !selectedCardId) {
        const def = c.find((x) => x.isDefault) || c[0];
        setSelectedCardId(String(def.id));
      }
      if (onWalletUpdated) onWalletUpdated(w);
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleTopUp = async (e) => {
    e.preventDefault();
    if (cards.length === 0) {
      setError('Сначала привяжите банковскую карту (Kaspi Gold / Halyk / Visa), чтобы пополнить баланс.');
      setShowAddCard(true);
      return;
    }
    const numeric = Number(String(amount).replace(/\s/g, ''));
    if (!Number.isFinite(numeric) || numeric <= 0) {
      setError('Введите сумму пополнения больше 0 ₸.');
      return;
    }
    const card = cards.find((c) => String(c.id) === String(selectedCardId)) || cards[0];
    setSubmitting(true);
    setError('');
    try {
      const updated = await apiFetch('/wallet/top-up', {
        method: 'POST',
        body: {
          amount: Math.round(numeric),
          note: `Пополнение с карты ${card.brand} •••• ${card.last4}`,
        },
      });
      setWallet(updated);
      if (onWalletUpdated) onWalletUpdated(updated);
      showToast('Баланс пополнен с карты', `+${Math.round(numeric).toLocaleString()} ₸ с карты ${card.brand} •••• ${card.last4}`);
    } catch (e) {
      setError(e.message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteCard = async (id) => {
    try {
      await apiFetch(`/cards/${id}`, { method: 'DELETE' });
      setCards((prev) => prev.filter((c) => c.id !== id));
      showToast('Карта удалена', 'Банковская карта отвязана от аккаунта.');
    } catch (e) {
      showToast('Ошибка', e.message);
    }
  };

  const handleSetDefault = async (id) => {
    try {
      await apiFetch(`/cards/${id}/default`, { method: 'PATCH' });
      await loadAll();
      showToast('Основная карта обновлена', 'Эта карта будет выбираться автоматически при оплате.');
    } catch (e) {
      showToast('Ошибка', e.message);
    }
  };

  return (
    <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          {onBack && (
            <button className="btn-secondary btn-sm" onClick={onBack} style={{ padding: '7px 10px' }}>
              <ArrowLeft size={16} />
            </button>
          )}
          <div>
            <h1 style={{ fontSize: 22, fontWeight: 800 }}>Карты и оплата</h1>
            <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
              Привязанные карты Kaspi / Halyk / Visa / Mastercard, депозит возвратов и защита от приписок
            </div>
          </div>
        </div>
        <button className="btn-primary btn-sm" onClick={() => setShowAddCard(true)}>
          <Plus size={15} /> Привязать карту
        </button>
      </div>

      {/* Bank Cards Gallery */}
      <div>
        <div style={{ fontWeight: 700, fontSize: 15, marginBottom: 10, display: 'flex', alignItems: 'center', gap: 6 }}>
          <CreditCard size={17} color="var(--accent)" /> Мои банковские карты ({cards.length})
        </div>
        {cards.length === 0 ? (
          <div className="card" style={{ padding: 24, textAlign: 'center', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 10 }}>
            <div style={{ fontWeight: 700, fontSize: 15 }}>Нет привязанных банковских карт</div>
            <div style={{ fontSize: 13, color: 'var(--text-muted)', maxWidth: 360 }}>
              Привяжите карту Kaspi Gold, Halyk Bank, Visa или Mastercard, чтобы оплачивать приёмы врачей, анализы и вызов на дом в 1 клик.
            </div>
            <button className="btn-primary btn-sm" onClick={() => setShowAddCard(true)}>
              <Plus size={15} /> Добавить банковскую карту
            </button>
          </div>
        ) : (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(270px, 1fr))', gap: 14 }}>
            {cards.map((c) => (
              <div key={c.id} style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                <CardVisual
                  compact
                  brand={c.brand}
                  last4={c.last4}
                  cardHolder={c.cardHolder}
                  expiry={`${String(c.expiryMonth).padStart(2, '0')}/${String(c.expiryYear).slice(-2)}`}
                />
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '0 4px' }}>
                  {c.isDefault ? (
                    <span className="pill" style={{ background: 'var(--success-soft)', color: 'var(--success)', fontWeight: 700 }}>
                      <Star size={12} fill="currentColor" /> Основная карта
                    </span>
                  ) : (
                    <button className="btn-secondary btn-sm" style={{ fontSize: 12, padding: '5px 9px' }} onClick={() => handleSetDefault(c.id)}>
                      Сделать основной
                    </button>
                  )}
                  <button className="btn-secondary btn-sm" style={{ padding: 6, color: 'var(--danger)' }} onClick={() => handleDeleteCard(c.id)} title="Отвязать карту">
                    <Trash2 size={14} />
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Refund / Deposit Balance Card (replenishable ONLY from a linked bank card!) */}
      <div className="card" style={{ padding: 20, display: 'flex', flexDirection: 'column', gap: 14 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
          <div>
            <div style={{ fontSize: 12.5, fontWeight: 700, color: 'var(--text-muted)', display: 'flex', alignItems: 'center', gap: 6 }}>
              <Wallet size={15} color="var(--accent)" /> Баланс Sana (депозит и мгновенные возвраты)
            </div>
            <div style={{ fontSize: 30, fontWeight: 800, color: 'var(--accent)', marginTop: 4 }}>
              {loading ? '...' : `${(wallet?.balance || 0).toLocaleString()} ₸`}
            </div>
          </div>
          <span className="pill" style={{ background: 'var(--success-soft)', color: 'var(--success)', fontWeight: 700 }}>
            <ShieldCheck size={14} /> Эскроу-защита от приписок
          </span>
        </div>

        <form onSubmit={handleTopUp} style={{ display: 'flex', flexDirection: 'column', gap: 10, paddingTop: 10, borderTop: '1px solid var(--border)' }}>
          <div style={{ fontWeight: 700, fontSize: 14 }}>Пополнить баланс с привязанной карты</div>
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
            <select
              className="input"
              value={selectedCardId}
              onChange={(e) => setSelectedCardId(e.target.value)}
            >
              {cards.length === 0 ? (
                <option value="">Сначала привяжите карту</option>
              ) : (
                cards.map((c) => (
                  <option key={c.id} value={c.id}>
                    Списать с {c.brand} •••• {c.last4}
                  </option>
                ))
              )}
            </select>
            <input
              type="number"
              min="1"
              max="5000000"
              className="input"
              value={amount}
              onChange={(e) => setAmount(e.target.value)}
              placeholder="Сумма в тенге (₸)"
            />
          </div>

          {error && <div style={{ color: 'var(--danger)', fontSize: 13 }}>{error}</div>}

          <button className="btn-primary btn-sm" type="submit" disabled={submitting} style={{ alignSelf: 'flex-start' }}>
            <PlusCircle size={15} /> {submitting ? 'Списание с карты...' : 'Пополнить с карты'}
          </button>
        </form>
      </div>

      {/* Transaction History */}
      <div className="card" style={{ padding: 18 }}>
        <div style={{ fontWeight: 700, fontSize: 16, marginBottom: 12 }}>История платежей и возвратов</div>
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

      {showAddCard && (
        <PaymentCardModal
          onClose={() => setShowAddCard(false)}
          onCardAdded={(card) => {
            setShowAddCard(false);
            setCards((prev) => [card, ...prev]);
            setSelectedCardId(String(card.id));
            showToast('Карта привязана!', `${card.brand} •••• ${card.last4} готова к оплате.`);
          }}
        />
      )}
    </div>
  );
}
