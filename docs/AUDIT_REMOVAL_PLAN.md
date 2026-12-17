# Audit and removal plan — unified fragment/color/production machine

Controlling specification: [STANDALONE_PRODUCTION_CORRECTION.md](STANDALONE_PRODUCTION_CORRECTION.md) §2.
Baseline audited: `8a5ea6e486a17eee235f0ad6d0334ef12086ba5c` (head `b2308d4`).
Audit performed 2026-12-17 by reading `src/main` + `src/test` + `src/main/resources/schema`; no code was changed for this audit.

## 1. The two engines and their call paths

### 1.1 Legacy English machine (the behavioral reference — RETAIN as the one engine)

- `generation/Generator.java` — rounds apply host-validated binary `CompositionRule`s over a bounded fact pool in a disposable CLIPS worker (`CompositionRunner` → `CompositionWorker` one-shot JVM). Seeds the reservoir from `version_memberships` where `state='VALID'` (overlapping colors allowed), recursively composes fragments (`Fragments.compose(List)`), uses `Fragments.record` for durable `derivations` + `derivation_children`, collects outputs filtered by learned color, required tokens (repetition supported) and exact positions. No input `kind` anywhere.
- `clips/CompositionRule.java` — validated binary `has-color` defrule subset (left color, right color, output color). `clips/CompositionRunner.java`, `clips/CompositionWorker.java` — one-shot quarantined JVM with `candidate(left right color production)` deftemplate, exact arity checks, firing caps and wall timeout. `clips/SmokeWorker.java` — trusted native smoke.
- `author/` (Proposal/AuthorStore/AuthorContext/TrialRunner), `production/GrammarStore.java` (fork/recombine), `evaluation/Benchmark.java`, `improvement/QuickLearning.java`, `oracle/`, `learning/`, `corpus/`, `persistence/`, `telemetry/`, `population/` — the original experiment infrastructure, corpus-backed, English-leaning but engine-agnostic. All drive `Generator` (Benchmark:42, TrialRunner:20-27, ContractService.executeLegacy:411, GeneratorView:59).

### 1.2 Rejected typed machine (RETIRE entirely)

- `generation/ProductionEngine.java` — kind-typed parallel engine: (kind,color) input patterns, manually supplied single-color `Item`s, `wantedKinds` output requests, no corpus seed reservoir, **self-composition ban**, `typed_links`.
- `clips/ProductionRule.java` — typed defrule with `item KIND ?a COLOR` patterns and artifact names.
- `clips/TypedRunner.java` / `clips/TypedWorker.java` — second worker protocol (arity-8 `item` facts, `candidate`/`candlink` deftemplates).
- `generation/Renderers.java` — hard-coded scene punctuation/connectors and one-file source manifest concatenation; and the whole `ContractService` typed surface (`executeTyped`, `evaluateTyped`, `improveTyped`, `evaluateRecognition`, `renderArtifact`, `judgeTypedArtifacts`, `structuralChecks`, `matchedInputs`, `typedMetrics`, `recordConclusion`, `externalVeto`) plus `Fragments.typedLeaf/compose(kind)/setName` and `AuthorStore`'s `ProductionRule` fallback.

**Call paths into the typed engine (to be removed):**

```
ContractService.execute (typed shape) ─▶ executeTyped ─▶ ProductionEngine.generate ─▶ TypedRunner ─▶ TypedWorker
ContractService.evaluateRecognition ─▶ ProductionEngine.generate (synthetic "claim" seed leaf)
ContractService.evaluateTyped ─▶ matchedInputs(trial rules) ─▶ ProductionEngine.generate (parent & trial)
ContractService.improveTyped ─▶ evaluateTyped + selectPromote when recommended
ContractService.renderArtifact ─▶ Renderers.renderScene / renderManifest (per kind)
ProductionEngine.generate ─▶ Fragments.compose(outKind, ...) / typed_links persistence / setName
AuthorStore.validateRule ─▶ ProductionRule.parse fallback after CompositionRule.parse
Generator.generate ─▶ skips typed productions (parses CompositionRule, continues on failure)
```

**Call paths into the legacy engine (to be retained and widened):**

