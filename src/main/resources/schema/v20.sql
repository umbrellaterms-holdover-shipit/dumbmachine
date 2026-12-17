ALTER TABLE fragments ADD COLUMN name TEXT;
ALTER TABLE execution_outputs ADD COLUMN name TEXT;
ALTER TABLE artifacts ADD COLUMN name TEXT;
CREATE TABLE typed_links (
 fragment_id INTEGER NOT NULL REFERENCES fragments(id), position INTEGER NOT NULL,
 from_id INTEGER NOT NULL REFERENCES fragments(id), to_id INTEGER NOT NULL REFERENCES fragments(id),
 label TEXT NOT NULL, PRIMARY KEY(fragment_id,position)
);
