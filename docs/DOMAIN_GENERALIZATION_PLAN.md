# DumbMachine domain generalization — architecture plan

> **SUPERSEDED (2026-12-17):** The owner rejected the typed/domain-specific production direction. Read [STANDALONE_PRODUCTION_CORRECTION.md](STANDALONE_PRODUCTION_CORRECTION.md) for the active implementation mandate. This file is retained for historical context only; its conflicting production and integration instructions are suspended.

Status: **Plan** (no implementation). Companion to `docs/CRIMSON_PANDA_REPAIR_PLAN.md` (repair) and
`docs/MULTI_LEARNER_SPEC.md` (population learning). Replaces no existing machinery; every generalization
step must keep the English grammar domain and its accumulated state working.

Scope: generalize DumbMachine (DM) from an English grammar learner into a domain-independent
**production-system learner**. English grammar, fiction generation and software generation become
instances of one machine. AnaCat owns agency/objectives/economics/publication/judiciary; DM owns
production execution and scientific learning. The plan covers architecture, source-level changes,
migration, dependency ordering, AnaCat integration-contract corrections, and acceptance criteria — it
does not implement anything.

---

## 1. Guiding principles

1. **No parallel engine.** The same fragment/color/version/population/evidence machinery is parameterized
   by domain. Generalizing means widening invariants, not forking code paths.
2. **Preserve what works.** Existing English grammars, sealed versions, learner lineages, evidence cache,
   accounting, reproducibility and experimental rigor stay intact. Migrations are additive-only.
3. **Observations are immutable and interpretation-free.** A raw observation never changes because a new
   criterion arrives. Interpretation lives in explicit criteria → judgments → conclusions.
4. **Execution stays restricted and host-validated.** CLIPS remains the actual inference engine inside
   quarantined workers; the authoring surface is widened only by a validated, bounded protocol.
5. **Binary linguistic validity becomes one criterion**, not the universal evidence format.
6. **Domains are data, not code.** A domain is a configuration bundle: artifact kinds, import/export,
   renderers, constraints, goal syntax, evaluator defaults. No new engine per domain.

---

## 2. Inventory: what generalizes, what is English-specific, what must widen

