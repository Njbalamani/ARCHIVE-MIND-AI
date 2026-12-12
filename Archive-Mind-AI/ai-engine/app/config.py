import os
import shutil

APP_NAME = "archivemind-ai"
APP_VERSION = "1.0.0"
MODEL_FAMILY = "archivemind-baseline"
PRODUCTION_VALIDATED = False

# Optional heavy engines are detected at runtime; the service never pretends
# they are present. Real OCR is used only when both the binary and library exist.
OCR_LANG_MAP = {
    "en": "eng", "fr": "fra", "de": "deu", "it": "ita", "es": "spa",
    "pt": "por", "nl": "nld", "la": "lat", "el": "ell", "ar": "ara",
    "fa": "fas", "he": "heb", "zh": "chi_sim", "ru": "rus", "hi": "hin",
}


def optional_import(name: str):
    try:
        return __import__(name)
    except Exception:
        return None


def engine_status() -> dict:
    pytesseract = optional_import("pytesseract")
    torch = optional_import("torch")
    transformers = optional_import("transformers")
    cv2 = optional_import("cv2")
    easyocr = optional_import("easyocr")
    return {
        "tesseract_binary": shutil.which("tesseract") is not None,
        "pytesseract": pytesseract is not None,
        "opencv": cv2 is not None,
        "torch": torch is not None,
        "transformers": transformers is not None,
        "easyocr": easyocr is not None,
        "forced_engine": os.getenv("ARCHIVEMIND_OCR_ENGINE", "auto"),
    }


def real_ocr_available() -> bool:
    status = engine_status()
    return bool(status["tesseract_binary"] and status["pytesseract"])
