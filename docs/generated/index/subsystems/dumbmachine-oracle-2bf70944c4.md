<!-- Ratchet generated index; do not edit. -->
# dumbmachine::oracle

## Symbols

- [dumbmachine::oracle::Criteria](../symbols/dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md) (class, 14 members) — [src/main/java/dumbmachine/oracle/Criteria.java](../../../../src/main/java/dumbmachine/oracle/Criteria.java)
  - Registry of the evaluation criteria a learner session may select (spec D2). The criterion lives at the evaluation boundary: it is recorded on every query and driv
...\[excerpt omitted\]...
urce and conversation scopes select their own criterion rather than the English default; the production engine is criterion-agnostic.
  - Members: ENGLISH\_LEGACY, ENGLISH, SOURCE, CONVERSATION, SYNTHETIC, V2\_SENTENCE, V2\_FRAGMENT, OFFLINE\_ONLY, Criteria, Entry, known, usableWith, all, prompt
- [dumbmachine::oracle::FakeOracle](../symbols/dumbmachine-oracle-FakeOracle-classdumbmachine-1-1oracle-1-1-fake-orac-6b90ab7bb0.md) (class, 3 members) — [src/main/java/dumbmachine/oracle/FakeOracle.java](../../../../src/main/java/dumbmachine/oracle/FakeOracle.java)
  - Synthetic demonstration fixture, not a general linguistic authority.
  - Members: VALID, version, judge
- [dumbmachine::oracle::Json](../symbols/dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md) (class, 14 members) — [src/main/java/dumbmachine/oracle/Json.java](../../../../src/main/java/dumbmachine/oracle/Json.java)
  - Dependency-free JSON reader for the provider boundary.
  - Members: s, i, Json, bad, ws, take, expect, value, string, parse, quote, object, text, number
- [dumbmachine::oracle::OpenRouterOracle](../symbols/dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md) (class, 27 members) — [src/main/java/dumbmachine/oracle/OpenRouterOracle.java](../../../../src/main/java/dumbmachine/oracle/OpenRouterOracle.java)
  - Members: LEGACY\_CRITERION, CRITERION, LEGACY\_SUFFIX, SUFFIX, model, key, effort, identity, maxTokens, timeoutSeconds, client, attemptGate, setAttemptGate, OpenRouterOracle, version, judge, versionFor, supports, criterionFor, forVersion, minimumCompositionTokens, decode
- [dumbmachine::oracle::Oracle](../symbols/dumbmachine-oracle-Oracle-interfacedumbmachine-1-1oracle-1-1-oracle-c41b086558.md) (interface, 2 members) — [src/main/java/dumbmachine/oracle/Oracle.java](../../../../src/main/java/dumbmachine/oracle/Oracle.java)
  - Members: version, judge
- [dumbmachine::oracle::OracleQueue](../symbols/dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md) (class, 19 members) — [src/main/java/dumbmachine/oracle/OracleQueue.java](../../../../src/main/java/dumbmachine/oracle/OracleQueue.java)
  - Coordinator owns JDBC; only oracle calls run concurrently. A reserved attempt is never blindly resent.
  - Members: c, Config, Progress, OracleQueue, create, createInTransaction, config, progress, authorizeRetries, authorizeRetriesInTransaction, run, Job, Answer, reserve, finish, waitingOnShared
- [dumbmachine::oracle::ProviderDiagnostics](../symbols/dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md) (class, 12 members) — [src/main/java/dumbmachine/oracle/ProviderDiagnostics.java](../../../../src/main/java/dumbmachine/oracle/ProviderDiagnostics.java)
  - Members: ProviderDiagnostics, Usage, map, parse, count, micros, safeCode, usage, response, http, invalid, describe

## Related documentation

- [Dumbmachine V3 — implementation roadmap](../../../../BUILD_PLAN.md)
- [Dumbmachine V3](../../../../README.md)
- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Gate G — owner independent testing (historical handoff)](../../../GATE_G_OWNER_TESTING.md)
- [Asynchronous learner population — implementation specification](../../../MULTI_LEARNER_SPEC.md)
- [Real-corpus operational acceptance: scale, observability, responsive UI](../../../REAL_CORPUS_ACCEPTANCE.md)
- [Standalone completion: playable online learning and outstanding defects](../../../STANDALONE_ONLINE_LEARNING_COMPLETION.md)
- [Implementation status](../../../STATUS.md)
- [REAL\_CORPUS\_ACCEPTANCE P2: Safe Controls Lifecycle Verification](../../../ratchet/gaps/02-safe-controls-lifecycle.md)

