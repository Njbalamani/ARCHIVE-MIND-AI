from fastapi.testclient import TestClient

from app import config
from app.main import app

client = TestClient(app)


def test_health_endpoint():
    response = client.get("/health")
    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "ok"
    assert body["production_validated"] is False
    assert "engines" in body
    assert "models" in body


def test_models_endpoint_lists_provenance():
    response = client.get("/api/v1/models")
    assert response.status_code == 200
    body = response.json()
    assert body["production_validated"] is False
    for model in body["models"]:
        assert "version" in model
        assert "production_validated" in model


def test_classify_endpoint():
    response = client.post("/api/v1/classify/document", json={"text": "A parchment codex folio with a colophon."})
    assert response.status_code == 200
    assert response.json()["label"] == "MANUSCRIPT"


def test_embeddings_endpoint():
    response = client.post("/api/v1/embeddings", json={"text": "archive manuscript"})
    assert response.status_code == 200
    body = response.json()
    assert body["dimension"] == 384
    assert len(body["embedding"]) == 384


def test_similarity_endpoint():
    payload = {
        "query": "silk road manuscript",
        "documents": [
            {"id": "a", "text": "manuscript trade silk road caravan"},
            {"id": "b", "text": "quantum chemistry molecular orbital"},
        ],
    }
    response = client.post("/api/v1/search/similar", json=payload)
    assert response.status_code == 200
    assert response.json()["results"][0]["id"] == "a"


def test_ocr_without_engine_is_honest():
    # 1x1 PNG
    png = bytes.fromhex(
        "89504e470d0a1a0a0000000d49484452000000010000000108060000001f15c489"
        "0000000d4944415478da63fcffff3f0300050001a5f645400000000049454e44ae426082"
    )
    response = client.post(
        "/api/v1/ocr/extract",
        files={"file": ("scan.png", png, "image/png")},
    )
    assert response.status_code == 200
    body = response.json()
    assert body["production_validated"] is False
    if not config.real_ocr_available():
        assert body["available"] is False
        assert body["engine"] == "unavailable"
        assert body["warnings"]


def test_ocr_reference_ground_truth():
    png = bytes.fromhex(
        "89504e470d0a1a0a0000000d49484452000000010000000108060000001f15c489"
        "0000000d4944415478da63fcffff3f0300050001a5f645400000000049454e44ae426082"
    )
    response = client.post(
        "/api/v1/ocr/extract",
        files={"file": ("scan.png", png, "image/png")},
        data={"ground_truth": "Date: 1888\nA demo transcription."},
    )
    assert response.status_code == 200
    body = response.json()
    if not config.real_ocr_available():
        assert body["text"] == "Date: 1888\nA demo transcription."
        assert body["human_reference"] is True
