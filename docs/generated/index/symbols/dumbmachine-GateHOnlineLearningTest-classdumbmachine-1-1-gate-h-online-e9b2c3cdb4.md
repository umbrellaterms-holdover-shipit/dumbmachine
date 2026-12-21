<!-- Ratchet generated index; do not edit. -->
# dumbmachine::GateHOnlineLearningTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java) (snapshot line 27)

Gate H — close the online learning loop (spec §4). While the user interacts, the ordinary learner must be able to acquire live Chat contributions as scoped, dedup
...\[excerpt omitted\]...
rner draws on it and promotes, and Chat's follow-latest reads the learner's advanced head. Deterministic, offline, no paid inference.

Doxygen XML: [classdumbmachine\_1\_1\_gate\_h\_online\_learning\_test.xml](../../doxygen/xml/classdumbmachine_1_1_gate_h_online_learning_test.xml)

## Related documentation

- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)
- [Standalone completion: playable online learning and outstanding defects](../../../STANDALONE_ONLINE_LEARNING_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [source\_files](../database/source-files-b2983be8c3.md) — source line 49
- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 52
- [chat\_messages](../database/chat-messages-5346bab86a.md) — source line 56
- [conversations](../database/conversations-5c0dc93918.md) — source line 57
- [archive\_messages](../database/archive-messages-f697724781.md) — source line 66
- [criteria](../database/criteria-262d517bff.md) — source line 85
- [colors](../database/colors-5f40adcebb.md) — source line 112
- [queries](../database/queries-07193df400.md) — source line 231
- [chat\_feedback](../database/chat-feedback-c761f26eb6.md) — source line 276

## Tests mentioning this source symbol

(none found)

## Members

- final Mechanics.Bounds dumbmachine.GateHOnlineLearningTest.BOUNDS — snapshot line 29
- static void dumbmachine.GateHOnlineLearningTest.check(boolean b, String s) — snapshot line 28
  - Referenced by: [dumbmachine.GateHOnlineLearningTest.main](dumbmachine-GateHOnlineLearningTest-classdumbmachine-1-1-gate-h-online-e9b2c3cdb4.md)
- static void dumbmachine.GateHOnlineLearningTest.main(String\[\] args) — snapshot line 39
  - References: [dumbmachine.GateHOnlineLearningTest.check](dumbmachine-GateHOnlineLearningTest-classdumbmachine-1-1-gate-h-online-e9b2c3cdb4.md), [dumbmachine.corpus.FolderImporter.FolderImporter](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.generation.ChatStore.liveContributions](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.generation.ChatStore.liveMessageIds](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.generation.ChatStore.materializeLiveAsMessages](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.corpus.Tokenizer.normalize](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.oracle.Json.quote](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.author.OpenRouterAuthor.Reply](dumbmachine-author-OpenRouterAuthor-classdumbmachine-1-1author-1-1-ope-03d33e26d9.md), [dumbmachine.oracle.Criteria.SOURCE](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
