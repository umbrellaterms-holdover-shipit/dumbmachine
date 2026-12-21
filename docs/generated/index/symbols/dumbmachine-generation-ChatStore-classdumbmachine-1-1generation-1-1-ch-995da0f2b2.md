<!-- Ratchet generated index; do not edit. -->
# dumbmachine::generation::ChatStore

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/generation/ChatStore.java](../../../../src/main/java/dumbmachine/generation/ChatStore.java) (snapshot line 21)

Gate F2 — durable conversations for the real Chat view. Persists every user contribution even when a reply is unavailable, fails or is cancelled, and accepted gen
...\[excerpt omitted\]...
 The transcript is reconstructed as the exact boundary-delimited material ( USER: …\\nASSISTANT: …\\n ) from stored contribution texts.

Doxygen XML: [classdumbmachine\_1\_1generation\_1\_1\_chat\_store.xml](../../doxygen/xml/classdumbmachine_1_1generation_1_1_chat_store.xml)

## Related documentation

- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [Standalone completion: playable online learning and outstanding defects](../../../STANDALONE_ONLINE_LEARNING_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [conversations](../database/conversations-5c0dc93918.md) — source line 14
- [chat\_messages](../database/chat-messages-5346bab86a.md) — source line 65
- [corpus\_sources](../database/corpus-sources-8e1383afa8.md) — source line 147
- [archive\_messages](../database/archive-messages-f697724781.md) — source line 154
- [archive\_message\_occurrences](../database/archive-message-occurrences-1164425447.md) — source line 180
- [chat\_feedback](../database/chat-feedback-c761f26eb6.md) — source line 221

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/GateF2ChatTest.java](../../../../src/test/java/dumbmachine/GateF2ChatTest.java) — line 6
- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java) — line 5
- [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java) — line 6
- [src/testfx/java/dumbmachine/GateFUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateFUiSmoke.java) — line 4

## Members

- dumbmachine.generation.ChatStore.ChatStore() — snapshot line 22
- record dumbmachine.generation.ChatStore.LiveSource(long chatMessageId, long conversationId, String text) — snapshot line 141
  - Referenced by: [dumbmachine.generation.ChatStore.materializeLiveAsMessages](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md)
- record dumbmachine.generation.ChatStore.Conversation(long id, Long learnerId, String label, boolean followLatest, Long pinnedVersion, String updatedAt) — snapshot line 24
  - Referenced by: [dumbmachine.generation.ChatStore.conversation](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.generation.ChatStore.conversations](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md)
- record dumbmachine.generation.ChatStore.Message(long id, long conversationId, String role, long ord, String text, String context, String status, Long version, String requestId, Long production, Integer firings, Long elapsedMs, boolean truncated, String diagnostic) — snapshot line 25
  - Referenced by: [dumbmachine.generation.ChatStore.messages](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md)
- static long dumbmachine.generation.ChatStore.createConversation(Connection c, Long learnerId, Long pinnedVersion, boolean followLatest) — snapshot line 29
  - References: [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.GateF2ChatTest.main](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md), [dumbmachine.OnlineLearningTest.main](dumbmachine-OnlineLearningTest-classdumbmachine-1-1-online-learning-te-69419195b1.md)
