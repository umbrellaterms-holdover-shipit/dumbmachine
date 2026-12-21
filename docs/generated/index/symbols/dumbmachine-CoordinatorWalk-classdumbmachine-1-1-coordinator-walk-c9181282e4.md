<!-- Ratchet generated index; do not edit. -->
# dumbmachine::CoordinatorWalk

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java) (snapshot line 23)

Stage-timed walkthrough of the production coordinator (INTEGRATION\_COMPLETION §2.B). Unlike CoordinatorTest — which runs the monolithic runCycle and hides WHERE w
...\[excerpt omitted\]...
acle/author injected ONLY at the external inference boundary. No provider call, no payment. Usage: java dumbmachine.CoordinatorWalk .

Doxygen XML: [classdumbmachine\_1\_1\_coordinator\_walk.xml](../../doxygen/xml/classdumbmachine_1_1_coordinator_walk.xml)

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Standalone learning: operational and correctness repair — 2026-12-19](../../../STANDALONE_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [dm\_v2\_pairs](../database/dm-v2-pairs-7c4d0b70e5.md) — source line 124
- [observations](../database/observations-bfc5a6b45b.md) — source line 135
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md) — source line 138
- [sentence\_tokens](../database/sentence-tokens-8b7076447d.md) — source line 146
- [sentences](../database/sentences-523411ab0c.md) — source line 146
- [dm\_v2\_queries](../database/dm-v2-queries-bd0cf395ff.md) — source line 146
- [fragments](../database/fragments-d1525eb2d2.md) — source line 148
- [queries](../database/queries-07193df400.md) — source line 148

## Tests mentioning this source symbol

(none found)

## Members

- final long dumbmachine.CoordinatorWalk.HARD\_LIMIT\_SECONDS — snapshot line 25
  - Referenced by: [dumbmachine.CoordinatorWalk.main2](dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md)
- final Set\<String\> dumbmachine.CoordinatorWalk.animals — snapshot line 26
  - Referenced by: [dumbmachine.CoordinatorWalk.main2](dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md)
- static void dumbmachine.CoordinatorWalk.check(boolean ok, String message) — snapshot line 24
  - Referenced by: [dumbmachine.CoordinatorWalk.main2](dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md)
- static void dumbmachine.CoordinatorWalk.main2(Path dir) — snapshot line 39
  - References: [dumbmachine.CoordinatorWalk.animals](dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md), [dumbmachine.CoordinatorWalk.check](dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md), [dumbmachine.CoordinatorWalk.coldStart](dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md), [dumbmachine.learning.LearningCoordinator.Cycle](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md), [dumbmachine.CoordinatorWalk.dumpStall](dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md), [dumbmachine.CoordinatorWalk.HARD\_LIMIT\_SECONDS](dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.INVALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md), [dumbmachine.learning.LearningCoordinator.LearningCoordinator](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.learning.LearningCoordinator.Spec](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.VALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md)
  - Referenced by: [dumbmachine.CoordinatorWalk.main](dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md)
- static long dumbmachine.CoordinatorWalk.coldStart(Connection c, Path dir) — snapshot line 110
  - Ordinary imported TRAIN corpus + a real learner on the demo grammar head; the loop must fork strictly from here (same fixture as CoordinatorTest ).
  - References: [dumbmachine.corpus.CorpusImporter.CorpusImporter](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.generation.DemoGrammar.install](dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md)
  - Referenced by: [dumbmachine.CoordinatorWalk.main2](dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md)
- static void dumbmachine.CoordinatorWalk.dumpStall(java.sql.Connection c) — snapshot line 123
  - Dump the sweep's pair/observation tables when the walk stalls, so the exact failing sequence is visible instead of a wall-clock number.
  - Referenced by: [dumbmachine.CoordinatorWalk.main2](dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md)
- static void dumbmachine.CoordinatorWalk.deleteBestEffort(Path dir) — snapshot line 152
  - Referenced by: [dumbmachine.CoordinatorWalk.main](dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md)
- static void dumbmachine.CoordinatorWalk.main(String\[\] args) — snapshot line 28
  - References: [dumbmachine.CoordinatorWalk.deleteBestEffort](dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md), [dumbmachine.CoordinatorWalk.main2](dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md)
