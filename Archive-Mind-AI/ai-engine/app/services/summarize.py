import re
from collections import Counter

MODEL_VERSION = "summarize-baseline-v1"
SENTENCE_RE = re.compile(r"(?<=[.!?])\s+")
WORD_RE = re.compile(r"[^\W_]+", re.UNICODE)

STOPWORDS = {
    "the", "a", "an", "and", "or", "of", "to", "in", "on", "for", "with", "is", "are",
    "was", "were", "be", "been", "this", "that", "these", "those", "as", "at", "by",
    "it", "its", "from", "which", "who", "not", "but", "has", "have", "had",
}


def summarize(text: str, max_sentences: int = 5) -> dict:
    text = (text or "").strip()
    if not text:
        return {
            "available": True,
            "summary": "",
            "model_version": MODEL_VERSION,
            "production_validated": False,
            "warning": "No text supplied.",
        }
    paragraphs = text.replace("\n", " ").strip()
    sentences = [s.strip() for s in SENTENCE_RE.split(paragraphs) if s.strip()]
    if len(sentences) <= max_sentences:
        summary = " ".join(sentences)
        return {
            "available": True,
            "summary": summary,
            "sentences": sentences,
            "method": "extractive-frequency-baseline-v1",
            "model_version": MODEL_VERSION,
            "compression": 1.0,
            "production_validated": False,
            "warning": "Extractive baseline: sentences are selected verbatim from the source.",
        }

    words = [w.lower() for w in WORD_RE.findall(text) if w.lower() not in STOPWORDS]
    freq = Counter(words)
    if freq:
        top = freq.most_common(1)[0][1]
        weights = {w: c / top for w, c in freq.items()}
    else:
        weights = {}

    scored = []
    for index, sentence in enumerate(sentences):
        tokens = [w.lower() for w in WORD_RE.findall(sentence)]
        if not tokens:
            continue
        score = sum(weights.get(t, 0) for t in tokens) / (len(tokens) ** 0.5)
        scored.append((score, index, sentence))

    chosen = sorted(sorted(scored, key=lambda x: x[0], reverse=True)[:max_sentences], key=lambda x: x[1])
    summary = " ".join(sentence for _, _, sentence in chosen)
    compression = round(len(summary) / max(len(text), 1), 3)
    return {
        "available": True,
        "summary": summary,
        "sentences": [sentence for _, _, sentence in chosen],
        "method": "extractive-frequency-baseline-v1",
        "model_version": MODEL_VERSION,
        "compression": compression,
        "production_validated": False,
        "warning": "Extractive baseline: sentences are selected verbatim from the source. "
                   "Review before publishing derived descriptions.",
    }
