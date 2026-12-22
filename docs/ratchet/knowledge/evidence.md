## EvidenceStore.java — Canonical Evidence Identity and Judgments

**Query identity** (line 105 of `src/main/java/dumbmachine/evidence/EvidenceStore.java`):
- `identity(Direction direction, String left, String right, String candidate, String criterion)` 
- SHA-256 hash of: `direction.name() + "\\0" + left + "\\0" + right + "\\0" + candidate + "\\0" + criterion`
- Any change in direction/context/candidate/criterion produces a new identity
- Identical eligible queries dedup to one row via HASH index on `identity` field

**Query record** (`EvidenceStore.Query`, durable vertex `EvidenceQuery` with HASH identity index):
- `record Query(long identity, Direction direction, String left, String right, String candidate, String criterion, String oracleVersion, long sourceDenseId, long candidateSourceDenseId)`
- `sourceDenseId` = anchor utterance dense id; `candidateSourceDenseId` = dense id of the utterance where the candidate was observed (durable provenance)

**Observation record** (`EvidenceStore.Observation`, durable vertex `EvidenceObservation` with HASH identity index):
- `record Observation(long identity, Judgment result, String oracleIdentity, String provenance, String providerAnswerId, Integer inputTokens, Integer outputTokens, Long costMicros, long elapsedMs)`
- `costMicros` null = no paid call (local exact); paid USD cost stored as micros ceiling
- `recordObservation(Observation o)` dedupes by identity — no duplicate judgments

**Query orchestration**:
- `ensureQuery(Query q)` creates/dedupes by identity (double-checked inside the transaction)
- Runner calls `ensureQuery` before dispatch/refusal recording; observations link to queries via `About` edges
- `rows(limit, offset)` bounded listing joins query rows to their latest observation (result PENDING when unanswered)
- Stores: `identity`, `direction`, `left`, `right`, `candidate`, `criterion`, `oracleVersion`, `sourceDenseId`, `candidateSourceDenseId`

**Observation orchestration** (lines 147-177):
- `recordObservation(Observation o)` records one observation if identity has none yet
- Returns `false` if identity already has an observation (dedup)
- `resultOf(long identity)` returns latest recorded result, or `null` when still unanswered
- `hasObservation(long identity)` checks whether an observation exists

**Listing** (lines 184-220):
- `rows(long identity, int offset, int limit)` joins query + observation for UI display
- Bounded pagination with identity-ordered sorting

**Key invariant**: Query identity is the canonical partial-substitution question keyed on direction + left context + right context + candidate filler + criterion. Identical queries always dedup to one row.
