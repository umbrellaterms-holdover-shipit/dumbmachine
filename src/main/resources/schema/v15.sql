CREATE TABLE recombinations (
 id INTEGER PRIMARY KEY, recipient_version INTEGER NOT NULL REFERENCES grammar_versions(id),
 donor_version INTEGER NOT NULL REFERENCES grammar_versions(id),
 trial_version INTEGER REFERENCES grammar_versions(id),
 outcome TEXT CHECK(outcome IN ('PROPOSED','ACCEPTED','REJECTED')),
 detail TEXT, created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX recombinations_recipient ON recombinations(recipient_version);
CREATE INDEX recombinations_donor ON recombinations(donor_version);
