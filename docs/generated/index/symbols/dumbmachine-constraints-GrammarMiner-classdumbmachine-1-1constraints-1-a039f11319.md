<!-- Ratchet generated index; do not edit. -->
# dumbmachine::constraints::GrammarMiner

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/constraints/GrammarMiner.java](../../../../src/main/java/dumbmachine/constraints/GrammarMiner.java) (snapshot line 14)

Machine-owned grammar/constraint mining (plan §5.1, reference grammar.py GrammarMiner.mine/\_openness ): scans the context's observed query partitions and marks a 
...\[excerpt omitted\]...
r observed edges are written to dm\_v2\_constraints (observed edges only — never INFERRED, never UNKNOWN). Zero-oracle by construction.

Doxygen XML: [classdumbmachine\_1\_1constraints\_1\_1\_grammar\_miner.xml](../../doxygen/xml/classdumbmachine_1_1constraints_1_1_grammar_miner.xml)

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [observations](../database/observations-bfc5a6b45b.md) — source line 10
- [queries](../database/queries-07193df400.md) — source line 11
- [dm\_v2\_constraints](../database/dm-v2-constraints-133e198e9a.md) — source line 12
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md) — source line 33
- [dm\_v2\_queries](../database/dm-v2-queries-bd0cf395ff.md) — source line 33

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java) — line 54
- [src/test/java/dumbmachine/RuleTaskTest.java](../../../../src/test/java/dumbmachine/RuleTaskTest.java) — line 15

## Members

- final Connection dumbmachine.constraints.GrammarMiner.c — snapshot line 20
  - Referenced by: [dumbmachine.constraints.GrammarMiner.GrammarMiner](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md), [dumbmachine.constraints.GrammarMiner.mine](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md), [dumbmachine.constraints.GrammarMiner.openQueries](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md), [dumbmachine.constraints.GrammarMiner.persistEdges](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md)
- record dumbmachine.constraints.GrammarMiner.OpenQuery(long queryId, long sentenceId, int alternativeValid, int provenanceValid, int invalid, int uncertain, int binarySupport) — snapshot line 15
  - Referenced by: [dumbmachine.constraints.GrammarMiner.mine](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md), [dumbmachine.constraints.GrammarMiner.openQueries](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md)
- record dumbmachine.constraints.GrammarMiner.Summary(int queriesExamined, int queriesOpen, int constraints, int created, int updated) — snapshot line 17
  - Referenced by: [dumbmachine.constraints.GrammarMiner.mine](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md)
- dumbmachine.constraints.GrammarMiner.GrammarMiner(Connection c) — snapshot line 21
  - References: [dumbmachine.constraints.GrammarMiner.c](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md)
  - Referenced by: [dumbmachine.RuleTaskCorrectnessTest.main](dumbmachine-RuleTaskCorrectnessTest-classdumbmachine-1-1-rule-task-cor-ad0a259c13.md), [dumbmachine.RuleTaskTest.main](dumbmachine-RuleTaskTest-classdumbmachine-1-1-rule-task-test-ed02d23983.md), [dumbmachine.learning.LearningCoordinator.runCycle](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md)
- Summary dumbmachine.constraints.GrammarMiner.mine(String contextKey) — snapshot line 24
  - Mine the context's queries for open slots; persist observed edges as constraints.
  - References: [dumbmachine.constraints.GrammarMiner.c](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md), [dumbmachine.constraints.GrammarMiner.OpenQuery](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md), [dumbmachine.constraints.GrammarMiner.persistEdges](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.constraints.GrammarMiner.Summary](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md)
- List\< OpenQuery \> dumbmachine.constraints.GrammarMiner.openQueries(String contextKey) — snapshot line 74
  - Open queries in the context for the current head (used by the rule-task pipeline).
  - References: [dumbmachine.constraints.GrammarMiner.c](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md), [dumbmachine.constraints.GrammarMiner.OpenQuery](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- int dumbmachine.constraints.GrammarMiner.persistEdges(String contextKey, long queryId) — snapshot line 49
  - Write the query's observed edges as constraints (observed only). Returns rows written.
  - References: [dumbmachine.constraints.GrammarMiner.c](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.constraints.GrammarMiner.mine](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md)