## SQL object mentions

- [candidate\_predictions](../database/candidate-predictions-3c53351222.md)
- [criteria](../database/criteria-262d517bff.md)
- [experiment\_candidates](../database/experiment-candidates-26af1d5b59.md)
- [experiments](../database/experiments-8b2df81cc3.md)
- [fragments](../database/fragments-d1525eb2d2.md)
- [hypotheses](../database/hypotheses-3eb74861c9.md)
- [observations](../database/observations-bfc5a6b45b.md)
- [oracle\_attempts](../database/oracle-attempts-a78e69d2a1.md)
- [oracle\_configs](../database/oracle-configs-20a24b747f.md)
- [queries](../database/queries-07193df400.md)
- [sentences](../database/sentences-523411ab0c.md)
- [settings](../database/settings-cde0fb0dec.md)
- [tokens](../database/tokens-c51e455b41.md)

## Tests mentioning source symbols

- [src/test-retired/java/dumbmachine/AuthorTest.java](../../../../src/test-retired/java/dumbmachine/AuthorTest.java)
- [src/test-retired/java/dumbmachine/GateD2ScopeTest.java](../../../../src/test-retired/java/dumbmachine/GateD2ScopeTest.java)
- [src/test-retired/java/dumbmachine/GateDLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateDLearningTest.java)
- [src/test-retired/java/dumbmachine/GateESourceTest.java](../../../../src/test-retired/java/dumbmachine/GateESourceTest.java)
- [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java)
- [src/test-retired/java/dumbmachine/ImprovementTest.java](../../../../src/test-retired/java/dumbmachine/ImprovementTest.java)
- [src/test-retired/java/dumbmachine/MultiLearnerTest.java](../../../../src/test-retired/java/dumbmachine/MultiLearnerTest.java)
- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java)
- [src/test-retired/java/dumbmachine/QuickLearningTest.java](../../../../src/test-retired/java/dumbmachine/QuickLearningTest.java)
- [src/test/java/dumbmachine/ActiveLearningTest.java](../../../../src/test/java/dumbmachine/ActiveLearningTest.java)
- [src/test/java/dumbmachine/ActiveSweepScaleTest.java](../../../../src/test/java/dumbmachine/ActiveSweepScaleTest.java)
- [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java)
- [src/test/java/dumbmachine/AttemptGateTest.java](../../../../src/test/java/dumbmachine/AttemptGateTest.java)
- [src/test/java/dumbmachine/BenchmarkTest.java](../../../../src/test/java/dumbmachine/BenchmarkTest.java)
- [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java)
- [src/test/java/dumbmachine/ContractTest.java](../../../../src/test/java/dumbmachine/ContractTest.java)
- [src/test/java/dumbmachine/CoordinatorContinuousTest.java](../../../../src/test/java/dumbmachine/CoordinatorContinuousTest.java)
- [src/test/java/dumbmachine/CoordinatorTest.java](../../../../src/test/java/dumbmachine/CoordinatorTest.java)
- [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java)
- [src/test/java/dumbmachine/CorpusBootstrapTest.java](../../../../src/test/java/dumbmachine/CorpusBootstrapTest.java)
- [src/test/java/dumbmachine/OracleTest.java](../../../../src/test/java/dumbmachine/OracleTest.java)
- [src/test/java/dumbmachine/PopulationCompareTest.java](../../../../src/test/java/dumbmachine/PopulationCompareTest.java)
- [src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java](../../../../src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java)
- [src/test/java/dumbmachine/SentenceGenerationTest.java](../../../../src/test/java/dumbmachine/SentenceGenerationTest.java)
- [src/test/java/dumbmachine/TelemetryTest.java](../../../../src/test/java/dumbmachine/TelemetryTest.java)
- [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java)
- [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java)
- [src/testfx/java/dumbmachine/GateSweepUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateSweepUiSmoke.java)
