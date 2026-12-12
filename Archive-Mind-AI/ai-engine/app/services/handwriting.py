from app import config


def recognize(image_bytes: bytes, filename: str | None = None) -> dict:
    status = config.engine_status()
    if not (status["torch"] and status["transformers"]):
        return {
            "available": False,
            "text": "",
            "confidence": 0.0,
            "engine": "unavailable",
            "model_name": "microsoft/trocr-base-handwritten",
            "model_version": "trocr-base-handwritten",
            "production_validated": False,
            "engines": status,
            "warnings": [
                "Handwriting recognition requires PyTorch + transformers and model weights, which are not bundled.",
                "Do not treat any returned text as recognized handwriting until a validated model is installed.",
            ],
        }
    return {
        "available": False,
        "text": "",
        "confidence": 0.0,
        "engine": "trocr-code-path",
        "model_name": "microsoft/trocr-base-handwritten",
        "model_version": "trocr-base-handwritten",
        "production_validated": False,
        "engines": status,
        "warnings": [
            "TrOCR libraries are present but model weights are intentionally not auto-downloaded.",
            "Provide validated local weights and extend app/services/handwriting.py before production use.",
        ],
    }
