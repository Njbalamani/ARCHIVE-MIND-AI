import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import Artifact3D from '../components/Artifact3D';
import { Empty, ErrorBox, Loading, PageHeader, StatusPill, bytes, date, useAsync } from '../components/ui';
import type { Asset } from '../types';

function AssetPreview({ asset }: { asset: Asset }) {
  const [url, setUrl] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [mode, setMode] = useState<'image' | '3d'>('image');

  useEffect(() => {
    if (!asset.contentType?.startsWith('image/')) return;
    let alive = true;
    let objectUrl = '';
    api.downloadAsset(asset.id).then((blob) => {
      if (!alive) return;
      objectUrl = URL.createObjectURL(blob);
      setUrl(objectUrl);
    }).catch((e: Error) => setError(e.message));
    return () => { alive = false; if (objectUrl) URL.revokeObjectURL(objectUrl); };
  }, [asset.id, asset.contentType]);

  if (!asset.contentType?.startsWith('image/')) {
    return <div className="viewer-fallback">{asset.contentType ?? 'unknown'} preview is not available for this asset.</div>;
  }

  return (
    <div>
      <div className="viewer-tabs">
        <button className={`tab ${mode === 'image' ? 'active' : ''}`} onClick={() => setMode('image')}>Image</button>
        <button className={`tab ${mode === '3d' ? 'active' : ''}`} onClick={() => setMode('3d')}>3D preview</button>
      </div>
      {mode === 'image' ? (
        <div className="image-viewer">
          {error && <ErrorBox message={error} />}
          {!url && !error && <Loading label="Loading protected preview…" />}
          {url && <img src={url} alt={asset.originalName ?? 'artifact asset'} />}
        </div>
      ) : <Artifact3D assetId={asset.id} contentType={asset.contentType} />}
    </div>
  );
}

