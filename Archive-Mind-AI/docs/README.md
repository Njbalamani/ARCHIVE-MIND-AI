# ArchiveMind AI Documentation

This directory contains the technical documentation for ArchiveMind AI. Each
document reflects the implementation in `backend/`, `ai-engine/`, `frontend/`,
and the deployment assets at the project root. Features that are not present
are labelled **Planned** rather than described as working.

| Document | Purpose |
|----------|---------|
| [PROJECT_OVERVIEW.md](PROJECT_OVERVIEW.md) | Vision, problem, scope, implemented capabilities |
| [SYSTEM_ARCHITECTURE.md](SYSTEM_ARCHITECTURE.md) | Components, boundaries, communication |
| [TECHNICAL_ARCHITECTURE.md](TECHNICAL_ARCHITECTURE.md) | Frontend, backend, AI, data, storage, deploy |
| [DATABASE_DESIGN.md](DATABASE_DESIGN.md) | Entities, fields, relationships, constraints |
| [API_DOCUMENTATION.md](API_DOCUMENTATION.md) | Endpoints, auth, payloads, errors |
| [AI_ML_ARCHITECTURE.md](AI_ML_ARCHITECTURE.md) | Baseline engines, inference, limits |
| [DOCUMENT_PROCESSING.md](DOCUMENT_PROCESSING.md) | Ingest, validation, extraction, transformation |
| [DIGITAL_ARCHIVING.md](DIGITAL_ARCHIVING.md) | Archival workflows and lifecycle |
| [SEARCH_AND_RETRIEVAL.md](SEARCH_AND_RETRIEVAL.md) | Indexing, query, ranking, semantic search |
| [KNOWLEDGE_MANAGEMENT.md](KNOWLEDGE_MANAGEMENT.md) | Collections, provenance, relationships, discovery |
| [METADATA_MANAGEMENT.md](METADATA_MANAGEMENT.md) | Metadata model, extraction, verification |
| [SECURITY_AND_PRIVACY.md](SECURITY_AND_PRIVACY.md) | AuthN, AuthZ, upload safety, secrets |
| [STORAGE_ARCHITECTURE.md](STORAGE_ARCHITECTURE.md) | Object layout, hashing, preservation copies |
| [DEPLOYMENT.md](DEPLOYMENT.md) | Local and container deployment |
| [TESTING.md](TESTING.md) | Test layout, commands, observed results |
| [TROUBLESHOOTING.md](TROUBLESHOOTING.md) | Common failures and fixes |

## Architecture diagrams

All diagrams use Mermaid so they render directly on GitHub. The primary
diagrams live in the topic documents and in
[../assets/diagrams](../assets/diagrams).

## Quick reference

| Service | Port | Runtime |
|---------|------|---------|
| Frontend (dev) | 5173 | Node 20+, Vite |
| Frontend (preview) | 4173 | Vite preview |
| Frontend (container) | 8080 | Nginx |
| Backend | 18090 | Java 21, Spring Boot 3.4 |
| AI engine | 8010 | Python 3.12, FastAPI |
| PostgreSQL | 5432 | postgres:16-alpine |
| Redis | 6379 | redis:7-alpine |
