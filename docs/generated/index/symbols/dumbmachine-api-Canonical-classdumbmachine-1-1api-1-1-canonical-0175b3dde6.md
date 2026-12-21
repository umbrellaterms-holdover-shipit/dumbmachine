<!-- Ratchet generated index; do not edit. -->
# dumbmachine::api::Canonical

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/api/Canonical.java](../../../../src/main/java/dumbmachine/api/Canonical.java) (snapshot line 7)

Canonical deterministic JSON writer for contract boundaries. Keys are sorted recursively.

Doxygen XML: [classdumbmachine\_1\_1api\_1\_1\_canonical.xml](../../doxygen/xml/classdumbmachine_1_1api_1_1_canonical.xml)

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [Operational limits — production/1.0 implementation](../../../OPERATIONAL_LIMITS.md)
- [Standalone production architecture — corrective implementation mandate](../../../STANDALONE_PRODUCTION_CORRECTION.md)
- [Implementation status](../../../STATUS.md)
- [Contract fixtures — production/1.0](../../../../src/test/resources/contract/README.md)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ContractTest.java](../../../../src/test/java/dumbmachine/ContractTest.java) — line 128
- [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java) — line 59
- [src/test-retired/java/dumbmachine/GateESourceTest.java](../../../../src/test-retired/java/dumbmachine/GateESourceTest.java) — line 72

## Members

- dumbmachine.api.Canonical.Canonical() — snapshot line 8
- static String dumbmachine.api.Canonical.write(Object value) — snapshot line 9
  - References: [dumbmachine.api.Canonical.append](dumbmachine-api-Canonical-classdumbmachine-1-1api-1-1-canonical-0175b3dde6.md)
  - Referenced by: [dumbmachine.api.EvidenceService.addConclusion](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md), [dumbmachine.api.EvidenceService.addJudgment](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md), [dumbmachine.api.EvidenceService.conclusionsFor](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md), [dumbmachine.api.EvidenceService.flinksJson](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md), [dumbmachine.api.Contract.hashOf](dumbmachine-api-Contract-classdumbmachine-1-1api-1-1-contract-7511dbe656.md), [dumbmachine.api.EvidenceService.judgmentsFor](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md), [dumbmachine.ContractTest.main](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md), [dumbmachine.api.OperationJournal.record](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.EvidenceService.recordEvent](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md), [dumbmachine.api.Ref](dumbmachine-api-namespacedumbmachine-1-1api-19f9db4848.md), [dumbmachine.api.EvidenceService.refsJson](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md), [dumbmachine.api.ContractService.systemHash](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.api.OperationJournal.transition](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md)
- static Map\< String, Object \> dumbmachine.api.Canonical.refMap(String namespace, String id, String version, String hash) — snapshot line 48
  - Single normalized map view of a Ref; shared by requests and hashing.
  - Referenced by: [dumbmachine.api.Ref](dumbmachine-api-namespacedumbmachine-1-1api-19f9db4848.md)
- static void dumbmachine.api.Canonical.append(StringBuilder out, Object v) — snapshot line 14
  - References: [dumbmachine.api.Canonical.append](dumbmachine-api-Canonical-classdumbmachine-1-1api-1-1-canonical-0175b3dde6.md), [dumbmachine.oracle.Json.quote](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.api.Ref](dumbmachine-api-namespacedumbmachine-1-1api-19f9db4848.md)
  - Referenced by: [dumbmachine.api.Canonical.append](dumbmachine-api-Canonical-classdumbmachine-1-1api-1-1-canonical-0175b3dde6.md), [dumbmachine.api.Canonical.write](dumbmachine-api-Canonical-classdumbmachine-1-1api-1-1-canonical-0175b3dde6.md)
