import re

MODEL_VERSION = "keyword-baseline-v1"

KEYWORDS = {
    "MANUSCRIPT": ["manuscript", "folio", "parchment", "vellum", "scribe", "colophon", "illuminated", "codex", "scroll"],
    "LETTER": ["dear", "sincerely", "letter", "correspondence", "yours", "envelope", "postmark"],
    "MAP": ["map", "chart", "survey", "latitude", "longitude", "routes", "harbour", "compass", "cartograph"],
    "PHOTOGRAPH": ["photograph", "gelatin silver", "print", "negative", "exposure", "camera", "plate"],
    "NEWSPAPER": ["newspaper", "gazette", "editorial", "headline", "column", "classified", "press"],
    "LEGAL_DOCUMENT": ["deed", "contract", "notary", "agreement", "court", "statute", "affidavit", "clause"],
    "CERTIFICATE": ["certificate", "certify", "award", "diploma", "seal", "attest"],
    "DIARY": ["diary", "journal", "entry", "today", "yesterday", "personal notes"],
    "POSTCARD": ["postcard", "wish you were here", "stamp", "postal"],
}

WORD_RE = re.compile(r"[^\W_]+", re.UNICODE)


def classify(text: str) -> dict:
    text = text or ""
    lowered = text.lower()
    words = WORD_RE.findall(lowered)
    scores = {}
    evidence = {}
    for label, keywords in KEYWORDS.items():
        hits = [kw for kw in keywords if kw in lowered]
        score = len(hits) * 1.0
        if score > 0:
            scores[label] = score
            evidence[label] = hits[:6]
    total = sum(scores.values())
    if total == 0:
        return {
            "available": True,
            "label": "OTHER",
            "confidence": 0.2 if words else 0.0,
            "ranking": [{"label": "OTHER", "score": 1.0}],
            "evidence": {},
            "model_version": MODEL_VERSION,
            "production_validated": False,
            "warning": "No keyword evidence found; review the document manually. This is not a trained classifier.",
        }
    ranking = sorted(scores.items(), key=lambda kv: kv[1], reverse=True)
    top_label, top_score = ranking[0]
    confidence = round(min(0.3 + (top_score / total) * 0.6, 0.95), 3)
    return {
        "available": True,
        "label": top_label,
        "confidence": confidence,
        "ranking": [{"label": label, "score": round(score / total, 3)} for label, score in ranking],
        "evidence": evidence,
        "model_version": MODEL_VERSION,
        "production_validated": False,
        "warning": "Keyword baseline for triage only; verify document type with a curator.",
    }
