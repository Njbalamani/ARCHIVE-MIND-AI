import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { Empty, ErrorBox, Loading, PageHeader } from '../components/ui';
import type { SearchResponse } from '../types';

export default function SearchPage() {
  const { canEdit } = useAuth();
  const [q, setQ] = useState('manuscript');
  const [mode, setMode] = useState<'fulltext' | 'semantic'>('fulltext');
  const [result, setResult] = useState<SearchResponse | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  async function run(e?: React.FormEvent) {
    e?.preventDefault();
    if (!q.trim()) return;
    setBusy(true); setError(null); setMessage(null);
    try {
      setResult(await api.search(q.trim(), mode));
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  async function reindex() {
    setBusy(true); setError(null);
    try {
      const res = await api.reindex();
      setMessage(`Reindexed ${res.reindexed} artifacts.`);
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  return (
    <div className="page">
      <PageHeader
        eyebrow="RETRIEVAL"
        title="Search the archive"
        subtitle="Lexical scoring and deterministic semantic similarity, filtered by visibility."
        actions={canEdit ? <button className="btn ghost" onClick={reindex} disabled={busy}>Reindex catalogue</button> : undefined}
      />

      <form className="search-bar" onSubmit={run}>
        <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Search titles, transcripts, collections…" />
        <div className="segmented">
          <button type="button" className={mode === 'fulltext' ? 'active' : ''} onClick={() => setMode('fulltext')}>Full-text</button>
          <button type="button" className={mode === 'semantic' ? 'active' : ''} onClick={() => setMode('semantic')}>Semantic</button>
        </div>
        <button className="btn primary" disabled={busy}>{busy ? 'Searching…' : 'Search'}</button>
      </form>

      {error && <ErrorBox message={error} />}
      {message && <div className="success-box">{message}</div>}
      {busy && <Loading label="Ranking results…" />}

      {result && (
        <section className="card">
          <div className="card-head">
            <h2>{result.results.length} results</h2>
            <span className="muted small">mode {result.mode}{result.engine ? ` · ${result.engine}` : ''}{result.considered ? ` · ${result.considered} considered` : ''}</span>
          </div>
          {result.results.length === 0 ? <Empty title="No matches" hint="Try different terms or the semantic mode." /> : (
            <div className="result-list">
              {result.results.map((r) => (
                <Link key={r.id} to={r.artifactId ? `/artifacts/${r.artifactId}` : '/collections'} className="result-row">
                  <div className="result-body">
                    <div className="result-title">{r.title}</div>
                    <div className="muted tiny">{r.kind}{r.languageCode ? ` · ${r.languageCode.toUpperCase()}` : ''}</div>
                    <p className="clamp-2 tiny muted">{r.body}</p>
                  </div>
                  <div className="score"><span>{r.score.toFixed(3)}</span><small>score</small></div>
                </Link>
              ))}
            </div>
          )}
        </section>
      )}

      {!result && !busy && (
        <div className="suggest-row">
          {['manuscript', 'heritage', 'photograph', 'map', 'archive'].map((s) => (
            <button key={s} className="chip action" onClick={() => { setQ(s); setTimeout(() => undefined, 0); }}>{s}</button>
          ))}
        </div>
      )}
    </div>
  );
}
