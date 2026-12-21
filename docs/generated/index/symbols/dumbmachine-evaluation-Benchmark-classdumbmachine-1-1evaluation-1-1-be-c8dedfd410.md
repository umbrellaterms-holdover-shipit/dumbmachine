<!-- Ratchet generated index; do not edit. -->
# dumbmachine::evaluation::Benchmark

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/evaluation/Benchmark.java](../../../../src/main/java/dumbmachine/evaluation/Benchmark.java) (snapshot line 11)

Fixed-budget development measurement. Random validation sample frozen before labels are read.

Doxygen XML: [classdumbmachine\_1\_1evaluation\_1\_1\_benchmark.xml](../../doxygen/xml/classdumbmachine_1_1evaluation_1_1_benchmark.xml)

## Related documentation

- [Dumbmachine V3](../../../../README.md)
- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Gate G — owner independent testing (historical handoff)](../../../GATE_G_OWNER_TESTING.md)
- [Asynchronous learner population — implementation specification](../../../MULTI_LEARNER_SPEC.md)
- [Standalone production architecture — corrective implementation mandate](../../../STANDALONE_PRODUCTION_CORRECTION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [derivations](../database/derivations-4008117351.md) — source line 24
- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 49
- [version\_productions](../database/version-productions-dc40c785fe.md) — source line 50
- [sentences](../database/sentences-523411ab0c.md) — source line 78
- [source\_spans](../database/source-spans-15ecec5dbc.md) — source line 78
- [source\_files](../database/source-files-b2983be8c3.md) — source line 78
- [corpus\_sources](../database/corpus-sources-8e1383afa8.md) — source line 78
- [benchmark\_runs](../database/benchmark-runs-9c79e5d276.md) — source line 80
- [benchmark\_surfaces](../database/benchmark-surfaces-ac68346103.md) — source line 82
- [productions](../database/productions-1754e706ee.md) — source line 95
- [version\_memberships](../database/version-memberships-50583d2c85.md) — source line 96
- [fragments](../database/fragments-d1525eb2d2.md) — source line 97
- [colors](../database/colors-5f40adcebb.md) — source line 98
- [tokens](../database/tokens-c51e455b41.md) — source line 119
- [experiment\_candidates](../database/experiment-candidates-26af1d5b59.md) — source line 121
- [queries](../database/queries-07193df400.md) — source line 121
- [observations](../database/observations-bfc5a6b45b.md) — source line 121

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/BenchmarkTest.java](../../../../src/test/java/dumbmachine/BenchmarkTest.java) — line 4
- [src/test-retired/java/dumbmachine/GateD2ScopeTest.java](../../../../src/test-retired/java/dumbmachine/GateD2ScopeTest.java) — line 83
- [src/test-retired/java/dumbmachine/GateDLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateDLearningTest.java) — line 8

## Members

