import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { Empty, ErrorBox, Loading, PageHeader, StatusPill, date, useAsync } from '../components/ui';
import type { Artifact } from '../types';

export default function CollectionDetail() {
  const { id } = useParams();
  const collectionId = Number(id);
  const { canEdit } = useAuth();
  const collection = useAsync(() => api.collection(collectionId), [collectionId]);
  const artifacts = useAsync(() => api.collectionArtifacts(collectionId), [collectionId]);
  const [showForm, setShowForm] = useState(false);
  const [busy, setBusy] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [form, setForm] = useState({
    accessionNumber: '', title: '', artifactType: 'MANUSCRIPT', periodLabel: '', periodStartYear: '',
    periodEndYear: '', originPlace: '', culture: '', materials: '', dimensions: '', languageCode: 'en',
    description: '', publicVisible: false,
  });

  async function create(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true); setFormError(null);
    try {
      const body: Partial<Artifact> = {
        ...form,
        periodStartYear: form.periodStartYear ? Number(form.periodStartYear) : undefined,
        periodEndYear: form.periodEndYear ? Number(form.periodEndYear) : undefined,
      };
      const created = await api.createArtifact(body, collectionId);
      artifacts.setData((prev) => [created, ...(prev ?? [])]);
      setShowForm(false);
      setForm({ ...form, accessionNumber: '', title: '', description: '' });
    } catch (err) { setFormError((err as Error).message); }
    finally { setBusy(false); }
  }

  return (
    <div className="page">
      {collection.loading && <Loading />}
      {collection.error && <ErrorBox message={collection.error} />}
      {collection.data && (
        <>
          <PageHeader
            eyebrow={`COLLECTION · ${collection.data.code}`}
            title={collection.data.name}
            subtitle={collection.data.description || 'No description recorded.'}
            actions={<><Link to="/collections" className="btn ghost">All collections</Link>{canEdit && <button className="btn primary" onClick={() => setShowForm((v) => !v)}>{showForm ? 'Close form' : 'Add artifact'}</button>}</>}
          />
          <div className="detail-strip">
            <div><span className="muted small">category</span><b>{collection.data.category ?? '—'}</b></div>
            <div><span className="muted small">region</span><b>{collection.data.region ?? '—'}</b></div>
            <div><span className="muted small">sensitivity</span><StatusPill value={collection.data.sensitivity} /></div>
            <div><span className="muted small">artifacts</span><b>{collection.data.artifactCount ?? artifacts.data?.length ?? 0}</b></div>
            <div><span className="muted small">created</span><b>{date(collection.data.createdAt)}</b></div>
          </div>
        </>
      )}

      {showForm && (
        <section className="card form-card">
          <div className="card-head"><h2>Create artifact</h2></div>
          <form className="form-grid" onSubmit={create}>
            <label>Accession number<input value={form.accessionNumber} onChange={(e) => setForm({ ...form, accessionNumber: e.target.value })} required placeholder="AM-2026-001" /></label>
            <label>Title<input value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required /></label>
            <label>Type
              <select value={form.artifactType} onChange={(e) => setForm({ ...form, artifactType: e.target.value })}>
                {['MANUSCRIPT','PHOTOGRAPH','MAP','AUDIO','VIDEO','ARTWORK','DOCUMENT','ARTEFACT','OTHER'].map((t) => <option key={t}>{t}</option>)}
              </select>
            </label>
            <label>Period label<input value={form.periodLabel} onChange={(e) => setForm({ ...form, periodLabel: e.target.value })} placeholder="19th century" /></label>
            <label>Start year<input type="number" value={form.periodStartYear} onChange={(e) => setForm({ ...form, periodStartYear: e.target.value })} /></label>
            <label>End year<input type="number" value={form.periodEndYear} onChange={(e) => setForm({ ...form, periodEndYear: e.target.value })} /></label>
            <label>Origin place<input value={form.originPlace} onChange={(e) => setForm({ ...form, originPlace: e.target.value })} /></label>
            <label>Culture<input value={form.culture} onChange={(e) => setForm({ ...form, culture: e.target.value })} /></label>
            <label>Materials<input value={form.materials} onChange={(e) => setForm({ ...form, materials: e.target.value })} /></label>
            <label>Dimensions<input value={form.dimensions} onChange={(e) => setForm({ ...form, dimensions: e.target.value })} /></label>
            <label>Language code<input value={form.languageCode} onChange={(e) => setForm({ ...form, languageCode: e.target.value })} /></label>
            <label className="checkbox-row"><input type="checkbox" checked={form.publicVisible} onChange={(e) => setForm({ ...form, publicVisible: e.target.checked })} /> Public visible</label>
            <label className="span-2">Description<textarea rows={3} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></label>
            {formError && <div className="span-2"><ErrorBox message={formError} /></div>}
            <div className="span-2 form-actions"><button className="btn primary" disabled={busy}>{busy ? 'Saving…' : 'Create artifact'}</button></div>
          </form>
        </section>
      )}

      <section className="card">
        <div className="card-head"><h2>Artifacts</h2><span className="muted small">accession · period · type</span></div>
        {artifacts.loading && <Loading />}
        {artifacts.error && <ErrorBox message={artifacts.error} />}
        {artifacts.data && artifacts.data.length === 0 && <Empty title="No artifacts in this collection" hint="Add an artifact to begin digitisation." />}
        {artifacts.data && artifacts.data.length > 0 && (
          <div className="table-wrap">
            <table>
              <thead><tr><th>Accession</th><th>Title</th><th>Type</th><th>Period</th><th>Language</th><th>Visibility</th></tr></thead>
              <tbody>
                {artifacts.data.map((a) => (
                  <tr key={a.id}>
                    <td className="mono tiny">{a.accessionNumber}</td>
                    <td><Link to={`/artifacts/${a.id}`} className="strong-link">{a.title}</Link></td>
                    <td><StatusPill value={a.artifactType} tone="violet" /></td>
                    <td>{a.periodLabel ?? '—'}</td>
                    <td className="mono tiny">{(a.languageCode ?? '—').toUpperCase()}</td>
                    <td>{a.publicVisible ? <StatusPill value="PUBLIC" tone="green" /> : <StatusPill value="INTERNAL" tone="slate" />}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}
