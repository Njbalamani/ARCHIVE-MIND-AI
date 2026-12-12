import { useState } from 'react';
import { useAuth } from '../auth/AuthContext';
import { ErrorBox } from '../components/ui';

const demos = [
  { username: 'admin', password: 'ChangeMe!123', role: 'Administrator' },
  { username: 'curator', password: 'Curator!123', role: 'Curator' },
  { username: 'archivist', password: 'Archive!123', role: 'Archivist' },
  { username: 'researcher', password: 'Research!123', role: 'Researcher' },
];

export default function Login() {
  const { login } = useAuth();
  const [username, setUsername] = useState('admin');
  const [password, setPassword] = useState('ChangeMe!123');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true); setError(null);
    try {
      await login(username.trim(), password);
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="login-page">
      <div className="login-art">
        <div className="login-grid" />
        <div className="login-glow one" />
        <div className="login-glow two" />
        <div className="login-orbit">
          <div className="orbit-ring r1" />
          <div className="orbit-ring r2" />
          <div className="orbit-core">◈</div>
          <span className="orbit-node n1" /><span className="orbit-node n2" /><span className="orbit-node n3" />
        </div>
        <div className="login-copy">
          <div className="brand-name huge">ARCHIVE<span>MIND</span> AI</div>
          <p>Intelligent digital archives, document intelligence, and long-term preservation in one console.</p>
          <ul>
            <li>Cataloguing, provenance, and acquisition evidence</li>
            <li>Transcription, correction, and human verification</li>
            <li>Lexical and semantic retrieval with access control</li>
            <li>Integrity checks, preservation copies, and restoration review</li>
          </ul>
        </div>
      </div>

      <div className="login-panel">
        <div className="login-card">
          <div className="eyebrow">SECURE CONSOLE</div>
          <h1>Sign in</h1>
          <p className="muted">Use a demo account or your provisioned credentials.</p>
          <form onSubmit={submit} className="stack">
            <label>
              Username
              <input value={username} onChange={(e) => setUsername(e.target.value)} autoComplete="username" required />
            </label>
            <label>
              Password
              <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} autoComplete="current-password" required />
            </label>
            {error && <ErrorBox message={error} />}
            <button className="btn primary full" disabled={busy}>{busy ? 'Authenticating…' : 'Enter archive'}</button>
          </form>

          <div className="demo-list">
            <div className="demo-title">Demo accounts</div>
            {demos.map((d) => (
              <button key={d.username} className="demo-row" onClick={() => { setUsername(d.username); setPassword(d.password); }}>
                <span className="demo-user">{d.username}</span>
                <span className="muted small">{d.role}</span>
                <span className="demo-pw">{d.password}</span>
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
