<!-- Ratchet generated index; do not edit. -->
# improvement\_cycles

Static declarations in repository migrations; not the live schema.

- alter-table improvement\_cycles — [src/main/resources/schema/v11.sql](../../../../src/main/resources/schema/v11.sql):1
- create-index session\_active\_cycle — [src/main/resources/schema/v12.sql](../../../../src/main/resources/schema/v12.sql):24
- create-table improvement\_cycles — [src/main/resources/schema/v8.sql](../../../../src/main/resources/schema/v8.sql):12 — columns: id, session\_id, ordinal, parent\_version, author\_run, active\_experiment, parent\_benchmark, trial\_benchmark, outcome, detail
- drop-table improvement\_cycles — [src/main/resources/schema/v9.sql](../../../../src/main/resources/schema/v9.sql):25

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/ui/LearnView.java](../../../../src/main/java/dumbmachine/ui/LearnView.java):546
- [src/main/resources/schema/v11.sql](../../../../src/main/resources/schema/v11.sql):1
- [src/main/resources/schema/v12.sql](../../../../src/main/resources/schema/v12.sql):24
- [src/main/resources/schema/v8.sql](../../../../src/main/resources/schema/v8.sql):12
- [src/main/resources/schema/v9.sql](../../../../src/main/resources/schema/v9.sql):24
- [src/test-retired/java/dumbmachine/AuthorTest.java](../../../../src/test-retired/java/dumbmachine/AuthorTest.java):61
- [src/test-retired/java/dumbmachine/MultiLearnerTest.java](../../../../src/test-retired/java/dumbmachine/MultiLearnerTest.java):147
- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java):328
- [src/test-retired/java/dumbmachine/PopulationTest.java](../../../../src/test-retired/java/dumbmachine/PopulationTest.java):61
- [src/test-retired/java/dumbmachine/QuickLearningTest.java](../../../../src/test-retired/java/dumbmachine/QuickLearningTest.java):48
