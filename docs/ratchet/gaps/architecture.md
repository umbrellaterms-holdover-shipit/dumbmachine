# V4 Architecture — Documentation Gaps

## Unverified / Not Yet Implemented

| Gap | Source | Status |
|---|---|---|
| Milestone 0 — Toolchain proof | pom.xml, STATUS.md, src/test/java/dumbmachine/toolchain/ | **Verified** — all 7 toolchain proof tests pass on Windows/JDK 27 (`--release 21`): ArcadeDbProofTest, RoaringBitmapProofTest, JGraphTProofTest, Z3ProofTest, HfTokenizerProofTest (2 tests), ClipsNativeProofTest. Committed as e35dc7c. See STATUS.md for details. |
| Milestone 0 — Real native CLIPSJNI forward classification/composition | NativeSmoke.java, CompositionWorker.java | **Windows-qualified** — CLIPSJNI.dll provided only for Windows (lib/); cross-platform execution fails the gate by design. |
| Milestone 1 — Corpus port to embedded ArcadeDB bulk write path | V4_IMPLEMENTATION.md §1, CorpusStore.java, CorpusStoreIntegrationTest.java | **Implemented, 5/5 integration tests pass** — archive/transcript/text/folder adapters over ArcadeDB; message content identity vs occurrence provenance; durable compact HF token sequences (TokenSeq uint16 encoding) with tokenizer identity per row; TRAIN-only dense ids from CorpusMeta counter; batched transactions (200 messages / 50 files) with resumable `messagesDone` cursor and progress callbacks; cross-split rejection at source, message and utterance level (V3 parity); secret/VCS folder exclusion with exact bytes and reversible line spans; revisioned artifacts; bounded pagination; StoreBusyException on locked directory; ImportCancelled on interruption. |
| Milestone 1 — Corpus browser UI | V4_IMPLEMENTATION.md §1, src/main/java/dumbmachine/ui/CorpusApp.java | **Implemented, launch verified** — explicit state machine (OPENING/READY_EMPTY/READY/BUSY/FAILED/IMPORTING) shown verbatim; busy store offers Retry (no indefinite spinner); imports on worker threads with per-batch progress; bounded utterance paging; launch via pinned `org.openjfx:javafx-maven-plugin:0.0.8` (`./mvnw javafx:run`, `--enable-native-access=ALL-UNNAMED`) verified launching with JavaFX 21.0.9 natives on Windows. Store path: `data/v4/corpus` (override `-Ddumbmachine.corpus.dir`). |
| Milestone 1 — Measurement on representative synthetic corpus | tools/probe/CorpusMeasure.java (scratch, removed after recording) | **Measured** — 20,000-utterance text import: 13.8 s wall (~1,450 utterances/s) after batching aggregate updates per batch (was 47.7 s with per-utterance meta SQL); reopen+summary 94 ms; DB 23 MiB; heap ~91 MiB (1 GiB cap); 252,382 tokens; tokenizer identity recorded. Numbers are synthetic-corpus only; no real user corpus available yet. |
| Milestone 2 — Canonical partial substitution experiment with durable evidence identity | V4_IMPLEMENTATION.md §2 | **Pending** — No indexed source/context lookups or RoaringBitmap compressed postings/set intersections in application code yet (library proven in toolchain tests). |
| Milestone 2 — User-limited oracle adapter with budget, cancellation and dedup | V4_IMPLEMENTATION.md §2 | **Pending** — Reference OpenRouter integration with budget mentioned but no V4 adapter implemented. |
| Milestone 3 — Authoritative ordered production+color graph and canonical rule object | V4_IMPLEMENTATION.md §3 | **Pending** — No production+color graph implemented. Retained CLIPS worker and representation adapted but V3 compatibility removal not yet done. |
| Milestone 3 — Bounded graph projection, AND-OR traversal, Z3 binding of partial queries, CLIPS validation, rendering | V4_IMPLEMENTATION.md §3 | **Pending** — JGraphT/Z3 proven at API level only; not integrated with corpus/rules. |
| Milestone 3 — Machine-owned hypothesis induction | V4_IMPLEMENTATION.md §3 | **Pending** |
| Milestone 4 — Learning loop state machine, generation/chat surfaces, session telemetry | V4_IMPLEMENTATION.md §4 | **Pending** |

## Missing Subsystems

| Subsystem | Status |
|---|---|
| Durable corpus store | CorpusStore.java + 5 integration tests | **Implemented** (see Milestone 1 above) |
| Evidence, postings, membership artifacts | Pending; V4_IMPLEMENTATION.md §2 target |
| Production+color graph vertices and edges | Pending; V4_IMPLEMENTATION.md §3 target |
| RoaringBitmap candidate filtering in application code | Pending (library proof test only) |
| JGraphT production dependency projection | Pending (library proof test only) |
| Hypothesis induction and selection loop | Pending |
| Generation, chat, session timeline | Pending |
| Contradictions / Ambiguities | |
| CLIPS native library platform limitation | Only Windows (CLIPSJNI.dll in lib/), ClipsNativeProofTest.java | **Windows-qualified** — other platforms fail the gate by design. |
| HF tokenizer surface glyph confusion (GBK consoles) | HfTokenizerProofTest, SurfaceProbe (scratch) | **Resolved** — byte-level BPE maps ASCII space byte to glyph U+0120 (Ġ); verified by codepoint probe (`SurfaceProbe` printed `U+0120`) and by the passing test assertion `surface == slice.replace(' ', '\u0120')`. Earlier notes claiming "DJL renders ? (U+003F)" misread GBK console mojibake; the U+0120 test assertion passing disproves U+003F. On GBK consoles the glyph may DISPLAY as "?"/mojibake — compare codepoints, not console rendering. |
| Maven proxy | Resolved in current environment: Maven Central reachable, deps cached. |

---
*Gaps recorded per Ratchet conventions: each claim verified against current code and test runs; uncertainties labeled. See STATUS.md for current implemented/unimplemented state.*
