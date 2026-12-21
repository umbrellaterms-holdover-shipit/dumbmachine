<!-- Ratchet generated index; do not edit. -->
# dumbmachine::constraints

## Symbols

- [dumbmachine::constraints::GrammarMiner](../symbols/dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md) (class, 7 members) — [src/main/java/dumbmachine/constraints/GrammarMiner.java](../../../../src/main/java/dumbmachine/constraints/GrammarMiner.java)
  - Machine-owned grammar/constraint mining (plan §5.1, reference grammar.py GrammarMiner.mine/\_openness ): scans the context's observed query partitions and marks a 
...\[excerpt omitted\]...
r observed edges are written to dm\_v2\_constraints (observed edges only — never INFERRED, never UNKNOWN). Zero-oracle by construction.
  - Members: c, OpenQuery, Summary, GrammarMiner, mine, openQueries, persistEdges
- [dumbmachine::constraints::MachineCompose](../symbols/dumbmachine-constraints-MachineCompose-classdumbmachine-1-1constraints-341ad294e2.md) (class, 5 members) — [src/main/java/dumbmachine/constraints/MachineCompose.java](../../../../src/main/java/dumbmachine/constraints/MachineCompose.java)
  - Machine-owned COMPOSE construction (INTEGRATION\_COMPLETION §2.B defect 6 / mandate Section 6): once a supported open query resolves to a machine-allocated target 
...\[excerpt omitted\]...
 sealed grammar version, so a learned classification plus a query-backed composition reach the executable grammar used by generation.
  - Members: c, Built, MachineCompose, build, queryId
- [dumbmachine::constraints::RuleTaskService](../symbols/dumbmachine-constraints-RuleTaskService-classdumbmachine-1-1constraint-c0173dc797.md) (class, 27 members) — [src/main/java/dumbmachine/constraints/RuleTaskService.java](../../../../src/main/java/dumbmachine/constraints/RuleTaskService.java)
  - Machine-owned rule-task service (plan §5.2/§5.3, correction 13): opens a task from an open query, hands the theory author a brief that contains ONLY the machine-a
...\[excerpt omitted\]...
easured support; promotion forks a sealed version from the head under the current context on measured improvement, even if imperfect.
  - Members: CAPABILITY\_SURFACE, CANONICAL\_FORM, c, Brief, Score, RuleTaskService, open, score, promote, reject, briefBody, TaskRow, taskByAuthorRun, predict, accuracy, coverage, uncertainty, discrimination, usefulness, ruleComplexity, countAtoms, authorCost, componentsJson, storedRuleHash, ruleHash, storedUsefulness, storedHoldout
- [dumbmachine::constraints::RuleTestFactory](../symbols/dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md) (class, 10 members) — [src/main/java/dumbmachine/constraints/RuleTestFactory.java](../../../../src/main/java/dumbmachine/constraints/RuleTestFactory.java)
  - Evidence-derived labeled rule tests (plan §5.1): for a machine-allocated target color, builds dm\_v2\_rule\_tests samples exclusively from real evidence in the activ
...\[excerpt omitted\]...
n a test. The holdout slice for scoring is drawn separately by the task service and never appears in this sample set (correction 13).
  - Members: c, grammar, RuleTestFactory, createForOpenQuery, samples, Sample, persistSplit, holdoutFragments, samplesJson, jsonLongs

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Standalone learning: operational and correctness repair — 2026-12-19](../../../STANDALONE_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions

- [author\_runs](../database/author-runs-bc9ec52355.md)
- [dm\_v2\_constraints](../database/dm-v2-constraints-133e198e9a.md)
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md)
- [dm\_v2\_queries](../database/dm-v2-queries-bd0cf395ff.md)
- [dm\_v2\_rule\_task\_authors](../database/dm-v2-rule-task-authors-991886fb38.md)
- [dm\_v2\_rule\_tests](../database/dm-v2-rule-tests-ac799442c6.md)
- [fragments](../database/fragments-d1525eb2d2.md)
- [learners](../database/learners-dc2ae85746.md)
- [observations](../database/observations-bfc5a6b45b.md)
- [queries](../database/queries-07193df400.md)

## Tests mentioning source symbols

- [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java)
- [src/test/java/dumbmachine/RuleTaskTest.java](../../../../src/test/java/dumbmachine/RuleTaskTest.java)
