import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import { api, getToken, setToken } from '../api/client';
import type { Role, User } from '../types';

interface AuthValue {
  user: User | null;
  role: Role | null;
  loading: boolean;
  login: (username: string, password: string) => Promise<void>;
  logout: () => void;
  canEdit: boolean;
  canAdmin: boolean;
}

const AuthContext = createContext<AuthValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [role, setRole] = useState<Role | null>(null);
  const [loading, setLoading] = useState<boolean>(Boolean(getToken()));

  const logout = useCallback(() => {
    setToken(null);
    setUser(null);
    setRole(null);
  }, []);

  const login = useCallback(async (username: string, password: string) => {
    const result = await api.login(username, password);
    setToken(result.token);
    setUser(result.user);
    setRole(result.role as Role);
  }, []);

  useEffect(() => {
    const handler = () => logout();
    window.addEventListener('archivemind:unauthorized', handler);
    return () => window.removeEventListener('archivemind:unauthorized', handler);
  }, [logout]);

  useEffect(() => {
    if (!getToken()) { setLoading(false); return; }
    let cancelled = false;
    api.me()
      .then((res) => {
        if (cancelled) return;
        setUser(res.user);
        setRole(res.role as Role);
      })
      .catch(() => { if (!cancelled) logout(); })
      .finally(() => { if (!cancelled) setLoading(false); });
    return () => { cancelled = true; };
  }, [logout]);

  const canEdit = role === 'ADMIN' || role === 'CURATOR' || role === 'ARCHIVIST' || role === 'RESEARCHER';
  const canAdmin = role === 'ADMIN';

  const value = useMemo<AuthValue>(() => ({
    user, role, loading, login, logout, canEdit, canAdmin,
  }), [user, role, loading, login, logout, canEdit, canAdmin]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
