# Tests

This directory contains runnable verification for the whole repository.

| Folder | Purpose |
|--------|---------|
| `ai/` | Wrapper for the AI engine pytest suite |
| `backend/` | Maven package verification |
| `frontend/` | Production build and type check |
| `integration/` | Live API smoke test against a running backend |
| `document-processing/` | Workspace and integrity verification for an existing asset |
| `security/` | Secret, credential, and tracked-artifact scan |

## Run everything static

```powershell
powershell -ExecutionPolicy Bypass -File tests\run_all.ps1
```

## Run live checks

Start the backend and AI engine first, then:

```powershell
powershell -ExecutionPolicy Bypass -File tests\integration\smoke.ps1
powershell -ExecutionPolicy Bypass -File tests\document-processing\ingest_integrity.ps1
```

## Environment caveats

- Docker Compose is not executed by these scripts.
- OCR tests require Tesseract and `pytesseract`; otherwise the unavailable path
  is what gets verified.
- The integration script skips gracefully when the backend is offline, but the
  smoke test itself exits non-zero on failed checks.
