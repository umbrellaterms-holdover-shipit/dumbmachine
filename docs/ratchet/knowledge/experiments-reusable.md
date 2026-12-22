## Experiments.java — Reusable Questions and Answers from This Batch

### What the coding agent investigated

1. **FORWARD vs BACKWARD query generation direction** (Experiments.java:81-97)
   - **Question**: How should FORWARD experiments be generated — from the same hole context or carried from previous holes?
   - **Finding**: Original implementation generated FORWARD fillers from the *same* hole's observed fillers (filler → same context). This makes FORWARD candidates vacuously valid locally (same context, same tokens already present).
   - **Answer**: Cross-context substitution is informative. FORWARD should substitute fillers carried from the *previous* hole into the current hole's context (recognition-shaped). This is implemented via the `carry` LinkedHashMap (line 46), populated deterministically with first-seen fillers capped at `CARRY_CAP = 4` (line 99-104).

2. **Carry propagation across holes** (Experiments.java:98-104)
   - **Question**: When and how should fillers be carried to the next hole position?
   - **Finding**: After processing a hole, the first up-to-4 distinct fillers from observed judgments are carried forward. Duplicates are skipped. The carry state resets at hole boundaries but persists within a single experiment run.

3. **Shared adjacency truth** (Experiments.middles)
   - **Question**: Where does (left,right,middle) adjacency checking live?
   - **Answer**: `Experiments.middles(store, denseId, leftToken, rightToken)` (public static) returns ALL middle surfaces at exact adjacency for one utterance, read from durable token ids/offsets via `CorpusStore.utteranceByDenseId` (indexed). Both mining and `LocalExactOracle` use it — one implementation of adjacency truth, no duplicated logic.

4. **Determinism guarantees**
   - **Answer**: Anchors scan utterances in dense order; candidates are the first 24 dense ids of the postings intersection (ascending); carry keeps first-seen order; final queue sorts by identity. Same corpus → same queue across JVM runs and restarts.
