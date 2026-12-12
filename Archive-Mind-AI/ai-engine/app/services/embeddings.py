import hashlib
import math
import re

DIM = 384
MODEL_VERSION = "hashing-baseline-v1"
TOKEN_RE = re.compile(r"[^\W_]+", re.UNICODE)


def _tokens(text: str):
    lowered = (text or "").lower()
    words = TOKEN_RE.findall(lowered)
    grams = []
    for word in words:
        padded = f"#{word}#"
        for n in (3, 4):
            for i in range(0, max(len(padded) - n + 1, 0)):
                grams.append(padded[i:i + n])
    return words, grams


def _bucket(token: str):
    digest = hashlib.blake2b(token.encode("utf-8"), digest_size=8).digest()
    value = int.from_bytes(digest, "big")
    index = value % DIM
    sign = 1.0 if (value >> 63) & 1 == 0 else -1.0
    return index, sign


def embed_text(text: str) -> list[float]:
    vector = [0.0] * DIM
    words, grams = _tokens(text or "")
    for word in words:
        index, sign = _bucket("w:" + word)
        vector[index] += sign * 1.0
    for gram in grams:
        index, sign = _bucket("g:" + gram)
        vector[index] += sign * 0.5
    norm = math.sqrt(sum(v * v for v in vector))
    if norm > 0:
        vector = [round(v / norm, 8) for v in vector]
    return vector


def embed(text: str) -> dict:
    vector = embed_text(text or "")
    return {
        "available": True,
        "model_name": "hashing-ngram-embeddings",
        "model_version": MODEL_VERSION,
        "dimension": DIM,
        "normalized": True,
        "token_count": len(TOKEN_RE.findall(text or "")),
        "embedding": vector,
        "production_validated": False,
        "warning": "Feature-hashing baseline; similarity is lexical/structural, not learned semantics.",
    }


def cosine(a: list[float], b: list[float]) -> float:
    n = min(len(a), len(b))
    if n == 0:
        return 0.0
    dot = sum(a[i] * b[i] for i in range(n))
    na = math.sqrt(sum(a[i] * a[i] for i in range(n)))
    nb = math.sqrt(sum(b[i] * b[i] for i in range(n)))
    if na == 0 or nb == 0:
        return 0.0
    return dot / (na * nb)
