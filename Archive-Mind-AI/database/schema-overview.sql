-- Read-only inspection queries for ArchiveMind AI (PostgreSQL syntax).
-- The authoritative schema is defined by the JPA entities.

-- Tables
SELECT table_name
FROM information_schema.tables
WHERE table_schema = 'public'
ORDER BY table_name;

-- Catalogue summary
SELECT c.code, c.name, COUNT(a.id) AS artifacts
FROM collection c
LEFT JOIN artifact a ON a.collection_id = c.id
GROUP BY c.code, c.name
ORDER BY c.code;

-- Assets without a passing integrity check
SELECT a.id, a.original_name, a.sha256
FROM digital_asset a
LEFT JOIN integrity_check i ON i.asset_id = a.id AND i.passed = true
WHERE i.id IS NULL;

-- Transcript status distribution
SELECT transcript_status, COUNT(*) AS versions
FROM document_version
GROUP BY transcript_status
ORDER BY versions DESC;

-- Recent audit activity
SELECT created_at, actor, action, entity_type, entity_id
FROM audit_log
ORDER BY created_at DESC
LIMIT 25;

-- Preservation tasks by status
SELECT status, priority, COUNT(*) AS tasks
FROM preservation_task
GROUP BY status, priority
ORDER BY status, priority;

-- Search index coverage
SELECT kind, COUNT(*) AS records
FROM search_index_record
GROUP BY kind
ORDER BY records DESC;
