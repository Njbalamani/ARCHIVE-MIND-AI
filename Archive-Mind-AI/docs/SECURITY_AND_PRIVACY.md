# Security and Privacy

## Authentication

- `POST /api/auth/login` verifies a BCrypt password hash and issues a stateless
  HS256 JWT containing subject and role.
- Tokens expire after `ARCHIVEMIND_JWT_TTL_MINUTES` (default 720).
- `JwtAuthFilter` validates signature and expiry and populates the Spring
  Security context.
- No server-side session store is used.

```mermaid
sequenceDiagram
    participant U as User
    participant F as Frontend
    participant B as Backend
    U->>F: Credentials
    F->>B: POST /api/auth/login
    B->>B: BCrypt verify
    B-->>F: JWT + role + user
    F->>B: Authorization: Bearer JWT
    B->>B: Verify signature and expiry
    B-->>F: Authorized response
```

## Authorization

Roles: `ADMIN`, `CURATOR`, `ARCHIVIST`, `RESEARCHER`, `PUBLIC_VISITOR`.

| Action | Allowed roles |
|--------|---------------|
| Read public catalogue | all, filtered by visibility |
| Read authenticated assets/downloads | any valid token with visibility |
| Upload and edit artefacts | ADMIN, CURATOR, ARCHIVIST |
| Delete artefacts/collections | ADMIN, CURATOR |
| Transcribe and correct | ADMIN, CURATOR, ARCHIVIST, RESEARCHER |
| Verify transcripts | ADMIN, CURATOR, ARCHIVIST |
| Preservation mutations | ADMIN, CURATOR, ARCHIVIST |
| Restoration assessment | ADMIN, CURATOR, ARCHIVIST |
| Restoration approval/rejection | ADMIN, CURATOR |
| User administration and audit | ADMIN |
| Access-policy read/write | ADMIN, CURATOR, ARCHIVIST |

Authorization is enforced with `@PreAuthorize` at method level plus
`SecurityConfig` route rules. Service-level visibility checks prevent
identifier-guessing from bypassing catalogue rules.

## Visibility rules

- Public endpoints filter artefacts by `publicVisible` and collection
  sensitivity.
- Authenticated catalogue reads still pass through visibility checks.
- Direct asset metadata and downloads require a valid token and a visible
  parent artefact.
- `PUBLIC_VISITOR` accounts can authenticate but remain subject to public
  visibility.

## Upload safety

- 200 MB per-file limit and 210 MB per-request limit.
- Blocked extension list rejects executable and script formats.
- Files are stored outside the servable static root.
- Stored names are content hashes, not client filenames.
- Downloads set `Content-Disposition` with the original name and a generic
  content type fallback.
- SHA-256 is computed on ingest.

Path traversal is prevented by resolving objects from the database hash and the
configured storage root rather than from user-supplied paths.

## Injection and parsing

- JPA parameter binding is used for queries; no string-concatenated SQL.
- JSON parsing is handled by Spring/Jackson with bounded request sizes.
- Uploaded documents are not executed or rendered by the backend.
- The AI engine does not execute uploaded content.

## Secrets

- No real credentials are committed. `.env.example` contains placeholders only.
- `.env`, runtime databases, logs, and object data are git-ignored.
- Demo credentials are documented and must be changed before exposure.
- JWT secret and admin password are supplied through environment variables in
  container deployment.

## Audit and privacy

Audit entries store actor, action, entity, IP address, and timestamp. Search
queries and privileged mutations are recorded. Logs must not contain document
contents or personal data; review any new logging accordingly.

## Data protection status

| Control | Status |
|---------|--------|
| Authentication | Implemented |
| Role-based authorization | Implemented |
| Visibility filtering | Implemented |
| Upload validation | Implemented |
| Integrity hashing | Implemented |
| Audit logging | Implemented |
| TLS termination | Deployment responsibility |
| Encryption at rest | Not implemented in-app; rely on disk/volume encryption |
| Malware scanning | Status field only; no scanner bundled |
| Secrets manager integration | Not implemented |
| Rate limiting | Not implemented |
| Field-level redaction | Planned |

## Threat notes

- Run behind TLS; JWT over plain HTTP is unsafe.
- Restrict database and Redis to private networks.
- Rotate the JWT secret to invalidate existing tokens.
- Treat AI output as untrusted advisory text.
- Review access policies for restricted collections before public deployment.

## Dependency review

Run the following before release:

```bash
cd backend && mvn dependency:tree
cd frontend && npm audit
cd ai-engine && pip list --outdated
```

No automated vulnerability gate is bundled.
