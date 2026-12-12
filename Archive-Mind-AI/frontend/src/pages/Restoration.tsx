import { useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { ErrorBox, Loading, PageHeader, StatusPill, dateTime, useAsync } from '../components/ui';

export default function Restoration() {
  const { canEdit, role } = useAuth();
  const list = useAsync(() => api.restorations(), []);
  const [form, setForm] = useState({ artifactId: '', beforeAssetId: '', notes: '' });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  const canAssess = role === 'ADMIN' || role === 'CURATOR' || role === 'ARCHIVIST';
  const canApprove = role === 'ADMIN' || role === 'CURATOR';

  async function create(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true); setError(null);
    try {
      const created = await api.createRestoration({
        artifactId: Number(form.artifactId),
        beforeAssetId: form.beforeAssetId ? Number(form.beforeAssetId) : undefined,
        notes: form.notes || undefined,
      });
      list.setData((prev) => [created, ...(prev ?? [])]);
      setForm({ artifactId: '', beforeAssetId: '', notes: '' });
      setMessage(`Restoration request #${created.id} created.`);
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  async function assess(id: number) {
    const score = Number(window.prompt('Quality score (0–1):', '0.8'));
    if (Number.isNaN(score)) return;
    const notes = window.prompt('Assessment notes:', '') ?? undefined;
    setBusy(true); setError(null);
    try {
      const updated = await api.assessRestoration(id, score, notes);
      list.setData((prev) => (prev ?? []).map((r) => (r.id === id ? updated : r)));
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  async function approve(id: number) {
    const after = window.prompt('After-asset ID (optional):', '');
    setBusy(true); setError(null);
    try {
      const updated = await api.approveRestoration(id, after ? Number(after) : undefined);
      list.setData((prev) => (prev ?? []).map((r) => (r.id === id ? updated : r)));
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  async function reject(id: number) {
    const reason = window.prompt('Rejection reason:', 'Not approved');
    if (reason === null) return;
    setBusy(true); setError(null);
    try {
      const updated = await api.rejectRestoration(id, reason || 'Not approved');
      list.setData((prev) => (prev ?? []).map((r) => (r.id === id ? updated : r)));
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  return (
    <div className="page">
      <PageHeader
        eyebrow="CONSERVATION"
        title="Restoration review"
        subtitle="Request, assess, approve, or reject digital restoration work with a recorded audit trail."
      />
      {message && <div className="success-box">{message}</div>}
      {error && <ErrorBox message={error} />}

      {canEdit && (
        <section className="card form-card">
          <div className="card-head"><h2>Request restoration</h2></div>
          <form className="form-grid" onSubmit={create}>
            <label>Artifact ID<input type="number" value={form.artifactId} onChange={(e) => setForm({ ...form, artifactId: e.target.value })} required /></label>
            <label>Before asset ID<input type="number" value={form.beforeAssetId} onChange={(e) => setForm({ ...form, beforeAssetId: e.target.value })} /></label>
            <label className="span-2">Notes<textarea rows={2} value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} /></label>
            <div className="span-2 form-actions"><button className="btn primary" disabled={busy}>{busy ? 'Submitting…' : 'Submit request'}</button></div>
          </form>
        </section>
      )}

      <section className="card">
        <div className="card-head"><h2>Restoration queue</h2><span className="muted small">{list.data?.length ?? 0} records</span></div>
        {list.loading && <Loading />}
        {list.error && <ErrorBox message={list.error} />}
        {list.data && list.data.length === 0 && <div className="muted small">No restoration requests.</div>}
        {list.data && list.data.length > 0 && (
          <div className="stack-tight">
            {list.data.map((r) => (
              <div key={r.id} className="record-row">
                <div className="record-top">
                  <b>#{r.id} · {r.artifactTitle ?? `artifact ${r.artifactId}`}</b>
                  <StatusPill value={r.status} />
                </div>
                <div className="muted small">requested by {r.requestedBy ?? '—'} · {dateTime(r.createdAt)} · quality {r.qualityScore ?? '—'}</div>
                {r.notes && <div className="tiny muted">{r.notes}</div>}
                {r.assessmentNotes && <div className="tiny muted">assessment: {r.assessmentNotes}</div>}
                <div className="row gap wrap action-row">
                  {canAssess && r.status === 'REQUESTED' && <button className="btn ghost small" onClick={() => assess(r.id)} disabled={busy}>Assess</button>}
                  {canApprove && r.status === 'AWAITING_APPROVAL' && <button className="btn primary small" onClick={() => approve(r.id)} disabled={busy}>Approve</button>}
                  {canApprove && r.status === 'AWAITING_APPROVAL' && <button className="btn danger small" onClick={() => reject(r.id)} disabled={busy}>Reject</button>}
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
