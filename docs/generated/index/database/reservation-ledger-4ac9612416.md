<!-- Ratchet generated index; do not edit. -->
# reservation\_ledger

Static declarations in repository migrations; not the live schema.

- create-table reservation\_ledger — [src/main/resources/schema/v13.sql](../../../../src/main/resources/schema/v13.sql):3 — columns: id, population\_id, kind, ref\_kind, ref\_id, amount\_micros, state, actual\_micros, created\_at, settled\_at
- create-index reservation\_population — [src/main/resources/schema/v13.sql](../../../../src/main/resources/schema/v13.sql):16

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/population/ResourceLedger.java](../../../../src/main/java/dumbmachine/population/ResourceLedger.java):34
- [src/main/java/dumbmachine/ui/LearnView.java](../../../../src/main/java/dumbmachine/ui/LearnView.java):560
- [src/main/resources/schema/v13.sql](../../../../src/main/resources/schema/v13.sql):3
- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java):93
- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java):87
