# Search Engine

Search is implemented inside the backend rather than as a separate service:

- `SearchIndexService` builds index rows for artefacts, collections, and
  transcriptions.
- `SearchService` performs lexical scoring and semantic cosine similarity.
- The AI engine produces 384-dimension hashing-baseline embeddings.
- Visibility filtering is applied server-side before results are returned.

## Reindex

```bash
# Authenticate
TOKEN=$(curl -s -X POST http://127.0.0.1:18090/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"ChangeMe!123"}' | jq -r .token)

# Rebuild the index
curl -X POST http://127.0.0.1:18090/api/search/reindex \
  -H "Authorization: Bearer $TOKEN"
```

PowerShell:

```powershell
$login = Invoke-RestMethod -Method Post -Uri http://127.0.0.1:18090/api/auth/login `
  -ContentType application/json -Body (@{username='admin';password='ChangeMe!123'} | ConvertTo-Json)
Invoke-RestMethod -Method Post -Uri http://127.0.0.1:18090/api/search/reindex `
  -Headers @{Authorization="Bearer $($login.token)"}
```

## Queries

```bash
curl "http://127.0.0.1:18090/api/search?q=manuscript&mode=fulltext"
curl "http://127.0.0.1:18090/api/search?q=heritage&mode=semantic"
curl "http://127.0.0.1:18090/api/search/similar/1"
```

See `../docs/SEARCH_AND_RETRIEVAL.md` for scoring, limitations, and the planned
vector-index path.
