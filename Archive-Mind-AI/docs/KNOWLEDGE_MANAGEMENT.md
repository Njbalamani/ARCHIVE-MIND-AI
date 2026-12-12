# Knowledge Management

## Knowledge model

ArchiveMind AI organises archival knowledge around four connected structures:

1. **Collections** provide curatorial grouping and a shared sensitivity and
   regional context.
2. **Artefacts** are the primary knowledge objects and carry descriptive,
   temporal, geographic, material, and linguistic attributes.
3. **Records** attach evidence and context: provenance events, acquisitions,
   preservation tasks, integrity checks, and restoration reviews.
4. **Index records** make artefacts, collections, and transcriptions searchable.

```mermaid
flowchart TB
    C[Collection] --> A[Artefact]
    A --> M[Descriptive metadata]
    A --> P[Provenance]
    A --> Q[Acquisitions]
    A --> D[Digital assets]
    D --> V[Document versions]
    V --> O[OCR / transcription]
    V --> X[Extracted metadata]
    A --> T[Preservation tasks]
    A --> R[Restoration tasks]
    A --> G[Access policies]
    A --> S[Search index]
```

## Categorisation

- Artefact type enumerates manuscripts, photographs, maps, audio, video,
  artwork, documents, artefacts, and other.
- Period labels plus numeric start and end years support both narrative and
  computational time views.
- Language codes link artefacts to the language reference table.
- Sensitivity and public visibility control catalogue exposure.

## Discovery workflows

### Curated discovery

Curators browse collections, inspect artefact detail, review related assets, and
open document workspaces to read or correct transcriptions.

### Research discovery

Researchers search lexically or semantically, follow similar-artefact
suggestions, inspect provenance and acquisitions, and use the global timeline to
place items in context.

### Preservation discovery

Preservation staff review the summary, open tasks, integrity results, and
restoration queue, then record interventions.

## Relationships and evidence

Provenance records carry a verification status (`UNVERIFIED`, `DOCUMENTED`,
`VERIFIED`, `DISPUTED`). This separates assertions from verified evidence.
Acquisitions record source, date, value, and documentation, which supports due
diligence and legal provenance research.

## Metadata as knowledge

Extracted metadata is stored with a confidence, source, and verified flag.
Suggested values never silently replace curated values; they remain reviewable
records tied to a document version.

## Audit as organisational memory

Privileged changes produce audit entries with actor, action, entity, detail, IP
address, and timestamp. This provides a traceable organisational memory of
catalogue and preservation activity.

## Knowledge graph status

A formal RDF/OWL knowledge graph and SPARQL endpoint are **planned**. The
current implementation provides a relational relationship graph that supports
the workflows described above, exposed through REST rather than graph query.

## Limitations

- No controlled vocabulary service or authority-file reconciliation.
- No cross-institution linked-data export.
- No automatic entity resolution across collections.
- No full-text highlighting or citation graph.
