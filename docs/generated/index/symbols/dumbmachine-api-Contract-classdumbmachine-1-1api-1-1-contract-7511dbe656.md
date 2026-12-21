<!-- Ratchet generated index; do not edit. -->
# dumbmachine::api::Contract

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/api/Contract.java](../../../../src/main/java/dumbmachine/api/Contract.java) (snapshot line 8)

Shared contract constants and canonical content hashing. Identifiers are strings, never DB row ids.

Doxygen XML: [classdumbmachine\_1\_1api\_1\_1\_contract.xml](../../doxygen/xml/classdumbmachine_1_1api_1_1_contract.xml)

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [Gate G — owner independent testing (historical handoff)](../../../GATE_G_OWNER_TESTING.md)
- [Operational limits — production/1.0 implementation](../../../OPERATIONAL_LIMITS.md)
- [AnaCat–DumbMachine shared production contract](../../../PRODUCTION_INTEGRATION_CONTRACT.md)
- [Implementation status](../../../STATUS.md)
- [Contract fixtures — production/1.0](../../../../src/test/resources/contract/README.md)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

- [src/main/java/dumbmachine/HeadlessSmoke.java](../../../../src/main/java/dumbmachine/HeadlessSmoke.java) — line 19
- [src/test/java/dumbmachine/ContractTest.java](../../../../src/test/java/dumbmachine/ContractTest.java) — line 11

## Members

- final String dumbmachine.api.Contract.VERSION — snapshot line 9
  - Referenced by: [dumbmachine.api.ContractService.capabilities](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.api.ContractService.mutateConclusion](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.api.ContractService.mutateSystem](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md)
- final int dumbmachine.api.Contract.MAJOR\_VERSION — snapshot line 10
  - Referenced by: [dumbmachine.api.ContractService.capabilities](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md)
- final String dumbmachine.api.Contract.DOMAIN\_GRAMMAR\_ENGLISH — snapshot line 11
  - Referenced by: [dumbmachine.api.ContractService.capabilities](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md)
- final String dumbmachine.api.Contract.SCHEMA\_TOKEN\_SURFACE — snapshot line 12
  - Referenced by: [dumbmachine.api.ContractService.capabilities](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.api.ContractService.execute](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.api.ContractService.executeLegacy](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.api.ContractService.system](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md)
- final String dumbmachine.api.Contract.SCHEMA\_SCENE\_CLAIMS — snapshot line 13
  - Referenced by: [dumbmachine.api.ContractService.capabilities](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md)
- final String dumbmachine.api.Contract.SCHEMA\_SOFTWARE\_SOURCE — snapshot line 14
  - Referenced by: [dumbmachine.api.ContractService.capabilities](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md)
- final String dumbmachine.api.Contract.NAMESPACE\_ARTIFACTS — snapshot line 15
  - Referenced by: [dumbmachine.api.ContractService.findArtifact](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.api.ContractService.findArtifactName](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.api.ContractService.storeArtifactNamed](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md)
- final String dumbmachine.api.Contract.NAMESPACE\_SYSTEMS — snapshot line 16
- final String dumbmachine.api.Contract.NAMESPACE\_EVIDENCE — snapshot line 17
- dumbmachine.api.Contract.Contract() — snapshot line 18
- static String dumbmachine.api.Contract.hash(String canonicalJson) — snapshot line 20
  - SHA-256 hex of canonical bytes.
  - Referenced by: [dumbmachine.api.ContractService.findArtifact](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.api.Contract.hashOf](dumbmachine-api-Contract-classdumbmachine-1-1api-1-1-contract-7511dbe656.md), [dumbmachine.api.Ref](dumbmachine-api-namespacedumbmachine-1-1api-19f9db4848.md), [dumbmachine.api.ContractService.storeArtifactNamed](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.api.ContractService.systemHash](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md)
- static String dumbmachine.api.Contract.hashOf(Object value) — snapshot line 29
  - References: [dumbmachine.api.Contract.hash](dumbmachine-api-Contract-classdumbmachine-1-1api-1-1-contract-7511dbe656.md), [dumbmachine.api.Canonical.write](dumbmachine-api-Canonical-classdumbmachine-1-1api-1-1-canonical-0175b3dde6.md)
  - Referenced by: [dumbmachine.api.OperationJournal.record](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.EvidenceService.recordEvent](dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md)
- static String dumbmachine.api.Contract.randomId(String prefix) — snapshot line 30
  - Referenced by: [dumbmachine.api.ContractService.opId](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.api.ContractService.selectPromote](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.api.ContractService.storeArtifactNamed](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md)
- static void dumbmachine.api.Contract.requireVersion(String contractVersion) — snapshot line 33
  - Referenced by: [dumbmachine.api.OperationJournal.record](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md)
