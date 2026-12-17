ALTER TABLE fragments ADD COLUMN kind TEXT NOT NULL DEFAULT 'tokens';
CREATE TABLE schema_definitions (
 id INTEGER PRIMARY KEY, identity TEXT NOT NULL UNIQUE, version INTEGER NOT NULL DEFAULT 1,
 kind TEXT NOT NULL, description TEXT NOT NULL DEFAULT '', spec TEXT NOT NULL DEFAULT '',
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
INSERT INTO schema_definitions(identity,version,kind,description) VALUES
 ('dumbmachine/token-surface',1,'LINEAR','ordered token surface (legacy domain)'),
 ('dumbmachine/scene-claims',1,'GRAPH','linked claim graph for narrative scenes'),
 ('dumbmachine/software-source',1,'MANIFEST','versioned software source file manifest');
