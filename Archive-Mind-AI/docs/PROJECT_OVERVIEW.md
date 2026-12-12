# Project Overview

## Vision

ArchiveMind AI is a working reference implementation of an intelligent digital
archive: a platform where cultural-heritage institutions, research groups, and
digital libraries can catalogue artefacts, preserve their digital surrogates,
transcribe and verify their content, connect them through provenance and
acquisition records, and search the resulting knowledge base through both
lexical and semantic retrieval.

The project is intentionally honest about the boundary between a demonstrable
system and a production AI product. Every intelligent capability is implemented
in code, exposed through a documented API, and accompanied by explicit
limitations.

## Problem statement

Digitisation programmes produce large volumes of images, documents, audio, and
video, but the resulting files are frequently disconnected from the descriptive
metadata, rights information, and preservation evidence required for long-term
stewardship. Common failures include:

- catalogues that store files without integrity evidence;
- preservation workflows that are ad hoc and unauditable;
- transcription quality that is neither measured nor verifiable;
- keyword search that cannot answer conceptual questions;
- access rules that are applied to interfaces rather than to data.

ArchiveMind AI addresses these gaps by joining a typed cataloguing model, a
content-addressed store, a preservation and restoration workflow, and an AI
service that reports exactly what it can and cannot do.

## Objectives

1. Model archival entities and their relationships explicitly.
2. Preserve files with stable identifiers and cryptographic integrity checks.
3. Support human-in-the-loop transcription and verification.
4. Provide lexical and semantic retrieval with access-aware filtering.
5. Capture provenance, acquisition, audit, and preservation events.
6. Offer a deployable, container-ready reference stack.
7. Avoid overstating AI capability or fabricating confidence.

## Scope

### Implemented

| Capability | Implementation |
|------------|----------------|
| Collection and artefact cataloguing | Spring Boot services, typed entities, REST CRUD |
| Digital asset upload | Multipart upload, 200 MB cap, extension blocklist, SHA-256 |
| Content-addressed storage | Local filesystem store keyed by hash |
| Integrity verification | On-demand and scheduled-style checks recorded per asset |
| Preservation copies | Independent preserved object plus asset flag |
| Document versions | Version rows per asset with transcript status |
| Transcription | AI engine call or caller-supplied reference text |
| Human correction and verification | OCR correction endpoint and verify endpoint |
| Metadata extraction | AI engine suggestions plus persisted, verifiable fields |
| Provenance and acquisitions | Recorded events with verification status |
| Timeline | Dated artefact range and global timeline |
| Full-text search | Indexed records scored by term overlap |
| Semantic search | Deterministic hashing embeddings and cosine similarity |
| Similar artefacts | Embedding similarity against indexed artefacts |
| Preservation dashboard | Integrity, storage, task, and free-space summary |
| Restoration workflow | Request, assess, approve, reject |
| Access policies | Role and principal-based policy records and checks |
| Audit logging | Actor, action, entity, IP, timestamp |
| Analytics | Counts, distributions, digitisation progress |
| User administration | Seeded users plus admin user creation |
| Responsive web UI | React single-page application |
| 3D artefact preview | Three.js preview for image assets |
| Container deployment | Docker Compose with health checks |
| Automated AI tests | Pytest contract suite |

### Partially implemented

| Capability | Status |
|------------|--------|
| OCR | Works when Tesseract and `pytesseract` are installed; otherwise reported unavailable |
| Handwriting recognition | Requires optional Torch/Transformer models; reported unavailable when absent |
| Language detection | Deterministic heuristic over script ranges and stop words, not a trained detector |
| Summarisation | Extractive sentence selection, not abstractive generation |
| Classification | Keyword and rule scoring with confidence, not a trained classifier |
| Semantic embeddings | Hashed lexical features, not a trained neural encoder |
| Malware scanning | Status field exists; no scanner is bundled |
| Redis caching | Used when reachable, in-memory fallback otherwise |

### Planned

- Trained OCR post-correction and handwriting models.
- Vector database integration for large corpora.
- Background job queue for long-running ingestion.
- Object storage backends such as S3 and Azure Blob.
- IIIF image delivery and presentation manifests.
- OAI-PMH and Dublin Core export.
- Multi-tenant isolation and per-collection retention policies.
- Differential privacy and redaction for sensitive records.

## Implemented capability classification

The table above is the authoritative capability classification. Documentation
elsewhere must not promote a partially implemented or planned capability to
"implemented" without a corresponding code change and test.

## Non-goals

ArchiveMind AI does not authenticate physical objects, does not provide legal
title, and does not replace curatorial judgement. AI output is advisory and
must be reviewed by qualified staff.
