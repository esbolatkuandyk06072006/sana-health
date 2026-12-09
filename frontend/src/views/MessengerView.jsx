import React, { useEffect, useRef, useState } from 'react';
import { MessageSquareHeart, Send, ArrowLeft, ShieldCheck } from 'lucide-react';
import { apiFetch } from '../lib/api';

export function MessengerView({ onBack }) {
  const [messages, setMessages] = useState([]);
  const [text, setText] = useState('');
  const [sending, setSending] = useState(false);
  const endRef = useRef(null);

  useEffect(() => {
    apiFetch('/messenger')
      .then((d) => setMessages(d || []))
      .catch(() => {});
  }, []);

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  const handleSend = async (e) => {
    e.preventDefault();
    if (!text.trim() || sending) return;
    setSending(true);
    try {
      const updated = await apiFetch('/messenger', {
        method: 'POST',
        body: { content: text.trim() },
      });
      setMessages(updated || []);
      setText('');
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          {onBack && (
            <button className="btn-secondary btn-sm" onClick={onBack} style={{ padding: '7px 10px' }}>
              <ArrowLeft size={16} />
            </button>
          )}
          <div>
            <h1 style={{ fontSize: 22, fontWeight: 800 }}>Мессенджер клиники</h1>
            <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>Защищённая связь с регистратурой и лечащим врачом</div>
          </div>
        </div>
        <span className="pill" style={{ background: 'var(--success-soft)', color: 'var(--success)', fontWeight: 700 }}>
          <ShieldCheck size={13} /> Защищённый канал
        </span>
      </div>

      <div className="card" style={{ padding: 16, minHeight: 340, maxHeight: 480, overflowY: 'auto', display: 'flex', flexDirection: 'column', gap: 10 }}>
        {messages.map((m) => {
          const mine = m.senderRole === 'PATIENT';
          return (
            <div
              key={m.id}
              style={{
                alignSelf: mine ? 'flex-end' : 'flex-start',
                maxWidth: '82%',
                padding: '10px 14px',
                borderRadius: mine ? '16px 16px 4px 16px' : '16px 16px 16px 4px',
                background: mine ? 'var(--accent)' : 'var(--surface-subtle)',
                color: mine ? '#fff' : 'var(--text)',
                fontSize: 13.5,
                lineHeight: 1.5,
              }}
            >
              <div style={{ fontSize: 11, fontWeight: 700, opacity: 0.78, marginBottom: 3 }}>{m.senderName}</div>
              <div style={{ whiteSpace: 'pre-wrap', wordBreak: 'break-word' }}>{m.content}</div>
            </div>
          );
        })}
        <div ref={endRef} />
      </div>

      <form onSubmit={handleSend} style={{ display: 'flex', gap: 8 }}>
        <input
          className="input"
          value={text}
          onChange={(e) => setText(e.target.value)}
          placeholder="Напишите врачу или в регистратуру..."
          maxLength={1500}
        />
        <button className="btn-primary" type="submit" disabled={sending || !text.trim()}>
          <Send size={15} /> Отправить
        </button>
      </form>
    </div>
  );
}
