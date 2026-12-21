<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ContractTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/ContractTest.java](../../../../src/test/java/dumbmachine/ContractTest.java) (snapshot line 14)

Contract production/1.0: canonical boundaries, idempotent operations, event-based evidence, system create/fork/recombine, legacy execute, and expected-head promote over real SQLite + CLIPS. The external modify/proposal-patch operation was retired with the author-driven AAC learning path.

Doxygen XML: [classdumbmachine\_1\_1\_contract\_test.xml](../../doxygen/xml/classdumbmachine_1_1_contract_test.xml)

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [criteria](../database/criteria-262d517bff.md) — source line 35
- [artifacts](../database/artifacts-0f50505ce2.md) — source line 78
- [derivations](../database/derivations-4008117351.md) — source line 92
- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 106
- [evidence\_conclusions](../database/evidence-conclusions-acf2c96df2.md) — source line 114

## Tests mentioning this source symbol

(none found)

## Members

- static void dumbmachine.ContractTest.check(boolean value, String message) — snapshot line 15
  - Referenced by: [dumbmachine.ContractTest.main](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md)
- static String dumbmachine.ContractTest.resource(String name) — snapshot line 16
  - Referenced by: [dumbmachine.ContractTest.main](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md), [dumbmachine.ContractTest.read](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md)
- static Map\< String, Object \> dumbmachine.ContractTest.read(String name) — snapshot line 20
  - References: [dumbmachine.oracle.Json.parse](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.ContractTest.read](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md), [dumbmachine.ContractTest.resource](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md)
  - Referenced by: [dumbmachine.ContractTest.EventFromFixture](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md), [dumbmachine.ContractTest.main](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md), [dumbmachine.ContractTest.read](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md)
- static Ref dumbmachine.ContractTest.ref(String id) — snapshot line 132
  - References: [dumbmachine.api.Ref](dumbmachine-api-namespacedumbmachine-1-1api-19f9db4848.md)
  - Referenced by: [dumbmachine.ContractTest.EventFromFixture](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md), [dumbmachine.ContractTest.main](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md)
- static EvidenceService.Event dumbmachine.ContractTest.EventFromFixture(Path dir) — snapshot line 133
  - References: [dumbmachine.api.EvidenceService.Event](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md), [dumbmachine.api.EvidenceService.Flink](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md), [dumbmachine.ContractTest.read](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md), [dumbmachine.api.Ref](dumbmachine-api-namespacedumbmachine-1-1api-19f9db4848.md), [dumbmachine.ContractTest.ref](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md), [dumbmachine.oracle.Json.text](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md)
  - Referenced by: [dumbmachine.ContractTest.main](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md)
- static void dumbmachine.ContractTest.main(String\[\] args) — snapshot line 22
  - References: [dumbmachine.ContractTest.check](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md), [dumbmachine.api.EvidenceService.Conclusion](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md), [dumbmachine.api.ContractService.ContractService](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.corpus.CorpusImporter.CorpusImporter](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.api.EvidenceService.Criterion](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md), [dumbmachine.api.EvidenceService.Event](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md), [dumbmachine.ContractTest.EventFromFixture](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md), [dumbmachine.api.EvidenceService.EvidenceService](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md), [dumbmachine.api.EvidenceService.Flink](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md), [dumbmachine.api.ContractService.GenerationRequest](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.generation.DemoGrammar.install](dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md), [dumbmachine.api.EvidenceService.Judgment](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.api.OperationJournal.OperationJournal](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.oracle.Json.parse](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.ContractTest.read](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md), [dumbmachine.api.Ref](dumbmachine-api-namespacedumbmachine-1-1api-19f9db4848.md), [dumbmachine.ContractTest.ref](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md), [dumbmachine.ContractTest.resource](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.api.Canonical.write](dumbmachine-api-Canonical-classdumbmachine-1-1api-1-1-canonical-0175b3dde6.md)
