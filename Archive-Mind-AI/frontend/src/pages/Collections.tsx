import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { Empty, ErrorBox, Loading, PageHeader, StatusPill, date, useAsync } from '../components/ui';
import type { Collection } from '../types';

export default function Collections() {
  const { canEdit } = useAuth();
  const { data, error, loading, setData } = useAsync(() => api.collections(), []);
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState({ code: '', name: '', category: 'MANUSCRIPTS', region: '', description: '', sensitivity: 'PUBLIC' });
  const [busy, setBusy] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  async function create(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true); setFormError(null);
    try {
      const created = await api.createCollection(form);
      setData((prev) => [created, ...(prev ?? [])]);
      setShowForm(false);
      setForm({ code: '', name: '', category: 'MANUSCRIPTS', region: '', description: '', sensitivity: 'PUBLIC' });
    } catch (err) { setFormError((err as Error).message); }
    finally { setBusy(false); }
  }

  return (
    <div className="page">
      <PageHeader
        eyebrow="CATALOGUE"
        title="Collections"
        subtitle="Curated groups with shared provenance, sensitivity, and regional context."
        actions={canEdit ? <button className="btn primary" onClick={() => setShowForm((v) => !v)}>{showForm ? 'Close form' : 'New collection'}</button> : undefined}
      />

      {showForm && (
        <section className="card form-card">
          <div className="card-head"><h2>Create collection</h2></div>
          <form className="form-grid" onSubmit={create}>
            <label>Code<input value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} required placeholder="MS-ASIA" /></label>
            <label>Name<input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required placeholder="Asian Manuscripts" /></label>
            <label>Category<input value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} /></label>
            <label>Region<input value={form.region} onChange={(e) => setForm({ ...form, region: e.target.value })} /></label>
            <label>Sensitivity
              <select value={form.sensitivity} onChange={(e) => setForm({ ...form, sensitivity: e.target.value })}>
                <option>PUBLIC</option><option>INTERNAL</option><option>RESTRICTED</option><option>CONFIDENTIAL</option>
              </select>
            </label>
            <label className="span-2">Description<textarea rows={3} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></label>
            {formError && <div className="span-2"><ErrorBox message={formError} /></div>}
            <div className="span-2 form-actions"><button className="btn primary" disabled={busy}>{busy ? 'Creating…' : 'Create collection'}</button></div>
          </form>
        </section>
      )}

      {loading && <Loading />}
      {error && <ErrorBox message={error} />}
      {data && data.length === 0 && <Empty title="No collections" hint="Create the first collection to begin cataloguing." />}
      {data && data.length > 0 && (
        <div className="collection-grid">
          {data.map((c: Collection) => (
            <Link key={c.id} to={`/collections/${c.id}`} className="collection-card">
              <div className="collection-top">
                <span className="code-tag">{c.code}</span>
                <StatusPill value={c.sensitivity} />
              </div>
              <h3>{c.name}</h3>
              <p className="muted small clamp-2">{c.description || 'No description recorded.'}</p>
              <div className="collection-meta">
                <span>{c.category ?? 'uncategorised'}</span>
                <span>{c.region ?? 'global'}</span>
                <span className="count">{c.artifactCount ?? 0} artifacts</span>
              </div>
              <div className="collection-foot">created {date(c.createdAt)}</div>
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