```
GeneratorView (ui) ─▶ Generator.generate
Generator.generate ─▶ CompositionRunner ─▶ CompositionWorker (CLIPSJNI)
ContractService.execute (token surface / executeLegacy) ─▶ Generator
Benchmark / TrialRunner.prepare / Improvement evaluation ─▶ Generator
GrammarStore.fork/recombine stores rules; Generator/AuthorContext read them (CompositionRule.parse)
```

## 2. File audit table

| File | Decision | Basis |
|---|---|---|
| `generation/Generator.java` | **RETAIN (adapt)** | Behavioral reference; already implements overlapping colors, recursion, positions, repetition, VALID seed reservoir. Minor: relabel the typed-skip comment; later gates widen rules to ordered fixed/slot productions. |
| `clips/CompositionRule.java` | **RETAIN (adapt)** | The binary special case; canonical validated form. Later gates generalize to ordered [fixed\|slot] sequences lowering to the same worker protocol. |
| `clips/CompositionRunner.java`, `clips/CompositionWorker.java` | **RETAIN** | The one real CLIPS execution model (bounded, quarantined, exact arities). |
| `clips/SmokeWorker.java`, `clips/NativeSmoke.java` | **RETAIN** | Trusted native smoke. |
| `generation/ProductionEngine.java` | **DELETE** | Rejected second engine (kind dispatch, no corpus seed, self-composition ban). |
| `clips/ProductionRule.java`, `clips/TypedRunner.java`, `clips/TypedWorker.java` | **DELETE** | Rejected typed protocol; no active fallback. |
| `generation/Renderers.java` | **DELETE** | Hard-coded renderers; remove from production path. |
| `api/ContractService.java` | **ADAPT** | Remove `executeTyped`/`evaluateTyped`/`improveTyped`/`evaluateRecognition` + helpers and `renderArtifact`/`persistExecution`; keep replay/journal, exact refs, sealed versions, `selectPromote`, evidence, legacy `execute`, `inspectExecution` (historical typed executions remain readable). `execute` rejects typed-request shapes explicitly (retired semantics), never reinterprets them as English. |
| `api/Contract.java`, `api/Canonical.java`, `api/OperationJournal.java`, `api/Ref.java`, `api/ProductionSystem.java`, `api/Artifact.java`, `api/Port.java` | **RETAIN** | Generic contract infrastructure; no second implementation. Typed schema constants remain as historical identifiers (byte-identical contract file `docs/PRODUCTION_INTEGRATION_CONTRACT.md` untouched). |
| `fragments/Fragments.java` | **ADAPT** | Remove `typedLeaf`/`compose(kind)`/`setName` (typed fingerprints); retain `atom`, token `compose`, `composeInTransaction`, `tokens`. DB tables/columns (`fragments.kind`, `fragments.name`) stay for historical reads. |
| `author/Proposal.java`, `author/AuthorContext.java`, `author/AuthorStore.java`, `author/TrialRunner.java` | **ADAPT** | Composition-only validation. Parent versions containing typed-era rules stay readable: AuthorContext labels them retired, AuthorStore.stage refuses the trial while typed rules remain (`require explicit fork/conversion`), TrialRunner/Benchmark keep using `Generator` (which skips typed rules). Wider spans (source IDs + offsets) and ordered/slot rule form are Gates B–D. |
| `production/GrammarStore.java` | **RETAIN (adapt later)** | fork/recombine stay; `recombine` already validates via `CompositionRule.parse` and therefore refuses typed donor rules (explicit conversion marker). |
| `evaluation/Benchmark.java`, `improvement/QuickLearning.java`, `oracle/*`, `learning/*`, `population/*`, `telemetry/*` | **RETAIN** | English/experiment machinery; engine-agnostic. |
| `corpus/*` (CorpusImporter, Tokenizer, Utterances, ConversationArchive, ArchiveImporter) | **RETAIN (adapt Gate B)** | Lossless spans, folder import, transcript boundaries are Gate B work on this base. |
| `ui/*`, `app/*` | **RETAIN (adapt Gates B/E/F)** | Generator view drives `Generator`; LibraryViews RULES SQL already exposes all stored `clips_text` (typed-era history readable). Chat tab and source-import UI are later gates. |
| `persistence/Database.java`, `Sql.java`, `src/main/resources/schema/*` | **RETAIN** | Additive migrations only; historical tables (`fragments.kind/name`, `execution_*`, `typed_links`, schema registry) remain untouched and readable. |
| `src/test/java/.../TypedEngineTest.java`, `DomainProductionTest.java`, `TypedEvaluationTest.java` | **DELETE** | Tests of the rejected architecture; superseded by `UnifiedEngineTest` (Gate A invariants) on the one engine. Legacy regression tests (GenerationTest, ContractTest legacy path, Foundation, Persistence, Author, Oracle, ActiveLearning, Archive, Benchmark, Improvement, QuickLearning, Population*, Recombination, ModelSettings, Telemetry) retained. |
| `src/test/java/.../GenerationTest.java` and other legacy tests | **RETAIN** | English regressions remain meaningful. |

