import React, { useEffect, useState } from 'react';
import { CreditCard, Plus, Wallet, ShieldCheck, CheckCircle2 } from 'lucide-react';
import { apiFetch } from '../lib/api';
import { PaymentCardModal } from './PaymentCardModal';

/**
 * Unified inline payment selector (Kaspi / Halyk / Visa / Mastercard + Sana Balance).
 * Embedded directly inside Doctor Booking, Lab Orders, and Home Visits so payments always ask for a real card!
 */
export function PaymentMethodSelector({
  amount,
  walletBalance = null,
  value, // { mode: 'CARD' | 'WALLET', cardId: Long | null }
  onChange,
}) {
  const [cards, setCards] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showAddCard, setShowAddCard] = useState(false);

  const loadCards = () => {
    setLoading(true);
    apiFetch('/cards')
      .then((list) => {
        const arr = list || [];
        setCards(arr);
        if (arr.length > 0 && (!value || !value.cardId)) {
          const def = arr.find((c) => c.isDefault) || arr[0];
          onChange({ mode: 'CARD', cardId: def.id, label: `${def.brand} •••• ${def.last4}` });
        } else if (arr.length === 0 && !value) {
          onChange({ mode: 'WALLET', cardId: null, label: 'Баланс Sana' });
        }
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadCards();
  }, []);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <span style={{ fontSize: 13, fontWeight: 700, color: 'var(--text-secondary)', display: 'inline-flex', alignItems: 'center', gap: 6 }}>
          <CreditCard size={14} color="var(--accent)" /> Способ оплаты ({amount?.toLocaleString()} ₸)
        </span>
        <button
          type="button"
          className="btn-secondary btn-sm"
          style={{ padding: '4px 9px', fontSize: 12 }}
          onClick={() => setShowAddCard(true)}
        >
          <Plus size={13} /> Новая карта
        </button>
      </div>

      {loading ? (
        <div style={{ fontSize: 12.5, color: 'var(--text-muted)', padding: 8 }}>Загрузка карт...</div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
          {cards.map((c) => {
            const selected = value?.mode === 'CARD' && value?.cardId === c.id;
            return (
              <button
                key={c.id}
                type="button"
                onClick={() => onChange({ mode: 'CARD', cardId: c.id, label: `${c.brand} •••• ${c.last4}` })}
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  padding: '10px 12px',
                  borderRadius: 12,
                  border: selected ? '1.8px solid var(--accent)' : '1px solid var(--border)',
                  background: selected ? 'var(--accent-soft)' : 'var(--surface)',
                  cursor: 'pointer',
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                  <CreditCard size={17} color={selected ? 'var(--accent)' : 'var(--text-muted)'} />
                  <div style={{ textAlign: 'left' }}>
                    <div style={{ fontWeight: 700, fontSize: 13.5, color: 'var(--text)' }}>
                      {c.brand} •••• {c.last4}
                    </div>
                    <div style={{ fontSize: 11.5, color: 'var(--text-muted)' }}>
                      Действует до {String(c.expiryMonth).padStart(2, '0')}/{String(c.expiryYear).slice(-2)} • 3-D Secure
                    </div>
                  </div>
                </div>
                {selected && <CheckCircle2 size={17} color="var(--accent)" />}
              </button>
            );
          })}

          {cards.length === 0 && (
            <button
              type="button"
              onClick={() => setShowAddCard(true)}
              style={{
                padding: '12px',
                borderRadius: 12,
                border: '1.5px dashed var(--accent)',
                background: 'var(--accent-soft)',
                color: 'var(--accent)',
                fontWeight: 700,
                fontSize: 13,
                cursor: 'pointer',
              }}
            >
              + Привязать карту Kaspi Gold / Halyk / Visa для оплаты
            </button>
          )}

          {/* Balance / Refunds option */}
          <button
            type="button"
            onClick={() => onChange({ mode: 'WALLET', cardId: null, label: 'Баланс Sana' })}
            style={{
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              padding: '10px 12px',
              borderRadius: 12,
              border: value?.mode === 'WALLET' ? '1.8px solid var(--accent)' : '1px solid var(--border)',
              background: value?.mode === 'WALLET' ? 'var(--accent-soft)' : 'var(--surface)',
              cursor: 'pointer',
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
              <Wallet size={17} color={value?.mode === 'WALLET' ? 'var(--accent)' : 'var(--text-muted)'} />
              <div style={{ textAlign: 'left' }}>
                <div style={{ fontWeight: 700, fontSize: 13.5, color: 'var(--text)' }}>Баланс Sana (депозит / возвраты)</div>
                <div style={{ fontSize: 11.5, color: 'var(--text-muted)' }}>
                  Доступно: {walletBalance != null ? `${walletBalance.toLocaleString()} ₸` : 'проверяется...'}
                </div>
              </div>
            </div>
            {value?.mode === 'WALLET' && <CheckCircle2 size={17} color="var(--accent)" />}
          </button>
        </div>
      )}

      <div style={{ fontSize: 11.5, color: 'var(--text-muted)', display: 'flex', alignItems: 'center', gap: 5 }}>
        <ShieldCheck size={13} color="var(--success)" /> Защита от приписок: деньги резервируются и возвращаются при отмене.
      </div>

      {showAddCard && (
        <PaymentCardModal
          onClose={() => setShowAddCard(false)}
          onCardAdded={(card) => {
            setShowAddCard(false);
            setCards((prev) => [card, ...prev]);
            onChange({ mode: 'CARD', cardId: card.id, label: `${card.brand} •••• ${card.last4}` });
          }}
        />
      )}
    </div>
  );
}
