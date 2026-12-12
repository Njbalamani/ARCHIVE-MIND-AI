import re
from collections import Counter

MODEL_VERSION = "lang-baseline-v1"
TOKEN_RE = re.compile(r"[^\W_]+", re.UNICODE)

SCRIPTS = [
    ("Arabic", "ar", range(0x0600, 0x0700)),
    ("Syriac", "syr", range(0x0700, 0x0750)),
    ("Hebrew", "he", range(0x0590, 0x0600)),
    ("Devanagari", "hi", range(0x0900, 0x0980)),
    ("Greek", "el", range(0x0370, 0x0400)),
    ("Cyrillic", "ru", range(0x0400, 0x0500)),
    ("Han", "zh", range(0x4E00, 0xA000)),
    ("HiraganaKatakana", "ja", range(0x3040, 0x3100)),
]

STOPWORDS = {
    "en": {"the", "and", "of", "to", "in", "that", "is", "was", "for", "with", "his", "her", "on", "by"},
    "fr": {"le", "la", "les", "des", "et", "du", "un", "une", "dans", "pour", "avec", "est", "sur", "que"},
    "de": {"der", "die", "das", "und", "von", "zu", "im", "ein", "eine", "mit", "ist", "auf", "dem", "des"},
    "it": {"il", "la", "le", "di", "che", "per", "con", "una", "un", "nel", "della", "dei", "sono"},
    "es": {"el", "la", "los", "las", "de", "del", "que", "y", "en", "por", "con", "una", "para"},
    "pt": {"o", "a", "os", "as", "de", "do", "da", "que", "e", "em", "por", "com", "uma"},
    "nl": {"de", "het", "een", "van", "en", "in", "op", "die", "dat", "met", "voor"},
    "la": {"et", "in", "est", "ad", "cum", "non", "qui", "quae", "de", "ex", "per", "ut"},
}

PERSIAN_MARKERS = {"از", "که", "این", "را", "با", "برای", "است"}


def _script_counts(text: str) -> Counter:
    counts = Counter()
    for ch in text:
        code = ord(ch)
        for name, lang, rng in SCRIPTS:
            if code in rng:
                counts[name] += 1
                break
    return counts


def detect(text: str) -> dict:
    text = text or ""
    letters = [c for c in text if c.isalpha()]
    total = max(len(letters), 1)
    scripts = _script_counts(text)
    result = {
        "available": True,
        "model_version": MODEL_VERSION,
        "production_validated": False,
        "confidence": 0.0,
        "alternatives": [],
        "warning": "Script + stop-word baseline; verify with a trained detector for research use.",
    }

    if scripts:
        script, fallback_lang = scripts.most_common(1)[0]
        ratio = round(sum(scripts.values()) / total, 3)
        result["script"] = script
        if script == "Arabic":
            has_persian = any(marker in text for marker in PERSIAN_MARKERS)
            lang = "fa" if has_persian else "ar"
            result.update({"code": lang, "name": "Persian" if lang == "fa" else "Arabic", "rtl": True})
        elif script == "Han":
            result.update({"code": "zh", "name": "Chinese", "rtl": False})
        elif script == "HiraganaKatakana":
            result.update({"code": "ja", "name": "Japanese", "rtl": False})
        elif script == "Devanagari":
            result.update({"code": "hi", "name": "Hindi/Sanskrit (Devanagari)", "rtl": False})
        elif script == "Greek":
            result.update({"code": "el", "name": "Greek", "rtl": False})
        elif script == "Cyrillic":
            result.update({"code": "ru", "name": "Russian", "rtl": False})
        elif script == "Hebrew":
            result.update({"code": "he", "name": "Hebrew", "rtl": True})
        elif script == "Syriac":
            result.update({"code": "syr", "name": "Syriac", "rtl": True})
        else:
            result.update({"code": fallback_lang, "name": fallback_lang, "rtl": False})
        result["confidence"] = min(0.55 + ratio * 0.4, 0.95)
        return result

    words = [w.lower() for w in TOKEN_RE.findall(text)]
    if not words:
        result.update({"code": "unknown", "name": "Unknown", "script": "unknown", "confidence": 0.0})
        return result
    word_set = Counter(words)
    scores = {}
    for lang, markers in STOPWORDS.items():
        scores[lang] = sum(word_set[w] for w in markers if w in word_set)
    ranked = sorted(scores.items(), key=lambda kv: kv[1], reverse=True)
    best, best_score = ranked[0]
    if best_score == 0:
        result.update({"code": "unknown", "name": "Unknown", "script": "Latin", "confidence": 0.2})
        return result
    names = {"en": "English", "fr": "French", "de": "German", "it": "Italian",
             "es": "Spanish", "pt": "Portuguese", "nl": "Dutch", "la": "Latin"}
    result.update({"code": best, "name": names.get(best, best), "script": "Latin"})
    total_score = sum(s for _, s in ranked) or 1
    result["confidence"] = round(min(0.35 + (best_score / total_score) * 0.6, 0.95), 3)
    result["alternatives"] = [
        {"code": code, "score": score} for code, score in ranked[1:4] if score > 0
    ]
    return result
