<!-- Ratchet generated index; do not edit. -->
# artifacts

Static declarations in repository migrations; not the live schema.

- create-table artifacts — [src/main/resources/schema/v16.sql](../../../../src/main/resources/schema/v16.sql):63 — columns: id, ref\_namespace, ref\_id, version, content\_hash, schema\_ref, media\_type, content, derivation\_id, created\_at
- create-index artifacts\_derivation — [src/main/resources/schema/v16.sql](../../../../src/main/resources/schema/v16.sql):70
- alter-table artifacts — [src/main/resources/schema/v20.sql](../../../../src/main/resources/schema/v20.sql):3

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/api/ContractService.java](../../../../src/main/java/dumbmachine/api/ContractService.java):292
- [src/main/java/dumbmachine/generation/RuleBank.java](../../../../src/main/java/dumbmachine/generation/RuleBank.java):10
- [src/main/resources/schema/v16.sql](../../../../src/main/resources/schema/v16.sql):63
- [src/main/resources/schema/v20.sql](../../../../src/main/resources/schema/v20.sql):3
- [src/test/java/dumbmachine/ContractTest.java](../../../../src/test/java/dumbmachine/ContractTest.java):78
