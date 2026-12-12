# API Documentation

Base URL in local development: `http://127.0.0.1:18090`. All responses are
JSON unless a binary download is requested. Authenticated calls require
`Authorization: Bearer <jwt>`.

## Authentication

### `POST /api/auth/login`

```json
{ "username": "admin", "password": "ChangeMe!123" }
```

Response:

```json
{
  "token": "<jwt>",
  "tokenType": "Bearer",
  "role": "ADMIN",
  "user": { "id": 1, "username": "admin", "role": "ADMIN" }
}
```

### `GET /api/auth/me`

Returns the current principal, role, and authorities.

## System

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/system/health` | Public | Service status, AI health, cache backend |
| GET | `/api/system/ai-health` | Public | AI engine capabilities and warnings |
| GET | `/api/system/info` | Public | Name, version, Java, profile |
| GET | `/api/languages` | Public | Language reference list |

## Collections

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/collections` | Public (filtered) | Visible collections with artifact counts |
| GET | `/api/collections/{id}` | Public (filtered) | Collection detail |
| GET | `/api/collections/{id}/artifacts` | Public (filtered) | Artefacts in a collection |
| POST | `/api/collections` | ADMIN, CURATOR, ARCHIVIST | Create |
| PUT | `/api/collections/{id}` | ADMIN, CURATOR, ARCHIVIST | Update |
| DELETE | `/api/collections/{id}` | ADMIN, CURATOR | Delete |

## Artefacts

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/artifacts` | Public (filtered) | Paged catalogue; filters `collectionId`, `type`, `language`, `q`, `page`, `size` |
| GET | `/api/artifacts/{id}` | Public (filtered) | Artefact detail |
| GET | `/api/artifacts/{id}/assets` | Public (filtered) | Asset metadata |
| POST | `/api/artifacts?collectionId={id}` | ADMIN, CURATOR, ARCHIVIST | Create |
| PUT | `/api/artifacts/{id}?collectionId={id}` | ADMIN, CURATOR, ARCHIVIST | Update |
| DELETE | `/api/artifacts/{id}` | ADMIN, CURATOR | Delete |

Paged response shape:

```json
{
  "content": [ ... ],
  "page": 0,
  "size": 20,
  "totalElements": 14,
  "totalPages": 1
}
```

## Assets and downloads

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/artifacts/{artifactId}/assets` | ADMIN, CURATOR, ARCHIVIST | Multipart upload (`file`, optional `kind`, `notes`) |
| GET | `/api/assets/{id}` | Authenticated | Asset metadata |
| GET | `/api/assets/{id}/download` | Authenticated | Stream bytes with `Content-Disposition` |
| POST | `/api/assets/{id}/integrity-check` | ADMIN, CURATOR, ARCHIVIST | Recompute SHA-256 |
| POST | `/api/assets/{id}/preservation-copy` | ADMIN, CURATOR, ARCHIVIST | Create preserved copy |

Upload rules: maximum 200 MB, blocked executable and script extensions,
content hash computed on write, `kind` inferred from MIME when omitted.

## Document workspace and AI

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/assets/{assetId}/workspace` | Authenticated (visible) | Asset, artefact, versions, latest OCR, metadata, AI health |
| GET | `/api/assets/{assetId}/ocr` | Authenticated (visible) | Latest OCR result |
| POST | `/api/assets/{assetId}/transcribe?language=&groundTruth=` | ADMIN, CURATOR, ARCHIVIST, RESEARCHER | Run OCR or store reference text |
| POST | `/api/assets/{assetId}/handwriting` | ADMIN, CURATOR, ARCHIVIST, RESEARCHER | Optional handwriting engine |
| POST | `/api/assets/{assetId}/verify` | ADMIN, CURATOR, ARCHIVIST | Mark transcript verified |
| POST | `/api/assets/{assetId}/summarize` | Authenticated (visible) | Extractive summary of latest transcript |
| POST | `/api/ocr/{ocrId}/correct` | ADMIN, CURATOR, ARCHIVIST, RESEARCHER | Apply human correction |

## Provenance, acquisitions, timeline

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/artifacts/{id}/provenance` | Public (filtered) | Provenance records |
| POST | `/api/artifacts/{id}/provenance` | ADMIN, CURATOR, ARCHIVIST | Add record |
| POST | `/api/provenance/{recordId}/verify` | ADMIN, CURATOR, ARCHIVIST | Mark verified |
| GET | `/api/artifacts/{id}/acquisitions` | Public (filtered) | Acquisition records |
| POST | `/api/artifacts/{id}/acquisitions` | ADMIN, CURATOR, ARCHIVIST | Add record |
| GET | `/api/artifacts/{id}/timeline` | Public (filtered) | Artefact timeline view |
| GET | `/api/timeline` | Public (filtered) | Global dated timeline |

