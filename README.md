<div align="center">

<img src="Archive-Mind-AI/assets/branding/logo.svg" alt="ArchiveMind AI" width="120" />

# ARCHIVEMIND <span style="color:#22d3ee">AI</span>

### Futuristic archive intelligence for cultural heritage, documents, and knowledge.

**Digitise · Understand · Preserve · Retrieve · Govern**

[![License: MIT](https://img.shields.io/badge/License-MIT-22d3ee.svg)](Archive-Mind-AI/LICENSE)
[![Java](https://img.shields.io/badge/Java-21-6366f1.svg)](Archive-Mind-AI/backend)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-34d399.svg)](Archive-Mind-AI/backend)
[![React](https://img.shields.io/badge/React-18-22d3ee.svg)](Archive-Mind-AI/frontend)
[![Python](https://img.shields.io/badge/Python-3.11%2B-a855f7.svg)](Archive-Mind-AI/ai-engine)
[![FastAPI](https://img.shields.io/badge/FastAPI-baseline%20engines-34d399.svg)](Archive-Mind-AI/ai-engine)
[![Docker](https://img.shields.io/badge/Docker-compose%20ready-3b82f6.svg)](Archive-Mind-AI/docker-compose.yml)
[![Docs](https://img.shields.io/badge/Docs-16%20guides-8fa3bf.svg)](Archive-Mind-AI/docs/README.md)

[Overview](#overview) · [Screenshots](#screenshots) · [Architecture](#architecture) · [Quick start](#quick-start) · [Documentation](#documentation) · [Testing](#testing) · [Author](#author)

</div>

---

## Overview

**ArchiveMind AI** is a full-stack digital archive platform that treats a heritage collection as a first-class, governed knowledge system. It combines a catalogue of collections and artifacts, content-addressed digital storage, document transcription workspaces, semantic retrieval, preservation health monitoring, restoration approvals, and an auditable access model.

The application lives entirely inside the [`Archive-Mind-AI/`](Archive-Mind-AI/) folder. This root README is the project landing page; the [technical manual](Archive-Mind-AI/README.md) covers installation, configuration, module internals, API reference, and operations.

> **Honesty note.** The repository ships a **baseline AI layer** (384-dimensional hashing embeddings, optional Tesseract OCR, extractive summarisation). It is production-shaped but not production-validated: `production_validated=false` is reported by the API until a real model stack and evaluation suite are installed. AI output is advisory and must be reviewed by qualified staff.

<div align="center">
<img src="Archive-Mind-AI/assets/images/hero-banner.svg" alt="ArchiveMind AI hero banner" width="100%" />
</div>

### Why this exists

- **Fragile collections.** Paper, film, audio, and manuscripts decay. Digitisation without metadata and integrity evidence is not preservation.
- **Fragmented tooling.** Catalogue, storage, OCR, search, and rights live in separate silos. ArchiveMind unifies them behind one governed API.
- **Black-box AI.** Heritage institutions need explainable, reviewable automation — not confident hallucinations. The platform exposes capability and confidence honestly.
- **Accountability.** Every meaningful action is auditable; every stored object is hashed; every AI output is attributable to a versioned engine.

### Core capabilities

| Domain | What is implemented | Status |
|---|---|---|
| **Catalogue** | Collections, artifacts, types, languages, provenance, visibility | ✅ Implemented |
| **Digital storage** | SHA-256 content-addressed object store, assets, preservation copies | ✅ Implemented |
| **Document workspace** | Versions, OCR attempt, reference transcription, summaries, AI note | ✅ Implemented |
| **Search** | Catalogue keyword search + semantic search over indexed records | ✅ Implemented (baseline embeddings) |
| **Preservation** | Disk-health summary, integrity checks, tasks, preservation copies | ✅ Implemented |
| **Restoration** | Requests, approval/rejection workflow, audit trail | ✅ Implemented |
| **Governance** | JWT roles, access policies, audit log, admin user management | ✅ Implemented |
| **AI engine** | FastAPI service, health/capabilities, transcription fallback, embeddings | ✅ Baseline |
| **3D surrogate viewer** | Three.js artifact preview with non-WebGL fallback | ✅ Implemented |
| **Postgres/Redis deployment** | Docker Compose topology authored and statically reviewed | ⚠️ Not executed here (no local Docker daemon) |
| **Real OCR/handwriting/vision models** | Interfaces and fallbacks present | 🔭 Planned / optional |

### Technology

```text
frontend/   React 18 · TypeScript · Vite · React Router · Three.js
backend/    Java 21 · Spring Boot 3 · Spring Security · JPA · H2 (dev) / PostgreSQL
ai-engine/  Python · FastAPI · uvicorn · baseline embeddings · optional Tesseract
database/   Schema overview, entity relationships, migration notes
docs/       16 technical guides + index
scripts/    Service orchestration, health, shutdown
tests/      Backend, AI, frontend, document-processing, security, integration smoke
```

---

## Screenshots

Actual captures from the running application (Playwright, 1440 px viewport). The gallery is generated from the services in this repository, not mockups.

<div align="center">

| Login | Command dashboard |
|---|---|
| ![Login](Archive-Mind-AI/assets/screenshots/01-login.png) | ![Dashboard](Archive-Mind-AI/assets/screenshots/02-dashboard.png) |

| Collections | Collection detail |
|---|---|
| ![Collections](Archive-Mind-AI/assets/screenshots/collections.png) | ![Collection detail](Archive-Mind-AI/assets/screenshots/collections-1.png) |

| Artifact record | Search |
|---|---|
| ![Artifact](Archive-Mind-AI/assets/screenshots/artifacts-1.png) | ![Search](Archive-Mind-AI/assets/screenshots/search.png) |

| Timeline | Preservation |
|---|---|
| ![Timeline](Archive-Mind-AI/assets/screenshots/timeline.png) | ![Preservation](Archive-Mind-AI/assets/screenshots/preservation.png) |

| Restoration | Administration |
|---|---|
| ![Restoration](Archive-Mind-AI/assets/screenshots/restoration.png) | ![Admin](Archive-Mind-AI/assets/screenshots/admin.png) |

</div>

---

## Architecture

ArchiveMind is a three-tier system with a dedicated AI sidecar, a content-addressed storage plane, and a governed API surface.

```mermaid
flowchart LR
  U[Curator / Archivist / Researcher] --> FE[React + Vite SPA]
  FE -->|JWT / REST| BE[Spring Boot API]
  BE -->|JPA| DB[(H2 dev · PostgreSQL prod)]
  BE -->|SHA-256 objects| FS[(Object store ./data/objects)]
  BE -->|baseline AI calls| AI[FastAPI AI engine]
  AI -->|optional| OCR[Tesseract OCR]
  BE -->|cache / sessions| RD[(Redis optional)]
  BE --> AUD[(Audit log)]
  BE --> IDX[(Search index)]
```

<div align="center">
<img src="Archive-Mind-AI/assets/diagrams/system-architecture.svg" alt="System architecture" width="92%" />
</div>

### Document intelligence pipeline

```mermaid
flowchart LR
  A[Upload asset] --> B[SHA-256 hash]
  B --> C[Content-addressed storage]
  C --> D[Artifact + version record]
  D --> E[Indexing]
  D --> F[OCR attempt]
  F --> G[Reference transcription]
  E --> H[Semantic search]
  G --> I[Summary + AI note]
  H --> J[Review & governance]
  I --> J
```

<div align="center">
<img src="Archive-Mind-AI/assets/diagrams/document-pipeline.svg" alt="Document pipeline" width="92%" />
</div>

### Knowledge graph

<div align="center">
<img src="Archive-Mind-AI/assets/diagrams/knowledge-graph.svg" alt="Knowledge graph" width="80%" />
</div>

---

## Quick start

### Prerequisites

- **Java 21** and Maven 3.9+
- **Node.js 18+** (developed on Node 24) and npm
- **Python 3.11+** (developed on 3.12)
- Optional: Docker Desktop for the Compose topology

### 1. Start the AI engine

```powershell
cd Archive-Mind-AI\ai-engine
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
python -m uvicorn app.main:app --host 127.0.0.1 --port 8011
```

### 2. Start the backend

```powershell
cd Archive-Mind-AI\backend
mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=18090 --archivemind.ai.base-url=http://127.0.0.1:8011"
```

Health check: <http://127.0.0.1:18090/api/system/health>

### 3. Start the frontend

```powershell
cd Archive-Mind-AI\frontend
npm install
npm run dev -- --host 127.0.0.1 --port 5173
```

Open <http://127.0.0.1:5173> and sign in with a demo account:

| Role | Username | Password |
|---|---|---|
| Administrator | `admin` | `ChangeMe!123` |
| Curator | `curator` | `Curator!123` |
| Archivist | `archivist` | `Archive!123` |
| Researcher | `researcher` | `Research!123` |
| Public visitor | `public` | `Public!123` |

> Demo credentials are seeded for local evaluation only. Replace them before any shared deployment.

### One-command helpers

```powershell
cd Archive-Mind-AI
.\scripts\start-all.ps1
.\scripts\health.ps1
.\scripts\stop-all.ps1
```

---

## Documentation

The complete technical manual spans **16 guides** with Mermaid diagrams and an explicit implemented/partial/planned classification.

| Guide | Focus |
|---|---|
| [Documentation index](Archive-Mind-AI/docs/README.md) | Map of every document |
| [Project overview](Archive-Mind-AI/docs/PROJECT_OVERVIEW.md) | Vision, scope, personas, risks |
| [System architecture](Archive-Mind-AI/docs/SYSTEM_ARCHITECTURE.md) | Components, data flow, deployment |
| [Technical architecture](Archive-Mind-AI/docs/TECHNICAL_ARCHITECTURE.md) | Modules, patterns, frontend/backend internals |
| [Database design](Archive-Mind-AI/docs/DATABASE_DESIGN.md) | Entities, relationships, repository strategy |
| [API documentation](Archive-Mind-AI/docs/API_DOCUMENTATION.md) | Endpoints, auth, payloads, errors |
| [AI/ML architecture](Archive-Mind-AI/docs/AI_ML_ARCHITECTURE.md) | Baseline engines, honesty contract, roadmap |
| [Document processing](Archive-Mind-AI/docs/DOCUMENT_PROCESSING.md) | Ingest, OCR, transcription, summarisation |
| [Digital archiving](Archive-Mind-AI/docs/DIGITAL_ARCHIVING.md) | Lifecycle, authenticity, preservation copies |
| [Search & retrieval](Archive-Mind-AI/docs/SEARCH_AND_RETRIEVAL.md) | Keyword + semantic retrieval |
| [Knowledge management](Archive-Mind-AI/docs/KNOWLEDGE_MANAGEMENT.md) | Ontology, provenance, graph concepts |
| [Metadata management](Archive-Mind-AI/docs/METADATA_MANAGEMENT.md) | Schemas, controlled vocabularies |
| [Security & privacy](Archive-Mind-AI/docs/SECURITY_AND_PRIVACY.md) | JWT, RBAC, access policies, threats |
| [Storage architecture](Archive-Mind-AI/docs/STORAGE_ARCHITECTURE.md) | Content addressing, durability |
| [Deployment](Archive-Mind-AI/docs/DEPLOYMENT.md) | Local, Compose, production topology |
| [Testing](Archive-Mind-AI/docs/TESTING.md) | Suites, observed results, gaps |
| [Troubleshooting](Archive-Mind-AI/docs/TROUBLESHOOTING.md) | Common failures and fixes |

---

## Testing

Runnable suites live in [`Archive-Mind-AI/tests/`](Archive-Mind-AI/tests/):

```powershell
cd Archive-Mind-AI
.\tests\backend\build.ps1          # Maven package
.\tests\ai\pytest.ps1             # AI engine unit tests
.\tests\frontend\build.ps1        # TypeScript + Vite production build
.\tests\document-processing\ingest_integrity.ps1
.\tests\security\check_no_secrets.ps1
.\tests\integration\smoke.ps1     # live API smoke (services required)
.\tests\run_all.ps1               # orchestrator
```

Observed during development:

- Backend `mvn -DskipTests package` — **passed**, executable jar produced.
- AI engine `pytest` — **18 passed**.
- Frontend `tsc --noEmit && vite build` — **passed**.
- Live smoke — login, collections, artifacts, workspace, transcription, semantic search, integrity, timeline, users, audit, restoration all exercised.
- Preservation summary correctly reports **CRITICAL** when host disk free space is below threshold.

See [Testing](Archive-Mind-AI/docs/TESTING.md) for exact commands, expected output, and known limitations.

---

## Security & privacy

- Stateless **JWT (HS256)** authentication; role-based writes (`ADMIN`, `CURATOR`, `ARCHIVIST`, `RESEARCHER`, `PUBLIC_VISITOR`).
- Public read access limited to visibility-filtered catalogue, search, analytics, timeline, languages, and preservation summary.
- Assets, downloads, and administration require authentication; AI-generated content is labelled advisory.
- Content-addressed storage with SHA-256 integrity checks; preservation copies are stored as independent objects.
- Audit logging for uploads, transcription, integrity checks, preservation copies, restoration decisions, and administration.

Report vulnerabilities according to [`SECURITY.md`](Archive-Mind-AI/SECURITY.md).

---

## Roadmap

- [ ] Production-validated OCR and handwritten-text recognition (with evaluation corpus)
- [ ] Full-text and vector database integration (PostgreSQL `pg_trgm` / `pgvector`)
- [ ] IIIF manifests and image API for interoperable viewers
- [ ] OAI-PMH / Dublin Core export and import
- [ ] Workflow engine for multi-step review and rights clearance
- [ ] Object-lock / immutable retention policies on S3-compatible storage
- [ ] Internationalisation of the interface and metadata labels

---

## Contributing

Contributions are welcome. Read [`CONTRIBUTING.md`](Archive-Mind-AI/CONTRIBUTING.md) and [`SECURITY.md`](Archive-Mind-AI/SECURITY.md) first. Keep AI claims honest, add tests for behaviour changes, and document any schema or API change.

---

## License

Released under the **MIT License** — see [`LICENSE`](Archive-Mind-AI/LICENSE).

```text
Copyright (c) 2026 N J Bala Manikantan
```

---

<div align="center">

**[Enter the technical manual →](Archive-Mind-AI/README.md)**

<sub>ArchiveMind AI · organised as a dedicated project folder · built for memory that outlives us.</sub>

</div>
