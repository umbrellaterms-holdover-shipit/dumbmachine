<!-- Ratchet generated index; do not edit. -->
# dumbmachine::constraints::RuleTestFactory

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/constraints/RuleTestFactory.java](../../../../src/main/java/dumbmachine/constraints/RuleTestFactory.java) (snapshot line 15)

Evidence-derived labeled rule tests (plan §5.1): for a machine-allocated target color, builds dm\_v2\_rule\_tests samples exclusively from real evidence in the activ
...\[excerpt omitted\]...
n a test. The holdout slice for scoring is drawn separately by the task service and never appears in this sample set (correction 13).

Doxygen XML: [classdumbmachine\_1\_1constraints\_1\_1\_rule\_test\_factory.xml](../../doxygen/xml/classdumbmachine_1_1constraints_1_1_rule_test_factory.xml)

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [dm\_v2\_rule\_tests](../database/dm-v2-rule-tests-ac799442c6.md) — source line 10
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md) — source line 35
- [fragments](../database/fragments-d1525eb2d2.md) — source line 70

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java) — line 60
- [src/test/java/dumbmachine/RuleTaskTest.java](../../../../src/test/java/dumbmachine/RuleTaskTest.java) — line 67

## Members

- final Connection dumbmachine.constraints.RuleTestFactory.c — snapshot line 16
  - Referenced by: [dumbmachine.constraints.RuleTestFactory.createForOpenQuery](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.constraints.RuleTestFactory.holdoutFragments](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.constraints.RuleTestFactory.persistSplit](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.constraints.RuleTestFactory.RuleTestFactory](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.constraints.RuleTestFactory.samples](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.constraints.RuleTestFactory.samplesJson](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md)
- final GrammarStore dumbmachine.constraints.RuleTestFactory.grammar — snapshot line 17
  - Referenced by: [dumbmachine.constraints.RuleTestFactory.createForOpenQuery](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md)
- dumbmachine.constraints.RuleTestFactory.RuleTestFactory(Connection c) — snapshot line 18
  - References: [dumbmachine.constraints.RuleTestFactory.c](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.production.GrammarStore.GrammarStore](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md)
  - Referenced by: [dumbmachine.RuleTaskCorrectnessTest.main](dumbmachine-RuleTaskCorrectnessTest-classdumbmachine-1-1-rule-task-cor-ad0a259c13.md), [dumbmachine.RuleTaskTest.main](dumbmachine-RuleTaskTest-classdumbmachine-1-1-rule-task-test-ed02d23983.md), [dumbmachine.constraints.RuleTaskService.open](dumbmachine-constraints-RuleTaskService-classdumbmachine-1-1constraint-c0173dc797.md), [dumbmachine.constraints.RuleTaskService.score](dumbmachine-constraints-RuleTaskService-classdumbmachine-1-1constraint-c0173dc797.md)
- long dumbmachine.constraints.RuleTestFactory.createForOpenQuery(String contextKey, long versionId, GrammarMiner.OpenQuery open, String rubric) — snapshot line 22
  - Build a rule test for an open query: machine-allocates a color for the query's hole slot population and persists evidence-only samples. Returns the new test id.
  - References: [dumbmachine.constraints.RuleTestFactory.c](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.production.GrammarStore.color](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.constraints.RuleTestFactory.grammar](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.constraints.RuleTestFactory.samples](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.constraints.RuleTestFactory.samplesJson](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md)
- List\< Sample \> dumbmachine.constraints.RuleTestFactory.samples(long testId) — snapshot line 52
  - Load the samples of a rule test as a list of evidence rows (labels all from real evidence).
  - References: [dumbmachine.constraints.RuleTestFactory.c](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.oracle.Json.number](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.oracle.Json.object](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.oracle.Json.parse](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.constraints.RuleTestFactory.Sample](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.constraints.RuleTestFactory.samples](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.oracle.Json.text](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md)
  - Referenced by: [dumbmachine.constraints.RuleTestFactory.createForOpenQuery](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.constraints.RuleTestFactory.persistSplit](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.constraints.RuleTestFactory.samples](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md)
- record dumbmachine.constraints.RuleTestFactory.Sample(long queryId, long fragmentId, String judgment, String source, String rendered) — snapshot line 67
  - Referenced by: [dumbmachine.constraints.RuleTaskService.open](dumbmachine-constraints-RuleTaskService-classdumbmachine-1-1constraint-c0173dc797.md), [dumbmachine.constraints.RuleTestFactory.samples](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.constraints.RuleTaskService.score](dumbmachine-constraints-RuleTaskService-classdumbmachine-1-1constraint-c0173dc797.md)
- Set\< Long \> dumbmachine.constraints.RuleTestFactory.persistSplit(long testId) — snapshot line 74
  - Draw and persist the machine's train/holdout split for a rule test (INTEGRATION\_COMPLETION §2.B defect 4): holdout fragments are chosen deterministically by fragm
...\[excerpt omitted\]...
 The holdout is hidden from the author brief ( RuleTaskService filters it out) and used only for the post-score generalization check.
  - References: [dumbmachine.constraints.RuleTestFactory.c](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.constraints.RuleTestFactory.jsonLongs](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.constraints.RuleTestFactory.samples](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- Set\< Long \> dumbmachine.constraints.RuleTestFactory.holdoutFragments(long testId) — snapshot line 85
  - The persisted holdout fragment set of a rule test (empty when never split).
  - References: [dumbmachine.constraints.RuleTestFactory.c](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.oracle.Json.number](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.oracle.Json.parse](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- String dumbmachine.constraints.RuleTestFactory.samplesJson(String contextKey, long queryId) — snapshot line 32
  - JSON array of observed evidence rows for the query's population (source always real).
  - References: [dumbmachine.constraints.RuleTestFactory.c](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.oracle.Json.quote](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md)
  - Referenced by: [dumbmachine.constraints.RuleTestFactory.createForOpenQuery](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md)
- static String dumbmachine.constraints.RuleTestFactory.jsonLongs(Set\< Long \> ids) — snapshot line 93
  - Referenced by: [dumbmachine.constraints.RuleTestFactory.persistSplit](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md)
