# Architecture

## Components

| Component | Responsibility |
|-----------|----------------|
| `frontend` | React SPA: catalogue, artifact/3D viewer, transcription workspace, search, preservation, restoration, admin. |
| `backend` | Spring Boot REST API: auth, domain, visibility, storage, preservation, audit, AI orchestration. |
| `ai-engine` | FastAPI document intelligence: OCR, language, classification, metadata, summarisation, embeddings, similarity. |
| `postgres`/H2 | Relational system of record. |
| `redis` | Embedding cache (optional; in-memory fallback). |
| object store | Local content-addressed store at `./data/objects`. |

## Request flows

### Authentication
1. `POST /api/auth/login` verifies BCrypt password.
2. `JwtService` issues an HS256 JWT containing username + role.
3. `JwtAuthFilter` validates the bearer token on each request and populates the security context.
4. Public read routes are permitted but artifacts are still filtered by `AccessService`.

### AI transcription
1. SPA opens `/api/assets/{id}/workspace` (asset, artifact, versions, OCR, metadata, AI health).
2. `POST /api/assets/{id}/transcribe` reads the stored object and calls the AI service
   multipart `/api/v1/ocr/extract`.
3. If Tesseract is unavailable the service returns `available=false` plus a warning, or uses a
   caller-supplied `ground_truth` labelled `reference-transcription`.
4. Text is saved as an `OCRResult`, a `DocumentVersion` moves to `AI_GENERATED`, metadata is
   extracted, and a search record is indexed.
5. Curators save corrections (`HUMAN_CORRECTED`) and record verification
   (`HUMAN_VERIFIED`). Both are audited.

### Semantic search
1. Query is embedded by the AI service.
2. Backend computes cosine similarity against stored embeddings and filters by visibility.
3. If embeddings are unavailable it transparently falls back to full-text results and says so.

### Preservation
1. Uploads are streamed to content-addressed storage and recorded with a SHA-256 manifest.
2. Integrity checks re-hash the file and compare it with the manifest.
3. Summary aggregates checks, task queue, storage free space and transcript status.
4. Restoration requests follow `REQUESTED â†’ ASSESSED â†’ APPROVED/REJECTED â†’ COMPLETED`
   with named requesters, assessors and approvers.

## Security model

- Stateless JWT; roles `ADMIN`, `CURATOR`, `ARCHIVIST`, `RESEARCHER`, `PUBLIC_VISITOR`.
- Method-level authorization on mutations (`@PreAuthorize`).
- Visibility rules combine artifact sensitivity, `publicVisible`, and access policies.
- CORS restricted by configuration; H2 console enabled only for local convenience.
- Audit log records actors, actions, entity references, detail and IP.

## Design decisions

- **Fail open for archives, not for data**: if AI is offline, workflows continue with explicit
  warnings; no artifact data is lost.
- **Content addressing** keeps binaries out of the database and makes checksums authoritative.
- **Visibility at query time** avoids leaking restricted records through search.
- **Advisory AI** is encoded in payloads (`available`, `confidence`, `warnings`,
  `production_validated=false`) rather than hidden in UI copy.
- **Synchronous preservation** is intentional for a reference build; production should use a
  queue/worker for checks, migrations and backups.
