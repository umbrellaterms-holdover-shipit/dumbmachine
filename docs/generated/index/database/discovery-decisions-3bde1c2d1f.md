<!-- Ratchet generated index; do not edit. -->
# discovery\_decisions

Static declarations in repository migrations; not the live schema.

- create-table discovery\_decisions — [src/main/resources/schema/v27.sql](../../../../src/main/resources/schema/v27.sql):8 — columns: id, session\_ref, version\_id, step, kind, description, candidate\_count, chosen\_index, chosen\_identity, score, guided, derivation\_id, evidence, created\_at
- create-index discovery\_decisions\_session — [src/main/resources/schema/v27.sql](../../../../src/main/resources/schema/v27.sql):25
- create-index discovery\_decisions\_version — [src/main/resources/schema/v27.sql](../../../../src/main/resources/schema/v27.sql):26

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/discovery/Discovery.java](../../../../src/main/java/dumbmachine/discovery/Discovery.java):27
- [src/main/java/dumbmachine/discovery/DiscoveryMain.java](../../../../src/main/java/dumbmachine/discovery/DiscoveryMain.java):22
- [src/main/resources/schema/v27.sql](../../../../src/main/resources/schema/v27.sql):8
- [src/test/java/dumbmachine/DiscoveryTest.java](../../../../src/test/java/dumbmachine/DiscoveryTest.java):18
