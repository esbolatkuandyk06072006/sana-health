import React, { useEffect, useState } from 'react';
import { Ambulance, Stethoscope, Baby, FlaskConical, Syringe, MapPin, CheckCircle2, XCircle, ArrowLeft } from 'lucide-react';
import { apiFetch } from '../lib/api';
import { PaymentMethodSelector } from '../components/PaymentMethodSelector';

const SERVICES = [
  { id: 'THERAPIST', title: 'Терапевт на дом', desc: 'Осмотр, аускультация, план лечения и электронный рецепт с QR', price: 15000, Icon: Stethoscope },
  { id: 'PEDIATRICIAN', title: 'Педиатр на дом', desc: 'Бережный осмотр ребёнка дома без стресса и очередей', price: 14000, Icon: Baby },
  { id: 'NURSE_LAB', title: 'Медсестра — забор анализов', desc: 'Забор крови, мазков ПЦР и доставка в лабораторию Sana', price: 6500, Icon: FlaskConical },
  { id: 'NURSE_IV', title: 'Медсестра — капельница / укол', desc: 'Постановка систем и инъекций по назначению врача', price: 8000, Icon: Syringe },
];

export function HomeVisitView({ city, walletBalance, onWalletUpdated, onBack, showToast }) {
  const [selected, setSelected] = useState(SERVICES[0]);
  const [address, setAddress] = useState('');
  const [symptoms, setSymptoms] = useState('');
  const [payment, setPayment] = useState({ mode: 'WALLET', cardId: null, label: 'Баланс Sana' });
  const [visits, setVisits] = useState([]);
  const [submitting, setSubmitting] = useState(false);

  const loadVisits = () => {
    apiFetch('/home-visits/my').then((d) => setVisits(d || [])).catch(() => {});
  };
  useEffect(() => { loadVisits(); }, []);

  const handleOrder = async (e) => {
    e.preventDefault();
    if (address.trim().length < 5) {
      showToast('Укажите адрес', 'Введите улицу, номер дома и квартиру.');
      return;
    }
    setSubmitting(true);
    try {
      const created = await apiFetch('/home-visits', {
        method: 'POST',
        body: {
          serviceType: selected.id,
          city,
          address: address.trim(),
          symptoms: symptoms.trim(),
          cardId: payment.mode === 'CARD' ? payment.cardId : null,
          payWithWallet: payment.mode === 'WALLET',
        },
      });
      setVisits((prev) => [created, ...prev]);
      setAddress('');
      setSymptoms('');
      showToast('Вызов оформлен!', `${created.serviceTitle} (${created.paymentMethodLabel}) · Прибытие 40–60 мин.`);
      if (onWalletUpdated) onWalletUpdated();
    } catch (err) {
      showToast('Ошибка вызова', err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleCancel = async (id) => {
    try {
      await apiFetch(`/home-visits/${id}/cancel`, { method: 'POST' });
      loadVisits();
      if (onWalletUpdated) onWalletUpdated();
      showToast('Вызов отменён', 'Средства возвращены на выбранный способ оплаты.');
    } catch (err) {
      showToast('Ошибка', err.message);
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
            <h1 style={{ fontSize: 22, fontWeight: 800 }}>Вызов врача и медсестры на дом</h1>
            <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
              Мобильная бригада Sana в г. {city} · Прибытие за 40–60 минут
            </div>
          </div>
        </div>
        <span className="pill" style={{ background: 'var(--accent-soft)', color: 'var(--accent)', fontWeight: 700 }}>
          <MapPin size={13} /> г. {city}
        </span>
      </div>

      {/* 4 Service Cards */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 12 }}>
        {SERVICES.map((svc) => {
          const Icon = svc.Icon;
          const active = selected.id === svc.id;
          return (
            <button
              key={svc.id}
              type="button"
              onClick={() => setSelected(svc)}
              className="card"
              style={{
                padding: 16,
                textAlign: 'left',
                cursor: 'pointer',
                border: active ? '2px solid var(--accent)' : '1px solid var(--border)',
                background: active ? 'var(--accent-soft)' : 'var(--surface)',
                display: 'flex',
                flexDirection: 'column',
                gap: 8,
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <div style={{ width: 40, height: 40, borderRadius: 12, background: active ? 'var(--accent)' : 'var(--surface-subtle)', color: active ? '#fff' : 'var(--accent)', display: 'grid', placeItems: 'center' }}>
                  <Icon size={20} />
                </div>
                <span style={{ fontWeight: 800, fontSize: 15, color: 'var(--accent)' }}>{svc.price.toLocaleString()} ₸</span>
              </div>
              <div style={{ fontWeight: 700, fontSize: 14.5, color: 'var(--text)' }}>{svc.title}</div>
              <div style={{ fontSize: 12.5, color: 'var(--text-muted)', lineHeight: 1.4 }}>{svc.desc}</div>
            </button>
          );
        })}
      </div>

      {/* Address & Card Checkout Form */}
      <form className="card" onSubmit={handleOrder} style={{ padding: 18, display: 'flex', flexDirection: 'column', gap: 13 }}>
        <div style={{ fontWeight: 800, fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
          <Ambulance size={19} color="var(--accent)" /> Оформление: {selected.title}
        </div>
        <div>
          <label className="field-label">Адрес в г. {city} (улица, дом, подъезд, квартира)</label>
          <input
            className="input"
            value={address}
            onChange={(e) => setAddress(e.target.value)}
            placeholder="Например: пр. Толе би 48, подъезд 2, кв. 19"
            required
            minLength={5}
          />
        </div>
        <div>
          <label className="field-label">Симптомы или комментарий для врача</label>
          <input
            className="input"
            value={symptoms}
            onChange={(e) => setSymptoms(e.target.value)}
            placeholder="Например: температура 38.4, слабость, кашель"
            maxLength={400}
          />
        </div>

        <PaymentMethodSelector
          amount={selected.price}
          walletBalance={walletBalance}
          value={payment}
          onChange={setPayment}
        />

        <button className="btn-primary" type="submit" disabled={submitting} style={{ padding: '13px 16px' }}>
          <CheckCircle2 size={16} />
          {submitting ? 'Назначение бригады...' : `Вызвать и оплатить ${selected.price.toLocaleString()} ₸`}
        </button>
      </form>

      {/* Active & Past Home Visits */}
      {visits.length > 0 && (
        <div className="card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div style={{ fontWeight: 700, fontSize: 15 }}>История вызовов на дом ({visits.length})</div>
          {visits.map((v) => (
            <div key={v.id} style={{ padding: 12, borderRadius: 12, background: 'var(--surface-subtle)', display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
              <div>
                <div style={{ fontWeight: 700, fontSize: 14 }}>{v.serviceTitle}</div>
                <div style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>
                  г. {v.city}, {v.address} • {v.paymentMethodLabel} ({v.price.toLocaleString()} ₸)
                </div>
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <span className="pill" style={{ background: v.status === 'CANCELLED' ? 'var(--danger-soft)' : 'var(--success-soft)', color: v.status === 'CANCELLED' ? 'var(--danger)' : 'var(--success)', fontWeight: 700 }}>
                  {v.status === 'DISPATCHED' ? 'Бригада выехала' : v.status}
                </span>
                {v.status !== 'CANCELLED' && (
                  <button className="btn-secondary btn-sm" onClick={() => handleCancel(v.id)}>
                    <XCircle size={13} /> Отменить
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
