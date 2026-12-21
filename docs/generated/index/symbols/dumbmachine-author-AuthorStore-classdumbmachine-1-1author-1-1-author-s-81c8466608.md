<!-- Ratchet generated index; do not edit. -->
# dumbmachine::author::AuthorStore

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/author/AuthorStore.java](../../../../src/main/java/dumbmachine/author/AuthorStore.java) (snapshot line 6)

Doxygen XML: [classdumbmachine\_1\_1author\_1\_1\_author\_store.xml](../../doxygen/xml/classdumbmachine_1_1author_1_1_author_store.xml)

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [OpenCode work order — Crimson Panda multi-learner repair](../../../CRIMSON_PANDA_REPAIR_PLAN.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Asynchronous learner population — implementation specification](../../../MULTI_LEARNER_SPEC.md)
- [Standalone production architecture — corrective implementation mandate](../../../STANDALONE_PRODUCTION_CORRECTION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 11
- [author\_runs](../database/author-runs-bc9ec52355.md) — source line 12

## Tests mentioning this source symbol

- [src/test-retired/java/dumbmachine/AuthorTest.java](../../../../src/test-retired/java/dumbmachine/AuthorTest.java) — line 30
- [src/test-retired/java/dumbmachine/GateDLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateDLearningTest.java) — line 4
- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java) — line 265
- [src/test-retired/java/dumbmachine/QuickLearningTest.java](../../../../src/test-retired/java/dumbmachine/QuickLearningTest.java) — line 43

## Members

- final Connection dumbmachine.author.AuthorStore.c — snapshot line 7
  - Referenced by: [dumbmachine.author.AuthorStore.AuthorStore](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.author.AuthorStore.begin](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.author.AuthorStore.complete](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.author.AuthorStore.fail](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.author.AuthorStore.fail](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.author.AuthorStore.get](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.author.AuthorStore.reject](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.author.AuthorStore.setPrompt](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md)
- dumbmachine.author.AuthorStore.AuthorStore(Connection c) — snapshot line 8
  - References: [dumbmachine.author.AuthorStore.c](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md)
  - Referenced by: [dumbmachine.author.CoordinatorAuthor.call](dumbmachine-author-CoordinatorAuthor-classdumbmachine-1-1author-1-1-co-11671b55a4.md), [dumbmachine.AuthorTest.main](dumbmachine-AuthorTest-classdumbmachine-1-1-author-test-b0a076968f.md), [dumbmachine.GateDLearningTest.main](dumbmachine-GateDLearningTest-classdumbmachine-1-1-gate-d-learning-tes-247b36fd70.md), [dumbmachine.constraints.RuleTaskService.open](dumbmachine-constraints-RuleTaskService-classdumbmachine-1-1constraint-c0173dc797.md)
- record dumbmachine.author.AuthorStore.Run(long id, long parent, String model, String state, String prompt, String response, Long trial, String error, Long cost) — snapshot line 9
  - Referenced by: [dumbmachine.author.AuthorStore.get](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md)
- long dumbmachine.author.AuthorStore.begin(long parent, String model, String prompt) — snapshot line 10
  - References: [dumbmachine.author.AuthorStore.c](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.QuickLearningTest.main](dumbmachine-QuickLearningTest-classdumbmachine-1-1-quick-learning-test-ed3f5a805f.md)
- void dumbmachine.author.AuthorStore.setPrompt(long id, String prompt) — snapshot line 15
  - Persist the prompt after the durable attempt identity was allocated (namespace exp-r\<id\>- is unique).
  - References: [dumbmachine.author.AuthorStore.c](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- void dumbmachine.author.AuthorStore.complete(long id, String response, Integer input, Integer output, Long cost, String request) — snapshot line 19
  - References: [dumbmachine.author.AuthorStore.c](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- void dumbmachine.author.AuthorStore.fail(long id, String error) — snapshot line 23
  - References: [dumbmachine.author.AuthorStore.c](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.author.AuthorStore.fail](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md)
- void dumbmachine.author.AuthorStore.fail(long id, Exception failure) — snapshot line 26
  - References: [dumbmachine.author.AuthorStore.c](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.oracle.ProviderDiagnostics.describe](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.author.AuthorStore.fail](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- void dumbmachine.author.AuthorStore.reject(long id) — snapshot line 33
  - References: [dumbmachine.author.AuthorStore.c](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- Run dumbmachine.author.AuthorStore.get(long id) — snapshot line 36
  - References: [dumbmachine.author.AuthorStore.c](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.author.AuthorStore.Run](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md)
