# Troubleshooting

## Installation

### `mvn` is not recognised

Install Maven 3.9+ or use a full path to `mvn.cmd`. Java 21 must be on
`JAVA_HOME`; verify with `java -version`.

### PowerShell blocks `npm`

Use `npm.cmd` or run:

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
```

### Python virtual environment activation fails

On Windows use `.\.venv\Scripts\Activate.ps1`. If execution policy blocks it,
run the interpreter directly: `.\.venv\Scripts\python -m uvicorn app.main:app`.

### Disk space below thresholds

The preservation summary reports `CRITICAL` below 5% free space. Free space on
the volume hosting `archivemind.storage.root`, or move the root to a larger
volume. This is a real condition, not a bug.

## Backend startup

### Port 18090 already in use

Set `SERVER_PORT` or stop the conflicting process. On Windows:

```powershell
Get-NetTCPConnection -LocalPort 18090 | Select-Object OwningProcess
Get-Process -Id <pid>
```

### H2 database locked

The H2 file uses `AUTO_SERVER=TRUE`. Ensure only one backend instance points at
the same file, or switch to PostgreSQL for multi-instance use.

### LazyInitializationException or 500 on list/timeline

Artifact queries use entity graphs to fetch collections. If new queries are
added, either fetch the collection eagerly with an entity graph or map inside
the transaction.

### Search returns HTTP 500 mentioning CLOB

The search body is mapped as `varchar(100000)`, not a CLOB, so `lower(body)`
works on H2. If the schema was created before this change, drop and recreate
the local H2 database or run a migration.

### Redis connection warnings

Lettuce logs reconnect warnings when Redis is absent. This is expected; the
semantic cache falls back in memory. Start Redis or ignore the warnings in local
development.

## AI engine

### OCR available=false

The engine needs both the Tesseract binary and `pytesseract`. Install Tesseract
for your platform and `pip install pytesseract`, then restart the service.
Alternatively supply `groundTruth` to the transcribe endpoint for reference
text.

### Handwriting available=false

Handwriting requires optional Torch/Transformer models and `requirements-ml.txt`.
The baseline installation intentionally does not include them.

### Backend cannot reach AI engine

- Confirm the engine is running and `/health` responds.
- Set `ARCHIVEMIND_AI_URL` to the reachable host and port.
- Inside Compose the URL is `http://ai-engine:8010`.
- Increase `ARCHIVEMIND_AI_TIMEOUT_MS` for slow first requests.

### 502 or timeout from backend

The backend converts AI failures into controlled errors. Check AI logs and
network reachability. Ensure the engine is not blocked by a firewall.

## Frontend

### Blank page after build

Check the browser console for asset 404s. Ensure the Vite `base` matches the
deployment path and that Nginx serves `index.html` for unknown routes.

### API calls go to the wrong host

In development, Vite proxies `/api` to `http://127.0.0.1:18090`. In the
container, Nginx proxies `/api` to `backend:18090`. Update the proxy if the
backend port changes.

### Login succeeds but requests return 401

The token may be expired or the JWT secret changed after issue. Sign in again.
Confirm the frontend sends `Authorization: Bearer <token>`.

### 403 on admin pages

The signed-in user lacks the required role. Use an admin account or adjust the
role in user administration.

## Uploads and storage

### HTTP 413 on upload

Files over 200 MB are rejected. Split the asset or raise the multipart limits
and the `AssetService` maximum together.

### HTTP 415 file type not allowed

The extension is on the blocklist. Rename or convert the file only if it is
legitimately safe; do not weaken the blocklist for untrusted input.

### Integrity check fails

The stored bytes no longer match the recorded digest. Investigate storage
corruption or manual modification, restore from backup, and re-ingest if
necessary. The failed check is preserved as evidence.

### Download is 404 although the asset exists

Verify the object exists under the storage root and that the database row points
to the correct hash. Restore the object from backup if it was removed.

## Database

### PostgreSQL connection refused in Compose

Wait for the `postgres` health check, verify credentials in `.env`, and inspect
`docker compose logs postgres`. Ensure the backend uses the Compose service name
`postgres`, not `localhost`.

### Schema mismatch after upgrade

There is no migration tool. For local H2, recreate `backend/data`. For
PostgreSQL, apply reviewed DDL changes before starting the new build.

## Deployment

### `docker compose` command not found

Install Docker Desktop with Compose v2, or use `docker-compose` if that is the
available binary.

### Frontend loads but API fails in production

Check the Nginx proxy target, CORS origins, and backend health. The browser must
reach `/api` through the same origin or an allowed CORS origin.

### Health check never becomes healthy

Inspect logs for port conflicts, missing environment variables, or failed
database connections. The backend health check uses
`/api/system/health`; the AI engine uses `/health`.

## Getting help

Open an issue with the service, version, reproduction steps, expected versus
actual behaviour, and redacted logs. For security issues follow
[../SECURITY.md](../SECURITY.md).
