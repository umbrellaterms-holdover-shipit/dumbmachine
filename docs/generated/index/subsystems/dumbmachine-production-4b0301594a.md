<!-- Ratchet generated index; do not edit. -->
# dumbmachine::production

## Symbols

- [dumbmachine::production::GrammarStore](../symbols/dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md) (class, 17 members) — [src/main/java/dumbmachine/production/GrammarStore.java](../../../../src/main/java/dumbmachine/production/GrammarStore.java)
  - Create sealed snapshots atomically. Editing is always a new version.
  - Members: c, Membership, Rule, MembershipKey, GrammarStore, root, color, colorBy, colorInTransaction, fork, forkInTransaction, membership, Recombination, recombine, decideRecombination, copyDonor

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Asynchronous learner population — implementation specification](../../../MULTI_LEARNER_SPEC.md)
- [Implementation status](../../../STATUS.md)
- [Context Invalidation / Reset (LearningContext)](../../../ratchet/knowledge/02-context-invalidation.md)

## SQL object mentions

- [colors](../database/colors-5f40adcebb.md)
- [grammar\_versions](../database/grammar-versions-d209d25486.md)
- [productions](../database/productions-1754e706ee.md)
- [recombinations](../database/recombinations-39d6248262.md)
- [version\_memberships](../database/version-memberships-50583d2c85.md)
- [version\_parents](../database/version-parents-b750bece9f.md)
- [version\_productions](../database/version-productions-dc40c785fe.md)

## Tests mentioning source symbols

- [src/test-retired/java/dumbmachine/AuthorTest.java](../../../../src/test-retired/java/dumbmachine/AuthorTest.java)
- [src/test-retired/java/dumbmachine/PopulationTest.java](../../../../src/test-retired/java/dumbmachine/PopulationTest.java)
- [src/test/java/dumbmachine/ClassificationTest.java](../../../../src/test/java/dumbmachine/ClassificationTest.java)
- [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java)
- [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java)
- [src/test/java/dumbmachine/LearningContextTest.java](../../../../src/test/java/dumbmachine/LearningContextTest.java)
- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java)
- [src/test/java/dumbmachine/PersistenceTest.java](../../../../src/test/java/dumbmachine/PersistenceTest.java)
- [src/test/java/dumbmachine/PopulationCompareTest.java](../../../../src/test/java/dumbmachine/PopulationCompareTest.java)
- [src/test/java/dumbmachine/RecombinationTest.java](../../../../src/test/java/dumbmachine/RecombinationTest.java)
- [src/test/java/dumbmachine/SentenceGenerationTest.java](../../../../src/test/java/dumbmachine/SentenceGenerationTest.java)
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java)
- [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java)
- [src/testfx/java/dumbmachine/GateGenerateUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateGenerateUiSmoke.java)
