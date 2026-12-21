<!-- Ratchet generated index; do not edit. -->
# dumbmachine::population::PopulationCompare

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/population/PopulationCompare.java](../../../../src/main/java/dumbmachine/population/PopulationCompare.java) (snapshot line 14)

Population comparison: evaluate every enabled learner head with identical generation settings, oracle identity, seed and sample size; persist the profile and report uncertainty, boundedness, valid-novel productivity and payload efficiency per head. No global winner is ever chosen from incomparable runs.

Doxygen XML: [classdumbmachine\_1\_1population\_1\_1\_population\_compare.xml](../../doxygen/xml/classdumbmachine_1_1population_1_1_population_compare.xml)

## Related documentation

- [Gate G — owner independent testing (historical handoff)](../../../GATE_G_OWNER_TESTING.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [settings](../database/settings-cde0fb0dec.md) — source line 11
- [populations](../database/populations-9293a7e0b9.md) — source line 42
- [population\_comparisons](../database/population-comparisons-2016b2d1e9.md) — source line 43
- [learners](../database/learners-dc2ae85746.md) — source line 46
- [population\_comparison\_heads](../database/population-comparison-heads-36b850dc91.md) — source line 50
- [tokens](../database/tokens-c51e455b41.md) — source line 91

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/PopulationCompareTest.java](../../../../src/test/java/dumbmachine/PopulationCompareTest.java) — line 50

## Members

- final Connection dumbmachine.population.PopulationCompare.c — snapshot line 32
  - Referenced by: [dumbmachine.population.PopulationCompare.measure](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.population.PopulationCompare.PopulationCompare](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.population.PopulationCompare.prepare](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.population.PopulationCompare.read](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.population.PopulationCompare.recent](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md)
- record dumbmachine.population.PopulationCompare.Config(long seed, int pool, int depth, int minTokens, int maxTokens, int firingCap, int resultCap, int sampleCap, long timeoutSeconds, OracleQueue.Config oracle) — snapshot line 15
  - References: [dumbmachine.evaluation.Benchmark.Config](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.population.PopulationCompare.Config](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md)
  - Referenced by: [dumbmachine.population.PopulationCompare.Config](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.PopulationCompareTest.main](dumbmachine-PopulationCompareTest-classdumbmachine-1-1-population-comp-61eb06bde7.md), [dumbmachine.population.PopulationCompare.prepare](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md)
- record dumbmachine.population.PopulationCompare.Head(long comparison, long learner, String name, long version, long benchmark, long eligible, long sampled, long v
...\[excerpt omitted\]...
ouble validNovelLow, double validNovelHigh, double validity, Double efficiency, long intermediateFragments, long reusedIntermediates) — snapshot line 23
  - Referenced by: [dumbmachine.population.PopulationCompare.measure](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md)
- record dumbmachine.population.PopulationCompare.Result(long id, long population, String profile, List\< Head \> heads) — snapshot line 29
  - References: [dumbmachine.population.PopulationCompare.profile](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md)
  - Referenced by: [dumbmachine.population.PopulationCompare.read](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md)
- dumbmachine.population.PopulationCompare.PopulationCompare(Connection c) — snapshot line 33
  - References: [dumbmachine.population.PopulationCompare.c](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md)
  - Referenced by: [dumbmachine.ui.LearnView.comparisonLines](dumbmachine-ui-LearnView-classdumbmachine-1-1ui-1-1-learn-view-eab5b755fe.md), [dumbmachine.PopulationCompareTest.main](dumbmachine-PopulationCompareTest-classdumbmachine-1-1-population-comp-61eb06bde7.md)
- long dumbmachine.population.PopulationCompare.prepare(long population, Config config) — snapshot line 36
  - Registers matched fixed benchmarks for each enabled learner head. No oracle requests are sent.
  - References: [dumbmachine.evaluation.Benchmark.Benchmark](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.population.PopulationCompare.c](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.evaluation.Benchmark.Config](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.oracle.OracleQueue.Config](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md), [dumbmachine.population.PopulationCompare.Config](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.telemetry.SessionTelemetry.event](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.population.PopulationCompare.profile](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- List\< Result \> dumbmachine.population.PopulationCompare.recent(int limit) — snapshot line 58
  - References: [dumbmachine.population.PopulationCompare.c](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.population.PopulationCompare.read](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md)
- Result dumbmachine.population.PopulationCompare.read(long id) — snapshot line 67
  - References: [dumbmachine.population.PopulationCompare.c](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.population.PopulationCompare.measure](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.population.PopulationCompare.profile](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.population.PopulationCompare.Result](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md)
  - Referenced by: [dumbmachine.population.PopulationCompare.recent](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md)
- Head dumbmachine.population.PopulationCompare.measure(long learner, String name, long version, long benchmark) — snapshot line 79
  - References: [dumbmachine.evaluation.Benchmark.Benchmark](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.population.PopulationCompare.c](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.population.PopulationCompare.Head](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.evaluation.Benchmark.interval](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
  - Referenced by: [dumbmachine.population.PopulationCompare.read](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md)
- static String dumbmachine.population.PopulationCompare.profile(Benchmark.Config config) — snapshot line 90
  - Referenced by: [dumbmachine.population.PopulationCompare.prepare](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.population.PopulationCompare.read](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md), [dumbmachine.population.PopulationCompare.Result](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md)
