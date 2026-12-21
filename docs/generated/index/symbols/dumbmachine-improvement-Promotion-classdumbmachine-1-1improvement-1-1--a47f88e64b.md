<!-- Ratchet generated index; do not edit. -->
# dumbmachine::improvement::Promotion

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/improvement/Promotion.java](../../../../src/main/java/dumbmachine/improvement/Promotion.java) (snapshot line 6)

Conservative development-only policy. Never uses TEST hit counts.

Doxygen XML: [classdumbmachine\_1\_1improvement\_1\_1\_promotion.xml](../../doxygen/xml/classdumbmachine_1_1improvement_1_1_promotion.xml)

## Related documentation

- [Dumbmachine V3](../../../../README.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)
- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Asynchronous learner population — implementation specification](../../../MULTI_LEARNER_SPEC.md)
- [Operational limits — production/1.0 implementation](../../../OPERATIONAL_LIMITS.md)
- [AnaCat–DumbMachine shared production contract](../../../PRODUCTION_INTEGRATION_CONTRACT.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

- [src/main/java/dumbmachine/HeadlessSmoke.java](../../../../src/main/java/dumbmachine/HeadlessSmoke.java) — line 34
- [src/test/java/dumbmachine/BenchmarkTest.java](../../../../src/test/java/dumbmachine/BenchmarkTest.java) — line 75
- [src/test/java/dumbmachine/ContractTest.java](../../../../src/test/java/dumbmachine/ContractTest.java) — line 113
- [src/test/java/dumbmachine/CoordinatorTest.java](../../../../src/test/java/dumbmachine/CoordinatorTest.java) — line 93
- [src/test/java/dumbmachine/RecombinationTest.java](../../../../src/test/java/dumbmachine/RecombinationTest.java) — line 109
- [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java) — line 19
- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java) — line 302

## Members

- dumbmachine.improvement.Promotion.Promotion() — snapshot line 7
- record dumbmachine.improvement.Promotion.Decision(String outcome, String reason) — snapshot line 8
  - Referenced by: [dumbmachine.improvement.Promotion.decide](dumbmachine-improvement-Promotion-classdumbmachine-1-1improvement-1-1--a47f88e64b.md)
- static Decision dumbmachine.improvement.Promotion.decide(Benchmark.Measurement parent, Benchmark.Measurement trial) — snapshot line 9
  - References: [dumbmachine.improvement.Promotion.bound](dumbmachine-improvement-Promotion-classdumbmachine-1-1improvement-1-1--a47f88e64b.md), [dumbmachine.improvement.Promotion.Decision](dumbmachine-improvement-Promotion-classdumbmachine-1-1improvement-1-1--a47f88e64b.md)
- static double dumbmachine.improvement.Promotion.bound(Benchmark.Measurement m, boolean lower) — snapshot line 24
  - References: [dumbmachine.evaluation.Benchmark.interval](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
  - Referenced by: [dumbmachine.improvement.Promotion.decide](dumbmachine-improvement-Promotion-classdumbmachine-1-1improvement-1-1--a47f88e64b.md)
