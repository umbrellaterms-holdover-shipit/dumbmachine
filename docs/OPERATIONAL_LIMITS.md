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
  from host-validated descriptors. The worker enforces fixed arity for ordered
  item facts and bounded candidate/link counts. Process teardown reclaims the
  native CLIPS environment.
- **Recognition semantics.** A generation reports one of:
  `COMPLETE | PARTIAL_BOUNDED | NO_DERIVATION_WITHIN_BOUNDS | TIMEOUT_UNKNOWN |
  INVALID_REQUEST | EXECUTION_FAILED | CANCELLED`. Bounded absence is never
  evidence of invalidity or impossibility.
- **Typed items are structural.** Typed leaves have depth 1 (legacy tokens keep
  depth 0); composite canonical surfaces are kind plus ordered child surfaces;
  legacy token structural keys are unchanged so existing derivations still
  match.

## Learning and evidence

- The population coordinator, reservation ledger, shared-query wait, pause/
  resume and budget accounting are unchanged and apply to all domains.
- Evidence is event-based and append-only: observations are authoritative
  source events; judgments and conclusions are separate records; corrections
  supersede an earlier ref without deleting it. Binary English validity is one
  criterion, not the universal format.
- The sparse membership/committee/active-scoring family remains the naturalness
  criterion family; typed/structural evaluation uses deterministic engines and
  production-system evaluators (recognition verdicts under
  `dumbmachine/derivability/1`). Full criteria-parameterized matched comparison
  + promotion pipelines for typed domains are not yet wired; matched
  comparisons are currently exercised for the token-surface domain. This is an
  implementation limitation, not a designed restriction.

## Domains and software

- `dumbmachine/scene-claims` (GRAPH) and `dumbmachine/software-source`
  (MANIFEST) are host-registered schema definitions; fictional scenes and
  software source manifests are produced by the same typed engine, not by
  hard-coded generators.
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
  fail before any spending. Identifiers are string refs with content hashes;
  no database row id is a global identity.

## Tests, spend and honesty

- The offline suite (20 groups) runs real SQLite and native CLIPS; no paid
  inference is made by the implementation or its tests. Blue Raven repair has
  not been observed on this remote: ledger and schema changes here are
  additive and preserve existing English versions, evidence and accounting.
- Where behavior is unverified on the target (packaged JavaFX app, live
  providers), STATUS/DOCUMENTATION records the limitation instead of claiming
  verification.
