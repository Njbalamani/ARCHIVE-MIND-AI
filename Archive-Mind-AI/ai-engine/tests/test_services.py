from app.services import classify, embeddings, language, metadata, similarity, summarize


def test_embeddings_are_deterministic():
    text = "manuscript trade caravan samarkand"
    assert embeddings.embed_text(text) == embeddings.embed_text(text)
    assert len(embeddings.embed_text(text)) == embeddings.DIM


def test_embeddings_related_closer_than_unrelated():
    query = "manuscript trade caravan silk road"
    related = "caravan trade manuscript along the silk road"
    unrelated = "quantum chromodynamics lattice gauge theory"
    sim_related = embeddings.cosine(embeddings.embed_text(query), embeddings.embed_text(related))
    sim_unrelated = embeddings.cosine(embeddings.embed_text(query), embeddings.embed_text(unrelated))
    assert sim_related > sim_unrelated
    assert sim_related > 0.3


def test_classify_manuscript():
    result = classify.classify("This illuminated folio on parchment was copied by a scribe with a colophon.")
    assert result["label"] == "MANUSCRIPT"
    assert result["production_validated"] is False


def test_classify_map():
    result = classify.classify("A portolan chart showing latitude, longitude, harbour and compass lines.")
    assert result["label"] == "MAP"


def test_classify_empty_is_low_confidence():
    result = classify.classify("")
    assert result["label"] == "OTHER"
    assert result["confidence"] <= 0.3


def test_language_english():
    result = language.detect("This is a letter and the manuscript is in the archive for the researcher.")
    assert result["code"] == "en"


def test_language_arabic_script():
    result = language.detect("هذا نص عربي قديم من مكتبة")
    assert result["code"] in {"ar", "fa"}
    assert result["rtl"] is True


def test_language_german():
    result = language.detect("Der Mann und die Frau sind mit dem Buch in der Bibliothek und das ist gut.")
    assert result["code"] == "de"


def test_metadata_extracts_date_and_language():
    result = metadata.extract("Date: 1888-04-12\nPlace: Samarkand\nThe manuscript is in English.")
    keys = {field["key"] for field in result["fields"]}
    assert "date" in keys
    assert "language" in keys


def test_summarize_is_extractive():
    text = ("The caravan left Samarkand at dawn. The merchants carried silk and spices. "
            "They crossed the desert for twelve days. The route was dangerous but profitable. "
            "A scribe recorded the journey in a manuscript. The manuscript is preserved today.")
    result = summarize.summarize(text, max_sentences=2)
    assert result["available"] is True
    assert 1 <= len(result["sentences"]) <= 2
    assert result["production_validated"] is False


def test_similarity_ranks_relevant_first():
    docs = [
        {"id": "a", "text": "caravan trade manuscript silk road samarkand"},
        {"id": "b", "text": "quantum physics particle accelerator detector"},
    ]
    result = similarity.rank("manuscript trade silk road", docs)
    assert result["results"][0]["id"] == "a"
    assert result["production_validated"] is False
