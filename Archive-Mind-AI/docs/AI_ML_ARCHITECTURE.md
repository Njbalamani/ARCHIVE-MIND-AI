# AI/ML Architecture

## Design principle

The AI engine is a deterministic, inspectable baseline. It never claims a
capability it does not have. `PRODUCTION_VALIDATED` is `False` and every
response carries the engine label and warnings. This makes the platform useful
for demonstrating workflow integration while remaining honest about model
quality.

## Engines

```mermaid
flowchart TB
    REQ[Request] --> ROUTER[FastAPI routers]
    ROUTER --> REG[Capability registry]
    ROUTER --> LANG[Language detection]
    ROUTER --> OCR[OCR adapter]
    ROUTER --> HW[Handwriting adapter]
    ROUTER --> CLS[Classification]
    ROUTER --> META[Metadata suggestion]
    ROUTER --> SUM[Summarisation]
    ROUTER --> EMB[Embedding]
    ROUTER --> SIM[Cosine similarity]
    OCR --> TESS{Tesseract + pytesseract?}
    TESS -->|yes| REAL[OCR text]
    TESS -->|no| UNAVAIL[available=false + warning]
    HW --> TORCH{Torch model present?}
    TORCH -->|yes| HWR[Handwriting text]
    TORCH -->|no| UNAVAIL
```

| Capability | Implementation | Output |
|------------|----------------|--------|
| Language detection | Script ranges, diacritics, stop-word scoring | code, confidence, alternatives |
| OCR | Tesseract via `pytesseract` when installed | text, confidence, warnings, engine |
| Handwriting | Optional Torch/Transformer adapter | text or explicit unavailable |
| Classification | Weighted keyword rules | type, confidence, rationale |
| Metadata | Regex and heuristic field extraction | key/value/confidence list |
| Summarisation | Sentence scoring and selection | summary, selected sentences |
| Embeddings | Feature hashing into 384 dimensions | unit-normalised vector |
| Similarity | Cosine similarity | score, ranked matches |

## Inference pipeline

```mermaid
sequenceDiagram
    participant B as Backend
    participant A as AI engine
    participant O as OCR library
    B->>A: POST /v1/ocr (bytes, language)
    A->>A: Validate input and language
    A->>A: Check capability registry
    alt Tesseract available
        A->>O: image_to_string
        O-->>A: raw text
        A->>A: normalise, measure confidence
        A-->>B: status=ok, text, warnings=[]
    else unavailable
        A-->>B: status=unavailable, available=false, warning
    end
```

## Embeddings

The baseline embedding converts normalised tokens into hashed dimensions:

1. lowercase and normalise Unicode;
2. split on non-alphanumeric characters;
3. hash each token with a stable hash;
4. increment the target dimension with a signed weight;
5. apply sublinear term-frequency scaling;
6. L2-normalise the vector.

This produces deterministic 384-dimension vectors suitable for cosine
similarity. It is not a trained semantic encoder: synonyms with no shared
tokens are not close. The API labels the engine
`hashing-baseline-embeddings`.

## Backend integration

`AiClient` calls the engine with a configurable base URL and timeout. Failures
are converted into safe fallbacks rather than fabricated results. The health
endpoint is surfaced publicly at `/api/system/ai-health`.

## Training and data

No model training is performed in this repository. There is no bundled training
dataset, no fine-tuning pipeline, and no downloaded weights. Optional heavy
runtimes are listed in `ai-engine/requirements-ml.txt` and are intentionally
not installed in the base container.

## Evaluation

`ai-engine/tests` contains contract tests for:

- health response structure and capability truthfulness;
- language detection determinism;
- OCR unavailable path;
- handwriting unavailable path;
- classification output bounds;
- metadata structure;
- summarisation length and non-empty input handling;
- embedding dimension and normalisation;
- similarity symmetry and range.

Run with:

```bash
cd ai-engine
python -m pytest -q
```

## Limitations

- No production-validated OCR or handwriting accuracy.
- No trained language identification for low-resource languages.
- No abstractive summarisation.
- No semantic model with world knowledge.
- No confidence calibration against ground truth.
- Outputs must be reviewed by qualified archival staff.
