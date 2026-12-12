import { useState } from 'react';
import type { ReactNode } from 'react';
import { NavLink, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from './auth/AuthContext';
import Login from './pages/Login';
import Dashboard from './pages/Dashboard';
import Collections from './pages/Collections';
import CollectionDetail from './pages/CollectionDetail';
import ArtifactDetail from './pages/ArtifactDetail';
import DocumentWorkspace from './pages/DocumentWorkspace';
import SearchPage from './pages/SearchPage';
import TimelinePage from './pages/TimelinePage';
import Preservation from './pages/Preservation';
import Restoration from './pages/Restoration';
import Admin from './pages/Admin';

const nav = [
  { to: '/', label: 'Dashboard', icon: '◈' },
  { to: '/collections', label: 'Collections', icon: '▤' },
  { to: '/search', label: 'Search', icon: '⌕' },
  { to: '/timeline', label: 'Timeline', icon: '⏱' },
  { to: '/preservation', label: 'Preservation', icon: '⛨' },
  { to: '/restoration', label: 'Restoration', icon: '✦' },
  { to: '/admin', label: 'Administration', icon: '⚙', adminOnly: true },
];

function Layout({ children }: { children: ReactNode }) {
  const { user, role, logout, canAdmin } = useAuth();
  const [open, setOpen] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();

  return (
    <div className="shell">
      <aside className={`sidebar ${open ? 'open' : ''}`}>
        <div className="brand" onClick={() => navigate('/')}>
          <div className="brand-mark">◈</div>
          <div>
            <div className="brand-name">ARCHIVE<span>MIND</span></div>
            <div className="brand-sub">AI ARCHIVE CONSOLE</div>
          </div>
        </div>
        <nav className="nav">
          {nav.filter((n) => !n.adminOnly || canAdmin).map((n) => (
            <NavLink key={n.to} to={n.to} end={n.to === '/'} className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`} onClick={() => setOpen(false)}>
              <span className="nav-icon">{n.icon}</span>
              <span>{n.label}</span>
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-foot">
          <div className="user-chip">
            <div className="avatar">{(user?.displayName ?? user?.username ?? '?').slice(0, 1).toUpperCase()}</div>
            <div>
              <div className="user-name">{user?.displayName ?? user?.username}</div>
              <div className="user-role">{role?.replace('_', ' ')}</div>
            </div>
          </div>
          <button className="btn ghost small full" onClick={logout}>Sign out</button>
        </div>
      </aside>

      <div className="main">
        <header className="topbar">
          <button className="icon-btn menu" onClick={() => setOpen((v) => !v)} aria-label="Toggle navigation">☰</button>
          <div className="crumb">
            <span className="crumb-root">ArchiveMind</span>
            <span className="crumb-sep">/</span>
            <span>{nav.find((n) => n.to === location.pathname)?.label ?? location.pathname.split('/').filter(Boolean)[0] ?? 'Dashboard'}</span>
          </div>
          <div className="topbar-right">
            <span className="live-dot" /> <span className="muted small">connected</span>
          </div>
        </header>
        <main className="content">{children}</main>
        <footer className="footer">
          <span>ArchiveMind AI 1.0 · digital archives, document intelligence, preservation</span>
          <span>© 2026 N J Bala Manikantan</span>
        </footer>
      </div>
      {open && <div className="scrim" onClick={() => setOpen(false)} />}
    </div>
  );
}

function Splash() {
  return (
    <div className="splash">
      <div className="brand-mark large">◈</div>
      <div>Loading ArchiveMind AI…</div>
    </div>
  );
}

export default function App() {
  const { user, loading } = useAuth();
  if (loading) return <Splash />;
  if (!user) return <Login />;
  return (
    <Layout>
      <Routes>
        <Route path="/" element={<Dashboard />} />
        <Route path="/collections" element={<Collections />} />
        <Route path="/collections/:id" element={<CollectionDetail />} />
        <Route path="/artifacts/:id" element={<ArtifactDetail />} />
        <Route path="/assets/:assetId/workspace" element={<DocumentWorkspace />} />
        <Route path="/search" element={<SearchPage />} />
        <Route path="/timeline" element={<TimelinePage />} />
        <Route path="/preservation" element={<Preservation />} />
        <Route path="/restoration" element={<Restoration />} />
        <Route path="/admin" element={<Admin />} />
        <Route path="*" element={<div className="empty">Page not found.</div>} />
      </Routes>
    </Layout>
  );
}
