# Validation report

Date: 2026-12-12 · Environment: Windows, Java 21, Node 24, Python 3.12.

## Builds & tests

| Check | Command | Result |
|-------|---------|--------|
| Backend package | `mvn -q -DskipTests package` | **PASS** (jar ~72 MB) |
| AI service tests | `.venv\Scripts\python -m pytest -q` | **PASS** (18 passed, 1 deprecation warning) |
| Frontend build | `npm run build` (`tsc --noEmit && vite build`) | **PASS** (69 modules; 1 MB chunk warning from three.js) |
| WebGL viewer | manual/browser path | component guarded by an error boundary |

## Live smoke test (backend 18090 + AI 8011 + preview 4173)

AI service ran on **8011** because 8010 was occupied by an unrelated local service; the backend
was started with `ARCHIVEMIND_AI_URL=http://127.0.0.1:8011`.

| Capability | Observed result |
|-----------|-----------------|
| Login | `admin` → role `ADMIN`, JWT issued |
| Collections | 6 |
| Artifacts | 14 (seeded) |
| Artifact detail + collection | `NUM-0002`, collection name resolved |
| Collection artifacts | 3 returned |
| Global timeline | 14 dated artifacts (140 → 1988) |
| Assets | workspace + surrogate downloads OK |
| Transcription | `available=true`, engine `reference-transcription` (ground truth path), 59 chars |
| Semantic search | engine `hashing-baseline-embeddings`, 19 results |
| Integrity check | SHA-256 `passed=true` |
| Preservation summary | status `CRITICAL` — host disk free 0.3% (policy threshold < 5%), 0 failures, 16 passes |
| Admin users / audit | 5 users, audit events recorded |
| Restoration | 2 seeded requests |

Frontend production preview responded `200` on `http://127.0.0.1:4173`.

## Defects found and fixed during validation

1. **HQL CLOB error** — `lower(search_index.body)` failed because the field was `@Lob`.
   Changed `body` to `@Column(length=100000)`; verified startup and search.
2. **Lazy-loading 500s** — artifact mappings outside transactions accessed
   `collection` lazily. Added `@EntityGraph(attributePaths="collection")` to `findById`,
   collection listing, paged search and timeline queries.
3. **Health endpoints required auth** — added `/api/system/health|info|ai-health` to public
   GET routes so probes and status pages work.

## Environment limitations

- **Docker daemon unavailable**: `docker compose` and images were written but not executed.
- **No local Tesseract**: real OCR could not be exercised; the reference-transcription path and
  explicit `available=false` behaviour were verified instead. The Docker AI image installs
  Tesseract.
- **Disk pressure**: host free space (0.3%) correctly drives `CRITICAL` preservation status.
- **Redis absent**: cache falls back to in-memory; Lettuce emits periodic reconnect warnings.
  The health endpoint may still report `redis` on a transient probe.
- **No large-corpus AI benchmarks** or handwriting weights; claims are limited accordingly.

## Security verification

- Unauthenticated access to `/api/system/health` succeeds; protected admin routes return 401.
- Role-gated writes use `@PreAuthorize`; verified via admin login and role assertions in code.
- Uploaded/downloaded assets are audited; SHA-256 manifests verified.

## Recommended next steps

- Run `docker compose up --build` in an environment with a Docker daemon and execute the same
  smoke suite against PostgreSQL + Redis + Tesseract.
- Add CI (build, tests, image scan) and Flyway migrations.
- Add browser E2E tests (Playwright) for login, transcription and preservation flows.
