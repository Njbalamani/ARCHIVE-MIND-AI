# Technical Architecture

## Frontend

- React 18, TypeScript, Vite.
- Client-side routing with a shared application shell.
- `AuthContext` stores the JWT and current user, attaching the bearer token to
  API requests.
- `src/api/client.ts` is a typed fetch wrapper covering authentication,
  collections, artifacts, assets, documents, search, preservation,
  restoration, analytics, and administration.
- Styling is a hand-written CSS design system (`styles.css`) using CSS variables
  for the midnight/cyan/violet palette, responsive grids, cards, tables, and
  status pills.
- Three.js renders an interactive artefact preview on the artefact page with a
  graceful fallback for non-image assets.

```mermaid
flowchart LR
    App --> Layout
    Layout --> Dashboard
    Layout --> Collections
    Layout --> ArtifactDetail
    Layout --> Workspace
    Layout --> Search
    Layout --> Timeline
    Layout --> Preservation
    Layout --> Restoration
    Layout --> Admin
    Collections --> ArtifactDetail
    ArtifactDetail --> Workspace
    Workspace --> Client
    Dashboard --> Client
    Client -->|fetch + JWT| API
```

## Backend

- Java 21, Spring Boot 3.4.5.
- Layers: `web` (controllers, mapping, exception handling), `service`
  (transactions and rules), `repo` (Spring Data JPA), `domain` (entities and
  enums), `config` (security, JWT, seeding), `storage`, `ai`.
- Authentication: `JwtAuthFilter` validates HS256 tokens and populates the
  security context; `SecurityConfig` defines public read routes and method
  security.
- Validation: Jakarta Bean Validation for request records and entities.
- Error handling: `GlobalExceptionHandler` maps domain and validation failures
  to structured JSON responses.

```mermaid
flowchart TB
    SEC[JwtAuthFilter + SecurityConfig]
    CTRL[Controllers]
    SVC[Services]
    REPO[Repositories]
    DB[(Database)]
    SEC --> CTRL --> SVC --> REPO --> DB
    SVC --> STORAGE[StorageService]
    SVC --> AIC[AiClient]
```

## AI engine

- Python 3.12, FastAPI, Pydantic.
- Routers in `app/main.py` expose health, language, OCR, handwriting,
  classification, metadata, summarisation, embedding, and similarity.
- `app/services` contains one module per capability; `registry.py` assembles
  the engine descriptor.
- Optional heavy dependencies are imported defensively. Missing engines produce
  either explicit unavailable responses or clearly labelled baseline output.

```mermaid
flowchart LR
    MAIN[FastAPI routes] --> SVC[Service modules]
    SVC --> OCR[ocr.py]
    SVC --> HW[handwriting.py]
    SVC --> LANG[language.py]
    SVC --> CLS[classify.py]
    SVC --> META[metadata.py]
    SVC --> SUM[summarize.py]
    SVC --> EMB[embeddings.py]
    SVC --> SIM[similarity.py]
    CFG[config.py] --> SVC
```

## Database

- Production profile: PostgreSQL 16.
- Local profile: H2 in PostgreSQL compatibility mode with file persistence and
  `ddl-auto=update`.
- Entities map to normalised tables with foreign keys to collections,
  artefacts, assets, and versions.
- See [DATABASE_DESIGN.md](DATABASE_DESIGN.md).

## Storage

- `StorageService` writes bytes under `archivemind.storage.root`.
- Objects are named by SHA-256, organised in prefix directories.
- Asset rows store the hash, size, MIME type, original name, and status.
- Downloads stream from the resolved object after authorization.

## Integrations

- AI engine over HTTP with a configurable timeout (default 30 s).
- Redis over Lettuce for semantic caching.
- No third-party archival, payment, or identity providers are bundled.

## Configuration

| Property | Env var | Default |
|----------|---------|---------|
| Server port | `SERVER_PORT` | `18090` |
| JWT secret | `ARCHIVEMIND_JWT_SECRET` | dev value |
| JWT TTL | `ARCHIVEMIND_JWT_TTL_MINUTES` | `720` |
| Storage root | `ARCHIVEMIND_STORAGE_ROOT` | `./data/objects` |
| AI base URL | `ARCHIVEMIND_AI_URL` | `http://127.0.0.1:8010` |
| AI timeout | `ARCHIVEMIND_AI_TIMEOUT_MS` | `30000` |
| Demo data | `ARCHIVEMIND_DEMO_DATA` | `true` |
| Admin username | `ARCHIVEMIND_ADMIN_USERNAME` | `admin` |
| Admin password | `ARCHIVEMIND_ADMIN_PASSWORD` | `ChangeMe!123` |
| CORS origins | `ARCHIVEMIND_CORS_ORIGINS` | localhost dev ports |
| Redis host | `REDIS_HOST` | `127.0.0.1` |
| Redis port | `REDIS_PORT` | `6379` |

## Request lifecycle

1. Nginx or Vite forwards `/api/**` to the backend.
2. `JwtAuthFilter` resolves the principal when a bearer token is present.
3. `SecurityConfig` and `@PreAuthorize` evaluate route and method rules.
4. The controller validates input and delegates to a service.
5. The service performs the transaction, writes audit records for mutations,
   and may call the AI engine.
6. `Mapper` converts entities into stable JSON shapes.
7. Exceptions are converted to consistent error payloads.
