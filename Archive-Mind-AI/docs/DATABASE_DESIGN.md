# Database Design

ArchiveMind AI uses JPA entities with Hibernate schema management. The local
profile uses H2 in PostgreSQL mode with `ddl-auto=update`; the Docker profile
uses PostgreSQL 16. No migration tool is bundled, so schema changes for
production should be reviewed and captured as migrations before release.

## Entity relationship diagram

```mermaid
erDiagram
    COLLECTION ||--o{ ARTIFACT : contains
    ARTIFACT ||--o{ DIGITAL_ASSET : has
    DIGITAL_ASSET ||--o{ DOCUMENT_VERSION : versions
    DOCUMENT_VERSION ||--o{ OCR_RESULT : produces
    DOCUMENT_VERSION ||--o{ EXTRACTED_METADATA : describes
    DIGITAL_ASSET ||--o{ INTEGRITY_CHECK : checked_by
    ARTIFACT ||--o{ PROVENANCE_RECORD : provenance
    ARTIFACT ||--o{ ACQUISITION_RECORD : acquired_through
    ARTIFACT ||--o{ PRESERVATION_TASK : scheduled_for
    ARTIFACT ||--o{ RESTORATION_TASK : restored_by
    ARTIFACT ||--o{ ACCESS_POLICY : governed_by
    COLLECTION ||--o{ ACCESS_POLICY : governed_by
    ARTIFACT ||--o{ SEARCH_INDEX_RECORD : indexed_as
    COLLECTION ||--o{ SEARCH_INDEX_RECORD : indexed_as
    DIGITAL_ASSET ||--o{ SEARCH_INDEX_RECORD : indexed_as
```

## Shared base entity

`BaseEntity` supplies `id` (`Long`, generated identity), `createdAt`
(`Instant`), `updatedAt` (`Instant`), and optimistic-locking support. Every
table has a primary key; foreign keys are nullable only where the relationship
is optional.

## Tables

### `collection`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| code | varchar | unique catalogue code |
| name | varchar | display name |
| description | varchar | long text |
| category | varchar | e.g. manuscripts, photographs |
| sensitivity | varchar | enum: PUBLIC, INTERNAL, RESTRICTED, CONFIDENTIAL |
| region | varchar | geographic focus |
| notes | varchar | curatorial notes |
| created_at / updated_at | timestamp | audit timestamps |

Relationship: one collection to many artefacts.

### `artifact`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| accession_number | varchar | unique accession identifier |
| title | varchar | required |
| description | varchar | long text |
| collection_id | bigint FK | nullable collection |
| artifact_type | varchar | enum: MANUSCRIPT, PHOTOGRAPH, MAP, AUDIO, VIDEO, ARTWORK, DOCUMENT, ARTEFACT, OTHER |
| period_label | varchar | human-readable date label |
| period_start_year | integer | numeric start |
| period_end_year | integer | numeric end |
| origin_place | varchar | place of origin |
| culture | varchar | cultural attribution |
| materials | varchar | physical materials |
| dimensions | varchar | physical dimensions |
| language_code | varchar | ISO-like language code |
| status | varchar | enum: CATALOGUED, DIGITIZED, PRESERVED, RESTRICTED, WITHDRAWN |
| sensitivity | varchar | access classification |
| public_visible | boolean | public catalogue flag |
| notes | varchar | free text |
| created_at / updated_at | timestamp | audit timestamps |

### `digital_asset`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| artifact_id | bigint FK | owning artefact |
| file_name | varchar | stored filename |
| original_name | varchar | client filename |
| content_type | varchar | MIME type |
| size_bytes | bigint | byte length |
| storage_key | varchar | content-addressed path |
| sha256 | varchar | hex digest |
| kind | varchar | enum: IMAGE, AUDIO, VIDEO, DOCUMENT, MODEL_3D, OTHER |
| status | varchar | enum: UPLOADED, PRESERVED, QUARANTINED |
| uploaded_by | varchar | actor |
| malware_scan_status | varchar | recorded status; no scanner bundled |
| preservation_copy | boolean | independent preserved copy exists |
| notes | varchar | free text |
| created_at / updated_at | timestamp | audit timestamps |

### `document_version`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| asset_id | bigint FK | parent asset |
| version_number | integer | per-asset sequence |
| storage_key | varchar | version object key |
| sha256 | varchar | version digest |
| transcript_status | varchar | enum: NONE, AI_GENERATED, HUMAN_CORRECTED, HUMAN_VERIFIED |
| page_count | integer | optional page count |
| created_by | varchar | actor |
| notes | varchar | free text |
| created_at / updated_at | timestamp | audit timestamps |

### `ocr_result`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| document_version_id | bigint FK | produced for version |
| engine | varchar | engine identifier |
| model_version | varchar | model or baseline label |
| language_code | varchar | requested language |
| raw_text | text | extracted or supplied text |
| confidence | double | engine confidence, 0 when reference text |
| regions_json | varchar | optional bounding boxes |
| human_corrected | boolean | correction flag |
| processing_millis | bigint | processing duration |
| warnings | varchar | honesty notes |
| created_by | varchar | actor |
| created_at / updated_at | timestamp | audit timestamps |

### `extracted_metadata`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| document_version_id | bigint FK | source version |
| field_key | varchar | metadata field name |
| field_value | varchar | metadata value |
| confidence | double | extraction confidence |
| source | varchar | engine or human |
| verified | boolean | human verification flag |
| created_at / updated_at | timestamp | audit timestamps |

