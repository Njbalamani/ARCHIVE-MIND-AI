import { Link } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { ErrorBox, Loading, PageHeader, StatCard, StatusPill, bytes, useAsync } from '../components/ui';

function Bars({ data, tone = 'cyan' }: { data: Record<string, number>; tone?: string }) {
  const entries = Object.entries(data ?? {}).sort((a, b) => b[1] - a[1]);
  const max = Math.max(1, ...entries.map(([, v]) => v));
  if (!entries.length) return <div className="muted small">No data.</div>;
  return (
    <div className="bars">
      {entries.map(([k, v]) => (
        <div key={k} className="bar-row">
          <span className="bar-label">{k.replace(/_/g, ' ').toLowerCase()}</span>
          <div className="bar-track"><div className={`bar-fill ${tone}`} style={{ width: `${(v / max) * 100}%` }} /></div>
          <span className="bar-value">{v}</span>
        </div>
      ))}
    </div>
  );
}

export default function Dashboard() {
  const { role, canAdmin } = useAuth();
  const overview = useAsync(() => api.overview(), []);
  const progress = useAsync(() => api.progress(), []);
  const preservation = useAsync(() => api.preservation(), []);
  const languages = useAsync(() => api.languageStats(), []);
  const ai = useAsync(() => api.aiHealth(), []);

  return (
    <div className="page">
      <PageHeader
        eyebrow="ARCHIVE OPERATIONS"
        title="Command dashboard"
        subtitle="Live view of the catalogue, digitisation progress, preservation health, and AI capability."
        actions={<Link to="/search" className="btn primary">Search the archive</Link>}
      />

      {overview.error && <ErrorBox message={overview.error} />}
      {overview.loading && <Loading />}
      {overview.data && (
        <>
          <div className="stat-grid">
            <StatCard label="Collections" value={overview.data.collections} hint="curated groups" tone="cyan" />
            <StatCard label="Artifacts" value={overview.data.artifacts} hint="catalogue records" tone="violet" />
            <StatCard label="Digital assets" value={overview.data.digitalAssets} hint={bytes(overview.data.storedBytes)} tone="blue" />
            <StatCard label="Indexed records" value={overview.data.indexedRecords} hint={`${overview.data.languages} languages`} tone="cyan" />
            <StatCard label="Audit events" value={overview.data.auditEvents} hint="traceable activity" tone="slate" />
          </div>

          <div className="grid two">
            <section className="card">
              <div className="card-head"><h2>Artifact types</h2><span className="muted small">catalogue distribution</span></div>
              <Bars data={overview.data.artifactTypes ?? {}} tone="violet" />
            </section>
            <section className="card">
              <div className="card-head"><h2>Asset kinds</h2><span className="muted small">digital surrogates</span></div>
              <Bars data={overview.data.assetKinds ?? {}} tone="cyan" />
            </section>
          </div>

          <div className="grid three">
            <section className="card">
              <div className="card-head"><h2>Digitisation</h2><Link to="/collections" className="link">Browse</Link></div>
              {progress.loading && <Loading label="Reading progress…" />}
              {progress.data && (
                <div className="progress-block">
                  <div className="progress-number">{String(progress.data.digitizedPercent ?? 0)}<span>%</span></div>
                  <div className="progress-track"><div className="progress-fill" style={{ width: `${Number(progress.data.digitizedPercent ?? 0)}%` }} /></div>
                  <div className="muted small">{String(progress.data.digitized ?? 0)} of {String(progress.data.artifacts ?? 0)} artifacts digitised · {String(progress.data.transcribedVersions ?? 0)} transcribed versions</div>
                </div>
              )}
            </section>
            <section className="card">
              <div className="card-head"><h2>Preservation</h2><Link to="/preservation" className="link">Open</Link></div>
              {preservation.data && (
                <div className="stack-tight">
                  <StatusPill value={preservation.data.status} />
                  <div className="mini-stats">
                    <span><b>{preservation.data.integrityPassed}</b> passed</span>
                    <span><b>{preservation.data.integrityFailed}</b> failed</span>
                    <span><b>{preservation.data.openTasks}</b> open tasks</span>
                  </div>
                  <div className="muted small">Free space {Math.round((preservation.data.storage?.freeRatio ?? 0) * 100)}%</div>
                </div>
              )}
            </section>
            <section className="card">
              <div className="card-head"><h2>AI capability</h2><span className="muted small">honest status</span></div>
              {ai.data ? (
                <div className="stack-tight">
                  <div className="muted small">production validated: <b>{String(ai.data.production_validated ?? false)}</b></div>
                  <div className="cap-list">
                    {Object.entries((ai.data.capabilities as Record<string, boolean>) ?? {}).slice(0, 6).map(([k, v]) => (
                      <span key={k} className={`cap ${v ? 'on' : 'off'}`}>{k.replace(/_/g, ' ')}: {v ? 'on' : 'off'}</span>
                    ))}
                  </div>
                  {Array.isArray(ai.data.warnings) && ai.data.warnings.length > 0 && (
                    <div className="warn-line">{String(ai.data.warnings[0])}</div>
                  )}
                </div>
              ) : <Loading label="Probing AI engine…" />}
            </section>
          </div>

          <section className="card">
            <div className="card-head"><h2>Language coverage</h2><span className="muted small">artifact language codes</span></div>
            {languages.data && languages.data.length > 0 ? (
              <div className="chip-row">
                {languages.data.map((l) => <span key={l.code} className="chip">{l.code.toUpperCase()} · {l.count}{l.name ? ` · ${l.name}` : ''}</span>)}
              </div>
            ) : <div className="muted small">No language data.</div>}
          </section>

          {canAdmin && (
            <section className="card">
              <div className="card-head"><h2>Recent audit events</h2><Link to="/admin" className="link">Admin</Link></div>
              <AuditPreview />
            </section>
          )}
        </>
      )}

      <div className="notice">
        <b>{role?.replace('_', ' ')}</b> session · AI output is advisory and must be reviewed by qualified staff.
      </div>
    </div>
  );
}

function AuditPreview() {
  const audit = useAsync(() => api.audit(), []);
  if (audit.loading) return <Loading label="Loading audit…" />;
  if (audit.error) return <ErrorBox message={audit.error} />;
  return (
    <div className="table-wrap">
      <table>
        <thead><tr><th>Time</th><th>Actor</th><th>Action</th><th>Entity</th></tr></thead>
        <tbody>
          {(audit.data ?? []).slice(0, 6).map((a) => (
            <tr key={a.id}><td className="mono tiny">{a.createdAt ? new Date(a.createdAt).toLocaleString() : '—'}</td><td>{a.actor}</td><td>{a.action}</td><td>{a.entityType} #{a.entityId ?? '—'}</td></tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