- static List\< Conversation \> dumbmachine.generation.ChatStore.conversations(Connection c) — snapshot line 34
  - References: [dumbmachine.generation.ChatStore.Conversation](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.GateF2ChatTest.main](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md), [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static Conversation dumbmachine.generation.ChatStore.conversation(Connection c, long id) — snapshot line 46
  - References: [dumbmachine.generation.ChatStore.Conversation](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- static void dumbmachine.generation.ChatStore.setFollowLatest(Connection c, long id, Long learnerId, boolean follow, Long pinned) — snapshot line 55
  - References: [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- static void dumbmachine.generation.ChatStore.touch(Connection c, long id) — snapshot line 60
  - References: [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.generation.ChatStore.appendAssistant](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.generation.ChatStore.resolveUser](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md)
- static long dumbmachine.generation.ChatStore.appendUser(Connection c, long convId, String text, String requestId) — snapshot line 72
  - Persist a user contribution immediately (before any completion). Idempotent by request id (spec §7.1.4): a retried send carrying the same requestId returns the al
...\[excerpt omitted\]...
ad of duplicating a turn; a genuinely new message (or a caller that has no stable id) allocates the next ord. Returns the message id.
  - References: [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.generation.ChatStore.nextOrd](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.GateF2ChatTest.main](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md), [dumbmachine.OnlineLearningTest.main](dumbmachine-OnlineLearningTest-classdumbmachine-1-1-online-learning-te-69419195b1.md)
- static long dumbmachine.generation.ChatStore.appendAssistant(Connection c, long convId, String text, String context, String status, Long version, String requestId, Long production, Integer firings, Long elapsedMs, boolean truncated, String diagnostic, long seed) — snapshot line 83
  - Persist the accepted generated contribution separately with full provenance.
  - References: [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.generation.ChatStore.nextOrd](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.generation.ChatStore.touch](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md)
  - Referenced by: [dumbmachine.GateF2ChatTest.main](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md)
- static void dumbmachine.generation.ChatStore.resolveUser(Connection c, long messageId, String status, String diagnostic) — snapshot line 94
  - Resolve a previously-persisted USER contribution to its final status when no reply is produced.
  - References: [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.generation.ChatStore.touch](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.GateF2ChatTest.main](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md)
- static List\< Message \> dumbmachine.generation.ChatStore.messages(Connection c, long convId) — snapshot line 100
  - References: [dumbmachine.generation.ChatStore.Message](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.GateF2ChatTest.main](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md), [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.generation.ChatStore.suffixPrefix](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.generation.ChatStore.transcriptMaterial](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md)
- static List\< String \> dumbmachine.generation.ChatStore.liveContributions(Connection c, long learnerId, int limit) — snapshot line 122
  - Eligible live user contributions for online learning (spec §4/H): distinct, newest-first user texts from real Chat conversations, optionally restricted to an owni
...\[excerpt omitted\]...
exactly the evidence the learner needs. TEST/holdout material is never returned. Always returns at most limit distinct contributions.
  - References: [dumbmachine.evaluation.Benchmark.heldoutMaterial](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.GateHOnlineLearningTest.main](dumbmachine-GateHOnlineLearningTest-classdumbmachine-1-1-gate-h-online-e9b2c3cdb4.md)
- static List\< Long \> dumbmachine.generation.ChatStore.materializeLiveAsMessages(Connection c, long learnerId, int limit) — snapshot line 162
  - Materialize eligible live user contributions as exact, referenceable TRAIN conversation messages (spec §4/H, §7.1). Each eligible contribution becomes an archive\_
...\[excerpt omitted\]...
 chat message id. Materializing observed text is NOT validation: the oracle decides membership on an experiment, never automatically.
  - References: [dumbmachine.evaluation.Benchmark.heldoutMaterial](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.generation.ChatStore.LiveSource](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.generation.ChatStore.liveSource](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.generation.ChatStore.sha](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.GateHOnlineLearningTest.main](dumbmachine-GateHOnlineLearningTest-classdumbmachine-1-1-gate-h-online-e9b2c3cdb4.md)
- static List\< Long \> dumbmachine.generation.ChatStore.liveMessageIds(Connection c, long learnerId) — snapshot line 194
  - The archive message ids currently materialized into the learner's LIVE source.
  - References: [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.GateHOnlineLearningTest.main](dumbmachine-GateHOnlineLearningTest-classdumbmachine-1-1-gate-h-online-e9b2c3cdb4.md)
- static void dumbmachine.generation.ChatStore.recordFeedback(Connection c, long chatMessageId, long learnerId, String vote, String note) — snapshot line 214
  - Reconstruct the exact boundary-delimited transcript material from stored contribution texts. User-authorized feedback capture (spec §7.1.4): an OPTIONAL explicit 
...\[excerpt omitted\]...
 cycles may consume it. Idempotent per assistant message: re-recording replaces the prior judgment rather than appending a duplicate.
  - References: [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- static List\< String\[\]\> dumbmachine.generation.ChatStore.feedbackEvidence(Connection c, long learnerId, int limit) — snapshot line 230
  - Durable user judgments for a learner, newest first, bounded — available as external evidence that online learning can consume (spec §7.1.4). Returns \[assistant text, vote, note\] rows.
  - References: [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static String dumbmachine.generation.ChatStore.transcriptMaterial(Connection c, long convId) — snapshot line 242
  - References: [dumbmachine.generation.ChatStore.messages](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md)
  - Referenced by: [dumbmachine.GateF2ChatTest.main](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md), [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static String dumbmachine.generation.ChatStore.suffixPrefix(Connection c, long convId, String text, int maxTurns) — snapshot line 255
  - Build the completion prefix for a new user text from a bounded suffix of PRIOR complete turns, always ending after an ASSISTANT boundary so the missing reply is t
...\[excerpt omitted\]...
text ); the newest user contribution is always present and the context stays within the completion prefix cap for long conversations.
  - References: [dumbmachine.generation.ChatStore.messages](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md)
  - Referenced by: [dumbmachine.GateF2ChatTest.main](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md)
- static long dumbmachine.generation.ChatStore.nextOrd(Connection c, long convId) — snapshot line 64
  - References: [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.generation.ChatStore.appendAssistant](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.generation.ChatStore.appendUser](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md)
- static long dumbmachine.generation.ChatStore.liveSource(Connection c, long learnerId) — snapshot line 145
  - The LIVE corpus source that materializes eligible live contributions for a learner, created idempotently (kind 'LIVE', TRAIN, digest stable per learner).
  - References: [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.generation.ChatStore.materializeLiveAsMessages](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md)
- static String dumbmachine.generation.ChatStore.sha(String text) — snapshot line 203
  - Referenced by: [dumbmachine.generation.ChatStore.materializeLiveAsMessages](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md)
