import { useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { ErrorBox, Loading, PageHeader, StatCard, StatusPill, bytes, dateTime, useAsync } from '../components/ui';
import type { PreservationTask } from '../types';

export default function Preservation() {
  const { canEdit } = useAuth();
  const summary = useAsync(() => api.preservation(), []);
  const tasks = useAsync(() => api.preservationTasks(), []);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [form, setForm] = useState({ artifactId: '', assetId: '', taskType: 'INTEGRITY_CHECK', priority: 'MEDIUM', assignedTo: '', dueDate: '', notes: '' });

  async function createTask(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true); setError(null); setMessage(null);
    try {
      const body: Partial<PreservationTask> = {
        artifactId: form.artifactId ? Number(form.artifactId) : undefined,
        assetId: form.assetId ? Number(form.assetId) : undefined,
        taskType: form.taskType,
        priority: form.priority,
        assignedTo: form.assignedTo || undefined,
        dueDate: form.dueDate || undefined,
        notes: form.notes || undefined,
      };
      const created = await api.createPreservationTask(body);
      tasks.setData((prev) => [created, ...(prev ?? [])]);
      setForm({ ...form, artifactId: '', assetId: '', assignedTo: '', dueDate: '', notes: '' });
      setMessage(`Preservation task #${created.id} created.`);
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  async function setStatus(id: number, status: string) {
    setBusy(true); setError(null);
    try {
      const updated = await api.updateTaskStatus(id, status);
      tasks.setData((prev) => (prev ?? []).map((t) => (t.id === id ? updated : t)));
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  const freePct = Math.round((summary.data?.storage?.freeRatio ?? 0) * 100);

  return (
    <div className="page">
      <PageHeader
        eyebrow="STEWARDSHIP"
        title="Preservation operations"
        subtitle="Integrity evidence, storage capacity, preservation tasks, and restoration readiness."
      />
      {summary.loading && <Loading />}
      {summary.error && <ErrorBox message={summary.error} />}
      {summary.data && (
        <>
          <div className="stat-grid">
            <StatCard label="Preservation status" value={<StatusPill value={summary.data.status} />} hint="host + integrity" tone={summary.data.status === 'HEALTHY' ? 'cyan' : 'amber'} />
            <StatCard label="Integrity passed" value={summary.data.integrityPassed} hint={`${summary.data.integrityFailed} failed`} tone="cyan" />
            <StatCard label="Open tasks" value={summary.data.openTasks} hint="open or in progress" tone="violet" />
            <StatCard label="Digital assets" value={summary.data.totalAssets} hint={bytes(summary.data.totalBytes)} tone="blue" />
            <StatCard label="Free space" value={`${freePct}%`} hint={`${bytes(summary.data.storage?.usableBytes)} of ${bytes(summary.data.storage?.totalBytes)}`} tone={freePct < 5 ? 'amber' : 'slate'} />
          </div>

          <section className="card">
            <div className="card-head"><h2>Storage capacity</h2><code className="tiny muted">{summary.data.storage?.root}</code></div>
            <div className="progress-track large"><div className={`progress-fill ${freePct < 5 ? 'critical' : ''}`} style={{ width: `${100 - freePct}%` }} /></div>
            <div className="muted small">{freePct}% free · thresholds: CRITICAL below 5%, ATTENTION below 15%</div>
            <div className="mini-stats">
              <span>uploaded <b>{summary.data.assetsUploaded ?? 0}</b></span>
              <span>preserved <b>{summary.data.assetsPreserved ?? 0}</b></span>
              <span>quarantined <b>{summary.data.assetsQuarantined ?? 0}</b></span>
            </div>
          </section>
        </>
      )}

      {message && <div className="success-box">{message}</div>}
      {error && <ErrorBox message={error} />}

      {canEdit && (
        <section className="card form-card">
          <div className="card-head"><h2>Create preservation task</h2></div>
          <form className="form-grid" onSubmit={createTask}>
            <label>Artifact ID<input type="number" value={form.artifactId} onChange={(e) => setForm({ ...form, artifactId: e.target.value })} /></label>
            <label>Asset ID<input type="number" value={form.assetId} onChange={(e) => setForm({ ...form, assetId: e.target.value })} /></label>
            <label>Task type
              <select value={form.taskType} onChange={(e) => setForm({ ...form, taskType: e.target.value })}>
                {['INTEGRITY_CHECK','MIGRATION','BACKUP','REHOUSING','FORMAT_CONVERSION','METADATA_REVIEW'].map((t) => <option key={t}>{t}</option>)}
              </select>
            </label>
            <label>Priority
              <select value={form.priority} onChange={(e) => setForm({ ...form, priority: e.target.value })}>
                {['LOW','MEDIUM','HIGH','CRITICAL'].map((p) => <option key={p}>{p}</option>)}
              </select>
            </label>
            <label>Assigned to<input value={form.assignedTo} onChange={(e) => setForm({ ...form, assignedTo: e.target.value })} /></label>
            <label>Due date<input type="date" value={form.dueDate} onChange={(e) => setForm({ ...form, dueDate: e.target.value })} /></label>
            <label className="span-2">Notes<textarea rows={2} value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} /></label>
            <div className="span-2 form-actions"><button className="btn primary" disabled={busy}>{busy ? 'Creating…' : 'Create task'}</button></div>
          </form>
        </section>
      )}

      <section className="card">
        <div className="card-head"><h2>Tasks</h2><span className="muted small">{tasks.data?.length ?? 0} records</span></div>
        {tasks.loading && <Loading />}
        {tasks.error && <ErrorBox message={tasks.error} />}
        {tasks.data && tasks.data.length === 0 && <div className="muted small">No preservation tasks.</div>}
        {tasks.data && tasks.data.length > 0 && (
          <div className="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>Type</th><th>Priority</th><th>Status</th><th>Assigned</th><th>Due</th><th>Actions</th></tr></thead>
              <tbody>
                {tasks.data.map((t) => (
                  <tr key={t.id}>
                    <td className="mono tiny">#{t.id}</td>
                    <td>{t.taskType?.replace(/_/g, ' ')}</td>
                    <td><StatusPill value={t.priority} /></td>
                    <td><StatusPill value={t.status} /></td>
                    <td>{t.assignedTo ?? '—'}</td>
                    <td>{t.dueDate ?? '—'}</td>
                    <td>
                      {canEdit ? (
                        <select className="mini-select" value={t.status} onChange={(e) => setStatus(t.id, e.target.value)} disabled={busy}>
                          {['OPEN','IN_PROGRESS','COMPLETED','CANCELLED'].map((s) => <option key={s}>{s}</option>)}
                        </select>
                      ) : '—'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section className="card">
        <div className="card-head"><h2>Recent integrity checks</h2><span className="muted small">SHA-256 evidence</span></div>
        {summary.data?.recentChecks?.length ? (
          <div className="stack-tight">
            {summary.data.recentChecks.map((c) => (
              <div key={c.id} className="record-row">
                <div className="record-top"><b>asset #{c.assetId}</b><StatusPill value={c.passed ? 'PASSED' : 'FAILED'} /></div>
                <div className="muted tiny">{dateTime(c.createdAt)} · {c.algorithm} · {c.checkedBy ?? 'system'}</div>
                <div className="mono tiny muted">{c.actualSha256?.slice(0, 32)}…</div>
              </div>
            ))}
          </div>
        ) : <div className="muted small">No integrity checks recorded.</div>}
      </section>
    </div>
  );
}
