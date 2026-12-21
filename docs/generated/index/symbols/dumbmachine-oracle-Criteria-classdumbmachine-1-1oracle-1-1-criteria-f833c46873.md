<!-- Ratchet generated index; do not edit. -->
# dumbmachine::oracle::Criteria

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/oracle/Criteria.java](../../../../src/main/java/dumbmachine/oracle/Criteria.java) (snapshot line 12)

Registry of the evaluation criteria a learner session may select (spec D2). The criterion lives at the evaluation boundary: it is recorded on every query and driv
...\[excerpt omitted\]...
urce and conversation scopes select their own criterion rather than the English default; the production engine is criterion-agnostic.

Doxygen XML: [classdumbmachine\_1\_1oracle\_1\_1\_criteria.xml](../../doxygen/xml/classdumbmachine_1_1oracle_1_1_criteria.xml)

## Related documentation

- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [criteria](../database/criteria-262d517bff.md) — source line 7
- [queries](../database/queries-07193df400.md) — source line 19
- [observations](../database/observations-bfc5a6b45b.md) — source line 22
- [fragments](../database/fragments-d1525eb2d2.md) — source line 52
- [tokens](../database/tokens-c51e455b41.md) — source line 52

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/SentenceGenerationTest.java](../../../../src/test/java/dumbmachine/SentenceGenerationTest.java) — line 7
- [src/test-retired/java/dumbmachine/GateD2ScopeTest.java](../../../../src/test-retired/java/dumbmachine/GateD2ScopeTest.java) — line 64
- [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java) — line 85

## Members

- final String dumbmachine.oracle.Criteria.ENGLISH\_LEGACY — snapshot line 14
  - Referenced by: [dumbmachine.oracle.Criteria.known](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.prompt](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md)
- final String dumbmachine.oracle.Criteria.ENGLISH — snapshot line 15
  - Referenced by: [dumbmachine.oracle.Criteria.known](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.GateD2ScopeTest.main](dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md), [dumbmachine.oracle.Criteria.prompt](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md)
- final String dumbmachine.oracle.Criteria.SOURCE — snapshot line 16
  - Referenced by: [dumbmachine.oracle.Criteria.known](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.GateD2ScopeTest.main](dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md), [dumbmachine.GateHOnlineLearningTest.main](dumbmachine-GateHOnlineLearningTest-classdumbmachine-1-1-gate-h-online-e9b2c3cdb4.md), [dumbmachine.oracle.Criteria.prompt](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.GateD2ScopeTest.runSourceSession](dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md)
- final String dumbmachine.oracle.Criteria.CONVERSATION — snapshot line 17
  - Referenced by: [dumbmachine.oracle.Criteria.known](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.prompt](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md)
- final String dumbmachine.oracle.Criteria.SYNTHETIC — snapshot line 18
  - Referenced by: [dumbmachine.oracle.Criteria.known](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.prompt](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md)
- final String dumbmachine.oracle.Criteria.V2\_SENTENCE — snapshot line 23
  - Versioned V2 rubrics (plan Section 7, mandate Section 6): complete written-sentence queries require completeness, grammar, capitalization and orthography/punctuation; fragment context has its own criteria. Additive and versioned with isolated caches (never retroactively relabel old observations).
  - Referenced by: [dumbmachine.oracle.Criteria.known](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.SentenceGenerationTest.main](dumbmachine-SentenceGenerationTest-classdumbmachine-1-1-sentence-gener-d0e034f5a2.md), [dumbmachine.oracle.Criteria.prompt](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md)
- final String dumbmachine.oracle.Criteria.V2\_FRAGMENT — snapshot line 24
  - Referenced by: [dumbmachine.oracle.Criteria.known](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.SentenceGenerationTest.main](dumbmachine-SentenceGenerationTest-classdumbmachine-1-1-sentence-gener-d0e034f5a2.md), [dumbmachine.oracle.Criteria.prompt](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md)
- final Set\<String\> dumbmachine.oracle.Criteria.OFFLINE\_ONLY — snapshot line 26
  - Criteria usable only for deterministic offline/fake oracles (never paid).
  - Referenced by: [dumbmachine.oracle.Criteria.usableWith](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md)
- dumbmachine.oracle.Criteria.Criteria() — snapshot line 13
- record dumbmachine.oracle.Criteria.Entry(String identity, int version, String name, String kind, String descriptor, String prompt) — snapshot line 28
  - References: [dumbmachine.oracle.Criteria.prompt](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md)
  - Referenced by: [dumbmachine.oracle.Criteria.all](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md)
- static boolean dumbmachine.oracle.Criteria.known(String identity) — snapshot line 30
  - References: [dumbmachine.oracle.Criteria.CONVERSATION](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.ENGLISH](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.ENGLISH\_LEGACY](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.SOURCE](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.SYNTHETIC](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.V2\_FRAGMENT](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.V2\_SENTENCE](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md)
  - Referenced by: [dumbmachine.oracle.OracleQueue.Config](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md), [dumbmachine.oracle.OpenRouterOracle.judge](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md), [dumbmachine.SentenceGenerationTest.main](dumbmachine-SentenceGenerationTest-classdumbmachine-1-1-sentence-gener-d0e034f5a2.md), [dumbmachine.oracle.Criteria.usableWith](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md)
- static boolean dumbmachine.oracle.Criteria.usableWith(String criterion, String oracleVersion) — snapshot line 35
  - Whether a selected criterion may be used with a paid (non-fake) oracle version. Source and conversational criteria are owner-selectable rubrics for the real evaluator; synthetic stays offline.
  - References: [dumbmachine.oracle.Criteria.known](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.OFFLINE\_ONLY](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md)
- static List\< Entry \> dumbmachine.oracle.Criteria.all(Connection c) — snapshot line 39
  - References: [dumbmachine.oracle.Criteria.Entry](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- static String dumbmachine.oracle.Criteria.prompt(String identity) — snapshot line 48
  - The rubric prompt for a criterion identity. Unknown identities are rejected so a typo can never silently fall back to the natural-English prompt.
  - References: [dumbmachine.oracle.Criteria.CONVERSATION](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.ENGLISH](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.ENGLISH\_LEGACY](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.SOURCE](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.SYNTHETIC](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.V2\_FRAGMENT](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.Criteria.V2\_SENTENCE](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md)
  - Referenced by: [dumbmachine.oracle.Criteria.Entry](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.oracle.OpenRouterOracle.judge](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md), [dumbmachine.SentenceGenerationTest.main](dumbmachine-SentenceGenerationTest-classdumbmachine-1-1-sentence-gener-d0e034f5a2.md)
