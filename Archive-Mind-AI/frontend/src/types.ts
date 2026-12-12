export type Role = 'ADMIN' | 'CURATOR' | 'ARCHIVIST' | 'RESEARCHER' | 'PUBLIC_VISITOR';

export interface User {
  id: number;
  username: string;
  displayName?: string;
  email?: string;
  role: Role;
  enabled?: boolean;
  createdAt?: string;
}

export interface Collection {
  id: number;
  code: string;
  name: string;
  description?: string;
  category?: string;
  sensitivity?: string;
  region?: string;
  notes?: string;
  artifactCount?: number;
  createdAt?: string;
}

export interface Artifact {
  id: number;
  accessionNumber: string;
  title: string;
  description?: string;
  artifactType?: string;
  collectionId?: number;
  collectionName?: string;
  collectionCode?: string;
  periodLabel?: string;
  periodStartYear?: number;
  periodEndYear?: number;
  originPlace?: string;
  culture?: string;
  materials?: string;
  dimensions?: string;
  languageCode?: string;
  status?: string;
  sensitivity?: string;
  publicVisible?: boolean;
  notes?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface Asset {
  id: number;
  artifactId?: number;
  fileName?: string;
  originalName?: string;
  contentType?: string;
  sizeBytes?: number;
  sha256?: string;
  kind?: string;
  status?: string;
  uploadedBy?: string;
  malwareScanStatus?: string;
  preservationCopy?: boolean;
  notes?: string;
  createdAt?: string;
}

export interface DocumentVersion {
  id: number;
  assetId?: number;
  versionNumber?: number;
  sha256?: string;
  transcriptStatus?: string;
  pageCount?: number;
  createdBy?: string;
  notes?: string;
  createdAt?: string;
}

export interface OcrResult {
  id: number;
  documentVersionId?: number;
  engine?: string;
  modelVersion?: string;
  languageCode?: string;
  rawText?: string;
  confidence?: number;
  humanCorrected?: boolean;
  processingMillis?: number;
  warnings?: string;
  createdAt?: string;
}

export interface MetadataField {
  id: number;
  fieldKey: string;
  fieldValue: string;
  confidence: number;
  source?: string;
  verified?: boolean;
}

export interface Workspace {
  asset: Asset;
  artifact: Artifact;
  versions: DocumentVersion[];
  latestVersion?: DocumentVersion | null;
  ocr?: OcrResult | null;
  metadata: MetadataField[];
  ai?: AiHealth;
}

export interface AiHealth {
  status?: string;
  service?: string;
  version?: string;
  engines?: Record<string, boolean>;
  capabilities?: Record<string, boolean>;
  warnings?: string[];
  production_validated?: boolean;
  [key: string]: unknown;
}

export interface Paged<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface SearchResult {
  id: number;
  kind: string;
  title: string;
  body: string;
  languageCode?: string;
  artifactId?: number;
  collectionId?: number;
  assetId?: number;
  score: number;
}

export interface SearchResponse {
  query: string;
  mode: string;
  results: SearchResult[];
  engine?: string;
  considered?: number;
  [key: string]: unknown;
}

export interface TimelineEntry {
  id: number;
  title: string;
  artifactType?: string;
  periodLabel?: string;
  periodStartYear?: number;
  periodEndYear?: number;
  originPlace?: string;
  collectionName?: string;
}

export interface ProvenanceRecord {
  id: number;
  artifactId?: number;
  recordType?: string;
  title?: string;
  description?: string;
  holder?: string;
  sourceDocument?: string;
  eventDate?: string;
  verificationStatus?: string;
  createdBy?: string;
  createdAt?: string;
}

export interface AcquisitionRecord {
  id: number;
  artifactId?: number;
  acquisitionType?: string;
  sourceName?: string;
  sourceContact?: string;
  acquisitionDate?: string;
  valueAmount?: number;
  currency?: string;
  documentationRef?: string;
  notes?: string;
}

export interface PreservationTask {
  id: number;
  artifactId?: number;
  assetId?: number;
  taskType?: string;
  status?: string;
  priority?: string;
  assignedTo?: string;
  dueDate?: string;
  completedAt?: string;
  notes?: string;
  createdAt?: string;
}

export interface IntegrityCheck {
  id: number;
  assetId?: number;
  expectedSha256?: string;
  actualSha256?: string;
  algorithm?: string;
  passed?: boolean;
  checkedBy?: string;
  notes?: string;
  createdAt?: string;
}

export interface PreservationSummary {
  status: string;
  totalAssets: number;
  totalBytes: number;
  assetsUploaded?: number;
  assetsPreserved?: number;
  assetsQuarantined?: number;
  integrityPassed: number;
  integrityFailed: number;
  openTasks: number;
  transcriptions?: Record<string, number>;
  storage?: { root?: string; usableBytes?: number; totalBytes?: number; freeRatio?: number };
  recentChecks?: IntegrityCheck[];
}

export interface RestorationTask {
  id: number;
  artifactId?: number;
  artifactTitle?: string;
  beforeAssetId?: number;
  afterAssetId?: number;
  status?: string;
  qualityScore?: number;
  requestedBy?: string;
  assessor?: string;
  approver?: string;
  notes?: string;
  assessmentNotes?: string;
  createdAt?: string;
}

export interface AuditEntry {
  id: number;
  actor: string;
  action: string;
  entityType?: string;
  entityId?: number;
  detail?: string;
  ipAddress?: string;
  createdAt?: string;
}

export interface AccessPolicy {
  id: number;
  artifactId?: number;
  collectionId?: number;
  principalType?: string;
  principalName?: string;
  permission?: string;
  notes?: string;
  createdAt?: string;
}

export interface AnalyticsOverview {
  collections: number;
  artifacts: number;
  digitalAssets: number;
  storedBytes: number;
  languages: number;
  indexedRecords: number;
  transcriptions?: Record<string, number>;
  provenance?: Record<string, number>;
  preservation?: Record<string, number>;
  restoration?: Record<string, number>;
  auditEvents?: number;
  artifactTypes?: Record<string, number>;
  assetKinds?: Record<string, number>;
}

export interface LanguageCount {
  code: string;
  count: number;
  name?: string;
  script?: string;
  rtl?: boolean;
}
