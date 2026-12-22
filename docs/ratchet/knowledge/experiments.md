## Experiments.java — Adjacency Extraction and Query Generation

**middle() method** (line 131-141 of `src/main/java/dumbmachine/evidence/Experiments.java`):
- Extracts `{left, right, middle}` surfaces of the hole at exact `(left, right)` adjacency in an utterance
- Returns `null` when the candidate does not actually contain that adjacency
- Scans token positions `i = 1 .. n-2` checking `ids[i-1] == leftToken && ids[i+1] == rightToken`
- Uses `surface(detail, i-1)`, `surface(detail, i+1)`, `surface(detail, i)` for the three surfaces

**build(String criterion, String oracleVersion, int limit)** (line 41-103):
- Mines at most `limit` FORWARD experiments plus BACKWARD enumerations, hash-ordered
- Anchors on a bounded sample of TRAIN utterances; scans each utterance for hole positions (tokens with valid left/right neighbours)
- For each hole, computes the intersection of utterance postings for the left and right neighbour tokens via `postings.utterancesOfAll(leftToken, rightToken)` — never a cross-product
- On the bounded candidate set (first 24 dense ids via `bounded(both, 24)`), extracts exact adjacency + surfaces via `middle(denseId, leftToken, rightToken)`
- Tracks durable provenance: `Map<String, Long> fillers` maps each distinct filler surface → the `denseId` of the utterance where that filler was observed (via `fillers.putIfAbsent(m[2], denseId)`)
- **FORWARD (cross-context)**: fillers carried from the PREVIOUS hole (`carry` LinkedHashMap, first-seen order, capped at `CARRY_CAP=4`) substituted into THIS hole's context — recognition-shaped and locally informative (usually INVALID). Provenance: anchor dense id + dense id where the carried filler was observed
- **BACKWARD**: enumerates observed fillers of the same hole as generation-shaped questions, similarly recording provenance via `filler.getValue()` stored as `candidateSourceDenseId`
- Identity deduplication via `q.identity()` (SHA-256 of direction+left+right+candidate+criterion); identical queries dedup to one row
- Queue sorted by `Comparator.comparingLong(Query::identity)` for stable ordering across restarts
- Returns `new Build(List.copyOf(queue), examined[0])` where `examined[0]` counts all utterance-hole examinations

**bounded(RoaringBitmap bitmap, int cap)** (line 106-113, public static):
- Returns the first `cap` dense ids of a bitmap in insertion (ascending) order — bounded work
- Iterates `bitmap` and collects dense ids until `cap` is reached

**middles(CorpusStore, long, int, int)** (line 117-127, public static):
- Returns all middle surfaces at exact `(left, right)` token adjacency in a given utterance
- Used by mining and by the local exact oracle for adjacency truth verification

**Dense-id lookup** (line 131-141):
- Calls `store.utteranceByDenseId(denseId)` — public in `CorpusStore.java`
- Returns `UtteranceDetail` or `null`; callers must guard against `null`

**Dependency**: `PostingsIndex.utterancesOfAll(leftToken, rightToken)` provides bounded candidate intersection
- Never cross-product; exact adjacency checks run only on bounded candidates