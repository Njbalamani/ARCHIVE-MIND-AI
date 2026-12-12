# Search and Retrieval

## Index model

`search_index_record` stores one row per searchable unit: artefact metadata,
collection descriptions, document text, and corrected transcriptions. Each row
contains a title, body, language code, normalised tokens, optional embedding,
and foreign keys back to the source entities.

```mermaid
flowchart LR
    ART[Artefact] --> IDX[Search index]
    COL[Collection] --> IDX
    DOC[Transcription] --> IDX
    IDX --> FT[Full-text search]
    IDX --> SEM[Semantic search]
    FT --> RANK[Score and sort]
    SEM --> COS[Cosine similarity]
    RANK --> ACL[Visibility filter]
    COS --> ACL
    ACL --> RES[Results]
```

## Indexing

Indexing occurs when:

- demo data is seeded;
- an artefact or collection is created or updated;
- a transcription is stored or corrected;
- an operator calls `POST /api/search/reindex`.

Tokenisation lowercases text, strips punctuation, removes common stop words,
and stores the remaining tokens. The embedding is computed from the same
normalised text.

## Full-text search

`GET /api/search?q=...&mode=fulltext` scores rows by term overlap, weighting
title matches above body matches. Results are filtered for visibility before
being returned. The response includes query, mode, and ranked results with
source identifiers.

## Semantic search

`GET /api/search?q=...&mode=semantic` requests an embedding from the AI engine,
compares it against stored embeddings with cosine similarity, and ranks the
results. The engine label (`hashing-baseline-embeddings`) is included so
consumers understand the mechanism.

Because the baseline embedding is lexical, semantic search improves tolerance to
partial token matches but does not understand unseen synonyms. This limitation
is documented rather than hidden.

## Similar artefacts

`GET /api/search/similar/{artifactId}` returns artefacts whose indexed
embeddings are closest to the target artefact. This supports collection
exploration and curatorial discovery.

## Ranking

| Signal | Weight |
|--------|--------|
| Title term overlap | higher |
| Body term overlap | normal |
| Cosine similarity | continuous 0..1 |
| Visibility | hard filter |

## Filters

Catalogue browsing supports `collectionId`, `type`, `language`, `q`, `page`,
and `size`. Visibility filtering is applied server-side regardless of client
input.

## Query processing

```mermaid
sequenceDiagram
    participant U as User
    participant B as Backend
    participant I as Index
    participant A as AI engine
    U->>B: GET /search?q=&mode=
    alt fulltext
        B->>I: Term scoring
    else semantic
        B->>A: POST /v1/embed
        A-->>B: vector
        B->>I: Cosine similarity
    end
    B->>B: Apply visibility
    B-->>U: Ranked results
```

## Caching

Semantic query embeddings can be cached through Redis when available. If Redis
is unreachable the backend falls back to an in-process cache; search remains
functional.

## Limitations

- No trained vector index or approximate nearest-neighbour structure; similarity
  is computed over stored vectors.
- No faceted search counts or highlighting in the API.
- No synonym expansion or learned re-ranking.
- Large corpora will require a dedicated search backend.
