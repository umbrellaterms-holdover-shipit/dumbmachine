<!-- Ratchet generated index; do not edit. -->
# author\_runs

Static declarations in repository migrations; not the live schema.

- create-table author\_runs — [src/main/resources/schema/v6.sql](../../../../src/main/resources/schema/v6.sql):1 — columns: id, parent\_version, model, state, prompt, response, error, trial\_version, input\_tokens, output\_tokens, cost\_micros, request\_id, created\_at

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/author/AuthorStore.java](../../../../src/main/java/dumbmachine/author/AuthorStore.java):12
- [src/main/java/dumbmachine/constraints/RuleTaskService.java](../../../../src/main/java/dumbmachine/constraints/RuleTaskService.java):228
- [src/main/java/dumbmachine/population/ResourceLedger.java](../../../../src/main/java/dumbmachine/population/ResourceLedger.java):75
- [src/main/resources/schema/v11.sql](../../../../src/main/resources/schema/v11.sql):3
- [src/main/resources/schema/v32.sql](../../../../src/main/resources/schema/v32.sql):28
- [src/main/resources/schema/v6.sql](../../../../src/main/resources/schema/v6.sql):1
- [src/main/resources/schema/v8.sql](../../../../src/main/resources/schema/v8.sql):15
- [src/main/resources/schema/v9.sql](../../../../src/main/resources/schema/v9.sql):15
- [src/test-retired/java/dumbmachine/MultiLearnerTest.java](../../../../src/test-retired/java/dumbmachine/MultiLearnerTest.java):73
- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java):291
