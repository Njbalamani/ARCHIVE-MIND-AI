# Data model

## Core entities

| Entity | Key fields | Relationships |
|--------|-----------|----------------|
| `AppUser` | username, passwordHash, role, enabled | actor in audit/provenance |
| `Collection` | code, name, category, sensitivity, region | 1→N `Artifact` |
| `Artifact` | accessionNumber, title, type, period, language, sensitivity, publicVisible | N→1 `Collection`; 1→N assets, provenance, acquisitions, tasks, restoration |
| `DigitalAsset` | fileName, originalName, contentType, sizeBytes, sha256, kind, status, preservationCopy | N→1 `Artifact`; 1→N versions, checks, search records |
| `DocumentVersion` | versionNumber, transcriptStatus, sha256, pageCount | N→1 `DigitalAsset`; 1→N OCR, metadata |
| `OCRResult` | engine, modelVersion, languageCode, rawText, confidence, humanCorrected, warnings | N→1 `DocumentVersion` |
| `ExtractedMetadata` | fieldKey, fieldValue, confidence, source, verified | N→1 `DocumentVersion` |
| `Language` | code, name, script, rtl | referenced by code |
| `ProvenanceRecord` | recordType, title, holder, eventDate, verificationStatus | N→1 `Artifact` |
| `AcquisitionRecord` | acquisitionType, sourceName, date, value, currency | N→1 `Artifact` |
| `PreservationTask` | taskType, status, priority, dueDate, completedAt | N→1 `Artifact`/`DigitalAsset` |
| `IntegrityCheck` | expectedSha256, actualSha256, algorithm, passed | N→1 `DigitalAsset` |
| `RestorationTask` | status, qualityScore, requestedBy, assessor, approver, before/after asset | N→1 `Artifact` |
| `SearchIndexRecord` | kind, title, body, tokens, embedding, languageCode | N→1 `Artifact`/`Collection`/`Asset` |
| `AccessPolicy` | principalType, principalName, permission | N→1 `Artifact`/`Collection` |
| `AuditLog` | actor, action, entityType, entityId, detail, ipAddress | standalone append-only |

## Diagram

```mermaid
erDiagram
  COLLECTION ||--o{ ARTIFACT : contains
  ARTIFACT ||--o{ DIGITAL_ASSET : has
  ARTIFACT ||--o{ PROVENANCE_RECORD : documents
  ARTIFACT ||--o{ ACQUISITION_RECORD : acquired_by
  ARTIFACT ||--o{ PRESERVATION_TASK : requires
  ARTIFACT ||--o{ RESTORATION_TASK : requests
  ARTIFACT ||--o{ ACCESS_POLICY : governed_by
  DIGITAL_ASSET ||--o{ DOCUMENT_VERSION : versions
  DIGITAL_ASSET ||--o{ INTEGRITY_CHECK : checked_by
  DIGITAL_ASSET ||--o{ SEARCH_INDEX_RECORD : indexed_as
  DOCUMENT_VERSION ||--o{ OCR_RESULT : transcript
  DOCUMENT_VERSION ||--o{ EXTRACTED_METADATA : fields
  ARTIFACT ||--o{ SEARCH_INDEX_RECORD : indexed_as
  COLLECTION ||--o{ ACCESS_POLICY : governed_by
```

## Status vocabularies

- **TranscriptStatus**: `NONE → AI_GENERATED → HUMAN_CORRECTED → HUMAN_VERIFIED`
- **AssetStatus**: `UPLOADED, PROCESSING, PRESERVED, QUARANTINED, FAILED`
- **Sensitivity**: `PUBLIC, RESTRICTED, CONFIDENTIAL`
- **RestorationStatus**: `REQUESTED, ASSESSED, IN_PROGRESS, AWAITING_APPROVAL, APPROVED, REJECTED, COMPLETED`
- **TaskStatus**: `OPEN, IN_PROGRESS, COMPLETED, FAILED, CANCELLED`

## Identity & integrity

- IDs are database-generated (`BaseEntity`).
- Binaries live under `data/objects/<sha256 prefix>/<sha256>`.
- Every asset and document version stores its SHA-256; integrity checks compare re-hashed bytes.
- Updates are timestamped (`createdAt`, `updatedAt`); audit logs are append-only by convention.
