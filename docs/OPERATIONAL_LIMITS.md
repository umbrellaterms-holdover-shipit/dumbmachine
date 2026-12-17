# Operational limits — production/1.0 implementation

These are the documented boundaries of the current implementation. They are
owned by DumbMachine and updated when the limits change; never under-state them.

## Execution and rule surface

- **Restricted authoring surface only.** The legacy binary token rule
  (`CompositionRule`) and the typed rule (`ProductionRule`: two ordered `item`
  patterns, one `item` output, optional one `link`) are the only rule forms
  accepted at staging. Arbitrary CLIPS (calls, I/O, other templates) is rejected
  by host validation and never reaches a worker.
- **Workers are quarantined.** Each generation round forks a fresh worker JVM
  with a wall-clock and memory cap; the typed worker rebuilds rule text purely
  from host-validated descriptors. This CLIPSJNI build rejects deftemplate
  patterns in rules, so the typed worker matches ordered facts and reads result
  facts by named slots, exactly like the legacy worker. Workers enforce fixed
  arity, bounded candidate/link counts and self-composition is refused by the
  host engine. Process teardown reclaims the native CLIPS environment.
- **Recognition semantics.** A generation reports one of:
  `COMPLETE | PARTIAL_BOUNDED | NO_DERIVATION_WITHIN_BOUNDS | TIMEOUT_UNKNOWN |
  INVALID_REQUEST | EXECUTION_FAILED | CANCELLED`. Bounded absence is never
  evidence of invalidity or impossibility.
- **Typed items are structural.** Typed leaves have depth 1 (legacy tokens keep
  depth 0); composite canonical surfaces are kind plus ordered child surfaces;
  legacy token structural keys are unchanged so existing derivations still
  match.

## Contract surface

- Identifiers are string refs with canonical content hashes; no database row id
  is a global identity. Exact refs (namespace/id/version/contentHash) are
  validated at admission for execution, evidence and promotion; tampered
  hashes are rejected before any work. Hash canonicalization is deterministic
  sorted-key JSON (dumbmachine.api.Canonical) + SHA-256.
- Every mutating operation and execution is journal-backed and durable:
  same operation id + same request returns the stored result (or the stored
  rejection) without re-dispatching paid or compute work; requested-hash
  conflicts fail; resume is never a replay of paid calls. Typed executions
  persist input bindings (ports -> artifact refs -> typed fragments), requested
  output ports and produced outputs, inspectable by the execution ref.

## Rendering, learning and evidence

- Fiction scenes are rendered into usable prose from ordered leaf claims;
  software manifests are rendered into valid JSON file manifests with per-unit
  content hashes. The token surface keeps its legacy render. No separate
  generation engine and no hard-coded demo generators.
- Evidence is event-based and append-only: observations are authoritative
  source events (event ids are source-namespaced), judgments and conclusions are
  separate records; corrections supersede an earlier ref without deleting it.
  Binary English validity is one criterion, not the universal format.
- Typed-domain matched evaluation (evaluateTyped) runs parent and trial under
  matched settings for a kind, records observations and criterion judgments,
  and produces policy-versioned conclusions; external evidence joins a
  conclusion's observation refs but never overrides structural observations.
  Promotion remains an explicit, CAS-protected, journaled operation.
- The sparse membership/committee/active-scoring family remains the naturalness
  criterion family, used by the token-surface learning loop.

## Domains and software

- `dumbmachine/scene-claims` (GRAPH) and `dumbmachine/software-source`
  (MANIFEST) are host-registered schema definitions; fictional scenes and
  software source manifests are produced by the same typed engine.
- **Generated software is NOT sandboxed.** Compiling or running generated
  software is explicit operator activity and can affect the host; viewing or
  importing an artifact does not execute it. Dedicated isolation for generated
  software is explicitly deferred by owner decision. Tests and code delivered
  by players are subject to the same production-rule requirement; specifications
  and assertions may be written directly.

## Headless library

- `out/lib/dumbmachine-core.jar` excludes the JavaFX shell (`ui/`, `app/`);
  `tools/verify-headless.ps1` proves capabilities, real CLIPS generation,
  evidence intake and a promotion conclusion with no JavaFX on the classpath.
- Contract versioning is explicit (`production/1.0`); incompatible versions
  fail before any spending.

## Tests, spend and honesty

- The offline suite runs real SQLite and native CLIPS; no paid inference is
  made by the implementation or its tests. Ledger and schema changes are
  additive and preserve existing English versions, evidence and accounting.
- Where behavior is unverified on the target (packaged JavaFX app, live
  providers), STATUS/DOCUMENTATION records the limitation instead of claiming
  verification.
