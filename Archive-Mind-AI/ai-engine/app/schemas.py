from pydantic import BaseModel, Field


class TextRequest(BaseModel):
    text: str = ""
    max_sentences: int = Field(default=5, ge=1, le=50)


class DocumentRef(BaseModel):
    id: str | int
    text: str = ""
    title: str | None = None


class SimilarityRequest(BaseModel):
    query: str = ""
    documents: list[DocumentRef] = Field(default_factory=list)
