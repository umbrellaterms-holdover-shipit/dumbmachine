<!-- Ratchet generated index; do not edit. -->
# dumbmachine::generation::ChatFixture

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/generation/ChatFixture.java](../../../../src/main/java/dumbmachine/generation/ChatFixture.java) (snapshot line 17)

Clearly labeled hand-authored chat grammar for the integrated Chat view (spec §7, Gate F). Built entirely on the ONE fragment/color/rule machine: exact literal me
...\[excerpt omitted\]...
 replies are real common completions, never a predefined answer map. No provider configuration, no English-only logic, no new engine.

Doxygen XML: [classdumbmachine\_1\_1generation\_1\_1\_chat\_fixture.xml](../../doxygen/xml/classdumbmachine_1_1generation_1_1_chat_fixture.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [fragments](../database/fragments-d1525eb2d2.md) — source line 4
- [productions](../database/productions-1754e706ee.md) — source line 12
- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 30

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/GateF2ChatTest.java](../../../../src/test/java/dumbmachine/GateF2ChatTest.java) — line 5
- [src/test/java/dumbmachine/GateFChatTest.java](../../../../src/test/java/dumbmachine/GateFChatTest.java) — line 5
- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java) — line 4
- [src/testfx/java/dumbmachine/GateFUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateFUiSmoke.java) — line 3

## Members

- dumbmachine.generation.ChatFixture.ChatFixture() — snapshot line 18
- record dumbmachine.generation.ChatFixture.Chat(long version, long questionUser, long statementUser, long questionAssistant, long statementAssistant, long turn, long session) — snapshot line 19
  - Referenced by: [dumbmachine.generation.ChatFixture.install](dumbmachine-generation-ChatFixture-classdumbmachine-1-1generation-1-1--64e73ec0d0.md)
- static Chat dumbmachine.generation.ChatFixture.install(Connection c) — snapshot line 22
  - References: [dumbmachine.generation.ChatFixture.Chat](dumbmachine-generation-ChatFixture-classdumbmachine-1-1generation-1-1--64e73ec0d0.md), [dumbmachine.fragments.Fragments.Fragments](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.production.GrammarStore.GrammarStore](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.generation.ChatFixture.lit](dumbmachine-generation-ChatFixture-classdumbmachine-1-1generation-1-1--64e73ec0d0.md), [dumbmachine.production.GrammarStore.Membership](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.production.GrammarStore.Basis.OBSERVED](dumbmachine-production-GrammarStore-Basis-enumdumbmachine-1-1productio-7144711882.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.production.GrammarStore.Rule](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.generation.ChatFixture.rule](dumbmachine-generation-ChatFixture-classdumbmachine-1-1generation-1-1--64e73ec0d0.md), [dumbmachine.generation.ChatFixture.slot](dumbmachine-generation-ChatFixture-classdumbmachine-1-1generation-1-1--64e73ec0d0.md), [dumbmachine.production.GrammarStore.State.VALID](dumbmachine-production-GrammarStore-State-enumdumbmachine-1-1productio-cbdfd76ca6.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.buildFixture](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateF2ChatTest.main](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md), [dumbmachine.GateFChatTest.main](dumbmachine-GateFChatTest-classdumbmachine-1-1-gate-f-chat-test-aff704946d.md), [dumbmachine.OnlineLearningTest.main](dumbmachine-OnlineLearningTest-classdumbmachine-1-1-online-learning-te-69419195b1.md)
- static CompositionRule.Literal dumbmachine.generation.ChatFixture.lit(String m) — snapshot line 45
  - Referenced by: [dumbmachine.generation.ChatFixture.install](dumbmachine-generation-ChatFixture-classdumbmachine-1-1generation-1-1--64e73ec0d0.md)
- static CompositionRule.Slot dumbmachine.generation.ChatFixture.slot(long color) — snapshot line 46
  - Referenced by: [dumbmachine.generation.ChatFixture.install](dumbmachine-generation-ChatFixture-classdumbmachine-1-1generation-1-1--64e73ec0d0.md)
- static GrammarStore.Rule dumbmachine.generation.ChatFixture.rule(String name, List\< CompositionRule.Element \> elements, long output) — snapshot line 47
  - References: [dumbmachine.production.GrammarStore.Rule](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md)
  - Referenced by: [dumbmachine.generation.ChatFixture.install](dumbmachine-generation-ChatFixture-classdumbmachine-1-1generation-1-1--64e73ec0d0.md)
