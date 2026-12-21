<!-- Ratchet generated index; do not edit. -->
# dumbmachine::PopulationTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test-retired/java/dumbmachine/PopulationTest.java](../../../../src/test-retired/java/dumbmachine/PopulationTest.java) (snapshot line 14)

Wave A: persistent population schema, learner ownership and legacy lineage adoption.

Doxygen XML: [classdumbmachine\_1\_1\_population\_test.xml](../../doxygen/xml/classdumbmachine_1_1_population_test.xml)

## Related documentation

- [OpenCode work order — Crimson Panda multi-learner repair](../../../CRIMSON_PANDA_REPAIR_PLAN.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [settings](../database/settings-cde0fb0dec.md) — source line 8
- [learners](../database/learners-dc2ae85746.md) — source line 29
- [improvement\_sessions](../database/improvement-sessions-75d1338e12.md) — source line 35
- [improvement\_cycles](../database/improvement-cycles-d5e931a50c.md) — source line 61

## Tests mentioning this source symbol

(none found)

## Members

- static void dumbmachine.PopulationTest.check(boolean value, String message) — snapshot line 15
  - Referenced by: [dumbmachine.PopulationTest.adoptionOrderingRecoveryAndSampling](dumbmachine-PopulationTest-classdumbmachine-1-1-population-test-6e90748f3f.md), [dumbmachine.PopulationTest.main](dumbmachine-PopulationTest-classdumbmachine-1-1-population-test-6e90748f3f.md), [dumbmachine.PopulationTest.staleAdoptionComparesOwningLineage](dumbmachine-PopulationTest-classdumbmachine-1-1-population-test-6e90748f3f.md)
- static void dumbmachine.PopulationTest.adoptionOrderingRecoveryAndSampling(Path dir) — snapshot line 89
  - P0 regression: legacy adoption completes before additional learners fork, stale snapshots are re-read, recovery is explicit and non-destructive, and a fresh database still starts at the legitimate root.
  - References: [dumbmachine.PopulationTest.check](dumbmachine-PopulationTest-classdumbmachine-1-1-population-test-6e90748f3f.md), [dumbmachine.production.GrammarStore.fork](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.corpus.CorpusImporter.importFile](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.population.PopulationStore.Learner](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.PopulationTest.main](dumbmachine-PopulationTest-classdumbmachine-1-1-population-test-6e90748f3f.md)
- static void dumbmachine.PopulationTest.staleAdoptionComparesOwningLineage(Path dir) — snapshot line 135
  - P1 regression: population.staleAdoption must compare durable adoption provenance with the session's OWNING learner, never unrelated current heads. Different learners legitimately hold different heads.
  - References: [dumbmachine.PopulationTest.check](dumbmachine-PopulationTest-classdumbmachine-1-1-population-test-6e90748f3f.md), [dumbmachine.production.GrammarStore.fork](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.corpus.CorpusImporter.importFile](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.telemetry.SessionTelemetry.start](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.telemetry.SessionTelemetry.stop](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.PopulationTest.telemetryHas](dumbmachine-PopulationTest-classdumbmachine-1-1-population-test-6e90748f3f.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.PopulationTest.main](dumbmachine-PopulationTest-classdumbmachine-1-1-population-test-6e90748f3f.md)
- static boolean dumbmachine.PopulationTest.telemetryHas(String event, Path telemetry) — snapshot line 161
  - References: [dumbmachine.telemetry.SessionTelemetry.snapshot](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md)
  - Referenced by: [dumbmachine.PopulationTest.staleAdoptionComparesOwningLineage](dumbmachine-PopulationTest-classdumbmachine-1-1-population-test-6e90748f3f.md)
- static void dumbmachine.PopulationTest.main(String\[\] args) — snapshot line 16
  - References: [dumbmachine.PopulationTest.adoptionOrderingRecoveryAndSampling](dumbmachine-PopulationTest-classdumbmachine-1-1-population-test-6e90748f3f.md), [dumbmachine.PopulationTest.check](dumbmachine-PopulationTest-classdumbmachine-1-1-population-test-6e90748f3f.md), [dumbmachine.corpus.CorpusImporter.CorpusImporter](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.persistence.Database.SCHEMA\_VERSION](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.PopulationTest.staleAdoptionComparesOwningLineage](dumbmachine-PopulationTest-classdumbmachine-1-1-population-test-6e90748f3f.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
