from fastapi import FastAPI, File, Form, UploadFile
from fastapi.middleware.cors import CORSMiddleware

from app import __version__, config
from app.schemas import SimilarityRequest, TextRequest
from app.services import classify, embeddings, language, metadata, registry, similarity, summarize
from app.services import handwriting as handwriting_service
from app.services import ocr as ocr_service

app = FastAPI(
    title="ArchiveMind AI",
    version=__version__,
    description="Digital heritage document intelligence microservice (baseline engines, honest provenance).",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.get("/")
def root():
    return {
        "service": config.APP_NAME,
        "version": __version__,
        "docs": "/docs",
        "health": "/health",
        "production_validated": config.PRODUCTION_VALIDATED,
        "warning": "Reference implementation. AI output is not evidence of authenticity.",
    }


@app.get("/health")
def health():
    engines = config.engine_status()
    return {
        "status": "ok",
        "service": config.APP_NAME,
        "version": __version__,
        "model_family": config.MODEL_FAMILY,
        "production_validated": config.PRODUCTION_VALIDATED,
        "engines": engines,
        "models": [m["name"] for m in registry.MODELS],
        "capabilities": {
            "ocr": config.real_ocr_available(),
            "handwriting": bool(engines["torch"] and engines["transformers"]),
            "classification": True,
            "language_detection": True,
            "metadata_extraction": True,
            "embeddings": True,
            "summarization": True,
            "similarity_search": True,
        },
        "warning": "Baseline engines only. OCR/handwriting require optional engines; "
                   "never treat AI output as verified or as proof of authenticity.",
    }


@app.get("/api/v1/models")
def models():
    return registry.models_payload()


@app.post("/api/v1/ocr/extract")
async def ocr_extract(file: UploadFile = File(...),
                      language: str | None = Form(default=None),
                      ground_truth: str | None = Form(default=None)):
    data = await file.read()
    return ocr_service.run(data, file.filename, file.content_type, language, ground_truth)


@app.post("/api/v1/ocr/handwriting")
async def ocr_handwriting(file: UploadFile = File(...)):
    data = await file.read()
    return handwriting_service.recognize(data, file.filename)


@app.post("/api/v1/classify/document")
def classify_document(req: TextRequest):
    return classify.classify(req.text)


@app.post("/api/v1/language/detect")
def detect_language(req: TextRequest):
    return language.detect(req.text)


@app.post("/api/v1/metadata/extract")
def extract_metadata(req: TextRequest):
    return metadata.extract(req.text)


@app.post("/api/v1/embeddings")
def create_embedding(req: TextRequest):
    return embeddings.embed(req.text)


@app.post("/api/v1/summarize")
def summarize_text(req: TextRequest):
    return summarize.summarize(req.text, req.max_sentences)


@app.post("/api/v1/search/similar")
def search_similar(req: SimilarityRequest):
    return similarity.rank(req.query, [doc.model_dump() for doc in req.documents])
