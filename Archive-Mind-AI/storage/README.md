# Storage

Object storage is implemented by `StorageService` and documented in
`../docs/STORAGE_ARCHITECTURE.md`.

## Layout

```text
data/objects/<prefix>/<sha256>
```

The configured root is `archivemind.storage.root` (default `./data/objects`).
In Compose it is mounted as the `objects` volume at `/app/data`.

## Backup

```powershell
# Database dump
docker compose exec postgres pg_dump -U archivemind archivemind > archivemind.sql

# Object volume archive (inspect the actual volume name first)
docker volume ls | Select-String objects
docker run --rm -v archivemind_objects:/data -v "${PWD}:/backup" alpine `
  tar czf /backup/objects.tgz -C /data .
```

## Restore

1. Restore the PostgreSQL dump into an empty database.
2. Extract the object archive into the object volume.
3. Start the backend and run integrity checks on a sample of assets.

## Important

- Never delete objects manually while database rows reference them.
- Integrity checks are the source of truth for object health.
- Encryption at rest is a volume/platform concern, not implemented in-app.
