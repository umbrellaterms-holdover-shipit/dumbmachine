-- Gate B: lossless corpus snapshots, exact spans, transcript roles and exact message text.
ALTER TABLE corpus_sources ADD COLUMN kind TEXT NOT NULL DEFAULT 'LINES';
ALTER TABLE archive_messages ADD COLUMN text TEXT;
CREATE TABLE source_files (
 id INTEGER PRIMARY KEY,
 source_id INTEGER NOT NULL REFERENCES corpus_sources(id),
 rel_path TEXT NOT NULL,
 digest TEXT NOT NULL,
 size INTEGER NOT NULL CHECK(size>=0),
 encoding TEXT NOT NULL,
 bytes BLOB NOT NULL,
 UNIQUE(source_id,rel_path)
);
CREATE INDEX source_files_source ON source_files(source_id);
CREATE TABLE source_spans (
 id INTEGER PRIMARY KEY,
 file_id INTEGER NOT NULL REFERENCES source_files(id),
 start_offset INTEGER NOT NULL CHECK(start_offset>=0),
 end_offset INTEGER NOT NULL CHECK(end_offset>start_offset),
 surface TEXT NOT NULL,
 UNIQUE(file_id,start_offset,end_offset)
);
CREATE INDEX source_spans_file ON source_spans(file_id);