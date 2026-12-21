<!-- Ratchet generated index; do not edit. -->
# dm\_v2\_pairs

Static declarations in repository migrations; not the live schema.

- create-table dm\_v2\_pairs — [src/main/resources/schema/v31.sql](../../../../src/main/resources/schema/v31.sql):17 — columns: run\_id, ordinal, batch, context\_key, query\_id, fragment\_id, mode, selection\_origin, centered\_axis, predicted\_probability, acquisition\_score, fragment\_support\_before, query\_support\_before, status, judgment, oracle, oracle\_version, attempts, retry\_attempts, oracle\_seconds, error, completed\_at
- create-index dm\_v2\_pairs\_pending — [src/main/resources/schema/v31.sql](../../../../src/main/resources/schema/v31.sql):44

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/learning/ActiveSweep.java](../../../../src/main/java/dumbmachine/learning/ActiveSweep.java):113
- [src/main/java/dumbmachine/ui/SweepView.java](../../../../src/main/java/dumbmachine/ui/SweepView.java):222
- [src/main/resources/schema/v31.sql](../../../../src/main/resources/schema/v31.sql):17
- [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java):82
- [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java):124
