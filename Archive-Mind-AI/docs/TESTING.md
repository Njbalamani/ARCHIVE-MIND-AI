# Testing

## Test layout

| Location | Type | Runner |
|----------|------|--------|
| `ai-engine/tests/` | AI contract and unit tests | pytest |
| `tests/integration/` | Live API smoke test | PowerShell |
| `tests/security/` | Secret and artifact scan | PowerShell |
| `tests/frontend/` | Production build and type check | PowerShell wrapper |
| `tests/backend/` | Build and test wrapper | PowerShell |
| `tests/ai/` | AI test wrapper | PowerShell |
| `tests/document-processing/` | Ingest and integrity checks | PowerShell |

The backend and frontend have no framework-level unit test suites in this
release; their primary gates are compilation, type checking, and live API
smoke tests. This is reported honestly rather than padded with trivial tests.

## Commands

### AI engine

```bash
cd ai-engine
python -m pytest -q
```

### Backend

```bash
cd backend
mvn -DskipTests package
mvn test
```

### Frontend

```bash
cd frontend
npm install
npm run build
```

### Integration smoke test

Start the backend (and optionally the AI engine) first, then:

```powershell
powershell -ExecutionPolicy Bypass -File tests/integration/smoke.ps1
```

### Security scan

```powershell
powershell -ExecutionPolicy Bypass -File tests/security/check_no_secrets.ps1
```

### Everything

```powershell
powershell -ExecutionPolicy Bypass -File tests/run_all.ps1
```

## Observed results

| Check | Result | Notes |
|-------|--------|-------|
| AI pytest suite | 18 passed | Re-run after restructuring and AI engine rename |
| Backend Maven package | Passed | Jar produced in `backend/target` |
| Backend startup | Passed | H2 profile, seeded data |
| Frontend production build | Passed | Rebuilt frontend; `tsc --noEmit && vite build`; Playwright screenshots captured |
| Integration smoke | Passed | Login, catalogue, workspace, search, timeline, admin |
| Integrity check | Passed | SHA-256 matched |
| Secrets scan | Passed | No credentials committed |

Environment-specific observations:

- Docker Compose was not executed because no Docker daemon was available.
- Local host had no Tesseract, so OCR was validated through the
  `reference-transcription` path and through the AI unavailable response.
- Host free disk space was below 5%, so preservation correctly reported
  `CRITICAL`; this is expected behaviour, not a test failure.
- Redis was unavailable locally; the in-memory cache fallback was exercised and
  Lettuce reconnect warnings appeared in logs.

## Adding tests

- AI: add a focused test in `ai-engine/tests` for each new engine behaviour,
  including unavailable paths.
- Backend: use `@SpringBootTest` or slice tests with an isolated H2 database.
- Integration: extend `tests/integration/smoke.ps1` with real requests against a
  running instance.
- Security: extend the scan to cover new configuration keys and file types.

Do not claim unexecuted tests passed. Record environment blockers explicitly.
