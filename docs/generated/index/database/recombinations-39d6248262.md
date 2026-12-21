<!-- Ratchet generated index; do not edit. -->
# recombinations

Static declarations in repository migrations; not the live schema.

- create-table recombinations — [src/main/resources/schema/v15.sql](../../../../src/main/resources/schema/v15.sql):1 — columns: id, recipient\_version, donor\_version, trial\_version, outcome, detail, created\_at
- create-index recombinations\_recipient — [src/main/resources/schema/v15.sql](../../../../src/main/resources/schema/v15.sql):8
- create-index recombinations\_donor — [src/main/resources/schema/v15.sql](../../../../src/main/resources/schema/v15.sql):9

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/api/ContractService.java](../../../../src/main/java/dumbmachine/api/ContractService.java):215
- [src/main/java/dumbmachine/production/GrammarStore.java](../../../../src/main/java/dumbmachine/production/GrammarStore.java):115
- [src/main/resources/schema/v15.sql](../../../../src/main/resources/schema/v15.sql):1
- [src/test/java/dumbmachine/RecombinationTest.java](../../../../src/test/java/dumbmachine/RecombinationTest.java):101
