import { useEffect, useRef } from 'react';
import gsap from 'gsap';
import Icon from './Icon.jsx';

const STATUS = {
  AVAILABLE: ['ok', 'Disponible'],
  CLOSED: ['warn', 'Fermé'],
  OPEN: ['ok', 'Ouverte'],
  COMPLETED: ['info', 'Terminée'],
  ACTIVE: ['ok', 'Active'],
  CANCELLED: ['danger', 'Annulée'],
  UP: ['ok', 'En ligne'],
  DOWN: ['danger', 'Hors ligne'],
  FAVORABLE: ['ok', 'Favorable'],
  MOYEN: ['warn', 'Moyen'],
  DEFAVORABLE: ['danger', 'Défavorable'],
};

export function Badge({ status, label }) {
  const key = String(status ?? '').toUpperCase();
  const [kind, fallback] = STATUS[key] || ['neutral', status];
  return <span className={`badge badge-${kind}`}>{label ?? fallback ?? '—'}</span>;
}

export function Button({ variant = 'primary', size = 'md', icon, children, className = '', ...props }) {
  return (
    <button className={`btn btn-${variant} btn-${size} ${className}`} {...props}>
      {icon && <Icon name={icon} size={size === 'sm' ? 14 : 16} />}
      {children}
    </button>
  );
}

export function Card({ children, className = '', ...props }) {
  const ref = useRef(null);
  // Effet « spotlight » : un halo suit le curseur sur la carte.
  const handleMove = (e) => {
    const el = ref.current;
    if (!el) return;
    const r = el.getBoundingClientRect();
    el.style.setProperty('--mx', `${e.clientX - r.left}px`);
    el.style.setProperty('--my', `${e.clientY - r.top}px`);
  };
  return (
    <section ref={ref} className={`card ${className}`} {...props} onMouseMove={handleMove}>
      {children}
    </section>
  );
}

export function CardTitle({ icon, title, subtitle, actions }) {
  return (
    <div className="card-head">
      <div className="card-head-text">
        {icon && <span className="card-icon"><Icon name={icon} size={18} /></span>}
        <div>
          <h3>{title}</h3>
          {subtitle && <p className="muted">{subtitle}</p>}
        </div>
      </div>
      {actions && <div className="actions">{actions}</div>}
    </div>
  );
}

export function Field({ label, hint, children }) {
  return (
    <label className="field">
      <span className="field-label">{label}</span>
      {children}
      {hint && <span className="field-hint">{hint}</span>}
    </label>
  );
}

export function FormGrid({ children }) {
  return <div className="form-grid">{children}</div>;
}

export function Empty({ icon = 'leaf', title, description }) {
  return (
    <div className="empty">
      <span className="empty-icon"><Icon name={icon} size={22} /></span>
      <strong>{title}</strong>
      {description && <p className="muted">{description}</p>}
    </div>
  );
}

export function ProgressBar({ value = 0, max = 100, tone = 'green' }) {
  const pct = max > 0 ? Math.min(100, Math.round((value / max) * 100)) : 0;
  return (
    <div className="progress" role="progressbar" aria-valuenow={pct} aria-valuemin="0" aria-valuemax="100">
      <div className={`progress-fill progress-${tone}`} style={{ width: `${pct}%` }} />
    </div>
  );
}

export function StatCard({ icon, label, value, detail, tone = 'green' }) {
  const valueRef = useRef(null);
  const numeric = typeof value === 'number' && Number.isFinite(value);

  // Compteur anime (GSAP) quand la valeur change.
  useEffect(() => {
    const el = valueRef.current;
    if (!el) return undefined;
    if (!numeric || window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      el.textContent = String(value);
      return undefined;
    }
    const counter = { v: 0 };
    const tween = gsap.to(counter, {
      v: value,
      duration: value === 0 ? 0.01 : 1.1,
      ease: 'power3.out',
      onUpdate: () => { el.textContent = String(Math.round(counter.v)); },
    });
    return () => tween.kill();
  }, [value, numeric]);

  return (
    <div className={`stat stat-${tone}`}>
      <span className="stat-icon"><Icon name={icon} size={20} /></span>
      <div className="stat-body">
        <span className="stat-label">{label}</span>
        <strong className="stat-value" ref={valueRef}>{numeric ? 0 : value}</strong>
        {detail && <span className="stat-detail">{detail}</span>}
      </div>
    </div>
  );
}

const RISKS = {
  GEL: 'Gel', CHALEUR: 'Chaleur', PLUIE: 'Pluie',
  NEIGE: 'Neige', VENT: 'Vent', AUCUN: 'Aucun',
};

export function AdviceBox({ advice }) {
  if (!advice) return null;
  const level = String(advice.level ?? 'MOYEN').toUpperCase();
  const risk = String(advice.mainRisk ?? '').toUpperCase();
  return (
    <div className={`advice advice-${level.toLowerCase()}`}>
      <div className="advice-top">
        <Badge status={level} label={advice.level} />
        <strong>{advice.favorableRate} % de jours favorables</strong>
      </div>
      {advice.title && <p className="small muted">Campagne : <strong>{advice.title}</strong></p>}
      <p>
        Risque principal : <strong>{RISKS[risk] ?? advice.mainRisk ?? '—'}</strong>
      </p>
      <p className="muted small">
        {advice.basedOnDays ?? '—'} jours comparés · {advice.date ?? '—'}
        {advice.fromHistory ? ' · Dernier conseil enregistré (ms-campaign indisponible)' : ''}
      </p>
    </div>
  );
}

export function ToastStack({ toasts, onDismiss }) {
  return (
    <div className="toast-stack" aria-live="polite">
      {toasts.map((t) => (
        <div key={t.id} className={`toast toast-${t.kind}`}>
          <Icon name={t.kind === 'ok' ? 'check' : 'alert'} size={16} />
          <span>{t.message}</span>
          <button type="button" className="toast-close" onClick={() => onDismiss(t.id)} aria-label="Fermer">
            <Icon name="x" size={14} />
          </button>
        </div>
      ))}
    </div>
  );
}