| Component | Today (English-bound) | Generalization |
| --- | --- | --- |
| `corpus/Tokenizer`, `render` | NFC normalization, English whitespace/punctuation rendering | Move to per-domain canonical renderers behind a `Domain` interface; the identity key stops being "token list hash" and becomes "canonical artifact form hash" |
| `corpus/Utterances` | English sentence splitting (`BreakIterator(Locale.ENGLISH)`) | Per-domain segmentation; text/archive importers stay the *prose* importers; structured domains get their own importers behind the same `corpus_sources`/provenance chains |
| `fragments/Fragments` | Ordered token spans; `structural_key` = token id list; token_count/depth | **Widens**: typed items (`kind`, structure key over typed children + tokens), bounded arity/depth per kind. The `composeInTransaction` INSERT-OR-IGNORE concurrency fix is reused unchanged |
| `colors` | Arbitrary learned affordances (already domain-free) | Keep as-is: attributes/features on typed items |
| `clips/CompositionRule` | Single binary `(has-color ?a L) (has-color ?b R) => (assert (candidate (left ?a) (right ?b) (color Z) ...))` | **Widens** to a validated restricted CLIPS subset: host-defined typed deftemplates (e.g. `artifact`, `link`, `axis`), rule form checked by an expanded validator, host re-validates lineage. The "restricted surface + host validation + worker quarantine" architecture is preserved |
| `clips/CompositionWorker` | Line protocol `R/F` in → `C/DONE` out; linear left+right candidates | **Widens** to `module`-scoped typed facts (`A\tkind\tid\t...`), `O` lines for typed artifact outputs + `L` for intermediate links; still one native `Environment`, still destroyed by process teardown |
| `clips/CompositionRunner` | Forks one worker JVM per round, wall-clock timeout | Keep; generalize payloads; keep all bounds (rules ≤128, facts ≤3000, firing cap, memory cap) |
| `generation/Generator` | Seed pool of token fragments; rounds compose left+right into longer token sequences; single `surface` | **Widens**: seed pool of typed facts; rounds apply rules to closure under budget; collect *requested artifact kinds* + goals/constraints; outputs carry nested structure and derivation trace; keeps directed/random/exhaustive modes and the recognition triad (derivable / bound-exhausted / unknown-timeout) |
| `derivations` | Binary trees over fragment ids | **Widens** to a general DAG over typed items and typed links (intermediate structures). Same `record()` idempotency (INSERT OR IGNORE + children) |
| `production/GrammarStore` | Immutable sealed versions, parents, memberships, fork/recombine | Generalizes **as-is** (already domain-free). Recombination (two-parent, explicit conflicts) already supports multiple domains |
| `learning/EvidenceStore`, schema `queries`/`observations` | `Query(kind,candidate,context,criterion,oracle_version)`; observations = one judgment per query | **Widens to evidence 2.0**: criteria registry; evaluator identity replaces bare `oracle_version`; observations stay immutable; add `judgments` (interpretation under a criterion) and `conclusions` (derived decisions with provenance). Observations from different criteria never overwrite each other |
| `oracle/OracleQueue`, `FakeOracle`, `OpenRouterOracle` | Batch dispatch, budget, cache, shared-query wait — domain-free | Keep; the `Oracle` interface becomes one *evaluator* kind; binary VALID/INVALID/UNCERTAIN is the output vocabulary of *some* criteria only |
| `learning/Committee`, `SparseMembership`, `ActiveScoring`, `Frontier` | Text-slot naturalness model family | Keep as the default *naturalness criterion* family; add interfaces so structural criteria use deterministic evaluators (including production systems as evaluators) instead of a sparse model |
| `evaluation/Benchmark`, `improvement/Promotion` | Matched fixed samples over composed token surfaces; `fullyBinary()` = valid+invalid==sampled | **Widen profile/metrics**: matched samples over typed artifacts; `Promotion.decide` gains a metric-family parameter; the conservative matched-pair rule and "no winner from incomparable runs" are unchanged |
| `author/Proposal`, `AuthorStore.stage`, `AuthorContext` | JSON patch over spans/colors/rules; English prompt | **Widen the patch** to typed items/attributes/rules/removals/retractions; prompts are per-domain; `exp-r<runId>-` namespace, staging validation, and no-parent-mutation rules are unchanged |
| `improvement/*`, `population/*` | Coordinator, ledger, generations, sessions — already domain-free | Unchanged core; only encoded English assumptions move into the domain bundle (token minimums, naturalness criteria defaults, context sampling) |
| `BenchmarkTest`-style graph/UI; `LearnView`, `GeneratorView`, `OfferingView` | English labels, token fields | Domain selector; artifact inspectors; criteria/evaluator pickers |

**Conclusion of the inventory:** fragments, colors, versions, parents, recombination, the population
coordinator, reservation ledger, shared-query wait, pause/resume, telemetry and accounting generalize
without replacement. The parts that must **widen** (not fork) are: the authoring/execution surface
(rule subset + worker protocol + generator), the fragment model (typed items), and the evidence model
(criteria/evaluators/judgments/conclusions). Nothing needs a parallel engine.

---

## 3. Target architecture

```
                         ┌──────────────── AnaCat ─────────────────┐
                         │ agency, objectives, economics,          │
                         │ publication, judiciary                   │
                         │ (reads corrected contracts, §6)          │
                         └──────────────────┬───────────────────────┘
                                            │ async external evidence, challenge requests
 ┌──────────────────────────────────────────▼──────────────────────────────────────────────┐
 │ DumbMachine core (library; no FX; one Connection per tracked op; CLIPS quarantined)     │
 │                                                                                          │
 │  Domain bundle (data): artifact kinds · importers/exporters · renderers · constraints ·  │
 │                        goal syntax · evaluator defaults · per-domain prompts             │
 │  ┌───────────────┐ ┌───────────────┐ ┌──────────────────┐ ┌───────────────────────────┐ │
 │  │ Execution     │ │ Evidence 2.0  │ │ Learning         │ │ Population/coordination  │ │
 │  │ restricted    │ │ observations  │ │ committee/models │ │ learners · ledger ·       │ │
 │  │ CLIPS subset  │ │ criteria      │ │ selectors        │ │ generations · comparisons│ │
 │  │ worker v2     │ │ evaluators    │ │ promotion policy │ │ recombination             │ │
 │  │ generator +   │ │ judgments     │ │ (configurable)   │ │ (unchanged core)          │ │
 │  │ recognition   │ │ conclusions   │ └──────────────────┘ └───────────────────────────┘ │
 │  └───────────────┘ └───────────────┘                                                    │
 └──────────────────────────────────────────────────────────────────────────────────────────┘
```

