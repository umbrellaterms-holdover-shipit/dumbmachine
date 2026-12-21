<!-- Ratchet generated index; do not edit. -->
# dm\_v2\_predictions

Static declarations in repository migrations; not the live schema.

- create-table dm\_v2\_predictions — [src/main/resources/schema/v30.sql](../../../../src/main/resources/schema/v30.sql):7 — columns: context\_key, version\_id, rules\_hash, fragment\_id, color\_id, basis, confidence, created\_at
- create-index dm\_v2\_pred\_fragment — [src/main/resources/schema/v30.sql](../../../../src/main/resources/schema/v30.sql):20

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/learning/PredictionCache.java](../../../../src/main/java/dumbmachine/learning/PredictionCache.java):76
- [src/main/java/dumbmachine/learning/RuleInformedSweepModel.java](../../../../src/main/java/dumbmachine/learning/RuleInformedSweepModel.java):171
- [src/main/resources/schema/v30.sql](../../../../src/main/resources/schema/v30.sql):7
- [src/test/java/dumbmachine/ClassificationTest.java](../../../../src/test/java/dumbmachine/ClassificationTest.java):132
