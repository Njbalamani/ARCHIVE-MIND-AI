# AI service & evaluation

The AI microservice is intentionally **baseline and inspectable**. It never claims authenticity,
and every response carries availability and warning metadata.

## Endpoints

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/health` | Service status, engines, capabilities, warning |
| GET | `/api/v1/models` | Model registry with versions and limitations |
| POST | `/api/v1/ocr/extract` | Multipart `file`, optional `language`, `ground_truth` |
| POST | `/api/v1/ocr/handwriting` | Multipart `file` (requires TrOCR) |
| POST | `/api/v1/classify/document` | `{text}` → label + confidence + scores |
| POST | `/api/v1/metadata/extract` | `{text}` → candidate fields with confidence |
| POST | `/api/v1/language/detect` | `{text}` → language/script/confidence |
| POST | `/api/v1/embeddings` | `{text}` → 384-dim hashing embedding |
| POST | `/api/v1/summarize` | `{text,max_sentences}` → extractive summary |
| POST | `/api/v1/search/similar` | `{query,documents}` → cosine ranking |

## Engines

| Capability | Implementation | Status |
|-----------|----------------|--------|
| Embeddings | hashing n-gram vectors (384-dim) | always available |
| Classification | keyword/score baseline | always available |
| Language | script + stopword heuristics | always available |
| Metadata | regex/pattern extraction | always available |
| Summarisation | sentence frequency | always available |
| OCR | Tesseract via pytesseract | requires binary + Python package |
| Handwriting | TrOCR | requires torch + transformers + weights |

`GET /health` reports each dependency under `engines` and sets
`production_validated: false`. When OCR is unavailable, callers can pass a curator-supplied
`ground_truth`; the result is labelled `reference-transcription` and confidence `0.0` so it can
never be confused with machine recognition.

## Enabling real engines

- **OCR**: install the Tesseract binary (Windows/Ubuntu) and `pip install pytesseract`; the
  bundled Docker image already does both. Language packs extend coverage.
- **Handwriting**: `pip install -r requirements-ml.txt` (torch, transformers) and allow model
  weights to download. The API reports `available=false` until then.
- **Production embeddings**: replace the hashing encoder with a sentence-transformer, keep the
  same response contract, and re-index. Update `production_validated` only after evaluation.

## Evaluation approach

This reference build ships deterministic unit/API tests (18 passing) covering:

- embedding determinism, dimensionality and normalization;
- language detection for Latin/Cyrillic/Arabic/Devanagari samples;
- classification labels and confidence bounds;
- metadata extraction of dates, references and named entities;
- summarisation length and fallback behaviour;
- similarity ordering and empty-input handling;
- OCR behaviour with and without Tesseract / ground truth;
- all HTTP endpoints through FastAPI `TestClient`.

**Not performed here**: large-corpus OCR CER/WER benchmarks, transformer retrieval recall@k,
or handwriting accuracy. Those require datasets and real engines and must be done before any
claim of production accuracy. The UI and API copy reflect this.

## Safety & governance

- AI output is advisory; verification is a separate, audited human action.
- Payloads expose `available`, `confidence`, `warnings`, `engine`, `model_version`.
- No generative claims about authenticity, authorship or value.
- Text sent to the service stays local in this deployment (no external API calls).
