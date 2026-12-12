# API reference

Base URL: `http://127.0.0.1:18090/api` (proxied as `/api` by the frontend).
Auth: `Authorization: Bearer <jwt>` from `POST /auth/login`.

## Auth

| Method | Path | Access | Purpose |
|--------|------|--------|---------|
| POST | `/auth/login` | public | `{username,password}` → token, role, user |
| GET | `/auth/me` | authenticated | Current user, role, authorities |

## Collections & artifacts

| Method | Path | Access | Purpose |
|--------|------|--------|---------|
| GET | `/collections` | public (filtered) | List collections with artifact counts |
| GET | `/collections/{id}` | public (filtered) | Collection detail |
| GET | `/collections/{id}/artifacts` | public (filtered) | Visible artifacts |
| POST/PUT | `/collections(/{id})` | ADMIN, CURATOR, ARCHIVIST | Create/update |
| DELETE | `/collections/{id}` | ADMIN, CURATOR | Delete |
| GET | `/artifacts?collectionId&type&language&q&page&size` | public (filtered) | Paged search |
| GET | `/artifacts/{id}` | public (filtered) | Artifact detail |
| GET | `/artifacts/{id}/assets` | public (filtered) | Surrogates |
| POST/PUT | `/artifacts(/{id})` | ADMIN, CURATOR, ARCHIVIST | Create/update |
| DELETE | `/artifacts/{id}` | ADMIN, CURATOR | Delete when asset-free |
| GET | `/artifacts/{id}/provenance` · `/acquisitions` · `/timeline` | public (filtered) | History |
| POST | `/artifacts/{id}/provenance` · `/acquisitions` | ADMIN, CURATOR, ARCHIVIST | Add records |
| POST | `/provenance/{recordId}/verify` | ADMIN, CURATOR, ARCHIVIST | Verify record |

## Digital assets & transcription

| Method | Path | Access | Purpose |
|--------|------|--------|---------|
| POST | `/artifacts/{id}/assets` | ADMIN, CURATOR, ARCHIVIST | Multipart upload (`file`, `kind`) |
| GET | `/assets/{id}` | filtered | Asset metadata |
| GET | `/assets/{id}/download` | authenticated | Stream object (audited) |
| POST | `/assets/{id}/transcribe?language&groundTruth` | ADMIN, CURATOR, ARCHIVIST, RESEARCHER | AI OCR / reference transcription |
| POST | `/assets/{id}/handwriting` | same | Handwriting engine status/result |
| POST | `/assets/{id}/summarize` | authenticated | Extractive summary |
| POST | `/assets/{id}/verify` | ADMIN, CURATOR, ARCHIVIST | Mark transcript human-verified |
| GET | `/assets/{id}/workspace` | authenticated | Asset + versions + OCR + metadata + AI health |
| GET | `/assets/{id}/ocr` | authenticated | Latest OCR |
| POST | `/ocr/{id}/correct` | ADMIN, CURATOR, ARCHIVIST, RESEARCHER | Save human correction |

## Search

| Method | Path | Access | Purpose |
|--------|------|--------|---------|
| GET | `/search?q&mode=fulltext|semantic` | public (filtered) | Retrieve results |
| GET | `/search/similar/{artifactId}` | public (filtered) | Similar artifacts |
| POST | `/search/reindex` | ADMIN, CURATOR, ARCHIVIST | Rebuild artifact index |

Semantic responses include `engine`, `modelVersion`, `considered`, `results[]` (`score`),
and a `warning` when falling back to full-text.

## Preservation & restoration

| Method | Path | Access | Purpose |
|--------|------|--------|---------|
| GET | `/preservation/summary` | public | Health, checks, storage, recent checks |
| GET | `/preservation/tasks` | authenticated | Task list |
| POST | `/preservation/tasks` | ADMIN, CURATOR, ARCHIVIST | Create task |
| PATCH | `/preservation/tasks/{id}/status?status=` | ADMIN, CURATOR, ARCHIVIST | Update status |
| POST | `/preservation/check/{assetId}` | ADMIN, CURATOR, ARCHIVIST | Integrity check |
| POST | `/assets/{id}/preservation-copy` | ADMIN, CURATOR, ARCHIVIST | Create preservation copy |
| GET | `/restoration` | authenticated | Register |
| POST | `/restoration` | ADMIN, CURATOR, ARCHIVIST, RESEARCHER | Request |
| POST | `/restoration/{id}/assess` | ADMIN, CURATOR, ARCHIVIST | `{qualityScore,notes}` |
| POST | `/restoration/{id}/approve?afterAssetId=` | ADMIN, CURATOR | Approve |
| POST | `/restoration/{id}/reject` | ADMIN, CURATOR | `{reason}` |

## Analytics, admin, system

| Method | Path | Access | Purpose |
|--------|------|--------|---------|
| GET | `/analytics/overview` · `/languages` · `/periods` · `/preservation` · `/progress` | public | Dashboards |
| GET | `/analytics/access` | authenticated | Access activity |
| GET | `/timeline` | public (filtered) | Global historical timeline |
| GET | `/languages` | public | Language catalogue |
| GET | `/system/health` · `/system/info` · `/system/ai-health` | public | Service health |
| GET/POST | `/admin/users` | ADMIN | Accounts |
| GET | `/admin/audit?page&size` | ADMIN | Audit page |
| GET/POST | `/admin/access-policies` | ADMIN, CURATOR, ARCHIVIST | Policies |

Errors are JSON `{status, error, path, timestamp}` where applicable. `401` = missing/expired
token; `403` = role or visibility denied; `409` = duplicate accession/code or protected delete.
