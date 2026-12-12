# Changelog

All notable changes to ArchiveMind AI are documented here.

## [1.0.0] - 2026-12-12

### Added

- Spring Boot 3.4.5 backend with JWT authentication, role-based authorization,
  artifact and collection cataloguing, provenance, acquisitions, document
  workspaces, OCR correction, transcription verification, integrity checks,
  preservation tasks, restoration workflow, audit logs, analytics, full-text
  search, semantic search, and timeline endpoints.
- FastAPI AI engine with language detection, classification, metadata
  suggestion, extractive summarization, deterministic 384-dimension hashing
  embeddings, cosine similarity, optional Tesseract OCR, and optional
  handwriting recognition with truthful capability reporting.
- React 18 + TypeScript frontend with dashboard, collections, artifact detail,
  document workspace, search, timeline, preservation, restoration, and admin
  views, including responsive layout and an interactive 3D artifact preview.
- H2 file database for local development and PostgreSQL 16 for container
  deployment; optional Redis cache with in-memory fallback.
- Content-addressed object storage under `./data/objects`, SHA-256 integrity
  checks, preservation copies, and authenticated downloads.
- Demo data seeder with six collections, fourteen artifacts, sample assets,
  provenance, acquisitions, preservation tasks, restoration requests, users,
  and access policies.
- Docker Compose stack for PostgreSQL, Redis, AI engine, backend, and Nginx
  frontend, plus per-service Dockerfiles and health checks.
- Documentation set covering architecture, data model, API, AI, document
  processing, digital archiving, search, metadata, security, storage,
  deployment, testing, and troubleshooting.

### Fixed during validation

- Replaced a `@Lob` search body mapping that broke `lower(body)` queries on
  H2 with a bounded `VARCHAR`.
- Added entity graphs for artifact collection loading to remove lazy-loading
  serialization failures on list and timeline endpoints.
- Permitted unauthenticated health and system-info reads for orchestrators.
- Corrected the frontend API client type-only imports and proxy target.

### Known limitations

- AI engines are deterministic baselines and are not production-validated.
- OCR requires the Tesseract binary and `pytesseract`; handwriting requires
  optional Torch-based models. Neither ships in the base image beyond
  Tesseract in the AI container.
- The Docker stack was authored and statically validated but not executed in
  the original build environment because no Docker daemon was available.
- Preservation status reports `CRITICAL` when host free space is below 5%,
  which is expected on constrained disks.
