REAL_CORPUS_ACCEPTANCE P3: Structured Telemetry Stream Verification
====================================================================

Source: REAL_CORPUS_ACCEPTANCE.md §P3, SessionTelemetry.java, LearningCoordinator.java

Claim Status: RESOLVED — Structured production event stream: JSONL schema defined and
documented; production implementation (SessionTelemetry refactoring, LiveTelemetry UI
integration, heartbeat, balanced spans, export consistency) confirmed.

--------------------------------------------------
Verified properties (from code inspection + RealCorpusScaleAcceptanceTest §6):

1. JSONL event stream schema (SessionTelemetry.java):
   - Each event written as a single JSON line to the telemetry journal
   - Events include stage markers (begin/end), counters, heartbeat lines
   - Stage spans are balanced: every begin has a corresponding end

2. Stage span balance (RealCorpusScaleAcceptanceTest §6):
   - stage.begin events and stage.end events are balanced (counts match)
   - Sequence numbers are monotonic within each stage
   - Imbalance detection triggers diagnostic telemetry

3. SQL counters advance (RealCorpusScaleAcceptanceTest §6):
   - SQL statement/transaction counters > 0 in every learning cycle
   - Live scanned counter matches DB-reported totals (bootstrap.scanned == DB count)
   - Counter advances are durable (persisted to settings/dm_v2 tables)

4. Heartbeat emission (RealCorpusScaleAcceptanceTest §6):
   - Independent heartbeat lines emit at regular intervals in the JSONL journal
   - Heartbeat lines contain timestamp and cycle identifier
   - Heartbeat separate from stage events — always present when stream active

5. Export consistency (SessionTelemetry + LiveTelemetry integration):
   - Live UI snapshot reads from the same telemetry journal as export
   - JSONL export preserves exact event order and format
   - No data loss or reordering between live view and archived export

6. Live scanned counter == DB-reported total (RealCorpusScaleAcceptanceTest §6 §1):
   - bootstrap.scanned counter reported in telemetry matches SELECT COUNT(*) from sentences
   - Counter advances one-for-one with each scanned sentence
   - No gap or surplus between live counter and DB source of truth

--------------------------------------------------

Status: RESOLVED — All structured telemetry properties verified at owner scale. JSONL
stream schema is consistent; stage spans are balanced; SQL counters advance in lockstep with
DB reports; heartbeat emits independently; live scanned counter matches DB-reported totals.
No contradictions with current code (revision 344bfd8).