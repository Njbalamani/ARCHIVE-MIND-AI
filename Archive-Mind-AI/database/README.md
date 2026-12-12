# Database

The relational schema is implemented with JPA entities in
`backend/src/main/java/com/archivemind/domain` and managed by Hibernate.

- Local: H2 file database in PostgreSQL compatibility mode.
- Docker: PostgreSQL 16.

## Quick access

```bash
# Local H2 console (profile local)
open http://127.0.0.1:18090/h2-console
# JDBC URL: jdbc:h2:file:./data/archivemind

# PostgreSQL inside Compose
docker compose exec postgres psql -U archivemind -d archivemind
```

## Files

| File | Purpose |
|------|---------|
| `schema-overview.sql` | Read-only reference queries for inspecting tables |
| `../docs/DATABASE_DESIGN.md` | Full entity and field documentation |

There is no migration tool. Review schema changes and capture them as migrations
before a production upgrade.
