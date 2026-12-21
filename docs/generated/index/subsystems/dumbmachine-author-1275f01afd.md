<!-- Ratchet generated index; do not edit. -->
# dumbmachine::author

## Symbols

- [dumbmachine::author::AuthorStore](../symbols/dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md) (class, 10 members) — [src/main/java/dumbmachine/author/AuthorStore.java](../../../../src/main/java/dumbmachine/author/AuthorStore.java)
  - Members: c, AuthorStore, Run, begin, setPrompt, complete, fail, reject, get
- [dumbmachine::author::CoordinatorAuthor](../symbols/dumbmachine-author-CoordinatorAuthor-classdumbmachine-1-1author-1-1-co-11671b55a4.md) (class, 3 members) — [src/main/java/dumbmachine/author/CoordinatorAuthor.java](../../../../src/main/java/dumbmachine/author/CoordinatorAuthor.java)
  - Production theory-author hook for the LearningCoordinator : calls the configured provider with the machine-defined brief (target color + evidence + capability sur
...\[excerpt omitted\]...
(budgeted, ledgered) before any parsing, so malformed or off-target rules fail honestly at scoring/promotion and never mutate a head.
  - Members: c, CoordinatorAuthor, call
- [dumbmachine::author::OpenRouterAuthor](../symbols/dumbmachine-author-OpenRouterAuthor-classdumbmachine-1-1author-1-1-ope-03d33e26d9.md) (class, 15 members) — [src/main/java/dumbmachine/author/OpenRouterAuthor.java](../../../../src/main/java/dumbmachine/author/OpenRouterAuthor.java)
  - Members: model, key, maxTokens, timeoutSeconds, effort, client, attemptGate, SYSTEM, Reply, setAttemptGate, OpenRouterAuthor, propose, decode

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [OpenCode work order — Crimson Panda multi-learner repair](../../../CRIMSON_PANDA_REPAIR_PLAN.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Asynchronous learner population — implementation specification](../../../MULTI_LEARNER_SPEC.md)
- [Standalone production architecture — corrective implementation mandate](../../../STANDALONE_PRODUCTION_CORRECTION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions

- [author\_runs](../database/author-runs-bc9ec52355.md)
- [grammar\_versions](../database/grammar-versions-d209d25486.md)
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
- [src/test/java/dumbmachine/OracleTest.java](../../../../src/test/java/dumbmachine/OracleTest.java)
