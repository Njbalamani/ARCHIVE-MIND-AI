import { useState } from 'react';
import { api } from '../api/client';
import { ErrorBox, Loading, PageHeader, StatusPill, dateTime, useAsync } from '../components/ui';

export default function Admin() {
  const users = useAsync(() => api.users(), []);
  const audit = useAsync(() => api.audit(), []);
  const policies = useAsync(() => api.policies(), []);
  const [form, setForm] = useState({ username: '', password: '', displayName: '', email: '', role: 'RESEARCHER' });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [tab, setTab] = useState<'users' | 'audit' | 'policies'>('users');

  async function createUser(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true); setError(null); setMessage(null);
    try {
      const created = await api.createUser(form);
      users.setData((prev) => [created, ...(prev ?? [])]);
      setForm({ username: '', password: '', displayName: '', email: '', role: 'RESEARCHER' });
      setMessage(`User ${created.username} created.`);
    } catch (err) { setError((err as Error).message); }
    finally { setBusy(false); }
  }

  return (
    <div className="page">
      <PageHeader
        eyebrow="GOVERNANCE"
        title="Administration"
        subtitle="User accounts, audit evidence, and access policies."
      />
      <div className="segmented page-tabs">
        <button className={tab === 'users' ? 'active' : ''} onClick={() => setTab('users')}>Users</button>
        <button className={tab === 'audit' ? 'active' : ''} onClick={() => setTab('audit')}>Audit log</button>
        <button className={tab === 'policies' ? 'active' : ''} onClick={() => setTab('policies')}>Access policies</button>
      </div>

      {message && <div className="success-box">{message}</div>}
      {error && <ErrorBox message={error} />}

      {tab === 'users' && (
        <>
          <section className="card form-card">
            <div className="card-head"><h2>Create user</h2></div>
            <form className="form-grid" onSubmit={createUser}>
              <label>Username<input value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} required /></label>
              <label>Password<input type="password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} required minLength={8} /></label>
              <label>Display name<input value={form.displayName} onChange={(e) => setForm({ ...form, displayName: e.target.value })} /></label>
              <label>Email<input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></label>
              <label>Role
                <select value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value })}>
                  {['ADMIN','CURATOR','ARCHIVIST','RESEARCHER','PUBLIC_VISITOR'].map((r) => <option key={r}>{r}</option>)}
                </select>
              </label>
              <div className="form-actions align-end"><button className="btn primary" disabled={busy}>{busy ? 'Creating…' : 'Create user'}</button></div>
            </form>
          </section>

          <section className="card">
            <div className="card-head"><h2>Users</h2><span className="muted small">{users.data?.length ?? 0} accounts</span></div>
            {users.loading && <Loading />}
            {users.error && <ErrorBox message={users.error} />}
            {users.data && (
              <div className="table-wrap">
                <table>
                  <thead><tr><th>Username</th><th>Display name</th><th>Email</th><th>Role</th><th>State</th><th>Created</th></tr></thead>
                  <tbody>
                    {users.data.map((u) => (
                      <tr key={u.id}>
                        <td className="mono tiny">{u.username}</td>
                        <td>{u.displayName ?? '—'}</td>
                        <td>{u.email ?? '—'}</td>
                        <td><StatusPill value={u.role} tone="violet" /></td>
                        <td><StatusPill value={u.enabled === false ? 'DISABLED' : 'ENABLED'} /></td>
                        <td className="tiny muted">{dateTime(u.createdAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </>
      )}

      {tab === 'audit' && (
        <section className="card">
          <div className="card-head"><h2>Audit log</h2><span className="muted small">most recent first</span></div>
          {audit.loading && <Loading />}
          {audit.error && <ErrorBox message={audit.error} />}
          {audit.data && (
            <div className="table-wrap">
              <table>
                <thead><tr><th>Time</th><th>Actor</th><th>Action</th><th>Entity</th><th>Detail</th><th>IP</th></tr></thead>
                <tbody>
                  {audit.data.map((a) => (
                    <tr key={a.id}>
                      <td className="tiny muted">{dateTime(a.createdAt)}</td>
                      <td>{a.actor}</td>
                      <td className="mono tiny">{a.action}</td>
                      <td className="tiny">{a.entityType} #{a.entityId ?? '—'}</td>
                      <td className="tiny muted">{a.detail ?? '—'}</td>
                      <td className="mono tiny">{a.ipAddress ?? '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}

      {tab === 'policies' && (
        <section className="card">
          <div className="card-head"><h2>Access policies</h2><span className="muted small">{policies.data?.length ?? 0} policies</span></div>
          {policies.loading && <Loading />}
          {policies.error && <ErrorBox message={policies.error} />}
          {policies.data && policies.data.length === 0 && <div className="muted small">No explicit access policies.</div>}
          {policies.data && policies.data.length > 0 && (
            <div className="table-wrap">
              <table>
                <thead><tr><th>ID</th><th>Artifact</th><th>Collection</th><th>Principal</th><th>Permission</th><th>Notes</th></tr></thead>
                <tbody>
                  {policies.data.map((p) => (
                    <tr key={p.id}>
                      <td className="mono tiny">#{p.id}</td>
                      <td>{p.artifactId ?? '—'}</td>
                      <td>{p.collectionId ?? '—'}</td>
                      <td>{p.principalType} · {p.principalName}</td>
                      <td><StatusPill value={p.permission} tone="cyan" /></td>
                      <td className="tiny muted">{p.notes ?? '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </div>
  );
}
