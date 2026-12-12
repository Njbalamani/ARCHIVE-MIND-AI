# Document Processing

Document processing in ArchiveMind AI is split across the backend ingest service
and the AI engine. This directory documents the boundary and provides
verification entry points.

## Pipeline

1. Upload validation (size, extension) in `AssetService`.
2. SHA-256 hashing and content-addressed write in `StorageService`.
3. Asset and document version persistence.
4. Text acquisition through the AI engine or caller-supplied reference text.
5. Metadata suggestions, classification, and summarisation.
6. Indexing for lexical and semantic retrieval.

## Supported inputs

See `../docs/DOCUMENT_PROCESSING.md` for the full matrix. Images and PDFs are
the practical targets for OCR; audio and video transcription are planned.

## Verification

```powershell
powershell -ExecutionPolicy Bypass -File ..\tests\document-processing\ingest_integrity.ps1
```

The script uses an existing asset, loads its workspace, and runs an integrity
check. It skips when the backend is offline or no asset exists.
