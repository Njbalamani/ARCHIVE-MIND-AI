import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { Empty, ErrorBox, Loading, PageHeader, StatusPill, bytes, dateTime, useAsync } from '../components/ui';

export default function DocumentWorkspace() {
  const { assetId } = useParams();
  const id = Number(assetId);
  const { canEdit } = useAuth();
  const workspace = useAsync(() => api.workspace(id), [id]);
  const [imageUrl, setImageUrl] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [draft, setDraft] = useState('');
  const [summary, setSummary] = useState<string | null>(null);
  const [editing, setEditing] = useState(false);

  useEffect(() => {
    if (!workspace.data || !workspace.data.asset.contentType?.startsWith('image/')) return;
    let alive = true; let objectUrl = '';
    api.downloadAsset(id).then((blob) => {
      if (!alive) return;
      objectUrl = URL.createObjectURL(blob);
      setImageUrl(objectUrl);
    }).catch(() => undefined);
    return () => { alive = false; if (objectUrl) URL.revokeObjectURL(objectUrl); };
  }, [id, workspace.data]);

  useEffect(() => {
    if (workspace.data?.ocr?.rawText) setDraft(workspace.data.ocr.rawText);
  }, [workspace.data]);

  async function run(transcribeWithReference: boolean) {
    setBusy(true); setError(null); setMessage(null);
    try {
      if (transcribeWithReference) {
        const groundTruth = window.prompt('Reference transcription text (used instead of OCR):', '');
        if (groundTruth === null) { setBusy(false); return; }
        await api.transcribe(id, workspace.data?.artifact.languageCode, groundTruth);
      } else {
        await api.transcribe(id, workspace.data?.artifact.languageCode);
      }
      const fresh = await api.workspace(id);
      workspace.setData(fresh);
      setMessage('Transcription run completed. Review the warnings below.');
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  async function runHandwriting() {
    setBusy(true); setError(null);
    try {
      await api.handwriting(id);
      const fresh = await api.workspace(id);
      workspace.setData(fresh);
      setMessage('Handwriting engine response received.');
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  async function summarize() {
    setBusy(true); setError(null);
    try {
      const res = await api.summarize(id);
      setSummary(res.summary ?? (res.sentences ? res.sentences.join(' ') : 'No summary returned.'));
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  async function saveCorrection() {
    if (!workspace.data?.ocr) return;
    setBusy(true); setError(null);
    try {
      await api.correctOcr(workspace.data.ocr.id, draft);
      const fresh = await api.workspace(id);
      workspace.setData(fresh);
      setEditing(false);
      setMessage('Human correction saved and re-indexed.');
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  async function verify() {
    setBusy(true); setError(null);
    try {
      await api.verifyTranscript(id);
      const fresh = await api.workspace(id);
      workspace.setData(fresh);
      setMessage('Transcript marked human-verified.');
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  if (workspace.loading) return <div className="page"><Loading label="Opening workspace…" /></div>;
  if (workspace.error) return <div className="page"><ErrorBox message={workspace.error} /></div>;
  if (!workspace.data) return <div className="page"><Empty /></div>;

  const { asset, artifact, versions, latestVersion, ocr, metadata, ai } = workspace.data;

  return (
    <div className="page">
      <PageHeader
        eyebrow={`DOCUMENT WORKSPACE · ${asset.originalName ?? asset.fileName}`}
        title={artifact.title}
        subtitle={`${asset.contentType ?? 'unknown'} · ${bytes(asset.sizeBytes)} · ${versions.length} versions`}
        actions={<>
          <Link to={`/artifacts/${artifact.id}`} className="btn ghost">Artifact</Link>
          {canEdit && <button className="btn ghost" onClick={() => run(false)} disabled={busy}>Run transcription</button>}
          {canEdit && <button className="btn ghost" onClick={() => run(true)} disabled={busy}>Reference text</button>}
        </>}
      />

      {message && <div className="success-box">{message}</div>}
      {error && <ErrorBox message={error} />}

      <div className="grid two wide-left">
        <section className="card">
          <div className="card-head"><h2>Surrogate</h2><span className="muted small">{asset.kind}</span></div>
          <div className="workspace-image">
            {imageUrl ? <img src={imageUrl} alt={asset.originalName ?? 'document'} /> : <div className="viewer-fallback">Preview requires a raster image asset.</div>}
          </div>
          <div className="hash-line"><span className="muted tiny">SHA-256</span><code>{asset.sha256 ?? '—'}</code></div>
        </section>

        <section className="card">
          <div className="card-head"><h2>Transcript</h2><div className="row gap"><StatusPill value={latestVersion?.transcriptStatus} />{ocr?.engine && <span className="muted tiny">{ocr.engine}</span>}</div></div>
          {ocr ? (
            <>
              <div className="transcript-meta">
                <span>engine <b>{ocr.engine}</b></span>
                <span>confidence <b>{typeof ocr.confidence === 'number' ? ocr.confidence.toFixed(2) : '—'}</b></span>
                <span>language <b>{(ocr.languageCode ?? '—').toUpperCase()}</b></span>
                <span>human corrected <b>{String(ocr.humanCorrected)}</b></span>
              </div>
              {editing ? (
                <textarea className="transcript-edit" rows={12} value={draft} onChange={(e) => setDraft(e.target.value)} />
              ) : (
                <pre className="transcript">{ocr.rawText || 'No text returned.'}</pre>
              )}
              {ocr.warnings && <div className="warn-line">{ocr.warnings}</div>}
              <div className="row gap wrap">
                {canEdit && !editing && <button className="btn ghost" onClick={() => setEditing(true)}>Correct text</button>}
                {canEdit && editing && <button className="btn primary" onClick={saveCorrection} disabled={busy}>Save correction</button>}
                {canEdit && editing && <button className="btn ghost" onClick={() => setEditing(false)}>Cancel</button>}
                {canEdit && <button className="btn ghost" onClick={verify} disabled={busy}>Verify transcript</button>}
                {canEdit && <button className="btn ghost" onClick={runHandwriting} disabled={busy}>Handwriting</button>}
                <button className="btn ghost" onClick={summarize} disabled={busy}>Summarize</button>
              </div>
              {summary && <div className="summary-box"><div className="eyebrow">EXTRACTIVE SUMMARY</div><p>{summary}</p></div>}
            </>
          ) : (
            <div className="stack">
              <Empty title="No transcript yet" hint={canEdit ? 'Run OCR, supply reference text, or open the AI tools.' : 'A curator must produce a transcript.'} />
              {canEdit && <div className="row gap"><button className="btn primary" onClick={() => run(false)} disabled={busy}>Run transcription</button><button className="btn ghost" onClick={() => run(true)} disabled={busy}>Use reference text</button></div>}
            </div>
          )}
        </section>
      </div>

      <div className="grid two">
        <section className="card">
          <div className="card-head"><h2>Extracted metadata</h2><span className="muted small">{metadata.length} fields</span></div>
          {metadata.length === 0 ? <div className="muted small">No metadata extracted for the latest version.</div> : (
            <div className="table-wrap">
              <table>
                <thead><tr><th>Field</th><th>Value</th><th>Confidence</th><th>Verified</th></tr></thead>
                <tbody>
                  {metadata.map((m) => (
                    <tr key={m.id}><td className="mono tiny">{m.fieldKey}</td><td>{m.fieldValue}</td><td>{m.confidence?.toFixed?.(2) ?? m.confidence}</td><td>{m.verified ? 'yes' : 'no'}</td></tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
        <section className="card">
          <div className="card-head"><h2>Versions</h2><span className="muted small">{versions.length}</span></div>
          <div className="stack-tight">
            {versions.map((v) => (
              <div key={v.id} className="record-row">
                <div className="record-top"><b>v{v.versionNumber}</b><StatusPill value={v.transcriptStatus} /></div>
                <div className="muted tiny">{dateTime(v.createdAt)} · {v.createdBy ?? 'system'}</div>
                <div className="mono tiny muted">{v.sha256?.slice(0, 24)}…</div>
              </div>
            ))}
            {versions.length === 0 && <div className="muted small">No versions recorded.</div>}
          </div>
          <div className="ai-note">
            <div className="eyebrow">AI ENGINE</div>
            {ai ? (
              <>
                <div className="muted small">production validated: <b>{String(ai.production_validated ?? false)}</b></div>
                {Array.isArray(ai.warnings) && ai.warnings.length > 0 && <div className="warn-line">{String(ai.warnings[0])}</div>}
              </>
            ) : <div className="muted small">AI engine status unavailable.</div>}
          </div>
        </section>
      </div>
    </div>
  );
}
