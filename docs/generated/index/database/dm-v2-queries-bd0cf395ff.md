<!-- Ratchet generated index; do not edit. -->
# dm\_v2\_queries

Static declarations in repository migrations; not the live schema.

- create-table dm\_v2\_queries — [src/main/resources/schema/v29.sql](../../../../src/main/resources/schema/v29.sql):5 — columns: id, context\_key, kind, origin\_type, origin\_id, hole\_start, hole\_end, slot\_min, slot\_max, latitude, criterion, oracle\_version, created\_at
- create-index dm\_v2\_queries\_context — [src/main/resources/schema/v35.sql](../../../../src/main/resources/schema/v35.sql):40

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/constraints/GrammarMiner.java](../../../../src/main/java/dumbmachine/constraints/GrammarMiner.java):33
- [src/main/java/dumbmachine/learning/ActiveSweep.java](../../../../src/main/java/dumbmachine/learning/ActiveSweep.java):435
- [src/main/java/dumbmachine/learning/CorpusBootstrap.java](../../../../src/main/java/dumbmachine/learning/CorpusBootstrap.java):156
- [src/main/java/dumbmachine/learning/OnlineMaterializer.java](../../../../src/main/java/dumbmachine/learning/OnlineMaterializer.java):70
- [src/main/java/dumbmachine/learning/QueryStore.java](../../../../src/main/java/dumbmachine/learning/QueryStore.java):46
- [src/main/java/dumbmachine/ui/SweepView.java](../../../../src/main/java/dumbmachine/ui/SweepView.java):319
- [src/main/resources/schema/v29.sql](../../../../src/main/resources/schema/v29.sql):5
- [src/main/resources/schema/v31.sql](../../../../src/main/resources/schema/v31.sql):22
- [src/main/resources/schema/v32.sql](../../../../src/main/resources/schema/v32.sql):9
- [src/main/resources/schema/v33.sql](../../../../src/main/resources/schema/v33.sql):7
- [src/main/resources/schema/v35.sql](../../../../src/main/resources/schema/v35.sql):40
- [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java):146
- [src/test/java/dumbmachine/CorpusBootstrapTest.java](../../../../src/test/java/dumbmachine/CorpusBootstrapTest.java):33
- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java):98
- [src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java](../../../../src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java):140