### `provenance_record`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| artifact_id | bigint FK | subject artefact |
| record_type | varchar | enum: OWNERSHIP, CUSTODY, EXHIBITION, PUBLICATION, TRANSFER, OTHER |
| title | varchar | short label |
| description | varchar | details |
| holder | varchar | person or institution |
| source_document | varchar | citation or reference |
| event_date | date | event date |
| verification_status | varchar | enum: UNVERIFIED, DOCUMENTED, VERIFIED, DISPUTED |
| created_by | varchar | actor |
| created_at / updated_at | timestamp | audit timestamps |

### `acquisition_record`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| artifact_id | bigint FK | subject artefact |
| acquisition_type | varchar | enum: PURCHASE, DONATION, BEQUEST, TRANSFER, FIELD_COLLECTION, UNKNOWN |
| source_name | varchar | source |
| source_contact | varchar | contact |
| acquisition_date | date | date |
| value_amount | double | optional value |
| currency | varchar | currency code |
| documentation_ref | varchar | reference |
| notes | varchar | free text |
| created_at / updated_at | timestamp | audit timestamps |

### `preservation_task`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| artifact_id | bigint FK | subject |
| asset_id | bigint FK | optional asset |
| task_type | varchar | enum: INTEGRITY_CHECK, MIGRATION, BACKUP, REHOUSING, FORMAT_CONVERSION, METADATA_REVIEW |
| status | varchar | enum: OPEN, IN_PROGRESS, COMPLETED, CANCELLED |
| priority | varchar | enum: LOW, MEDIUM, HIGH, CRITICAL |
| assigned_to | varchar | assignee |
| due_date | date | target date |
| completed_at | timestamp | completion timestamp |
| notes | varchar | free text |
| created_at / updated_at | timestamp | audit timestamps |

### `integrity_check`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| asset_id | bigint FK | checked asset |
| expected_sha256 | varchar | stored digest |
| actual_sha256 | varchar | recomputed digest |
| algorithm | varchar | `SHA-256` |
| passed | boolean | equality result |
| checked_by | varchar | actor |
| notes | varchar | free text |
| created_at / updated_at | timestamp | audit timestamps |

### `restoration_task`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| artifact_id | bigint FK | subject |
| before_asset_id | bigint | source asset id |
| after_asset_id | bigint | restored asset id |
| status | varchar | enum: REQUESTED, ASSESSED, AWAITING_APPROVAL, APPROVED, REJECTED, COMPLETED |
| quality_score | double | assessor score |
| requested_by | varchar | actor |
| assessor | varchar | actor |
| approver | varchar | actor |
| notes | varchar | request notes |
| assessment_notes | varchar | assessment notes |
| created_at / updated_at | timestamp | audit timestamps |

### `access_policy`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| artifact_id | bigint FK | optional artefact scope |
| collection_id | bigint FK | optional collection scope |
| principal_type | varchar | enum: ROLE, USER, PUBLIC |
| principal_name | varchar | role or username |
| permission | varchar | enum: VIEW, DOWNLOAD, EDIT, ADMIN |
| notes | varchar | rationale |
| created_at / updated_at | timestamp | audit timestamps |

### `app_user`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| username | varchar | unique login |
| password_hash | varchar | BCrypt hash |
| display_name | varchar | display name |
| email | varchar | optional email |
| role | varchar | ADMIN, CURATOR, ARCHIVIST, RESEARCHER, PUBLIC_VISITOR |
| enabled | boolean | account state |
| created_at / updated_at | timestamp | audit timestamps |

### `audit_log`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| actor | varchar | username or `anonymous` |
| action | varchar | e.g. `ARTIFACT_CREATE` |
| entity_type | varchar | target type |
| entity_id | bigint | target id |
| detail | varchar | contextual detail |
| ip_address | varchar | request IP |
| created_at / updated_at | timestamp | audit timestamps |

### `search_index_record`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| artifact_id | bigint FK | optional artefact |
| collection_id | bigint FK | optional collection |
| asset_id | bigint FK | optional asset |
| kind | varchar | ARTIFACT, COLLECTION, DOCUMENT, TRANSCRIPTION |
| title | varchar | index title |
| body | varchar(100000) | searchable text; bounded to avoid CLOB comparison failures |
| language_code | varchar | language |
| tokens | text | normalised token string |
| embedding | text | serialised vector |
| indexed_at | timestamp | indexing time |

### `language`

| Column | Type | Notes |
|--------|------|-------|
| id | bigint PK | identity |
| code | varchar | unique code |
| name | varchar | display name |
| script | varchar | writing system |
| rtl | boolean | right-to-left flag |
| notes | varchar | free text |

## Indexing and constraints

- Unique constraints exist on collection `code`, artifact `accession_number`,
  user `username`, language `code`, and per-asset `version_number` where
  enforced by repository logic.
- Foreign keys are declared through JPA associations.
- Frequently filtered columns (`collection_id`, `artifact_id`, `status`,
  `language_code`) benefit from indexes in PostgreSQL; add explicit indexes
  before large-scale production use.

## Seed data

`DemoDataSeeder` runs when `archivemind.demo.enabled=true`. It creates roles,
demo users, languages, collections, artefacts, assets, document versions,
OCR results, metadata, provenance, acquisitions, integrity checks, preservation
tasks, restoration requests, and access policies. Seed data is synthetic.
