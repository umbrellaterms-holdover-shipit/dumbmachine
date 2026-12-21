<!-- Ratchet generated index; do not edit. -->
# chat\_messages

Static declarations in repository migrations; not the live schema.

- create-table chat\_messages — [src/main/resources/schema/v22.sql](../../../../src/main/resources/schema/v22.sql):15 — columns: id, conversation\_id, role, ord, text, context, status, version, request\_id, seed, max\_depth, max\_spans, worker\_cap, result\_cap, production, firings, elapsed\_ms, truncated, diagnostic, created\_at
- create-index chat\_messages\_conv — [src/main/resources/schema/v22.sql](../../../../src/main/resources/schema/v22.sql):38

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/generation/ChatStore.java](../../../../src/main/java/dumbmachine/generation/ChatStore.java):65
- [src/main/java/dumbmachine/learning/OnlineMaterializer.java](../../../../src/main/java/dumbmachine/learning/OnlineMaterializer.java):42
- [src/main/java/dumbmachine/learning/QueryStore.java](../../../../src/main/java/dumbmachine/learning/QueryStore.java):40
- [src/main/java/dumbmachine/ui/ChatView.java](../../../../src/main/java/dumbmachine/ui/ChatView.java):334
- [src/main/resources/schema/v22.sql](../../../../src/main/resources/schema/v22.sql):15
- [src/main/resources/schema/v26.sql](../../../../src/main/resources/schema/v26.sql):7
- [src/main/resources/schema/v29.sql](../../../../src/main/resources/schema/v29.sql):10
- [src/test/java/dumbmachine/GateF2ChatTest.java](../../../../src/test/java/dumbmachine/GateF2ChatTest.java):82
- [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java):56
