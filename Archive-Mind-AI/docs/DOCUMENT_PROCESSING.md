# Document Processing

## Supported inputs

Assets are accepted as multipart uploads. The backend enforces a 200 MB limit
and a blocklist of executable and script extensions. MIME type determines the
asset kind:

| Kind | Detection |
|------|-----------|
| IMAGE | `image/*` |
| AUDIO | `audio/*` |
| VIDEO | `video/*` |
| DOCUMENT | `text/*`, PDF, Word, OpenDocument, XML, JSON |
| MODEL_3D | `model/*`, glTF, GLB |
| OTHER | anything else that is not blocked |

Images, PDFs, and text-like documents are the primary targets for the current
processing pipeline. Audio/video transcription is **planned**, not implemented.

## Ingestion workflow

```mermaid
flowchart TD
    A[Client upload] --> B[Size and extension validation]
    B -->|reject| E[413 / 415 error]
    B -->|accept| C[Compute SHA-256 while streaming]
    C --> D[Write content-addressed object]
    D --> F[Persist asset row]
    F --> G[Create initial document version]
    G --> H[Index text if available]
    H --> I[Return asset JSON]
```

### Validation

- Maximum request size: configured at 200 MB for a file and 210 MB for the
  request.
- Blocked extensions prevent upload of executable and script content.
- Empty or missing files are rejected.
- Content type is recorded as supplied and used only for classification; the
  hash, not the filename, identifies stored bytes.

### Storage

`StorageService` places objects under the configured root using the SHA-256
digest. Re-uploading identical bytes resolves to the same object, which gives
deduplication and stable integrity evidence.

### Versioning

Each asset receives a document version. New transcriptions and corrections
update the version status rather than overwriting the original bytes.

## Extraction and transformation

| Step | Implementation | Notes |
|------|----------------|-------|
| Text extraction | AI engine OCR for images/PDFs when Tesseract is present | Otherwise caller may supply ground-truth text |
| Reference transcription | `groundTruth` request parameter | Stored with engine `reference-transcription` and confidence 0 |
| Metadata extraction | AI engine heuristic suggestions | Persisted as unverified fields |
| Classification | AI engine keyword rules | Advisory only |
| Summarisation | Extractive summary of latest transcript | Requires an existing transcript |
| Indexing | Normalised tokens and embedding | Stored in `search_index_record` |

## OCR workflow

```mermaid
sequenceDiagram
    participant U as User
    participant B as Backend
    participant S as Storage
    participant A as AI engine
    U->>B: POST /assets/{id}/transcribe
    alt groundTruth supplied
        B->>B: Store reference transcription
    else no ground truth
        B->>S: Read bytes
        B->>A: POST /v1/ocr
        A-->>B: text or unavailable
    end
    B->>B: Create version, OCR row, metadata, index
    B-->>U: Workspace JSON with warnings
```

Human correction is applied through `/api/ocr/{ocrId}/correct`, which updates
the OCR text, marks the version `HUMAN_CORRECTED`, and re-indexes the corrected
text. Verification via `/api/assets/{id}/verify` marks the version
`HUMAN_VERIFIED` and verifies its metadata.

## Failure handling

- Unsupported type: HTTP 415.
- Oversized upload: HTTP 413.
- AI engine unavailable: the backend returns a controlled error or stores the
  reference path with warnings; it never invents OCR text.
- Missing transcript for summarisation: HTTP 404 with a clear message.
- Corrupt or missing stored object: integrity check fails and the mismatch is
  recorded.

## Formats not yet processed

- Audio and video transcription.
- Multi-page PDF layout analysis and region-level OCR export.
- IIIF manifests and deep-zoom tiles.
- Office document structural extraction beyond treating them as documents.

These are tracked as planned capabilities in
[PROJECT_OVERVIEW.md](PROJECT_OVERVIEW.md).
