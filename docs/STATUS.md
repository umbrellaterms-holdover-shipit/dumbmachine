# Status: V4 foundation

## Milestone 0 — Toolchain proof (COMPLETE, verified on target platform)

Environment: Windows (win32), Oracle JDK 27.0.1.1 (`javac` present; Maven compiles with release 21 per pom), Maven wrapper 3.9.12, ordinary laptop. Maven Central reachable; `setup.ps1` + `tools/setup-tokenizer.ps1` both ran successfully (proxy issue from preparation environment no longer applies). The pinned HF tokenizer asset is present at `data/v4/assets/tokenizer.json` with SHA-256 `8414cab9…478a6` verified on every load.

Verified with real regression tests (`src/test/java/dumbmachine/toolchain/`, all 7 pass via `.\mvnw.cmd test`):

- **ArcadeDB embedded 26.12.1** (`ArcadeDbProofTest`): `DatabaseFactory(path).create()/.open()` reopen cycle; vertex type + indexed property (HASH); transactional vertex inserts; ordered slot edge (`SlotOf.position` preserved and sortable after reopen); indexed `lookupByKey`; SQL range query with named params. Note: 26.12.1 exposes the `DatabaseFactory` API (no user/password constructor used); `MutableVertex` lives in `com.arcadedb.graph`.
- **RoaringBitmap 1.7.2** (`RoaringBitmapProofTest`): portable `serialize(DataOutput)`/`deserialize(DataInput)` exact byte round trip; `runOptimize()` + consecutive runs compress 4.2M-member-range postings to <10% of member count; `and`/`andNot`/`or` set algebra correct on sparse corpus-scale sets.
- **JGraphT 1.5.3** (`JGraphTProofTest`): `DijkstraShortestPath` reachability on a directed dependency projection (non-reachable pairs return null); `KosarajuStrongConnectivityInspector` isolates a 2↔3 cycle as exactly one SCC (5 components from 6 vertices).
- **Z3 turnkey 4.14.1** (`Z3ProofTest`): native z3 loaded from turnkey jar; SAT with readable model; UNSAT distinct; `Params("timeout",1)` on a 48-variable subset-sum returns UNKNOWN promptly (<5s wall); same instance SATISFIABLE without budget; `push()`/`pop()` scopes restore satisfiability. Note: timeouts go through `setParameters(Params)`; `Status.UNKNOWN` is the distinct expired-budget outcome.
- **DJL HF tokenizers 0.41.0** (`HfTokenizerProofTest`): pinned GPT-2 asset through `HuggingFaceTokenizer.newInstance(Path)`; Windows natives bundled in the jar (no runtime download, no model weights). Verified facts, not assumptions: ids for `"Hello world."` = `[15496, 995, 13]` (revision-pinning assertion); byte-level decode is an exact round trip for punctuation, CRLF/tabs, CJK, emoji, control chars, Java source; offset spans are **Unicode codepoint indices** (NOT UTF-16 units, NOT bytes) — several byte-level tokens of one supplementary character share its span; token surfaces of such characters are byte glyphs (`a🚀b` → 5 tokens, middle three share span 1..2); GPT-2 adds no special tokens (`specialTokenMask` all 0); ASCII space maps to glyph U+0120 (Ġ) in surfaces. Asset integrity enforced: missing asset and corrupted asset both fail loudly with SHA-256 mismatch.
- **CLIPSJNI 6.4.2 native** (`ClipsNativeProofTest` + `NativeSmoke`): real Windows DLL execution in a quarantined worker JVM — binary composition, CLASSIFY suffix predicate with has-color dependency, derived-color composition all fire correctly on JDK 27 with `--enable-native-access=ALL-UNNAMED`.

Build fix recorded: `CompositionRunner` (the protocol-v2 host runner referenced by the retained `CompositionWorker`/`SmokeWorker`) was ported from `reference/v3` into the active source root; its lexical token facts now come from the pinned HF tokenizer (`HfTokenizer`, DJL binding), replacing the retired pattern tokenizer. Consequence (explicit V4 semantics): `words ≤/≥ n` CLASSIFY predicates count HF subword tokens; materials are tokenized only when an applicable rule references token predicates (COMPOSE-only and structural workloads never load the tokenizer).

Remaining platform limits: only the Windows CLIPSJNI DLL is retained; other platforms fail the native gate by design. No V4 database/corpus/learner exists yet.

## Retained (unverified beyond milestone 0)

Retained: corpus archive parser, transcript parser, utterance segmentation, native CLIPS rule/worker and smoke primitives, model settings and telemetry primitives. SQL-coupled import adapters and historic tests remain outside active source roots for explicit porting (milestone 1). No V4 database, learner, generator, chat, or GUI implemented yet.
