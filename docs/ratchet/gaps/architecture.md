# V4 Architecture — Documentation Gaps

## Unverified / Not Yet Implemented

| Gap | Source | Status |
|---|---|---|
| Milestone 0 — Toolchain proof | pom.xml, STATUS.md, src/test/java/dumbmachine/toolchain/ | **Verified** — all 7 toolchain proof tests pass on Windows/JDK 21 (`./mvnw test`) |
| Milestone 0 — Real native CLIPSJNI forward classification/composition | NativeSmoke.java, CompositionWorker.java | **Windows-qualified** — CLIPSJNI.dll provided only for Windows (lib/); cross-platform fails by design |
| Milestone 1 — Corpus port to embedded ArcadeDB bulk write path | V4_IMPLEMENTATION.md §1, CorpusStore.java, CorpusStoreIntegrationTest.java | **Implemented, 5/5 integration tests pass** — archive/transcript/text/folder adapters; HF tokenization; TRAIN dense ids; batched transactions; cross-split rejection; revisioned artifacts |
| Milestone 1 — Corpus browser UI | V4_IMPLEMENTATION.md §1, src/main/java/dumbmachine/ui/CorpusApp.java | **Implemented, launch verified** — explicit state machine; JavaFX 21.0.9; launch via `./mvnw javafx:run` |
| Milestone 2 — Canonical partial substitution experiment with durable evidence identity | V4_IMPLEMENTATION.md §2, src/main/java/dumbmachine/evidence/, EvidenceIntegrationTest (3 tests) | **Implemented, 3/3 integration tests pass** — EvidenceStore canonical SHA-256 identity over direction+context+candidate+criterion (any change = new question); PostingsIndex TRAIN-domain RoaringBitmap postings persisted as artifact partitions, hydration refused unless token total AND tokenizer identity match (restart reuse proven by artifactHits>0, rebuilds==0); Experiments mines a deterministic identity-ordered bounded queue (BACKWARD enumerates observed fillers; FORWARD substitutes fillers carried from the previous hole — cross-context, locally informative); provenance records anchor + observing dense ids; LocalExactOracle judges corpus occurrence only (VALID/INVALID/UNKNOWN distinct, context-unobserved and multi-token surfaces recorded UNKNOWN, never INVALID); budget refusal recorded UNKNOWN provenance=budget-exhausted, gate fires BEFORE any provider call. Synthetic 20k corpus: postings ~0.9 s cold incl. open (~50 ms warm hydrate), 200-experiment queue mined 482 ms, 200 local judgments 1.0 s, dedup-after-restart dispatched=0. |
| Milestone 2 — User-limited oracle adapter with budget, cancellation and dedup | V4_IMPLEMENTATION.md §2, src/main/java/dumbmachine/oracle/ | **Implemented, paid path untested live** — OpenRouterOracle ported (identity pins model+/fragment-v2, protocol refuses criterion/version mismatch, budget gate at every connect incl. retries, interruption cancels, decode preserves raw label + usage + provider id); OracleBudget durable artifact (spent/attempts persisted BEFORE network); ExperimentRunner dedups by durable observation (restart reuses, zero duplicate dispatch — tested with counting oracle); Criteria registry (local-occurrence never prompted). UI: evidence tab shows candidate, both contexts, result, why-selected, paid budget; paid button disabled unless key AND -Ddumbmachine.budget.micros > 0. No real paid call has been made (out of scope for tests by design); first live paid run remains user-driven. |
| Milestone 3 — Authoritative ordered production+color graph and canonical rule object | V4_IMPLEMENTATION.md §3 | **Pending** — No production+color graph implemented |
| Milestone 3 — Bounded graph projection, AND-OR traversal, Z3 binding of partial queries, CLIPS validation, rendering | V4_IMPLEMENTATION.md §3 | **Pending** — JGraphT/Z3 proven at API level only; not integrated with corpus/rules |
| Milestone 3 — Machine-owned hypothesis induction | V4_IMPLEMENTATION.md §3 | **Pending** |
| Milestone 4 — Learning loop state machine, generation/chat surfaces, session telemetry | V4_IMPLEMENTATION.md §4 | **Pending** |

## Missing Subsystems

| Subsystem | Status |
|---|---|
| Durable corpus store | **Implemented** (see Milestone 1 above) |
| Evidence, postings, membership artifacts | **Implemented** — EvidenceStore.java (canonical evidence identity + judgments) and PostingsIndex.java (RoaringBitmap compressed token postings with set intersections) are in main source; application-level query orchestration not yet wired |
| Production+color graph vertices and edges | Pending; V4_IMPLEMENTATION.md §3 target |
| RoaringBitmap candidate filtering in application code | **Partially implemented** — PostingsIndex.java provides RoaringBitmap postings with `utterancesOf()` and `utterancesOfAll()` set intersections over TRAIN dense ids, persisted as durable artifacts; application-level orchestration not yet wired |
| JGraphT production dependency projection | Pending (library proof test only) |
| Hypothesis induction and selection loop | Pending |
| Generation, chat, session timeline | Pending |

## Contradictions / Ambiguities

| Issue | Resolution |
|---|---|
| CLIPS native library platform limitation | Only Windows (CLIPSJNI.dll in lib/); other platforms fail the gate by design |
| HF tokenizer surface glyph confusion (GBK consoles) | Resolved — byte-level BPE maps ASCII space byte to glyph U+0120 (Ġ); verified by codepoint probe; earlier notes claiming "DJL renders ? (U+003F)" misread GBK console mojibake |
| Maven proxy | Resolved in current environment: Maven Central reachable, deps cached |

## Recently Resolved (this batch and prior)

| Issue | Resolution | Source |
|---|---|---|
| `ensureQuery` call placement in ExperimentRunner | Fixed: `evidence.ensureQuery(query)` added after dedup check, before oracle dispatch (ExperimentRunner.java:46). Ensures query vertex exists before observation recording. | ExperimentRunner.java:46; evidence-reusable.md:#1; gaps/architecture.md:#42 |
| Cross-context FORWARD substitution design gap | Documented: FORWARD fillers carried from previous hole (carry LinkedHashMap, CARRY_CAP=4) produce informative cross-context experiments; same-context FORWARD was vacuously valid. | Experiments-reusable.md:#1; Experiments.java:46-104 |
| PostingsIndex hydration guard: tokenizer identity + token total | Fixed: `PostingsIndex.load()` now checks both corpus token total AND tokenizer identity (via `identityHash` at byte offset 16 of revision artifact) before hydrating partitions. Mismatch forces rebuild. Constructor refactored to single `CorpusStore` arg; tokenizer identity managed internally. | PostingsIndex.java:25-28; evidence-reusable.md:#39; EvidenceIntegrationTest restart replay |
| ExperimentRunner restart dedup assertion | Fixed: `assertEquals(0, report.deduped(), "fresh store has no prior observations")` added; `callsAfterFirstPhase` tracks accumulated oracle calls across restarts; `assertEquals(callsAfterFirstPhase, oracle.calls.get(), "no oracle call may repeat for judged identities")` ensures zero repeat dispatches. | ExperimentRunner.java:42-44; evidence-reusable.md:#40-41; gaps/architecture.md:#45 |

*Gaps recorded per Ratchet conventions: each claim verified against current code and test runs; uncertainties labeled. See STATUS.md for current implemented/unimplemented state. Batch entries marked "this batch and prior" consolidate resolutions verified across multiple replay runs.*