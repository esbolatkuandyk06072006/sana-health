import React from 'react';
import { Heart, Trash2, Building2, Stethoscope, FlaskConical } from 'lucide-react';

const TYPE_INFO = {
  CLINIC: { label: 'Клиника', Icon: Building2 },
  DOCTOR: { label: 'Врач', Icon: Stethoscope },
  LAB_TEST: { label: 'Анализ', Icon: FlaskConical },
};

export function FavoritesView({ favorites = [], onRemove, onOpenItem }) {
  return (
    <div className="fade-in" style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div>
        <h1 style={{ fontSize: 22, fontWeight: 800 }}>Избранное</h1>
        <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
          Сохранённые клиники, врачи и анализы для быстрого доступа
        </div>
      </div>

      {favorites.length === 0 ? (
        <div className="card" style={{ padding: 34, textAlign: 'center', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 10 }}>
          <div style={{ width: 56, height: 56, borderRadius: 16, background: 'var(--accent-soft)', color: 'var(--accent)', display: 'grid', placeItems: 'center' }}>
            <Heart size={26} />
          </div>
          <div style={{ fontWeight: 700, fontSize: 16 }}>В избранном пока пусто</div>
          <div style={{ fontSize: 13.5, color: 'var(--text-muted)', maxWidth: 340 }}>
            Нажмите на иконку сердечка на карточке платной клиники, врача или анализа, чтобы сохранить их здесь.
          </div>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {favorites.map((item) => {
            const meta = TYPE_INFO[item.itemType] || TYPE_INFO.CLINIC;
            const Icon = meta.Icon;
            return (
              <div key={item.id} className="card" style={{ padding: 14, display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12 }}>
                <div
                  onClick={() => onOpenItem && onOpenItem(item)}
                  style={{ display: 'flex', alignItems: 'center', gap: 12, minWidth: 0, cursor: 'pointer', flex: 1 }}
                >
                  <div style={{ width: 42, height: 42, borderRadius: 12, background: 'var(--accent-soft)', color: 'var(--accent)', display: 'grid', placeItems: 'center', flexShrink: 0 }}>
                    <Icon size={20} />
                  </div>
                  <div style={{ minWidth: 0 }}>
                    <span style={{ fontSize: 11, fontWeight: 700, color: 'var(--accent)', textTransform: 'uppercase' }}>{meta.label}</span>
                    <div style={{ fontWeight: 700, fontSize: 14.5, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{item.title}</div>
                    {item.subtitle && <div style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>{item.subtitle}</div>}
                  </div>
                </div>
                <button className="btn-secondary btn-sm" onClick={() => onRemove(item.id)} style={{ padding: 8, color: 'var(--danger)' }}>
                  <Trash2 size={15} />
                </button>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
