<!-- Ratchet generated index; do not edit. -->
# dumbmachine::clips

## Symbols

- [dumbmachine::clips::CompositionRunner](../symbols/dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md) (class, 10 members) — [src/main/java/dumbmachine/clips/CompositionRunner.java](../../../../src/main/java/dumbmachine/clips/CompositionRunner.java)
  - Bounded native CLIPS execution in a quarantined worker JVM. Runs one validated rule set (canonical elements, any arity; constant zero-slot rules have no firing he
...\[excerpt omitted\]...
the worker derives color facts with conflict and alternative semantics. The classic run path is unchanged for COMPOSE-only rule sets.
  - Members: Fact, Candidate, Round, Derived, ClassifyRound, CompositionRunner, run, classify, structuralHolds
- [dumbmachine::clips::CompositionWorker](../symbols/dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md) (class, 10 members) — [src/main/java/dumbmachine/clips/CompositionWorker.java](../../../../src/main/java/dumbmachine/clips/CompositionWorker.java)
  - Runs only fixed templates and validated rules lowered from CompositionRule (COMPOSE and CLASSIFY kinds; protocol v2, plan Section 3.2). Rules arrive in canonical 
...\[excerpt omitted\]...
 Response rows: D \<handle\> \<color\> \<production\> \<basis\> \<confidence\> derived facts, C ... composition candidates and DONE \<firings\> .
  - Members: main, emitDerived, hasConflict, linked, confidence, slot, slots, quote, escape, unescape
- [dumbmachine::clips::NativeSmoke](../symbols/dumbmachine-clips-NativeSmoke-classdumbmachine-1-1clips-1-1-native-smo-fe3f7d3cfa.md) (class, 2 members) — [src/main/java/dumbmachine/clips/NativeSmoke.java](../../../../src/main/java/dumbmachine/clips/NativeSmoke.java)
  - Members: NativeSmoke, run
- [dumbmachine::clips::SmokeWorker](../symbols/dumbmachine-clips-SmokeWorker-classdumbmachine-1-1clips-1-1-smoke-work-34bf2fbc58.md) (class, 1 members) — [src/main/java/dumbmachine/clips/SmokeWorker.java](../../../../src/main/java/dumbmachine/clips/SmokeWorker.java)
  - Trusted native integration fixture, executed only in a disposable process. Runs the classic binary composition AND the extended classification case (plan Section 
...\[excerpt omitted\]...
ependency on an already-derived color, and a COMPOSE rule consuming the derived color — through the real quarantined worker protocol.
  - Members: main

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions

- [colors](../database/colors-5f40adcebb.md)
- [derivations](../database/derivations-4008117351.md)
- [fragments](../database/fragments-d1525eb2d2.md)
- [productions](../database/productions-1754e706ee.md)
- [tokens](../database/tokens-c51e455b41.md)

## Tests mentioning source symbols

- [src/main/java/dumbmachine/clips/NativeSmoke.java](../../../../src/main/java/dumbmachine/clips/NativeSmoke.java)
- [src/test/java/dumbmachine/ClassificationTest.java](../../../../src/test/java/dumbmachine/ClassificationTest.java)
- [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java)
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java)
