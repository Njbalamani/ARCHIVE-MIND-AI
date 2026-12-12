import { useEffect, useState } from 'react';
import type { ReactNode } from 'react';

export function PageHeader({ eyebrow, title, subtitle, actions }: {
  eyebrow?: string; title: string; subtitle?: string; actions?: ReactNode;
}) {
  return (
    <div className="page-header">
      <div>
        {eyebrow && <div className="eyebrow">{eyebrow}</div>}
        <h1>{title}</h1>
        {subtitle && <p className="subtitle">{subtitle}</p>}
      </div>
      {actions && <div className="page-actions">{actions}</div>}
    </div>
  );
}

export function StatCard({ label, value, hint, tone }: { label: string; value: ReactNode; hint?: string; tone?: string }) {
  return (
    <div className={`stat-card ${tone ?? ''}`}>
      <div className="stat-label">{label}</div>
      <div className="stat-value">{value}</div>
      {hint && <div className="stat-hint">{hint}</div>}
    </div>
  );
}

const toneMap: Record<string, string> = {
  HEALTHY: 'green', ATTENTION: 'amber', CRITICAL: 'red',
  COMPLETED: 'green', APPROVED: 'green', HUMAN_VERIFIED: 'green', PASSED: 'green',
  OPEN: 'amber', REQUESTED: 'blue', ASSESSED: 'violet', AWAITING_APPROVAL: 'amber',
  IN_PROGRESS: 'blue', REJECTED: 'red', FAILED: 'red', QUARANTINED: 'red',
  AI_GENERATED: 'violet', HUMAN_CORRECTED: 'cyan', PRESERVED: 'green', UPLOADED: 'blue',
  HIGH: 'amber', CRITICAL_PRIORITY: 'red', LOW: 'slate',
};

export function StatusPill({ value, tone }: { value?: string | null; tone?: string }) {
  if (!value) return <span className="pill slate">unknown</span>;
  const cls = tone ?? toneMap[value] ?? 'cyan';
  return <span className={`pill ${cls}`}>{value.replace(/_/g, ' ').toLowerCase()}</span>;
}

export function Loading({ label = 'Loadingâ€¦' }: { label?: string }) {
  return <div className="loading"><span className="spinner" /> {label}</div>;
}

export function ErrorBox({ message }: { message: string }) {
  return <div className="error-box"><strong>Something went wrong.</strong> {message}</div>;
}

export function Empty({ title = 'Nothing here yet', hint }: { title?: string; hint?: string }) {
  return <div className="empty"><div className="empty-glyph">â—‡</div><div>{title}</div>{hint && <div className="muted small">{hint}</div>}</div>;
}

export function bytes(n?: number): string {
  if (!n || n <= 0) return '0 B';
  const units = ['B', 'KB', 'MB', 'GB', 'TB'];
  const i = Math.min(Math.floor(Math.log(n) / Math.log(1024)), units.length - 1);
  return `${(n / Math.pow(1024, i)).toFixed(i === 0 ? 0 : 1)} ${units[i]}`;
}

export function date(value?: string): string {
  if (!value) return 'â€”';
  const d = new Date(value);
  return Number.isNaN(d.getTime()) ? value : d.toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' });
}

export function dateTime(value?: string): string {
  if (!value) return 'â€”';
  const d = new Date(value);
  return Number.isNaN(d.getTime()) ? value : d.toLocaleString();
}

export function useAsync<T>(loader: () => Promise<T>, deps: unknown[] = []) {
  const [data, setData] = useState<T | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  useEffect(() => {
    let alive = true;
    setLoading(true); setError(null);
    loader().then((v) => { if (alive) setData(v); })
      .catch((e: Error) => { if (alive) setError(e.message); })
      .finally(() => { if (alive) setLoading(false); });
    return () => { alive = false; };
  }, deps);
  return { data, error, loading, setData };
}
