<!-- Ratchet generated index; do not edit. -->
# dumbmachine::telemetry

## Symbols

- [dumbmachine::telemetry::LiveTelemetry](../symbols/dumbmachine-telemetry-LiveTelemetry-classdumbmachine-1-1telemetry-1-1--df411f967e.md) (class, 36 members) — [src/main/java/dumbmachine/telemetry/LiveTelemetry.java](../../../../src/main/java/dumbmachine/telemetry/LiveTelemetry.java)
  - Shared structured live telemetry (REAL\_CORPUS\_ACCEPTANCE P0/P1): one process-wide, thread-safe in-memory snapshot of WHAT the machine is doing right now, written 
...\[excerpt omitted\]...
es — completely independent of the coordinator's worker executor, so a starved or blocked coordinator is itself visible in telemetry.
  - Members: OK, FAILED, CANCELLED, RUN\_ID, RUN\_STATE, RUN\_START, STAGE, STAGE\_DETAIL, STAGE\_START, STAGE\_PROGRESS, COUNTERS, STAGE\_STARTED\_MS, RECENT, STALL\_AFTER\_MS, HEARTBE
...\[excerpt omitted\]...
stageProgress, stageEnd, count, setCounter, counter, countEvent, instrumented, snapshot, start, closeStage, stageAgeMs, beat, withRun
- [dumbmachine::telemetry::SessionTelemetry](../symbols/dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md) (class, 44 members) — [src/main/java/dumbmachine/telemetry/SessionTelemetry.java](../../../../src/main/java/dumbmachine/telemetry/SessionTelemetry.java)
  - AnaCat-style, always detailed, append-only JSONL for one application process. Bounded asynchronous disk writer; model exchange text is chunked, not summarized.
  - Members: EVENT\_LIMIT, EXCHANGE\_LIMIT, CHUNK, SECRET, SECRET\_FIELDS, COLORS, ANIMALS, queue, counts, path, stem, segment, disk, session, credential, sequence, started, even
...\[excerpt omitted\]...
arrier, Seal, start, folder, redact, json, event, exchange, error, sealForPacking, sample, snapshot, stop, clean, line, append, drain
- [dumbmachine::telemetry::TelemetryExport](../symbols/dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md) (class, 10 members) — [src/main/java/dumbmachine/telemetry/TelemetryExport.java](../../../../src/main/java/dumbmachine/telemetry/TelemetryExport.java)
  - Compress just the current process journal, never historical database contents.
  - Members: pending, lastPacked, TelemetryExport, exportCurrent, sevenZip, windowsTar, verify, verifyWith, compress, runCompressor

## Related documentation

- [Gate G — owner independent testing (historical handoff)](../../../GATE_G_OWNER_TESTING.md)
- [Standalone production architecture — corrective implementation mandate](../../../STANDALONE_PRODUCTION_CORRECTION.md)
- [Implementation status](../../../STATUS.md)
- [docs/ratchet INDEX](../../../ratchet/INDEX.md)
- [docs/ratchet INDEX](../../../ratchet/README.md)
- [REAL\_CORPUS\_ACCEPTANCE P2: Safe Controls Lifecycle Verification](../../../ratchet/gaps/02-safe-controls-lifecycle.md)
- [REAL\_CORPUS\_ACCEPTANCE P3: Structured Telemetry Stream Verification](../../../ratchet/gaps/03-telemetry-structured-stream.md)
- [05-real-scale-acceptance.md](../../../ratchet/knowledge/05-real-scale-acceptance.md)

## SQL object mentions

- [colors](../database/colors-5f40adcebb.md)
- [settings](../database/settings-cde0fb0dec.md)

## Tests mentioning source symbols

- [src/test-retired/java/dumbmachine/PopulationTest.java](../../../../src/test-retired/java/dumbmachine/PopulationTest.java)
- [src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java](../../../../src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java)
- [src/test/java/dumbmachine/TelemetryTest.java](../../../../src/test/java/dumbmachine/TelemetryTest.java)
