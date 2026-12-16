ALTER TABLE oracle_attempts ADD COLUMN retry_authorized_at TEXT;
DROP INDEX oracle_unresolved_query;
CREATE UNIQUE INDEX oracle_unresolved_query ON oracle_attempts(query_id) WHERE state IN ('IN_FLIGHT','AMBIGUOUS') AND retry_authorized_at IS NULL;
