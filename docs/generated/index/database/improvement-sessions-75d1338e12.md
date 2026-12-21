<!-- Ratchet generated index; do not edit. -->
# improvement\_sessions

Static declarations in repository migrations; not the live schema.

- alter-table improvement\_sessions — [src/main/resources/schema/v11.sql](../../../../src/main/resources/schema/v11.sql):2
- alter-table improvement\_sessions — [src/main/resources/schema/v12.sql](../../../../src/main/resources/schema/v12.sql):21
- create-index learner\_active\_session — [src/main/resources/schema/v12.sql](../../../../src/main/resources/schema/v12.sql):22
- create-index learner\_sessions — [src/main/resources/schema/v12.sql](../../../../src/main/resources/schema/v12.sql):25
- alter-table improvement\_sessions — [src/main/resources/schema/v23.sql](../../../../src/main/resources/schema/v23.sql):4
- alter-table improvement\_sessions — [src/main/resources/schema/v24.sql](../../../../src/main/resources/schema/v24.sql):23
- alter-table improvement\_sessions — [src/main/resources/schema/v25.sql](../../../../src/main/resources/schema/v25.sql):6
- create-table improvement\_sessions — [src/main/resources/schema/v8.sql](../../../../src/main/resources/schema/v8.sql):1 — columns: id, current\_version, author\_model, oracle\_version, cycle\_limit, author\_tokens, author\_reserve, active\_requests, active\_spend, sample\_cap, benchmark\_spend, oracle\_reserve, total\_cap, seed, corpus\_offset, state, detail, created\_at
- drop-table improvement\_sessions — [src/main/resources/schema/v9.sql](../../../../src/main/resources/schema/v9.sql):26

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/population/PopulationStore.java](../../../../src/main/java/dumbmachine/population/PopulationStore.java):80
- [src/main/java/dumbmachine/population/ResourceLedger.java](../../../../src/main/java/dumbmachine/population/ResourceLedger.java):80
- [src/main/java/dumbmachine/ui/LearnView.java](../../../../src/main/java/dumbmachine/ui/LearnView.java):484
- [src/main/resources/schema/v11.sql](../../../../src/main/resources/schema/v11.sql):2
- [src/main/resources/schema/v12.sql](../../../../src/main/resources/schema/v12.sql):21
- [src/main/resources/schema/v23.sql](../../../../src/main/resources/schema/v23.sql):4
- [src/main/resources/schema/v24.sql](../../../../src/main/resources/schema/v24.sql):23
- [src/main/resources/schema/v25.sql](../../../../src/main/resources/schema/v25.sql):6
- [src/main/resources/schema/v8.sql](../../../../src/main/resources/schema/v8.sql):1
- [src/main/resources/schema/v9.sql](../../../../src/main/resources/schema/v9.sql):23
- [src/test-retired/java/dumbmachine/MultiLearnerTest.java](../../../../src/test-retired/java/dumbmachine/MultiLearnerTest.java):60
- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java):181
- [src/test-retired/java/dumbmachine/PopulationTest.java](../../../../src/test-retired/java/dumbmachine/PopulationTest.java):35
- [src/test-retired/java/dumbmachine/QuickLearningTest.java](../../../../src/test-retired/java/dumbmachine/QuickLearningTest.java):27
