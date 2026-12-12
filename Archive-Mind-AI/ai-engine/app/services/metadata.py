import re

from app.services import language

MODEL_VERSION = "metadata-baseline-v1"

YEAR_RE = re.compile(r"\b(1[0-9]{3}|20[0-9]{2})\b")
ISO_DATE_RE = re.compile(r"\b(\d{4}-\d{2}-\d{2})\b")
CENTURY_RE = re.compile(r"\b(\d{1,2})(?:st|nd|rd|th)?\s+century\b", re.IGNORECASE)
KV_RE = re.compile(r"^\s*([A-Z][A-Za-z _-]{1,40})\s*:\s*(.+?)\s*$", re.MULTILINE)
CAPS_RE = re.compile(r"\b([A-Z][a-z]+(?:\s+[A-Z][a-z]+){1,3})\b")


def extract(text: str) -> dict:
    text = text or ""
    fields = []
    seen = set()

    def add(key, value, confidence):
        key = key.strip().lower().replace(" ", "_")
        value = str(value).strip()
        if not value or (key, value) in seen:
            return
        seen.add((key, value))
        fields.append({"key": key, "value": value, "confidence": confidence})

    for match in ISO_DATE_RE.finditer(text):
        add("date", match.group(1), 0.9)
    for line in text.splitlines():
        kv = KV_RE.match(line)
        if kv:
            add(kv.group(1), kv.group(2), 0.7)
    for match in CENTURY_RE.finditer(text):
        add("century", f"{match.group(1)}th century", 0.6)
    years = YEAR_RE.findall(text)
    if years:
        add("year", sorted(set(years))[0], 0.6)

    caps = [c for c in CAPS_RE.findall(text) if not c.lower().startswith(("demo", "this", "key"))]
    for entity in sorted(set(caps))[:5]:
        add("candidate_entity", entity, 0.45)

    lang = language.detect(text)
    if lang.get("code") and lang["code"] != "unknown":
        add("language", lang["code"], round(float(lang.get("confidence", 0.3)), 2))

    words = len(text.split())
    add("word_count", words, 1.0)

    return {
        "available": True,
        "fields": fields,
        "model_version": MODEL_VERSION,
        "production_validated": False,
        "warning": "Pattern extraction only. Fields are candidates requiring human verification; "
                   "no historical fact is asserted by the AI.",
    }
