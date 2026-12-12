import type {
  AccessPolicy, AcquisitionRecord, AnalyticsOverview, Artifact, Asset, AuditEntry,
  Collection, DocumentVersion, IntegrityCheck, LanguageCount, OcrResult, Paged,
  PreservationSummary, PreservationTask, ProvenanceRecord, RestorationTask,
  SearchResponse, TimelineEntry, User, Workspace,
} from '../types';

const TOKEN_KEY = 'archivemind.token';
const BASE = (import.meta.env.VITE_API_BASE ?? '').replace(/\/$/, '');

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setToken(token: string | null) {
  if (token) localStorage.setItem(TOKEN_KEY, token);
  else localStorage.removeItem(TOKEN_KEY);
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = new Headers(options.headers);
  const token = getToken();
  if (token) headers.set('Authorization', `Bearer ${token}`);
  if (options.body && !(options.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json');
  }
  const res = await fetch(`${BASE}${path}`, { ...options, headers });
  if (res.status === 401 && !path.includes('/auth/login')) {
    setToken(null);
    window.dispatchEvent(new Event('archivemind:unauthorized'));
  }
  if (!res.ok) {
    let message = `${res.status} ${res.statusText}`;
    try {
      const body = await res.json();
      message = body.message ?? body.error ?? message;
    } catch { /* ignore */ }
    throw new Error(message);
  }
  if (res.status === 204) return undefined as T;
  const type = res.headers.get('content-type') ?? '';
  if (type.includes('application/json')) return res.json() as Promise<T>;
  return res as unknown as Promise<T>;
}

function qs(params: Record<string, string | number | undefined | null>): string {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') search.set(k, String(v));
  });
  const s = search.toString();
  return s ? `?${s}` : '';
}

