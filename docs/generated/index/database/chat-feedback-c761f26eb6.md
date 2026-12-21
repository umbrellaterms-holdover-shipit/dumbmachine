<!-- Ratchet generated index; do not edit. -->
# chat\_feedback

Static declarations in repository migrations; not the live schema.

- create-table chat\_feedback — [src/main/resources/schema/v26.sql](../../../../src/main/resources/schema/v26.sql):5 — columns: id, chat\_message\_id, learner\_id, vote, note, created\_at
- create-index chat\_feedback\_msg — [src/main/resources/schema/v26.sql](../../../../src/main/resources/schema/v26.sql):14
- create-index chat\_feedback\_learner — [src/main/resources/schema/v26.sql](../../../../src/main/resources/schema/v26.sql):15

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/generation/ChatStore.java](../../../../src/main/java/dumbmachine/generation/ChatStore.java):221
- [src/main/resources/schema/v26.sql](../../../../src/main/resources/schema/v26.sql):5
- [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java):276
- [src/testfx/java/dumbmachine/GateFUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateFUiSmoke.java):103
