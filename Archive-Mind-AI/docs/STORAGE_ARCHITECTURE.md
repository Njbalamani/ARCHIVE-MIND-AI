# Storage Architecture

## Content-addressed object store

`StorageService` writes uploaded bytes to a local filesystem root configured by
`archivemind.storage.root` (default `./data/objects`). Objects are addressed by
their SHA-256 digest and placed in prefix directories to avoid large flat
directories.

```text
data/objects/
├── 0a/
│   └── 0a1b2c...e9f
├── 7f/
│   └── 7f4d...001
└── ...
```

```mermaid
flowchart LR
    UP[Upload] --> HASH[SHA-256]
    HASH --> PATH[objects/aa/bb...]
    PATH --> WRITE{Exists?}
    WRITE -->|no| STORE[Write bytes]
    WRITE -->|yes| REUSE[Reuse object]
    STORE --> ROW[Asset row with hash]
    REUSE --> ROW
```

## Why hashing

- **Deduplication.** Identical bytes share one object.
- **Integrity.** Expected and actual digests can be compared at any time.
- **Stable identity.** The object key does not depend on client filenames.
- **Safe retrieval.** Downloads resolve objects from stored hashes rather than
  user-supplied paths.

## Database references

The `digital_asset` row stores `storage_key`, `sha256`, `size_bytes`,
`content_type`, and status. `document_version` rows may reference their own
version objects. Deleting a database row does not automatically delete objects;
garbage collection is a planned maintenance task.

## Preservation copies

`POST /api/assets/{id}/preservation-copy` writes an independent preserved copy
and marks the asset `preservationCopy`. This demonstrates the archival principle
of redundancy without requiring external storage.

## Integrity checks

`POST /api/assets/{id}/integrity-check` recomputes the digest of stored bytes and
records an `integrity_check` row with expected, actual, algorithm, pass flag,
actor, and notes. Failed checks surface in the preservation summary.

## Backups

Recommended strategy:

1. Back up the database volume (`pgdata`) with native PostgreSQL dumps.
2. Back up the object volume on a schedule with checksum verification.
3. Back up the cache only if cache warm-start matters; Redis is not a source of
   truth.
4. Test restore into a staging stack before relying on backups.

```bash
# Database dump
docker compose exec postgres pg_dump -U archivemind archivemind > archivemind.sql

# Object volume archive
docker run --rm -v archivemind_objects:/data -v "$PWD":/backup alpine \
  tar czf /backup/objects.tgz -C /data .
```

Volume names depend on the Compose project name; inspect with
`docker volume ls`.

## Scaling path

| Stage | Storage |
|-------|---------|
| Local demo | Local filesystem |
| Single node | Local volume with snapshots |
| Multi-node | S3-compatible object storage behind an abstraction |
| Archive tier | Immutable/object-lock storage with replication |

S3 and Azure Blob adapters are **planned**. The current `StorageService` is
filesystem-only.

## Limitations

- No object garbage collection.
- No client-side encryption of stored objects.
- No tiering or lifecycle rules.
- No replication beyond operator-managed volume backups.
