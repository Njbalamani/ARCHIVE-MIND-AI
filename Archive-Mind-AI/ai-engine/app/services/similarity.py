from app.services import embeddings

MODEL_VERSION = "similarity-baseline-v1"


def rank(query: str, documents: list[dict]) -> dict:
    query_vector = embeddings.embed_text(query or "")
    scored = []
    for doc in documents or []:
        doc_id = doc.get("id")
        text = doc.get("text") or doc.get("body") or ""
        vector = embeddings.embed_text(text)
        score = embeddings.cosine(query_vector, vector)
        scored.append({
            "id": doc_id,
            "title": doc.get("title") or (str(text)[:80] if text else None),
            "score": round(score, 5),
        })
    scored.sort(key=lambda item: item["score"], reverse=True)
    return {
        "available": True,
        "engine": "cosine-over-hashing-embeddings",
        "model_version": MODEL_VERSION,
        "embedding_model": embeddings.MODEL_VERSION,
        "dimension": embeddings.DIM,
        "considered": len(scored),
        "results": scored,
        "production_validated": False,
        "warning": "Similarity is lexical/structural (hashing baseline), not learned semantic understanding.",
    }