export default function ArtifactDetail() {
  const { id } = useParams();
  const artifactId = Number(id);
  const { canEdit } = useAuth();
  const artifact = useAsync(() => api.artifact(artifactId), [artifactId]);
  const assets = useAsync(() => api.artifactAssets(artifactId), [artifactId]);
  const provenance = useAsync(() => api.provenance(artifactId), [artifactId]);
  const acquisitions = useAsync(() => api.acquisitions(artifactId), [artifactId]);
  const similar = useAsync(() => api.similar(artifactId), [artifactId]);
  const [selected, setSelected] = useState<Asset | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!selected && assets.data && assets.data.length > 0) setSelected(assets.data[0]);
  }, [assets.data, selected]);

  async function upload(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    if (!file) return;
    setBusy(true); setError(null); setMessage(null);
    try {
      const created = await api.uploadAsset(artifactId, file);
      assets.setData((prev) => [created, ...(prev ?? [])]);
      setSelected(created);
      setMessage(`Uploaded ${file.name} as asset #${created.id}.`);
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); e.target.value = ''; }
  }

  async function check(assetId: number) {
    setBusy(true); setError(null); setMessage(null);
    try {
      const result = await api.integrityCheck(assetId);
      setMessage(`Integrity ${result.passed ? 'passed' : 'FAILED'} using ${result.algorithm}.`);
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  async function preserve(assetId: number) {
    setBusy(true); setError(null); setMessage(null);
    try {
      const copy = await api.preservationCopy(assetId);
      setMessage(`Preservation copy created as asset #${copy.id}.`);
      assets.setData((prev) => [copy, ...(prev ?? [])]);
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  return (
    <div className="page">
      {artifact.loading && <Loading />}
      {artifact.error && <ErrorBox message={artifact.error} />}
      {artifact.data && (
        <>
          <PageHeader
            eyebrow={`ARTIFACT · ${artifact.data.accessionNumber}`}
            title={artifact.data.title}
            subtitle={artifact.data.description || 'No description recorded.'}
            actions={<>
              {artifact.data.collectionId && <Link to={`/collections/${artifact.data.collectionId}`} className="btn ghost">{artifact.data.collectionName ?? 'Collection'}</Link>}
              {selected && <Link to={`/assets/${selected.id}/workspace`} className="btn primary">Open workspace</Link>}
            </>}
          />
          <div className="detail-strip">
            <div><span className="muted small">type</span><StatusPill value={artifact.data.artifactType} tone="violet" /></div>
            <div><span className="muted small">period</span><b>{artifact.data.periodLabel ?? '—'}</b></div>
            <div><span className="muted small">origin</span><b>{artifact.data.originPlace ?? '—'}</b></div>
            <div><span className="muted small">culture</span><b>{artifact.data.culture ?? '—'}</b></div>
            <div><span className="muted small">materials</span><b>{artifact.data.materials ?? '—'}</b></div>
            <div><span className="muted small">language</span><b>{(artifact.data.languageCode ?? '—').toUpperCase()}</b></div>
            <div><span className="muted small">status</span><StatusPill value={artifact.data.status} /></div>
            <div><span className="muted small">visibility</span><StatusPill value={artifact.data.publicVisible ? 'PUBLIC' : 'INTERNAL'} /></div>
          </div>
        </>
      )}

      {message && <div className="success-box">{message}</div>}
      {error && <ErrorBox message={error} />}

      <div className="grid two wide-left">
        <section className="card">
          <div className="card-head">
            <h2>Digital surrogates</h2>
            <span className="muted small">{assets.data?.length ?? 0} assets</span>
          </div>
          {assets.loading && <Loading />}
          {assets.data && assets.data.length === 0 && <Empty title="No digital assets yet" hint={canEdit ? 'Upload an image or document to begin.' : 'A curator must upload a surrogate.'} />}
          {assets.data && assets.data.length > 0 && (
            <div className="asset-list">
              {assets.data.map((a) => (
                <button key={a.id} className={`asset-row ${selected?.id === a.id ? 'active' : ''}`} onClick={() => setSelected(a)}>
                  <div className="asset-kind">{a.kind?.slice(0, 3) ?? 'AST'}</div>
                  <div className="asset-main">
                    <div className="asset-name">{a.originalName ?? a.fileName}</div>
                    <div className="muted tiny">{a.contentType} · {bytes(a.sizeBytes)} · {a.status}</div>
                  </div>
                  <div className="mono tiny muted">{a.sha256?.slice(0, 10)}…</div>
                </button>
              ))}
            </div>
          )}
          {canEdit && (
            <div className="upload-row">
              <label className="btn ghost file-btn">
                {busy ? 'Working…' : 'Upload asset'}
                <input type="file" onChange={upload} disabled={busy} hidden />
              </label>
              {selected && <button className="btn ghost" onClick={() => check(selected.id)} disabled={busy}>Integrity check</button>}
              {selected && <button className="btn ghost" onClick={() => preserve(selected.id)} disabled={busy}>Preservation copy</button>}
            </div>
          )}
        </section>

        <section className="card">
          <div className="card-head"><h2>Preview</h2>{selected && <span className="mono tiny muted">asset #{selected.id}</span>}</div>
          {selected ? <AssetPreview asset={selected} /> : <Empty title="Select an asset" hint="Choose a surrogate from the list." />}
          {selected && (
            <div className="hash-line"><span className="muted tiny">SHA-256</span><code>{selected.sha256 ?? '—'}</code></div>
          )}
        </section>
      </div>

      <div className="grid two">
        <section className="card">
          <div className="card-head"><h2>Provenance</h2><span className="muted small">{provenance.data?.length ?? 0} records</span></div>
          {provenance.loading && <Loading />}
          {provenance.data && provenance.data.length === 0 && <div className="muted small">No provenance records.</div>}
          <div className="stack-tight">
            {(provenance.data ?? []).map((p) => (
              <div key={p.id} className="record-row">
                <div className="record-top"><b>{p.title ?? p.recordType}</b><StatusPill value={p.verificationStatus} /></div>
                <div className="muted small">{p.holder ?? 'unknown holder'} · {p.eventDate ?? 'undated'}</div>
                {p.description && <div className="tiny muted">{p.description}</div>}
              </div>
            ))}
          </div>
        </section>
        <section className="card">
          <div className="card-head"><h2>Acquisitions</h2><span className="muted small">{acquisitions.data?.length ?? 0} records</span></div>
          {acquisitions.loading && <Loading />}
          {acquisitions.data && acquisitions.data.length === 0 && <div className="muted small">No acquisition records.</div>}
          <div className="stack-tight">
            {(acquisitions.data ?? []).map((a) => (
              <div key={a.id} className="record-row">
                <div className="record-top"><b>{a.acquisitionType}</b><span className="muted small">{a.acquisitionDate ?? 'undated'}</span></div>
                <div className="muted small">{a.sourceName ?? 'unknown source'}{a.valueAmount ? ` · ${a.valueAmount} ${a.currency ?? ''}` : ''}</div>
                {a.notes && <div className="tiny muted">{a.notes}</div>}
              </div>
            ))}
          </div>
        </section>
      </div>

      <section className="card">
        <div className="card-head"><h2>Similar artifacts</h2><Link to="/search" className="link">Search</Link></div>
        {similar.loading && <Loading />}
        {similar.data && similar.data.results.length === 0 && <div className="muted small">No similarity results.</div>}
        <div className="result-list">
          {(similar.data?.results ?? []).slice(0, 6).map((r) => (
            <Link key={r.id} to={r.artifactId ? `/artifacts/${r.artifactId}` : '/search'} className="result-row">
              <div><div className="result-title">{r.title}</div><div className="muted tiny">{r.kind} · score {r.score.toFixed(3)}</div></div>
              <span className="link">open</span>
            </Link>
          ))}
        </div>
      </section>
    </div>
  );
}
