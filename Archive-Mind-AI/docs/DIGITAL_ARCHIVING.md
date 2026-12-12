# Digital Archiving

## Archival lifecycle

```mermaid
flowchart LR
    ACC[Accession] --> CAT[Cataloguing]
    CAT --> DIG[Digitisation]
    DIG --> ING[Ingest and hash]
    ING --> PRE[Preservation]
    PRE --> ACC2[Access and reuse]
    ACC2 --> REV[Review and restoration]
    REV --> PRE
```

The implementation supports each transition with persisted records rather than
implicit workflow state.

## Accession and cataloguing

- Collections group artefacts and carry sensitivity and regional context.
- Artefacts carry accession number, title, type, period range, origin, culture,
  materials, dimensions, language, status, and visibility.
- Acquisitions record source, date, value, currency, and documentation
  reference.
- Provenance records custody, ownership, exhibition, publication, and transfer
  events with a verification status.

## Digitisation and ingest

1. An operator creates or selects an artefact.
2. A file is uploaded and hashed.
3. The asset is classified by MIME type and linked to the artefact.
4. A document version is created.
5. Text is extracted or supplied, then indexed.

```mermaid
sequenceDiagram
    participant C as Curator
    participant B as Backend
    participant S as Storage
    participant D as Database
    C->>B: Upload asset
    B->>S: Write by SHA-256
    B->>D: Persist asset + version
    C->>B: Transcribe or supply reference text
    B->>D: Persist OCR, metadata, index
    B-->>C: Workspace
```

## Preservation

Preservation combines four mechanisms:

1. **Integrity evidence.** SHA-256 is recorded at ingest and can be recomputed
   on demand. Each check stores expected and actual digests and a pass flag.
2. **Preservation copies.** A second, independently stored object is created
   and the asset is flagged `preservationCopy`.
3. **Storage monitoring.** The summary reports usable space, total space, and
   free ratio using the filesystem hosting the object store.
4. **Task tracking.** Preservation tasks capture integrity checks, migration,
   backup, rehousing, format conversion, and metadata review.

Status thresholds:

| Status | Condition |
|--------|-----------|
| CRITICAL | any failed integrity check or free space below 5% |
| ATTENTION | open tasks or free space below 15% |
| HEALTHY | otherwise |

```mermaid
flowchart TD
    S[Preservation summary] --> I{Integrity failure?}
    I -->|yes| C[CRITICAL]
    I -->|no| F{Free space < 5%?}
    F -->|yes| C
    F -->|no| O{Open tasks or < 15%?}
    O -->|yes| A[ATTENTION]
    O -->|no| H[HEALTHY]
```

## Restoration

Restoration is a reviewed workflow:

```mermaid
stateDiagram-v2
    [*] --> REQUESTED
    REQUESTED --> ASSESSED: assess
    ASSESSED --> AWAITING_APPROVAL
    AWAITING_APPROVAL --> APPROVED: approve
    AWAITING_APPROVAL --> REJECTED: reject
    APPROVED --> COMPLETED
```

Requests capture the source asset and notes. Assessments record a quality
score and notes. Approval attaches an after-asset. Every transition is audited.

## Access and visibility

- Public users see only artefacts marked public and collections with public
  sensitivity.
- Authenticated roles see broader records according to visibility rules.
- Access policies can scope role, user, or public permissions to an artefact or
  collection.
- Downloads always require authentication.

## Retention and disposal

Retention schedules, legal holds, and automated disposal are **planned**. The
current system records status (`WITHDRAWN`, `RESTRICTED`) and relies on
operator policy for physical and legal retention.

## Backup and recovery

See [STORAGE_ARCHITECTURE.md](STORAGE_ARCHITECTURE.md). Docker volumes separate
database, cache, and object data so they can be backed up independently.
