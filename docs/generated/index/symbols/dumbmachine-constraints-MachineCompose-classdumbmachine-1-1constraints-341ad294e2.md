<!-- Ratchet generated index; do not edit. -->
# dumbmachine::constraints::MachineCompose

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/constraints/MachineCompose.java](../../../../src/main/java/dumbmachine/constraints/MachineCompose.java) (snapshot line 22)

Machine-owned COMPOSE construction (INTEGRATION\_COMPLETION §2.B defect 6 / mandate Section 6): once a supported open query resolves to a machine-allocated target 
...\[excerpt omitted\]...
 sealed grammar version, so a learned classification plus a query-backed composition reach the executable grammar used by generation.

Doxygen XML: [classdumbmachine\_1\_1constraints\_1\_1\_machine\_compose.xml](../../doxygen/xml/classdumbmachine_1_1constraints_1_1_machine_compose.xml)

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Standalone learning: operational and correctness repair — 2026-12-19](../../../STANDALONE_COMPLETION.md)

## SQL object mentions in current source

- [dm\_v2\_rule\_tests](../database/dm-v2-rule-tests-ac799442c6.md) — source line 56

## Tests mentioning this source symbol

(none found)

## Members

- final Connection dumbmachine.constraints.MachineCompose.c — snapshot line 25
  - Referenced by: [dumbmachine.constraints.MachineCompose.build](dumbmachine-constraints-MachineCompose-classdumbmachine-1-1constraints-341ad294e2.md), [dumbmachine.constraints.MachineCompose.MachineCompose](dumbmachine-constraints-MachineCompose-classdumbmachine-1-1constraints-341ad294e2.md), [dumbmachine.constraints.MachineCompose.queryId](dumbmachine-constraints-MachineCompose-classdumbmachine-1-1constraints-341ad294e2.md)
- record dumbmachine.constraints.MachineCompose.Built(long version, long sentenceColor, long queryId, String name, CompositionRule rule) — snapshot line 23
  - References: [dumbmachine.constraints.MachineCompose.queryId](dumbmachine-constraints-MachineCompose-classdumbmachine-1-1constraints-341ad294e2.md)
  - Referenced by: [dumbmachine.constraints.MachineCompose.build](dumbmachine-constraints-MachineCompose-classdumbmachine-1-1constraints-341ad294e2.md)
- dumbmachine.constraints.MachineCompose.MachineCompose(Connection c) — snapshot line 26
  - References: [dumbmachine.constraints.MachineCompose.c](dumbmachine-constraints-MachineCompose-classdumbmachine-1-1constraints-341ad294e2.md)
  - Referenced by: [dumbmachine.learning.LearningCoordinator.runCycle](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md)
- Built dumbmachine.constraints.MachineCompose.build(long parent, String contextKey, long queryId, long slotColor) — snapshot line 30
  - Build the COMPOSE rule for queryId 's hole with slotColor , fork a sealed version from parent , and return the new version + rule. Zero oracle/author calls.
  - References: [dumbmachine.constraints.MachineCompose.Built](dumbmachine-constraints-MachineCompose-classdumbmachine-1-1constraints-341ad294e2.md), [dumbmachine.constraints.MachineCompose.c](dumbmachine-constraints-MachineCompose-classdumbmachine-1-1constraints-341ad294e2.md), [dumbmachine.production.GrammarStore.GrammarStore](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.constraints.MachineCompose.queryId](dumbmachine-constraints-MachineCompose-classdumbmachine-1-1constraints-341ad294e2.md), [dumbmachine.learning.QueryStore.QueryStore](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.production.GrammarStore.Rule](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md)
- static long dumbmachine.constraints.MachineCompose.queryId(Connection c, long testId) — snapshot line 55
  - The resolved query id recorded on a rule test (the slot's origin query).
  - References: [dumbmachine.constraints.MachineCompose.c](dumbmachine-constraints-MachineCompose-classdumbmachine-1-1constraints-341ad294e2.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.constraints.MachineCompose.build](dumbmachine-constraints-MachineCompose-classdumbmachine-1-1constraints-341ad294e2.md), [dumbmachine.constraints.MachineCompose.Built](dumbmachine-constraints-MachineCompose-classdumbmachine-1-1constraints-341ad294e2.md), [dumbmachine.learning.LearningCoordinator.runCycle](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md)
