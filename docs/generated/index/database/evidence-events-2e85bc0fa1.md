<!-- Ratchet generated index; do not edit. -->
# evidence\_events

Static declarations in repository migrations; not the live schema.

- create-table evidence\_events — [src/main/resources/schema/v16.sql](../../../../src/main/resources/schema/v16.sql):35 — columns: event\_source, event\_id, subject\_refs, event\_kind, payload\_schema\_ref, payload, observed\_at, recorded\_at, provenance\_refs, context\_ref, supersedes\_source, supersedes\_event, content\_hash
- create-index evidence\_events\_subject — [src/main/resources/schema/v16.sql](../../../../src/main/resources/schema/v16.sql):45

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/api/EvidenceService.java](../../../../src/main/java/dumbmachine/api/EvidenceService.java):62
- [src/main/resources/schema/v16.sql](../../../../src/main/resources/schema/v16.sql):35
