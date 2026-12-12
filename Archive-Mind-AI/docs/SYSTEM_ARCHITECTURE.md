# System Architecture

## High-level architecture

```mermaid
flowchart LR
    subgraph Client
        B[Browser SPA]
    end

    subgraph Edge
        N[Nginx / Vite dev server]
    end

    subgraph Application
        API[Spring Boot API<br/>:18090]
        AI[FastAPI AI Engine<br/>:8010]
    end

    subgraph Data
        DB[(PostgreSQL 16<br/>or H2 local)]
        R[(Redis 7<br/>optional cache)]
        FS[(Content-addressed<br/>object store)]
    end

    B -->|HTTPS / JSON| N
    N -->|/api proxy| API
    API -->|REST /ai/v1| AI
    API --> DB
    API -. cache .-> R
    API --> FS
```

The browser only talks to the backend API. The AI engine is not exposed to
browsers; it is called by the backend over the private network. Redis is an
optimisation, not a dependency: `SemanticCacheService` falls back to an
in-process cache when Redis is unreachable.

## Component responsibilities

| Component | Responsibility | Code |
|-----------|----------------|------|
| Frontend SPA | Navigation, forms, visualisation, token handling | `frontend/src` |
| Backend API | Domain logic, authorization, persistence, orchestration | `backend/src/main/java/com/archivemind` |
| AI engine | Language, OCR, classification, metadata, summary, embeddings | `ai-engine/app` |
| Database | Durable relational state | JPA entities, H2/PostgreSQL |
| Redis | Semantic query cache | `SemanticCacheService` |
| Object store | Immutable file bytes | `StorageService` |

## Service boundaries

The backend is the only writer to the relational database and object store.
The AI engine is stateless with respect to archival data: it receives text or
bytes in a request and returns derived output. This keeps AI concerns
replaceable without migrating archival state.

```mermaid
flowchart TB
    subgraph Backend
        WEB[Web layer<br/>controllers + security]
        SVC[Service layer<br/>transactions + rules]
        REPO[Repositories<br/>Spring Data JPA]
        STORE[StorageService]
        AIC[AiClient]
    end
    WEB --> SVC
    SVC --> REPO
    SVC --> STORE
    SVC --> AIC
    AIC -->|HTTP| AIE[AI engine]
```

## Communication

| From | To | Protocol | Notes |
|------|----|----------|-------|
| Browser | Frontend host | HTTPS | Static SPA assets |
| Browser | Backend | HTTPS/JSON | `Authorization: Bearer <jwt>` |
| Backend | AI engine | HTTP/JSON | Configurable base URL and timeout |
| Backend | PostgreSQL | JDBC | Pooled Hikari connections |
| Backend | Redis | RESP | Lettuce, 300 ms timeouts |
| Backend | Object store | Filesystem | Content hash paths |

## Data flow

```mermaid
sequenceDiagram
    participant U as User
    participant F as Frontend
    participant B as Backend
    participant D as Database
    participant S as Object store
    participant A as AI engine

    U->>F: Open artefact
    F->>B: GET /api/artifacts/{id}
    B->>D: Load artefact and collection
    D-->>B: Entity
    B-->>F: Artefact JSON
    U->>F: Transcribe asset
    F->>B: POST /api/assets/{id}/transcribe
    B->>S: Read asset bytes
    B->>A: POST /v1/ocr
    A-->>B: Text, confidence, warnings
    B->>D: Persist version, OCR, index
    B-->>F: Workspace JSON
```

## Deployment topology

```mermaid
flowchart TB
    subgraph Docker network
        FE[frontend nginx :80]
        BE[backend :18090]
        AE[ai-engine :8010]
        PG[(postgres :5432)]
        RD[(redis :6379)]
        VOL1[(pgdata)]
        VOL2[(redisdata)]
        VOL3[(objects)]
    end
    Internet -->|:8080| FE
    FE -->|proxy /api| BE
    BE --> AE
    BE --> PG
    BE --> RD
    PG --- VOL1
    RD --- VOL2
    BE --- VOL3
```

## Architectural decisions

1. **Single backend writer.** Prevents split-brain persistence and keeps
   authorization in one place.
2. **Stateless AI engine.** Allows the AI layer to be scaled or replaced
   independently and keeps archival state under transactional control.
3. **Content-addressed storage.** Guarantees deduplication and allows integrity
   to be recomputed from first principles.
4. **Optional Redis.** The platform remains usable without cache infrastructure.
5. **Honest capability reporting.** `/api/system/ai-health` is public so
   operators and users can see which engines are actually available.
