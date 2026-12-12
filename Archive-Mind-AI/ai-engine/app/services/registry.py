from app import config

MODELS = [
    {
        "name": "hashing-ngram-embeddings",
        "version": "hashing-baseline-v1",
        "task": "semantic_embeddings",
        "status": "baseline",
        "production_validated": False,
        "description": "Deterministic feature-hashing vectoriser (word + character n-grams, 384 dims, L2 normalised).",
        "evaluation": "Deterministic and reproducible; suitable for demo retrieval only. Not a learned language model.",
    },
    {
        "name": "keyword-document-classifier",
        "version": "keyword-baseline-v1",
        "task": "document_classification",
        "status": "baseline",
        "production_validated": False,
        "description": "Transparent keyword scoring over document types.",
        "evaluation": "Explainable but low recall for unseen vocabulary; requires a curated labelled corpus for production.",
    },
    {
        "name": "script-and-stopword-language-detector",
        "version": "lang-baseline-v1",
        "task": "language_detection",
        "status": "baseline",
        "production_validated": False,
        "description": "Unicode script detection plus Latin stop-word scoring.",
        "evaluation": "Reliable for script identification, approximate for closely related Latin languages.",
    },
    {
        "name": "pattern-extractive-metadata",
        "version": "metadata-baseline-v1",
        "task": "metadata_extraction",
        "status": "baseline",
        "production_validated": False,
        "description": "Regex and pattern extraction of dates, labels and candidate entities.",
        "evaluation": "Only returns patterns present in the text; never asserts historical facts.",
    },
    {
        "name": "frequency-extractive-summarizer",
        "version": "summarize-baseline-v1",
        "task": "summarization",
        "status": "baseline",
        "production_validated": False,
        "description": "Frequency-based extractive sentence ranking.",
        "evaluation": "Faithful (extractive) but not abstractive; quality depends on source readability.",
    },
    {
        "name": "cosine-similarity",
        "version": "similarity-baseline-v1",
        "task": "similarity_search",
        "status": "baseline",
        "production_validated": False,
        "description": "Cosine similarity over hashing embeddings.",
        "evaluation": "Lexical/structural similarity only; no semantic world knowledge.",
    },
    {
        "name": "tesseract-ocr",
        "version": "system",
        "task": "ocr",
        "status": "optional-dependency",
        "production_validated": False,
        "description": "Real OCR when the Tesseract binary and pytesseract are installed.",
        "evaluation": "Requires per-language traineddata and human review; degraded on handwriting.",
    },
    {
        "name": "trocr-handwriting",
        "version": "microsoft/trocr-base-handwritten",
        "task": "handwriting_recognition",
        "status": "optional-dependency",
        "production_validated": False,
        "description": "Optional TrOCR transformer model for handwriting.",
        "evaluation": "Not bundled; must be downloaded and evaluated on domain samples before use.",
    },
]


def models_payload() -> dict:
    return {
        "family": config.MODEL_FAMILY,
        "production_validated": config.PRODUCTION_VALIDATED,
        "models": MODELS,
        "warning": "All bundled engines are baselines for demonstration. AI output is not evidence of authenticity.",
    }
