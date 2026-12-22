# Compilation Verification — Evidence Slice

**Fixes applied while wiring the evidence slice (all verified by full-suite runs):**
1. `CorpusStore.database()` widened to public — `dumbmachine.evidence`/`dumbmachine.oracle` live in other packages and need the embedded handle.
2. `CorpusStore.utteranceByDenseId(long)` added — indexed HASH lookup on `Utterance[denseId]`, returns durable token ids/offsets/surface for TRAIN rows.
3. `RoaringBitmap.add(int)` — dense ids cast `(int)` at postings insertion (bitmap domain is int dense ids).
4. `PostingsIndex` single-arg constructor — revision artifact (24 bytes) records corpus token total + postings revision + tokenizer-identity hash; hydration requires BOTH token total and identity match.

**Verification:** `mvnw test` green 5 consecutive runs (15 tests: 7 toolchain + 5 corpus + 3 evidence).