export const api = {
  login: (username: string, password: string) =>
    request<{ token: string; role: string; user: User }>('/api/auth/login', {
      method: 'POST', body: JSON.stringify({ username, password }),
    }),
  me: () => request<{ user: User; role: string; authorities: string[] }>('/api/auth/me'),

  health: () => request<Record<string, unknown>>('/api/system/health'),
  aiHealth: () => request<Record<string, unknown>>('/api/system/ai-health'),
  info: () => request<Record<string, unknown>>('/api/system/info'),
  languages: () => request<Array<{ id: number; code: string; name: string; script?: string; rtl?: boolean }>>('/api/languages'),

  collections: () => request<Collection[]>('/api/collections'),
  collection: (id: number) => request<Collection>(`/api/collections/${id}`),
  collectionArtifacts: (id: number) => request<Artifact[]>(`/api/collections/${id}/artifacts`),
  createCollection: (body: Partial<Collection>) =>
    request<Collection>('/api/collections', { method: 'POST', body: JSON.stringify(body) }),
  updateCollection: (id: number, body: Partial<Collection>) =>
    request<Collection>(`/api/collections/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  deleteCollection: (id: number) =>
    request<{ deleted: boolean }>(`/api/collections/${id}`, { method: 'DELETE' }),

  artifacts: (params: { collectionId?: number; type?: string; language?: string; q?: string; page?: number; size?: number } = {}) =>
    request<Paged<Artifact>>(`/api/artifacts${qs(params)}`),
  artifact: (id: number) => request<Artifact>(`/api/artifacts/${id}`),
  artifactAssets: (id: number) => request<Asset[]>(`/api/artifacts/${id}/assets`),
  createArtifact: (body: Partial<Artifact>, collectionId?: number) =>
    request<Artifact>(`/api/artifacts${qs({ collectionId })}`, { method: 'POST', body: JSON.stringify(body) }),
  updateArtifact: (id: number, body: Partial<Artifact>, collectionId?: number) =>
    request<Artifact>(`/api/artifacts/${id}${qs({ collectionId })}`, { method: 'PUT', body: JSON.stringify(body) }),
  deleteArtifact: (id: number) =>
    request<{ deleted: boolean }>(`/api/artifacts/${id}`, { method: 'DELETE' }),

  uploadAsset: (artifactId: number, file: File, notes?: string) => {
    const form = new FormData();
    form.append('file', file);
    if (notes) form.append('notes', notes);
    return request<Asset>(`/api/artifacts/${artifactId}/assets`, { method: 'POST', body: form });
  },
  asset: (id: number) => request<Asset>(`/api/assets/${id}`),
  downloadAsset: (id: number) => request<Blob>(`/api/assets/${id}/download`),
  integrityCheck: (id: number) =>
    request<IntegrityCheck>(`/api/assets/${id}/integrity-check`, { method: 'POST' }),
  preservationCopy: (id: number) =>
    request<Asset>(`/api/assets/${id}/preservation-copy`, { method: 'POST' }),

  workspace: (assetId: number) => request<Workspace>(`/api/assets/${assetId}/workspace`),
  latestOcr: (assetId: number) => request<OcrResult | null>(`/api/assets/${assetId}/ocr`),
  transcribe: (assetId: number, language?: string, groundTruth?: string) =>
    request<Workspace | Record<string, unknown>>(`/api/assets/${assetId}/transcribe${qs({ language, groundTruth })}`, { method: 'POST' }),
  handwriting: (assetId: number) =>
    request<Record<string, unknown>>(`/api/assets/${assetId}/handwriting`, { method: 'POST' }),
  verifyTranscript: (assetId: number) =>
    request<{ version: DocumentVersion }>(`/api/assets/${assetId}/verify`, { method: 'POST' }),
  summarize: (assetId: number) =>
    request<{ summary?: string; sentences?: string[]; engine?: string; [key: string]: unknown }>(`/api/assets/${assetId}/summarize`, { method: 'POST' }),
  correctOcr: (ocrId: number, text: string) =>
    request<{ ocr: OcrResult; version: DocumentVersion }>(`/api/ocr/${ocrId}/correct`, {
      method: 'POST', body: JSON.stringify({ text }),
    }),

  search: (q: string, mode: 'fulltext' | 'semantic' = 'fulltext') =>
    request<SearchResponse>(`/api/search${qs({ q, mode })}`),
  similar: (artifactId: number) =>
    request<SearchResponse>(`/api/search/similar/${artifactId}`),
  reindex: () => request<{ reindexed: number }>('/api/search/reindex', { method: 'POST' }),

  timeline: () => request<TimelineEntry[]>('/api/timeline'),
  artifactTimeline: (id: number) => request<TimelineEntry[]>(`/api/artifacts/${id}/timeline`),
  provenance: (id: number) => request<ProvenanceRecord[]>(`/api/artifacts/${id}/provenance`),
  addProvenance: (id: number, body: Partial<ProvenanceRecord>) =>
    request<ProvenanceRecord>(`/api/artifacts/${id}/provenance`, { method: 'POST', body: JSON.stringify(body) }),
  acquisitions: (id: number) => request<AcquisitionRecord[]>(`/api/artifacts/${id}/acquisitions`),
  addAcquisition: (id: number, body: Partial<AcquisitionRecord>) =>
    request<AcquisitionRecord>(`/api/artifacts/${id}/acquisitions`, { method: 'POST', body: JSON.stringify(body) }),

  overview: () => request<AnalyticsOverview>('/api/analytics/overview'),
  languageStats: () => request<LanguageCount[]>('/api/analytics/languages'),
  periodStats: () => request<Array<{ bucket: string; count: number }>>('/api/analytics/periods'),
  progress: () => request<Record<string, unknown>>('/api/analytics/progress'),
  accessStats: () => request<Record<string, unknown>>('/api/analytics/access'),

  preservation: () => request<PreservationSummary>('/api/preservation/summary'),
  preservationTasks: () => request<PreservationTask[]>('/api/preservation/tasks'),
  createPreservationTask: (body: Partial<PreservationTask>) =>
    request<PreservationTask>('/api/preservation/tasks', { method: 'POST', body: JSON.stringify(body) }),
  updateTaskStatus: (id: number, status: string) =>
    request<PreservationTask>(`/api/preservation/tasks/${id}/status${qs({ status })}`, { method: 'PATCH' }),
  checkIntegrity: (assetId: number) =>
    request<IntegrityCheck>(`/api/preservation/check/${assetId}`, { method: 'POST' }),

  restorations: () => request<RestorationTask[]>('/api/restoration'),
  createRestoration: (body: { artifactId: number; beforeAssetId?: number; notes?: string }) =>
    request<RestorationTask>('/api/restoration', { method: 'POST', body: JSON.stringify(body) }),
  assessRestoration: (id: number, qualityScore: number, notes?: string) =>
    request<RestorationTask>(`/api/restoration/${id}/assess`, { method: 'POST', body: JSON.stringify({ qualityScore, notes }) }),
  approveRestoration: (id: number, afterAssetId?: number) =>
    request<RestorationTask>(`/api/restoration/${id}/approve${qs({ afterAssetId })}`, { method: 'POST' }),
  rejectRestoration: (id: number, reason: string) =>
    request<RestorationTask>(`/api/restoration/${id}/reject`, { method: 'POST', body: JSON.stringify({ reason }) }),

  users: () => request<User[]>('/api/admin/users'),
  createUser: (body: { username: string; password: string; displayName?: string; email?: string; role: string }) =>
    request<User>('/api/admin/users', { method: 'POST', body: JSON.stringify(body) }),
  audit: async () => {
    const result = await request<Paged<AuditEntry> | AuditEntry[]>('/api/admin/audit');
    return Array.isArray(result) ? result : result.content;
  },
  policies: () => request<AccessPolicy[]>('/api/admin/access-policies'),
  createPolicy: (body: Partial<AccessPolicy>) =>
    request<AccessPolicy>('/api/admin/access-policies', { method: 'POST', body: JSON.stringify(body) }),
};

export function assetDownloadUrl(id: number): string {
  return `${BASE}/api/assets/${id}/download`;
}
