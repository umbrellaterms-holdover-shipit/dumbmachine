# Batch Aggregation — Corpus Import Pattern

**Purpose:** Reduce per-utterance SQL `bumpAggregate` calls by accumulating deltas in a `BatchDeltas` object and flushing once per import batch. This improves import throughput by eliminating transaction overhead per utterance.

## Design

- **`BatchDeltas`** (`CorpusStore.java:450-456`) is a package-private record-like class with four fields:
  - `denseBase` — offset for TRAIN-domain denseId assignment; initialized from `aggregate("trainUtterances")` at batch start
  - `newUtterances` — count of newly interned utterances in the current batch
  - `tokens` — total token count across newly interned utterances
  - `trainUtterances` — incrementing counter used to assign sequential denseIds within the batch

- **`ingestMessages`** (`CorpusStore.java:352-413`) creates a fresh `BatchDeltas` per batch (`line 390`), sets `deltas.denseBase` from the current `trainUtterances` aggregate (`line 391`), and accumulates deltas inside the batch loop via `ingestMessage(..., deltas)` (`line 395`). After the batch loop, four aggregate updates are flushed in a single transaction (`lines 396-399`):

  ```sql
  bumpAggregate("totalOccurrences", to - from);
  bumpAggregate("totalUtterances", deltas.newUtterances);
  bumpAggregate("totalTokens", deltas.tokens);
  bumpAggregate("trainUtterances", deltas.trainUtterances);
  ```

- **`ingestMessage`** (`CorpusStore.java:418-448`) passes the shared `BatchDeltas` down to `internUtterance` and no longer calls `bumpAggregate` per utterance.

- **`internUtterance`** (`CorpusStore.java:464-491`) assigns denseId using `deltas.denseBase + deltas.trainUtterances++` (`line 485`), increments `deltas.newUtterances` and `deltas.tokens` (`lines 487-488`), and sets `internUtteranceCreatedLast = true` (`line 489`) to signal successful new-row creation.

- **`internUtteranceCreatedLast`** (`CorpusStore.java:458-459`) is a field (not a local variable) that tracks whether the most recent `internUtterance` call created a new row. Used in `ingestMessage` at `line 434` to increment `counters[3]` (newUtterances count) only when a new utterance was actually interned (as opposed to a dedup hit).

## Cross-split dedup preservation

Cross-split duplicate utterance detection is unchanged: `internUtterance` performs `lookupByKey(T_UTTERANCE, "digest", digest)` (`line 468`) and rejects imports where the same surface appears in a different split (`lines 470-474`). The `BatchDeltas` abstraction does not affect this logic.

## Performance impact

- **Pre-fix:** ~47,660 ms for 20,000 utterances dominated by per-utterance SQL calls
- **Post-fix:** ~13,817 ms for 20,000 utterances (≈3.4× speedup)
- The improvement comes from amortizing four `UPDATE CorpusMeta` calls across the entire batch rather than executing one per utterance.

## Source references

| Concern | Location | Line(s) |
|---|---|---|
| `BatchDeltas` class definition | `CorpusStore.java` | 450–456 |
| Batch creation & `denseBase` init | `CorpusStore.java` | 390–391 |
| Batch-flushed aggregate updates | `CorpusStore.java` | 396–399 |
| `ingestMessage` passes `deltas` | `CorpusStore.java` | 395, 418–448 |
| `internUtterance` denseId assignment | `CorpusStore.java` | 485 |
| `internUtteranceCreatedLast` field | `CorpusStore.java` | 458–459 |
| `internUtterance` new/token delta accumulation | `CorpusStore.java` | 487–488 |