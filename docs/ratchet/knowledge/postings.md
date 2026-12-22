## PostingsIndex.java — RoaringBitmap Token Postings

**Type casting fix** (line 85 of `src/main/java/dumbmachine/evidence/PostingsIndex.java`):
- `postings.computeIfAbsent((int) tokenId, k -> new RoaringBitmap()).add((int) row.denseId())`
- `row.denseId()` returns `long`; cast to `int` matches `RoaringBitmap.add(int)` signature
- This was the compilation error resolved in the batch: `RoaringBitmap.add(long)` vs `add(int)`

**Postings operations** (public API):
- `utterancesOf(int tokenId)` — RoaringBitmap of utterance dense ids containing the token
- `utterancesOfAll(int... tokenIds)` — intersection over postings, no cross-product
- `ensureLoaded()` — throws `IllegalStateException` if `load()` not called first

**Artifact persistence** (durable across restarts):
- Bitmaps serialized as partition artifacts keyed by `tokenizerIdentity` + postings `revision`
- `load()` hydrates from artifacts if **both** token total AND tokenizer identity match `CorpusSummary`
- Mismatch forces `rebuild()` from scratch using `store.utterances(page, offset)`
- `dependencyKey(tokenizerIdentity, revision)` uses SHA-256 for cache coherence
- **Tokenizer identity guard**: `load()` verifies `identityHash(summary) == readLong(known, 16)` (byte offset 16 of revision artifact); mismatch refuses hydration and triggers rebuild

**Constructor refactoring** (this batch):
- Previous: `PostingsIndex(CorpusStore store, String tokenizerToken, String artifactPrefix)`
- Current: `PostingsIndex(CorpusStore store)` — single arg; `artifactPrefix` and `tokenizerToken` embedded internally
- `artifactPrefix` removed from constructor, now generated in `rebuild()` from store state

**24-byte revision row format** (this batch):
- `writeLong(long a, long b, long c)` now produces 24 bytes: corpus token total (8 bytes), postings revision (8 bytes), tokenizer-identity hash (8 bytes)
- `load()` hydrates from artifacts only when **both** corpus token total AND tokenizer identity (via `identityHash` at byte offset 16) match `CorpusSummary`; mismatch forces `rebuild()`
- `identityHash(summary)` returns `summary.tokenizerIdentity() == null ? 0L : summary.tokenizerIdentity().hashCode()`

**Token domain**: TRAIN utterances only (dense ids 0..n-1); DEV/TEST rows have `denseId < 0` and are skipped