### 3.1 Domain bundle (new package `dumbmachine.domain`)
`Domain` interface: `id()`, `artifactKinds()` (typed kinds with arity/depth/structure bounds),
`normalize(artifact)` (canonical identity), `renderer(kind)`, `importers()` (mapping corpus sources to
typed items), `goalParser()`, `constraintValidator(kind)`, `defaultCriteria()`, `prompt(domain)`.
Seed `grammar-english` carrying today's tokenizer/renderer/utterances/criteria — i.e. the English
domain is the first bundle, not a special case.

### 3.2 Typed fragments and artifacts
- Extend `fragments` with `kind` (text: token span; scene: claim/entity; code: declaration/expression)
  and generalize `structural_key` (kind + ordered children + scalar fields). `token_count` becomes
  `unit_count` bound; `depth` stays.
- New `artifacts` table: outputs of execution with `kind`, canonical `surface`/serialization,
  `fragment_id` (root item), `derivation_id`, `schema`/`goal` conformance status.
- Multiple outputs per derivation and multiple inputs per request become first-class (a rule may assert
  several artifact facts; the host collects by kind).

### 3.3 Execution (restricted rule subset + worker v2)
- Replace the hard-coded `CompositionRule` regex form with a validated subset model:
  `defrule <name> <typed-pattern>* => (assert (<fact> ... )* )` where templates are registered host-side
  (`artifact <kind>`, `link <from> <to> <label>`, `feature <item> <color>)`), no calls/`system`/`open`,
  no benchmarked facts beyond registered templates, monotonic asserts only. Host re-validates every
  emitted fact (kind exists, IDs positive, bounds) and rejects unknown productions — preserving the
  "never run arbitrary authored rules unsandboxed" rule.
- Worker protocol v2: request rows carry typed facts; result rows carry typed artifact outputs, links,
  firings, and the bounded/truncated flag. The runner/worker contract stays "one request file, one
  worker JVM, wall-clock + memory caps, process teardown reclamation".
- `Generator` becomes kind/ goal-aware: rounds loop rules to closure under budget; outputs collect
  artifacts of requested kinds satisfying goal/constraints; recognition exposes
  `derivable | bound-exhausted | timeout-unknown` per requested artifact. Existing directed (required
  tokens/colors/positions), random/bounded, and exhaustive-small modes are preserved per kind.

### 3.4 Evidence 2.0 (with the observation/judgment/conclusion separation)
- **Observations** (immutable): raw measured facts keyed by `Query(kind, candidate, context, criterion,
  evaluator)` — the current `queries`/`observations` tables stay, with `oracle_version` generalized as
  an evaluator identity string plus a new `evaluators` registry.
