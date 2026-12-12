<div align="center">

<img src="assets/branding/logo.svg" alt="ArchiveMind AI" width="96" />

# ARCHIVEMIND <span>AI</span> — Technical Manual

**A governed, content-addressed digital archive with baseline document intelligence.**

[![MIT](https://img.shields.io/badge/License-MIT-22d3ee.svg)](LICENSE)
[![Backend](https://img.shields.io/badge/Spring%20Boot-3.x-34d399.svg)](backend)
[![Frontend](https://img.shields.io/badge/React%2018%20%2B%20Vite-22d3ee.svg)](frontend)
[![AI](https://img.shields.io/badge/FastAPI-baseline-a855f7.svg)](ai-engine)
[![Docs](https://img.shields.io/badge/Docs-16%20guides-8fa3bf.svg)](docs/README.md)

</div>

---

## 1. Purpose and scope

ArchiveMind AI is a digital archive platform. It manages:

- **collections** and **artifacts** (catalogue records),
- **digital assets** stored by SHA-256 content address,
- **document versions** and a transcription/OCR workspace,
- a **search index** supporting keyword and baseline semantic retrieval,
- **preservation** health, integrity checks, tasks, and copies,
- **restoration** requests with an approval workflow,
- **users, access policies, and an audit log**.

This manual documents the system as it exists in this repository. Features that are partial or planned are labelled explicitly. The AI layer is a **baseline**, not a production model stack.

> **AI honesty contract.** The API reports `production_validated=false` and lists capability flags. OCR is available only when Tesseract + pytesseract are installed; otherwise the workspace records an unavailable attempt and expects a human transcription. Summaries are extractive. Nothing in the system asserts authenticity of a document; authenticity claims require human provenance review.

---

## 2. Repository layout

```text
Archive-Mind-AI/
├── backend/                 Spring Boot API (Java 21)
│   ├── src/main/java/com/archivemind/
│   │   ├── domain/          JPA entities
│   │   ├── repo/            Spring Data repositories
│   │   ├── service/         Business logic
│   │   ├── web/             REST controllers, security, auth
│   │   └── ...             config, seed, AI client, storage
│   ├── src/main/resources/  application.yml, prompts
│   ├── Dockerfile
│   └── pom.xml
├── frontend/                React 18 + TypeScript + Vite SPA
│   ├── src/
│   │   ├── api/             typed REST client
│   │   ├── auth/            JWT session context
│   │   ├── components/      UI kit, Three.js viewer
│   │   ├── pages/           route screens
│   │   ├── types.ts
│   │   └── styles.css
│   ├── Dockerfile, nginx.conf
│   └── package.json
├── ai-engine/               FastAPI baseline AI service
│   ├── app/                 main, schemas, engines, config
│   ├── tests/               pytest suite (18 tests)
│   ├── Dockerfile
│   └── requirements.txt
├── database/                schema overview + SQL reference
├── document-processing/     pipeline design notes
├── search-engine/           retrieval design notes
├── storage/                 object-store design notes
├── integrations/            external-system roadmap
├── docs/                    16 technical guides + index
├── assets/
│   ├── branding/            logo, social preview
│   ├── images/              hero banner, AI core art
│   ├── diagrams/            architecture SVGs
│   └── screenshots/         live application captures
├── scripts/                 start-all, stop-all, health
├── tests/                   runnable verification suites
├── docker-compose.yml
├── .env.example
├── SECURITY.md
├── CONTRIBUTING.md
├── CHANGELOG.md
└── LICENSE
```

The landing page lives one level up at the repository root; this folder is the complete application.

---

## 3. Architecture

### 3.1 Runtime topology

```mermaid
flowchart LR
  Browser[React SPA] -->|REST + JWT| API[Spring Boot :18090]
  API -->|JPA| DB[(H2 dev / PostgreSQL prod)]
  API -->|read/write| Store[(./data/objects)]
  API -->|HTTP| AI[FastAPI :8011]
  AI -.->|optional| Tess[Tesseract]
  API -->|cache| Redis[(Redis optional)]
```

| Component | Port (local) | Responsibility |
|---|---|---|
| Frontend dev server | `5173` | SPA, proxies `/api` to backend |
| Frontend preview | `4173` | static build (no API proxy) |
| Backend | `18090` | REST API, auth, business logic, storage |
| AI engine | `8011` (default compose `8010`) | capabilities, OCR attempt, transcription, summarisation, embeddings |
| PostgreSQL (compose) | `5432` | production database |
| Redis (compose) | `6379` | optional cache |

### 3.2 Request lifecycle (authenticated write)

```mermaid
sequenceDiagram
  participant U as User
  participant FE as React SPA
  participant BE as Spring Boot
  participant AI as AI Engine
  participant FS as Object Store
  U->>FE: Submit action
  FE->>BE: POST /api/... (Bearer JWT)
  BE->>BE: Validate JWT + @PreAuthorize
  BE->>FS: Persist object (SHA-256 key)
  BE->>AI: Optional transcription/summary
  AI-->>BE: Result + engine metadata
  BE->>BE: Update index, write audit log
  BE-->>FE: JSON response
  FE-->>U: Updated UI
```

### 3.3 Data flow for ingestion

1. Asset uploaded to an artifact.
2. Bytes hashed with SHA-256; stored under `data/objects/<prefix>/<hash>`.
3. `DigitalAsset` row records original name, kind, media type, size, checksum, storage key.
4. Object is indexed for search.
5. A document version can be created; OCR/transcription enriches the version and index.
6. Integrity checks re-hash content; preservation copies create independent objects.

---

## 4. Prerequisites

| Tool | Version | Notes |
|---|---|---|
| Java | 21 | Backend |
| Maven | 3.9+ | Or use the bundled Maven wrapper path |
| Node.js | 18+ (24 tested) | Frontend |
| Python | 3.11+ (3.12 tested) | AI engine |
| Docker | Optional | Compose topology; not exercised in this environment |

Windows PowerShell is the primary shell in this repository's scripts.

---

## 5. Configuration

Copy `.env.example` and adjust. Backend properties use the `archivemind.*` prefix; environment variables follow Spring relaxed binding.

| Variable | Default | Purpose |
|---|---|---|
| `SERVER_PORT` | `18090` | Backend port |
| `ARCHIVEMIND_AI_BASE_URL` | `http://127.0.0.1:8011` | AI engine URL |
| `ARCHIVEMIND_STORAGE_ROOT` | `./data/objects` | Object store root |
| `ARCHIVEMIND_JWT_SECRET` | dev secret | **Override in production** |
| `ARCHIVEMIND_JWT_TTL_MINUTES` | `720` | Token lifetime |
| `SPRING_DATASOURCE_URL` | H2 file | JDBC URL (PostgreSQL in prod) |
| `SPRING_DATASOURCE_USERNAME` / `PASSWORD` | — | Database credentials |
| `ARCHIVEMIND_AI_TIMEOUT_MS` | `30000` | AI call timeout |
| `ARCHIVEMIND_PUBLIC_VISIBILITY` | `true` | Enable visibility-filtered public GETs |

AI engine variables:

| Variable | Default | Purpose |
|---|---|---|
| `AI_ENGINE_HOST` / `PORT` | `127.0.0.1` / `8010` | Bind address |
| `AI_ENGINE_EMBEDDING_DIM` | `384` | Hashing embedding size |
| `AI_ENGINE_MAX_INPUT_CHARS` | size guard | Summarisation limit |

> Never commit real secrets. `.env` is ignored. CI should inject configuration through the platform's secret manager.

---

## 6. Local development

### 6.1 AI engine

```powershell
cd ai-engine
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
python -m uvicorn app.main:app --host 127.0.0.1 --port 8011
```

Optional OCR:

```powershell
pip install pytesseract pillow
# plus a system Tesseract installation on PATH
```

Health: `GET http://127.0.0.1:8011/health`

### 6.2 Backend

```powershell
cd backend
mvn -DskipTests package
java -jar target\archivemind-backend-1.0.0.jar `
  --server.port=18090 `
  --archivemind.ai.base-url=http://127.0.0.1:8011
```

Or during development:

```powershell
mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=18090 --archivemind.ai.base-url=http://127.0.0.1:8011"
```

Health: `GET http://127.0.0.1:18090/api/system/health`

The H2 dev database and object store are created under `backend/data/`. Seeded demo content includes 6 collections, 14 artifacts, 5 users, and supporting assets/versions.

### 6.3 Frontend

```powershell
cd frontend
npm install
npm run dev -- --host 127.0.0.1 --port 5173
```

The Vite dev server proxies `/api` to `http://127.0.0.1:18090` (see `vite.config.ts`). The production preview server does **not** proxy — serve the build behind a reverse proxy or the Compose nginx service.

Build:

```powershell
npm run build     # tsc --noEmit && vite build → dist/
npm run preview
```

### 6.4 Orchestration helpers

```powershell
cd ..
.\scripts\start-all.ps1
.\scripts\health.ps1
.\scripts\stop-all.ps1
```

The scripts assume `mvn` is on `PATH`; if not, point them at your Maven executable or build the jar first.

---

## 7. Demo accounts and roles

| Role | Username | Password | Typical use |
|---|---|---|---|
| `ADMIN` | `admin` | `ChangeMe!123` | Users, audit, policies, every write |
| `CURATOR` | `curator` | `Curator!123` | Catalogue and collection curation |
| `ARCHIVIST` | `archivist` | `Archive!123` | Ingest, transcription, preservation |
| `RESEARCHER` | `researcher` | `Research!123` | Read, search, annotate |
| `PUBLIC_VISITOR` | `public` | `Public!123` | Visibility-filtered public views |

Seeded credentials exist for local evaluation only. Rotate them for any shared environment. Passwords are hashed with BCrypt in the backend.

### Authorisation model

- **Authentication** — stateless JWT (HS256), `Authorization: Bearer <token>`.
- **Public GETs** — catalogue, search, analytics, timeline, languages, preservation summary, system health/info, AI health. Only items with public visibility are exposed.
- **Authenticated** — assets, downloads, workspace mutations, integrity checks, preservation copies, restoration, administration.
- **Method security** — `@PreAuthorize` guards writes by role and access policies.
- **Access policies** — explicit per-artifact/collection grants layered over role defaults.

---

## 8. API overview

Base path: `/api`. Full schemas and error semantics are in [`docs/API_DOCUMENTATION.md`](docs/API_DOCUMENTATION.md).

| Area | Representative endpoints |
|---|---|
| Auth | `POST /api/auth/login`, `GET /api/auth/me` |
| System | `GET /api/system/health`, `/info`, `/ai-health` |
| Collections | `GET/POST /api/collections`, `GET/PUT/DELETE /api/collections/{id}` |
| Artifacts | `GET/POST /api/artifacts`, `GET/PUT/DELETE /api/artifacts/{id}` |
| Assets | `GET/POST /api/artifacts/{id}/assets`, `GET /api/assets/{id}/content`, `POST /api/assets/{id}/integrity` |
| Workspace | `GET /api/artifacts/{id}/workspace`, `POST /versions`, `POST /transcribe`, `POST /summarise` |
| Search | `GET /api/search?q=...&semantic=true` |
| Timeline | `GET /api/timeline` |
| Analytics | `GET /api/analytics/overview`, `/progress`, `/languages`, `/preservation` |
| Preservation | `GET /api/preservation/summary`, `/tasks`, `POST /api/assets/{id}/preservation-copy` |
| Restoration | `GET/POST /api/restoration`, `POST /api/restoration/{id}/approve|reject` |
| Admin | `GET /api/admin/users`, `POST /api/admin/users`, `GET /api/admin/audit`, `/access-policies` |

Audit note: `/api/admin/audit` is paged; the frontend client normalises both a page envelope and a bare array.

### Example

```powershell
$login = Invoke-RestMethod -Method Post http://127.0.0.1:18090/api/auth/login `
  -ContentType 'application/json' `
  -Body '{"username":"admin","password":"ChangeMe!123"}'

$headers = @{ Authorization = "Bearer $($login.token)" }
Invoke-RestMethod http://127.0.0.1:18090/api/collections -Headers $headers
```

---

## 9. Data model

```mermaid
erDiagram
  COLLECTION ||--o{ ARTIFACT : contains
  ARTIFACT ||--o{ DIGITAL_ASSET : has
  ARTIFACT ||--o{ DOCUMENT_VERSION : versions
  DIGITAL_ASSET ||--o{ INTEGRITY_CHECK : verified_by
  ARTIFACT ||--o{ PROVENANCE_RECORD : provenance
  ARTIFACT ||--o{ SEARCH_INDEX : indexed_as
  ARTIFACT ||--o{ RESTORATION_TASK : restoration
  ARTIFACT ||--o{ ACCESS_POLICY : governed_by
  USER ||--o{ AUDIT_LOG : acts_in
```

Core entities:

| Entity | Key fields |
|---|---|
| `Collection` | title, description, period, visibility, timestamps |
| `Artifact` | title, type, language, period start/end, accession number, public visibility, collection FK |
| `DigitalAsset` | original name, kind, media type, size, SHA-256 checksum, storage key, artifact FK |
| `DocumentVersion` | version number, transcript, OCR status, engine metadata, artifact FK |
| `IntegrityCheck` | passed, expected/actual hash, timestamp |
| `ProvenanceRecord` | source, acquisition, notes |
| `PreservationTask` | status, priority, due date |
| `RestorationTask` | status, reason, decision, approver |
| `AccessPolicy` | principal type/name, collection/artifact, permission |
| `AuditLog` | actor, action, entity, detail, IP, timestamp |
| `SearchIndexRecord` | title, body (bounded text), language, artifact FK |

H2 is used for local development; the schema is JPA-managed. A PostgreSQL profile is supplied for Compose. See [`docs/DATABASE_DESIGN.md`](docs/DATABASE_DESIGN.md) and [`database/schema-overview.sql`](database/schema-overview.sql).

---

## 10. Storage and preservation

- **Content addressing** — the object key is derived from the SHA-256 of the bytes, so identical content deduplicates naturally.
- **Integrity** — checks re-hash stored bytes and persist a pass/fail record.
- **Preservation copies** — a copy is written as its own object (independent lifecycle), with an audit event.
- **Health** — preservation summary reports free-space ratio; below 5% free the status is `CRITICAL`.
- **Durability** — the local filesystem store is suitable for development. Production should use versioned, replicated object storage with retention/object-lock.

See [`docs/STORAGE_ARCHITECTURE.md`](docs/STORAGE_ARCHITECTURE.md).

---

## 11. AI engine

The AI engine is a FastAPI service exposing health, capability discovery, transcription, summarisation, and embeddings.

| Endpoint | Purpose |
|---|---|
| `GET /health` | Liveness + engine metadata |
| `GET /capabilities` | Feature flags and `production_validated` |
| `POST /transcribe` | OCR attempt (if Tesseract present) with honest fallback |
| `POST /summarise` | Extractive summary with engine identifier |
| `POST /embed` / `POST /embed/batch` | 384-dim hashing embeddings |
| `POST /similarity` | Cosine similarity helper |

Baseline characteristics:

- **Embeddings** — deterministic hashing vectoriser (384 dimensions). Useful for semantic demos, not a learned language model.
- **Transcription** — Tesseract when installed; otherwise returns an unavailable result and the workspace records a `reference-transcription` version supplied by staff.
- **Summarisation** — extractive sentence selection with size limits.
- **No authenticity claims** — the engine never asserts a document is genuine.

See [`docs/AI_ML_ARCHITECTURE.md`](docs/AI_ML_ARCHITECTURE.md) and [`docs/DOCUMENT_PROCESSING.md`](docs/DOCUMENT_PROCESSING.md).

---

## 12. Frontend

- React 18 + TypeScript, React Router, Vite.
- JWT session in `AuthContext`; typed client in `src/api/client.ts`.
- Routes: dashboard, collections, collection detail, artifact detail, document workspace, search, timeline, preservation, restoration, administration.
- Three.js artifact surrogate viewer with a non-WebGL fallback.
- Design system: midnight background, cyan/violet accents, responsive sidebar, accessible tables and forms.
- Production build is code-split by route where practical; the Three.js bundle is the largest chunk.

```powershell
npm run build
```

---

## 13. Testing

| Suite | Command | What it proves |
|---|---|---|
| Backend build | `.\tests\backend\build.ps1` | Maven compiles and packages |
| AI unit | `.\tests\ai\pytest.ps1` | Engines behave as specified |
| Frontend build | `.\tests\frontend\build.ps1` | TypeScript + Vite production build |
| Document ingest | `.\tests\document-processing\ingest_integrity.ps1` | Upload → hash → integrity |
| Security scan | `.\tests\security\check_no_secrets.ps1` | No obvious committed secrets |
| Live smoke | `.\tests\integration\smoke.ps1` | End-to-end API behaviour |
| All | `.\tests\run_all.ps1` | Orchestrates the suites |

Observed results in this repository:

- Backend package — **passed**.
- AI pytest — **18 passed**.
- Frontend build — **passed** (`dist/` produced).
- Live smoke — login, collections, artifacts, workspace, reference transcription, semantic search, integrity, timeline, users, audit, restoration exercised successfully.
- Preservation — `CRITICAL` when the host disk is below the free-space threshold (environmental, not a defect).

The integration smoke test requires the backend (and ideally the AI engine) to be running. The frontend preview server does not proxy `/api`; use `npm run dev` or a reverse proxy for browser-based checks.

---

## 14. Docker Compose

`docker-compose.yml` defines PostgreSQL, Redis, the AI engine, the backend, and an nginx-served frontend.

```powershell
docker compose up --build
```

> The Compose topology is authored and statically reviewed but was **not executed** in this environment because no Docker daemon was available. Treat container validation as pending until run on a Docker-capable host.

See [`docs/DEPLOYMENT.md`](docs/DEPLOYMENT.md).

---

## 15. Operations

| Task | Command / location |
|---|---|
| Health | `GET /api/system/health`, `/api/system/ai-health` |
| Start all | `.\scripts\start-all.ps1` |
| Stop all | `.\scripts\stop-all.ps1` |
| Health report | `.\scripts\health.ps1` |
| Logs | `$env:TEMP\am-*.log` when started via scripts/processes |
| Data | `backend/data/` (H2 + objects) |
| Reset local data | stop services, remove `backend/data/`, restart |

Before deploying:

1. Set a strong `ARCHIVEMIND_JWT_SECRET`.
2. Switch to PostgreSQL with managed backups.
3. Move the object store to versioned, replicated storage.
4. Replace seeded users and passwords.
5. Terminate TLS at a reverse proxy; restrict admin routes.
6. Configure log retention and audit export.

See [`docs/SECURITY_AND_PRIVACY.md`](docs/SECURITY_AND_PRIVACY.md) and [`SECURITY.md`](SECURITY.md).

---

## 16. Troubleshooting

| Symptom | Likely cause | Fix |
|---|---|---|
| Frontend loads but API calls 404 | Using `npm run preview` (no proxy) | Use `npm run dev` or a reverse proxy |
| Login fails with valid credentials | Backend not running / wrong port | Check `GET /api/system/health` |
| Dashboard blank after login | Older build; audit response shape | Rebuild frontend; audit is paged and normalised |
| AI health `down` | AI engine not on configured URL | Start uvicorn; check `ARCHIVEMIND_AI_BASE_URL` |
| Transcription unavailable | Tesseract/pytesseract absent | Install both, or use reference transcription |
| Preservation `CRITICAL` | Host disk below 5% free | Free space; status is environmental |
| `mvn` not found | Maven not on PATH | Use full path or build jar first |
| Port 8010 in use | Another service | Run AI on 8011 and point backend at it |

More in [`docs/TROUBLESHOOTING.md`](docs/TROUBLESHOOTING.md).

---

## 17. Documentation map

| Document | Contents |
|---|---|
| [`docs/README.md`](docs/README.md) | Index and reading order |
| [`docs/PROJECT_OVERVIEW.md`](docs/PROJECT_OVERVIEW.md) | Vision, personas, scope, risks |
| [`docs/SYSTEM_ARCHITECTURE.md`](docs/SYSTEM_ARCHITECTURE.md) | Components and deployment |
| [`docs/TECHNICAL_ARCHITECTURE.md`](docs/TECHNICAL_ARCHITECTURE.md) | Code-level design |
| [`docs/DATABASE_DESIGN.md`](docs/DATABASE_DESIGN.md) | Entities and relationships |
| [`docs/API_DOCUMENTATION.md`](docs/API_DOCUMENTATION.md) | Endpoints and payloads |
| [`docs/AI_ML_ARCHITECTURE.md`](docs/AI_ML_ARCHITECTURE.md) | Baseline AI and honesty |
| [`docs/DOCUMENT_PROCESSING.md`](docs/DOCUMENT_PROCESSING.md) | Ingest and transcription |
| [`docs/DIGITAL_ARCHIVING.md`](docs/DIGITAL_ARCHIVING.md) | Lifecycle and authenticity |
| [`docs/SEARCH_AND_RETRIEVAL.md`](docs/SEARCH_AND_RETRIEVAL.md) | Keyword and semantic search |
| [`docs/KNOWLEDGE_MANAGEMENT.md`](docs/KNOWLEDGE_MANAGEMENT.md) | Ontology and provenance |
| [`docs/METADATA_MANAGEMENT.md`](docs/METADATA_MANAGEMENT.md) | Schemas and vocabularies |
| [`docs/SECURITY_AND_PRIVACY.md`](docs/SECURITY_AND_PRIVACY.md) | Auth, RBAC, threats |
| [`docs/STORAGE_ARCHITECTURE.md`](docs/STORAGE_ARCHITECTURE.md) | Content addressing |
| [`docs/DEPLOYMENT.md`](docs/DEPLOYMENT.md) | Local and production |
| [`docs/TESTING.md`](docs/TESTING.md) | Suites and observed results |
| [`docs/TROUBLESHOOTING.md`](docs/TROUBLESHOOTING.md) | Failure modes |

Additional module notes: [`database/`](database/), [`document-processing/`](document-processing/), [`search-engine/`](search-engine/), [`storage/`](storage/), [`integrations/`](integrations/).

---

## 18. Roadmap and known limitations

| Item | State |
|---|---|
| Learned OCR / HTR models | Not included; Tesseract optional |
| Vector database / ANN index | Not included; in-process hashing embeddings |
| IIIF image API and manifests | Planned |
| OAI-PMH / Dublin Core import/export | Planned |
| Immutable object retention | Planned (depends on storage backend) |
| Compose runtime validation | Pending Docker-capable host |
| Full internationalisation | Planned |

Known limitations are documented rather than hidden. The system is designed so that stronger models and storage can be added behind existing interfaces without changing the domain model.

---

## 19. Contributing and licence

Read [`CONTRIBUTING.md`](CONTRIBUTING.md) and [`SECURITY.md`](SECURITY.md). Keep AI claims honest, add tests for behaviour changes, and document schema/API changes.

**MIT License** — [`LICENSE`](LICENSE)

```text
Copyright (c) 2026 N J Bala Manikantan
```

---

<div align="center">

**[← Back to the landing page](../README.md)**

<sub>ArchiveMind AI · memory, preserved and governed.</sub>

</div>
