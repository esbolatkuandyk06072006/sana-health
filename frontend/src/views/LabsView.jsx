import React, { useEffect, useMemo, useState } from 'react';
import {
  FlaskConical,
  Search,
  Clock,
  Info,
  Wallet,
  FileText,
  Sparkles,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  ArrowLeft,
  Heart,
} from 'lucide-react';
import { apiFetch, openLabResultPdf } from '../lib/api';
import { PaymentMethodSelector } from '../components/PaymentMethodSelector';

const CATEGORIES = [
  { id: 'ALL', label: 'Все анализы' },
  { id: 'BLOOD', label: '🩸 Кровь' },
  { id: 'URINE', label: '💧 Моча' },
  { id: 'STOOL', label: '🔬 Кал' },
  { id: 'SALIVA', label: '🧬 Слюна и мазки' },
  { id: 'DIAGNOSTICS', label: '🩻 Диагностика' },
];

const CATEGORY_LABELS = {
  BLOOD: 'Кровь',
  URINE: 'Моча',
  STOOL: 'Кал',
  SALIVA: 'Слюна / мазки',
  DIAGNOSTICS: 'Диагностика',
};

function statusBadge(status) {
  const s = (status || '').toUpperCase();
  if (s === 'HIGH' || s === 'CRITICAL' || s === 'ELEVATED') {
    return { label: 'Повышен', bg: 'var(--danger-soft)', color: 'var(--danger)' };
  }
  if (s === 'LOW' || s === 'ATTENTION') {
    return { label: 'Понижен / Внимание', bg: 'var(--warn-soft)', color: 'var(--warn)' };
  }
  return { label: 'Норма', bg: 'var(--success-soft)', color: 'var(--success)' };
}