- **Criteria** (new `evaluation_criteria`): `id, name, identity, kind` (binary/ordinal/qualitative),
  `unitVocabulary`, `evaluator-default`, `selectionPolicy` default, provenance. Seed
  `natural-english-v1`, `natural-fragment-v2` (binary, evaluator openrouter/* and fake/demo-v1).
- **Judgments** (new `judgments`): `query_ref, criterion_ref, evaluator_ref, outcome, provenance,
  weight, as-of` — an *interpretation of one or more observations* under a criterion; several judgments
  may coexist for one candidate under different criteria; reader sentiment and judicial findings get
  their own criteria (e.g. `anaCat.reader.v1`, `anaCat.judicial.v1`) and never overwrite structural
  observations.
- **Conclusions** (new `conclusions`): derived decisions (promotion, comparison winner, integrity
  outcome) with a provenance chain of (observations, judgments, policy/rule version). `Promotion.decide`
  output becomes one conclusion type.
- **Evaluators** are named, versioned procedures implementing a widened `Evaluator` interface
  (`identity()`, `judge(query, criterion) -> Observation|Judgment`). OpenRouter oracle, fake oracle,
  and **production systems themselves** (a sealed grammar version run as an evaluator over typed
  inputs) are all evaluators. This gives "production systems as evaluators" without a second engine.
- **Quantitative/qualitative evidence**: criterion `kind` decides encoding. Quantitative evidence can
  be joined at the judgment level (scores, measures); the observation row stays the raw unit.

### 3.5 Learning (same machinery, parameterized)
- `Committee`, `SparseMembership`, `ActiveScoring`, `Frontier` remain the default naturalness family;
  `ActiveScoring.refresh` filter widens from "one oracle_version/criterion" to "nominated criteria".
- Selection policies become configurable per criterion and reusable across learners and populations
  (the existing `AcquisitionSelector` seam becomes a registry; random/uncertainty/impact/diversity
  remain, criteria-aware scoring pluggable).
- `TrialRunner`, `Benchmark`, `Promotion` widen: union experiments over typed artifacts; profiles gain
  metric families (valid-novel productivity per artifact kind, payload efficiency, goal coverage);
  promotion policy is a named evaluator over conclusions. Matched settings/oracle identity/sample-size
  invariants and "no winner from incomparable runs" are kept.
- `AuthorContext.build` and `AuthorStore.stage` widen to the typed patch; everything the current
  repair cycle hardened (durable proposal namespaces, ordered adoption, seed-aware sampling, staging
  isolation, bounded recovery, busy retry, ledger accounting) is kept and simply re-targeted per
  domain.

### 3.6 Integration surface (public contracts for AnaCat)
New thin `dumbmachine.api` package exposing canonical envelopes (see §6) so AnaCat never touches
CLIPS, the schema, or internal SQL. Status vocab stays canonical (bounded/truncated/timeout/
no-match-is-not-invalid/ambiguity).

---

## 4. Source-level changes and migration strategy

### 4.1 Schema (additive; current v15 is pinned by AnaCat)
- `v16`: `domains(id,name,identity,config_json,created_at)`; `artifact_kinds(domain,kind,name,arity_min,arity_max,depth_max,unit_max)`; `evaluation_criteria(id,name,identity,kind,vocabulary,evaluator_default,prompt_hint)`; `evaluators(id,name,identity,kind,config_json)`; `judgments(id,query_ref,criterion_ref,evaluator_ref,outcome,provenance,weight,as_of,UNIQUE(query_ref,criterion_ref,evaluator_ref))`; `conclusions(id,kind,payload_json,provenance_chain,policy_ref,created_at)`; `artifacts(id,kind,canonical_surface,serialization,fragment_id,derivation_id,schema_status,goal_status)`.
- `fragments` gains `kind` (default `tokens` for existing rows) — non-destructive backfill; `token_count` kept as `unit_count` with a view.
- Existing `queries.kind/candidate/context/criterion/oracle_version` semantics remain valid; `oracle_version` keeps working as a legacy evaluator identity (read-only seed mapping into `evaluators`).
- No destructive migration ever runs on a real DB (per repair-plan discipline).

### 4.2 Dependency ordering (phases; each ends green on the existing suite)
- **P0 Domain & criteria scaffolding**: `Domain` interface + `grammar-english` bundle + schema v16 +
  criteria/evaluators seeding + observation/judgment plumbing (no behavior change). Gate: full existing
  suite green; English generator/learn flows byte-identical.
- **P1 Execution widening**: typed fragment/artifact model; rule-subset validator; worker v2; generator
  kind/goal/recognition; English domain re-targeted on top. Gate: GenerationTest/Improvement tests
  still green; a minimal non-English fixture (typed "assembly line" artifacts) exercises the same code.
- **P2 Evidence 2.0**: criteria registry live; multi-evaluator OracleQueue; async external-evidence
  intake (idempotent, conflict-safe); judgments/conclusions writes; production-system evaluator.
  Gate: offline fixtures for two criteria + external intake + no overwrite.
- **P3 Learning parameterization**: criteria-aware committee/scoring/selectors; Benchmark/Promotion
  metric families; Proposal/AuthorContext per-domain prompts. Gate: English learning curves unchanged;
  a second-domain population run (scripted author + deterministic evaluator) shows independent heads.
- **P4 Fiction vertical**: scene/claim artifact kinds; story domains; reader/judicial criteria intake;
  publication-shaped outputs with provenance. Gate: offline fiction fixtures (scripted author + fake
  evaluators) produce publishable artifacts with derivation provenance.
- **P5 Software vertical**: code artifact kinds; deterministic evaluators (parse/compile/run/check
  behind the worker quarantine or a scripted evaluator for offline tests); production-system-as-
  evaluator in one fixture. Gate: a tiny program-generating grammar is learned, executed, and
  evaluated by a production-system evaluator offline.
- **P6 Integration contracts**: `dumbmachine.api` envelopes, canonical statuses, AnaCat doc corrections
  (§6) + integration fixtures. Gate: deterministic offline AnaCat-style contract tests; existing
  economy-style suites stay green.

Each phase lands as small reviewable commits updating `docs/STATUS.md`; no paid inference; target
runtime verification recorded honestly when unavailable.

---

## 5. Corrections to AnaCat's `docs/dumbmachine-integration.md`

The AnaCat doc was read at `C:\Users\Admin\IdeaProjects\Anacat\docs\dumbmachine-integration.md` (385
lines, approved architecture). The following contract points need correction against the real DM
machinery before implementation:

1. **ExternalEvidence identity (doc §7.2).** The doc keys intake on `queryId` alone and maps outcomes
   to `VALID|INVALID|UNCERTAIN`. Real `queries` identity is
   `(kind, candidate, context, criterion, oracle_version)` with a UNIQUE constraint; `observations`
   require `raw_answer NOT NULL`, `input_tokens/output_tokens/elapsed_ms NOT NULL`, and
   `EvidenceStore.record` **throws on a conflicting judgment for the same query identity**. Corrections:
   intake must supply `(criterion, evaluator)` — reader sentiment and judicial findings use their own
   criteria/evaluator identities and **never** map onto structural VALID/INVALID; all required fields
   are mandatory; a conflicting outcome for the same identity is a separate criterion/evaluator, never
   an overwrite; and intake is idempotent via the existing `INSERT … ON CONFLICT(query_id) DO NOTHING`
   semantics.
2. **Promotion/selection (doc §6 `prodSelect`).** The doc treats `Promotion.decide` as the selector.
   Real `Promotion.decide` requires fully binary matched samples of composed token surfaces. Correction:
   DM exposes a **policy-parameterized selection call** over conclusions (metric family per domain);
   the current binary validity rule becomes the English default policy, not the universal gate.
3. **Provenance-authenticity (doc §8.3).** The doc's challenge ground ("the grammar's reach cannot
   produce the surface under the stated constraints") must use DM's **recognition triad**:
   `derivable | bound-exhausted-not-derived | timeout-unknown`. Bounded search absence is explicitly
   *not* invalidity in DM. Challenge evidence = derivation trace + seed/constraints + bounded-reach
   record + a deterministic derivability probe; judges never infer non-derivability from an exhausted
   bounded search alone.
4. **ProductionOutput (doc §5).** The envelope assumes one linear `surface` per output. Real
   generalization produces **typed artifacts**: multiple outputs per derivation, nested/intermediate
   structures, per-kind canonical serialization, and schema/goal conformance status (`satisfied |
   partial | unmet | unknown-bounded`). The corrected envelope carries these; `color`/`tokens` become
   optional kind-specific fields.
5. **Process/DB discipline (doc §3).** Correct: DM sessions and experiments require **one JDBC
   `Connection` per tracked operation, never shared across threads**; `Database.open` runs migrations
   (v1–v15 now, v16+ later) so AnaCat's "single writer" must still open per-operation connections and
   keep transactions short. If AnaCat runs `Improvement.run` as a library subroutine, the population
   `ResourceLedger` reservations are bypassed by design — but session budgets
   (`author_reserve`/`oracle_reserve`) still apply, and external-evidence writes must **not** touch the
   reservation ledger (they have no cost).
6. **Capability reasons (doc §6).** Unavailability reasons must canonicalize DM's status vocabulary
   (bounded/truncated, timeout, no-match-not-invalid, ambiguity) so AnaCat's offer book doesn't
   reinterpret bounded search as failure.
7. **Version pinning (doc §10).** DM schema is pinned at v15 in the doc; after P0 it becomes v16+.
   The correction is a contract header (`dumbmachine-contract: 2`) so AnaCat fails loudly on pin
   mismatch instead of assuming fields.
8. **Evaluation lanes (doc §7.1).** Correct, but wire it through criteria: structural validity =
   `evaluation_criteria` with DM evaluators; literary/readership = `anaCat.reader.*` criterion;
   judicial = `anaCat.judicial.*` criterion. All three land as first-class judgments; DM never conflates
   them in observations.

---

## 6. Public API envelopes (target)

`ProductionRequest` → `{domain, grammarVersion, outputSchema, goal, seed, pool, depth, bounds,
required[], artifacts[], positions{}/attributes{}, timeout, budgetHint}`.
`ProductionResult` → `{requestedKind, outputs[ProductionArtifact], firings, derivations, bounded,
status(derivable|bound-exhausted|timeout-unknown|no-match), constraints{satisfied|partial|unmet},
trace}`.
`ProductionArtifact` → `{kind, canonical, fragmentId, derivationId, schemaStatus, goalStatus, fields{}}`.
`ExternalEvidence` v2 → `{query{candidate, context, criterion, evaluator}, outcome, provenance{source,
caseRef}, raw, tokens, cost, elapsedMs}` (+ `asOf`).

---

## 7. Acceptance criteria

- **English regression:** the full existing offline suite (19 groups, native CLIPS) stays green across
  every phase; stored English grammars, lineages, evidence and accounting are byte-identical post-
  migration.
- **Generalization without a second engine:** one code path drives English grammar, fiction and
  software domains; `git diff` shows no domain-forked learning/coordination modules.
- **Typed execution:** a fixture domain (non-English) composes multi-input, multi-output, intermediate-
  structure artifacts through the same worker/generator; recognition reports the triad; invalid
  constraints rejected; bounded results reproducible under matched seeds.
- **Evidence semantics:** an observation is immutable across added criteria; two criteria produce two
  co-existing judgments for one candidate; a conflicting judgment for the *same* identity is rejected;
  binary validity is one criterion; quantitative and qualitative criteria both flow to conclusions.
- **Async external evidence:** offline fixtures ingest reader/judicial evidence idempotently, never
  overwrite structural observations, never touch the reservation ledger, and fold into
  committee/comparison/promotion conclusions.
- **Production systems as evaluators:** one sealed grammar version evaluates another system's artifacts
  (offline scripted evaluator) and its judgments enter the same evidence path.
- **Accounting/rigor:** reservations settle exactly once; shared-query caching unchanged; pause/resume,
  restart, and stale-RUNNING behavior identical; no paid inference in tests.
- **AnaCat contracts:** all §5 corrections adopted; deterministic offline fixtures against the corrected
  envelopes; contract header mismatch fails loudly.

---

## 8. Risks and open items

1. **Safe widening of the CLIPS surface** is the largest risk; keep templates host-registered, no
   callable functions, no I/O, memory/wall-clock caps, and the recognition triad. Explicitly out of
   scope: arbitrary rule languages or a second inference engine.
2. **Criteria calibration** (weights, qualitative→quantitative joins, selection policies) is
   experimental; keep policies named and auditable, never hard-wired into conclusions.
3. **Per-install migration** must be additive and backed up; v16 runs on real DBs only after offline
   fixtures pass; existing installs keep the repair-plan's non-destructive discipline.
4. **AnaCat doc drift** — the sibling doc pins DM at v15 and assumes binary evidence; corrections
   depend on DM P2/P6 contracts landing; AnaCat must consume the contract header, not the schema.
5. **GUI** — the Learn/Generator views gain domain and criteria pickers; automated JavaFX coverage
   remains unavailable in this environment (manual checklist per prior plan).