- final Connection dumbmachine.evaluation.Benchmark.c — snapshot line 37
  - Referenced by: [dumbmachine.evaluation.Benchmark.Benchmark](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.heldoutMaterial](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.prepare](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.read](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.recent](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.register](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.size](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.trainingMaterial](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.verify](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
- record dumbmachine.evaluation.Benchmark.Config(long version, Long excludedRule, long seed, int pool, int depth, int minTokens, int maxTokens, int firingCap, int resultCap, int sampleCap, Duration timeout, OracleQueue.Config oracle) — snapshot line 12
  - References: [dumbmachine.evaluation.Benchmark.Config](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.generation.Generator.Request](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md)
  - Referenced by: [dumbmachine.evaluation.Benchmark.Config](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.population.PopulationCompare.Config](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.api.ContractService.evaluate](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.BenchmarkTest.main](dumbmachine-BenchmarkTest-classdumbmachine-1-1-benchmark-test-f3b724e2af.md), [dumbmachine.evaluation.Benchmark.prepare](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.population.PopulationCompare.prepare](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.evaluation.Benchmark.register](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.register](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.size](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.verify](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
- record dumbmachine.evaluation.Benchmark.Measurement(long id, long version, Long excludedRule, Long experiment, String oracleVersion, String profile, long unique, 
...\[excerpt omitted\]...
ong seedFragments, double meanSeedTokens, long heldoutHits, long heldoutTotal, long attempts, long knownMicros, long accountedMicros) — snapshot line 22
  - Referenced by: [dumbmachine.ui.PerformanceView.column](dumbmachine-ui-PerformanceView-classdumbmachine-1-1ui-1-1-performance--71974106ea.md), [dumbmachine.ui.PerformanceView.open](dumbmachine-ui-PerformanceView-classdumbmachine-1-1ui-1-1-performance--71974106ea.md), [dumbmachine.evaluation.Benchmark.read](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
- dumbmachine.evaluation.Benchmark.Benchmark(Connection c) — snapshot line 38
  - References: [dumbmachine.evaluation.Benchmark.c](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
  - Referenced by: [dumbmachine.api.ContractService.evaluate](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.BenchmarkTest.main](dumbmachine-BenchmarkTest-classdumbmachine-1-1-benchmark-test-f3b724e2af.md), [dumbmachine.population.PopulationCompare.measure](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.population.PopulationCompare.prepare](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md)
- long dumbmachine.evaluation.Benchmark.prepare(Config config) — snapshot line 39
  - References: [dumbmachine.evaluation.Benchmark.c](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.Config](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.generation.Generator.Generator](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.evaluation.Benchmark.register](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.verify](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
- long dumbmachine.evaluation.Benchmark.register(Config config, Collection\< String \> raw, long firings, long derivations, long elapsedMs, boolean bounded) — snapshot line 54
  - Also used by offline fixtures. Caller supplies distinct composed surfaces from the specified run.
  - References: [dumbmachine.evaluation.Benchmark.Config](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.register](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
  - Referenced by: [dumbmachine.evaluation.Benchmark.prepare](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.register](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
- long dumbmachine.evaluation.Benchmark.register(Config config, Collection\< String \> raw, long firings, long derivations, long intermediateFragments, long reusedIntermediates, long elapsedMs, boolean bounded) — snapshot line 58
  - Full registration including intermediate-fragment productivity (0 when offline fixtures did not measure it).
  - References: [dumbmachine.evaluation.Benchmark.c](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.Config](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.telemetry.SessionTelemetry.event](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.evaluation.Benchmark.heldoutMaterial](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.oracle.OracleQueue.OracleQueue](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md), [dumbmachine.evaluation.Benchmark.Size](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.size](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.Surface](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.trainingMaterial](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.evaluation.Benchmark.verify](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
- Measurement dumbmachine.evaluation.Benchmark.read(long id) — snapshot line 114
  - References: [dumbmachine.evaluation.Benchmark.c](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.Measurement](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.oracle.OracleQueue.OracleQueue](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.evaluation.Benchmark.recent](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
- List\< Measurement \> dumbmachine.evaluation.Benchmark.recent(int limit) — snapshot line 140
  - References: [dumbmachine.evaluation.Benchmark.c](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.evaluation.Benchmark.read](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
- record dumbmachine.evaluation.Benchmark.Surface(String text, boolean novel, boolean heldout) — snapshot line 35
  - Referenced by: [dumbmachine.evaluation.Benchmark.register](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
- record dumbmachine.evaluation.Benchmark.Size(long bytes, long seeds, double mean) — snapshot line 36
  - Referenced by: [dumbmachine.evaluation.Benchmark.register](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.size](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
- void dumbmachine.evaluation.Benchmark.verify(Config config) — snapshot line 48
  - References: [dumbmachine.evaluation.Benchmark.c](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.Config](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.evaluation.Benchmark.prepare](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.register](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
- Size dumbmachine.evaluation.Benchmark.size(Config config) — snapshot line 91
  - References: [dumbmachine.evaluation.Benchmark.c](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.evaluation.Benchmark.Config](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.evaluation.Benchmark.Size](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
  - Referenced by: [dumbmachine.evaluation.Benchmark.register](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
- static boolean dumbmachine.evaluation.Benchmark.heldoutMaterial(Connection c, String surface) — snapshot line 105
  - Exact surface present as a TEST sentence or a TEST-corpus source span (immutable holdout material).
  - References: [dumbmachine.evaluation.Benchmark.c](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.oracle.OracleQueue.createInTransaction](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md), [dumbmachine.generation.ChatStore.liveContributions](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.GateD2ScopeTest.main](dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md), [dumbmachine.learning.OnlineMaterializer.materialize](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md), [dumbmachine.generation.ChatStore.materializeLiveAsMessages](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.evaluation.Benchmark.register](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
- static boolean dumbmachine.evaluation.Benchmark.trainingMaterial(Connection c, String surface) — snapshot line 110
  - Exact surface present as a TRAIN sentence or a TRAIN-corpus source span (seen training material).
  - References: [dumbmachine.evaluation.Benchmark.c](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.evaluation.Benchmark.register](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
- static double\[\] dumbmachine.evaluation.Benchmark.interval(long success, long total) — snapshot line 149
  - Wilson interval over sampled binary outcomes (approximate; conservative for finite pools).
  - Referenced by: [dumbmachine.improvement.Promotion.bound](dumbmachine-improvement-Promotion-classdumbmachine-1-1improvement-1-1--a47f88e64b.md), [dumbmachine.population.PopulationCompare.measure](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md)
