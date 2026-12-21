<!-- Ratchet generated index; do not edit. -->
# dumbmachine::clips::CompositionRunner

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/clips/CompositionRunner.java](../../../../src/main/java/dumbmachine/clips/CompositionRunner.java) (snapshot line 17)

Bounded native CLIPS execution in a quarantined worker JVM. Runs one validated rule set (canonical elements, any arity; constant zero-slot rules have no firing he
...\[excerpt omitted\]...
the worker derives color facts with conflict and alternative semantics. The classic run path is unchanged for COMPOSE-only rule sets.

Doxygen XML: [classdumbmachine\_1\_1clips\_1\_1\_composition\_runner.xml](../../doxygen/xml/classdumbmachine_1_1clips_1_1_composition_runner.xml)

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [colors](../database/colors-5f40adcebb.md) — source line 39
- [tokens](../database/tokens-c51e455b41.md) — source line 70

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ClassificationTest.java](../../../../src/test/java/dumbmachine/ClassificationTest.java) — line 4
- [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java) — line 4
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java) — line 19

## Members

- record dumbmachine.clips.CompositionRunner.Fact(long handle, long color) — snapshot line 22
  - Referenced by: [dumbmachine.generation.Mechanics.Fills.build](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.ClassificationTest.main](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md), [dumbmachine.learning.PredictionCache.observedFacts](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.generation.Mechanics.Chart.snapshotFacts](dumbmachine-generation-Mechanics-Chart-classdumbmachine-1-1generation--b7fa9df5e1.md), [dumbmachine.GateCMechanicsTest.workerBoundsAndProtocol](dumbmachine-GateCMechanicsTest-classdumbmachine-1-1-gate-c-mechanics-t-58cf04003e.md)
- record dumbmachine.clips.CompositionRunner.Candidate(long color, long production, List\< Long \> slots) — snapshot line 23
  - Referenced by: [dumbmachine.clips.CompositionRunner.classify](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md)
- record dumbmachine.clips.CompositionRunner.Round(List\< Candidate \> candidates, long firings, boolean capped) — snapshot line 27
  - Referenced by: [dumbmachine.clips.CompositionRunner.classify](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.clips.CompositionRunner.ClassifyRound](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.clips.CompositionRunner.run](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md)
- record dumbmachine.clips.CompositionRunner.Derived(long handle, long color, long production, Basis basis, double confidence) — snapshot line 28
  - Referenced by: [dumbmachine.clips.CompositionRunner.classify](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md)
- record dumbmachine.clips.CompositionRunner.ClassifyRound(Round round, List\< Derived \> derived) — snapshot line 29
  - References: [dumbmachine.clips.CompositionRunner.Round](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md)
  - Referenced by: [dumbmachine.clips.CompositionRunner.classify](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.clips.CompositionRunner.classify](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md)
- dumbmachine.clips.CompositionRunner.CompositionRunner() — snapshot line 30
- static Round dumbmachine.clips.CompositionRunner.run(List\< CompositionRule \> rules, List\< Fact \> facts, int cap, Duration timeout) — snapshot line 33
  - COMPOSE-only run, unchanged semantics (no materials: CLASSIFY rules are skipped).
  - References: [dumbmachine.clips.CompositionRunner.classify](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.clips.CompositionRunner.Round](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md)
  - Referenced by: [dumbmachine.generation.Mechanics.Fills.build](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.ClassificationTest.main](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md), [dumbmachine.generation.Mechanics.Chart.run](dumbmachine-generation-Mechanics-Chart-classdumbmachine-1-1generation--b7fa9df5e1.md), [dumbmachine.GateCMechanicsTest.workerBoundsAndProtocol](dumbmachine-GateCMechanicsTest-classdumbmachine-1-1-gate-c-mechanics-t-58cf04003e.md)
- static ClassifyRound dumbmachine.clips.CompositionRunner.classify(List\< CompositionRule \> rules, List\< Fact \> facts, Map\< Long, String \> materials, int cap, Duration timeout) — snapshot line 42
  - Classification run: derives color facts from CLASSIFY rules over the given fragment materials, plus COMPOSE candidates consuming derived colors. ruleConfidence overrides the nominal per-rule confidence (default 0.9); derivedBy supplies derived-by production facts per handle.
  - References: [dumbmachine.clips.CompositionRunner.classify](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.clips.CompositionRunner.ClassifyRound](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md)
  - Referenced by: [dumbmachine.clips.CompositionRunner.classify](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.learning.PredictionCache.classify](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.generation.Mechanics.loadReservoir](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.ClassificationTest.main](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md), [dumbmachine.clips.SmokeWorker.main](dumbmachine-clips-SmokeWorker-classdumbmachine-1-1clips-1-1-smoke-work-34bf2fbc58.md), [dumbmachine.constraints.RuleTaskService.predict](dumbmachine-constraints-RuleTaskService-classdumbmachine-1-1constraint-c0173dc797.md), [dumbmachine.clips.CompositionRunner.run](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md)
- static ClassifyRound dumbmachine.clips.CompositionRunner.classify(List\< CompositionRule \> rules, List\< Fact \> facts, Map\< Long, String \> materials, Map\< Long, Double \> ruleConfidence, Map\< Long, List\< Long \> \> derivedBy, int cap, Duration timeout) — snapshot line 46
  - References: [dumbmachine.clips.CompositionRunner.Candidate](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.clips.CompositionRunner.ClassifyRound](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.clips.CompositionRule](dumbmachine-clips-namespacedumbmachine-1-1clips-7dd31c5ca9.md), [dumbmachine.clips.CompositionRunner.Derived](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.clips.CompositionWorker.escape](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md), [dumbmachine.clips.CompositionRunner.Round](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.clips.CompositionRunner.structuralHolds](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.corpus.Tokenizer.tokenize](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md)
- static boolean dumbmachine.clips.CompositionRunner.structuralHolds(CompositionRule.Predicate p, String material, List\< Tokenizer.Token \> tokens) — snapshot line 116
  - Host-side evaluation of one structural predicate against the candidate's exact material (lazy; the only predicates evaluated are those referenced by applicable rules).
  - References: [dumbmachine.clips.CompositionRule](dumbmachine-clips-namespacedumbmachine-1-1clips-7dd31c5ca9.md)
  - Referenced by: [dumbmachine.clips.CompositionRunner.classify](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md)
