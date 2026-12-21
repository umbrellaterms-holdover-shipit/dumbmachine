<!-- Ratchet generated index; do not edit. -->
# dumbmachine::api::Contract::States

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/api/Contract.java](../../../../src/main/java/dumbmachine/api/Contract.java) (snapshot line 39)

Operation states and required transitions.

Doxygen XML: [classdumbmachine\_1\_1api\_1\_1\_contract\_1\_1\_states.xml](../../doxygen/xml/classdumbmachine_1_1api_1_1_contract_1_1_states.xml)

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

- [src/main/java/dumbmachine/HeadlessSmoke.java](../../../../src/main/java/dumbmachine/HeadlessSmoke.java) — line 19
- [src/test/java/dumbmachine/ContractTest.java](../../../../src/test/java/dumbmachine/ContractTest.java) — line 11

## Members

- final String dumbmachine.api.Contract.States.QUEUED — snapshot line 41
  - Referenced by: [dumbmachine.api.OperationJournal.blocked](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.cancelled](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.completed](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.record](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.rejected](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.started](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.status](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md)
- final String dumbmachine.api.Contract.States.RUNNING — snapshot line 41
  - Referenced by: [dumbmachine.api.OperationJournal.blocked](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.cancelled](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.completed](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.rejected](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.started](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md)
- final String dumbmachine.api.Contract.States.PAUSED — snapshot line 41
  - Referenced by: [dumbmachine.api.OperationJournal.blocked](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.cancelled](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.completed](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.rejected](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.started](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.status](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md)
- final String dumbmachine.api.Contract.States.COMPLETED — snapshot line 41
  - Referenced by: [dumbmachine.api.OperationJournal.completed](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md)
- final String dumbmachine.api.Contract.States.REJECTED — snapshot line 42
  - Referenced by: [dumbmachine.api.OperationJournal.rejected](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md)
- final String dumbmachine.api.Contract.States.BLOCKED — snapshot line 42
  - Referenced by: [dumbmachine.api.OperationJournal.blocked](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md), [dumbmachine.api.OperationJournal.status](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md)
- final String dumbmachine.api.Contract.States.CANCELLED — snapshot line 42
  - Referenced by: [dumbmachine.api.OperationJournal.cancelled](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md)
- final Set\<String\> dumbmachine.api.Contract.States.ALL — snapshot line 43
  - Referenced by: [dumbmachine.api.ContractService.capabilities](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.api.OperationJournal.transition](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md)
- final Set\<String\> dumbmachine.api.Contract.States.TERMINAL — snapshot line 44
  - Referenced by: [dumbmachine.api.OperationJournal.status](dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md)
- dumbmachine.api.Contract.States.States() — snapshot line 40
