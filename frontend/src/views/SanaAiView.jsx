import React, { useEffect, useRef, useState } from 'react';
import { Send, Trash2, Star, ShieldAlert, Zap } from 'lucide-react';
import { apiFetch } from '../lib/api';
import { getSpecialtyLabel } from '../lib/i18n';
import { Avatar } from '../components/Avatar';
import { BaymaxAvatarSvg } from '../components/BaymaxMascot';

const SUGGESTIONS = [
  'Болит горло при глотании и температура 38.2',
  'Расшифруй анализ: витамин D 18 нг/мл и гемоглобин 112',
  'Как подготовиться к анализу крови на ферритин и ОАМ?',
  'Тамағым ауырып, қызуым көтерілді',
];

export function SanaAiView({ t, lang, city, user, initialPrompt, onClearInitialPrompt, onOneClickBook, onRequireAuth }) {
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const [typingMessageId, setTypingMessageId] = useState(null);
  const [typedReplyText, setTypedReplyText] = useState('');
  const [bookingDocId, setBookingDocId] = useState(null);
  const [error, setError] = useState('');

  const bottomRef = useRef(null);
  const typeIntervalRef = useRef(null);

  const isBaymaxSpeaking = loading || typingMessageId !== null;

  useEffect(() => {
    if (!user) return;
    apiFetch('/ai/history')
      .then((data) => setMessages(data || []))
      .catch(() => {});
  }, [user]);

  useEffect(() => {
    return () => {
      if (typeIntervalRef.current) {
        window.clearInterval(typeIntervalRef.current);
      }
    };
  }, []);

  useEffect(() => {
    if (initialPrompt && user) {
      sendMessage(initialPrompt);
      onClearInitialPrompt();
    } else if (initialPrompt) {
      setInput(initialPrompt);
      onClearInitialPrompt();
    }
  }, [initialPrompt, user]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, loading, typedReplyText]);

  const formatAiText = (text) =>
    (text || '').replace(/\*\*/g, '').replace(/(^|\s)_([^_]+)_/g, '$1$2');

  const animateReplyText = (msgId, fullText) => {
    if (typeIntervalRef.current) {
      window.clearInterval(typeIntervalRef.current);
    }
    const clean = formatAiText(fullText);
    const chars = Array.from(clean);
    if (chars.length === 0) {
      setTypingMessageId(null);
      return;
    }

    setTypingMessageId(msgId);
    setTypedReplyText('');

    // Dynamic step so even detailed clinical replies animate smoothly in ~1.8-2.4s
    const step = Math.max(1, Math.ceil(chars.length / 85));
    let idx = 0;

    typeIntervalRef.current = window.setInterval(() => {
      idx = Math.min(chars.length, idx + step);
      setTypedReplyText(chars.slice(0, idx).join(''));
      if (idx >= chars.length) {
        window.clearInterval(typeIntervalRef.current);
        typeIntervalRef.current = null;
        setTypingMessageId(null);
      }
    }, 24);
  };

  const sendMessage = async (textOverride) => {
    const content = (textOverride ?? input).trim();
    if (!content) return;
    if (!user) {
      onRequireAuth();
      return;
    }
    setInput('');
    setError('');
    const optimisticUser = {
      id: `tmp-${Date.now()}`,
      senderRole: 'USER',
      content,
      createdAt: new Date().toISOString(),
    };
    setMessages((prev) => [...prev, optimisticUser]);
    setLoading(true);
    try {
      const reply = await apiFetch('/ai/chat', {
        method: 'POST',
        body: { message: content, language: lang, city },
      });
      setMessages((prev) => [...prev, reply]);
      animateReplyText(reply.id, reply.content);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleClear = async () => {
    if (!user) return;
    if (typeIntervalRef.current) {
      window.clearInterval(typeIntervalRef.current);
      typeIntervalRef.current = null;
    }
    setTypingMessageId(null);
    await apiFetch('/ai/history', { method: 'DELETE' });
    setMessages([]);
  };

  const handleQuickBook = async (doc) => {
    setBookingDocId(doc.doctorId);
    try {
      await onOneClickBook(doc);
    } finally {
      setBookingDocId(null);
    }
  };

  const urgencyBadge = (level) => {
    if (level === 'URGENT') return <span className="pill pill-danger"><ShieldAlert size={12} /> {t.urgencyUrgent}</span>;
    if (level === 'MEDIUM') return <span className="pill pill-warn">{t.urgencyMedium}</span>;
    return <span className="pill pill-success">{t.urgencyLow}</span>;
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 14, minHeight: 'calc(100vh - 210px)' }}>
      {/* Baymax AI Header with Mini Talking Baymax Avatar */}
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 11 }}>
          <div className={`baymax-chat-avatar ${isBaymaxSpeaking ? 'is-speaking' : ''}`} data-testid="baymax-chat-avatar">
            <BaymaxAvatarSvg isTalking={isBaymaxSpeaking} className="baymax-chat-avatar-svg" />
          </div>
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 7 }}>
              <h2 style={{ fontSize: 19, fontWeight: 800 }}>{t.baymaxAiName}</h2>
              {isBaymaxSpeaking && (
                <span className="pill pill-teal" style={{ fontSize: 11, padding: '2px 8px' }}>
                  {t.baymaxSpeakingStatus}
                </span>
              )}
            </div>
            <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
              {t.baymaxHeaderSub}
            </div>
          </div>
        </div>
        {messages.length > 0 && (
          <button className="btn btn-secondary btn-sm" onClick={handleClear}>
            <Trash2 size={14} /> Очистить
          </button>
        )}
      </div>

      {/* Messages */}
      <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 12 }}>
        {messages.length === 0 && (
          <div className="card" style={{ padding: 20, display: 'flex', flexDirection: 'column', gap: 14 }}>
            <div style={{ fontWeight: 700, fontSize: 15.5 }}>
              Привет! Я Бэймакс — ваш персональный медицинский ИИ-помощник 🩺
            </div>
            <p style={{ margin: 0, fontSize: 13.5, color: 'var(--text-secondary)', lineHeight: 1.5 }}>
              Опишите симптомы — Бэймакс проверит ваши аллергии (Allergy Guard), оценит срочность, даст безопасные рекомендации до приёма и подберёт врача из базы клиники с ближайшим свободным слотом.
            </p>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
              {SUGGESTIONS.map((s) => (
                <button
                  key={s}
                  onClick={() => sendMessage(s)}
                  style={{
                    padding: '9px 13px',
                    borderRadius: 12,
                    background: 'var(--surface-subtle)',
                    border: '1px solid var(--border)',
                    fontSize: 13,
                    textAlign: 'left',
                    color: 'var(--text)',
                  }}
                >
                  {s}
                </button>
              ))}
            </div>
          </div>
        )}

        {messages.map((m) => {
          const isUser = m.senderRole === 'USER';
          const isCurrentlyTyping = !isUser && m.id === typingMessageId;
          const displayText = isCurrentlyTyping
            ? typedReplyText
            : formatAiText(m.content);

          return (
            <div
              key={m.id}
              style={{
                display: 'flex',
                flexDirection: 'column',
                alignItems: isUser ? 'flex-end' : 'flex-start',
                gap: 8,
              }}
            >
              <div
                className="card"
                style={{
                  maxWidth: '92%',
                  padding: '13px 16px',
                  borderRadius: isUser ? '18px 18px 6px 18px' : '18px 18px 18px 6px',
                  background: isUser ? 'var(--accent)' : 'var(--surface)',
                  color: isUser ? '#FFFFFF' : 'var(--text)',
                  borderColor: isUser ? 'var(--accent)' : 'var(--border)',
                }}
              >
                {!isUser && m.urgencyLevel && (
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 10, flexWrap: 'wrap' }}>
                    {urgencyBadge(m.urgencyLevel)}
                    {m.strategyUsed && (
                      <span className="pill pill-muted" style={{ fontSize: 11 }}>{m.strategyUsed}</span>
                    )}
                  </div>
                )}

                <div style={{ fontSize: 14, lineHeight: 1.55, whiteSpace: 'pre-wrap' }}>
                  {displayText}
                  {isCurrentlyTyping && <span className="baymax-cursor" aria-hidden="true">|</span>}
                </div>

                {/* Recommended Doctors with 1-Click Booking */}
                {!isUser && !isCurrentlyTyping && m.recommendedDoctors && m.recommendedDoctors.length > 0 && (
                  <div style={{ marginTop: 14, display: 'flex', flexDirection: 'column', gap: 10, paddingTop: 12, borderTop: '1px solid var(--border)' }}>
                    <div style={{ fontSize: 12, fontWeight: 700, color: 'var(--text-muted)', textTransform: 'uppercase' }}>
                      Рекомендуемые врачи • Ближайший свободный слот
                    </div>
                    {m.recommendedDoctors.map((doc) => (
                      <div
                        key={doc.doctorId}
                        style={{
                          display: 'flex',
                          alignItems: 'center',
                          justifyContent: 'space-between',
                          gap: 10,
                          padding: 11,
                          borderRadius: 14,
                          background: 'var(--surface-subtle)',
                          border: '1px solid var(--border)',
                          flexWrap: 'wrap',
                        }}
                      >
                        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                          <Avatar src={doc.avatarUrl} name={doc.fullName} size={42} />
                          <div>
                            <div style={{ fontWeight: 700, fontSize: 14 }}>{doc.fullName}</div>
                            <div style={{ fontSize: 12.5, color: 'var(--text-muted)', display: 'flex', alignItems: 'center', gap: 6 }}>
                              <span style={{ color: 'var(--accent)', fontWeight: 600 }}>{getSpecialtyLabel(doc, lang)}</span>
                              <span>•</span>
                              <span style={{ display: 'inline-flex', alignItems: 'center', gap: 2 }}>
                                <Star size={11} fill="#F59E0B" color="#F59E0B" /> {doc.rating}
                              </span>
                              <span>•</span>
                              <span>Каб. {doc.roomNumber}</span>
                            </div>
                            <div style={{ fontSize: 12, fontWeight: 600, color: 'var(--text-secondary)', marginTop: 2 }}>
                              Слот: {doc.nextAvailableDate} в {doc.nextAvailableTime}
                            </div>
                          </div>
                        </div>

                        <button
                          className="btn btn-primary btn-sm"
                          disabled={bookingDocId === doc.doctorId}
                          onClick={() => handleQuickBook(doc)}
                        >
                          <Zap size={13} />
                          {bookingDocId === doc.doctorId ? 'Записываем...' : t.bookOneClick}
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          );
        })}

        {loading && (
          <div className="card" style={{ padding: '12px 16px', maxWidth: 290, color: 'var(--text-muted)', fontSize: 13.5 }}>
            Бэймакс анализирует симптомы и медкарту...
          </div>
        )}
        {error && (
          <div style={{ color: 'var(--danger)', fontSize: 13, padding: '8px 12px', borderRadius: 10, background: 'var(--danger-soft)' }}>
            {error}
          </div>
        )}
        <div ref={bottomRef} />
      </div>

      {/* Input Bar */}
      <form
        onSubmit={(e) => {
          e.preventDefault();
          sendMessage();
        }}
        style={{
          position: 'sticky',
          bottom: 96,
          zIndex: 20,
          display: 'flex',
          gap: 8,
          padding: 8,
          borderRadius: 18,
          background: 'var(--surface)',
          border: '1px solid var(--border)',
          boxShadow: 'var(--shadow-sm)',
        }}
      >
        <input
          className="input"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder="Опишите симптомы Бэймаксу (RU / ҚАЗ / EN)..."
          style={{ border: 'none', background: 'transparent', boxShadow: 'none' }}
        />
        <button type="submit" className="btn btn-primary" disabled={loading || !input.trim()} style={{ borderRadius: 13, padding: '10px 14px' }}>
          <Send size={16} />
        </button>
      </form>
    </div>
  );
}
