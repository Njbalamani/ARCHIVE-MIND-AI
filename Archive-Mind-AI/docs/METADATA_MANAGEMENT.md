# Metadata Management

## Metadata layers

| Layer | Stored on | Purpose |
|-------|-----------|---------|
| Descriptive | `artifact` | Title, description, type, period, origin, culture, materials, dimensions, language |
| Technical | `digital_asset` | MIME type, size, hash, kind, storage key, scan status |
| Processing | `document_version` and `ocr_result` | Version, transcript status, engine, confidence, warnings |
| Extracted | `extracted_metadata` | Suggested key/value pairs with confidence and source |
| Governance | `access_policy` | Principal, permission, scope, rationale |
| Evidential | `provenance_record`, `acquisition_record` | Custody, ownership, source, value, verification |

## Extraction

The AI engine proposes metadata using deterministic rules:

- dates and year ranges from numeric and labelled patterns;
- places from capitalised location cues;
- people and institutions from honourifics and organisation suffixes;
- languages from script and stop-word evidence;
- document type from keyword scoring.

Each suggestion is returned with a field key, value, and confidence. The backend
persists suggestions as unverified metadata attached to the document version.

```mermaid
flowchart LR
    TXT[Transcript or description] --> RX[Rule extraction]
    RX --> SUG[Suggestions + confidence]
    SUG --> REV[Curator review]
    REV -->|accept| VER[Verified metadata]
    REV -->|reject| DROP[Discard]
```

## Verification

`POST /api/assets/{assetId}/verify` marks the latest transcript
`HUMAN_VERIFIED` and sets every metadata row for that version to verified. This
creates an explicit distinction between machine suggestions and curated facts.

## Editing

Artefact descriptive fields are edited through the artefact update endpoint by
users with `ADMIN`, `CURATOR`, or `ARCHIVIST` roles. Collection metadata is
edited through the collection endpoints.

## Validation

- Required identifiers and titles are enforced by entity constraints and
  service rules.
- Enumerated fields reject unknown values at the API boundary.
- Language codes are validated against the reference table where used.
- Visibility and sensitivity are normalised server-side.

## Indexing

Metadata is indexed alongside transcriptions. Title terms are weighted above
body terms. Language codes are stored per index row so language-specific
retrieval can be added without schema changes.

## Export

Dublin Core, METS, MODS, and EAD export are **planned**. No export endpoint is
implemented.

## Limitations

- Extraction is rule-based and may miss fields or produce duplicates.
- There is no authority control or vocabulary reconciliation.
- Confidence values are heuristic, not calibrated probabilities.