export function LabsView({
  city,
  user,
  initialSubTab = 'order',
  preselectedClinic = null,
  walletBalance = null,
  favorites = [],
  onToggleFavorite,
  onOrderCreated,
  onAskBaymax,
  onRequireAuth,
  onBack,
  showToast,
}) {
  const [subTab, setSubTab] = useState(initialSubTab);
  const [category, setCategory] = useState('ALL');
  const [query, setQuery] = useState('');
  const [catalog, setCatalog] = useState([]);
  const [clinics, setClinics] = useState([]);
  const [selectedClinicId, setSelectedClinicId] = useState(preselectedClinic?.id || '');
  const [results, setResults] = useState([]);
  const [resultCategory, setResultCategory] = useState('ALL');
  const [openPrepId, setOpenPrepId] = useState(null);
  const [checkoutTest, setCheckoutTest] = useState(null);
  const [labPayment, setLabPayment] = useState({ mode: 'WALLET', cardId: null, label: 'Баланс Sana' });
  const [orderingId, setOrderingId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    setSubTab(initialSubTab);
  }, [initialSubTab]);

  useEffect(() => {
    setLoading(true);
    setError('');
    Promise.all([
      apiFetch('/labs/catalog'),
      apiFetch(`/clinics?city=${encodeURIComponent(city)}&type=PAID`),
    ])
      .then(([cat, cl]) => {
        setCatalog(cat || []);
        setClinics(cl || []);
        if (!selectedClinicId && cl && cl.length > 0) {
          setSelectedClinicId(cl[0].id);
        }
      })
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false));
  }, [city]);

  useEffect(() => {
    if (subTab === 'results' && user) {
      apiFetch('/labs/results/my')
        .then((res) => setResults(res || []))
        .catch(() => {});
    }
  }, [subTab, user]);

  const filteredCatalog = useMemo(() => {
    return catalog.filter((item) => {
      if (category !== 'ALL' && item.category !== category) return false;
      if (query.trim()) {
        const q = query.trim().toLowerCase();
        return (
          item.name.toLowerCase().includes(q) ||
          (item.description || '').toLowerCase().includes(q) ||
          item.code.toLowerCase().includes(q)
        );
      }
      return true;
    });
  }, [catalog, category, query]);

  const filteredResults = useMemo(() => {
    if (resultCategory === 'ALL') return results;
    return results.filter((r) => (r.category || 'BLOOD') === resultCategory);
  }, [results, resultCategory]);

  const handleOrder = async (test) => {
    if (!user) {
      onRequireAuth();
      return;
    }
    setCheckoutTest(test);
  };

  const confirmCheckoutOrder = async () => {
    if (!checkoutTest || orderingId) return;
    setOrderingId(checkoutTest.id);
    setError('');
    try {
      const order = await apiFetch('/labs/orders', {
        method: 'POST',
        body: {
          labTestId: checkoutTest.id,
          clinicId: selectedClinicId ? Number(selectedClinicId) : null,
          city,
          cardId: labPayment.mode === 'CARD' ? labPayment.cardId : null,
        },
      });
      showToast('Анализ оплачен!', `«${checkoutTest.name}» (${labPayment.label}) · Код: ${order.verificationCode}`);
      setCheckoutTest(null);
      if (onOrderCreated) onOrderCreated(order);
    } catch (e) {
      setError(e.message);
      showToast('Не удалось оформить заказ', e.message);
    } finally {
      setOrderingId(null);
    }
  };

  const handleDownloadPdf = async (resId) => {
    try {
      await openLabResultPdf(resId);
    } catch (e) {
      showToast('Ошибка PDF', e.message);
    }
  };

  const isFavLab = (id) => favorites.some((f) => f.itemType === 'LAB_TEST' && f.itemId === id);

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
            <h1 style={{ fontSize: 22, fontWeight: 800 }}>Лаборатория и анализы</h1>
            <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
              Кровь, моча, кал, слюна и диагностика в г. {city}
            </div>
          </div>
        </div>
        {user && walletBalance != null && (
          <span className="pill" style={{ background: 'var(--accent-soft)', color: 'var(--accent)', fontWeight: 700 }}>
            <Wallet size={14} /> Кошелёк: {walletBalance.toLocaleString()} ₸
          </span>
        )}
      </div>

      {/* 2 Main Sub-Tabs */}
      <div className="segmented-tabs">
        <button
          className={`segmented-tab ${subTab === 'order' ? 'active' : ''}`}
          onClick={() => setSubTab('order')}
        >
          <FlaskConical size={15} /> Заказать анализ
        </button>
        <button
          className={`segmented-tab ${subTab === 'results' ? 'active' : ''}`}
          onClick={() => {
            if (!user) return onRequireAuth();
            setSubTab('results');
          }}
        >
          <FileText size={15} /> Мои результаты {results.length > 0 ? `(${results.length})` : ''}
        </button>
      </div>

      {error && (
        <div className="card" style={{ padding: 14, borderColor: 'var(--danger)', color: 'var(--danger)', fontSize: 13.5 }}>
          {error}
        </div>
      )}

      {subTab === 'order' ? (
        <>
          {/* Clinic Selector + Search */}
          <div className="card" style={{ padding: 14, display: 'flex', flexWrap: 'wrap', gap: 10, alignItems: 'center' }}>
            <div style={{ position: 'relative', flex: '1 1 220px' }}>
              <Search size={16} style={{ position: 'absolute', left: 12, top: '50%', transform: 'translateY(-50%)', color: 'var(--text-muted)' }} />
              <input
                className="input"
                style={{ paddingLeft: 36 }}
                placeholder="Поиск: ОАК, витамин D, ферритин, копрограмма, кортизол..."
                value={query}
                onChange={(e) => setQuery(e.target.value)}
              />
            </div>
            {clinics.length > 0 && (
              <select
                className="input"
                style={{ flex: '1 1 220px' }}
                value={selectedClinicId}
                onChange={(e) => setSelectedClinicId(e.target.value)}
              >
                {clinics.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name} ({c.address})
                  </option>
                ))}
              </select>
            )}
          </div>

          {/* Category Chips */}
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            {CATEGORIES.map((cat) => (
              <button
                key={cat.id}
                onClick={() => setCategory(cat.id)}
                className={category === cat.id ? 'btn-primary btn-sm' : 'btn-secondary btn-sm'}
                style={{ borderRadius: 999 }}
              >
                {cat.label}
              </button>
            ))}
          </div>

          {loading ? (
            <div className="card" style={{ padding: 28, textAlign: 'center', color: 'var(--text-muted)' }}>
              Загрузка каталога анализов...
            </div>
          ) : (
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(310px, 1fr))', gap: 14 }}>
              {filteredCatalog.map((test) => {
                const prepOpen = openPrepId === test.id;
                const fav = isFavLab(test.id);
                return (
                  <div key={test.id} className="card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 8 }}>
                      <div>
                        <span className="pill" style={{ fontSize: 11, background: 'var(--surface-subtle)', color: 'var(--accent)', fontWeight: 700, marginBottom: 6 }}>
                          {CATEGORY_LABELS[test.category] || test.category} • {test.code}
                        </span>
                        <div style={{ fontWeight: 700, fontSize: 15, lineHeight: 1.3 }}>{test.name}</div>
                      </div>
                      <button
                        className="btn-secondary btn-sm"
                        style={{ padding: 6, color: fav ? 'var(--danger)' : 'var(--text-muted)' }}
                        onClick={() => {
                          if (!user) return onRequireAuth();
                          onToggleFavorite('LAB_TEST', test.id, test.name, `${test.price.toLocaleString()} ₸ • ${test.turnaroundTime}`);
                        }}
                      >
                        <Heart size={14} fill={fav ? 'currentColor' : 'none'} />
                      </button>
                    </div>

                    <div style={{ fontSize: 13, color: 'var(--text-secondary)', lineHeight: 1.45 }}>
                      {test.description}
                    </div>

                    <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', fontSize: 13 }}>
                      <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5, color: 'var(--text-muted)' }}>
                        <Clock size={14} /> Готовность: <b>{test.turnaroundTime}</b>
                      </span>
                      <span style={{ fontWeight: 800, fontSize: 16, color: 'var(--accent)' }}>
                        {test.price.toLocaleString()} ₸
                      </span>
                    </div>

                    <button
                      type="button"
                      className="btn-secondary btn-sm"
                      style={{ justifyContent: 'space-between', width: '100%' }}
                      onClick={() => setOpenPrepId(prepOpen ? null : test.id)}
                    >
                      <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                        <Info size={14} /> Как подготовиться
                      </span>
                      {prepOpen ? <ChevronUp size={14} /> : <ChevronDown size={14} />}
                    </button>

                    {prepOpen && (
                      <div style={{ padding: 10, borderRadius: 10, background: 'var(--accent-soft)', fontSize: 12.5, color: 'var(--text)', lineHeight: 1.5 }}>
                        {test.preparation}
                      </div>
                    )}

                    <button
                      className="btn-primary btn-sm"
                      disabled={orderingId === test.id}
                      onClick={() => handleOrder(test)}
                      style={{ marginTop: 'auto', width: '100%', padding: '10px 14px' }}
                    >
                      <Wallet size={14} />
                      {orderingId === test.id ? 'Оформление...' : `Сдать анализ · ${test.price.toLocaleString()} ₸`}
                    </button>
                  </div>
                );
              })}
            </div>
          )}
        </>
      ) : (
        <>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            {CATEGORIES.filter((c) => c.id !== 'DIAGNOSTICS').map((cat) => (
              <button
                key={cat.id}
                onClick={() => setResultCategory(cat.id)}
                className={resultCategory === cat.id ? 'btn-primary btn-sm' : 'btn-secondary btn-sm'}
                style={{ borderRadius: 999 }}
              >
                {cat.label}
              </button>
            ))}
          </div>

          {filteredResults.length === 0 ? (
            <div className="card" style={{ padding: 28, textAlign: 'center', color: 'var(--text-muted)' }}>
              В этой категории пока нет готовых результатов.
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              {filteredResults.map((r) => {
                const badge = statusBadge(r.status);
                return (
                  <div key={r.id} className="card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 10, flexWrap: 'wrap' }}>
                      <div>
                        <span className="pill" style={{ fontSize: 11, background: 'var(--surface-subtle)', color: 'var(--accent)', fontWeight: 700, marginBottom: 6 }}>
                          {CATEGORY_LABELS[r.category] || 'Кровь'} • {r.performedAt}
                        </span>
                        <div style={{ fontWeight: 700, fontSize: 15 }}>{r.testName}</div>
                        <div style={{ fontSize: 12.5, color: 'var(--text-muted)', marginTop: 2 }}>
                          {r.doctorName || 'Sana Lab'} • Норма: {r.referenceRange || '—'}
                        </div>
                      </div>
                      <div style={{ textAlign: 'right' }}>
                        <div style={{ fontSize: 18, fontWeight: 800 }}>
                          {r.resultValue} <span style={{ fontSize: 13, fontWeight: 600, color: 'var(--text-muted)' }}>{r.unit}</span>
                        </div>
                        <span className="pill" style={{ background: badge.bg, color: badge.color, fontWeight: 700, marginTop: 4 }}>
                          <CheckCircle2 size={12} /> {badge.label}
                        </span>
                      </div>
                    </div>

                    <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                      <button className="btn-secondary btn-sm" onClick={() => handleDownloadPdf(r.id)}>
                        <FileText size={14} /> Скачать PDF с QR
                      </button>
                      <button
                        className="btn-primary btn-sm"
                        onClick={() =>
                          onAskBaymax(
                            `Расшифруй мой анализ: ${r.testName} — результат ${r.resultValue} ${r.unit || ''} (норма ${r.referenceRange || 'не указана'}, статус ${badge.label}). Что это значит и что делать?`
                          )
                        }
                      >
                        <Sparkles size={14} /> Разобрать с Бэймаксом AI
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </>
      )}

      {/* Bank Card / Balance Checkout Sheet for Lab Test */}
      {checkoutTest && (
        <div className="modal-backdrop" onClick={() => setCheckoutTest(null)}>
          <div className="modal-sheet" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 460 }}>
            <h3 style={{ fontSize: 18, fontWeight: 800, marginBottom: 6 }}>Оплата анализа</h3>
            <div style={{ padding: 12, borderRadius: 12, background: 'var(--surface-subtle)', marginBottom: 14 }}>
              <div style={{ fontWeight: 700, fontSize: 14.5 }}>{checkoutTest.name}</div>
              <div style={{ fontSize: 12.5, color: 'var(--text-muted)', marginTop: 2 }}>
                Готовность: {checkoutTest.turnaroundTime} • К оплате: <b style={{ color: 'var(--accent)' }}>{checkoutTest.price.toLocaleString()} ₸</b>
              </div>
            </div>
            <PaymentMethodSelector
              amount={checkoutTest.price}
              walletBalance={walletBalance}
              value={labPayment}
              onChange={setLabPayment}
            />
            <div style={{ display: 'flex', gap: 8, marginTop: 14 }}>
              <button type="button" className="btn-secondary" style={{ flex: 1 }} onClick={() => setCheckoutTest(null)}>
                Отмена
              </button>
              <button type="button" className="btn-primary" style={{ flex: 2 }} disabled={!!orderingId} onClick={confirmCheckoutOrder}>
                {orderingId ? 'Оплата...' : `Оплатить ${checkoutTest.price.toLocaleString()} ₸`}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