## Search

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/search?q=&mode=fulltext` | Public (filtered) | Lexical search |
| GET | `/api/search?q=&mode=semantic` | Public (filtered) | Embedding search |
| GET | `/api/search/similar/{artifactId}` | Public (filtered) | Similar artefacts |
| POST | `/api/search/reindex` | ADMIN, CURATOR, ARCHIVIST | Rebuild index |

## Preservation and restoration

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/preservation/summary` | Public | Health, integrity, storage, tasks |
| GET | `/api/preservation/tasks` | Public | Task list |
| POST | `/api/preservation/tasks` | ADMIN, CURATOR, ARCHIVIST | Create task |
| PATCH | `/api/preservation/tasks/{id}/status?status=` | ADMIN, CURATOR, ARCHIVIST | Update status |
| POST | `/api/preservation/check/{assetId}` | ADMIN, CURATOR, ARCHIVIST | Integrity check |
| GET | `/api/restoration` | Public | Restoration list |
| POST | `/api/restoration` | ADMIN, CURATOR, ARCHIVIST, RESEARCHER | Request restoration |
| POST | `/api/restoration/{id}/assess` | ADMIN, CURATOR, ARCHIVIST | Record assessment |
| POST | `/api/restoration/{id}/approve?afterAssetId=` | ADMIN, CURATOR | Approve |
| POST | `/api/restoration/{id}/reject` | ADMIN, CURATOR | Reject |

## Analytics

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/analytics/overview` | Public | Counts and distributions |
| GET | `/api/analytics/languages` | Public | Language distribution |
| GET | `/api/analytics/periods` | Public | Period buckets |
| GET | `/api/analytics/preservation` | Public | Preservation statistics |
| GET | `/api/analytics/progress` | Public | Digitisation progress |
| GET | `/api/analytics/access` | ADMIN, CURATOR, ARCHIVIST | Audit and access statistics |

## Administration

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/admin/users` | ADMIN | List users |
| POST | `/api/admin/users` | ADMIN | Create user |
| GET | `/api/admin/audit` | ADMIN | Audit log |
| GET | `/api/admin/access-policies` | ADMIN, CURATOR, ARCHIVIST | List policies |
| POST | `/api/admin/access-policies` | ADMIN, CURATOR, ARCHIVIST | Create policy |

## AI engine API

The AI engine listens on port `8010` and is normally reached only by the
backend. Useful endpoints:

| Method | Path | Description |
|--------|------|-------------|
| GET | `/health` | Version, engines, capabilities, warnings |
| POST | `/v1/language/detect` | Language heuristic |
| POST | `/v1/ocr` | OCR text or unavailable warning |
| POST | `/v1/handwriting` | Handwriting text or unavailable warning |
| POST | `/v1/classify` | Type classification |
| POST | `/v1/metadata` | Metadata suggestions |
| POST | `/v1/summarize` | Extractive summary |
| POST | `/v1/embed` | 384-dimension hashing embedding |
| POST | `/v1/similarity` | Cosine similarity |

## Error format

```json
{
  "timestamp": "2026-12-12T10:00:00Z",
  "status": 403,
  "error": "Forbidden",
  "message": "Access denied",
  "path": "/api/admin/users"
}
```

| Status | Meaning |
|--------|---------|
| 400 | Validation or malformed request |
| 401 | Missing or invalid token |
| 403 | Authenticated but not permitted |
| 404 | Entity not found |
| 413 | Upload exceeds 200 MB |
| 415 | Blocked file type |
| 500 | Unexpected server error |
| 502 | AI engine unreachable or invalid response |
