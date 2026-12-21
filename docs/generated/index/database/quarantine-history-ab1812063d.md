<!-- Ratchet generated index; do not edit. -->
# quarantine\_history

Static declarations in repository migrations; not the live schema.

- create-table quarantine\_history — [src/main/resources/schema/v28.sql](../../../../src/main/resources/schema/v28.sql):13 — columns: id, context\_key, archived\_at, kind, ref\_id, detail
- create-index quarantine\_history\_context — [src/main/resources/schema/v28.sql](../../../../src/main/resources/schema/v28.sql):21
- create-index quarantine\_history\_kind — [src/main/resources/schema/v28.sql](../../../../src/main/resources/schema/v28.sql):22

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/learning/LearningContext.java](../../../../src/main/java/dumbmachine/learning/LearningContext.java):14
- [src/main/java/dumbmachine/ui/LearnView.java](../../../../src/main/java/dumbmachine/ui/LearnView.java):197
- [src/main/java/dumbmachine/ui/SettingsView.java](../../../../src/main/java/dumbmachine/ui/SettingsView.java):65
- [src/main/resources/schema/v28.sql](../../../../src/main/resources/schema/v28.sql):13
- [src/test/java/dumbmachine/LearningContextTest.java](../../../../src/test/java/dumbmachine/LearningContextTest.java):46