## 3. Persisted typed-only data and history-readability strategy

Typed-era persisted rows (created by commits `28abbfb..8a5ea6e`) can exist in real user databases:

- `productions` rows whose `clips_text` is the typed `item`-based form (`version_productions` links them to sealed versions).
- `fragments` rows with `kind != 'tokens'`, `structural_key` prefix `k:<kind>:` (typed leaves/composites), and `name` values.
- `typed_links`, `execution_runs/inputs/ports/outputs` (typed execution traces), schema registry rows for `dumbmachine/scene-claims` and `dumbmachine/software-source`, artifacts whose `schema_ref` uses those schema ids.

None of these rows are deleted or rewritten. Their status after this change:

| Data | Readable as | Executable? |
|---|---|---|
| Typed `productions.clips_text` | Listed verbatim in LibraryViews "Productions / Versions", in `systemHash` (identity unchanged), in AuthorContext labeled `(RETIRED typed-era production; unexecutable)`. | **No** — `Generator` skips them (`CompositionRule.parse` failure); `AuthorStore.stage` refuses to author on a parent while any remain; `GrammarStore.recombine` refuses them as donor rules. |
| Typed fragments (`kind`, `k:` composite keys, `name`) | Queriable via existing inspectors; surfaces/children intact. | **No** — no engine consumes `kind`; used only via explicit conversion. |
| `typed_links`, `execution_*` | `ContractService.inspectExecution` and raw SQL remain available. | **No** — no writes; read-only historical traces. |
| Named artifacts / scene/manifest artifacts | `artifacts(Ref)` + `findArtifact(Ref)` content-hash reads remain. | Read-only; no new renderer produces them. |

**Conversion rule (explicit, never silent):** a typed-only historical system gains executability only by an explicit, deliberate new trial that removes the typed productions (proposal `remove` list) and re-expresses the intent as composition rules/memberships — or by owner-approved migration. We will not relabel prior typed artifacts as English compositions or alter sealed version identity.

## 4. Removal sequence mapped to gates

1. **Gate A (this change):** delete/retire the typed engine classes, remove typed dispatch and renderer/fitness paths from `ContractService`, restrict authoring to `CompositionRule`, keep typed history readable, add `UnifiedEngineTest` covering the owner-approved invariants (overlap, recursion, repetition in distinct positions, learned-color output, exact round-trip derivation, deterministic no-duplicate derivations, journal replay, identity preservation, no input-kind).
2. **Gate B:** lossless corpus snapshots + exact spans + transcript ingestion + Corpus UI (extends `corpus/` and `ui/LibraryViews`).
3. **Gate C:** recognition/completion as queries over the same rules (new worker directions, not a second engine).
4. **Gate D:** proposals reference exact spans; scripted author generalization on source/conversation corpora via matched experiments.
5. **Gate E:** tiny real source corpus → colors/productions → exact `.java` export + known-safe local compile.
6. **Gate F:** integrated Chat tab as a thin client of the common completion operation with telemetry.
7. **Gate G:** owner checklist and honest verification reporting.

No active fallback to `ProductionEngine` remains after Gate A; the one fragment/color/rule representation and one CLIPS execution model (`CompositionRunner`/`CompositionWorker`) is authoritative.