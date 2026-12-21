<!-- Ratchet generated index; do not edit. -->
# dumbmachine::population

## Symbols

- [dumbmachine::population::PopulationCompare](../symbols/dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md) (class, 10 members) — [src/main/java/dumbmachine/population/PopulationCompare.java](../../../../src/main/java/dumbmachine/population/PopulationCompare.java)
  - Population comparison: evaluate every enabled learner head with identical generation settings, oracle identity, seed and sample size; persist the profile and report uncertainty, boundedness, valid-novel productivity and payload efficiency per head. No global winner is ever chosen from incomparable runs.
  - Members: c, Config, Head, Result, PopulationCompare, prepare, recent, read, measure, profile
- [dumbmachine::population::PopulationStore](../symbols/dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md) (class, 31 members) — [src/main/java/dumbmachine/population/PopulationStore.java](../../../../src/main/java/dumbmachine/population/PopulationStore.java)
  - Durable learner population: shared budget/cap, per-learner head, seeds and offsets. The existing quick-learning lineage is adopted into learner 1 without changing session IDs or charges.
  - Members: QUICK\_SESSION\_KEY, DEFAULT\_LEARNER\_COUNT, ADOPTED\_KEY, LEARNER\_COUNT\_KEY, c, Population, Budget, Learner, PopulationStore, defaultPopulation, budget, setBudget, g
...\[excerpt omitted\]...
, forkLearnerFromVersion, addLearner, setHead, setHeadInTransaction, state, runningSessions, learner, quickLearningSession, isAdopted
- [dumbmachine::population::ResourceLedger](../symbols/dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md) (class, 17 members) — [src/main/java/dumbmachine/population/ResourceLedger.java](../../../../src/main/java/dumbmachine/population/ResourceLedger.java)
  - Population-wide durable reservation ledger. Every physical paid attempt (author run or oracle attempt) is reserved once under the SQLite writer lock, checked agai
...\[excerpt omitted\]...
unnecessary headroom held by settled reservations is returned to the available balance without deleting history or fabricating costs.
  - Members: AUTHOR, ORACLE, AUTHOR\_RUN, ORACLE\_ATTEMPT, c, Summary, ResourceLedger, reserveInTransaction, settleInTransaction, releaseInTransaction, reconcileExhaustedInTransaction, summary, releasedMicros, populationOf, cap, accountedMicros, stageMicros

## Related documentation

- [OpenCode work order — Crimson Panda multi-learner repair](../../../CRIMSON_PANDA_REPAIR_PLAN.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Gate G — owner independent testing (historical handoff)](../../../GATE_G_OWNER_TESTING.md)
- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Implementation status](../../../STATUS.md)
- [Context Invalidation / Reset (LearningContext)](../../../ratchet/knowledge/02-context-invalidation.md)

## SQL object mentions

- [author\_runs](../database/author-runs-bc9ec52355.md)
- [grammar\_versions](../database/grammar-versions-d209d25486.md)
- [improvement\_sessions](../database/improvement-sessions-75d1338e12.md)
- [learners](../database/learners-dc2ae85746.md)
- [population\_comparison\_heads](../database/population-comparison-heads-36b850dc91.md)
- [population\_comparisons](../database/population-comparisons-2016b2d1e9.md)
- [populations](../database/populations-9293a7e0b9.md)
- [reservation\_ledger](../database/reservation-ledger-4ac9612416.md)
- [settings](../database/settings-cde0fb0dec.md)
- [tokens](../database/tokens-c51e455b41.md)

## Tests mentioning source symbols

- [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java)
- [src/test-retired/java/dumbmachine/MultiLearnerTest.java](../../../../src/test-retired/java/dumbmachine/MultiLearnerTest.java)
- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java)
- [src/test-retired/java/dumbmachine/PopulationTest.java](../../../../src/test-retired/java/dumbmachine/PopulationTest.java)
- [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java)
- [src/test/java/dumbmachine/ContractTest.java](../../../../src/test/java/dumbmachine/ContractTest.java)
- [src/test/java/dumbmachine/CoordinatorContinuousTest.java](../../../../src/test/java/dumbmachine/CoordinatorContinuousTest.java)
- [src/test/java/dumbmachine/CoordinatorTest.java](../../../../src/test/java/dumbmachine/CoordinatorTest.java)
- [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java)
- [src/test/java/dumbmachine/LearningContextTest.java](../../../../src/test/java/dumbmachine/LearningContextTest.java)
- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java)
- [src/test/java/dumbmachine/PopulationCompareTest.java](../../../../src/test/java/dumbmachine/PopulationCompareTest.java)
- [src/test/java/dumbmachine/RecombinationTest.java](../../../../src/test/java/dumbmachine/RecombinationTest.java)
- [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java)
- [src/test/java/dumbmachine/RuleTaskTest.java](../../../../src/test/java/dumbmachine/RuleTaskTest.java)
- [src/test/java/dumbmachine/SentenceGenerationTest.java](../../../../src/test/java/dumbmachine/SentenceGenerationTest.java)
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java)
- [src/testfx/java/dumbmachine/GateGenerateUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateGenerateUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnUiSmoke.java)
- [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java)
- [src/testfx/java/dumbmachine/GateSweepUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateSweepUiSmoke.java)
