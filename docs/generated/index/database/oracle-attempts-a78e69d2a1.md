<!-- Ratchet generated index; do not edit. -->
# oracle\_attempts

Static declarations in repository migrations; not the live schema.

- alter-table oracle\_attempts — [src/main/resources/schema/v10.sql](../../../../src/main/resources/schema/v10.sql):1
- create-index oracle\_unresolved\_query — [src/main/resources/schema/v10.sql](../../../../src/main/resources/schema/v10.sql):3
- create-table oracle\_attempts — [src/main/resources/schema/v3.sql](../../../../src/main/resources/schema/v3.sql):8 — columns: id, candidate\_id, query\_id, experiment\_id, state, reserved\_micros, actual\_micros, error, created\_at, finished\_at
- create-index oracle\_unresolved\_query — [src/main/resources/schema/v3.sql](../../../../src/main/resources/schema/v3.sql):16
- create-index oracle\_attempt\_experiment — [src/main/resources/schema/v3.sql](../../../../src/main/resources/schema/v3.sql):17
- alter-table oracle\_attempts — [src/main/resources/schema/v4.sql](../../../../src/main/resources/schema/v4.sql):1
- alter-table oracle\_attempts — [src/main/resources/schema/v4.sql](../../../../src/main/resources/schema/v4.sql):2

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/oracle/OracleQueue.java](../../../../src/main/java/dumbmachine/oracle/OracleQueue.java):85
- [src/main/java/dumbmachine/ui/LearnView.java](../../../../src/main/java/dumbmachine/ui/LearnView.java):549
- [src/main/java/dumbmachine/ui/OracleView.java](../../../../src/main/java/dumbmachine/ui/OracleView.java):41
- [src/main/resources/schema/v10.sql](../../../../src/main/resources/schema/v10.sql):1
- [src/main/resources/schema/v3.sql](../../../../src/main/resources/schema/v3.sql):8
- [src/main/resources/schema/v4.sql](../../../../src/main/resources/schema/v4.sql):1
- [src/test/java/dumbmachine/ActiveLearningTest.java](../../../../src/test/java/dumbmachine/ActiveLearningTest.java):42
- [src/test/java/dumbmachine/OracleTest.java](../../../../src/test/java/dumbmachine/OracleTest.java):50
- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java):92
- [src/test-retired/java/dumbmachine/GateD2ScopeTest.java](../../../../src/test-retired/java/dumbmachine/GateD2ScopeTest.java):147
- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java):152
