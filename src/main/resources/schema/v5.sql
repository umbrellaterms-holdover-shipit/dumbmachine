CREATE TABLE archive_messages (
 id INTEGER PRIMARY KEY, role TEXT NOT NULL CHECK(role IN ('user','assistant')),
 digest TEXT NOT NULL, split TEXT NOT NULL CHECK(split IN ('TRAIN','DEV','TEST')),
 UNIQUE(role,digest)
);
CREATE TABLE archive_message_occurrences (
 source_id INTEGER NOT NULL REFERENCES corpus_sources(id), ordinal INTEGER NOT NULL,
 message_id INTEGER NOT NULL REFERENCES archive_messages(id), entry_name TEXT NOT NULL,
 conversation_key TEXT NOT NULL, external_message_key TEXT NOT NULL,
 PRIMARY KEY(source_id,ordinal)
);
CREATE INDEX archive_occurrences_message ON archive_message_occurrences(message_id);
CREATE TABLE archive_message_sentences (
 message_id INTEGER NOT NULL REFERENCES archive_messages(id), position INTEGER NOT NULL,
 sentence_id INTEGER NOT NULL REFERENCES sentences(id), PRIMARY KEY(message_id,position)
);
