# Preservation & restoration policy

## Principles

1. **Fixity first** — every object is stored content-addressed and manifested with SHA-256.
2. **No silent loss** — AI or scanner failures never block ingestion or destroy originals.
3. **Humans decide** — verification, restoration approval and access changes are attributed,
   audited actions.
4. **Honest status** — preservation health reflects real checks and real storage capacity.

## Object storage

- Root: `ARCHIVEMIND_STORAGE_ROOT` (default `./data/objects`).
- Path: `<root>/<first 2 hex>/<sha256>`.
- Upload computes SHA-256 while streaming; duplicate content naturally deduplicates.
- Database stores metadata and manifests, never the binary blob.
- Preservation copies duplicate the object and record `preservationCopy=true`.

## Integrity checks

- Algorithm: SHA-256, recomputed from stored bytes.
- A check records expected/actual digests, pass/fail, actor and time.
- Failures surface immediately in summaries, dashboards and the audit log.
- A pass proves **bit-level fixity at check time**, not authenticity or completeness.

## Health summary

`GET /api/preservation/summary` aggregates:

- asset counts by status, total bytes;
- integrity pass/fail counts;
- open/in-progress task counts;
- transcript status counts;
- storage usable/total and free ratio;
- 20 most recent checks.

Status rules: `CRITICAL` if any failure or free space < 5%; `ATTENTION` if open tasks or free
space < 15%; otherwise `HEALTHY`. In the development environment the host disk was below 5%
free, so a `CRITICAL` status is expected and correct.

## Task queue

Task types: `INTEGRITY_CHECK, MIGRATION, BACKUP, STORAGE_HEALTH, FORMAT_REFRESH`.
Statuses: `OPEN, IN_PROGRESS, COMPLETED, FAILED, CANCELLED`. Priority:
`LOW, MEDIUM, HIGH, CRITICAL`. Completion stamps `completedAt` and is audited.

## Restoration governance

```
REQUESTED ──assess──▶ ASSESSED ──approve──▶ APPROVED ──after asset──▶ COMPLETED
      │                    │                    │
      └────────────── reject ──────────────────┴──▶ REJECTED
```

- Any curator, archivist or researcher may request.
- Assessment records a quality score (human-provided or transparent heuristic) and notes.
- Approval/rejection requires ADMIN or CURATOR and records the approver.
- Restoration never overwrites the original; it references before/after assets.
- AI/heuristic quality scores support triage only — they are not authenticity verdicts.

## Production recommendations

- Replace `ddl-auto` with versioned migrations.
- Move integrity checks/backups to a durable worker queue with retries.
- Add virus scanning/quarantine before preservation copies.
- Store three copies across media/geographies, with periodic fixity audits.
- Export audit logs to append-only/WORM storage.
