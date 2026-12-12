# Deployment

## Requirements

| Component | Requirement |
|-----------|-------------|
| Backend | Java 21, Maven 3.9+ |
| Frontend | Node.js 20+, npm 10+ |
| AI engine | Python 3.12+ |
| Container deployment | Docker Engine 24+ with Compose v2 |
| Database | H2 for local, PostgreSQL 16 for containers |

## Local development

### 1. AI engine

```bash
cd ai-engine
python -m venv .venv
# Windows
.\.venv\Scripts\activate
# Linux/macOS
source .venv/bin/activate
pip install -r requirements.txt
uvicorn app.main:app --host 0.0.0.0 --port 8010
```

The engine starts even without OCR libraries and reports unavailable
capabilities at `/health`. Optional ML extras live in `requirements-ml.txt` and
are not required for the baseline.

### 2. Backend

```bash
cd backend
mvn spring-boot:run
```

Defaults: profile `local`, port `18090`, H2 file database at
`backend/data/archivemind`, storage at `backend/data/objects`, AI URL
`http://127.0.0.1:8010`. If port 8010 is occupied, start the AI engine on
another port and set `ARCHIVEMIND_AI_URL`.

```bash
mvn -DskipTests package
java -jar target/archivemind-backend-1.0.0.jar
```

### 3. Frontend

```bash
cd frontend
npm install
npm run dev
```

Vite serves `http://127.0.0.1:5173` and proxies `/api` to
`http://127.0.0.1:18090`.

Production build and preview:

```bash
npm run build
npm run preview
```

## Container deployment

```bash
cp .env.example .env
# edit .env: set a strong JWT secret and passwords
docker compose build
docker compose up -d
docker compose ps
docker compose logs -f
```

| Service | URL |
|---------|-----|
| Frontend | `http://localhost:8080` |
| Backend | `http://localhost:18090` |
| AI engine | `http://localhost:8010` |
| PostgreSQL | `localhost:5432` |
| Redis | `localhost:6379` |

Stop and clean up:

```bash
docker compose down          # keep volumes
docker compose down -v       # remove database, cache, and object volumes
```

## Production configuration

1. Set `ARCHIVEMIND_JWT_SECRET` to at least 32 random bytes.
2. Set strong `POSTGRES_PASSWORD` and `ARCHIVEMIND_ADMIN_PASSWORD`.
3. Set `ARCHIVEMIND_DEMO_DATA=false` after initial provisioning.
4. Set `ARCHIVEMIND_CORS_ORIGINS` to exact production origins.
5. Terminate TLS at a reverse proxy or load balancer.
6. Restrict PostgreSQL and Redis ports to the internal network.
7. Back up `pgdata` and `objects` volumes on a schedule.
8. Monitor `/api/system/health` and `/actuator/health`.

Example reverse-proxy flow:

```mermaid
flowchart LR
    C[Client] -->|HTTPS| P[Reverse proxy]
    P -->|/ | F[frontend container :80]
    P -->|/api| B[backend :18090]
    B --> A[ai-engine :8010]
    B --> DB[(postgres)]
```

## Health checks

- Backend: `GET /api/system/health` and `GET /actuator/health`.
- AI engine: `GET /health`.
- Frontend container: Nginx serves static assets; the Compose health depends on
  the backend being started.

## Environment variables

See [../.env.example](../.env.example) and
[TECHNICAL_ARCHITECTURE.md](TECHNICAL_ARCHITECTURE.md#configuration).

## Notes on the reference build

The container stack was authored and statically reviewed but was not executed in
the original build environment because no Docker daemon was available. Treat
the first `docker compose up --build` as a validation step in your own
environment and report any base-image or port conflicts.
