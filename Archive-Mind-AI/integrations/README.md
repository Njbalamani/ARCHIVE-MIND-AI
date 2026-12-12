# Integrations

## AI engine

The backend calls the AI engine through `AiClient`:

- Base URL: `ARCHIVEMIND_AI_URL` (default `http://127.0.0.1:8010`).
- Timeout: `ARCHIVEMIND_AI_TIMEOUT_MS` (default 30000).
- Contract endpoints: `/health`, `/v1/ocr`, `/v1/handwriting`, `/v1/classify`,
  `/v1/metadata`, `/v1/summarize`, `/v1/embed`, `/v1/similarity`.
- Unavailable capabilities are returned explicitly and never fabricated.

Verify the contract:

```bash
curl http://127.0.0.1:8010/health
```

## Redis

Optional semantic query cache. Configured by `REDIS_HOST` and `REDIS_PORT`.
When unreachable, the backend falls back to an in-process cache.

## Frontend

The browser communicates only with the backend. Nginx proxies `/api` to
`backend:18090` in containers; Vite proxies `/api` to `127.0.0.1:18090` in
development.

## External services

No external archival, identity, payment, or cloud storage providers are bundled.
S3/Azure adapters, OAI-PMH, and IIIF are planned as described in
`../docs/PROJECT_OVERVIEW.md`.
