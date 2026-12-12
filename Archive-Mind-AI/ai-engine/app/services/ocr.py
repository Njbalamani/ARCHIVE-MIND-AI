import io
import time

from app import config
from app.services import language as language_service


def _tess_lang(code: str | None) -> str:
    if not code:
        return "eng"
    return config.OCR_LANG_MAP.get(code.lower(), code)


def run(image_bytes: bytes, filename: str | None, content_type: str | None,
        language: str | None = None, ground_truth: str | None = None) -> dict:
    start = time.perf_counter()
    warnings: list[str] = []
    status = config.engine_status()

    if config.real_ocr_available():
        try:
            import pytesseract
            from PIL import Image

            image = Image.open(io.BytesIO(image_bytes))
            tess_lang = _tess_lang(language)
            text = pytesseract.image_to_string(image, lang=tess_lang)
            data = pytesseract.image_to_data(image, lang=tess_lang, output_type=pytesseract.Output.DICT)
            confidences = []
            regions = []
            for i, raw in enumerate(data.get("text", [])):
                cleaned = (raw or "").strip()
                if not cleaned:
                    continue
                try:
                    conf = float(data["conf"][i])
                except (TypeError, ValueError):
                    conf = -1
                if conf >= 0:
                    confidences.append(conf)
                regions.append({
                    "text": cleaned,
                    "x": data["x"][i], "y": data["y"][i],
                    "width": data["width"][i], "height": data["height"][i],
                })
            mean_conf = round(sum(confidences) / len(confidences) / 100, 4) if confidences else 0.0
            return {
                "available": True,
                "text": text.strip(),
                "confidence": mean_conf,
                "engine": "tesseract",
                "model_version": "tesseract-system",
                "processing_ms": round((time.perf_counter() - start) * 1000, 1),
                "regions": regions,
                "detected_language": language_service.detect(text),
                "human_reference": False,
                "production_validated": False,
                "warnings": warnings + ["Tesseract output requires human review before verification."],
            }
        except Exception as exc:  # pragma: no cover - depends on host
            warnings.append(f"Tesseract execution failed: {exc}")

    if ground_truth:
        warnings.append(
            "No OCR engine is installed. The returned text is the caller-supplied reference "
            "transcription, NOT machine recognition.")
        return {
            "available": True,
            "text": ground_truth,
            "confidence": 0.0,
            "engine": "reference-transcription",
            "model_version": "none",
            "processing_ms": round((time.perf_counter() - start) * 1000, 1),
            "regions": [],
            "detected_language": language_service.detect(ground_truth),
            "human_reference": True,
            "production_validated": False,
            "warnings": warnings,
        }

    if content_type and "pdf" in content_type:
        warnings.append("PDF rasterisation requires pdf2image/Poppler, which is not installed.")
    warnings.append(
        "OCR engine unavailable. Install the Tesseract binary and pytesseract for real OCR, "
        "or supply a reference transcription for workflow testing.")
    return {
        "available": False,
        "text": "",
        "confidence": 0.0,
        "engine": "unavailable",
        "model_version": "none",
        "processing_ms": round((time.perf_counter() - start) * 1000, 1),
        "regions": [],
        "detected_language": None,
        "human_reference": False,
        "production_validated": False,
        "engines": status,
        "warnings": warnings,
    }
